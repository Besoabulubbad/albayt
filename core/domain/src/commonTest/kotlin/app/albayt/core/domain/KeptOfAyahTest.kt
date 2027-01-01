package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/** «في دراساتي» (design v10 Q8c): all that a person wrote or kept about one ayah, and nothing of another's. */
@OptIn(ExperimentalCoroutinesApi::class)
class KeptOfAyahTest {

    private val start = Instant.fromEpochMilliseconds(1_000)
    private val quran = ShelfQuran()
    private val collections = ShelfCollections(start)
    private val actions = AyahActions(quran, collections)
    private val parts = StudyParts(StudyPartsInMemory({ collections.named() }) { id, key -> hold(id, key) }, actions)
    private val dispatchers by lazy { TestDispatcherProvider() }
    private val notes by lazy { Notes(quran, ShelfNotes(start), dispatchers) }
    private val findings by lazy {
        Findings(verses(quran), FindingsInMemory(start) { collections.named() }, actions, dispatchers)
    }
    private val kept by lazy { KeptOfAyah(notes, actions, parts, findings) }

    private val sabr = AyahKey(2, 153)
    private val mulk = AyahKey(67, 1)

    private suspend fun hold(study: String, key: AyahKey) {
        collections.addAll(study, listOf(key))
    }

    @Test
    fun an_ayah_nothing_was_kept_about_has_nothing() = runAppTest {
        actions.toggleSaved(mulk)
        assertTrue(kept.of(sabr).first().isEmpty)
        // A bookmark is on the shelf; it is nothing written, and no study.
        actions.toggleSaved(sabr)
        assertTrue(kept.of(sabr).first().isEmpty)
    }

    @Test
    fun its_note_its_studies_with_their_sections_and_its_findings_are_there() = runAppTest {
        val (prayer, patience) = listOf(collections.create("الصلاة"), collections.create("الصبر"))
        hold(prayer, sabr)
        hold(patience, mulk)
        parts.newSection(prayer, "صلّى على", sabr)
        parts.newSection(prayer, "أقام الصلاة", mulk)
        assertIs<AppResult.Success<NoteKept>>(notes.keep(NotePlace(2, 153, 153), "أول سطر\nوثانٍ"))
        findings.restOn("f", prayer, listOf(sabr))
        findings.restOn("g", patience, listOf(mulk))
        val of = kept.of(sabr).first()
        assertEquals("أول سطر", of.note)
        assertEquals(listOf(StudyHolding(prayer, "الصلاة", listOf("صلّى على"))), of.studies)
        assertEquals(listOf("f"), of.findings.map { it.id })
    }
}
