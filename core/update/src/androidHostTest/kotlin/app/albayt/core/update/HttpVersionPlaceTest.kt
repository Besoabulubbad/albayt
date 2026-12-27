package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A version's small file is read at the version's own address, whose name is made from its number (ADR 0049). */
class HttpVersionPlaceTest {

    private val asked = mutableListOf<String>()

    @Test
    fun a_version_is_asked_for_by_its_own_name() = runAppTest { dispatchers ->
        val release = AppRelease(AppVersion(19_001, "0.19.1"), "https://example.org/a.apk", 10, "b".repeat(64), "", 0)
        val client = HttpClient(
            MockEngine { request ->
                asked += request.url.toString()
                if ("v0.19.1/" in request.url.toString()) {
                    respond(ReleaseFile.write(release))
                } else {
                    respond("", HttpStatusCode.NotFound)
                }
            },
        )
        val place = HttpVersionPlace(client, "https://example.org/download/v{version}/latest.json", dispatchers)
        assertEquals(release, place.version(19_001))
        assertNull(place.version(20_000), "a version that is not published")
        assertNull(place.version(1_002_013))
        assertEquals(
            listOf("0.19.1", "0.20.0", "1.2.13").map { "https://example.org/download/v$it/latest.json" },
            asked,
        )
    }
}
