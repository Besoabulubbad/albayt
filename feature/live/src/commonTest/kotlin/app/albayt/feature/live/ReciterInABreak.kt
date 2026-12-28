package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.domain.LiveLeaving
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.SoundState
import app.albayt.core.live.Ask
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds

/**
 * A reciter's page in a break of his live, for the tests of the break's places: over the stand-in for the service,
 * which runs the real rules, a sound the test answers for and a small Mushaf, with other people inside from their own
 * phones.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ReciterInABreak {

    protected val house = StandInHouse()
    protected val phone = house.phone("his-phone")
    protected val sound = FakeLiveSound()
    protected val pages = ViewModelStore()
    internal val memory = ChatMemory()
    protected val beats = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    protected val live = house.scriptedLive

    protected suspend fun TestScope.inABreak(
        dispatchers: TestDispatcherProvider,
        lives: Lives = phone.lives,
    ): ReciteViewModel {
        phone.signInAs(Cast.reciter)
        phone.schedule.refresh()
        val quran = PagedQuran()
        val page = ReciteViewModel(
            live,
            lives,
            phone.schedule,
            phone.session,
            ReadMushaf(quran, StillReading()),
            LivePortions(quran, quran),
            NoPageFonts(),
            LiveLeaving(phone.lives, dispatchers),
            sound,
            memory,
            HouseClock(house),
            beats,
            testTimeSource,
        ).also { pages.put("recite", it) }
        runCurrent()
        does(page, ReciteIntent.Begin)
        sound.state.value = SoundState.On(maySpeak = true)
        does(page, ReciteIntent.StartBreak)
        assertEquals(Phase.Break, page.on.phase)
        return page
    }

    protected fun TestScope.does(page: ReciteViewModel, intent: ReciteIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    /** As long as a person takes from one answer to the next: a tap that comes sooner is the second of a double one. */
    protected fun TestScope.aMoment() {
        advanceTimeBy(1.seconds)
        runCurrent()
    }

    /** Another person, inside the live from a phone of their own. */
    protected suspend fun TestScope.comes(who: CastMember): StandInPhone {
        val phone = house.phone("phone-of-${who.id.value}")
        phone.signInAs(who)
        phone.lives.ask(live, PresenceAsk.Enter())
        runCurrent()
        return phone
    }

    protected suspend fun TestScope.asks(phone: StandInPhone, ask: Ask) {
        phone.lives.ask(live, ask)
        runCurrent()
    }

    protected val ReciteViewModel.on: RecitedLive get() = assertNotNull(state.value.live, "${state.value.page}")
}
