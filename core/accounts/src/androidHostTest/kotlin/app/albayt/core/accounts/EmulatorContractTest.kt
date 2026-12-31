package app.albayt.core.accounts

import app.albayt.core.testing.Area
import app.albayt.core.testing.RealtimeContract
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.net.InetSocketAddress
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * The seam's contract, asked of the session, the account and the owner's page on Firebase (docs/specs/realtime.md,
 * "The contract"): Firebase's own Android library and the app's own requests to the functions, against the emulator
 * suite. The only thing replaced is Google's sheet, by the emulator's made-up sign-in. What one phone changed
 * reaches another at its next return to the app, which the house makes happen after each change
 * (`EmulatorHouse.Returning`); and a phone nobody is signed in on is told of nothing (`tellsVisitors`).
 *
 * The main thread runs by itself, as on a phone: Firebase's library answers through it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorContractTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var sink: HttpServer? = null

    @AfterTest
    fun ended() {
        sink?.stop(0)
        quiet.cancel()
    }

    @Test
    fun the_whole_seam_on_firebase_keeps_every_promise_of_the_contract() {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        // Cloud Messaging, which takes every word: a line is sent only where it is taken.
        val port = System.getenv("TRIAL_SINK")?.substringAfterLast(':')?.toIntOrNull() ?: SINK_PORT
        sink = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0).apply {
            createContext("/") { exchange ->
                exchange.requestBody.readBytes()
                exchange.sendResponseHeaders(OK, SENT.size.toLong())
                exchange.responseBody.use { it.write(SENT) }
            }
            start()
        }
        keepsEveryPromise()
    }

    private fun keepsEveryPromise() = runTest(timeout = 20.minutes) {
        val asked = RealtimeContract.askedOf(AREAS)
        val broken = RealtimeContract.failures(this) { EmulatorHouse(quiet) }
        assertTrue(broken.isEmpty(), "${broken.size} of ${asked.size} do not hold:\n" + broken.joinToString("\n"))
    }

    @Test
    fun the_promises_asked_are_the_ones_the_page_names() {
        // Every promise of the contract, since a live is on Firebase too: the whole of the seam but what this phone
        // is told of its account, which the contract has no promise of yet.
        assertEquals(PROMISES, RealtimeContract.askedOf(AREAS).size)
        assertEquals(AREAS, EmulatorHouse(quiet).areas, "the house says it has what is asked of it")
    }

    private companion object {
        val AREAS = Area.entries.toSet()
        const val PROMISES = 43
        const val SINK_PORT = 9311
        const val OK = 200
        val SENT = "sent".toByteArray()
    }
}
