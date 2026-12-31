package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * Why an update stopped, said as its own cause (docs/specs/errors.md, version 8): a place that refuses the file is
 * not the phone's connection, an install the phone blocked is not silence, and a file Android will not take is not
 * a file that failed its check.
 */
class WhyAnUpdateStoppedTest {

    private val next = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt-1001.apk",
        size = 1_000,
        sha256 = "a".repeat(64),
        notes = "",
        lowestAllowed = 900,
    )

    private val place = Place()
    private val phone = Phone()
    private val installer = FakeInstaller()

    private suspend fun TestScope.found(release: AppRelease): SelfUpdates {
        val ports = UpdatePorts(place, Memory(), phone, installer)
        val clock = FixedClock(Instant.parse("2026-12-31T06:41:00Z"))
        val updates = SelfUpdates(AppVersion(1000, "0.1.0"), ports, backgroundScope, clock, android = 36)
        place.latest = release
        updates.check()
        return updates
    }

    private suspend fun TestScope.ready(release: AppRelease): SelfUpdates {
        val updates = found(release)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(release, required = false), updates.state.value)
        return updates
    }

    @Test
    fun a_file_android_will_not_take_is_kept_and_never_fetched_again_for_nothing() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Refused)
        testScheduler.runCurrent()
        // It passed its checks: it is the published file, and "it did not pass its check" would be untrue.
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.Unexpected), updates.state.value)
        assertEquals(next, phone.here, "the checked file stays")

        val fetchedBefore = phone.fetched
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(fetchedBefore, phone.fetched, "the same file is not fetched to end the same way")
    }

    @Test
    fun an_install_the_phone_blocked_says_so_and_the_way_on_is_to_install_again() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Blocked)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.Blocked), updates.state.value)
        assertFalse(updates.installing.value)
        assertEquals(next, phone.here, "the checked file stays")

        // «ثبّت» from the blocked line hands the same file over again, with nothing fetched.
        val fetchedBefore = phone.fetched
        assertEquals(InstallStart.Started, updates.install())
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value, "the line says what is under way")
        assertTrue(updates.installing.value)
        testScheduler.runCurrent()
        assertEquals(listOf(next, next), installer.installed)
        assertEquals(fetchedBefore, phone.fetched)

        // Blocked again, it says so again; and a press that comes by the old way of trying again finds the file.
        installer.end(InstallEnd.Blocked)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.Blocked), updates.state.value)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(fetchedBefore, phone.fetched)
    }

    @Test
    fun install_asked_from_the_notification_of_a_blocked_install_reaches_the_screens() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Blocked)
        testScheduler.runCurrent()
        updates.askInstall()
        testScheduler.runCurrent()
        assertTrue(updates.installAsked.value)
    }

    @Test
    fun an_install_the_phone_blocked_still_asks_for_the_leave_to_install_when_it_was_taken_away() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Blocked)
        testScheduler.runCurrent()
        installer.allowed = false
        assertEquals(InstallStart.NeedsPermission, updates.install())
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.Blocked), updates.state.value)
    }

    @Test
    fun no_other_failure_can_be_installed_from() = runAppTest {
        val updates = found(next)
        for (end in Fetched.entries - Fetched.Whole) {
            phone.fetches = ArrayDeque(listOf(end))
            updates.download()
            testScheduler.runCurrent()
            assertTrue(updates.state.value is UpdateState.Failed, "$end")
            assertEquals(InstallStart.NotReady, updates.install(), "$end")
        }
        assertTrue(installer.installed.isEmpty())
    }

    @Test
    fun each_way_a_fetch_ends_is_said_as_its_own_cause() = runAppTest {
        val said = mapOf(
            Fetched.NoConnection to UpdateFailure.NoConnection,
            Fetched.NoSpace to UpdateFailure.NoSpace,
            Fetched.Service to UpdateFailure.Service,
            Fetched.NotTheFile to UpdateFailure.BadFile,
            Fetched.NotWritten to UpdateFailure.Unexpected,
        )
        assertEquals(Fetched.entries.toSet() - Fetched.Whole, said.keys, "every end has its cause")
        val updates = found(next)
        for ((end, cause) in said) {
            phone.fetches = ArrayDeque(listOf(end))
            updates.download()
            testScheduler.runCurrent()
            assertEquals(UpdateState.Failed(next, required = false, cause), updates.state.value, "$end")
        }
        assertTrue(phone.checked.isEmpty(), "a file that is not whole is not checked")
    }
}
