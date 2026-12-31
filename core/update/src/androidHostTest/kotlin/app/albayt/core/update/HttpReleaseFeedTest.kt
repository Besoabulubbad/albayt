package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The small file is read from its place; anything else is no answer. What was learned is kept as that same file. */
class HttpReleaseFeedTest {

    private val release =
        AppRelease(AppVersion(1001, "0.1.1"), "https://example.org/a.apk", 10, "b".repeat(64), "", 1000)
    private val asked = mutableListOf<String>()

    private fun feed(dispatchers: TestDispatcherProvider, answer: MockRequestHandleScope.() -> HttpResponseData) =
        HttpReleaseFeed(
            HttpClient(
                MockEngine { request ->
                    asked += request.url.toString()
                    answer()
                },
            ),
            "https://example.org/latest.json",
            dispatchers,
        )

    @Test
    fun the_published_file_is_read_from_its_place() = runAppTest { dispatchers ->
        assertEquals(FeedAnswer.Named(release), feed(dispatchers) { respond(ReleaseFile.write(release)) }.latest())
        assertEquals(listOf("https://example.org/latest.json"), asked)
    }

    @Test
    fun a_place_that_answers_with_anything_else_is_told_apart_from_one_not_reached() = runAppTest { dispatchers ->
        val notIt = FeedAnswer.NotTheFile
        listOf(HttpStatusCode.NotFound, HttpStatusCode.InternalServerError).forEach { status ->
            assertEquals(notIt, feed(dispatchers) { respond("", status) }.latest(), "$status")
        }
        assertEquals(notIt, feed(dispatchers) { respond("<html>busy</html>") }.latest(), "another page answered")
        assertEquals(notIt, feed(dispatchers) { respond("{}") }.latest(), "a file with every field missing")
        assertEquals(notIt, feed(dispatchers) { respond("x".repeat(100_000)) }.latest(), "far larger than the file")
        val endless = feed(dispatchers) { respond(ByteReadChannel(ByteArray(100_000) { '1'.code.toByte() })) }
        assertEquals(notIt, endless.latest(), "far larger than the file, with no length said")
        val cut = feed(dispatchers) { throw IOException("no connection") }
        assertEquals(FeedAnswer.NoConnection, cut.latest(), "no connection")
    }

    @Test
    fun what_was_learned_is_remembered_across_starts() = runAppTest { dispatchers ->
        val folder: File = Files.createTempDirectory("update").toFile().goesWithTheTests()
        assertNull(FileUpdateMemory(folder, dispatchers).known())
        FileUpdateMemory(folder, dispatchers).remember(release)
        assertEquals(release, FileUpdateMemory(folder, dispatchers).known())
        val newer = release.copy(version = AppVersion(1002, "0.1.2"))
        FileUpdateMemory(folder, dispatchers).remember(newer)
        assertEquals(newer, FileUpdateMemory(folder, dispatchers).known())
        File(folder, "known.json").writeText("half a fi")
        assertNull(FileUpdateMemory(folder, dispatchers).known(), "a broken file is no memory")
    }

    @Test
    fun where_a_version_was_heard_of_is_remembered_with_it_and_forgotten_with_it() = runAppTest { dispatchers ->
        val folder: File = Files.createTempDirectory("update").toFile().goesWithTheTests()
        assertEquals(false, FileUpdateMemory(folder, dispatchers).early())
        FileUpdateMemory(folder, dispatchers).remember(release, early = true)
        assertEquals(true, FileUpdateMemory(folder, dispatchers).early())
        assertEquals(release, FileUpdateMemory(folder, dispatchers).known())

        // Everyone is offered it now.
        FileUpdateMemory(folder, dispatchers).remember(release)
        assertEquals(false, FileUpdateMemory(folder, dispatchers).early())

        FileUpdateMemory(folder, dispatchers).remember(release, early = true)
        FileUpdateMemory(folder, dispatchers).forget()
        assertNull(FileUpdateMemory(folder, dispatchers).known())
        assertEquals(false, FileUpdateMemory(folder, dispatchers).early())
        assertEquals(emptyList(), folder.list().orEmpty().toList(), "nothing is left in the folder")
    }
}
