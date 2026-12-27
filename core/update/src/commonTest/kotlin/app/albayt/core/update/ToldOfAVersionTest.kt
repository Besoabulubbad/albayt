package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The word that a version was published (ADR 0049), which may reach the phone before the fixed addresses name it. */
class ToldOfAVersionTest {

    private val next = release(1001, lowestAllowed = 900)
    private val after = release(1002, lowestAllowed = 900)

    private val place = Place()
    private val earlier = Place()
    private val own = Own()
    private var chosen = false
    private val memory = Memory()

    private fun TestScope.updates(): SelfUpdates {
        val ports = UpdatePorts(place, memory, Phone(), FakeInstaller(), EarlyPlace(earlier) { chosen }, own)
        val clock = FixedClock(Instant.parse("2026-12-27T12:46:07Z"))
        return SelfUpdates(AppVersion(1000, "0.1.0"), ports, backgroundScope, clock, android = 36)
    }

    @Test
    fun told_of_a_version_its_own_address_is_asked_when_the_places_do_not_name_it_yet() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        own.versions = listOf(next)
        assertEquals(CheckOutcome.Found, updates.check(Told(1001, everyone = true)))
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
        assertEquals(false, memory.early(), "the word went to everyone")
        // The place everyone asks still names the version before, a minute later: the offer stands.
        assertEquals(CheckOutcome.Known, updates.check())
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
    }

    @Test
    fun the_own_address_is_not_asked_when_a_place_names_the_version_nor_without_a_word() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        own.versions = listOf(next)
        assertEquals(CheckOutcome.UpToDate, updates.check())
        place.latest = next
        assertEquals(CheckOutcome.Found, updates.check(Told(1001, everyone = true)))
        assertEquals(emptyList(), own.asked)
    }

    @Test
    fun the_word_to_early_versions_says_nothing_to_a_person_who_has_left_them() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        own.versions = listOf(next)
        assertEquals(CheckOutcome.UpToDate, updates.check(Told(1001, everyone = false)))
        assertEquals(emptyList(), own.asked)

        chosen = true
        earlier.latest = release(1000)
        assertEquals(CheckOutcome.Found, updates.check(Told(1001, everyone = false)))
        assertEquals(true, memory.early(), "only early versions have it, and leaving them takes it back")
        chosen = false
        assertEquals(CheckOutcome.UpToDate, updates.check())
        assertEquals(UpdateState.UpToDate, updates.state.value)
    }

    @Test
    fun an_own_address_that_is_silent_or_names_another_version_changes_nothing() = runAppTest {
        val updates = updates()
        place.latest = release(1000)
        assertEquals(CheckOutcome.UpToDate, updates.check(Told(1001, everyone = true)))
        own.versions = listOf(after)
        own.answersWith = after
        assertEquals(CheckOutcome.UpToDate, updates.check(Told(1001, everyone = true)))
        assertEquals(UpdateState.UpToDate, updates.state.value)
    }

    @Test
    fun told_of_a_version_while_no_place_answers_its_own_address_is_enough() = runAppTest {
        val updates = updates()
        place.latest = null
        own.versions = listOf(next)
        assertEquals(CheckOutcome.Found, updates.check(Told(1001, everyone = true)))
        assertEquals(UpdateState.Available(next, required = false), updates.state.value)
    }

    @Test
    fun a_version_required_by_the_place_everyone_asks_is_required_when_it_is_read_at_its_own_address() = runAppTest {
        val updates = updates()
        place.latest = release(1001, lowestAllowed = 1001)
        own.versions = listOf(after)
        updates.check(Told(1002, everyone = true))
        assertEquals(
            UpdateState.Available(after.copy(lowestAllowed = 1001), required = true),
            updates.state.value,
        )
    }

    private fun release(code: Int, lowestAllowed: Int = 0) = AppRelease(
        version = AppVersion(code, "0.1.${code - 1000}"),
        url = "https://example.org/albayt-$code.apk",
        size = 1_000,
        sha256 = "a".repeat(64),
        notes = "",
        lowestAllowed = lowestAllowed,
    )
}
