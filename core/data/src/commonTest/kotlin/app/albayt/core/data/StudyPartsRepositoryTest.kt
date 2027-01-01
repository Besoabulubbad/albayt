package app.albayt.core.data

import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a person orders a study with, as it is kept, on a database in memory. */
class StudyPartsRepositoryTest : PlatformTest() {

    private val clock = SetClock()
    private val erasing = RecordedErasing()
    private val database by lazy { inMemoryUserDatabase() }
    private val studies by lazy { LocalCollectionsRepository(database, erasing, clock, TestDispatcherProvider()) }
    private val parts by lazy { LocalStudyPartsRepository(database, erasing, clock, TestDispatcherProvider()) }

    private val first = AyahKey(2, 3)
    private val second = AyahKey(2, 43)

    private suspend fun changedAt(study: String) =
        studies.collections().first().first { it.id == study }.changedAt.toEpochMilliseconds()

    @Test
    fun a_study_has_one_question_which_is_changed_and_taken_away() = runAppTest {
        val study = studies.create("الصلاة")
        assertNull(parts.question(study).first())
        clock.millis = 2_000
        parts.ask(study, "أين وردت؟")
        parts.ask(study, "أين وردت ، وبماذا اقترنت؟")
        assertEquals("أين وردت ، وبماذا اقترنت؟", parts.question(study).first())
        assertEquals(2_000, changedAt(study))
        // The same words again are no change.
        clock.millis = 3_000
        parts.ask(study, "أين وردت ، وبماذا اقترنت؟")
        assertEquals(2_000, changedAt(study))
        parts.ask(study, null)
        assertNull(parts.question(study).first())
        assertEquals("empty the log", erasing.asked.last(), "what was taken away stays in no log")
    }

    @Test
    fun an_ayah_stands_in_several_sections_of_its_study() = runAppTest {
        val study = studies.create("الصلاة")
        studies.addAll(study, listOf(first, second))
        val one = parts.newSection(study, "أقام الصلاة")
        val two = parts.newSection(study, "صلّى على")
        parts.file(one, first, filed = true)
        parts.file(one, second, filed = true)
        parts.file(two, second, filed = true)
        parts.file(two, second, filed = true)
        assertEquals(
            listOf(
                StudySection(one, study, "أقام الصلاة", setOf(first, second)),
                StudySection(two, study, "صلّى على", setOf(second)),
            ),
            parts.sections().first(),
        )
        parts.file(one, second, filed = false)
        assertEquals(listOf(setOf(first), setOf(second)), parts.sections().first().map { it.ayahs })
        assertEquals(listOf(first, second), studies.verses(study).first().map { it.key }, "both are still in the study")
        parts.unfile(study, second)
        assertEquals(listOf(setOf(first), emptySet()), parts.sections().first().map { it.ayahs })
    }

    @Test
    fun an_ayah_filed_in_a_section_is_in_the_study() = runAppTest {
        val study = studies.create("الصلاة")
        studies.addAll(study, listOf(first))
        val section = parts.newSection(study, "قسم")
        parts.file(section, second, filed = true)
        assertEquals(listOf(first, second), studies.verses(study).first().map { it.key })
    }

    @Test
    fun an_ayah_taken_out_of_the_study_leaves_its_sections_and_does_not_come_back_to_them() = runAppTest {
        val study = studies.create("الصلاة")
        studies.addAll(study, listOf(first, second))
        val section = parts.newSection(study, "قسم")
        listOf(first, second).forEach { parts.file(section, it, filed = true) }
        studies.removeAll(study, listOf(first))
        studies.setMembership(second, emptySet())
        assertEquals(emptySet(), parts.sections().first().single().ayahs)
        studies.addAll(study, listOf(first))
        assertEquals(emptySet(), parts.sections().first().single().ayahs)
    }

    @Test
    fun a_section_goes_and_its_ayahs_stay_in_the_study() = runAppTest {
        val study = studies.create("الصلاة")
        studies.addAll(study, listOf(first))
        val section = parts.newSection(study, "قسم")
        parts.file(section, first, filed = true)
        parts.renameSection(section, "قسم آخر")
        assertEquals("قسم آخر", parts.sections().first().single().name)
        parts.deleteSection(section)
        assertEquals(emptyList(), parts.sections().first())
        assertEquals(listOf(first), studies.verses(study).first().map { it.key })
    }

    @Test
    fun a_tie_shows_on_both_studies_and_is_undone_from_either() = runAppTest {
        val (one, two) = listOf(studies.create("الصلاة"), studies.create("الزكاة"))
        clock.millis = 4_000
        parts.tie(one, two, tied = true)
        parts.tie(two, one, tied = true)
        assertEquals(listOf(TiedStudy(two, "الزكاة")), parts.tied(one).first())
        assertEquals(listOf(TiedStudy(one, "الصلاة")), parts.tied(two).first())
        assertEquals(listOf(4_000L, 4_000L), listOf(changedAt(one), changedAt(two)))
        parts.tie(one, one, tied = true)
        assertEquals(1, parts.tied(one).first().size, "a study is not tied to itself")
        parts.tie(two, one, tied = false)
        assertEquals(emptyList(), parts.tied(one).first())
        assertEquals(emptyList(), parts.tied(two).first())
    }

    @Test
    fun a_deleted_study_takes_what_it_was_ordered_with_and_nothing_of_another() = runAppTest {
        val (one, two) = listOf(studies.create("الصلاة"), studies.create("الزكاة"))
        listOf(one, two).forEach { study ->
            parts.ask(study, "سؤال")
            parts.file(parts.newSection(study, "قسم"), first, filed = true)
        }
        parts.tie(one, two, tied = true)
        studies.delete(one)
        assertNull(parts.question(one).first())
        assertEquals("سؤال", parts.question(two).first())
        assertEquals(listOf(two), parts.sections().first().map { it.studyId })
        assertEquals(setOf(first), parts.sections().first().single().ayahs)
        assertEquals(emptyList(), parts.tied(two).first())
    }
}
