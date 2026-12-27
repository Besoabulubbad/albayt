package app.albayt.core.update

import app.albayt.core.common.AppClock
import app.albayt.core.common.net
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The cycle of ADR 0041 over a fake place, a fake phone and a fake installer. */
class SelfUpdatesTest {

    private val running = AppVersion(1000, "0.1.0")
    private val next = release(1001, lowestAllowed = 900)
    private val after = release(1002, lowestAllowed = 900)

    private val place = Place()
    private val earlier = Place()
    private var chosen = false
    private val memory = Memory()
    private val phone = Phone()
    private val installer = FakeInstaller()

    private val clock = FixedClock(Instant.parse("2026-12-23T06:41:00Z"))

    private fun TestScope.updates(): SelfUpdates {
        val ports = UpdatePorts(place, memory, phone, installer, EarlyPlace(earlier) { chosen })
        return SelfUpdates(running, ports, backgroundScope, clock, ANDROID)
    }

    // The net under the update's own work (docs/specs/errors.md, version 1)

    @Test
    fun what_the_net_takes_under_the_update_says_it_failed_for_a_cause_the_app_did_not_expect() = runAppTest {
        // The scope as the app gives it: the net under it, which tells the update.
        lateinit var updates: SelfUpdates
        val net = net { updates.unexpected() }
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + net)
        val ports = UpdatePorts(place, memory, phone, installer, EarlyPlace(earlier) { chosen })
        updates = SelfUpdates(running, ports, scope, clock, ANDROID)
        // With nothing on offer there is nothing to say.
        updates.unexpected()
        assertEquals(UpdateState.UpToDate, updates.state.value)

        place.latest = next
        updates.check()
        phone.breaks = IllegalStateException("the fetched file cannot be read")
        expectingFailure { failures ->
            updates.download()
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("the fetched file cannot be read"), failures.seen.map { it.message })
        }
        val failed = UpdateState.Failed(next, required = false, failure = UpdateFailure.Unexpected)
        assertEquals(failed, updates.state.value, "the update has no screen: its state says that it failed, and why")

        // «أعد المحاولة» is a download like any other, and the scope lives on to run it.
        phone.breaks = null
        updates.download()
        testScheduler.advanceUntilIdle()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        scope.cancel()
    }

    // Learning of a version

    @Test
    fun a_newer_version_is_found_and_an_equal_or_older_one_is_not() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        assertEquals(CheckOutcome.UpToDate, updates.check())
        place.latest = release(999)
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value)

        place.latest = next
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
        assertEquals(next, memory.known(), "the found version is remembered")
        assertEquals(CheckOutcome.Known, updates.check(), "asking again finds nothing new")
    }

    @Test
    fun a_version_this_phones_android_cannot_run_is_never_offered_and_never_locks_it() = runAppTest {
        val updates = updates()
        place.latest = release(1001, lowestAllowed = 1001).copy(minSdk = ANDROID + 1)
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value)
        assertEquals(null, memory.known())

        val fits = release(1001).copy(minSdk = ANDROID)
        place.latest = fits
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(fits, required = false), updates.state.value)
    }

    @Test
    fun the_app_says_while_it_asks_and_when_it_last_asked() = runAppTest {
        val updates = updates()
        assertEquals(false, updates.checking.value)
        assertEquals(null, updates.lastCheck.value, "nothing was asked yet")

        val answer = place.hold()
        val asking = async { updates.check() }
        testScheduler.runCurrent()
        assertEquals(true, updates.checking.value)
        answer.complete(release(1000))
        assertEquals(CheckOutcome.UpToDate, asking.await())
        assertEquals(false, updates.checking.value)
        assertEquals(LastCheck(clock.now(), reached = true), updates.lastCheck.value)

        // A place that cannot be reached is a check that did not reach it, not a failed update.
        clock.instant += 20.minutes
        place.latest = null
        assertEquals(CheckOutcome.Unreachable, updates.check())
        assertEquals(LastCheck(clock.now(), reached = false), updates.lastCheck.value)
        assertEquals(UpdateState.UpToDate, updates.state.value)
    }

    @Test
    fun a_place_that_cannot_be_reached_changes_nothing() = runAppTest {
        val updates = updates()
        place.latest = next
        updates.check()
        place.latest = null
        assertEquals(CheckOutcome.Unreachable, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
    }

    @Test
    fun what_is_on_offer_only_moves_forward() = runAppTest {
        val updates = found(after)
        // The place answers late, with the version before, and then with the one that is running.
        place.latest = next
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)
        place.latest = release(1000)
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)
        assertEquals(after, memory.known())
    }

    // Early versions (ADR 0043)

    @Test
    fun the_earlier_place_is_asked_only_while_the_person_has_chosen_early_versions() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        earlier.latest = next
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(0, earlier.asked, "nobody is asked there unless they chose it")

        chosen = true
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
        assertEquals(1, earlier.asked)
    }

    @Test
    fun the_newer_of_the_two_places_is_offered() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = after
        earlier.latest = next
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value, "never behind everyone")
        assertEquals(false, memory.early())
    }

    @Test
    fun a_version_made_required_in_one_place_is_required_from_either() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = release(1001, lowestAllowed = 1001)
        earlier.latest = release(1002, lowestAllowed = 900)
        updates.check()
        assertEquals(
            UpdateState.Available(release(1002, lowestAllowed = 1001), required = true),
            updates.state.value,
        )
    }

    @Test
    fun leaving_early_versions_takes_back_what_was_heard_of_only_there() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = release(1000)
        earlier.latest = next
        updates.check()
        assertEquals(true, memory.early())
        val hold = phone.holdFetch()
        updates.download()
        testScheduler.runCurrent()

        chosen = false
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value)
        assertEquals(null, memory.known(), "nothing of it is remembered")
        assertEquals(null, phone.kept, "nothing of it is kept")
        hold.complete(Fetched.Whole)
        testScheduler.runCurrent()
        assertEquals(UpdateState.UpToDate, updates.state.value, "its download does not bring it back")
    }

    @Test
    fun it_is_taken_back_without_a_connection_and_after_a_restart() = runAppTest {
        memory.remember(next, early = true)
        place.latest = null
        earlier.latest = null
        val updates = updates()
        assertEquals(CheckOutcome.Unreachable, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value, "the person had left early versions")
        assertEquals(null, memory.known())
    }

    @Test
    fun leaving_early_versions_keeps_a_version_everyone_is_offered() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = release(1000)
        earlier.latest = next
        updates.check()
        // The version becomes the newest for everyone.
        place.latest = next
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(false, memory.early())

        chosen = false
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
    }

    @Test
    fun one_place_that_does_not_answer_never_takes_an_offer_back() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = next
        earlier.latest = after
        updates.check()
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)

        // The earlier place cannot be reached: the place everyone asks still names the version before.
        earlier.latest = null
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)

        // Neither can be reached.
        place.latest = null
        assertEquals(CheckOutcome.Unreachable, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)
    }

    @Test
    fun without_the_earlier_place_the_person_still_gets_what_everyone_gets() = runAppTest {
        chosen = true
        val updates = updates()
        earlier.latest = null
        place.latest = next
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
        assertEquals(false, memory.early())
    }

    @Test
    fun a_version_heard_of_while_the_place_everyone_asks_is_silent_counts_as_early_until_it_answers() = runAppTest {
        chosen = true
        val updates = updates()
        place.latest = null
        earlier.latest = next
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(true, memory.early())

        place.latest = next
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(false, memory.early(), "everyone is offered it now")
    }

    // Downloading and checking

    @Test
    fun a_download_shows_its_progress_and_is_ready_once_the_file_passes_its_checks() = runAppTest {
        val updates = found(next)
        val hold = phone.holdFetch()
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Downloading(next, required = false, fraction = 0f), updates.state.value)
        phone.progress(0.4f)
        assertEquals(UpdateState.Downloading(next, required = false, fraction = 0.4f), updates.state.value)
        hold.complete(Fetched.Whole)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(listOf(next), phone.checked)
    }

    @Test
    fun a_file_that_fails_its_checks_is_never_offered() = runAppTest {
        val updates = found(next)
        phone.passes = false
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.BadFile), updates.state.value)
        assertEquals(InstallStart.NotReady, updates.install())
        assertTrue(installer.installed.isEmpty())
    }

    @Test
    fun a_lost_connection_and_a_full_phone_are_said_and_trying_again_goes_on() = runAppTest {
        val updates = found(next)
        phone.fetches = ArrayDeque(listOf(Fetched.NoConnection, Fetched.NoSpace, Fetched.Whole))
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.NoConnection), updates.state.value)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.NoSpace), updates.state.value)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
    }

    @Test
    fun a_check_does_not_restart_the_download_of_the_same_version() = runAppTest {
        val updates = found(next)
        val hold = phone.holdFetch()
        updates.download()
        testScheduler.runCurrent()
        phone.progress(0.6f)
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Downloading(next, required = false, fraction = 0.6f), updates.state.value)
        hold.complete(Fetched.Whole)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
    }

    @Test
    fun a_newer_version_takes_the_place_of_the_one_being_fetched() = runAppTest {
        val updates = found(next)
        val hold = phone.holdFetch()
        updates.download()
        testScheduler.runCurrent()
        place.latest = after
        assertEquals(CheckOutcome.Found, updates.check())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value)
        hold.complete(Fetched.Whole)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Available(after, required = false), updates.state.value, "the old file is not offered")
        assertEquals(after, phone.kept, "only the newer version's file is kept")
    }

    // Installing

    @Test
    fun installing_waits_for_the_persons_leave_and_then_hands_over_the_checked_file() = runAppTest {
        val updates = found(next)
        assertEquals(InstallStart.NotReady, updates.install(), "nothing is here yet")
        updates.download()
        testScheduler.runCurrent()

        installer.allowed = false
        assertEquals(InstallStart.NeedsPermission, updates.install())
        assertTrue(installer.installed.isEmpty())
        updates.openInstallPermission()
        assertEquals(1, installer.permissionOpened)

        installer.allowed = true
        assertEquals(InstallStart.Started, updates.install())
        testScheduler.runCurrent()
        assertEquals(listOf(next), installer.installed)
    }

    @Test
    fun from_the_press_until_androids_installer_is_done_the_app_says_it_is_installing() = runAppTest {
        val updates = ready(next)
        assertNull(updates.installing.value)
        updates.install()
        assertNotNull(updates.installing.value, "said at once, before Android has done anything")
        testScheduler.runCurrent()
        assertNotNull(updates.installing.value, "and for as long as Android's installer has it")
        // The person closes Android's question.
        installer.end(InstallEnd.Declined)
        testScheduler.runCurrent()
        assertNull(updates.installing.value)
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value, "«ثبّت» is back")
    }

    @Test
    fun while_it_installs_it_holds_what_becomes_of_the_app_as_the_phone_stands_at_the_press() = runAppTest {
        val updates = ready(next)
        AfterInstall.entries.forEach { after ->
            installer.after = after
            updates.install()
            assertEquals(after, updates.installing.value, "said before Android closes the app")
            // The person turns the app's notifications off while Android asks: what was said is not changed under
            // their eyes, and the next press says it anew.
            installer.after = AfterInstall.entries.first { it != after }
            testScheduler.runCurrent()
            assertEquals(after, updates.installing.value)
            installer.end(InstallEnd.Declined)
            testScheduler.runCurrent()
        }
    }

    @Test
    fun an_install_that_stops_is_no_longer_installing() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.NoSpace)
        testScheduler.runCurrent()
        assertNull(updates.installing.value)
    }

    @Test
    fun a_press_that_cannot_start_is_not_installing() = runAppTest {
        val waiting = found(next)
        assertEquals(InstallStart.NotReady, waiting.install())
        assertNull(waiting.installing.value, "no checked file is here")
        val updates = ready(next)
        installer.allowed = false
        assertEquals(InstallStart.NeedsPermission, updates.install())
        assertNull(updates.installing.value, "Android's leave comes first")
    }

    @Test
    fun a_second_press_keeps_saying_it_is_installing_while_the_first_is_taken_back() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        // From the notification's «ثبّت», while the first question is still open.
        updates.install()
        testScheduler.runCurrent()
        assertEquals(1, installer.takenBack)
        assertNotNull(updates.installing.value, "the first one ending does not end the second")
        installer.end(InstallEnd.Declined)
        testScheduler.runCurrent()
        assertNull(updates.installing.value)
    }

    @Test
    fun an_install_the_person_declines_keeps_the_file_ready_and_can_be_asked_again() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Declined)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)

        // A question left unanswered is taken back when «ثبّت» is tapped again.
        updates.install()
        testScheduler.runCurrent()
        updates.install()
        testScheduler.runCurrent()
        assertEquals(listOf(next, next, next), installer.installed)
        assertEquals(1, installer.takenBack)
    }

    @Test
    fun an_install_with_no_room_says_so_and_trying_again_does_not_fetch_the_file_again() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.NoSpace)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.NoSpace), updates.state.value)

        val fetchedBefore = phone.fetched
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(fetchedBefore, phone.fetched, "the checked file was still here")
    }

    @Test
    fun a_file_android_will_not_take_is_deleted_and_fetched_anew() = runAppTest {
        val updates = ready(next)
        updates.install()
        testScheduler.runCurrent()
        installer.end(InstallEnd.Refused)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.BadFile), updates.state.value)
        assertEquals(null, phone.here, "the refused file is gone")

        val fetchedBefore = phone.fetched
        updates.download()
        testScheduler.runCurrent()
        assertEquals(fetchedBefore + 1, phone.fetched)
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
    }

    // «ثبّت» on the notification (U6)

    @Test
    fun install_asked_from_the_notification_is_passed_to_the_apps_screens_once() = runAppTest {
        val updates = ready(next)
        assertEquals(false, updates.installAsked.value)
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(true, updates.installAsked.value)
        assertTrue(installer.installed.isEmpty(), "asking installs nothing: the app's screens do, with their sheet")

        updates.installTaken()
        assertEquals(false, updates.installAsked.value)
    }

    @Test
    fun install_asked_in_a_process_that_has_just_started_first_finds_the_file_fetched_before() = runAppTest {
        memory.remember(next)
        phone.here = next
        place.latest = next
        val updates = updates()
        assertEquals(UpdateState.UpToDate, updates.state.value, "nothing is known in memory yet")
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(true, updates.installAsked.value)
        assertEquals(0, place.asked, "it reads what was known, and asks nowhere")

        // The check that follows finds the same version as known, and takes nothing back.
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(true, updates.installAsked.value)
    }

    @Test
    fun install_asked_without_a_checked_file_is_not_passed_on_and_never_waits_for_a_download() = runAppTest {
        // Known, but its file is not here.
        memory.remember(next)
        val updates = updates()
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
        assertEquals(false, updates.installAsked.value)

        // A download that ends later does not bring the old request back.
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(false, updates.installAsked.value)
    }

    @Test
    fun install_asked_while_the_file_still_comes_or_after_it_stopped_is_not_passed_on() = runAppTest {
        val updates = found(next)
        val hold = phone.holdFetch()
        updates.download()
        testScheduler.runCurrent()
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(false, updates.installAsked.value)

        hold.complete(Fetched.NoConnection)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(next, required = false, UpdateFailure.NoConnection), updates.state.value)
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(false, updates.installAsked.value)
    }

    @Test
    fun install_asked_while_a_check_reads_what_was_known_reads_it_only_once() = runAppTest {
        memory.remember(next)
        phone.here = next
        val answer = place.hold()
        val updates = updates()
        // The app opens from the notification: its first check and the request start together.
        val asking = async { updates.check() }
        updates.askInstall()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
        assertEquals(true, updates.installAsked.value, "it does not wait for the place to answer")
        assertEquals(1, memory.read)
        answer.complete(after)
        assertEquals(CheckOutcome.Found, asking.await())
        assertEquals(UpdateState.Available(after, required = false), updates.state.value, "a newer version still wins")
    }

    // A required update

    @Test
    fun a_version_below_the_lowest_allowed_makes_the_update_required_in_every_state() = runAppTest {
        val must = release(1001, lowestAllowed = 1001)
        val updates = found(must)
        assertEquals(UpdateState.Available(must, required = true), updates.state.value)
        phone.fetches = ArrayDeque(listOf(Fetched.NoConnection, Fetched.Whole))
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Failed(must, required = true, UpdateFailure.NoConnection), updates.state.value)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(must, required = true), updates.state.value)
    }

    @Test
    fun a_required_update_holds_after_a_restart_and_without_a_connection() = runAppTest {
        val must = release(1001, lowestAllowed = 1001)
        memory.remember(must)
        place.latest = null
        val updates = updates()
        assertEquals(CheckOutcome.Unreachable, updates.check())
        assertEquals(UpdateState.Available(must, required = true), updates.state.value)
    }

    // What a start finds

    @Test
    fun a_start_finds_the_checked_file_that_was_fetched_before() = runAppTest {
        memory.remember(next)
        phone.here = next
        place.latest = next
        val updates = updates()
        assertEquals(CheckOutcome.Known, updates.check(), "a version found before a restart is not found anew")
        assertEquals(UpdateState.Ready(next, required = false), updates.state.value)
    }

    @Test
    fun after_the_update_is_installed_its_file_and_its_notice_are_gone() = runAppTest {
        memory.remember(release(1000))
        phone.here = release(1000)
        place.latest = release(1000)
        val updates = updates()
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value)
        assertEquals(null, phone.here, "the installed version's file is deleted")
    }

    private suspend fun TestScope.ready(release: AppRelease): SelfUpdates {
        val updates = found(release)
        updates.download()
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(release, required = false), updates.state.value)
        return updates
    }

    private suspend fun TestScope.found(release: AppRelease): SelfUpdates {
        val updates = updates()
        place.latest = release
        updates.check()
        return updates
    }

    private fun release(code: Int, lowestAllowed: Int = 0) = AppRelease(
        version = AppVersion(code, "0.1.${code - 1000}"),
        url = "https://example.org/albayt-$code.apk",
        size = 1_000,
        sha256 = "a".repeat(64),
        notes = "",
        lowestAllowed = lowestAllowed,
    )

    /** A published place: it answers with [latest], at once or when the answer it [hold]s is given. */
    private class Place(var latest: AppRelease? = null) : ReleaseFeed {
        private var held: CompletableDeferred<AppRelease?>? = null
        var asked = 0

        fun hold() = CompletableDeferred<AppRelease?>().also { held = it }

        override suspend fun latest(): AppRelease? {
            asked++
            return held?.also { held = null }?.await() ?: latest
        }
    }

    private class FixedClock(var instant: Instant) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = instant
    }

    private class Memory : UpdateMemory {
        private var known: AppRelease? = null
        private var early = false

        /** How many times what was known was read. */
        var read = 0
        override suspend fun known(): AppRelease? {
            read++
            return known
        }
        override suspend fun early(): Boolean = early
        override suspend fun remember(release: AppRelease, early: Boolean) {
            known = release
            this.early = early
        }
        override suspend fun forget() {
            known = null
            early = false
        }
    }

    /** The phone's storage: [here] is the checked file it holds; a fetch ends as [fetches] says, or when let go. */
    private class Phone : AppFile {
        var here: AppRelease? = null
        var kept: AppRelease? = null
        var passes = true
        var fetches = ArrayDeque<Fetched>()
        var fetched = 0
        val checked = mutableListOf<AppRelease>()
        private var held: CompletableDeferred<Fetched>? = null
        private var report: (Float) -> Unit = {}

        fun holdFetch() = CompletableDeferred<Fetched>().also { held = it }
        fun progress(fraction: Float) = report(fraction)

        override suspend fun ready(release: AppRelease): Boolean = here == release

        override suspend fun fetch(release: AppRelease, progress: (Float) -> Unit): Fetched {
            report = progress
            fetched++
            return held?.await() ?: fetches.removeFirstOrNull() ?: Fetched.Whole
        }

        /** While set, the fetched file cannot be read to be checked: it throws this. */
        var breaks: Exception? = null

        override suspend fun check(release: AppRelease): Boolean {
            breaks?.let { throw it }
            checked += release
            if (passes) here = release
            return passes
        }

        override suspend fun clear(keep: AppRelease?) {
            kept = keep
            if (here != keep) here = null
        }
    }

    /** Android's installer: each hand-over waits for its end, as the real one waits for the person's answer. */
    private class FakeInstaller : Installer {
        var allowed = true
        var after = AfterInstall.OpensAgain
        var permissionOpened = 0
        var takenBack = 0
        val installed = mutableListOf<AppRelease>()
        private var waiting = CompletableDeferred<InstallEnd>()

        fun end(end: InstallEnd) = waiting.complete(end)

        override fun allowed() = allowed
        override fun after() = after
        override fun openPermission() {
            permissionOpened++
        }
        override suspend fun install(release: AppRelease): InstallEnd {
            installed += release
            waiting = CompletableDeferred()
            try {
                return waiting.await()
            } catch (e: CancellationException) {
                takenBack++
                throw e
            }
        }
    }

    private companion object {
        const val ANDROID = 30
    }
}
