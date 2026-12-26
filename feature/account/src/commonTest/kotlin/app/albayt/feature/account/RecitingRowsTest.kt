package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.live.RequestState
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The rows that lead to a request to recite (ADR 0054): «اطلب أن تتلو» in حسابي, for whom and with which line, and
 * «طلبات التلاوة» in «إدارة البيت» with how many wait. The row of الإعدادات, for a «مشرف أول», is held by
 * `SettingsViewModelTest`.
 */
class RecitingRowsTest {

    private val house = StandInHouse()
    private val sent = RecordingSink()

    private fun account(phone: StandInPhone) =
        AccountViewModel(false, phone.session, phone.account, Analytics(sent), phone.requests)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    @Test
    fun a_member_is_offered_to_ask_and_nobody_who_holds_a_role_or_is_not_signed_in_is() = runAppTest {
        val expected = mapOf(
            Cast.sara to RecitingRow.Ask,
            Cast.layla to RecitingRow.Ask,
            Cast.reciter to null,
            Cast.moderator to null,
            Cast.seniorModerator to null,
            Cast.owner to null,
            Cast.topOwner to null,
        )
        for ((person, row) in expected) {
            val page = account(house.phoneOf(person))
            assertEquals(row, page.state.value.reciting, "${person.role}, from the page's first frame")
            settle()
            assertEquals(row, page.state.value.reciting, "${person.role}")
        }
        // A visitor, in a build with a way in; and a person who has not chosen a name yet, whose page shows nothing.
        assertNull(account(house.phone("nobody", offered = setOf(SignInProvider.Google))).state.value.reciting)
        val newcomer = house.phone("new").holds(Cast.newcomer)
        newcomer.session.signIn(SignInProvider.Google)
        assertNull(account(newcomer).state.value.reciting)
    }

    @Test
    fun a_build_whose_service_keeps_no_requests_has_no_row_though_somebody_is_signed_in() = runAppTest {
        // The session is real and the requests are not, as a build is while the service is built an area at a time.
        val phone = house.phoneOf(Cast.sara)
        val page = AccountViewModel(false, phone.session, phone.account, Analytics(sent), NoService.requests)
        settle()
        assertNull(page.state.value.reciting)
        page.effects.test {
            page.onIntent(AccountIntent.OpenReciting)
            page.onIntent(AccountIntent.Back)
            assertEquals(AccountEffect.Back, awaitItem(), "the row that is not there opened nothing")
        }
        assertNull(recitingRow(NoService.session.state.value, RequestsState()))
    }

    @Test
    fun the_row_says_where_the_request_stands_through_each_of_its_states_and_opens_its_page() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        val page = account(phone)
        settle()
        page.effects.test {
            page.onIntent(AccountIntent.OpenReciting)
            assertEquals(AccountEffect.Open(RecitingRequestKey), awaitItem())
        }
        phone.requests.begin()
        settle()
        assertEquals(RecitingRow.Mine(RequestState.BeingWritten), page.state.value.reciting)
        phone.requests.write(FORM)
        phone.requests.send()
        settle()
        assertEquals(RecitingRow.Mine(RequestState.Sent), page.state.value.reciting)
        owner.requests.say(Cast.sara.id, "أهلًا")
        settle()
        assertEquals(RecitingRow.Mine(RequestState.InConversation), page.state.value.reciting)
        owner.requests.decline(Cast.sara.id)
        settle()
        assertEquals(RecitingRow.Mine(RequestState.Declined), page.state.value.reciting)

        // Taken back, the request is gone and the row offers to ask again.
        val other = house.phoneOf(Cast.nour)
        val others = account(other)
        other.requests.begin()
        other.requests.send()
        other.requests.takeBack()
        settle()
        assertEquals(RecitingRow.Ask, others.state.value.reciting)

        // Accepted: the person holds a role now, and still has the row, to read the answer.
        other.requests.begin()
        other.requests.send()
        owner.requests.accept(Cast.nour.id)
        settle()
        assertEquals(RecitingRow.Mine(RequestState.Accepted), others.state.value.reciting)
        assertEquals(RecitingRow.Mine(RequestState.Accepted), account(other).state.value.reciting, "a page made anew")
        assertEquals(emptyList(), sent.events, "nothing of a request is an event")
    }

    @Test
    fun the_owners_page_says_how_many_requests_wait_asks_for_them_and_opens_the_list() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val asked = AskedRequests(owner.requests)
        val page = HouseViewModel(owner.session, owner.house, HouseClock(house), asked)
        assertEquals(0, page.state.value.requests, "from the page's first frame")
        house.asks(Cast.sara)
        house.asks(Cast.nour)
        house.phoneOf(Cast.omar).requests.begin()
        settle()
        assertEquals(2, page.state.value.requests, "those that were sent, and not one still being written")
        assertEquals(listOf("refresh"), asked.asks, "asked for as the page opens")
        page.onIntent(HouseIntent.Shown)
        page.onIntent(HouseIntent.Shown)
        settle()
        assertEquals(listOf("refresh", "refresh"), asked.asks, "and each time it comes back to the front")
        owner.requests.accept(Cast.sara.id)
        settle()
        assertEquals(1, page.state.value.requests, "an answered request no longer waits")
        page.effects.test {
            page.onIntent(HouseIntent.OpenRequests)
            assertEquals(HouseEffect.Open(HouseRequestsKey), awaitItem())
        }
    }

    @Test
    fun the_owners_page_has_no_such_row_in_a_build_whose_service_keeps_no_requests() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = HouseViewModel(owner.session, owner.house, HouseClock(house), NoService.requests)
        settle()
        assertNull(page.state.value.requests)
        page.effects.test {
            page.onIntent(HouseIntent.OpenRequests)
            page.onIntent(HouseIntent.Back)
            assertEquals(HouseEffect.Back, awaitItem(), "the row that is not there opened nothing")
        }
    }
}
