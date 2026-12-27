package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.Role
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * «إدارة البيت» (design v10 O2) over the stand-in for the service, which answers by the rules the real one will
 * answer by: whom the page is for, the count of accounts in each of its states, the record's line, and a role taken
 * while the page is open. The first test holds a build with no service to showing nothing of it.
 */
class HouseViewModelTest {

    private val house = StandInHouse()
    private val clock = HouseClock(house)

    private fun page(session: Session, service: House, requests: RecitingRequests = NoService.requests) =
        HouseViewModel(session, service, clock, requests)

    private fun page(phone: StandInPhone) = page(phone.session, phone.house, phone.requests)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    @Test
    fun with_no_service_the_page_is_closed_and_asks_for_nothing_and_opens_nothing() = runAppTest {
        val asked = Asked(NoService.house)
        val page = page(NoService.session, asked)
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed, "from the page's first frame")
        settle()
        page.effects.test {
            page.onIntent(HouseIntent.Shown)
            page.onIntent(HouseIntent.Shown)
            page.onIntent(HouseIntent.OpenAccounts)
            page.onIntent(HouseIntent.OpenRecord)
            page.onIntent(HouseIntent.OpenParts)
            page.onIntent(HouseIntent.OpenSubjects)
            page.onIntent(HouseIntent.OpenAir)
            page.onIntent(HouseIntent.Back)
            assertEquals(HouseEffect.Back, awaitItem(), "a closed page opens nothing")
        }
        settle()
        assertEquals(emptyList(), asked.asks, "and the service is never asked")
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed)
    }

    @Test
    fun the_page_is_an_owners_and_is_closed_to_every_other_role_in_the_rules_reason() = runAppTest {
        val expected = mapOf(
            Cast.topOwner to null,
            Cast.owner to null,
            Cast.seniorModerator to HouseRefusal.NotForYourRole,
            Cast.moderator to HouseRefusal.NotForYourRole,
            Cast.reciter to HouseRefusal.NotForYourRole,
            Cast.sara to HouseRefusal.NotForYourRole,
        )
        for ((person, closed) in expected) {
            val phone = house.phoneOf(person)
            val asked = Asked(phone.house)
            val page = page(phone.session, asked)
            assertEquals(closed, page.state.value.closed, "${person.role}, from the first frame")
            settle()
            assertEquals(closed, page.state.value.closed, "${person.role}")
            // Only an owner's page asks the service for anything.
            assertEquals(if (closed == null) listOf("everyone") else emptyList(), asked.asks, "${person.role}")
        }
        // A visitor in a build that has a way in.
        val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
        assertEquals(HouseRefusal.NeedsAccount, page(visitor).state.value.closed)
    }

    @Test
    fun the_rows_open_their_pages() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.effects.test {
            page.onIntent(HouseIntent.OpenAccounts)
            assertEquals(HouseEffect.Open(HouseAccountsKey), awaitItem())
            page.onIntent(HouseIntent.OpenRecord)
            assertEquals(HouseEffect.Open(HouseRecordKey), awaitItem())
            page.onIntent(HouseIntent.OpenParts)
            assertEquals(HouseEffect.Open(HousePartsKey), awaitItem())
            page.onIntent(HouseIntent.OpenSubjects)
            assertEquals(HouseEffect.Open(HouseSubjectsKey), awaitItem())
            page.onIntent(HouseIntent.OpenAir)
            assertEquals(HouseEffect.Open(HouseAirKey), awaitItem())
            page.onIntent(HouseIntent.Back)
            assertEquals(HouseEffect.Back, awaitItem())
        }
    }

    // ---- What the owner sets

    @Test
    fun the_rows_of_what_the_owner_sets_say_what_it_is_and_follow_another_owners_change() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val top = house.phoneOf(Cast.topOwner)
        settle()
        fun rows() = page.state.value.let { Triple(it.parts, it.subjects, it.announced) }
        assertEquals(Triple(listOf(PartShown(AppPart.Study, OpenFor.Everyone, 0)), 2, false), rows())
        assertNull(page.state.value.lastChange)
        house.pass(3.minutes)
        top.house.setPart(AppPart.Study.id, PartAccess.Closed)
        top.house.setAnnouncement("سطر", shown = true)
        settle()
        assertEquals(Triple(listOf(PartShown(AppPart.Study, OpenFor.Nobody, 0)), 2, true), rows())
        assertEquals(LocalTime(18, 3), page.state.value.lastChange?.time, "a part closed is a line of the record too")
    }

    @Test
    fun a_row_with_nothing_known_says_so_only_once_it_could_not_be_asked() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        house.failWith(Cause.Offline)
        val page = page(phone.session, NotHeard(phone.house))
        assertEquals(false, page.state.value.unasked)
        settle()
        assertEquals(true, page.state.value.unasked)
        val rows = page.state.value.let { Triple(it.parts, it.subjects, it.announced) }
        assertEquals(Triple(emptyList(), null, null), rows)
        house.failWith(null)
        page.onIntent(HouseIntent.Shown)
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(false, page.state.value.unasked)
        assertEquals(2, page.state.value.subjects)
    }

    // ---- How many accounts there are

    @Test
    fun the_accounts_are_counted_and_while_they_are_the_row_says_so() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        house.slow = 5.seconds
        val page = page(phone)
        assertEquals(AccountsCount.Asking, page.state.value.accounts)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(AccountsCount.Asking, page.state.value.accounts)
        settle()
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts)
    }

    @Test
    fun the_count_is_asked_again_each_time_the_page_returns_and_what_was_known_stays_meanwhile() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val asked = Asked(phone.house)
        val page = page(phone.session, asked)
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(listOf("everyone"), asked.asks, "the page's first showing asks once")
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts)

        // Someone signs in for the first time: an account more.
        house.phone("another").holds(Cast.newcomer).session.signIn(SignInProvider.Google)
        house.slow = 5.seconds
        page.onIntent(HouseIntent.Shown)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts, "no line is seen turning")
        settle()
        assertEquals(AccountsCount.Known(Cast.everyone.size + 1), page.state.value.accounts)
    }

    @Test
    fun a_count_that_could_not_be_asked_says_its_cause_for_each_of_the_nine_and_is_asked_again_on_return() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                house.failWith(cause)
                val page = HouseViewModel(phone.session, phone.house, HouseClock(house), phone.requests)
                settle()
                assertEquals(AccountsCount.Unknown(Problem.of(cause)), page.state.value.accounts, "$cause")
                assertNull(page.state.value.closed, "$cause: a failure closes nothing")

                page.onIntent(HouseIntent.Shown)
                page.onIntent(HouseIntent.Shown)
                settle()
                val again = Problem.of(cause, again = true)
                assertEquals(AccountsCount.Unknown(again), page.state.value.accounts, "$cause, a second time")

                house.failWith(null)
                page.onIntent(HouseIntent.Shown)
                settle()
                assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts, "after $cause")
            }
        }

    @Test
    fun with_no_connection_the_count_says_so_and_a_count_already_known_is_kept() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        phone.dropConnection()
        val page = page(phone)
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(AccountsCount.Unknown(Problem.of(Cause.Offline)), page.state.value.accounts)

        phone.comeBack()
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts)

        // The connection goes again: what is known is not taken away by a count that could not be asked.
        phone.dropConnection()
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts)
    }

    // ---- The record's line

    @Test
    fun the_records_row_says_when_the_newest_change_was_made_as_soon_as_anyone_makes_one() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val other = house.phoneOf(Cast.topOwner)
        val page = page(phone)
        settle()
        assertNull(page.state.value.lastChange, "no change yet")

        house.pass(72.minutes)
        other.house.setRole(Cast.sara.id, Role.Reciter)
        settle()
        val day = LocalDate(2027, 1, 1)
        assertEquals(ChangeTime(day, LocalTime(19, 12), today = day), page.state.value.lastChange)
    }

    // ---- A page that stops being this person's

    @Test
    fun an_owner_whose_ownership_is_taken_while_the_page_is_open_finds_it_closed() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val top = house.phoneOf(Cast.topOwner)
        val page = page(phone)
        settle()
        assertNull(page.state.value.closed)

        top.house.setRole(Cast.owner.id, Role.Member)
        settle()
        assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed)
        page.effects.test {
            page.onIntent(HouseIntent.OpenAccounts)
            page.onIntent(HouseIntent.Back)
            assertEquals(HouseEffect.Back, awaitItem(), "a closed page opens nothing")
        }
    }

    @Test
    fun a_person_signed_out_finds_the_page_closed_and_one_who_signs_in_as_an_owner_finds_it_counted() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val page = page(phone)
        settle()
        phone.session.signOut()
        settle()
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed)

        phone.signInAs(Cast.topOwner)
        settle()
        assertNull(page.state.value.closed)
        assertEquals(AccountsCount.Known(Cast.everyone.size), page.state.value.accounts)
    }

    @Test
    fun the_services_own_no_closes_a_page_the_phone_still_believed_was_its_persons() = runAppTest {
        // The phone has not heard that the role was taken: the seam still says "an owner's", and the service refuses.
        val believed = house.phoneOf(Cast.owner)
        val answered = house.phoneOf(Cast.sara)
        val page = page(believed.session, Believing(believed.house, answered.house))
        assertNull(page.state.value.closed)
        settle()
        assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed, "the service decides")
        assertIs<AccountsCount.Asking>(page.state.value.accounts, "and no count of anyone is shown")
    }
}
