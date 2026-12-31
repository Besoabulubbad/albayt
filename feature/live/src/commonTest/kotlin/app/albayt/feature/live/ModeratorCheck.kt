package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.VerseFonts
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Notice
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.model.PageFont
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A moderator's phone in a live that is recited at البقرة 142 (docs/specs/screens/live.md, "The moderator's tools"),
 * over the stand-in for the service, which runs the real rules, with the reciter and the others each on a phone of
 * their own: what is done is read where it is meant to arrive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ModeratorCheck {

    protected val house = StandInHouse()
    protected val phone = house.phone("this-phone")
    protected val reciter = house.phone("his-phone")

    /** The Mushaf of this phone, and how a place that is typed on it is read. */
    internal val quran = PagedQuran()
    internal val typed = TypedPlaces()
    private val pages = ViewModelStore()
    protected val live get() = house.scriptedLive

    /** What the reciter's phone was told of nudges, in order. */
    protected val toldHim = ArrayList<Notice>()

    protected suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        who: CastMember? = Cast.moderator,
        at: Ayah = HERE,
        lives: Lives = phone.lives,
    ): LiveViewModel {
        reciter.signInAs(Cast.reciter)
        backgroundScope.launch {
            reciter.lives.told.collect { if (it is Notice.Nudged || it is Notice.NudgeTakenBack) toldHim += it }
        }
        if (who != null) phone.signInAs(who)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        reciter.lives.ask(live, PlaceAsk.MovePlace(at))
        val sound = FakeLiveSound()
        val page = LiveViewModel(
            live,
            lives,
            phone.schedule,
            phone.session,
            verses(dispatchers),
            LivePortions(PagedQuran(), PagedQuran()),
            typed,
            beside(lives, sound, phone.session, dispatchers),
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

    /** The verses as the page reads them. */
    protected fun verses(dispatchers: TestDispatcherProvider) =
        LiveVerses(quran, VerseFonts { MutableStateFlow(PageFont.Fallback) }, dispatchers)

    /** This phone's service, answering everything with [why]: what comes back to a request that was on its way. */
    protected fun refusing(why: Refusal): Lives = object : Lives by phone.lives {
        override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> = Answer.Refused(why)
    }

    protected fun TestScope.does(page: LiveViewModel, intent: LiveIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    protected fun TestScope.does(page: LiveViewModel, intent: ToolIntent) = does(page, LiveIntent.Tool(intent))

    /** Time goes by for the phone and for the service. */
    protected suspend fun TestScope.pass(time: Duration) {
        house.pass(time)
        advanceTimeBy(time)
        runCurrent()
    }

    /** As long as a person takes from one press to the next: a tap that comes sooner is the second of a double one. */
    protected suspend fun TestScope.aMoment() = pass(1.seconds)

    protected suspend fun TestScope.does(phone: StandInPhone, ask: Ask) {
        assertIs<Answer.Done<*>>(phone.lives.ask(live, ask), "$ask")
        runCurrent()
    }

    /** Another person, inside the live from a phone of their own. */
    protected suspend fun TestScope.comes(who: CastMember): StandInPhone {
        val phone = house.phone("phone-of-${who.id.value}").also { it.signInAs(who) }
        does(phone, PresenceAsk.Enter())
        return phone
    }

    protected val LiveViewModel.tools get() = assertNotNull(state.value.tools, "${state.value.page}")
    protected val LiveViewModel.said get() = state.value.said
    protected val LiveViewModel.on get() = assertIs<LivePage.OnAir>(state.value.page).live
    protected val LiveViewModel.at get() = assertIs<PlaceShown.At>(on.place)
    protected val LiveViewModel.names get() = on.stage.map { it.name }
    protected fun StandInPhone.sees(): LiveView = assertIs<LiveLink.In>(lives.state.value).seen.view

    /** Somebody with a seat, accepted by the reciter himself. */
    protected suspend fun TestScope.onTheStage(who: CastMember): StandInPhone {
        val phone = comes(who)
        does(phone, StageAsk.RaiseHand)
        does(reciter, StageAsk.Accept(who.id))
        return phone
    }

    protected companion object {
        val HERE = Ayah(2, 142)
        val NEXT = Ayah(2, 143)
    }
}
