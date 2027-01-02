package app.albayt.core.audio.download

import app.albayt.core.audio.DeviceFirstRecitationSource
import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.audio.RecitationRecords
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The recitation's downloads (ADR 0034) against a server that answers, drops, refuses, or changes its mind. */
class RecitationDownloaderTest {

    private val folder = Path(SystemTemporaryDirectory, "recitation-${Random.nextLong().toULong()}")
    private var free = Long.MAX_VALUE
    private val storage = object : RecitationStorage {
        override val directory = folder.toString()
        override fun freeBytes() = free
    }
    private val store = RecitationStore(storage)

    /** The answers of the recitation function, by surah; a missing one is a lost connection. */
    private val answers = mutableMapOf<Int, AppResult<String>>()
    private val records = object : RecitationRecords {
        override suspend fun record(surah: Int) = answers[surah] ?: AppResult.Failure(AppError.Offline)
    }

    /** The network's own place for a surah's sound. */
    private val elsewhere = object : RecitationSource {
        override suspend fun surah(surah: Int) =
            AppResult.Success(checkNotNull(store.savedRecord(surah)).copy(audioUrl = ELSEWHERE))
    }
    private val ranges = mutableListOf<String?>()
    private var serve: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { whole(FILE) }
    private val clock = object : AppClock {
        var at = Instant.fromEpochMilliseconds(1_800_000_000_000)
        override val timeZone = TimeZone.UTC
        override fun now() = at
    }

    @AfterTest
    fun clean() {
        fun remove(path: Path) {
            val folder = SystemFileSystem.metadataOrNull(path)?.isDirectory == true
            if (folder) SystemFileSystem.list(path).forEach(::remove)
            SystemFileSystem.delete(path, mustExist = false)
        }
        remove(folder)
    }

    @Test
    fun surahs_download_in_order_and_then_play_from_the_device() = runAppTest { dispatchers ->
        val downloader = downloader(dispatchers)
        known(112, 114)
        downloader.ask(listOf(114, 112))
        assertEquals(RecitationOutcome.Done, downloader.run())

        val now = downloader.downloads.value
        assertEquals(mapOf(114 to FILE.size.toLong(), 112 to FILE.size.toLong()), now.present)
        assertTrue(now.queue.isEmpty() && !now.running)
        val remote = object : RecitationSource {
            override suspend fun surah(surah: Int) = AppResult.Failure(AppError.Offline)
        }
        val source = DeviceFirstRecitationSource(store, remote, records, downloader, dispatchers)
        val offline = assertIs<AppResult.Success<SurahRecitation>>(source.surah(112)).value
        assertTrue(offline.audioUrl.startsWith("file://") && offline.audioUrl.endsWith("112.mp3"), offline.audioUrl)
        assertEquals(AyahKey(112, 1), offline.ayahs.first().key, "with its ayahs' timings")
        assertIs<AppResult.Failure>(source.surah(113), "a surah that is not here still needs the connection")
    }

    @Test
    fun a_file_that_did_not_play_is_said_and_the_surah_is_had_from_elsewhere() = runAppTest { dispatchers ->
        known(112)
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        downloader.run()
        val source = DeviceFirstRecitationSource(store, elsewhere, records, downloader, dispatchers)
        source.damaged(112)
        assertEquals(setOf(112), downloader.downloads.value.damaged)
        assertEquals(ELSEWHERE, assertIs<AppResult.Success<SurahRecitation>>(source.surah(112)).value.audioUrl)
        assertEquals(setOf(112), downloader(dispatchers).load().damaged, "and after the app is opened again")

        downloader.delete(112)
        assertTrue(downloader.downloads.value.damaged.isEmpty())
        downloader.ask(listOf(112))
        downloader.run()
        val anew = assertIs<AppResult.Success<SurahRecitation>>(source.surah(112)).value
        assertTrue(anew.audioUrl.startsWith("file://"), "downloaded anew, it plays from the phone")
    }

    @Test
    fun a_surah_that_is_not_kept_is_never_said_to_be_damaged() = runAppTest { dispatchers ->
        val downloader = downloader(dispatchers)
        downloader.load()
        downloader.damaged(113)
        assertTrue(downloader.downloads.value.damaged.isEmpty())
    }

    @Test
    fun a_kept_surah_whose_record_does_not_read_has_it_fetched_again_and_plays_from_the_phone() =
        runAppTest { dispatchers ->
            val bytes = RecitationFiles.bytes(112, Reciter.AliJaber).toInt()
            store.openPartial(112, append = false).use { it.write(bufferOf(ByteArray(bytes)), bytes.toLong()) }
            store.saveRecord(112, "{")
            store.keep(112)
            val source = DeviceFirstRecitationSource(store, elsewhere, records, downloader(dispatchers), dispatchers)
            assertIs<AppResult.Failure>(source.surah(112), "no connection: that is said, and no other place asked")

            known(112)
            val mended = assertIs<AppResult.Success<SurahRecitation>>(source.surah(112)).value
            assertTrue(mended.audioUrl.startsWith("file://"), mended.audioUrl)
            answers.clear()
            assertIs<AppResult.Success<SurahRecitation>>(source.surah(112), "and is kept")
        }

    @Test
    fun a_dropped_connection_keeps_what_came_and_carries_on_from_there() = runAppTest { dispatchers ->
        known(112)
        serve = { throw IOException("dropped") }
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        store.openPartial(112, append = false).use { it.write(bufferOf(FILE.copyOf(400)), 400) }
        store.saveRecord(112, answer(112))
        assertEquals(RecitationOutcome.NoConnection, downloader.run())
        assertEquals(listOf(112), downloader.downloads.value.queue, "still asked for")

        serve = {
            respond(
                FILE.copyOfRange(400, FILE.size),
                HttpStatusCode.PartialContent,
                headersOf(HttpHeaders.ContentLength, (FILE.size - 400).toString()),
            )
        }
        assertEquals(RecitationOutcome.Done, downloader.run())
        assertEquals("bytes=400-", ranges.last())
        assertEquals(FILE.size.toLong(), downloader.downloads.value.present[112])
    }

    @Test
    fun going_on_starts_from_what_is_here_not_from_nothing() = runAppTest { dispatchers ->
        known(112)
        store.openPartial(112, append = false).use { it.write(bufferOf(ByteArray(400_000)), 400_000) }
        store.saveRecord(112, answer(112))
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        val seen = mutableListOf<Float>()
        serve = {
            seen += downloader.downloads.value.fraction // before the first byte of the rest
            throw IOException("no connection")
        }
        downloader.run()
        val here = 400_000f / RecitationFiles.bytes(112, Reciter.AliJaber)
        assertTrue(abs(seen.single() - here) < 0.01f, "shown ${seen.single()}, here $here")
    }

    @Test
    fun a_file_that_ends_early_is_never_taken_for_whole() = runAppTest { dispatchers ->
        known(112)
        serve = { respond(FILE.copyOf(300), HttpStatusCode.OK, headersOf(HttpHeaders.ContentLength, "${FILE.size}")) }
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        assertEquals(RecitationOutcome.NoConnection, downloader.run())
        assertTrue(downloader.downloads.value.present.isEmpty())
        assertNull(store.recitation(112))
    }

    @Test
    fun a_surah_the_server_refuses_is_marked_and_the_rest_go_on() = runAppTest { dispatchers ->
        known(112, 113)
        serve = { if ("112" in it.url.toString()) respond("", HttpStatusCode.NotFound) else whole(FILE) }
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112, 113))
        assertEquals(RecitationOutcome.Done, downloader.run())
        assertEquals(setOf(112), downloader.downloads.value.failed)
        assertEquals(setOf(113), downloader.downloads.value.present.keys)

        assertEquals(listOf(112), downloader.ask(listOf(112)).queue, "it can be asked for again")
        assertTrue(downloader.downloads.value.failed.isEmpty())
    }

    @Test
    fun cancelling_and_deleting_leave_nothing_behind() = runAppTest { dispatchers ->
        known(112, 113)
        val downloader = downloader(dispatchers)
        serve = {
            downloader.cancel(listOf(113)) // cancelled as it starts
            whole(FILE)
        }
        downloader.ask(listOf(113))
        downloader.run()
        assertTrue(downloader.downloads.value.present.isEmpty(), "the cancelled one is not kept")
        assertEquals(0, store.partialBytes(113))

        serve = { whole(FILE) }
        downloader.ask(listOf(112))
        downloader.run()
        downloader.delete(112)
        assertNull(store.recitation(112))
        assertEquals(0, downloader.downloads.value.usedBytes)
    }

    @Test
    fun letting_go_of_what_is_left_is_not_the_same_as_being_done() = runAppTest { dispatchers ->
        known(112, 113, 114)
        val downloader = downloader(dispatchers)
        serve = {
            if ("113" in it.url.toString()) downloader.cancel(listOf(113, 114))
            whole(FILE)
        }
        downloader.ask(listOf(112, 113, 114))
        assertEquals(RecitationOutcome.Stopped, downloader.run())
        assertEquals(setOf(112), downloader.downloads.value.present.keys, "what came before stays")

        downloader.ask(listOf(113))
        serve = { whole(FILE) }
        assertEquals(RecitationOutcome.Done, downloader.run(), "asked for again, and done")
    }

    @Test
    fun a_full_device_stops_before_downloading() = runAppTest { dispatchers ->
        known(112)
        free = 1_000
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        assertEquals(RecitationOutcome.NoSpace, downloader.run())
        assertTrue(downloader.downloads.value.noSpace && ranges.isEmpty())
    }

    @Test
    fun the_queue_survives_closing_the_app() = runAppTest { dispatchers ->
        known(112, 113)
        downloader(dispatchers).ask(listOf(113, 112))
        assertEquals(listOf(113, 112), downloader(dispatchers).load().queue)
    }

    @Test
    fun the_records_are_checked_again_after_a_week() = runAppTest { dispatchers ->
        known(112, 113, 114)
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112, 113, 114))
        downloader.run()
        assertFalse(downloader.refresh(), "just downloaded")

        clock.at += 8.days
        answers[113] = AppResult.Success(answer(113, host = "elsewhere"))
        answers[114] = AppResult.Failure(AppError.Remote(404))
        assertTrue(downloader.refresh(), "a file that moved is fetched again")
        val now = downloader.downloads.value
        assertEquals(setOf(112), now.present.keys, "114 was withdrawn, 113 moved")
        assertEquals(listOf(113), now.queue)
        assertFalse(downloader.refresh(), "checked today")
    }

    @Test
    fun without_a_connection_the_weekly_check_changes_nothing() = runAppTest { dispatchers ->
        known(112)
        val downloader = downloader(dispatchers)
        downloader.ask(listOf(112))
        downloader.run()
        clock.at += 30.days
        answers.clear()
        assertFalse(downloader.refresh())
        assertEquals(setOf(112), downloader.downloads.value.present.keys)
    }

    @Test
    fun a_place_that_does_not_answer_is_left_for_the_other_that_holds_the_same_file() = runAppTest { dispatchers ->
        val size = RecitationFiles.bytes(112, Reciter.AliJaber).toInt()
        known(112)
        val asked = mutableListOf<String>()
        serve = {
            asked += it.url.host
            if (it.url.host == "files") throw IOException("no answer") else whole(ByteArray(size))
        }
        val downloader = downloader(dispatchers, twoPlaces())
        downloader.ask(listOf(112))
        assertEquals(RecitationOutcome.Done, downloader.run())
        assertEquals("other", asked.last())
        assertEquals(mapOf(112 to size.toLong()), downloader.downloads.value.present)
    }

    @Test
    fun where_the_size_is_known_a_file_of_another_size_is_not_taken() = runAppTest { dispatchers ->
        known(112)
        val downloader = downloader(dispatchers, twoPlaces())
        downloader.ask(listOf(112))
        downloader.run()
        assertEquals(setOf(112), downloader.downloads.value.failed)
        assertNull(store.recitation(112))
    }

    @Test
    fun each_reciter_s_surahs_are_their_own_and_one_run_goes_through_all_that_was_asked() =
        runAppTest { dispatchers ->
            known(112, 113)
            val first = downloader(dispatchers)
            val second = RecitationDownloader(
                RecitationStore(storage, Reciter.MuhammadAyyub),
                records,
                HttpClient(MockEngine { request -> serve(request) }),
                clock,
                dispatchers,
                Reciter.MuhammadAyyub,
            )
            val all = RecitationDownloaders(mapOf(Reciter.AliJaber to first, Reciter.MuhammadAyyub to second))
            assertFalse(all.waiting())
            first.ask(listOf(112))
            second.ask(listOf(112, 113))
            val ran = mutableListOf<Reciter>()
            assertEquals(
                RecitationOutcome.Done,
                all.run {
                    ran += it.reciter
                    it.run()
                },
            )
            assertEquals(listOf(Reciter.AliJaber, Reciter.MuhammadAyyub), ran)
            assertEquals(setOf(112), first.downloads.value.present.keys)
            assertEquals(setOf(112, 113), second.downloads.value.present.keys)
            assertEquals(setOf(112, 113), all.downloads(Reciter.MuhammadAyyub).first().present.keys)
            first.delete(112)
            assertEquals(setOf(112, 113), second.downloads.value.present.keys, "the other's stays")

            serve = { throw IOException("dropped") }
            first.ask(listOf(112))
            second.delete(113)
            second.ask(listOf(113))
            ran.clear()
            all.run {
                ran += it.reciter
                it.run()
            }
            assertEquals(listOf(Reciter.AliJaber), ran, "with no connection the next one is not begun")
            all.letGo()
            assertFalse(all.waiting())
        }

    @Test
    fun surahs_of_one_reciter_wait_behind_the_other_s_that_are_coming() = runAppTest { dispatchers ->
        known(112)
        val first = downloader(dispatchers)
        val second = RecitationDownloader(
            RecitationStore(storage, Reciter.MuhammadAyyub),
            records,
            HttpClient(MockEngine { request -> serve(request) }),
            clock,
            dispatchers,
            Reciter.MuhammadAyyub,
        )
        val all = RecitationDownloaders(mapOf(Reciter.AliJaber to first, Reciter.MuhammadAyyub to second))
        first.ask(listOf(112))
        second.ask(listOf(112))
        assertFalse(all.downloads(Reciter.MuhammadAyyub).first().behind, "nothing is coming yet")
        val seen = mutableListOf<Boolean>()
        serve = {
            seen += all.downloads(Reciter.MuhammadAyyub).first().behind
            seen += all.downloads(Reciter.AliJaber).first().behind
            whole(FILE)
        }
        all.run { it.run() }
        assertEquals(listOf(true, false, false, false), seen, "the second's wait, and then theirs come")
    }

    /** The same records, and another place for each file, which makes its size one that must be right. */
    private fun twoPlaces() = object : RecitationRecords by records {
        override fun another(surah: Int) = "https://other/$surah.mp3"
    }

    private fun downloader(
        dispatchers: TestDispatcherProvider,
        records: RecitationRecords = this.records,
    ) = RecitationDownloader(
        store,
        records,
        HttpClient(
            MockEngine { request ->
                ranges += request.headers[HttpHeaders.Range]
                serve(request)
            },
        ),
        clock,
        dispatchers,
    )

    private fun known(vararg surahs: Int) = surahs.forEach { answers[it] = AppResult.Success(answer(it)) }

    private fun answer(surah: Int, host: String = "files") =
        """{"result":{"surah":$surah,"audioUrl":"https://$host/$surah.mp3",""" +
            """"ayahs":[{"key":"$surah:1","from":0,"to":9}]}}"""

    private fun MockRequestHandleScope.whole(file: ByteArray) =
        respond(file, HttpStatusCode.OK, headersOf(HttpHeaders.ContentLength, file.size.toString()))

    private fun bufferOf(bytes: ByteArray) = Buffer().apply { write(bytes) }

    private companion object {
        const val ELSEWHERE = "https://audio.example/112.mp3"
        val FILE = ByteArray(150_000) { (it % 251).toByte() }
    }
}
