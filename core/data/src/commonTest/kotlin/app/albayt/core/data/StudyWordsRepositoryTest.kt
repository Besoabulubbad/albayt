package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.model.AyahKey
import app.albayt.core.model.KeptSearch
import app.albayt.core.model.KeptWord
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The words of a person's studies as they are kept, on a database in memory. */
class StudyWordsRepositoryTest : PlatformTest() {

    private class FakeClock(var millis: Long = 1_000) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }

    private val clock = FakeClock()
    private val database by lazy { inMemoryUserDatabase() }
    private val studies by lazy {
        LocalCollectionsRepository(
            database,
            RecordedErasing(),
            clock,
            TestDispatcherProvider(),
        )
    }
    private val words by lazy { LocalStudyWordsRepository(database, clock, TestDispatcherProvider()) }

    private val form = StudyWord.Form("صَلَوٰة", "صلو")
    private val root = StudyWord.Root("صلو")
    private val place = WordRange(AyahKey(2, 43), 2, 2)

    @Test
    fun a_study_keeps_its_words_in_the_order_added_each_once() = runAppTest {
        val study = studies.create("الصلاة")
        assertTrue(words.setKept(study, form, kept = true))
        assertTrue(words.setKept(study, root, kept = true))
        assertFalse(words.setKept(study, form, kept = true), "it was there already")
        assertEquals(listOf(KeptWord(form), KeptWord(root)), words.words(study).first())
        assertEquals(2, studies.collections().first().single().wordCount)
        assertEquals(setOf(study), words.studiesWith(form).first())
    }

    @Test
    fun a_walk_is_remembered_for_the_word_of_that_study_alone_and_goes_with_it() = runAppTest {
        val (one, two) = listOf(studies.create("الأولى"), studies.create("الثانية"))
        listOf(one, two).forEach { words.setKept(it, form, kept = true) }
        clock.millis = 5_000
        words.stopAt(one, form, place)
        assertEquals(listOf(KeptWord(form, place, clock.now())), words.words(one).first())
        assertEquals(listOf(KeptWord(form)), words.words(two).first())
        // Putting it in again does not lose the place; taking it out does.
        words.setKept(one, form, kept = true)
        assertEquals(place, words.words(one).first().single().stoppedAt)
        words.setKept(one, form, kept = false)
        words.setKept(one, form, kept = true)
        assertEquals(null, words.words(one).first().single().stoppedAt)
        // A word the study does not hold is not put in it by walking it.
        words.stopAt(one, root, place)
        assertEquals(listOf(form), words.words(one).first().map { it.word })
    }

    @Test
    fun every_change_is_the_study_worked_on_and_a_deleted_study_takes_its_words() = runAppTest {
        val (one, two) = listOf(studies.create("الأولى"), studies.create("الثانية"))
        clock.millis = 2_000
        words.setKept(one, form, kept = true)
        clock.millis = 3_000
        words.setKept(two, form, kept = true)
        clock.millis = 4_000
        words.stopAt(one, form, place)
        assertEquals(listOf(4_000L, 3_000L), studies.collections().first().map { it.changedAt.toEpochMilliseconds() })
        studies.delete(one)
        assertEquals(setOf(two), words.studiesWith(form).first())
        assertEquals(emptyList(), words.words(one).first())
    }

    @Test
    fun the_searches_of_every_study_are_kept_apart_from_its_words_the_last_used_first() = runAppTest {
        val (one, two) = listOf(studies.create("الأولى"), studies.create("الثانية"))
        val search = StudySearch(SoughtWord("الصلاة"))
        val other = search.copy(area = SearchArea.Juz(30))
        clock.millis = 2_000
        words.setKept(one, form, kept = true)
        words.setKept(one, StudyWord.Search(search), kept = true)
        clock.millis = 3_000
        words.setKept(two, StudyWord.Search(other), kept = true)
        assertEquals(listOf(other, search), words.searches().first().map { it.search })
        clock.millis = 4_000
        words.used(one, search)
        assertEquals(KeptSearch(one, search, clock.now()), words.searches().first().first())
        val study = studies.collections().first().first { it.id == one }
        assertEquals(listOf(1, 1), listOf(study.wordCount, study.searchCount))
    }

    @Test
    fun a_word_moves_to_its_place_and_keeps_where_its_walk_stopped() = runAppTest {
        val study = studies.create("الصلاة")
        val other = StudyWord.Root("صبر")
        listOf(form, root, other).forEach { words.setKept(study, it, kept = true) }
        words.stopAt(study, other, place)
        clock.millis = 9_000
        words.move(study, other, 0)
        assertEquals(listOf(other, form, root), words.words(study).first().map { it.word })
        assertEquals(place, words.words(study).first().first().stoppedAt)
        assertEquals(clock.now(), studies.collections().first().single().changedAt)
        // A word put in afterwards still goes last; one the study does not hold is not put in it.
        words.move(study, StudyWord.Root("رحم"), 0)
        words.setKept(study, StudyWord.Root("نور"), kept = true)
        assertEquals(listOf(other, form, root, StudyWord.Root("نور")), words.words(study).first().map { it.word })
    }
}
