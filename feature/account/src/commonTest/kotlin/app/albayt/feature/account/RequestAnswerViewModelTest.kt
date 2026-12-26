package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.Role
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.SessionState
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * One request, for one who answers it, over the stand-in for the service: whom the page is for, the whole request,
 * the conversation, «اقبل» (which gives the role through the rule that gives any role, so the record gains its
 * line) and «اعتذر» with its sentence, and every refusal and every cause said truthfully.
 */
class RequestAnswerViewModelTest {

    private val house = StandInHouse()
    private val clock = HouseClock(house)

    private fun page(phone: StandInPhone, of: String = "sara", requests: RecitingRequests = phone.requests) =
        RequestAnswerViewModel(of, phone.session, requests, clock)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun TestScope.shown(phone: StandInPhone, of: String = "sara", requests: RecitingRequests = phone.requests) =
        page(phone, of, requests).also {
            it.onIntent(RequestAnswerIntent.Shown)
            settle()
        }

    private val RequestAnswerViewModel.request get() = assertIs<AnswerStage.Shown>(state.value.stage)

    @Test
    fun with_no_service_and_for_anyone_who_answers_none_the_page_is_closed_and_asks_for_nothing() = runAppTest {
        val none = AskedRequests(NoService.requests)
        val page = RequestAnswerViewModel("sara", NoService.session, none, clock)
        assertEquals(RequestRefusal.NeedsAccount, page.state.value.closed)
        page.effects.test {
            page.onIntent(RequestAnswerIntent.Shown)
            page.onIntent(RequestAnswerIntent.AskAccept)
            page.onIntent(RequestAnswerIntent.AskDecline)
            page.onIntent(RequestAnswerIntent.Say)
            page.onIntent(RequestAnswerIntent.Back)
            assertEquals(RequestAnswerEffect.Back, awaitItem())
        }
        settle()
        assertEquals(emptyList(), none.asks)

        house.asks(Cast.sara)
        for (person in listOf(Cast.moderator, Cast.reciter, Cast.nour)) {
            val phone = house.phoneOf(person)
            val asked = AskedRequests(phone.requests)
            val closed = shown(phone, requests = asked)
            assertEquals(RequestRefusal.OnlyThoseWhoAnswer, closed.state.value.closed, "${person.role}")
            closed.onIntent(RequestAnswerIntent.AskAccept)
            assertNull(closed.state.value.accepting, "${person.role}")
            assertEquals(emptyList(), asked.asks, "${person.role}: nothing is asked, and nothing of anyone is held")
            assertEquals(AnswerStage.Asking, closed.state.value.stage, "${person.role}")
        }
    }

    @Test
    fun the_whole_request_is_shown_with_who_asks_and_its_conversation() = runAppTest {
        val asker = house.asks(Cast.sara)
        asker.requests.say(Cast.sara.id, "السلام عليكم")
        for (person in listOf(Cast.owner, Cast.topOwner, Cast.seniorModerator)) {
            val page = page(house.phoneOf(person))
            // What the phone has is shown from the first frame.
            val shown = page.request
            assertEquals(PersonName.Chosen("سارة"), shown.name, "${person.role}")
            assertEquals(25, shown.picture)
            assertEquals(LocalDate(2026, 5, 6), shown.since)
            assertEquals(RequestStanding.Open(talked = true, since = changeTime(house.now, clock)), shown.standing)
            assertEquals(FORM, page.state.value.form)
            // The person's own line is not the reader's.
            assertEquals(
                listOf(SaidLine(mine = false, "السلام عليكم", changeTime(house.now, clock))),
                page.state.value.conversation,
            )
        }
    }

    @Test
    fun one_who_answers_writes_in_the_conversation_and_a_line_that_failed_is_sent_again_once() = runAppTest {
        val asker = house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        val page = shown(owner)
        page.onIntent(RequestAnswerIntent.Wrote("متى يناسبك؟"))
        house.failWith(Cause.Lost)
        page.onIntent(RequestAnswerIntent.Say)
        settle()
        assertEquals(Composer("متى يناسبك؟", failed = Problem.of(Cause.Lost)), page.state.value.composer)
        house.failWith(null)
        house.slow = 5.seconds
        page.onIntent(RequestAnswerIntent.Say)
        page.onIntent(RequestAnswerIntent.Say)
        testScheduler.advanceTimeBy(1.seconds)
        assertTrue(page.state.value.composer.sending)
        settle()
        house.slow = 0.seconds
        assertEquals(Composer(), page.state.value.composer)
        asker.requests.say(Cast.sara.id, "مساء الجمعة")
        settle()
        assertEquals(
            listOf(true to "متى يناسبك؟", false to "مساء الجمعة"),
            page.state.value.conversation.map { it.mine to it.text },
        )
        // The person reads the same two lines, the other way round.
        assertEquals(
            listOf(false, true),
            assertNotNull(asker.requests.state.value.mine).conversation.map { it.byThePerson },
        )
        page.onIntent(RequestAnswerIntent.Wrote("ا".repeat(Said.LONGEST + 1)))
        assertEquals(Said.LONGEST, page.state.value.composer.text.length)
    }

    @Test
    fun a_line_that_was_not_sent_says_its_cause_for_each_of_the_nine() = Cause.entries.forEach { cause ->
        runAppTest {
            val house = StandInHouse()
            house.asks(Cast.sara)
            val owner = house.phoneOf(Cast.owner)
            val page = RequestAnswerViewModel("sara", owner.session, owner.requests, HouseClock(house))
            page.onIntent(RequestAnswerIntent.Wrote("أهلًا"))
            house.failWith(cause)
            page.onIntent(RequestAnswerIntent.Say)
            settle()
            assertEquals(Composer("أهلًا", failed = Problem.of(cause)), page.state.value.composer, "$cause")
        }
    }

    // ---- «اقبل»

    @Test
    fun accepting_asks_first_gives_the_reciters_role_and_writes_it_in_the_record() = runAppTest {
        val asker = house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        val asked = AskedRequests(owner.requests)
        val page = shown(owner, requests = asked)
        page.onIntent(RequestAnswerIntent.AskAccept)
        assertEquals(AcceptSheet(), page.state.value.accepting)
        // One question at a time.
        page.onIntent(RequestAnswerIntent.AskDecline)
        assertNull(page.state.value.declining)
        page.onIntent(RequestAnswerIntent.AnswerAccept(accept = false))
        settle()
        assertNull(page.state.value.accepting)
        assertIs<RequestStanding.Open>(page.request.standing, "«تراجع» changes nothing")
        assertEquals(listOf("refresh"), asked.asks)

        page.onIntent(RequestAnswerIntent.AskAccept)
        house.slow = 5.seconds
        page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
        page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(AcceptSheet(busy = true), page.state.value.accepting)
        settle()
        house.slow = 0.seconds
        assertNull(page.state.value.accepting)
        assertEquals(RequestStanding.Accepted(changeTime(house.now, clock)), page.request.standing)
        assertEquals(1, asked.asks.count { it == "accept:sara" }, "asked once")

        // The role is the person's at once, and the record's first line says who gave it.
        assertEquals(Role.Reciter, (asker.session.state.value as SessionState.SignedIn).account.role)
        val line = assertNotNull(owner.house.state.value.record).first().change
        assertEquals(
            listOf(Cast.owner.id, Cast.sara.id, Role.Member, Role.Reciter),
            listOf(line.by, line.of, line.from, line.to),
        )
        // Nothing is written or asked after the answer.
        page.onIntent(RequestAnswerIntent.Wrote("مبارك"))
        page.onIntent(RequestAnswerIntent.Say)
        page.onIntent(RequestAnswerIntent.AskAccept)
        page.onIntent(RequestAnswerIntent.AskDecline)
        settle()
        assertEquals(Composer(), page.state.value.composer)
        assertNull(page.state.value.accepting)
        assertNull(page.state.value.declining)
    }

    @Test
    fun a_senior_moderator_accepts_too_and_accepting_that_failed_says_its_cause_for_each_of_the_nine() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val asker = house.asks(Cast.sara)
                val senior = house.phoneOf(Cast.seniorModerator)
                val page = RequestAnswerViewModel("sara", senior.session, senior.requests, HouseClock(house))
                page.onIntent(RequestAnswerIntent.AskAccept)
                house.failWith(cause)
                page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
                settle()
                assertEquals(AcceptSheet(failed = Problem.of(cause)), page.state.value.accepting, "$cause")
                page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.accepting?.failed, "$cause, twice")
                house.failWith(null)
                page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
                settle()
                assertNull(page.state.value.accepting, "$cause, mended")
                assertEquals(Role.Reciter, (asker.session.state.value as SessionState.SignedIn).account.role)
            }
        }

    // ---- «اعتذر»

    @Test
    fun declining_carries_its_sentence_to_the_person_and_may_carry_none() = runAppTest {
        val asker = house.asks(Cast.sara)
        val other = house.asks(Cast.nour)
        val owner = house.phoneOf(Cast.owner)
        val page = shown(owner)
        page.onIntent(RequestAnswerIntent.AskDecline)
        assertEquals(DeclineSheet(), page.state.value.declining)
        page.onIntent(RequestAnswerIntent.SentenceTyped("ا".repeat(Said.LONGEST + 3)))
        assertEquals(Said.LONGEST, page.state.value.declining?.text?.length, "kept to a line's length")
        page.onIntent(RequestAnswerIntent.SentenceTyped("  نرجو أن تعود بعد شهر.  "))
        page.onIntent(RequestAnswerIntent.AnswerDecline(decline = false))
        assertNull(page.state.value.declining)
        assertIs<RequestStanding.Open>(page.request.standing, "«تراجع» changes nothing")

        page.onIntent(RequestAnswerIntent.AskDecline)
        assertEquals(DeclineSheet(), page.state.value.declining, "a sheet opened again starts empty")
        page.onIntent(RequestAnswerIntent.SentenceTyped("  نرجو أن تعود بعد شهر.  "))
        house.slow = 5.seconds
        page.onIntent(RequestAnswerIntent.AnswerDecline(decline = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertTrue(assertNotNull(page.state.value.declining).busy)
        // The sentence takes no key while it is on its way.
        page.onIntent(RequestAnswerIntent.SentenceTyped("غير ذلك"))
        settle()
        house.slow = 0.seconds
        assertNull(page.state.value.declining)
        val declined = assertIs<RequestStanding.Declined>(page.request.standing)
        assertEquals("نرجو أن تعود بعد شهر.", declined.sentence)
        assertEquals("نرجو أن تعود بعد شهر.", asker.requests.state.value.mine?.declinedWith)
        assertEquals(Role.Member, (asker.session.state.value as SessionState.SignedIn).account.role)

        // With no sentence: none is kept, not an empty one.
        val second = shown(owner, of = "nour")
        second.onIntent(RequestAnswerIntent.AskDecline)
        second.onIntent(RequestAnswerIntent.SentenceTyped("   "))
        second.onIntent(RequestAnswerIntent.AnswerDecline(decline = true))
        settle()
        assertNull(assertIs<RequestStanding.Declined>(second.request.standing).sentence)
        assertNull(assertNotNull(other.requests.state.value.mine).declinedWith)
    }

    @Test
    fun declining_that_failed_says_its_cause_for_each_of_the_nine_and_keeps_the_sentence() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                house.asks(Cast.sara)
                val owner = house.phoneOf(Cast.owner)
                val page = RequestAnswerViewModel("sara", owner.session, owner.requests, HouseClock(house))
                page.onIntent(RequestAnswerIntent.AskDecline)
                page.onIntent(RequestAnswerIntent.SentenceTyped("ليس الآن"))
                house.failWith(cause)
                page.onIntent(RequestAnswerIntent.AnswerDecline(decline = true))
                settle()
                assertEquals(DeclineSheet("ليس الآن", failed = Problem.of(cause)), page.state.value.declining, "$cause")
                house.failWith(null)
                page.onIntent(RequestAnswerIntent.AnswerDecline(decline = true))
                settle()
                assertNull(page.state.value.declining, "$cause, mended")
                assertEquals("ليس الآن", assertIs<RequestStanding.Declined>(page.request.standing).sentence)
            }
        }

    // ---- What changed under the page

    @Test
    fun a_request_taken_back_while_it_is_open_is_gone_and_its_question_closes() = runAppTest {
        val asker = house.asks(Cast.sara)
        val page = shown(house.phoneOf(Cast.owner))
        page.onIntent(RequestAnswerIntent.AskAccept)
        asker.requests.takeBack()
        settle()
        assertEquals(AnswerStage.Gone, page.state.value.stage)
        assertNull(page.state.value.accepting)
        assertEquals(Composer(), page.state.value.composer)
    }

    @Test
    fun a_phone_that_had_not_heard_is_told_in_the_rules_reason_and_then_shows_what_is_so() = runAppTest {
        val asker = house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        // The owner's phone still shows the request; its person has taken it back meanwhile.
        val page = shown(owner, requests = NotYetTold(owner.requests))
        asker.requests.takeBack()
        page.onIntent(RequestAnswerIntent.AskAccept)
        page.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
        settle()
        assertEquals(RequestRefusal.NoRequest, page.state.value.refused)
        assertNull(page.state.value.accepting, "the question closes: there is nothing left to ask")

        // Another answered first: declined by a «مشرف أول», then accepted from a phone that had not heard.
        val second = house.asks(Cast.nour)
        val late = shown(owner, of = "nour", requests = NotYetTold(owner.requests))
        house.phoneOf(Cast.seniorModerator).requests.decline(Cast.nour.id)
        late.onIntent(RequestAnswerIntent.AskAccept)
        late.onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
        settle()
        assertEquals(RequestRefusal.Over, late.state.value.refused)
        assertEquals(Role.Member, (second.session.state.value as SessionState.SignedIn).account.role)
    }

    @Test
    fun a_request_nobody_has_is_gone_once_the_service_says_so_and_unknown_by_each_cause_until_then() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val owner = house.phoneOf(Cast.owner)
                house.failWith(cause)
                val page = RequestAnswerViewModel("nobody", owner.session, owner.requests, HouseClock(house))
                assertEquals(AnswerStage.Asking, page.state.value.stage)
                page.onIntent(RequestAnswerIntent.Shown)
                settle()
                assertEquals(AnswerStage.Unknown(Problem.of(cause)), page.state.value.stage, "$cause")
                house.failWith(null)
                page.onIntent(RequestAnswerIntent.Shown)
                settle()
                assertEquals(AnswerStage.Gone, page.state.value.stage, "$cause, mended")
            }
        }

    @Test
    fun every_refusal_the_rules_give_is_shown_as_what_it_is() = runAppTest {
        for (why in RequestRefusal.entries) {
            val house = StandInHouse()
            house.asks(Cast.sara)
            val owner = house.phoneOf(Cast.owner)
            val refusing = RefusingRequests(owner.requests, why)
            for (ask in listOf(RequestAnswerIntent.AnswerAccept(true), RequestAnswerIntent.AnswerDecline(true))) {
                val page = RequestAnswerViewModel("sara", owner.session, refusing, HouseClock(house))
                page.onIntent(RequestAnswerIntent.Shown)
                settle()
                val accept = ask is RequestAnswerIntent.AnswerAccept
                page.onIntent(if (accept) RequestAnswerIntent.AskAccept else RequestAnswerIntent.AskDecline)
                page.onIntent(ask)
                settle()
                val state = page.state.value
                assertNull(state.accepting, "$why: the question closes")
                assertNull(state.declining, "$why: the question closes")
                when (why) {
                    // The page is not this person's after all: it closes, in that reason.
                    RequestRefusal.NeedsAccount, RequestRefusal.NotYours, RequestRefusal.OnlyThoseWhoAnswer ->
                        assertEquals(why, state.closed, "$why")
                    RequestRefusal.AlreadySo, RequestRefusal.RoomClosed -> assertNull(state.refused, "$why")
                    // «اقبل» refused by the rule that gives any role: the request is not accepted, and says why.
                    else -> assertEquals(why, state.refused, "$why")
                }
                assertIs<RequestStanding.Open>(
                    assertIs<AnswerStage.Shown>(page.state.value.stage.takeIf { state.closed == null } ?: continue)
                        .standing,
                    "$why: the request is as it was",
                )
            }
        }
    }
}
