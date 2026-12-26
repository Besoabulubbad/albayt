package app.albayt.core.accounts

import app.albayt.core.testing.Area
import app.albayt.core.testing.RealtimeContract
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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * The seam's contract, asked of the session and the account on Firebase (docs/specs/realtime.md, "The contract"):
 * Firebase's own Android library and the app's own requests to the functions, against the emulator suite. The only
 * thing replaced is Google's sheet, by the emulator's made-up sign-in.
 *
 * The main thread runs by itself, as on a phone: Firebase's library answers through it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorContractTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterTest
    fun ended() = quiet.cancel()

    @Test
    fun the_session_and_the_account_on_firebase_keep_every_promise_asked_of_them() {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        keepsEveryPromise()
    }

    private fun keepsEveryPromise() = runTest(timeout = 10.minutes) {
        val asked = RealtimeContract.askedOf(AREAS)
        val broken = RealtimeContract.failures(this) { EmulatorHouse(quiet) }
        assertTrue(broken.isEmpty(), "${broken.size} of ${asked.size} do not hold:\n" + broken.joinToString("\n"))
    }

    @Test
    fun the_promises_asked_are_the_ones_the_page_names() {
        // The seven of the session, the three of the account, the service that cannot be asked, and six of the
        // seven of the request to recite: the seventh is its room, which needs the voice.
        assertEquals(PROMISES, RealtimeContract.askedOf(AREAS).size)
    }

    private companion object {
        const val PROMISES = 17
        val AREAS = setOf(Area.Session, Area.Account, Area.Requests)
    }
}
