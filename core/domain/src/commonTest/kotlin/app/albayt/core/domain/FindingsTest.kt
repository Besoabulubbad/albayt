package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What a person concludes in a study: written as it is typed, resting on ayahs, and no wording lost. */
@OptIn(ExperimentalCoroutinesApi::class)
class FindingsTest {

    private val start = Instant.fromEpochMilliseconds(1_000)
    private val collections = ShelfCollections(start)
    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, collections)
    private val kept = FindingsInMemory(start) { collections.named() }

    // Made in the test: the dispatchers are to go by the test's own clock.
    private val findings by lazy { Findings(verses(quran), kept, actions, TestDispatcherProvider()) }

    private val sabr = AyahKey(2, 153)
    private val mulk = AyahKey(67, 1)

    private suspend fun study(name: String = "الصلاة"): String = collections.create(name)

    private suspend fun opened(id: String, study: String): OpenFinding? =
        assertIs<AppResult.Success<OpenFinding?>>(findings.open(id, study).first()).value

    private suspend fun keep(id: String, study: String, text: String, visit: FindingVisit): Boolean =
        assertIs<AppResult.Success<Boolean>>(findings.keep(id, study, text, visit)).value

    @Test
    fun a_new_finding_is_open_to_write_before_anything_of_it_is_kept() = runAppTest {
        val study = study()
        assertEquals(OpenFinding(study, "الصلاة"), opened("f", study))
        assertFalse(keep("f", study, "  \n ", FindingVisit("f", "")), "nothing shows, so nothing is made")
        assertNull(kept.finding("f").first())
        assertTrue(keep("f", study, "ما خلصت إليه\n\n", FindingVisit("f", "")))
        assertEquals("ما خلصت إليه", opened("f", study)?.words)
    }

    @Test
    fun an_emptied_field_goes_back_to_the_words_before_the_visit() = runAppTest {
        val study = study()
        keep("f", study, "الأولى", FindingVisit("f", ""))
        val visit = FindingVisit("v2", "الأولى")
        keep("f", study, "الأو", visit)
        keep("f", study, "", visit)
        assertEquals("الأولى", opened("f", study)?.words)
        assertEquals(emptyList(), opened("f", study)?.earlier)
    }

    @Test
    fun a_finding_with_neither_words_nor_ayahs_goes_when_its_page_is_left() = runAppTest {
        val study = study()
        findings.restOn("f", study, listOf(sabr))
        findings.leave("f", study, null, FindingVisit("f", ""))
        testScheduler.advanceUntilIdle()
        assertEquals("", opened("f", study)?.words)
        assertEquals(1, opened("f", study)?.ayahs?.size, "an ayah was chosen for it, so it stays")
        findings.lift("f", sabr)
        findings.leave("f", study, null, FindingVisit("f", ""))
        testScheduler.advanceUntilIdle()
        assertNull(kept.finding("f").first())
        // A new one that was typed and emptied, then left.
        val visit = FindingVisit("g", "")
        keep("g", study, "كلام", visit)
        findings.leave("g", study, "", visit)
        testScheduler.advanceUntilIdle()
        assertNull(kept.finding("g").first())
    }

    @Test
    fun what_was_typed_is_kept_after_its_page_has_gone() = runAppTest {
        val study = study()
        findings.leave("f", study, "آخر ما كتبت", FindingVisit("f", ""))
        testScheduler.advanceUntilIdle()
        assertEquals("آخر ما كتبت", opened("f", study)?.words)
    }

    @Test
    fun a_press_on_a_word_lights_it_and_a_second_press_does_not() = runAppTest {
        val study = study()
        findings.restOn("f", study, listOf(mulk, sabr))
        findings.mean("f", sabr, place = 1)
        val lit = opened("f", study)?.ayahs.orEmpty()
        assertEquals(listOf(null, WordRange(sabr, 2, 2)), lit.map { it.word })
        assertEquals(listOf(emptySet(), setOf(1)), lit.map { it.verse.highlighted })
        // Another word takes its place: one word of an ayah is meant.
        findings.mean("f", sabr, place = 2)
        assertEquals(setOf(2), opened("f", study)?.ayahs?.last()?.verse?.highlighted)
        // The ayah's mark is no word.
        findings.mean("f", sabr, place = 3)
        assertEquals(setOf(2), opened("f", study)?.ayahs?.last()?.verse?.highlighted)
        findings.mean("f", sabr, place = 2)
        assertEquals(emptySet(), opened("f", study)?.ayahs?.last()?.verse?.highlighted)
    }

    @Test
    fun a_study_has_its_own_findings_and_an_ayah_those_of_every_study() = runAppTest {
        val (one, two) = listOf(study(), study("الزكاة"))
        keep("f", one, "في الأولى", FindingVisit("f", ""))
        keep("g", two, "في الثانية", FindingVisit("g", ""))
        findings.restOn("f", one, listOf(sabr))
        findings.restOn("g", two, listOf(sabr, mulk))
        assertEquals(listOf("f"), findings.ofStudy(one).first().map { it.id })
        assertEquals(setOf("f", "g"), findings.restingOn(sabr).first().mapTo(HashSet()) { it.id })
        assertEquals(listOf("الزكاة"), findings.restingOn(mulk).first().map { it.study })
    }

    @Test
    fun a_finding_of_a_study_that_was_deleted_is_gone() = runAppTest {
        val study = study()
        collections.delete(study)
        assertNull(opened("f", study))
    }

    @Test
    fun what_cannot_be_kept_is_a_failure_and_the_words_before_stay() = runAppTest {
        val study = study()
        keep("f", study, "الأولى", FindingVisit("f", ""))
        kept.full = true
        assertIs<AppResult.Failure>(findings.keep("f", study, "الثانية", FindingVisit("v2", "الأولى")))
        assertIs<AppResult.Failure>(findings.delete("f"))
        assertEquals("الأولى", opened("f", study)?.words)
    }
}
