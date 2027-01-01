package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.Neighbour
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.Neighbours
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Words together on the real database (docs/specs/search-rules.md §12), by what the board draws. That it is right for
 * every word and every ayah is proven by `WordsTogetherProof`; these run on both platforms.
 */
class WordsTogetherTest : PlatformTest() {

    private val study by lazy { SqlQuranStudy(QuranDatabaseProvider(newTestStorage()), TestDispatcherProvider()) }

    private suspend fun form(surah: Int, ayah: Int, position: Int): StudyWord.Form {
        val words = assertIs<AppResult.Success<List<AyahWord>>>(
            study.wordsOf(AyahKey(surah, ayah)),
        ).value
        return assertIs<StudyWord.Form>(words[position - 1].word)
    }

    private suspend fun neighbours(form: StudyWord.Form) =
        assertIs<AppResult.Success<Neighbours>>(study.neighboursOf(form)).value

    private suspend fun placesOf(word: StudyWord) =
        assertIs<AppResult.Success<WordPlaces>>(study.placesOf(word)).value

    private fun List<NeighbourCount>.named() = take(3).map {
        when (val by = it.word.by) {
            is Neighbour.Word -> QuranText.searchForm(by.form.name)
            is Neighbour.Letters -> by.letters
            Neighbour.Edge -> "-"
        } to it.count
    }

    /** C3, as the board draws it. */
    @Test
    fun what_stands_beside_a_word_is_counted() = runAppTest {
        val salah = form(2, 43, 2)
        val found = neighbours(salah)
        assertEquals(83, found.before.sumOf { it.count })
        assertEquals(83, found.after.sumOf { it.count })
        val before = found.before.first()
        assertEquals("اقام" to 39, found.before.named().first())
        assertEquals("اتي" to 19, found.after.named().first())
        assertEquals(listOf("الله" to 41, "اقام" to 40, "زكوه" to 26), found.with.named())

        val places = placesOf(before.word)
        assertEquals(39, places.places.size)
        val first = places.places.first()
        assertEquals(WordRange(AyahKey(2, 3), 5, 5), first)
        assertEquals(listOf(WordRange(AyahKey(2, 3), 4, 4), first), places.lit(first))
    }

    /** «صَلَّىٰ على» is a word of its own to whoever reads, and the page only counts it. */
    @Test
    fun a_word_s_edge_of_the_ayah_is_counted_too() = runAppTest {
        val lord = form(1, 2, 3)
        val found = neighbours(lord)
        val edge = found.after.single { it.word.by == Neighbour.Edge }
        val places = placesOf(edge.word)
        assertEquals(edge.count, places.places.size)
        assertTrue(places.places.all { places.lit(it) == listOf(it) })
    }

    @Test
    fun the_ayahs_like_an_ayah_share_four_words_or_more_with_it() = runAppTest {
        val like = assertIs<AppResult.Success<SimilarAyahs>>(study.ayahsLike(AyahKey(2, 43))).value
        // The board's five: النور ٥٦, البقرة ١١٠, البقرة ٨٣, النساء ٧٧, المزمل ٢٠.
        val five = setOf(AyahKey(24, 56), AyahKey(2, 110), AyahKey(2, 83), AyahKey(4, 77), AyahKey(73, 20))
        assertEquals(five, like.ayahs.map { it.key }.toSet())
        assertEquals(listOf(WordRange(AyahKey(2, 43), 1, 4)), like.shared)
        assertEquals(like.ayahs.sortedByDescending { it.longest }, like.ayahs)
        val none = assertIs<AppResult.Success<SimilarAyahs>>(study.ayahsLike(AyahKey(112, 1))).value
        assertEquals(SimilarAyahs(emptyList(), emptyList()), none)
    }

    @Test
    fun the_runs_that_ayahs_share_are_listed_the_longest_first_and_each_opens_its_places() = runAppTest {
        val runs = assertIs<AppResult.Success<List<SharedRun>>>(study.sharedRuns()).value
        assertEquals(RUNS, runs.size)
        assertEquals(runs.map { it.word.words }.sortedDescending(), runs.map { it.word.words })
        assertTrue(runs.all { it.word.words >= 4 && it.ayahs >= 2 })
        runs.take(50).forEach { run ->
            val places = placesOf(run.word)
            assertEquals(run.ayahs, places.ayahs.size)
            assertEquals(run.word.at, places.places.first())
            assertEquals(run.word, StudyWord.of(run.word.code))
        }
        assertIs<AppResult.Failure>(study.placesOf(StudyWord.Run(WordRange(AyahKey(112, 1), 1, 4))))
    }

    @Test
    fun a_word_beside_another_and_a_run_are_read_back_from_their_line() {
        val form = StudyWord.Form("صَلَوٰة", "صلو")
        val sides = WordSide.entries.flatMap { side ->
            listOf(
                Neighbour.Word(StudyWord.Form("عَلَىٰ", null)),
                Neighbour.Word(StudyWord.Form("أَقَامَ", "قوم")),
                Neighbour.Letters("ٱلصلوة"),
                Neighbour.Edge,
            ).map { StudyWord.Beside(form, side, it) }
        }
        sides.forEach { assertEquals(it, StudyWord.of(it.code), it.code) }
        listOf(
            "beside/near/x/y/edge",
            "beside/after",
            "beside/after//y/edge",
            "beside/after/x/y/form",
            "run",
            "run/2/43/4",
            "run/2/43/4/1",
            "run/2/43/x/4",
        ).forEach { assertNull(StudyWord.of(it), it) }
    }

    private companion object {
        const val RUNS = 2181
    }
}
