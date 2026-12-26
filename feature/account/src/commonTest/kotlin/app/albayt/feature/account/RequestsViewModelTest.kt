package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * «طلبات التلاوة» over the stand-in for the service: whom the list is for, what a row says of a request, newest
 * first, the list asked for each time the page comes to the front, and each cause it can fail by.
 */
class RequestsViewModelTest {

    private val house = StandInHouse()
    private val clock = HouseClock(house)

    private fun page(phone: StandInPhone, requests: RecitingRequests = phone.requests) =
        RequestsViewModel(phone.session, requests, clock)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun TestScope.shown(phone: StandInPhone, requests: RecitingRequests = phone.requests) =
        page(phone, requests).also {
            it.onIntent(RequestsIntent.Shown)
            settle()
        }

    private val RequestsViewModel.rows get() = assertIs<RequestList.Known>(state.value.requests).rows

    @Test
    fun with_no_service_the_page_is_closed_and_asks_for_nothing_and_opens_nothing() = runAppTest {
        val asked = AskedRequests(NoService.requests)
        val page = RequestsViewModel(NoService.session, asked, clock)
        assertEquals(RequestRefusal.NeedsAccount, page.state.value.closed, "from the page's first frame")
        page.effects.test {
            page.onIntent(RequestsIntent.Shown)
            page.onIntent(RequestsIntent.Open("sara"))
            page.onIntent(RequestsIntent.Back)
            assertEquals(RequestsEffect.Back, awaitItem(), "a closed page opens nothing")
        }
        settle()
        assertEquals(emptyList(), asked.asks)
    }

    @Test
    fun the_list_is_for_those_who_give_the_reciters_role_and_closed_to_everyone_else_in_the_rules_reason() =
        runAppTest {
            val expected = mapOf(
                Cast.topOwner to null,
                Cast.owner to null,
                Cast.seniorModerator to null,
                Cast.moderator to RequestRefusal.OnlyThoseWhoAnswer,
                Cast.reciter to RequestRefusal.OnlyThoseWhoAnswer,
                Cast.sara to RequestRefusal.OnlyThoseWhoAnswer,
            )
            for ((person, closed) in expected) {
                val phone = house.phoneOf(person)
                val asked = AskedRequests(phone.requests)
                val page = page(phone, asked)
                assertEquals(closed, page.state.value.closed, "${person.role}, from the first frame")
                page.onIntent(RequestsIntent.Shown)
                settle()
                assertEquals(closed, page.state.value.closed, "${person.role}")
                // Only a page that is its person's asks the service for anything.
                assertEquals(if (closed == null) listOf("refresh") else emptyList(), asked.asks, "${person.role}")
            }
            val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
            assertEquals(RequestRefusal.NeedsAccount, page(visitor).state.value.closed)
        }

    @Test
    fun an_empty_list_is_said_only_once_the_service_has_said_so() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        house.slow = 5.seconds
        val page = page(phone)
        page.onIntent(RequestsIntent.Shown)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(RequestList.Asking, page.state.value.requests)
        settle()
        assertEquals(RequestList.Known(emptyList()), page.state.value.requests)
    }

    @Test
    fun a_row_says_who_asks_since_when_they_are_in_the_house_and_the_requests_first_words_newest_first() =
        runAppTest {
            val long = "سورة البقرة كاملة على مدى شهر ، لكل من يريد أن يختم معنا في رمضان ، كبارًا وصغارًا"
            house.asks(Cast.sara)
            house.pass(1.minutes)
            house.asks(Cast.layla, FORM.copy(wouldRecite = long))
            // One that is still being written is its person's alone.
            house.phoneOf(Cast.omar).requests.begin()
            val owner = house.phoneOf(Cast.owner)
            house.pass(1.minutes)
            owner.requests.say(Cast.sara.id, "أهلًا")
            val page = shown(owner)
            val now = changeTime(house.now, clock)
            assertEquals(
                listOf(
                    RequestRow(
                        person = "sara",
                        name = PersonName.Chosen("سارة"),
                        picture = 25,
                        // 240 days before the house's first moment, 1 January 2027.
                        since = LocalDate(2026, 5, 6),
                        firstWords = FORM.wouldRecite,
                        state = RequestState.InConversation,
                        at = now,
                    ),
                    RequestRow(
                        person = "layla",
                        name = PersonName.Chosen("ليلى"),
                        picture = 33,
                        since = LocalDate(2027, 1, 1),
                        firstWords = "سورة البقرة كاملة على مدى شهر ، لكل من يريد أن يختم معنا في…",
                        state = RequestState.Sent,
                        at = changeTime(house.now - 1.minutes, clock),
                    ),
                ),
                page.rows,
            )
            // A «مشرف أول» has the same list; and an answered request stays on it, to be read.
            owner.requests.decline(Cast.layla.id, "ليس الآن")
            settle()
            val senior = shown(house.phoneOf(Cast.seniorModerator))
            assertEquals(
                listOf("layla" to RequestState.Declined, "sara" to RequestState.InConversation),
                senior.rows.map { it.person to it.state },
            )
        }

    @Test
    fun the_list_is_asked_for_each_time_the_page_returns_and_a_new_request_is_on_it() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val asked = AskedRequests(owner.requests)
        val page = shown(owner, asked)
        assertEquals(emptyList(), page.rows)
        house.asks(Cast.nour)
        page.onIntent(RequestsIntent.Shown)
        settle()
        assertEquals(listOf("refresh", "refresh"), asked.asks)
        assertEquals(listOf("nour"), page.rows.map { it.person })
    }

    @Test
    fun a_list_that_could_not_be_asked_for_says_its_cause_for_each_of_the_nine_and_a_known_one_stays() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val owner = house.phoneOf(Cast.owner)
                house.failWith(cause)
                val page = RequestsViewModel(owner.session, owner.requests, HouseClock(house))
                page.onIntent(RequestsIntent.Shown)
                settle()
                assertEquals(RequestList.Failed(Problem.of(cause)), page.state.value.requests, "$cause")
                page.onIntent(RequestsIntent.Shown)
                settle()
                assertEquals(RequestList.Failed(Problem.of(cause, again = true)), page.state.value.requests, "$cause")
                house.failWith(null)
                page.onIntent(RequestsIntent.Shown)
                settle()
                assertEquals(RequestList.Known(emptyList()), page.state.value.requests, "$cause, mended")
                assertNull(page.state.value.stale)

                // With a list on the page, a failure is a line over it.
                house.failWith(cause)
                page.onIntent(RequestsIntent.Shown)
                settle()
                assertEquals(RequestList.Known(emptyList()), page.state.value.requests, "$cause: what was known stays")
                assertEquals(Problem.of(cause), page.state.value.stale, "$cause")
            }
        }

    @Test
    fun a_row_opens_its_request_and_a_role_taken_while_the_page_is_open_closes_it() = runAppTest {
        house.asks(Cast.sara)
        val senior = house.phoneOf(Cast.seniorModerator)
        val page = shown(senior)
        page.effects.test {
            page.onIntent(RequestsIntent.Open("sara"))
            assertEquals(RequestsEffect.Open(HouseRequestKey("sara")), awaitItem())
            house.phoneOf(Cast.owner).house.setRole(Cast.seniorModerator.id, Role.Member)
            settle()
            assertEquals(RequestRefusal.OnlyThoseWhoAnswer, page.state.value.closed)
            page.onIntent(RequestsIntent.Open("sara"))
            page.onIntent(RequestsIntent.Back)
            assertEquals(RequestsEffect.Back, awaitItem(), "a closed page opens nothing")
        }
    }

    @Test
    fun the_first_words_are_a_lines_worth_cut_at_a_word() {
        assertEquals("جزء عمّ", firstWords("  جزء   عمّ \n"))
        assertEquals("", firstWords("   "))
        val sixty = "ا".repeat(60)
        assertEquals(sixty, firstWords(sixty))
        assertEquals("$sixty…", firstWords(sixty + "ب"), "a word longer than the line is cut where the line ends")
        assertEquals("كلمة ".repeat(12).trim() + "…", firstWords("كلمة ".repeat(20)))
    }
}
