package app.albayt.core.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.ClipRun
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
import kotlinx.io.IOException
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The recitation of a clip, asked for in parts (docs/specs/screens/clip.md, "The sound"): no more of a file than the
 * clip needs, only from the file the times are of, kept whole or not at all.
 */
class ClipSoundsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val asked = mutableListOf<HttpRequestData>()
    private var free = Long.MAX_VALUE
    private val run = ClipRun(2, 152, 152)

    private fun sounds(answer: MockRequestHandleScope.(LongRange) -> HttpResponseData): ClipSounds {
        val client = HttpClient(
            MockEngine { request ->
                asked += request
                val (from, to) = assertNotNull(request.headers[HttpHeaders.Range]).removePrefix("bytes=").split('-')
                answer(from.toLong()..to.toLong())
            },
        )
        val storage = object : ClipStorage {
            override val directory = folder.root.path
            override fun freeBytes() = free
        }
        return ServedClipSounds(ClipTimes { TABLE.readBytes() }, client, storage, TestDispatcherProvider())
    }

    /** The part of a file that is frames from its first byte, as long as [whole] says the file is. */
    private fun MockRequestHandleScope.part(range: LongRange, whole: Long = BAQARA) = respond(
        bytes(range),
        HttpStatusCode.PartialContent,
        headersOf(HttpHeaders.ContentRange, "bytes ${range.first}-${range.last}/$whole"),
    )

    private fun bytes(range: LongRange): ByteArray {
        val size = (range.last - range.first + 1).toInt()
        return (ByteArray(CUT) { 7 } + frames(size / 626 + 1)).copyOf(size)
    }

    private fun kept() = File(folder.root, "sound").listFiles().orEmpty().map { it.name }

    @Test
    fun only_the_ayah_s_own_part_of_the_file_is_asked_for_and_nothing_about_the_person() = runAppTest {
        val sounds = sounds { part(it) }
        assertNull(sounds.here(run))
        val parts = mutableListOf<Float>()
        val piece = assertIs<AppResult.Success<ClipPiece>>(sounds.fetch(run, parts::add)).value

        val request = asked.single()
        assertEquals("https://server11.mp3quran.net/a_jbr/002.mp3", request.url.toString())
        val range = assertNotNull(
            request.headers[HttpHeaders.Range],
        ).removePrefix("bytes=").split('-').map(String::toLong)
        assertEquals(sounds.bytes(run), range[1] - range[0] + 1, "as much as the person was told")
        // Six seconds of 320 kbps, with the second about them.
        assertTrue(sounds.bytes(run) in 240_000L..300_000L, "${sounds.bytes(run)}")
        assertEquals(1f, parts.last())
        assertEquals(parts.sorted(), parts)
        // What every request of any app holds, and the part that is asked for.
        assertEquals(emptySet<String>(), request.headers.names() - setOf("Range", "Accept", "Accept-Charset"))

        assertEquals(sounds.score(run).lengthMs, piece.lengthMs)
        // The ayah begins a little over half a second into the part, less the frame that was cut.
        assertTrue(piece.startMs in 560L..600L, "${piece.startMs}")
        assertTrue(Mp3Frames.length(File(piece.path).readBytes(), 0) != null, "the file begins with a whole frame")
        assertEquals(piece, sounds.here(run), "and it is there for the next time")
    }

    @Test
    fun a_shorter_clip_of_ayahs_that_are_here_asks_for_nothing_and_a_longer_one_does() = runAppTest {
        val sounds = sounds { part(it) }
        sounds.fetch(ClipRun(2, 152, 154)) {}
        val inside = assertNotNull(sounds.here(ClipRun(2, 153, 153)))
        assertEquals(sounds.score(ClipRun(2, 153, 153)).lengthMs, inside.lengthMs)
        assertTrue(inside.startMs > 6_000, "after the ayah before it")
        assertNull(sounds.here(ClipRun(2, 152, 155)))
        assertNull(sounds.here(ClipRun(3, 152, 152)), "another surah's file")
        assertEquals(1, asked.size)
    }

    @Test
    fun a_file_that_is_not_the_one_the_times_are_of_is_refused() = runAppTest {
        val changed = sounds { part(it, whole = BAQARA + 1) }.fetch(run) {}
        assertIs<AppError.Remote>(assertIs<AppResult.Failure>(changed).error)
        val whole = sounds { respond("all of it", HttpStatusCode.OK) }.fetch(run) {}
        assertIs<AppError.Remote>(assertIs<AppResult.Failure>(whole).error, "the whole file is not taken for a part")
        val gone = sounds { respond("", HttpStatusCode.NotFound) }.fetch(run) {}
        assertEquals(404, assertIs<AppError.Remote>(assertIs<AppResult.Failure>(gone).error).code)
        val noSound = sounds { range ->
            respond(
                ByteArray((range.last - range.first + 1).toInt()) { 7 },
                HttpStatusCode.PartialContent,
                headersOf(HttpHeaders.ContentRange, "bytes ${range.first}-${range.last}/$BAQARA"),
            )
        }.fetch(run) {}
        assertIs<AppError.Validation>(assertIs<AppResult.Failure>(noSound).error)
        assertEquals(emptyList(), kept())
    }

    @Test
    fun with_no_connection_or_a_part_cut_short_nothing_is_kept_and_it_says_so() = runAppTest {
        val none = sounds { throw IOException("no route") }.fetch(run) {}
        assertEquals(AppError.Offline, assertIs<AppResult.Failure>(none).error)
        val short = sounds { range ->
            respond(
                bytes(range).copyOf(9_000),
                HttpStatusCode.PartialContent,
                headersOf(HttpHeaders.ContentRange, "bytes ${range.first}-${range.last}/$BAQARA"),
            )
        }.fetch(run) {}
        assertEquals(AppError.Offline, assertIs<AppResult.Failure>(short).error)
        assertEquals(emptyList(), kept())
    }

    @Test
    fun a_phone_with_no_room_is_asked_before_the_server_is() = runAppTest {
        free = 1_000_000
        assertEquals(AppError.NoRoom, assertIs<AppResult.Failure>(sounds { part(it) }.fetch(run) {}).error)
        assertEquals(0, asked.size)
    }

    @Test
    fun parts_kept_before_give_way_once_they_are_many() = runAppTest {
        val sounds = sounds { part(it) }
        sounds.fetch(run) {}
        File(folder.root, "sound/3-0-41000000.mp3").writeBytes(ByteArray(41_000_000))
        sounds.fetch(ClipRun(2, 255, 255)) {}
        assertEquals(1, kept().size)
        assertNotNull(sounds.here(ClipRun(2, 255, 255)))
    }

    private companion object {
        /** The length of البقرة's file, which the table has too. */
        const val BAQARA = 249_129_842L
        const val CUT = 200
    }
}
