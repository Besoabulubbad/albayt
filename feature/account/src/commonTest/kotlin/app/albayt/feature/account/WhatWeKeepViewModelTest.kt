package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.UsageStore
import app.albayt.core.domain.UsageCounting
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.NoAppUpdates
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** «ما نحفظه عنك» (design v10 A9): the switch of usage counts as a person turns it. */
class WhatWeKeepViewModelTest {

    private class Prefs : PreferencesRepository {
        val kept = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = kept.map { it[key] }

        override suspend fun put(key: String, value: String) {
            kept.value += key to value
        }

        override suspend fun remove(key: String) {
            kept.value -= key
        }
    }

    private val sent = RecordingSink()
    private val prefs = Prefs()

    /** Over a build with no service, as every published build is, unless the test gives a [session]. */
    private fun viewModel(
        sink: RecordingSink = sent,
        updates: AppUpdates = NoAppUpdates(AppVersion(1000, "1.0")),
        session: Session = NoService.session,
        notices: Notices = NoService.notices,
        schedule: Schedule = NoService.schedule,
    ) = WhatWeKeepViewModel(
        UsageCounting(Analytics(sink), UsageStore(prefs, FakeKeptApart())),
        updates,
        session,
        notices,
        schedule,
    )

    // ---- The lives' reminders, and a live the person set: a row each, only while the service keeps it

    @Test
    fun a_reminder_and_a_live_the_person_set_have_their_rows_only_while_they_are_kept() = runAppTest {
        val built = viewModel().state.value
        assertFalse(built.remindersKept || built.livesKept, "a build with no service keeps neither")
        val house = StandInHouse()
        val phone = house.phone("this-phone")
        val viewModel = viewModel(session = phone.session, notices = phone.notices, schedule = phone.schedule)
        phone.signInAs(Cast.sara)
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.remindersKept || viewModel.state.value.livesKept)
        // «ذكّرني»: kept with the account from the answer on, and gone when it is taken back.
        phone.schedule.remind(house.scriptedLive, on = true)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.remindersKept)
        assertFalse(viewModel.state.value.livesKept, "a member set no live")
        phone.schedule.remind(house.scriptedLive, on = false)
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.remindersKept)
        // Nothing of the person before is said to the next: a reciter has the row of the live he set, and no other.
        phone.schedule.remind(house.scriptedLive, on = true)
        phone.session.signOut()
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.remindersKept || viewModel.state.value.livesKept)
        phone.signInAs(Cast.reciter)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.livesKept)
        assertFalse(viewModel.state.value.remindersKept)
        // Taken off the schedule, nothing of it is kept, and the row goes.
        phone.schedule.cancel(house.scriptedLive)
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.livesKept)
    }

    // ---- The phone's address: a row only while the service holds it

    @Test
    fun the_phones_address_has_its_row_only_while_the_service_holds_it() = runAppTest {
        assertFalse(viewModel().state.value.addressKept, "a build with no service keeps no address")
        val phone = StandInHouse().phone("this-phone")
        val viewModel = viewModel(session = phone.session, notices = phone.notices)
        assertFalse(viewModel.state.value.addressKept, "nobody is signed in")
        phone.signInAs(Cast.sara)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.addressKept, "told of the account: the address is kept with it")
        // A page made anew says so from its first frame.
        assertTrue(viewModel(session = phone.session, notices = phone.notices).state.value.addressKept)
        // Turned off, it is taken back at once; and a phone that does not let the app notify gives none.
        phone.notices.want(false)
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.addressKept)
        phone.notices.want(true)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.addressKept)
        phone.allowsNotices = false
        phone.notices.leaveAnswered()
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.addressKept)
        phone.allowsNotices = true
        phone.notices.leaveAnswered()
        phone.session.signOut()
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.addressKept)
    }

    // ---- Whom the page is for

    @Test
    fun with_no_service_the_page_speaks_of_no_account_and_of_no_role() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(WhatWeKeepUiState(counts = true, counting = true), viewModel.state.value)
        assertFalse(viewModel.state.value.signedIn)
        assertFalse(viewModel.state.value.holdsRole)
    }

    @Test
    fun a_signed_in_person_is_shown_what_the_service_keeps_and_a_visitor_is_not() = runAppTest {
        val phone = StandInHouse().phone("this-phone")
        val viewModel = viewModel(session = phone.session)
        assertFalse(viewModel.state.value.signedIn, "a visitor, in a build that has a way in")
        phone.signInAs(Cast.sara)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.signedIn)
        assertFalse(viewModel.state.value.holdsRole, "a member holds no role, and has the switch")
        phone.session.signOut()
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.signedIn)
    }

    @Test
    fun every_person_who_holds_a_role_has_the_line_in_the_switchs_place_from_the_first_frame() = runAppTest {
        val house = StandInHouse()
        Cast.everyone.forEach { one ->
            val phone = house.phone("phone-of-${one.id.value}")
            phone.signInAs(one)
            val state = viewModel(session = phone.session).state.value
            assertTrue(state.signedIn, one.id.value)
            assertEquals(one.role != Role.Member, state.holdsRole, "${one.id.value}, ${one.role}")
        }
    }

    @Test
    fun a_role_given_while_the_page_is_open_takes_the_switch_away_and_a_role_taken_brings_it_back() = runAppTest {
        val house = StandInHouse()
        val phone = house.phone("this-phone")
        phone.signInAs(Cast.sara)
        val viewModel = viewModel(session = phone.session)
        val owner = house.phone("the-owner").apply { signInAs(Cast.owner) }
        owner.house.setRole(PersonId("sara"), Role.Moderator)
        testScheduler.runCurrent()
        assertTrue(viewModel.state.value.holdsRole)
        owner.house.setRole(PersonId("sara"), Role.Member)
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.holdsRole)
    }

    // ---- The switch

    @Test
    fun only_the_app_that_updates_itself_and_has_firebase_says_it_is_told_of_new_versions() = runAppTest {
        val selfUpdating = object : AppUpdates by NoAppUpdates(AppVersion(1000, "1.0")) {
            override val supported = true
        }
        assertFalse(viewModel().state.value.told, "the store's copy is updated by its store")
        assertTrue(viewModel(updates = selfUpdating).state.value.told)
        assertFalse(viewModel(RecordingSink(counts = false), selfUpdating).state.value.told, "no Firebase, no word")
    }

    @Test
    fun the_switch_is_not_drawn_before_it_is_read_and_then_stands_on() = runAppTest {
        val viewModel = viewModel()
        assertNull(viewModel.state.value.counting)
        testScheduler.runCurrent()
        assertEquals(WhatWeKeepUiState(counts = true, counting = true), viewModel.state.value)
    }

    @Test
    fun turning_the_switch_off_stops_the_counting_and_forgets_the_phone_and_on_counts_again() = runAppTest {
        val viewModel = viewModel()
        viewModel.onIntent(WhatWeKeepIntent.Count(false))
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.counting)
        assertEquals(false, sent.enabled)
        assertEquals(1, sent.forgotten)
        assertTrue(UsageStore(prefs, FakeKeptApart()).turnedOff())

        viewModel.onIntent(WhatWeKeepIntent.Count(true))
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.counting)
        assertEquals(true, sent.enabled)
        assertFalse(UsageStore(prefs, FakeKeptApart()).turnedOff())
    }

    @Test
    fun a_build_that_counts_nothing_says_so_to_the_page() = runAppTest {
        val viewModel = viewModel(RecordingSink(counts = false))
        testScheduler.runCurrent()
        assertFalse(viewModel.state.value.counts)
    }

    // ---- The public privacy page

    @Test
    fun the_row_of_the_public_page_opens_it_and_a_phone_that_opens_no_page_is_remembered() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(WhatWeKeepIntent.OpenPage)
            assertEquals(WhatWeKeepEffect.OpenPage("https://besoabulubbad.github.io/albayt/privacy/"), awaitItem())
            assertFalse(viewModel.state.value.pageUnopened)
            viewModel.onIntent(WhatWeKeepIntent.PageUnopened)
            assertTrue(viewModel.state.value.pageUnopened)
            // The row is still there to press: a browser may have been put on the phone since.
            viewModel.onIntent(WhatWeKeepIntent.OpenPage)
            assertEquals(WhatWeKeepEffect.OpenPage(PRIVACY_PAGE), awaitItem())
        }
    }

    @Test
    fun back_goes_back() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(WhatWeKeepIntent.Back)
            assertEquals(WhatWeKeepEffect.Back, awaitItem())
        }
    }
}
