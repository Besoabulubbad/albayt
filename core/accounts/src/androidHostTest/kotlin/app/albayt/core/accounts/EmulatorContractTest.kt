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

    @AfterTest
    fun ended() = quiet.cancel()

    @Test
    fun the_session_the_account_the_owners_page_and_the_schedule_on_firebase_keep_every_promise_asked_of_them() {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        keepsEveryPromise()
    }

    private fun keepsEveryPromise() = runTest(timeout = 20.minutes) {
        val asked = RealtimeContract.askedOf(AREAS)
        val broken = RealtimeContract.failures(this) { EmulatorHouse(quiet) }
        assertTrue(broken.isEmpty(), "${broken.size} of ${asked.size} do not hold:\n" + broken.joinToString("\n"))
    }

    @Test
    fun the_promises_asked_are_the_ones_the_page_names() {
        // The seven of the session, the three of the account, the six of the owner's page, the service that cannot
        // be asked, the seven of the request to recite, its room and the pass into it with them, and the schedule's
        // three that need no live on air: a live set and a reminder kept, who sets one, and who changes and cancels
        // one. The other promise of the pass needs a live.
        assertEquals(PROMISES, RealtimeContract.askedOf(AREAS).size)
        assertEquals(AREAS, EmulatorHouse(quiet).areas, "the house says it has what is asked of it")
    }

    private companion object {
        val AREAS =
            setOf(Area.Session, Area.Account, Area.House, Area.Requests, Area.Schedule, Area.Voice)
        const val PROMISES = 27
    }
}
