package app.albayt.core.firebase

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FirebaseSinkTest {

    private val counting = FakeCounting()
    private val waiting = FakeWaiting()

    @Test
    fun `events and properties and the switch go to firebase as they are`() = runTest {
        val sink = sink(asked = { true })
        sink.log("locked_tap", mapOf("place" to "diyaa"))
        sink.setUserProperty("theme", "dark")
        sink.setCollectionEnabled(true)

        assertEquals(listOf("locked_tap" to mapOf<String, Any>("place" to "diyaa")), counting.logged)
        assertEquals(listOf("theme" to "dark"), counting.properties)
        assertEquals(listOf(true), counting.enabled)
    }

    @Test
    fun `a crash kept while the switch was off is deleted and never sent when it is turned on again`() = runTest {
        val sink = sink(asked = { true })
        // The app starts with the switch off: whatever waits is deleted.
        sink.setCollectionEnabled(false)
        assertEquals(1, counting.crashReportsDropped)
        // Turned on from off: deleted again before collection starts, so nothing from the time it was off is sent.
        sink.setCollectionEnabled(true)
        assertEquals(2, counting.crashReportsDropped)
        assertEquals(listOf("drop", "off", "drop", "on"), counting.order)
    }

    @Test
    fun `a crash from a time the switch was on is kept for sending when the app next starts`() = runTest {
        val sink = sink(asked = { true })
        counting.crashReportsOn = true
        sink.setCollectionEnabled(true)
        assertEquals(0, counting.crashReportsDropped)
    }

    @Test
    fun `a forgetting cut short when the app closed is finished at the next start`() = runTest {
        waiting.owed = true
        counting.install = INSTALL
        val asked = mutableListOf<String>()

        sink(asked = {
            asked += it
            true
        })
        testScheduler.advanceUntilIdle()

        assertEquals(1, counting.forgotten)
        assertEquals(listOf(INSTALL), asked)
        assertFalse(waiting.owed)
    }

    @Test
    fun `forgetting drops what waits on the phone and asks once for the install to be deleted`() = runTest {
        val asked = mutableListOf<String>()
        val sink = sink(asked = {
            asked += it
            true
        })
        counting.install = INSTALL

        sink.forgetThisPhone()
        testScheduler.advanceUntilIdle()

        assertEquals(1, counting.forgotten)
        assertEquals(listOf(INSTALL), asked)
        assertTrue(waiting.all().isEmpty(), "the number is dropped once the request is answered")
    }

    @Test
    fun `an install that could not be asked for waits and is asked for when the app next starts`() = runTest {
        val first = sink(asked = { false })
        counting.install = INSTALL
        first.forgetThisPhone()
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(INSTALL), waiting.all())

        val asked = mutableListOf<String>()
        sink(asked = {
            asked += it
            true
        })
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(INSTALL), asked)
        assertTrue(waiting.all().isEmpty())
    }

    @Test
    fun `with no install there is nothing to ask for`() = runTest {
        val asked = mutableListOf<String>()
        val sink = sink(asked = {
            asked += it
            true
        })
        counting.install = null

        sink.forgetThisPhone()
        testScheduler.advanceUntilIdle()

        assertEquals(1, counting.forgotten)
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `only an install's number is ever kept or sent`() = runTest {
        val asked = mutableListOf<String>()
        val sink = sink(asked = {
            asked += it
            true
        })
        counting.install = "not a number"

        sink.forgetThisPhone()
        testScheduler.advanceUntilIdle()

        assertTrue(asked.isEmpty())
        assertTrue(waiting.all().isEmpty())
    }

    @Test
    fun `the request holds the install's number and nothing else`() = runTest {
        var body = ""
        val client = HttpClient(
            MockEngine { request ->
                body = request.body.toByteArray().decodeToString()
                respond("""{"result":{}}""")
            },
        )

        assertTrue(InstallForgetter(client)(INSTALL))
        assertEquals("""{"data":{"install":"$INSTALL"}}""", body)
    }

    @Test
    fun `only a request the function has taken counts as asked`() = runTest {
        fun answering(status: HttpStatusCode) = InstallForgetter(HttpClient(MockEngine { respond("", status) }))

        assertFalse(answering(HttpStatusCode.InternalServerError)(INSTALL))
        assertFalse(answering(HttpStatusCode.TooManyRequests)(INSTALL))
        // A refusal means the phone and the function disagree, not that anything was deleted.
        assertFalse(answering(HttpStatusCode.BadRequest)(INSTALL))
        assertFalse(answering(HttpStatusCode.NotFound)(INSTALL))
        assertFalse(InstallForgetter(HttpClient(MockEngine { throw IOException("offline") }))(INSTALL))
        assertFalse(InstallForgetter(HttpClient(MockEngine { error("anything else") }))(INSTALL))
    }

    private fun TestScope.sink(asked: suspend (String) -> Boolean) = FirebaseSink(counting, waiting, asked, this)

    private class FakeCounting : Counting {
        val logged = mutableListOf<Pair<String, Map<String, Any>>>()
        val properties = mutableListOf<Pair<String, String>>()
        val enabled = mutableListOf<Boolean>()
        val order = mutableListOf<String>()
        var forgotten = 0
        var crashReportsDropped = 0
        var install: String? = null
        override var crashReportsOn = false

        override fun log(name: String, params: Map<String, Any>) {
            logged += name to params
        }

        override fun setProperty(name: String, value: String) {
            properties += name to value
        }

        override fun setEnabled(enabled: Boolean) {
            this.enabled += enabled
            order += if (enabled) "on" else "off"
            crashReportsOn = enabled
        }

        override fun dropCrashReports() {
            crashReportsDropped++
            order += "drop"
        }

        override fun forget(taken: (install: String?) -> Unit) {
            forgotten++
            taken(install)
        }
    }

    private class FakeWaiting : WaitingInstalls {
        private val kept = mutableSetOf<String>()
        override var owed = false
        override fun all(): Set<String> = kept.toSet()
        override fun add(install: String) {
            kept += install
        }
        override fun remove(install: String) {
            kept -= install
        }
    }

    private companion object {
        const val INSTALL = "0123456789abcdef0123456789abcdef"
    }
}
