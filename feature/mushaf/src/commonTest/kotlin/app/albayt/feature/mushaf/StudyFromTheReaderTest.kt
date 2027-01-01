package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.domain.StudyDoor
import app.albayt.core.model.AyahKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals

/** What leads from the reader to the study of an ayah (design v10 Q3b, Q5), and what does not. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudyFromTheReaderTest {

    private val quran = readerQuran()
    private val sent = RecordingSink()

    @Test
    fun study_opens_the_selected_ayah_s_page_and_the_ayah_stays_selected() = runAppTest {
        val model = model(MushafKey(page = 40), Reading(), door = StudyDoor(open = true))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.More(open = true))
        model.onIntent(MushafIntent.Study)
        assertEquals(MushafEffect.Open(StudyAyahKey(2, 40)), model.effects.first())
        assertEquals(false, model.state.value.moreOpen)
        assertEquals(
            AyahSpan(AyahKey(2, 40), AyahKey(2, 40)),
            model.state.value.selection,
            "as it was, on the way back",
        )
    }

    @Test
    fun a_tap_opens_the_study_only_once_it_is_chosen_and_only_where_the_study_is_open() = runAppTest {
        suspend fun TestScope.openedByATap(door: StudyDoor?, press: MushafIntent): List<MushafEffect> {
            val prefs = Prefs()
            val model = model(MushafKey(page = 40), Reading(), prefs = prefs, door = door)
            ReaderSettings(prefs).setTapOpensStudy(true)
            val effects = mutableListOf<MushafEffect>()
            val following = backgroundScope.launch { model.effects.collect { effects += it } }
            testScheduler.advanceUntilIdle()
            model.onIntent(press)
            testScheduler.advanceUntilIdle()
            assertEquals(AyahKey(2, 40), model.state.value.selection?.from, "it is selected either way")
            following.cancel()
            return effects
        }
        val tap = MushafIntent.TapWord(page = 40, line = 0, word = 0)
        val long = MushafIntent.LongPressWord(page = 40, line = 0, word = 0)
        val open = StudyDoor(open = true)
        assertEquals(listOf<MushafEffect>(MushafEffect.Open(StudyAyahKey(2, 40))), openedByATap(open, tap))
        assertEquals(emptyList(), openedByATap(open, long), "a long press selects")
        assertEquals(emptyList(), openedByATap(StudyDoor(open = false), tap))
        assertEquals(emptyList(), openedByATap(null, tap))
    }

    private fun TestScope.model(
        key: MushafKey,
        reading: Reading,
        prefs: PreferencesRepository = Prefs(),
        door: StudyDoor? = null,
    ) = MushafViewModel(
        key,
        ReadMushaf(quran, reading),
        AyahActions(quran, Collections()),
        Network(metered = false),
        ReaderSettings(prefs),
        Listening(RecitationPlayer(Recitations(), Engine(), backgroundScope, tickMs = 100), quran),
        listeningSettings(),
        Kept(Fonts()),
        FakeScreenReader(),
        notes(quran),
        Analytics(sent),
        silentRadio(),
        noLive(),
        door = door,
    )
}
