package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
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
 * A sound that fails while it plays, in the reader (docs/specs/screens.md, "A sound that fails ends the recitation,
 * and says so"): the phone's player gives up on the file and keeps its wish to play. The reader says what it says of
 * a recitation that cannot be fetched, and the player bar goes. Over the app's own player.
 */
class FailedSoundTest {

    @Test
    fun a_sound_that_fails_in_its_middle_says_so_in_the_same_words_and_the_player_bar_goes() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        assertEquals(true, model.state.value.playback.playing)
        assertEquals(true, kit.engine.playing)
        assertNull(model.state.value.notice)

        kit.engine.broken = true
        advanceTimeBy(SECOND)
        runCurrent()
        assertEquals(Notice.ListeningUnavailable, model.state.value.notice, "as a recitation that cannot be fetched")
        assertEquals(false, model.state.value.playback.active, "and the player bar goes")
        assertEquals(false, kit.engine.playing, "nothing is left wishing to play")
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
