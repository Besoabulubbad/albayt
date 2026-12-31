package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.SoundFailure
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A sound that fails while it plays, in the reader (docs/specs/screens/listening.md, "A sound that fails"): the
 * phone's player gives up on the file and keeps its wish to play. The recitation is over where it stopped; the
 * player bar stays and says why, and its play goes on from that ayah. Over the app's own player.
 */
class FailedSoundTest {

    @Test
    fun a_sound_that_fails_in_its_middle_keeps_its_bar_which_says_why_and_play_goes_on_from_there() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        assertEquals(true, model.state.value.playback.playing)
        assertEquals(true, kit.engine.playing)
        assertNull(model.state.value.notice)

        // It is heard for a moment, so a connection that fails now was there.
        advanceTimeBy(SECOND)
        runCurrent()
        val ayah = model.state.value.playback.current
        kit.engine.why = SoundFailure.ConnectionLost
        kit.engine.broken = true
        advanceTimeBy(SECOND)
        runCurrent()
        val failed = model.state.value.playback
        assertEquals(SoundFailure.ConnectionLost, failed.failure, "the bar says that the connection was lost")
        assertEquals(true, failed.active, "and stays")
        assertEquals(false, failed.playing, "its button is play")
        assertEquals(ayah, failed.current, "at the ayah where the sound stopped, which stays lit")
        assertEquals(ayah, model.state.value.heard)
        assertNull(model.state.value.notice, "no line comes and goes over the page")
        assertEquals(false, kit.engine.playing, "nothing is left wishing to play")

        // Play tries again, from that ayah.
        kit.engine.broken = false
        model.onIntent(MushafIntent.Player(PlayerControl.PlayPause))
        runCurrent()
        val again = model.state.value.playback
        assertNull(again.failure, "the cause goes with the try")
        assertEquals(true, again.playing)
        assertEquals(ayah, again.current)

        // Close ends it, as it ends any recitation.
        kit.engine.broken = true
        advanceTimeBy(SECOND)
        runCurrent()
        assertEquals(true, model.state.value.playback.failed)
        model.onIntent(MushafIntent.Player(PlayerControl.Stop))
        runCurrent()
        assertEquals(false, model.state.value.playback.active, "the bar goes")
    }

    private fun TestScope.model(kit: ListeningKit): MushafViewModel {
        val quran = readerQuran()
        return MushafViewModel(
            MushafKey(page = 40),
            ReadMushaf(quran, Reading()),
            AyahActions(quran, Collections()),
            Network(metered = false),
            ReaderSettings(Prefs()),
            kit.listening,
            kit.settings,
            Kept(Fonts(present = 604)),
            FakeScreenReader(),
            notes(quran),
            Analytics(RecordingSink()),
            silentRadio(),
            noLive(),
        )
    }

    private companion object {
        const val SECOND = 1_000L
    }
}
