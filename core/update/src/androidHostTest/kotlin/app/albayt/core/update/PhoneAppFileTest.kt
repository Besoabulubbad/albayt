package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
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
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.close
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The app file on the phone (ADR 0041): a cut download resumes and ends in the same file; a file with a wrong
 * checksum, a wrong size or another signer is refused and deleted.
 */
class PhoneAppFileTest {

    private val folder: File = Files.createTempDirectory("update").toFile().goesWithTheTests()
    private val app = ByteArray(300_000) { (it * 31 % 251).toByte() }
    private val release = release(1001, app)

    /** What the place was asked for, by the `Range` of each request (null: the whole file). */
    private val asked = mutableListOf<String?>()
    private var signedByUs = true
    private var free = Long.MAX_VALUE

    private fun file(dispatchers: TestDispatcherProvider, answer: Answer) = PhoneAppFile(
        client = HttpClient(
            MockEngine { request ->
                asked += request.headers[HttpHeaders.Range]
                answer(this, request)
            },
        ),
        folder = folder,
        sameSigner = { signedByUs },
        dispatchers = dispatchers,
        free = { free },
    )

    @Test
    fun the_whole_file_is_fetched_checked_and_kept_under_its_versions_name() = runAppTest { dispatchers ->
        val file = file(dispatchers, whole(app))
        val progress = mutableListOf<Float>()
        assertFalse(file.ready(release))
        assertEquals(Fetched.Whole, file.fetch(release) { progress += it })
        assertEquals(1f, progress.last())
        assertTrue(progress.zipWithNext().all { (a, b) -> a <= b }, "progress never goes back")
        assertFalse(file.ready(release), "a fetched file is not ready before its checks")
        assertTrue(file.check(release))
        assertTrue(file.ready(release))
        assertContentEquals(app, file.checked(release).readBytes())
        assertEquals(listOf("albayt-1001.apk"), folder.list()?.toList())
    }

    @Test
    fun a_cut_download_resumes_from_where_it_stopped_and_ends_in_the_same_file() = runAppTest { dispatchers ->
        val cut = 120_000
        var first = true
        // The connection is lost only after the phone has received the first part, as on a real network.
        val arrived = CompletableDeferred<Unit>()
        val file = file(dispatchers) { request ->
            if (first) {
                first = false
                cutAfter(app, cut, arrived)
            } else {
                range(app, request)
            }
        }
        val firstTry = file.fetch(release) { fraction -> if (fraction * app.size >= cut) arrived.complete(Unit) }
        assertEquals(Fetched.NoConnection, firstTry)
        assertEquals(cut.toLong(), File(folder, "albayt-1001.apk.part").length(), "what arrived is kept")
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertEquals(listOf(null, "bytes=$cut-"), asked, "the second request asks only for the rest")
        assertTrue(file.check(release))
        assertContentEquals(app, file.checked(release).readBytes())
    }

    @Test
    fun a_place_that_sends_the_whole_file_again_starts_the_file_over() = runAppTest { dispatchers ->
        File(folder, "albayt-1001.apk.part").writeBytes(ByteArray(50_000) { 7 })
        val file = file(dispatchers, whole(app))
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertEquals(listOf<String?>("bytes=50000-"), asked)
        assertTrue(file.check(release), "the wrong bytes that were here are not part of the file")
    }

    @Test
    fun a_part_the_place_cannot_go_on_from_is_dropped_and_the_file_is_fetched_whole() = runAppTest { dispatchers ->
        File(folder, "albayt-1001.apk.part").writeBytes(ByteArray(50_000) { 7 })
        val file = file(dispatchers) { request ->
            if (request.headers[HttpHeaders.Range] == null) {
                respond(app, HttpStatusCode.OK)
            } else {
                respond("", HttpStatusCode.RequestedRangeNotSatisfiable)
            }
        }
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertEquals(listOf("bytes=50000-", null), asked, "asked again for the whole file, once, by itself")
        assertTrue(file.check(release), "the bytes that did not fit are not part of the file")
    }

    @Test
    fun a_place_that_refuses_even_the_whole_file_is_the_one_at_fault_and_is_not_asked_without_end() =
        runAppTest { dispatchers ->
            File(folder, "albayt-1001.apk.part").writeBytes(ByteArray(50_000))
            val file = file(dispatchers) { respond("", HttpStatusCode.RequestedRangeNotSatisfiable) }
            assertEquals(Fetched.Service, file.fetch(release) {})
            assertEquals(listOf("bytes=50000-", null), asked)
            assertFalse(File(folder, "albayt-1001.apk.part").exists())
        }

    @Test
    fun a_place_that_answers_with_a_refusal_or_an_error_is_not_said_to_be_no_connection() = runAppTest { dispatchers ->
        val refusals = listOf(
            HttpStatusCode.NotFound,
            HttpStatusCode.Forbidden,
            HttpStatusCode.TooManyRequests,
            HttpStatusCode.InternalServerError,
            HttpStatusCode.ServiceUnavailable,
        )
        for (status in refusals) {
            asked.clear()
            File(folder, "albayt-1001.apk.part").writeBytes(app.copyOf(50_000))
            val file = file(dispatchers) { respond("", status) }
            assertEquals(Fetched.Service, file.fetch(release) {}, "$status")
            assertEquals(listOf<String?>("bytes=50000-"), asked, "$status: asked once")
            assertEquals(50_000L, File(folder, "albayt-1001.apk.part").length(), "$status: what was here stays")
        }
    }

    @Test
    fun what_was_kept_through_a_refusal_is_gone_on_from_when_the_place_is_well_again() = runAppTest { dispatchers ->
        var well = false
        val file = file(dispatchers) { request ->
            if (well) range(app, request) else respond("", HttpStatusCode.ServiceUnavailable)
        }
        File(folder, "albayt-1001.apk.part").writeBytes(app.copyOf(50_000))
        assertEquals(Fetched.Service, file.fetch(release) {})
        well = true
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertTrue(file.check(release))
    }

    @Test
    fun more_bytes_than_were_published_is_not_the_file_and_nothing_of_it_stays() = runAppTest { dispatchers ->
        val file = file(dispatchers, whole(app + ByteArray(200_000)))
        assertEquals(Fetched.NotTheFile, file.fetch(release) {})
        assertEquals(emptyList(), folder.list()?.toList(), "nothing of it is left")
    }

    @Test
    fun a_write_that_fails_on_a_phone_with_room_is_not_said_to_be_the_connection_or_the_room() =
        runAppTest { dispatchers ->
            // Nothing can be written where the part should be.
            File(folder, "albayt-1001.apk.part").mkdirs()
            val file = file(dispatchers, whole(app))
            assertEquals(Fetched.NotWritten, file.fetch(release) {})
        }

    @Test
    fun a_write_that_fails_on_a_phone_that_filled_meanwhile_is_no_room() = runAppTest { dispatchers ->
        File(folder, "albayt-1001.apk.part").mkdirs()
        val file = file(dispatchers) {
            free = 0
            respond(app, HttpStatusCode.OK)
        }
        assertEquals(Fetched.NoSpace, file.fetch(release) {})
    }

    @Test
    fun a_file_with_a_wrong_checksum_is_refused_and_deleted() = runAppTest { dispatchers ->
        val other = app.copyOf().also { it[1000] = (it[1000] + 1).toByte() }
        val file = file(dispatchers, whole(other))
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertFalse(file.check(release))
        assertFalse(file.ready(release))
        assertEquals(emptyList(), folder.list()?.toList(), "nothing of it is left")
    }

    @Test
    fun a_file_of_a_wrong_size_is_refused_and_deleted() = runAppTest { dispatchers ->
        val short = file(dispatchers, whole(app.copyOf(app.size - 1)))
        assertEquals(Fetched.NoConnection, short.fetch(release) {}, "a file that ends early is not whole")
        assertFalse(short.check(release))
        assertEquals(emptyList(), folder.list()?.toList())

        val long = file(dispatchers, whole(app + ByteArray(10)))
        long.fetch(release) {}
        assertFalse(long.check(release), "what comes after the published size is not the file")
        assertEquals(emptyList(), folder.list()?.toList())
    }

    @Test
    fun a_file_signed_by_another_key_is_refused_and_deleted() = runAppTest { dispatchers ->
        signedByUs = false
        val file = file(dispatchers, whole(app))
        assertEquals(Fetched.Whole, file.fetch(release) {})
        assertFalse(file.check(release))
        assertFalse(file.ready(release))
        assertEquals(emptyList(), folder.list()?.toList())
    }

    @Test
    fun a_full_phone_is_said_before_anything_is_fetched() = runAppTest { dispatchers ->
        free = 100_000
        val file = file(dispatchers, whole(app))
        assertEquals(Fetched.NoSpace, file.fetch(release) {})
        assertEquals(emptyList<String?>(), asked)
    }

    @Test
    fun only_the_kept_versions_files_stay() = runAppTest { dispatchers ->
        val file = file(dispatchers, whole(app))
        file.fetch(release) {}
        file.check(release)
        File(folder, "albayt-1000.apk").writeBytes(ByteArray(10))
        File(folder, "albayt-999.apk.part").writeBytes(ByteArray(10))
        File(folder, "known.json").writeText("{}")
        file.clear(keep = release)
        assertEquals(setOf("albayt-1001.apk", "known.json"), folder.list()?.toSet())
        file.clear(keep = null)
        assertEquals(setOf("known.json"), folder.list()?.toSet(), "what the app remembers is not an app file")
    }

    private fun release(code: Int, bytes: ByteArray) = AppRelease(
        version = AppVersion(code, "0.1.1"),
        url = "https://example.org/albayt.apk",
        size = bytes.size.toLong(),
        sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) },
        notes = "",
        lowestAllowed = 0,
    )
}

private typealias Answer = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

/** The place sends all of [bytes], whatever was asked for. */
private fun whole(bytes: ByteArray): Answer = { respond(bytes, HttpStatusCode.OK) }

/** The place sends [bytes] from where the request's range starts, as a part. */
private fun MockRequestHandleScope.range(bytes: ByteArray, request: HttpRequestData): HttpResponseData {
    val from = request.headers[HttpHeaders.Range]!!.removePrefix("bytes=").removeSuffix("-").toInt()
    val rest = bytes.copyOfRange(from, bytes.size)
    val headers = headersOf(HttpHeaders.ContentRange, "bytes $from-${bytes.size - 1}/${bytes.size}")
    return respond(rest, HttpStatusCode.PartialContent, headers)
}

/** The place sends the first [cut] bytes, and once they have [arrived] the connection is lost. */
@OptIn(DelicateCoroutinesApi::class)
private fun MockRequestHandleScope.cutAfter(bytes: ByteArray, cut: Int, arrived: Deferred<Unit>): HttpResponseData {
    val channel = ByteChannel(autoFlush = true)
    GlobalScope.launch {
        channel.writeFully(bytes, 0, cut)
        channel.flush()
        arrived.await()
        channel.close(IOException("the connection was lost"))
    }
    return respond(channel, HttpStatusCode.OK)
}
