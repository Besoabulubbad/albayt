package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveLeaving
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.MicrophoneOpening
import app.albayt.core.domain.NoLiveSound
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.SoundLevels
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.live.Ask
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import app.albayt.core.live.Ayah as LiveAyah

/**
 * The reciter's page of his live (design v10 S2, S3, S3b, S4, S7; docs/specs/screens/live.md, "The reciter's page"),
 * over the stand-in for the service, which runs the real rules, a sound the test answers for, and a small Mushaf:
 * the check and beginning, being heard and not being heard for every reason there is, the place, the break and the
 * ayah it shows, the end, his connection lost and back, and a role taken away. A second phone listens, so what he
 * does is read where it is meant to arrive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "TooManyFunctions") // one test for each thing he does or is told
class ReciteViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val listener = house.phone("a-listener")
    private val quran = PagedQuran()
    private val reading = StillReading()
    private val sound = FakeLiveSound()
    private val pages = ViewModelStore()
    private val memory = ChatMemory()
    private val beats = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var opened = 0
    private val live: LiveId get() = house.scriptedLive

    private suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        by: CastMember? = Cast.reciter,
        of: LiveId = live,
        on: StandInPhone = phone,
        heardBy: LiveSound = sound,
        lives: Lives = on.lives,
    ): ReciteViewModel {
        if (by != null) on.signInAs(by)
        on.schedule.refresh()
        val portions = LivePortions(quran, quran)
        val mushaf = ReadMushaf(quran, reading)
        val leaving = LiveLeaving(on.lives, dispatchers)
        val fonts = NoPageFonts()
        return ReciteViewModel(
            of,
            lives,
            on.schedule,
            on.session,
            mushaf,
            portions,
            fonts,
            leaving,
            heardBy,
            memory,
            HouseClock(house),
            beats,
        ).also {
            pages.put("recite-${opened++}", it)
            runCurrent()
        }
    }

    /** The page of a live that he began and is heard in. */
    private suspend fun TestScope.reciting(dispatchers: TestDispatcherProvider): ReciteViewModel {
        val page = page(dispatchers)
        does(page, ReciteIntent.Begin)
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(Heard.Yes, page.on.heard)
        return page
    }

    private fun TestScope.does(page: ReciteViewModel, intent: ReciteIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    private val ReciteViewModel.on: RecitedLive get() = assertNotNull(state.value.live, "${state.value.page}")
    private val ReciteViewModel.now: RecitePage get() = state.value.page

    private fun StandInPhone.sees(): LiveView = assertIs<LiveLink.In>(lives.state.value).seen.view

    private suspend fun StandInPhone.enters() = lives.ask(live, PresenceAsk.Enter())

    private suspend fun TestScope.moderator(): StandInPhone =
        house.phone("a-moderator").also {
            it.signInAs(Cast.otherModerator)
            it.enters()
            runCurrent()
        }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    // ---- The check, and beginning (S2)

    @Test
    fun his_live_to_come_opens_at_the_check_with_what_he_will_recite_and_nothing_begun() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        assertEquals(RecitePage.Check(), page.now)
        val state = page.state.value
        assertEquals("تلاوة المساء", state.title)
        assertEquals(AyahKey(2, 142), state.portion?.from?.key)
        assertEquals(AyahKey(2, 202), state.portion?.to?.key, "the whole of the third hizb")
        assertEquals(142, state.mushaf.opening, "the Mushaf opens at the first page of what is recited")
        assertEquals(LiveLink.Out, phone.lives.state.value)
        assertEquals(emptyList(), sound.joined, "no sound is joined before the live begins")

        does(page, ReciteIntent.Back)
        assertEquals(ReciteEffect.Back, page.effects.first(), "the check is left at once")
    }

    @Test
    fun beginning_puts_the_live_on_air_and_the_microphone_opens_when_the_server_lets_him() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ReciteIntent.Begin)
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(listOf(live), sound.joined)
        assertEquals(Heard.Joining, page.on.heard, "on air, and not heard yet: the page says so at once")
        assertEquals(0, sound.asked)

        sound.state.value = SoundState.Joining
        runCurrent()
        assertEquals(Heard.Joining, page.on.heard)
        sound.state.value = SoundState.On()
        runCurrent()
        assertEquals(Heard.NoLeave, page.on.heard, "the sound is on and the server does not let him speak yet")
        assertEquals(0, sound.asked, "a microphone is not asked for without leave")

        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(1, sound.asked)
        assertEquals(Heard.Yes, page.on.heard)

        listener.enters()
        assertEquals(Phase.Reciting, listener.sees().phase, "whoever enters finds him reciting")
    }

    @Test
    fun beginning_that_fails_by_each_of_the_nine_causes_stays_at_the_check_and_says_why() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        var again = false
        Cause.entries.forEach { cause ->
            house.failWith(cause)
            does(page, ReciteIntent.Begin)
            assertEquals(RecitePage.Check(failed = Tried(Problem.of(cause, again))), page.now, "$cause")
            assertEquals(emptyList(), sound.joined)
            again = true
        }
        house.failWith(null)
        does(page, ReciteIntent.Begin)
        assertEquals(Phase.Reciting, page.on.phase, "and the same press begins it once it can")
    }

    @Test
    fun ten_seconds_with_no_answer_is_said_and_the_same_press_goes_in_if_it_had_begun() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        house.slow = 11.seconds
        does(page, ReciteIntent.Begin)
        assertEquals(RecitePage.Check(beginning = true), page.now)
        pass(10.seconds)
        assertEquals(RecitePage.Check(failed = Tried(null)), page.now)

        // The press had arrived after all: the live runs, begun by him, and pressing again is a way in.
        house.slow = Duration.ZERO
        val other = house.phone("his-other-phone").also { it.signInAs(Cast.reciter) }
        other.lives.ask(live, StateAsk.Begin)
        does(page, ReciteIntent.Begin)
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(AyahKey(2, 142), page.on.place?.key, "and it has its place, as if the first press had answered")
        // The seat is on the phone that began it, and he is heard from this one: his sound goes where he does.
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(Heard.Yes, page.on.heard)
    }

    @Test
    fun a_voice_server_that_is_not_there_is_said_and_the_same_press_begins_it_when_it_is_back() = runAppTest { on ->
        val away = VoiceAway(phone.lives)
        val page = page(on, lives = away)
        does(page, ReciteIntent.Begin)
        assertEquals(RecitePage.Check(failed = Tried(null, voiceAway = true)), page.now)
        assertEquals(emptyList(), sound.joined)
        away.isAway = false
        does(page, ReciteIntent.Begin)
        assertEquals(Phase.Reciting, page.on.phase)
    }

    /** The service while the program beside the voice server is not there: no live begins (ADR 0059). */
    private class VoiceAway(private val real: Lives) : Lives by real {
        var isAway = true
        override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> =
            if (isAway && ask == StateAsk.Begin) Answer.Refused(Refusal.VoiceNotThere) else real.ask(live, ask)
    }

    @Test
    fun a_build_with_no_voice_says_so_and_asks_nothing_of_the_live() = runAppTest { dispatchers ->
        val page = page(dispatchers, heardBy = NoLiveSound)
        assertEquals(RecitePage.NoVoice, page.now)
        does(page, ReciteIntent.Begin)
        assertEquals(RecitePage.NoVoice, page.now)
        listener.schedule.refresh()
        assertIs<LiveLink.Out>(phone.lives.state.value)
    }

    @Test
    fun another_persons_live_and_one_that_is_gone_cannot_be_begun_from_here() = runAppTest { dispatchers ->
        assertEquals(RecitePage.Refused(Refusal.NotTheReciter), page(dispatchers, by = Cast.otherReciter).now)
        val gone = page(dispatchers, of = LiveId("no-such-live"), on = house.phone("another"))
        assertEquals(RecitePage.Ended(null), gone.now)
    }

    @Test
    fun a_role_taken_while_he_checks_refuses_the_beginning_in_its_own_words() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val owner = house.phone("an-owner").also { it.signInAs(Cast.topOwner) }
        owner.house.setRole(Cast.reciter.id, Role.Member)
        runCurrent()
        does(page, ReciteIntent.Begin)
        assertEquals(RecitePage.Refused(Refusal.NotAReciter), page.now)
    }

    // ---- The place (S3, S3b)

    @Test
    fun the_live_begins_at_the_first_ayah_he_announced_and_so_do_the_listeners() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        assertEquals(AyahKey(2, 142), page.state.value.portion?.from?.key, "the check names it before he presses")
        does(page, ReciteIntent.Begin)
        assertEquals(AyahKey(2, 142), page.on.place?.key)
        listener.enters()
        assertEquals(LiveAyah(2, 142), listener.sees().place, "who enters is not left to wonder where he is")
        // A live he comes back to is where it was, and is not begun again.
        does(page, ReciteIntent.TapWord(150, 0, 0))
        does(page, ReciteIntent.Shown(150))
        does(page, ReciteIntent.TapWord(150, 0, 0))
        pages.clear()
        runCurrent()
        assertEquals(LiveAyah(2, 150), page(dispatchers, by = null).on.place?.let { LiveAyah(2, it.key.ayah) })
    }

    @Test
    fun a_press_on_an_ayah_is_where_he_is_and_a_held_one_has_its_two_acts() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        does(page, ReciteIntent.TapWord(page = 143, line = 0, word = 1))
        assertNull(page.state.value.mushaf.pressed, "one press, and nothing to answer")
        assertEquals(AyahKey(2, 143), page.on.place?.key)
        assertNull(page.on.going)
        assertEquals(LiveAyah(2, 143), listener.sees().place, "and a listener is shown it")
        assertNull(page.state.value.mushaf.turnTo, "the page he is looking at does not turn for his own press")
        // Nor when something else of the live changes while his press is on its way.
        house.slow = 1.seconds
        does(page, ReciteIntent.TapWord(141, 0, 0))
        house.slow = Duration.ZERO
        house.phone("another-listener").enters()
        pass(1.seconds)
        assertEquals(LiveAyah(2, 141), listener.sees().place)
        assertEquals(AyahKey(2, 141), page.on.place?.key)
        assertNull(page.state.value.mushaf.turnTo)
        does(page, ReciteIntent.TapWord(143, 0, 0))

        does(page, ReciteIntent.HoldWord(142, 0, 0))
        assertEquals(AyahKey(2, 142), page.state.value.mushaf.pressed)
        assertEquals(AyahKey(2, 143), page.on.place?.key, "held, it moves nothing")
        does(page, ReciteIntent.HereIAm)
        assertNull(page.state.value.mushaf.pressed, "the acts go once one is chosen")
        assertEquals(LiveAyah(2, 142), listener.sees().place)
        // The ayah he is at already is no refusal to say.
        does(page, ReciteIntent.TapWord(142, 0, 0))
        assertNull(page.state.value.said)
        does(page, ReciteIntent.HoldWord(142, 0, 0))
        does(page, ReciteIntent.LetGo)
        assertNull(page.state.value.mushaf.pressed)
        assertEquals(0, reading.moved, "his own place of reading is not the live's")
    }

    @Test
    fun the_ayah_is_lit_under_his_finger_and_of_quick_presses_the_last_one_counts() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        house.slow = 1.seconds
        does(page, ReciteIntent.TapWord(143, 0, 0))
        assertEquals(AyahKey(2, 143), page.on.going, "lit at once")
        assertEquals(AyahKey(2, 142), page.on.place?.key, "and what the listeners are shown is still said as it is")
        assertFalse(page.state.value.busy, "a press on the page holds no button")
        does(page, ReciteIntent.TapWord(141, 0, 0))
        assertEquals(AyahKey(2, 141), page.on.going)
        pass(1.seconds)
        assertEquals(AyahKey(2, 141), page.on.going, "the first arrived, and he is not there any more")
        pass(1.seconds)
        assertNull(page.on.going)
        assertEquals(AyahKey(2, 141), page.on.place?.key)
        assertEquals(LiveAyah(2, 141), listener.sees().place)

        // One that does not come through goes out, and is said.
        house.slow = Duration.ZERO
        house.failWith(Cause.Service)
        does(page, ReciteIntent.TapWord(143, 0, 0))
        assertNull(page.on.going)
        assertEquals(AyahKey(2, 141), page.on.place?.key, "the page is true")
        assertEquals(ReciteSaid.NotDone(Problem.of(Cause.Service)), page.state.value.said)
    }

    @Test
    fun a_place_moved_to_another_page_turns_the_page_to_it() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val moderator = moderator()
        moderator.lives.ask(live, PlaceAsk.MovePlace(LiveAyah(2, 150)))
        runCurrent()
        assertEquals(AyahKey(2, 150), page.on.place?.key)
        assertEquals(150, page.state.value.mushaf.turnTo)
        assertIs<ScreenState.Content<*>>(page.state.value.mushaf.pages[150], "the page is read before it is turned to")
        does(page, ReciteIntent.Turned)
        assertNull(page.state.value.mushaf.turnTo)

        // An address the Quran does not have lights nothing and turns nothing.
        moderator.lives.ask(live, PlaceAsk.MovePlace(LiveAyah(2, 999)))
        runCurrent()
        assertNull(page.on.place)
        assertNull(page.state.value.mushaf.turnTo)
    }

    @Test
    fun a_page_that_cannot_be_read_says_so_and_is_read_again_by_its_press() = runAppTest { dispatchers ->
        quran.broken = true
        val page = page(dispatchers)
        assertIs<ScreenState.Error>(page.state.value.mushaf.pages[142])
        quran.broken = false
        does(page, ReciteIntent.RetryPage(142))
        assertIs<ScreenState.Content<*>>(page.state.value.mushaf.pages[142])
        does(page, ReciteIntent.Shown(200))
        assertEquals(setOf(141, 142, 143, 199, 200, 201), page.state.value.mushaf.pages.keys, "and those beside it")
    }

    // ---- The break (S4)

    @Test
    fun a_break_closes_his_microphone_shows_the_ayah_he_chose_and_play_opens_it_again() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        does(page, ReciteIntent.TapWord(142, 0, 0))
        does(page, ReciteIntent.HoldWord(143, 0, 0))
        does(page, ReciteIntent.ShowIt)
        val said = assertIs<ReciteSaid.WillShow>(page.state.value.said)
        assertEquals(AyahKey(2, 143), said.place.key)
        assertEquals(LiveAyah(2, 142), listener.sees().place, "nobody is told of it before the break")

        does(page, ReciteIntent.StartBreak)
        assertEquals(Phase.Break, page.on.phase)
        assertEquals(Heard.InBreak, page.on.heard)
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen, "the phone's microphone is let go")
        assertEquals(AyahKey(2, 143), page.on.shown?.key)
        assertEquals(LiveAyah(2, 143), listener.sees().place)

        // In a break a press on another ayah shows that one at once: there are no two acts.
        does(page, ReciteIntent.TapWord(141, 0, 0))
        assertNull(page.state.value.mushaf.pressed)
        assertEquals(LiveAyah(2, 141), listener.sees().place)
        assertEquals(AyahKey(2, 141), page.on.shown?.key)

        does(page, ReciteIntent.Resume)
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(Heard.Yes, page.on.heard, "the play opens his microphone again")
        assertEquals(2, sound.asked)
        assertEquals(AyahKey(2, 142), page.on.place?.key, "and he is where he left off")
    }

    @Test
    fun play_goes_on_from_the_page_where_he_stopped() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        // He reads from page to page and presses nothing: the live's own place is still where he began.
        does(page, ReciteIntent.Shown(150))
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.TapWord(150, 0, 0))
        assertEquals(AyahKey(2, 150), page.on.shown?.key)
        does(page, ReciteIntent.Turned)
        does(page, ReciteIntent.Resume)
        assertEquals(AyahKey(2, 142), page.on.place?.key)
        assertNull(page.state.value.mushaf.turnTo, "it does not go back to the ayah he pressed last")

        // An ayah of another page is for whoever listens: the play turns back, from any of those he showed one of.
        does(page, ReciteIntent.StartBreak)
        for (shown in listOf(170, 180)) {
            does(page, ReciteIntent.Shown(shown))
            does(page, ReciteIntent.TapWord(shown, 0, 0))
            does(page, ReciteIntent.Turned)
        }
        does(page, ReciteIntent.Shown(170))
        does(page, ReciteIntent.Resume)
        assertEquals(150, page.state.value.mushaf.turnTo)
        does(page, ReciteIntent.Shown(150))
        does(page, ReciteIntent.Turned)

        // So does one he chose for the break before it began, which the break turned to by itself.
        does(page, ReciteIntent.Shown(148))
        does(page, ReciteIntent.HoldWord(148, 0, 0))
        does(page, ReciteIntent.ShowIt)
        does(page, ReciteIntent.Shown(151))
        does(page, ReciteIntent.StartBreak)
        assertEquals(148, page.state.value.mushaf.turnTo)
        does(page, ReciteIntent.Shown(148))
        does(page, ReciteIntent.Turned)
        does(page, ReciteIntent.Resume)
        assertEquals(151, page.state.value.mushaf.turnTo)
        does(page, ReciteIntent.Shown(151))
        does(page, ReciteIntent.Turned)

        // A page he turned to in the break, and showed nothing of, is where he means to go on.
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.Shown(152))
        does(page, ReciteIntent.Resume)
        assertNull(page.state.value.mushaf.turnTo)
    }

    @Test
    fun one_who_came_in_during_the_break_goes_on_from_the_place_of_the_live() = runAppTest { dispatchers ->
        val before = reciting(dispatchers)
        does(before, ReciteIntent.Shown(150))
        does(before, ReciteIntent.TapWord(150, 0, 0))
        does(before, ReciteIntent.StartBreak)
        does(before, ReciteIntent.Shown(160))
        does(before, ReciteIntent.TapWord(160, 0, 0))
        assertEquals(AyahKey(2, 160), before.on.shown?.key)
        pages.clear()
        runCurrent()
        val page = page(dispatchers, by = null)
        assertEquals(160, page.state.value.mushaf.turnTo, "the break is at the ayah that is shown")
        does(page, ReciteIntent.Resume)
        assertEquals(150, page.state.value.mushaf.turnTo, "no page of his is known, and the place is")
    }

    @Test
    fun a_break_begun_while_the_microphone_is_opening_leaves_it_closed() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ReciteIntent.Begin)
        page.onIntent(ReciteIntent.StartBreak)
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(Heard.InBreak, page.on.heard)
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen)
    }

    // ---- His own microphone

    @Test
    fun he_closes_and_opens_his_microphone_while_he_recites_and_whoever_listens_is_shown_it() = runAppTest { on ->
        val page = reciting(on)
        listener.enters()
        assertTrue(listener.seesHimOpen())
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.ClosedByHim, page.on.heard)
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen, "the phone's microphone is let go")
        assertFalse(listener.seesHimOpen(), "nobody wonders at the silence")
        assertEquals(Phase.Reciting, page.on.phase, "and nothing is ended")
        assertFalse(page.on.unheard, "it is his choice: the page does not take it for a fault")
        pass(1.minutes)
        assertEquals(Heard.ClosedByHim, page.on.heard, "nothing opens it for him")
        assertFalse(page.on.unheard)

        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.Yes, page.on.heard)
        assertTrue(listener.seesHimOpen())
    }

    @Test
    fun a_break_finds_it_closed_he_may_open_it_there_and_going_on_opens_it() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        does(page, ReciteIntent.StartBreak)
        assertEquals(Heard.InBreak, page.on.heard)
        assertFalse(listener.seesHimOpen())
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.Yes, page.on.heard, "he speaks with whoever listens")
        assertTrue(listener.seesHimOpen())
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.InBreak, page.on.heard)

        // Closed by him before the break or not, going on is going on to be heard.
        does(page, ReciteIntent.Resume)
        assertEquals(Heard.Yes, page.on.heard)
        does(page, ReciteIntent.Microphone)
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.Resume)
        assertEquals(Heard.Yes, page.on.heard)
        // Opened in one break, it is closed at the next.
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.Microphone)
        does(page, ReciteIntent.Resume)
        does(page, ReciteIntent.StartBreak)
        assertEquals(Heard.InBreak, page.on.heard)
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen)
    }

    @Test
    fun a_microphone_he_closed_stays_closed_through_a_cut_and_is_told_when_it_can_be() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        house.failWith(Cause.Lost)
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.ClosedByHim, page.on.heard, "closed at once, whatever the service answers")
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen)
        house.failWith(null)
        house.pass(6.seconds)
        beats.tryEmit(Unit)
        runCurrent()
        assertFalse(listener.seesHimOpen(), "told once it could be")

        phone.dropConnection()
        runCurrent()
        house.pass(5.seconds)
        phone.comeBack()
        runCurrent()
        assertEquals(Heard.ClosedByHim, page.on.heard, "as he left it")
    }

    @Test
    fun a_microphone_something_else_closed_is_shown_to_whoever_listens_too() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = false)
        runCurrent()
        assertFalse(listener.seesHimOpen())
        does(page, ReciteIntent.TryToBeHeard)
        assertTrue(listener.seesHimOpen())
    }

    private fun StandInPhone.seesHimOpen() = sees().stage.single { it.person == Cast.reciter.id }.micOpen

    // ---- Never unheard without knowing it

    /**
     * The fault of 28 December 2026: after a cut he was heard for twenty seconds under a page that said that he was
     * not. Whatever his live, his connection and his sound are, his page says "heard" exactly while his microphone is
     * sent: also while something is still closing it or opening it for him.
     */
    @Test
    fun his_page_says_that_he_is_heard_exactly_while_his_microphone_is_sent() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        var read = 0
        fun isTrue(where: String) {
            assertEquals(sound.isSent, page.on.heard == Heard.Yes, "$where , ${sound.state.value} , ${page.on.heard}")
            read++
        }
        fun withEachSound(where: String) = everySound().forEach { said ->
            sound.closingWaits = CompletableDeferred()
            sound.openingWaits = CompletableDeferred()
            sound.state.value = said
            runCurrent()
            isTrue("$where, on its way")
            sound.closingWaits?.complete(Unit)
            sound.openingWaits?.complete(Unit)
            runCurrent()
            isTrue(where)
        }
        withEachSound("he recites")
        does(page, ReciteIntent.Microphone)
        withEachSound("he recites with his microphone closed")
        phone.dropConnection()
        withEachSound("cut off from his live")
        phone.comeBack()
        withEachSound("back")
        does(page, ReciteIntent.StartBreak)
        assertEquals(Phase.Break, page.on.phase)
        withEachSound("a break")
        does(page, ReciteIntent.Microphone)
        withEachSound("a break in which he speaks")
        assertEquals(6 * 2 * everySound().size, read)
    }

    /** Each thing the sound can say of itself. */
    private fun everySound(): List<SoundState> =
        listOf(SoundState.Off, SoundState.Joining, SoundState.NeedsLocalNetwork) +
            SoundStop.entries.map(SoundState::Stopped) +
            Cause.entries.map(SoundState::Failed) +
            listOf(false, true).flatMap { returning ->
                listOf(false to false, true to false, true to true).map { (maySpeak, open) ->
                    SoundState.On(maySpeak, open, returning)
                }
            }

    @Test
    fun what_he_closes_while_it_opens_is_closed_at_once_and_never_opens() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        does(page, ReciteIntent.Microphone)
        val waits = CompletableDeferred<Unit>()
        sound.openingWaits = waits
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.Joining, page.on.heard)
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.ClosedByHim, page.on.heard)
        waits.complete(Unit)
        runCurrent()
        assertFalse(sound.isSent)
        assertEquals(Heard.ClosedByHim, page.on.heard)
        sound.openingWaits = null
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.Yes, page.on.heard, "and the next press opens it")
    }

    /** He is shown it as open for the moment it is; whoever listens is told of none that opens in a break. */
    @Test
    fun a_microphone_the_break_is_closing_is_not_told_to_the_live_as_one_he_opened() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        val told = watch(listener)
        val waits = CompletableDeferred<Unit>()
        sound.closingWaits = waits
        does(page, ReciteIntent.StartBreak)
        assertEquals(Heard.Yes, page.on.heard, "it is not closed yet, and nothing says that it is")
        waits.complete(Unit)
        runCurrent()
        assertEquals(Heard.InBreak, page.on.heard)
        assertEquals(listOf(false), told.filter { it.phase == Phase.Break }.map { it.himOpen }.distinct())
    }

    private val LiveView.himOpen get() = stage.single { it.person == Cast.reciter.id }.micOpen

    /** Everything [listener] is sent of the live from now on. */
    private fun TestScope.watch(listener: StandInPhone): List<LiveView> {
        val sent = mutableListOf<LiveView>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            listener.lives.state.collect { link -> (link as? LiveLink.In)?.let { sent += it.seen.view } }
        }
        return sent
    }

    @Test
    fun the_moment_he_is_first_heard_is_said_and_felt_once() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ReciteIntent.Begin)
        assertFalse(page.on.heardNow)
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertTrue(page.on.heardNow)
        assertEquals(listOf<ReciteEffect>(ReciteEffect.HeardNow), page.felt())
        pass(4.seconds)
        assertFalse(page.on.heardNow, "then it rests")
        pass(1.minutes)
        assertEquals(emptyList(), page.felt())
        // And each time he begins again to be heard: after a break here.
        does(page, ReciteIntent.StartBreak)
        assertFalse(page.on.heardNow)
        does(page, ReciteIntent.Resume)
        assertEquals(Heard.Yes, page.on.heard)
    }

    @Test
    fun what_waits_for_him_takes_the_page_at_once_and_what_mends_by_itself_only_when_it_lasts() = runAppTest { on ->
        val page = reciting(on)
        page.felt()
        // His first live: the phone's leave for the network was missing, and he recited to nobody for 85 seconds.
        sound.state.value = SoundState.NeedsLocalNetwork
        runCurrent()
        assertTrue(page.on.unheard)
        assertEquals(listOf<ReciteEffect>(ReciteEffect.Unheard), page.felt(), "felt once")
        val place = page.on.place
        does(page, ReciteIntent.TapWord(143, 0, 0))
        does(page, ReciteIntent.HoldWord(143, 0, 0))
        assertEquals(place, page.on.place, "a press on the page moves nothing while nobody hears him")
        assertNull(page.on.going)
        assertNull(page.state.value.mushaf.pressed)
        pass(1.minutes)
        assertEquals(emptyList(), page.felt(), "and not again while it stands")

        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertFalse(page.on.unheard)
        assertEquals(listOf<ReciteEffect>(ReciteEffect.HeardNow), page.felt(), "that he is heard again is said")

        // A joining, or a cut, is over in seconds and is said in the foot; five of them and it is said aloud.
        listOf(SoundState.Joining, SoundState.On(maySpeak = true, microphoneOpen = true, returning = true)).forEach {
            sound.state.value = it
            runCurrent()
            assertFalse(page.on.unheard, "$it")
            pass(4.seconds)
            assertFalse(page.on.unheard)
            pass(1.seconds)
            assertTrue(page.on.unheard, "$it lasted")
            sound.state.value = SoundState.On(maySpeak = true)
            runCurrent()
            assertFalse(page.on.unheard)
        }
        // In a break nobody waits for him: it is said, and takes nothing.
        does(page, ReciteIntent.StartBreak)
        sound.state.value = SoundState.Failed(Cause.Service)
        pass(1.minutes)
        assertFalse(page.on.unheard)
    }

    /** What was felt since it was last asked. */
    private suspend fun ReciteViewModel.felt(): List<ReciteEffect> = buildList {
        while (true) add(withTimeoutOrNull(1.milliseconds) { effects.first() } ?: break)
    }

    @Test
    fun the_check_knows_whether_the_houses_network_is_to_be_asked_for() = runAppTest { dispatchers ->
        assertFalse(page(dispatchers).state.value.onThisNetwork)
        sound.onThisNetwork = true
        assertTrue(page(dispatchers, by = null).state.value.onThisNetwork)
    }

    @Test
    fun his_voice_is_drawn_above_what_a_quiet_room_gives() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        assertEquals(0f, page.loudness.first())
        sound.levels.value = SoundLevels(own = ROOM)
        assertEquals(0f, page.loudness.first(), "a room is not a voice")
        sound.levels.value = SoundLevels(own = 1f)
        assertEquals(1f, page.loudness.first())
        sound.levels.value = SoundLevels(own = (1f + ROOM) / 2)
        assertEquals(0.5f, page.loudness.first(), 0.001f)
    }

    // ---- Not being heard

    @Test
    fun a_long_silence_from_an_open_microphone_is_noticed_and_goes_with_the_first_sound() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val looking = launch { page.loudness.collect { } }
        runCurrent()
        // Between two ayahs, and longer than anyone rests there.
        pass(Silence.LASTS - 1.seconds)
        assertFalse(page.on.silent)
        sound.levels.value = SoundLevels(own = 0.6f)
        runCurrent()
        sound.levels.value = SoundLevels()
        pass(Silence.LASTS - 1.seconds)
        assertFalse(page.on.silent, "it is counted from the last sound, and not from the first")
        pass(1.seconds)
        assertTrue(page.on.silent)
        assertEquals(Heard.Yes, page.on.heard, "his microphone is open all the same")

        // What a quiet room gives is no voice.
        sound.levels.value = SoundLevels(own = ROOM)
        runCurrent()
        assertTrue(page.on.silent)
        sound.levels.value = SoundLevels(own = 0.5f)
        runCurrent()
        assertFalse(page.on.silent, "gone with the first sound")

        // A page that is not in front measures nothing, and so says nothing of it.
        sound.levels.value = SoundLevels()
        pass(Silence.LASTS)
        assertTrue(page.on.silent)
        looking.cancelAndJoin()
        runCurrent()
        assertFalse(page.on.silent)
        pass(1.minutes)
        assertFalse(page.on.silent)
    }

    @Test
    fun a_silence_he_means_is_not_noticed() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        backgroundScope.launch { page.loudness.collect { } }
        does(page, ReciteIntent.Microphone)
        pass(1.minutes)
        assertFalse(page.on.silent, "he closed it himself")
        does(page, ReciteIntent.Microphone)
        pass(Silence.LASTS)
        assertTrue(page.on.silent)
        does(page, ReciteIntent.StartBreak)
        assertFalse(page.on.silent)
        does(page, ReciteIntent.Microphone)
        assertEquals(Heard.Yes, page.on.heard)
        pass(1.minutes)
        assertFalse(page.on.silent, "in a break nobody waits for his voice")
    }

    @Test
    fun nobody_yet_is_not_nobody_any_more() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        assertEquals(0 to false, page.on.listeners to page.on.someoneCame)
        listener.enters()
        runCurrent()
        assertEquals(1 to true, page.on.listeners to page.on.someoneCame)
        listener.lives.ask(live, PresenceAsk.Leave)
        pass(1.minutes)
        assertEquals(0 to true, page.on.listeners to page.on.someoneCame)
    }

    @Test
    fun the_check_shows_how_loud_his_microphone_is_above_a_quiet_room() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        assertEquals(0, sound.microphoneBefore.subscriptionCount.value, "it is opened by the check that is in front")
        assertNull(page.microphoneBefore.first())
        sound.microphoneBefore.value = ROOM
        assertEquals(0f, page.microphoneBefore.first())
        sound.microphoneBefore.value = 1f
        assertEquals(1f, page.microphoneBefore.first())
    }

    @Test
    fun a_microphone_taken_by_something_else_is_said_and_is_not_opened_behind_his_back() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = false)
        runCurrent()
        assertEquals(Heard.MicrophoneClosed, page.on.heard)
        assertEquals(1, sound.asked, "it is his to open")
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(Heard.Yes, page.on.heard)
        assertEquals(2, sound.asked)
    }

    @Test
    fun a_phone_that_does_not_allow_the_microphone_is_said_and_mended_by_its_leave() = runAppTest { dispatchers ->
        sound.opening = MicrophoneOpening.NotAllowedByPhone
        val page = page(dispatchers)
        does(page, ReciteIntent.Begin)
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(Heard.PhoneRefuses, page.on.heard)

        sound.opening = MicrophoneOpening.Failed(Cause.Service)
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(Heard.Failed(Problem.of(Cause.Service)), page.on.heard)

        sound.opening = null
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(Heard.Yes, page.on.heard)
    }

    @Test
    fun each_thing_the_sound_says_of_itself_is_a_reason_he_is_told() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val said = buildMap {
            put(SoundState.NeedsLocalNetwork, Heard.NeedsLocalNetwork)
            put(SoundState.Stopped(SoundStop.OtherSound), Heard.Stopped)
            put(SoundState.Stopped(SoundStop.RoomClosed), Heard.Stopped)
            put(SoundState.Stopped(SoundStop.OtherPhone), Heard.OtherPhone)
            put(SoundState.On(maySpeak = true, microphoneOpen = true, returning = true), Heard.Cut)
            put(SoundState.Off, Heard.Joining)
            Cause.entries.forEach { put(SoundState.Failed(it), Heard.Failed(Problem.of(it))) }
        }
        said.forEach { (state, heard) ->
            sound.state.value = state
            runCurrent()
            assertEquals(heard, page.on.heard, "$state")
        }
        // A sound that is not on is joined again by the same press, and the microphone opens with it.
        val joinings = sound.joined.size
        sound.joins = SoundState.On(maySpeak = true)
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(joinings + 1, sound.joined.size)
        assertEquals(Heard.Yes, page.on.heard)
    }

    @Test
    fun a_leave_that_was_taken_from_him_is_asked_for_again_until_a_new_pass_brings_it() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val joined = sound.joined.size
        // Taken while he was away: the sound is on, and he may not speak. The first pass after it is refused too.
        sound.state.value = SoundState.On(maySpeak = false)
        runCurrent()
        assertEquals(Heard.NoLeave, page.on.heard)
        sound.joins = SoundState.Failed(Cause.Service)
        pass(2.seconds)
        assertEquals(joined + 1, sound.joined.size)
        assertEquals(Heard.Failed(Problem.of(Cause.Service)), page.on.heard)
        sound.joins = SoundState.On(maySpeak = true)
        pass(2.seconds)
        assertEquals(joined + 2, sound.joined.size)
        assertEquals(Heard.Yes, page.on.heard, "and his microphone is open again, with no press of his")
    }

    @Test
    fun a_sound_that_stays_away_is_asked_for_three_times_and_then_is_his_to_ask_for() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val joined = sound.joined.size
        sound.joins = SoundState.Failed(Cause.Service)
        sound.state.value = SoundState.Failed(Cause.Service)
        runCurrent()
        pass(1.minutes)
        assertEquals(joined + 3, sound.joined.size)
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(joined + 4, sound.joined.size)
        sound.joins = SoundState.On(maySpeak = true)
        pass(2.seconds)
        assertEquals(Heard.Yes, page.on.heard, "his press begins the asking anew")
    }

    @Test
    fun what_can_be_mended_without_him_is_when_the_page_is_in_front_again() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        sound.joins = SoundState.On(maySpeak = true)
        sound.state.value = SoundState.Failed(Cause.Service)
        runCurrent()
        does(page, ReciteIntent.InFront)
        assertEquals(Heard.Yes, page.on.heard, "joined again, and heard")

        // What another sound or another phone of his took is his to bring back.
        sound.state.value = SoundState.Stopped(SoundStop.OtherSound)
        runCurrent()
        does(page, ReciteIntent.InFront)
        assertEquals(Heard.Stopped, page.on.heard)
        does(page, ReciteIntent.TryToBeHeard)
        assertEquals(Heard.Yes, page.on.heard)

        // The microphone's leave given in the phone's settings meanwhile.
        does(page, ReciteIntent.StartBreak)
        sound.opening = MicrophoneOpening.NotAllowedByPhone
        does(page, ReciteIntent.Resume)
        assertEquals(Heard.PhoneRefuses, page.on.heard)
        sound.opening = null
        does(page, ReciteIntent.InFront)
        assertEquals(Heard.Yes, page.on.heard)
        // And one that is heard is left alone.
        val joined = sound.joined.size
        val opened = sound.asked
        does(page, ReciteIntent.InFront)
        assertEquals(joined to opened, sound.joined.size to sound.asked)
    }

    @Test
    fun a_sound_that_dropped_and_is_back_has_his_microphone_as_it_was() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = true, returning = true)
        runCurrent()
        assertEquals(Heard.Cut, page.on.heard)
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = false)
        runCurrent()
        assertEquals(Heard.Yes, page.on.heard, "opened anew by the page, since nothing but the cut closed it")
    }

    // ---- His connection to the live

    @Test
    fun a_cut_shorter_than_ten_seconds_changes_nothing_but_what_he_is_told() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        phone.dropConnection()
        runCurrent()
        assertTrue(page.on.returning)
        assertEquals(Heard.Cut, page.on.heard)
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen, "he is not in the live now")

        house.pass(5.seconds)
        phone.comeBack()
        runCurrent()
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(Heard.Yes, page.on.heard)
        assertEquals(ReciteSaid.Returned(inBreak = false), page.state.value.said)
        pass(4.seconds)
        assertNull(page.state.value.said)
    }

    @Test
    fun a_longer_cut_finds_the_live_in_a_break_that_waits_for_his_play() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        // With nobody to attend it and nobody listening, it waits for him all the same.
        phone.dropConnection()
        runCurrent()
        house.pass(20.seconds)
        runCurrent()
        assertEquals(Heard.Cut, page.on.heard)
        phone.comeBack()
        runCurrent()
        assertEquals(Phase.Break, page.on.phase, "a break until he presses play")
        assertEquals(Heard.InBreak, page.on.heard)
        assertEquals(ReciteSaid.Returned(inBreak = true), page.state.value.said)
        does(page, ReciteIntent.Resume)
        assertEquals(Heard.Yes, page.on.heard)
    }

    /** He put the phone down and the screen went off: that he was cut off is not said to a dark screen. */
    @Test
    fun what_is_said_while_the_page_is_not_in_front_waits_for_him() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        does(page, ReciteIntent.Hidden)
        phone.dropConnection()
        runCurrent()
        house.pass(20.seconds)
        phone.comeBack()
        runCurrent()
        pass(1.minutes)
        assertEquals(ReciteSaid.Returned(inBreak = true), page.state.value.said)
        does(page, ReciteIntent.InFront)
        pass(3.seconds)
        assertEquals(ReciteSaid.Returned(inBreak = true), page.state.value.said)
        pass(2.seconds)
        assertNull(page.state.value.said)
    }

    /** "Back within ten seconds of a cut he finds it as he left it. Later ... it is closed" (Ruled, 2). */
    @Test
    fun a_microphone_he_opened_in_a_break_is_open_after_a_short_cut_and_closed_after_a_longer_one() =
        runAppTest { dispatchers ->
            val page = reciting(dispatchers)
            listener.enters()
            does(page, ReciteIntent.StartBreak)
            does(page, ReciteIntent.Microphone)
            assertTrue(listener.seesHimOpen())
            phone.dropConnection()
            runCurrent()
            assertEquals(Heard.Cut, page.on.heard)
            assertFalse(sound.isSent)
            house.pass(5.seconds)
            phone.comeBack()
            runCurrent()
            assertEquals(Heard.Yes, page.on.heard, "as he left it")

            for (isTold in listOf(true, false)) {
                phone.dropConnection()
                // Also where the phone never learned that it was away.
                if (isTold) runCurrent()
                house.pass(20.seconds)
                phone.comeBack()
                runCurrent()
                assertEquals(Phase.Break, page.on.phase)
                assertEquals(Heard.InBreak, page.on.heard, "nobody is heard by surprise: he opens it himself ($isTold)")
                assertFalse(sound.isSent)
                assertFalse(listener.seesHimOpen())
                does(page, ReciteIntent.Microphone)
                assertEquals(Heard.Yes, page.on.heard)
            }
            // His own two presses in a row are his: the last one counts.
            page.onIntent(ReciteIntent.Microphone)
            does(page, ReciteIntent.Microphone)
            assertEquals(Heard.Yes, page.on.heard)
            assertTrue(listener.seesHimOpen())
        }

    /** The page leaves the screen for «تعذّر الاتصال», and with it the place his Mushaf was turned to. */
    @Test
    fun a_live_he_lost_and_returns_to_has_his_mushaf_at_the_page_he_was_at() = runAppTest { dispatchers ->
        // A phone stops trying after thirty seconds; the stand-in's does so only once its live is over.
        val lives = object : Lives by phone.lives {
            override val state = MutableStateFlow(phone.lives.state.value)
            override suspend fun ask(live: LiveId, ask: Ask) =
                phone.lives.ask(live, ask).also { state.value = phone.lives.state.value }
        }
        val page = page(dispatchers, lives = lives)
        does(page, ReciteIntent.Begin)
        assertEquals(142, page.state.value.mushaf.opening)
        does(page, ReciteIntent.Shown(144))
        lives.state.value = LiveLink.Lost(live, Cause.Offline)
        runCurrent()
        assertIs<RecitePage.Lost>(page.now)
        does(page, ReciteIntent.Return)
        assertEquals(144, page.state.value.mushaf.opening)
        assertEquals(live, assertIs<LiveLink.In>(lives.state.value).seen.view.id)
        assertIs<RecitePage.OnAir>(page.now)
    }

    @Test
    fun a_live_that_ended_while_he_was_away_is_found_ended_when_he_tries_to_return() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        // Nobody attends it: it waited its ten minutes for him, and ended.
        phone.dropConnection()
        house.pass(11.minutes)
        runCurrent()
        assertEquals(RecitePage.Lost(Tried(Problem.of(Cause.Lost))), page.now, "all a phone with no connection knows")
        assertEquals(SoundState.Off, sound.state.value, "and nothing of its sound is kept")
        does(page, ReciteIntent.Return)
        assertIs<RecitePage.Lost>(page.now, "still no connection")

        phone.comeBack()
        does(page, ReciteIntent.Return)
        assertEquals(RecitePage.Ended(null), page.now)
        assertEquals(1, sound.joined.size, "a live that is over has no sound to join")
    }

    @Test
    fun without_a_connection_he_may_go_out_and_the_live_is_not_said_to_have_ended() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        phone.dropConnection()
        runCurrent()
        does(page, ReciteIntent.Back)
        assertEquals(LeavingSheet.LeaveCut, page.state.value.sheet)
        does(page, ReciteIntent.Stay)
        assertNull(page.state.value.sheet)
        does(page, ReciteIntent.AskEnd)
        does(page, ReciteIntent.End)
        assertEquals(ReciteEffect.Back, page.effects.first { it == ReciteEffect.Back })
    }

    @Test
    fun closing_the_page_leaves_the_live_waiting_and_opening_it_again_returns_to_it() = runAppTest { dispatchers ->
        reciting(dispatchers)
        moderator()
        pages.clear()
        runCurrent()
        assertEquals(LiveLink.Out, phone.lives.state.value)
        assertEquals(1, sound.left)
        house.pass(20.seconds)

        val again = page(dispatchers, by = null)
        assertEquals(Phase.Break, again.on.phase, "he is back in it, and it waits for his play")
        assertEquals(2, sound.joined.size)
    }

    // ---- What he asks and is not given

    @Test
    fun a_press_that_does_not_come_through_is_said_with_its_cause_and_the_page_is_true() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        Cause.entries.forEach { cause ->
            house.failWith(cause)
            does(page, ReciteIntent.StartBreak)
            assertEquals(ReciteSaid.NotDone(Problem.of(cause)), page.state.value.said, "$cause")
            assertEquals(Phase.Reciting, page.on.phase, "the page shows what is so, not what was pressed")
            assertFalse(page.state.value.busy)
        }
        house.failWith(null)
        does(page, ReciteIntent.StartBreak)
        assertEquals(Phase.Break, page.on.phase)
        assertNull(page.state.value.said)
    }

    @Test
    fun a_press_on_its_way_takes_no_second_one() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        house.slow = 1.seconds
        does(page, ReciteIntent.StartBreak)
        assertTrue(page.state.value.busy)
        does(page, ReciteIntent.StartBreak)
        pass(1.seconds)
        assertEquals(Phase.Break, page.on.phase)
        assertFalse(page.state.value.busy)
        assertNull(page.state.value.said, "the second press was never sent, so nothing refused it")
    }

    // ---- The end (S7)

    @Test
    fun back_on_air_asks_and_only_the_answer_ends_it() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        listener.enters()
        house.pass(42.minutes)
        does(page, ReciteIntent.Back)
        assertEquals(LeavingSheet.End, page.state.value.sheet)
        does(page, ReciteIntent.Stay)
        assertNull(page.state.value.sheet)
        assertEquals(Phase.Reciting, listener.sees().phase, "asked and answered with no: it goes on")

        does(page, ReciteIntent.AskEnd)
        does(page, ReciteIntent.End)
        val ended = assertIs<RecitePage.Ended>(page.now)
        assertEquals(EndReason.ByTheReciter, ended.reason)
        assertEquals(42, ended.lasted?.inWholeMinutes)
        assertNull(page.state.value.sheet)
        assertEquals(Phase.Ended, listener.sees().phase, "with no chat kept: none is built")
        assertTrue(sound.left > 0)

        does(page, ReciteIntent.Back)
        assertEquals(ReciteEffect.Back, page.effects.first { it == ReciteEffect.Back }, "an ended live is left at once")
    }

    @Test
    fun an_end_that_does_not_arrive_keeps_the_question_open() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        does(page, ReciteIntent.AskEnd)
        house.failWith(Cause.Service)
        does(page, ReciteIntent.End)
        assertEquals(LeavingSheet.End, page.state.value.sheet)
        assertEquals(ReciteSaid.NotDone(Problem.of(Cause.Service)), page.state.value.said)
        assertEquals(Phase.Reciting, page.on.phase)
    }

    // ---- The clock, and a role

    @Test
    fun the_clock_is_the_lives_own_and_is_not_begun_again_by_a_return() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        assertEquals(Duration.ZERO, page.on.onAirFor)
        house.pass(90.seconds)
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(90.seconds, page.on.onAirFor)
        does(page, ReciteIntent.StartBreak)
        house.pass(30.seconds)
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(120.seconds, page.on.onAirFor, "the live's time, its breaks among it")

        moderator()
        pages.clear()
        runCurrent()
        house.pass(60.seconds)
        assertEquals(180.seconds, page(dispatchers, by = null).on.onAirFor)
    }

    @Test
    fun a_role_taken_while_he_recites_takes_him_off_at_once() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        moderator()
        val owner = house.phone("an-owner").also { it.signInAs(Cast.topOwner) }
        owner.house.setRole(Cast.reciter.id, Role.Member)
        runCurrent()
        assertEquals(RecitePage.RoleGone, page.now)
        assertEquals(SoundState.Off, sound.state.value, "no microphone and no sound of it is held")
        // And nothing brings it back: he does not become this live's reciter again.
        owner.house.setRole(Cast.reciter.id, Role.Reciter)
        runCurrent()
        assertEquals(RecitePage.RoleGone, page.now)
    }

    @Test
    fun an_owner_begins_a_live_they_set_with_no_other_role() = runAppTest { dispatchers ->
        phone.signInAs(Cast.owner)
        val known = assertIs<ScheduleState.Known>(phone.schedule.state.value)
        val theirs = known.lives.first { it.reciter.id == Cast.owner.id }
        val page = page(dispatchers, by = null, of = theirs.id)
        assertEquals(RecitePage.Check(), page.now)
        does(page, ReciteIntent.Begin)
        assertEquals(Phase.Reciting, page.on.phase)
    }

    @Test
    fun the_scripted_live_of_another_phone_is_returned_to_while_it_runs() = runAppTest { dispatchers ->
        phone.signInAs(Cast.reciter)
        house.script.stepTo(LiveScript.PLACE_SET)
        val page = page(dispatchers, by = null)
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(AyahKey(2, 142), page.on.place?.key)
        assertEquals(142, page.state.value.mushaf.opening)
    }

    @Test
    fun an_app_closed_and_opened_before_it_was_missed_is_heard_from_its_new_start() = runAppTest { dispatchers ->
        // The app was ended by the phone: nothing left the live, and the phone it starts as is another to the rules.
        reciting(dispatchers)
        moderator()
        val again = house.phone("the-same-phone-after-a-start")
        sound.state.value = SoundState.Off
        val page = page(dispatchers, on = again)
        assertEquals(Phase.Reciting, page.on.phase, "the service had not missed him yet")
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(Heard.Yes, page.on.heard, "he is not told that the sound is on a phone that is gone")
    }
}
