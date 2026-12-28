package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.live.Ayah
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.model.AyahKey
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.model.Sound
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.VoiceState
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A live heard beside the app, in the reader (docs/specs/live-heard-beside.md, "The dock"), over the app's own holder
 * and sound of a live ([LiveKit]): the dock in the player bar's slot, what it says as the live goes on, and every way
 * it goes. The page is the person's own all the while.
 */
class LiveOnPageModelTest {

    @Test
    fun a_live_that_is_heard_has_its_dock_on_the_page_and_the_page_neither_lights_nor_follows_its_ayah() = runAppTest {
        val kit = LiveKit(this, OnAirKit(this))
        val model = model(kit)
        assertNull(model.state.value.live, "nothing is heard yet")

        kit.heard()
        kit.reciterAsks(PlaceAsk.MovePlace(Ayah(2, 41)))
        assertEquals(LiveOnPage(LiveKit.TITLE, HeardNow.Reciting(HeardPlace("البقرة", 41))), model.state.value.live)
        assertNull(model.state.value.radio, "one sound: one dock")
        assertNull(model.state.value.onAirAyah)
        assertEquals(AyahKey(2, 40), model.state.value.lit, "lit is the verse the page was opened at, as with no sound")
        kit.reciterAsks(PlaceAsk.MovePlace(Ayah(2, 42)))
        assertNull(model.state.value.follow, "the page stays the person's own")
        assertEquals(40, model.state.value.current)

        kit.reciterAsks(StateAsk.StartBreak)
        assertEquals(HeardNow.Break, model.state.value.live?.now)
        kit.reciterAsks(StateAsk.Resume)
        assertEquals(HeardNow.Reciting(HeardPlace("البقرة", 42)), model.state.value.live?.now)
    }

    @Test
    fun its_words_open_the_lives_own_page_and_its_square_leaves_the_live() = runAppTest {
        val kit = LiveKit(this, OnAirKit(this))
        val model = model(kit)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect { effects += it } }
        kit.heard()

        model.onIntent(MushafIntent.OpenLive)
        runCurrent()
        assertEquals(listOf<MushafEffect>(MushafEffect.Open(LiveKey(kit.live.value))), effects)

        model.onIntent(MushafIntent.StopLive)
        runCurrent()
        assertNull(model.state.value.live, "the dock goes at the press")
        assertNull(model.state.value.notice, "and nothing is said of what the person did")
        assertEquals(LiveHeard.None, kit.beside.state.value)
        assertEquals(VoiceState.Left, kit.voice.state.value)

        // A press that comes after the dock went asks for nothing.
        model.onIntent(MushafIntent.OpenLive)
        runCurrent()
        assertEquals(1, effects.size)
    }

    @Test
    fun a_live_whose_sound_stopped_is_said_in_a_line_and_one_that_ended_only_takes_its_dock() = runAppTest {
        val lost = LiveKit(this, OnAirKit(this))
        val model = model(lost)
        lost.heard()
        lost.voice.sentOut(SentOut.Closed)
        runCurrent()
        assertNull(model.state.value.live)
        assertEquals(Notice.LiveNotHeard, model.state.value.notice, "its dock is gone: a line says that it stopped")

        // A page opened after that says nothing of it: the card on ذِكر does.
        assertNull(model(lost).state.value.notice)

        val over = LiveKit(this, OnAirKit(this))
        val other = model(over)
        over.heard()
        over.reciterAsks(StateAsk.End(keepChat = false))
        assertNull(other.state.value.live)
        assertNull(other.state.value.notice, "the reciter ended it, and said so himself")
    }

    @Test
    fun an_ayah_played_on_the_page_leaves_the_live_and_has_the_slot() = runAppTest {
        val air = OnAirKit(this)
        val kit = LiveKit(this, air)
        val model = model(kit, air)
        kit.heard()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        advanceTimeBy(A_SECOND)
        runCurrent()
        assertTrue(model.state.value.playback.active)
        assertNull(model.state.value.live, "the slot is the player bar's")
        assertNull(model.state.value.notice, "the person chose the other sound")
        assertEquals(VoiceState.Left, kit.voice.state.value)
        assertEquals(Sound.Recitation, air.one.playing.value)
    }

    private fun TestScope.model(kit: LiveKit, air: OnAirKit = OnAirKit(this)) = MushafViewModel(
        MushafKey(verseKey = "2:40"),
        ReadMushaf(air.quran, Reading()),
        AyahActions(air.quran, Collections()),
        Network(metered = false),
        ReaderSettings(Prefs()),
        air.listening,
        listeningSettings(),
        Kept(Fonts(present = 604)),
        FakeScreenReader(),
        notes(air.quran),
        Analytics(RecordingSink()),
        air.radio,
        kit.beside,
    ).also { runCurrent() }

    private companion object {
        const val A_SECOND = 1_000L
    }
}
