package app.albayt.feature.mushaf

import app.albayt.core.audio.SurahNames
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveTurn
import app.albayt.core.domain.liveSound
import app.albayt.core.live.Ask
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.FakeVoiceDoor
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.assertIs

/**
 * A live heard beside the reader, as the app wires it: the holder over the stand-in's real rules and the live's real
 * sound, with a voice server the test answers for ([voice]), and one sound with [air]'s recitation and radio.
 */
internal class LiveKit(private val scope: TestScope, air: OnAirKit) {
    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val reciter = house.phone("his-phone")
    private val dispatchers = TestDispatcherProvider(StandardTestDispatcher(scope.testScheduler))

    val voice = FakeVoice()
    val live = house.scriptedLive
    val beside = LiveBeside(
        phone.lives,
        liveSound(voice, FakeVoiceDoor(), LiveTurn(air.one, air.engine), dispatchers),
        SurahNames { OnAirKit.NAMES[it] },
        phone.session,
        dispatchers,
    )

    /** The live is recited, and this phone, a listener's, hears it beside the app. */
    suspend fun heard() {
        phone.signInAs(Cast.layla)
        reciter.signInAs(Cast.reciter)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciterAsks(StateAsk.Begin)
        beside.listen(live, TITLE)
        scope.runCurrent()
    }

    suspend fun reciterAsks(ask: Ask) {
        assertIs<Answer.Done<*>>(reciter.lives.ask(live, ask), "$ask")
        scope.runCurrent()
    }

    companion object {
        const val TITLE = "تلاوة المساء"
    }
}

/** No live is heard, for the tests that are about other things. */
internal fun TestScope.noLive(): LiveBeside = LiveKit(this, OnAirKit(this)).beside
