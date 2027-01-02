package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ClipsOffered
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals

/** «شارك» on the reader (design v10 V1): as text, or as a clip where the phone makes one. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShareModelTest {
    private val quran = readerQuran()
    private val sent = RecordingSink()

    @Test
    fun a_clip_opens_over_the_selection_and_the_ayahs_stay_selected() = runAppTest {
        val model = model(ClipsOffered(true))
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.AskShare(open = true))
        assertEquals(true, model.state.value.sharing)
        model.onIntent(MushafIntent.MakeClip)
        assertEquals(MushafEffect.Open(ClipKey(2, 40, 40)), model.effects.first())
        assertEquals(false, model.state.value.sharing)
        assertEquals(40, model.state.value.selection?.from?.ayah, "as it was, on the way back")
    }

    @Test
    fun text_closes_the_sheet_and_goes_out_as_before() = runAppTest {
        val model = model(ClipsOffered(true))
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.AskShare(open = true))
        model.onIntent(MushafIntent.Share("words"))
        assertEquals(MushafEffect.Share("words"), model.effects.first())
        assertEquals(false, model.state.value.sharing)
    }

    @Test
    fun only_a_phone_that_makes_clips_asks_which() = runAppTest {
        listOf(ClipsOffered(false), null).forEach { offered ->
            val model = model(offered)
            model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
            assertEquals(false, model.state.value.canBeClip)
        }
    }

    private fun TestScope.model(clips: ClipsOffered?) = MushafViewModel(
        MushafKey(page = 40),
        ReadMushaf(quran, Reading()),
        AyahActions(quran, Collections()),
        Network(metered = false),
        ReaderSettings(Prefs()),
        Listening(RecitationPlayer(Recitations(), Engine(), backgroundScope, tickMs = 100), quran),
        listeningSettings(),
        Kept(Fonts()),
        FakeScreenReader(),
        notes(quran),
        Analytics(sent),
        silentRadio(),
        noLive(),
        clips = clips,
    ).also { testScheduler.advanceUntilIdle() }
}
