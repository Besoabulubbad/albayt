package app.albayt.core.data

import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.Finding
import app.albayt.core.model.KeptFinding
import app.albayt.core.model.RestingAyah
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A person's findings as they are kept, on a database in memory: above all that no wording is ever lost, whenever the
 * phone stops (ADR 0073). Each `put` is one keeping of the page, a moment after a key.
 */
class FindingsRepositoryTest : PlatformTest() {

    private val clock = SetClock()
    private val erasing = RecordedErasing()
    private val database by lazy { inMemoryUserDatabase() }
    private val studies by lazy { LocalCollectionsRepository(database, erasing, clock, TestDispatcherProvider()) }
    private val findings by lazy { LocalFindingsRepository(database, erasing, clock, TestDispatcherProvider()) }

    private val first = AyahKey(2, 3)
    private val second = AyahKey(2, 43)

    private fun at(millis: Long) = Instant.fromEpochMilliseconds(millis)

    private suspend fun opened(id: String): KeptFinding = checkNotNull(findings.finding(id).first())

    /** What is typed in the visit [visit], kept after each of [words], a second apart. */
    private suspend fun typed(study: String, visit: String, vararg words: String) = words.forEach {
        clock.millis += 1_000
        findings.put(FINDING, study, it, visit)
    }

    @Test
    fun a_finding_s_first_words_have_nothing_before_them_however_many_keys_they_took() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "و", "ورد", "وردت")
        val kept = opened(FINDING)
        assertEquals("وردت", kept.words)
        assertEquals(listOf(at(2_000), at(4_000)), listOf(kept.writtenAt, kept.changedAt))
        assertEquals(emptyList(), kept.earlier)
    }

    @Test
    fun each_visit_that_changes_the_words_leaves_the_words_before_it_once() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "الأولى")
        typed(study, "v2", "الثان", "الثاني", "الثانية")
        typed(study, "v3", "الثالثة")
        val kept = opened(FINDING)
        assertEquals("الثالثة", kept.words)
        assertEquals(
            listOf(
                EarlierWording("v3", "الثانية", at(5_000), at(6_000)),
                EarlierWording("v2", "الأولى", at(2_000), at(3_000)),
            ),
            kept.earlier,
        )
        assertEquals(at(2_000), kept.writtenAt)
    }

    @Test
    fun the_words_before_are_kept_with_the_first_key_so_a_phone_that_stops_there_has_both() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "كلام أول")
        typed(study, "v2", "كلام أو")
        val kept = opened(FINDING)
        assertEquals("كلام أو", kept.words)
        assertEquals(listOf("كلام أول"), kept.earlier.map { it.words })
    }

    @Test
    fun words_back_to_what_they_were_leave_no_earlier_wording_and_the_day_they_had() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "الأولى")
        typed(study, "v2", "الأول", "الأولى")
        assertEquals(KeptFinding(FINDING, study, "الأولى", at(2_000), at(2_000)), opened(FINDING))
        // And the visit may still change them after that.
        typed(study, "v2", "غيرها")
        assertEquals(listOf("الأولى"), opened(FINDING).earlier.map { it.words })
    }

    @Test
    fun the_same_words_are_no_change() = runAppTest {
        val study = studies.create("الصلاة")
        assertTrue(findings.put(FINDING, study, "كلام", FINDING))
        clock.millis = 9_000
        assertFalse(findings.put(FINDING, study, "كلام", "v2"))
        assertEquals(at(1_000), opened(FINDING).changedAt)
        assertEquals(at(1_000), studies.collections().first().single().changedAt)
    }

    @Test
    fun an_earlier_wording_brought_back_keeps_the_one_it_takes_the_place_of() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "الأولى")
        typed(study, "v2", "الثانية")
        // «أعد هذه الصيغة» is a visit of its own.
        typed(study, "v3", "الأولى")
        val kept = opened(FINDING)
        assertEquals("الأولى", kept.words)
        assertEquals(listOf("الثانية", "الأولى"), kept.earlier.map { it.words })
    }

    @Test
    fun a_finding_rests_on_ayahs_each_once_in_the_order_chosen_with_the_word_meant() = runAppTest {
        val study = studies.create("الصلاة")
        findings.restOn(FINDING, study, listOf(second, first))
        findings.restOn(FINDING, study, listOf(first, AyahKey(2, 110)))
        assertEquals(listOf(second, first, AyahKey(2, 110)), opened(FINDING).ayahs.map { it.key })
        val word = WordRange(second, 2, 2)
        findings.mean(FINDING, second, word)
        assertEquals(RestingAyah(second, word), opened(FINDING).ayahs.first())
        // Chosen again, the ayah keeps its place and its word.
        findings.restOn(FINDING, study, listOf(second))
        assertEquals(RestingAyah(second, word), opened(FINDING).ayahs.first())
        findings.mean(FINDING, second, null)
        findings.lift(FINDING, first)
        assertEquals(listOf(RestingAyah(second), RestingAyah(AyahKey(2, 110))), opened(FINDING).ayahs)
        assertEquals(setOf(FINDING), findings.restingOn(second).first())
        assertEquals(emptySet(), findings.restingOn(first).first())
        // Its first words, written after its ayahs were chosen, have nothing before them.
        typed(study, "v2", "كلام")
        assertEquals(emptyList(), opened(FINDING).earlier)
    }

    @Test
    fun the_list_has_every_finding_the_last_changed_first_with_what_it_rests_on_and_had() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "الأولى")
        findings.put("f2", study, "خلاصة أخرى", "f2")
        typed(study, "v2", "الثانية")
        findings.restOn(FINDING, study, listOf(first, second))
        assertEquals(
            listOf(
                Finding(FINDING, study, "الصلاة", "الثانية", at(3_000), ayahs = 2, wordings = 1),
                Finding("f2", study, "الصلاة", "خلاصة أخرى", at(2_000), ayahs = 0, wordings = 0),
            ),
            findings.findings().first(),
        )
        assertEquals(2, studies.collections().first().single().findingCount)
    }

    @Test
    fun a_deleted_finding_goes_with_every_wording_it_had_and_is_overwritten() = runAppTest {
        val study = studies.create("الصلاة")
        typed(study, FINDING, "الأولى")
        typed(study, "v2", "الثانية")
        findings.restOn(FINDING, study, listOf(first))
        findings.delete(FINDING)
        assertNull(findings.finding(FINDING).first())
        assertEquals(emptySet(), findings.restingOn(first).first())
        assertEquals(emptyList(), database.findingsQueries.wordingsOf(FINDING).executeAsList())
        assertEquals(listOf("overwrite", "empty the log"), erasing.asked.takeLast(2))
    }

    @Test
    fun a_deleted_study_takes_its_findings_and_no_other_s() = runAppTest {
        val (one, two) = listOf(studies.create("الصلاة"), studies.create("الزكاة"))
        typed(one, FINDING, "الأولى")
        typed(one, "v2", "الثانية")
        findings.restOn(FINDING, one, listOf(first))
        findings.put("f2", two, "باقية", "f2")
        studies.delete(one)
        assertEquals(listOf("f2"), findings.findings().first().map { it.id })
        assertNull(findings.finding(FINDING).first())
        assertEquals(emptyList(), database.findingsQueries.wordingsOf(FINDING).executeAsList())
        assertEquals(emptyList(), database.findingsQueries.ayahsOf(FINDING).executeAsList())
        assertEquals("empty the log", erasing.asked.last())
    }

    private companion object {
        const val FINDING = "f1"
    }
}
