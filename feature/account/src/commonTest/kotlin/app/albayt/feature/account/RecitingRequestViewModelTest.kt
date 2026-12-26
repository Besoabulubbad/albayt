package app.albayt.feature.account

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.SessionState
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * «طلبك أن تتلو» over the stand-in for the service, which answers by the rules the real one answers by
 * (`decideRequest`): whom the page is for, each of the request's states as its person sees it, what is typed kept
 * though the page closes, the conversation, taking it back, and every refusal and every cause said truthfully.
 */
class RecitingRequestViewModelTest {

    private val house = StandInHouse()
    private val clock = HouseClock(house)
    private val pages = ViewModelStore()

    private fun page(phone: StandInPhone, requests: RecitingRequests = phone.requests) =
        RecitingRequestViewModel(phone.session, requests, clock).also { pages.put("page", it) }

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    /** The page as it is once it came to the front and the service answered. */
    private fun TestScope.shown(phone: StandInPhone, requests: RecitingRequests = phone.requests) =
        page(phone, requests).also {
            it.onIntent(RecitingRequestIntent.Shown)
            settle()
        }

    private fun RecitingRequestViewModel.types(form: RequestForm) =
        RequestQuestion.entries.forEach { onIntent(RecitingRequestIntent.Typed(it, form.answer(it))) }

    private val RecitingRequestViewModel.standing get() = assertIs<RecitingStage.Sent>(state.value.stage).standing

    /** A member with a request being written, and their page. */
    private suspend fun TestScope.writing(): Pair<StandInPhone, RecitingRequestViewModel> {
        val phone = house.phoneOf(Cast.sara)
        val page = shown(phone)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(RecitingStage.Writing, page.state.value.stage)
        return phone to page
    }

    // ---- Whether a notice comes to this phone, and the leave asked for when a request is sent

    @Test
    fun the_page_says_whether_a_notice_reaches_this_phone_and_never_promises_one_that_will_not() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        assertEquals(NoticeLine.Never, page(phone).state.value.notice, "a build whose service tells no phone")
        val page = RecitingRequestViewModel(phone.session, phone.requests, clock, phone.notices)
        assertEquals(NoticeLine.Arrives, page.state.value.notice, "from its first frame")
        phone.notices.want(false)
        settle()
        assertEquals(NoticeLine.NotOnThisPhone, page.state.value.notice)
        phone.notices.want(true)
        phone.allowsNotices = false
        phone.notices.leaveAnswered()
        settle()
        assertEquals(NoticeLine.NotOnThisPhone, page.state.value.notice)
        phone.allowsNotices = true
        phone.notices.leaveAnswered()
        settle()
        assertEquals(NoticeLine.Arrives, page.state.value.notice)
        // Wanted and allowed, and the service does not have the phone: no notice is promised.
        assertEquals(NoticeLine.NotOnThisPhone, NoticesState.Here(true, true, Cause.Service).line())
        assertEquals(NoticeLine.Never, NoticesState.NotHere.line())
    }

    @Test
    fun a_request_that_was_sent_says_so_once_and_one_that_was_not_does_not() = runAppTest {
        val (_, page) = writing()
        page.types(FORM)
        settle()
        page.effects.test {
            house.failWith(Cause.Offline)
            page.onIntent(RecitingRequestIntent.Send)
            settle()
            expectNoEvents()
            house.failWith(null)
            page.onIntent(RecitingRequestIntent.Retry)
            settle()
            assertEquals(RecitingRequestEffect.Sent, awaitItem())
            // Sent already: a second press sends nothing, and says nothing.
            page.onIntent(RecitingRequestIntent.Send)
            settle()
            expectNoEvents()
        }
    }

    // ---- Whom the page is for

    @Test
    fun with_no_service_the_page_is_closed_from_its_first_frame_and_asks_for_nothing() = runAppTest {
        val asked = AskedRequests(NoService.requests)
        val page = RecitingRequestViewModel(NoService.session, asked, clock)
        assertEquals(RequestRefusal.NeedsAccount, page.state.value.closed)
        page.effects.test {
            page.onIntent(RecitingRequestIntent.Shown)
            page.onIntent(RecitingRequestIntent.Begin)
            page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.LookingFor, "أن أتلو"))
            page.onIntent(RecitingRequestIntent.Send)
            page.onIntent(RecitingRequestIntent.AskTakeBack)
            page.onIntent(RecitingRequestIntent.Say)
            page.onIntent(RecitingRequestIntent.Back)
            assertEquals(RecitingRequestEffect.Back, awaitItem())
        }
        settle()
        assertEquals(emptyList(), asked.asks, "the service is never asked")
        assertEquals(RequestRefusal.NeedsAccount, page.state.value.closed)
    }

    @Test
    fun a_visitor_has_no_page_and_a_person_who_signs_out_finds_it_closed() = runAppTest {
        val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
        assertEquals(RequestRefusal.NeedsAccount, shown(visitor).state.value.closed)

        val (phone, page) = writing()
        phone.session.signOut()
        settle()
        assertEquals(RequestRefusal.NeedsAccount, page.state.value.closed)
    }

    @Test
    fun a_member_is_offered_to_begin_and_a_person_who_holds_a_role_is_told_why_not() = runAppTest {
        assertEquals(RecitingStage.None, shown(house.phoneOf(Cast.sara)).state.value.stage)
        assertNull(shown(house.phoneOf(Cast.nour)).state.value.closed)
        val holders = listOf(Cast.reciter, Cast.moderator, Cast.seniorModerator, Cast.owner, Cast.topOwner)
        for (person in holders) {
            val phone = house.phoneOf(person)
            val page = page(phone)
            assertNull(page.state.value.closed, "${person.role}: nothing is said before the service is asked")
            page.onIntent(RecitingRequestIntent.Shown)
            settle()
            assertEquals(RequestRefusal.HoldsARole, page.state.value.closed, "${person.role}")
        }
    }

    @Test
    fun the_service_is_asked_as_the_page_comes_to_the_front_and_nothing_is_shown_as_so_before_it_answers() =
        runAppTest {
            val phone = house.phoneOf(Cast.sara)
            val asked = AskedRequests(phone.requests)
            house.slow = 5.seconds
            val page = page(phone, asked)
            page.onIntent(RecitingRequestIntent.Shown)
            testScheduler.advanceTimeBy(1.seconds)
            assertEquals(RecitingStage.Asking, page.state.value.stage, "not «no request», which is not known yet")
            settle()
            assertEquals(RecitingStage.None, page.state.value.stage)
            page.onIntent(RecitingRequestIntent.Shown)
            settle()
            assertEquals(listOf("refresh", "refresh"), asked.asks, "once each time it comes to the front")
        }

    @Test
    fun a_page_that_could_not_be_asked_for_says_its_cause_for_each_of_the_nine_and_is_asked_again() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.sara)
                house.failWith(cause)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                assertEquals(RecitingStage.Unknown(Problem.of(cause)), page.state.value.stage, "$cause")
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                assertEquals(RecitingStage.Unknown(Problem.of(cause, again = true)), page.state.value.stage, "$cause")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                assertEquals(RecitingStage.None, page.state.value.stage, "$cause, mended")
            }
        }

    @Test
    fun a_request_the_phone_knows_stays_when_the_service_cannot_be_asked_again_and_a_line_says_so() = runAppTest {
        val phone = house.asks(Cast.sara)
        val page = page(phone)
        assertIs<RequestStanding.Open>(page.standing, "what the phone knows is shown from the first frame")
        house.failWith(Cause.Offline)
        page.onIntent(RecitingRequestIntent.Shown)
        settle()
        assertEquals(Problem.of(Cause.Offline), page.state.value.stale)
        assertIs<RequestStanding.Open>(page.standing)
        house.failWith(null)
        page.onIntent(RecitingRequestIntent.Shown)
        settle()
        assertNull(page.state.value.stale)
    }

    // ---- Being written

    @Test
    fun beginning_asks_the_service_and_says_so_while_it_does() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val page = shown(phone)
        house.slow = 5.seconds
        page.onIntent(RecitingRequestIntent.Begin)
        page.onIntent(RecitingRequestIntent.Begin)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(RecitingWork.Beginning, page.state.value.work)
        assertEquals(RecitingStage.None, page.state.value.stage, "nothing changes before the service says so")
        settle()
        assertNull(page.state.value.work)
        assertEquals(RecitingStage.Writing, page.state.value.stage)
        assertEquals(RequestForm(), page.state.value.form)
        assertEquals("UTC", page.state.value.timeZone, "the phone's own time zone is shown")
        assertEquals(RequestState.BeingWritten, phone.requests.state.value.mine?.request?.state, "asked once")
    }

    @Test
    fun beginning_that_failed_says_its_cause_for_each_of_the_nine_and_is_tried_again() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.sara)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                house.failWith(cause)
                page.onIntent(RecitingRequestIntent.Begin)
                settle()
                assertEquals(Problem.of(cause), page.state.value.failed, "$cause")
                assertEquals(RecitingWork.Beginning, page.state.value.failedAt, "$cause")
                page.onIntent(RecitingRequestIntent.Retry)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.failed, "$cause, a second time")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Retry)
                settle()
                assertEquals(RecitingStage.Writing, page.state.value.stage, "$cause, mended")
                assertNull(page.state.value.failed)
            }
        }

    @Test
    fun what_is_typed_is_kept_though_the_page_closes_at_once_and_is_found_again_as_it_was() = runAppTest {
        val (phone, page) = writing()
        // A slow service: nothing typed has been kept yet when the page closes.
        house.slow = 5.seconds
        page.types(FORM)
        assertEquals(FORM, page.state.value.form, "the fields hold the keys at once")
        assertEquals(RequestForm(), phone.requests.state.value.mine?.form, "nothing is kept yet")
        pages.clear()
        settle()
        assertEquals(FORM, phone.requests.state.value.mine?.form, "kept, though the page is gone")

        house.slow = 0.seconds
        val again = shown(phone)
        assertEquals(RecitingStage.Writing, again.state.value.stage)
        assertEquals(FORM, again.state.value.form, "found again as it was left")
        // Still being written, it is its person's alone.
        assertEquals(emptyList(), house.phoneOf(Cast.owner).requests.state.value.toAnswer)
    }

    @Test
    fun keys_are_kept_one_writing_at_a_time_and_the_newest_words_are_kept_last() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val asked = AskedRequests(phone.requests)
        val page = shown(phone, asked)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        asked.asks.clear()
        house.slow = 5.seconds
        for (text in listOf("ج", "جز", "جزء", "جزء عمّ")) {
            page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.WouldRecite, text))
        }
        settle()
        assertEquals(listOf("write:ج", "write:جزء عمّ"), asked.asks, "the keys between are not each sent")
        assertEquals("جزء عمّ", phone.requests.state.value.mine?.form?.wouldRecite)
        assertEquals("جزء عمّ", page.state.value.form.wouldRecite)
    }

    @Test
    fun an_answer_is_kept_to_its_length_and_a_key_past_it_changes_nothing() = runAppTest {
        val (_, page) = writing()
        val longest = "ا".repeat(RequestForm.LONGEST_ANSWER)
        page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.LookingFor, longest + "ب"))
        assertEquals(longest, page.state.value.form.lookingFor)
    }

    @Test
    fun words_that_could_not_be_kept_say_so_by_each_cause_stay_in_their_fields_and_are_kept_again() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.sara)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                page.onIntent(RecitingRequestIntent.Begin)
                settle()
                house.failWith(cause)
                page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.RecitedBefore, "في المسجد"))
                settle()
                assertEquals(Problem.of(cause), page.state.value.draftFailed, "$cause")
                assertEquals("في المسجد", page.state.value.form.recitedBefore, "$cause: the words stay")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Retry)
                settle()
                assertNull(page.state.value.draftFailed, "$cause, mended")
                assertEquals("في المسجد", phone.requests.state.value.mine?.form?.recitedBefore)
            }
        }

    // ---- Sent

    @Test
    fun a_request_is_sent_only_once_every_question_has_words_and_with_the_phones_time_zone() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val asked = AskedRequests(phone.requests)
        val page = shown(phone, asked)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        page.types(FORM.copy(suitableTimes = "  "))
        settle()
        asked.asks.clear()
        page.onIntent(RecitingRequestIntent.Send)
        settle()
        assertEquals(emptyList(), asked.asks, "a question with no words: nothing is sent")
        assertEquals(RecitingStage.Writing, page.state.value.stage)

        page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.SuitableTimes, FORM.suitableTimes))
        settle()
        house.slow = 5.seconds
        page.onIntent(RecitingRequestIntent.Send)
        page.onIntent(RecitingRequestIntent.Send)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(RecitingWork.Sending, page.state.value.work)
        // A field takes no key while the request is on its way.
        page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.RecitedBefore, "في المسجد"))
        settle()
        house.slow = 0.seconds
        assertNull(page.state.value.work)
        val open = assertIs<RequestStanding.Open>(page.standing)
        assertFalse(open.talked)
        assertEquals(changeTime(house.now, clock), open.since)
        val sent = FORM.copy(timeZone = "UTC")
        assertEquals(sent, page.state.value.form)
        assertEquals(1, asked.asks.count { it == "send" }, "sent once")

        // Those who answer read it, whole; a moderator and another member read nothing of it.
        val seen = assertNotNull(house.phoneOf(Cast.owner).requests.state.value.toAnswer).single()
        assertEquals(sent, seen.form)
        assertNull(house.phoneOf(Cast.moderator).requests.state.value.toAnswer)
        assertNull(house.phoneOf(Cast.nour).requests.state.value.mine)
        // What was sent is not rewritten.
        page.onIntent(RecitingRequestIntent.Typed(RequestQuestion.RecitedBefore, "في المسجد"))
        settle()
        assertEquals(sent, page.state.value.form)
    }

    @Test
    fun sending_that_failed_says_its_cause_for_each_of_the_nine_keeps_the_words_and_is_tried_again() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.sara)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                page.onIntent(RecitingRequestIntent.Begin)
                settle()
                page.types(FORM)
                settle()
                house.failWith(cause)
                page.onIntent(RecitingRequestIntent.Send)
                settle()
                assertEquals(Problem.of(cause), page.state.value.failed, "$cause")
                assertEquals(RecitingWork.Sending, page.state.value.failedAt, "$cause")
                assertEquals(RecitingStage.Writing, page.state.value.stage, "$cause")
                assertEquals(FORM, page.state.value.form, "$cause: the words stay")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Retry)
                settle()
                assertIs<RequestStanding.Open>(page.standing, "$cause, mended")
                assertNull(page.state.value.failed)
            }
        }

    // ---- The conversation

    @Test
    fun either_side_writes_while_it_is_open_and_the_newest_line_is_last() = runAppTest {
        val phone = house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        val page = shown(phone)
        assertEquals(emptyList(), page.state.value.conversation)

        page.onIntent(RecitingRequestIntent.Wrote("  السلام عليكم  "))
        house.slow = 5.seconds
        page.onIntent(RecitingRequestIntent.Say)
        page.onIntent(RecitingRequestIntent.Say)
        testScheduler.advanceTimeBy(1.seconds)
        assertTrue(page.state.value.composer.sending)
        // The field takes no key while its line is on its way.
        page.onIntent(RecitingRequestIntent.Wrote("غير ذلك"))
        settle()
        house.slow = 0.seconds
        assertEquals(Composer(), page.state.value.composer, "sent: the field is empty again")
        owner.requests.say(Cast.sara.id, "وعليكم السلام ، متى يناسبك؟")
        settle()
        val at = changeTime(house.now, clock)
        assertEquals(
            listOf(
                SaidLine(mine = true, "السلام عليكم", at),
                SaidLine(mine = false, "وعليكم السلام ، متى يناسبك؟", at),
            ),
            page.state.value.conversation,
        )
        assertTrue(assertIs<RequestStanding.Open>(page.standing).talked)

        // Words with nothing in them are not sent, and a line is kept to its length.
        page.onIntent(RecitingRequestIntent.Wrote("   "))
        page.onIntent(RecitingRequestIntent.Say)
        settle()
        assertEquals(2, page.state.value.conversation.size)
        page.onIntent(RecitingRequestIntent.Wrote("ا".repeat(Said.LONGEST + 5)))
        assertEquals(Said.LONGEST, page.state.value.composer.text.length)
    }

    @Test
    fun a_line_that_was_not_sent_says_so_by_each_cause_keeps_its_words_and_is_sent_again_once() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.asks(Cast.sara)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                page.onIntent(RecitingRequestIntent.Wrote("مساء الجمعة"))
                house.failWith(cause)
                page.onIntent(RecitingRequestIntent.Say)
                settle()
                assertEquals(Composer("مساء الجمعة", failed = Problem.of(cause)), page.state.value.composer, "$cause")
                page.onIntent(RecitingRequestIntent.Say)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.composer.failed, "$cause, twice")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Say)
                settle()
                assertEquals(Composer(), page.state.value.composer, "$cause, mended")
                assertEquals(listOf("مساء الجمعة"), page.state.value.conversation.map { it.text }, "$cause: once")
            }
        }

    // ---- Taken back

    @Test
    fun taking_it_back_asks_first_and_deletes_the_request_and_its_conversation_at_once() = runAppTest {
        val phone = house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        owner.requests.say(Cast.sara.id, "أهلًا")
        val page = shown(phone)
        page.onIntent(RecitingRequestIntent.AskTakeBack)
        assertTrue(page.state.value.takingBack)
        page.onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = false))
        settle()
        assertFalse(page.state.value.takingBack)
        assertIs<RequestStanding.Open>(page.standing, "«ليس الآن» changes nothing")

        page.onIntent(RecitingRequestIntent.AskTakeBack)
        house.slow = 5.seconds
        page.onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(RecitingWork.TakingBack, page.state.value.work)
        settle()
        house.slow = 0.seconds
        assertEquals(RecitingStage.None, page.state.value.stage)
        assertTrue(page.state.value.takenBack, "a line says so")
        assertEquals(emptyList(), page.state.value.conversation)
        assertNull(phone.requests.state.value.mine)
        assertEquals(emptyList(), owner.requests.state.value.toAnswer, "nothing of it can be read")
        page.onIntent(RecitingRequestIntent.TakenBackShown)
        assertFalse(page.state.value.takenBack)

        // At once after taking one back, a new one may begin.
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(RecitingStage.Writing, page.state.value.stage)
        assertEquals(RequestForm(), page.state.value.form)
    }

    @Test
    fun what_is_being_written_is_deleted_the_same_way_and_nothing_of_it_is_kept_afterwards() = runAppTest {
        val (phone, page) = writing()
        page.types(FORM)
        page.onIntent(RecitingRequestIntent.AskTakeBack)
        page.onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = true))
        settle()
        assertEquals(RecitingStage.None, page.state.value.stage)
        assertNull(phone.requests.state.value.mine, "no key typed before the answer is kept after it")
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(RequestForm(), page.state.value.form)
    }

    @Test
    fun taking_back_that_failed_says_its_cause_for_each_of_the_nine_and_is_tried_again() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.asks(Cast.sara)
                val page = RecitingRequestViewModel(phone.session, phone.requests, HouseClock(house))
                page.onIntent(RecitingRequestIntent.Shown)
                settle()
                house.failWith(cause)
                page.onIntent(RecitingRequestIntent.AskTakeBack)
                page.onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = true))
                settle()
                assertEquals(Problem.of(cause), page.state.value.failed, "$cause")
                assertEquals(RecitingWork.TakingBack, page.state.value.failedAt, "$cause")
                assertNotNull(phone.requests.state.value.mine, "$cause: the request is still there")
                house.failWith(null)
                page.onIntent(RecitingRequestIntent.Retry)
                settle()
                assertEquals(RecitingStage.None, page.state.value.stage, "$cause, mended")
            }
        }

    // ---- Answered

    @Test
    fun an_accepted_request_says_so_to_a_person_who_is_now_a_reciter_and_nothing_more_is_written() = runAppTest {
        val phone = house.asks(Cast.sara)
        val page = shown(phone)
        page.onIntent(RecitingRequestIntent.Wrote("كلمة لم تُرسل"))
        house.phoneOf(Cast.owner).requests.accept(Cast.sara.id)
        settle()
        assertEquals(RequestStanding.Accepted(changeTime(house.now, clock)), page.standing)
        assertEquals(Role.Reciter, (phone.session.state.value as SessionState.SignedIn).account.role)
        assertNull(page.state.value.closed, "a person who holds a role reads the request that gave it")
        assertEquals(Composer(), page.state.value.composer, "nothing is written after the answer")
        page.onIntent(RecitingRequestIntent.Wrote("شكرًا"))
        page.onIntent(RecitingRequestIntent.Say)
        page.onIntent(RecitingRequestIntent.AskTakeBack)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertFalse(page.state.value.takingBack, "an answered request is not taken back")
        assertEquals(emptyList(), page.state.value.conversation)
        assertEquals(FORM, page.state.value.form, "what was written stays, to be read")
        // A page made anew is the person's still, though they hold a role now.
        assertIs<RequestStanding.Accepted>(shown(phone).standing)
    }

    @Test
    fun a_declined_request_says_its_sentence_and_the_day_asking_again_becomes_possible() = runAppTest {
        val phone = house.asks(Cast.sara)
        val asked = AskedRequests(phone.requests)
        val page = shown(phone, asked)
        house.phoneOf(Cast.seniorModerator).requests.decline(Cast.sara.id, "  نرجو أن تعود بعد إتمام جزء عمّ. ")
        settle()
        val declined = assertIs<RequestStanding.Declined>(page.standing)
        assertEquals("نرجو أن تعود بعد إتمام جزء عمّ.", declined.sentence)
        assertEquals(changeTime(house.now, clock), declined.at)
        // The stand-in's house begins on 1 January 2027: a week later is the eighth.
        assertEquals(LocalDate(2027, 1, 8), declined.againOn)
        assertFalse(declined.mayAskAgain)
        asked.asks.clear()
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(emptyList(), asked.asks, "before the day, the page offers nothing to press")

        house.pass(7.days - 1.seconds)
        page.onIntent(RecitingRequestIntent.Shown)
        settle()
        assertFalse(assertIs<RequestStanding.Declined>(page.standing).mayAskAgain, "a second short of a week")
        house.pass(1.seconds)
        page.onIntent(RecitingRequestIntent.Shown)
        settle()
        assertTrue(assertIs<RequestStanding.Declined>(page.standing).mayAskAgain)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(RecitingStage.Writing, page.state.value.stage)
        assertEquals(RequestForm(), page.state.value.form, "a new request begins with nothing of the old one")
    }

    @Test
    fun a_decline_with_no_sentence_has_none_and_a_phone_ahead_of_the_service_is_told_not_yet() = runAppTest {
        val phone = house.asks(Cast.sara)
        house.phoneOf(Cast.owner).requests.decline(Cast.sara.id)
        // The phone's clock is eight days ahead of the service's: the page offers «اطلب من جديد», the service says no.
        val ahead = object : app.albayt.core.common.AppClock by clock {
            override fun now() = clock.now() + 8.days
        }
        val page = RecitingRequestViewModel(phone.session, phone.requests, ahead)
        page.onIntent(RecitingRequestIntent.Shown)
        settle()
        val declined = assertIs<RequestStanding.Declined>(page.standing)
        assertNull(declined.sentence)
        assertTrue(declined.mayAskAgain)
        page.onIntent(RecitingRequestIntent.Begin)
        settle()
        assertEquals(RequestRefusal.NotYet, page.state.value.refused, "the rules' own reason, said as it is")
        assertIs<RequestStanding.Declined>(page.standing)
        assertNull(page.state.value.work)
    }

    // ---- Every refusal

    @Test
    fun an_answer_that_came_first_is_said_in_the_rules_reason_when_the_phone_had_not_heard_of_it() = runAppTest {
        val phone = house.asks(Cast.sara)
        // The phone still shows the request as open; an owner has accepted it meanwhile.
        val behind = NotYetTold(phone.requests)
        val page = shown(phone, behind)
        house.phoneOf(Cast.owner).requests.accept(Cast.sara.id)
        page.onIntent(RecitingRequestIntent.AskTakeBack)
        page.onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = true))
        settle()
        assertEquals(RequestRefusal.Over, page.state.value.refused)
        assertNull(page.state.value.work)
        assertFalse(page.state.value.takenBack)

        page.onIntent(RecitingRequestIntent.Wrote("هل من رد؟"))
        page.onIntent(RecitingRequestIntent.Say)
        settle()
        assertEquals(RequestRefusal.Over, page.state.value.refused)
        assertEquals(Composer("هل من رد؟"), page.state.value.composer, "the words are not lost, and nothing turns")
    }

    @Test
    fun every_refusal_the_rules_give_is_shown_as_what_it_is() = runAppTest {
        for (why in RequestRefusal.entries) {
            val house = StandInHouse()
            val phone = house.phoneOf(Cast.sara)
            val page = RecitingRequestViewModel(phone.session, RefusingRequests(phone.requests, why), HouseClock(house))
            page.onIntent(RecitingRequestIntent.Shown)
            settle()
            page.onIntent(RecitingRequestIntent.Begin)
            settle()
            val state = page.state.value
            assertNull(state.work, "$why: nothing is left turning")
            when (why) {
                // The page is not this person's after all: it closes, in that reason.
                RequestRefusal.NeedsAccount, RequestRefusal.HoldsARole -> assertEquals(why, state.closed, "$why")
                // It is so already: the seam says how it is.
                RequestRefusal.AlreadySo -> assertNull(state.refused, "$why")
                // No page asks for the room: a page that did is at fault.
                RequestRefusal.RoomClosed -> assertEquals(Problem.of(Cause.Unexpected), state.failed, "$why")
                else -> assertEquals(why, state.refused, "$why")
            }
        }
    }
}
