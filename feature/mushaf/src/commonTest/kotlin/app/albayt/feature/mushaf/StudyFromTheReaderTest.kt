package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.StudyPartsRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyParts
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.SectionPressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
        assertEquals(emptyList(), openedByATap(StudyDoor(open = true, flowOf(true)), tap), "closed by the house")
    }

    @Test
    fun an_ayah_is_filed_under_a_studys_section_from_the_page_and_two_ayahs_are_not() = runAppTest {
        val collections = Collections()
        val study = collections.create("الصلاة")
        val kept = Sections(StudySection("s1", study, "أقام الصلاة", emptySet()))
        val parts = StudyParts(kept, AyahActions(quran, collections))
        val model = model(MushafKey(page = 40), Reading(), door = StudyDoor(open = true), parts = parts)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("أقام الصلاة"), model.state.value.collecting?.sections?.get(study)?.map { it.name })
        model.onIntent(MushafIntent.InSection(study, SectionPressed.In("s1", filed = true)))
        testScheduler.advanceUntilIdle()
        val filed = setOf(AyahKey(2, 40))
        assertEquals(filed, kept.sections().first().single().ayahs)
        assertEquals(
            filed,
            model.state.value.collecting?.sections?.get(study)?.single()?.ayahs,
            "and the sheet says so",
        )
        model.onIntent(MushafIntent.InSection(study, SectionPressed.None))
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), kept.sections().first().single().ayahs)

        // Several ayahs are put in a study, and filed on its own page.
        model.onIntent(MushafIntent.Collections(open = false))
        model.onIntent(MushafIntent.LongPressWord(page = 41, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyMap(), model.state.value.collecting?.sections)
    }

    private fun TestScope.model(
        key: MushafKey,
        reading: Reading,
        prefs: PreferencesRepository = Prefs(),
        door: StudyDoor? = null,
        parts: StudyParts? = null,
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
        parts = parts,
    )
}

/** A person's [sections], as many as they are made with, and nothing else of a study. */
private class Sections(vararg sections: StudySection) : StudyPartsRepository {
    private val kept = MutableStateFlow(sections.toList())

    override fun question(studyId: String): Flow<String?> = flowOf(null)
    override suspend fun ask(studyId: String, words: String?) = Unit
    override fun sections(): Flow<List<StudySection>> = kept
    override suspend fun newSection(studyId: String, name: String): String = error("unused")
    override suspend fun renameSection(sectionId: String, name: String) = Unit
    override suspend fun deleteSection(sectionId: String) = Unit
    override suspend fun file(sectionId: String, key: AyahKey, filed: Boolean) {
        kept.value = kept.value.map {
            if (it.id == sectionId) it.copy(ayahs = if (filed) it.ayahs + key else it.ayahs - key) else it
        }
    }
    override suspend fun unfile(studyId: String, key: AyahKey) {
        kept.value = kept.value.map { if (it.studyId == studyId) it.copy(ayahs = it.ayahs - key) else it }
    }
    override fun tied(studyId: String): Flow<List<TiedStudy>> = flowOf(emptyList())
    override suspend fun tie(studyId: String, otherId: String, tied: Boolean) = Unit
}
