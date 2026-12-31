package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.VerseFonts
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.model.PageFont
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * A question about an ayah from the listener's page (design v10 L3e, L3f; docs/specs/screens/live.md, "A question about
 * an ayah"), over the stand-in for the service, which runs the real rules, with the reciter on a phone of his own.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnQuestionTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val sound = FakeLiveSound()
    private val reciter = house.phone("his-phone")
    private val pages = ViewModelStore()
    private val live get() = house.scriptedLive

    private suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        who: CastMember? = Cast.layla,
    ): LiveViewModel {
        reciter.signInAs(Cast.reciter)
        if (who != null) phone.signInAs(who)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        reciter.lives.ask(live, PlaceAsk.MovePlace(HERE))
        val verses = LiveVerses(PagedQuran(), VerseFonts { MutableStateFlow(PageFont.Fallback) }, dispatchers)
        val page = LiveViewModel(
            live,
            phone.lives,
            phone.schedule,
            phone.session,
            verses,
            LivePortions(PagedQuran(), PagedQuran()),
            TypedPlaces(),
            beside(phone.lives, sound, phone.session, dispatchers),
            sound,
            WhatTakesAMicrophone(FakePhoneCalls(), FakeNetworkInfo()),
            FakeNetworkInfo(),
            ChatMemory(),
            HouseClock(house),
            MutableSharedFlow(),
            testTimeSource,
        ).also { pages.put("live", it) }
        runCurrent()
        does(page, LiveIntent.Shown)
        return page
    }

    private fun TestScope.does(page: LiveViewModel, intent: LiveIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    private suspend fun TestScope.reciterMovesTo(ayah: Ayah) {
        assertIs<Answer.Done<*>>(reciter.lives.ask(live, PlaceAsk.MovePlace(ayah)))
        runCurrent()
    }

    private val LiveViewModel.at get() = assertIs<PlaceShown.At>(assertIs<LivePage.OnAir>(state.value.page).live.place)
    private val LiveViewModel.sheet get() = state.value.askSheet
    private val LiveViewModel.said get() = state.value.said

    /** What the reciter is told: how many asked, by the ayah and the subject. */
    private fun told(): Map<Pair<Ayah, SubjectId>, Int> =
        assertIs<LiveLink.In>(reciter.lives.state.value).seen.view.running?.questions.orEmpty()
            .flatMap { (ayah, counts) -> counts.map { (subject, count) -> (ayah to subject) to count } }
            .toMap()

    @Test
    fun the_sheet_is_about_the_ayah_in_the_band_with_the_lives_own_subjects_and_nothing_chosen() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            assertTrue(page.state.value.asks)
            does(page, LiveIntent.Ask)
            val sheet = assertNotNull(page.sheet)
            assertEquals(HERE, sheet.about.ayah)
            assertEquals(listOf(WORD, RECITATION), sheet.subjects.map { it.id })
            assertEquals("معنى كلمة في الآية", sheet.subjects.first().about)
            assertNull(sheet.chosen)
            does(page, LiveIntent.SendQuestion)
            assertEquals(emptyMap(), told(), "nothing is sent before a subject is chosen")
            assertNotNull(page.sheet)
            does(page, LiveIntent.CloseAsk)
            assertNull(page.sheet)
        }

    @Test
    fun sent_the_sheet_closes_the_wheel_is_the_reciters_and_the_line_offers_to_take_it_back() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            does(page, LiveIntent.Browse(page.at.band.place + 2, moving = false))
            val rolled = page.at.band
            does(page, LiveIntent.Ask)
            does(page, LiveIntent.ChooseSubject(WORD))
            does(page, LiveIntent.SendQuestion)
            assertNull(page.sheet)
            assertFalse(page.at.browsing, "back with the reciter")
            val about = Ayah(rolled.key.surah, rolled.key.ayah)
            val said = assertIs<LiveSaid.QuestionSent>(page.said)
            assertEquals(about, said.about.ayah)
            assertEquals(mapOf((about to WORD) to 1), told())
            pass(5.seconds)
            assertNull(page.said)

            // The same again is shown as asked, and not taken; another subject is.
            does(page, LiveIntent.Browse(rolled.place, moving = false))
            does(page, LiveIntent.Ask)
            assertEquals(setOf(WORD), page.sheet?.asked)
            does(page, LiveIntent.ChooseSubject(WORD))
            assertNull(page.sheet?.chosen)
            does(page, LiveIntent.ChooseSubject(RECITATION))
            does(page, LiveIntent.SendQuestion)
            assertEquals(2, told().size)
        }

    /** «تراجع» for five seconds, counted from the press: what is offered is what the service still takes. */
    @Test
    fun taken_back_it_is_gone_from_the_reciter_and_may_be_asked_again() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        asks(page)
        does(page, LiveIntent.TakeBackQuestion)
        assertNull(page.said)
        assertEquals(emptyMap(), told())
        does(page, LiveIntent.Ask)
        assertEquals(emptySet(), page.sheet?.asked)
        does(page, LiveIntent.CloseAsk)

        house.slow = 1500.milliseconds
        val pressed = currentTime
        asks(page)
        pass(1500.milliseconds)
        assertIs<LiveSaid.QuestionSent>(page.said)
        pass(3400.milliseconds)
        assertIs<LiveSaid.QuestionSent>(page.said)
        pass(200.milliseconds)
        assertNull(page.said, "${currentTime - pressed} ms after the press")
    }

    @Test
    fun one_too_late_to_be_taken_back_says_so_and_stays() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        asks(page)
        house.pass(6.seconds)
        does(page, LiveIntent.TakeBackQuestion)
        assertEquals<LiveSaid?>(LiveSaid.QuestionStays, page.said)
        assertEquals(1, told().size)
    }

    @Test
    fun one_asked_from_another_phone_of_theirs_is_shown_as_asked_here() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Ask)
        does(page, LiveIntent.ChooseSubject(WORD))
        val other = house.phone("their-other-phone").also { it.signInAs(Cast.layla) }
        other.lives.ask(live, PresenceAsk.Enter())
        other.lives.ask(live, PlaceAsk.AskAbout(HERE, WORD))
        runCurrent()
        assertEquals(setOf(WORD), page.sheet?.asked, "also in a sheet that is open")
        assertNull(page.sheet?.chosen)
        does(page, LiveIntent.SendQuestion)
        assertEquals(mapOf((HERE to WORD) to 1), told())
    }

    /** Every refusal the service has for one, in a request that was on its way as it became so. */
    @Test
    fun what_the_service_refuses_is_said_or_shown_and_never_passed_over() = runAppTest { dispatchers ->
        page(dispatchers)
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        fun saidOf(why: Refusal): Pair<LiveSaid?, Boolean> {
            var said: LiveSaid? = null
            var signsIn = false
            val refusing = object : Lives by phone.lives {
                override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> = Answer.Refused(why)
            }
            val question = OwnQuestion(
                live,
                refusing,
                object : OwnQuestion.Page {
                    override fun launch(work: suspend () -> Unit) = backgroundScope.launch { work() }
                    override fun changed() = Unit
                    override fun say(now: LiveSaid) {
                        said = now
                    }
                    override fun theQuestionIsGone() = Unit
                    override fun backToTheReciter() = Unit
                    override fun signIn() {
                        signsIn = true
                    }
                },
                testTimeSource,
            )
            question.seen(seen, returning = false)
            question.open(AskedAbout(HERE, "البقرة"))
            question.choose(WORD)
            question.send()
            runCurrent()
            return said to signsIn
        }
        assertEquals(LiveSaid.QuestionAskedBefore to false, saidOf(Refusal.AlreadySo))
        assertEquals(null to true, saidOf(Refusal.NeedsAccount))
        assertEquals(null to false, saidOf(Refusal.LiveEnded), "the page says it")
        val unexpected = LiveSaid.NotDone(Pressed.SendQuestion, Problem.of(Cause.Unexpected))
        assertEquals(unexpected to false, saidOf(Refusal.NoSuchSubject))
    }

    @Test
    fun one_that_does_not_come_through_says_why_by_each_cause_and_keeps_what_was_chosen() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        Cause.entries.forEach { cause ->
            house.failWith(cause)
            asks(page)
            assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.SendQuestion, Problem.of(cause)), page.said, "$cause")
        }
        does(page, LiveIntent.Ask)
        assertEquals(WORD, page.sheet?.chosen, "one press sends it again")
        house.failWith(null)
        does(page, LiveIntent.SendQuestion)
        assertEquals(1, told().size)

        house.failWith(Cause.Service)
        does(page, LiveIntent.TakeBackQuestion)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.TakeBackQuestion, Problem.of(Cause.Service)), page.said)
        house.failWith(null)
        does(page, LiveIntent.Ask)
        assertEquals(setOf(WORD), page.sheet?.asked, "it is still there")
    }

    /** The ayah stays over its sheet: the recitation goes on, and so do the twenty seconds of a wheel left alone. */
    @Test
    fun the_wheel_waits_on_the_ayah_while_the_sheet_is_open() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Ask)
        reciterMovesTo(NEXT)
        pass(60.seconds)
        assertEquals(HERE.ayah, page.at.band.key.ayah)
        assertEquals(HERE, page.sheet?.about?.ayah)
        does(page, LiveIntent.CloseAsk)
        assertEquals(HERE.ayah, page.at.band.key.ayah, "left there, it returns as any wheel does")
        pass(21.seconds)
        assertEquals(NEXT.ayah, page.at.band.key.ayah)
    }

    @Test
    fun a_visitor_is_offered_the_way_in_and_the_reciter_none() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = null)
        assertTrue(page.state.value.asks)
        does(page, LiveIntent.Ask)
        assertNull(page.sheet)
        assertEquals(LiveEffect.SignIn, page.effects.first())
    }

    @Test
    fun his_own_second_phone_asks_him_nothing() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = Cast.reciter)
        assertFalse(page.state.value.asks)
        does(page, LiveIntent.Ask)
        assertNull(page.sheet)
    }

    @Test
    fun a_question_in_a_break_is_about_its_fixed_ayah() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        reciter.lives.ask(live, StateAsk.StartBreak)
        reciter.lives.ask(live, PlaceAsk.ShowAyah(NEXT))
        runCurrent()
        does(page, LiveIntent.Ask)
        assertEquals(NEXT, page.sheet?.about?.ayah)
        does(page, LiveIntent.ChooseSubject(WORD))
        does(page, LiveIntent.SendQuestion)
        assertEquals(mapOf((NEXT to WORD) to 1), told())
        assertIs<LiveSaid.QuestionSent>(page.said)
    }

    @Test
    fun a_break_keeps_the_open_sheet_and_the_lives_end_closes_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Ask)
        does(page, LiveIntent.ChooseSubject(WORD))
        reciter.lives.ask(live, StateAsk.StartBreak)
        runCurrent()
        does(page, LiveIntent.SendQuestion)
        assertEquals(1, told().size, "the rules take one in a break too")
        reciter.lives.ask(live, StateAsk.Resume)
        runCurrent()
        does(page, LiveIntent.Ask)
        reciter.lives.ask(live, StateAsk.End(keepChat = false))
        runCurrent()
        assertNull(page.sheet)
        assertFalse(page.state.value.asks)
    }

    /** A person on the stage is a person inside, and may ask as anyone. */
    @Test
    fun somebody_on_the_stage_asks_too() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        phone.lives.ask(live, StageAsk.RaiseHand)
        reciter.lives.ask(live, StateAsk.StartBreak)
        reciter.lives.ask(live, StageAsk.Accept(Cast.layla.id))
        reciter.lives.ask(live, StateAsk.Resume)
        runCurrent()
        asks(page)
        assertEquals(1, told().size)
        assertEquals(Refusal.AlreadySo, (phone.lives.ask(live, PlaceAsk.AskAbout(HERE, WORD)) as Answer.Refused).why)
    }

    private fun TestScope.asks(page: LiveViewModel) {
        does(page, LiveIntent.Ask)
        does(page, LiveIntent.ChooseSubject(WORD))
        does(page, LiveIntent.SendQuestion)
    }

    private companion object {
        val HERE = Ayah(2, 142)
        val NEXT = Ayah(2, 143)
        val WORD = SubjectId("word")
        val RECITATION = SubjectId("recitation")
    }
}
