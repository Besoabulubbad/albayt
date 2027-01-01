package app.albayt.core.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.RootForms
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The study of a word on the real database, by a few words people know. That it is right for every word is proven by
 * `WordStudyProof`; these run on both platforms.
 */
class WordStudyTest : PlatformTest() {

    private val study by lazy { SqlQuranStudy(QuranDatabaseProvider(newTestStorage()), TestDispatcherProvider()) }

    private suspend fun wordsOf(surah: Int, ayah: Int) =
        assertIs<AppResult.Success<List<AyahWord>>>(study.wordsOf(AyahKey(surah, ayah))).value

    private suspend fun placesOf(word: StudyWord) =
        assertIs<AppResult.Success<WordPlaces>>(study.placesOf(word)).value

    /** The ayah the board draws (Q8, C1). */
    @Test
    fun each_word_of_an_ayah_has_its_root_and_how_often_that_comes() = runAppTest {
        val words = wordsOf(2, 43)
        assertEquals(listOf("قوم", "صلو", "اتي", "زكو", "ركع", null, "ركع"), words.map { it.root })
        assertEquals(listOf(660, 99, 549, 59, 13, 164, 13), words.map { it.places })

        val salah = words[1].word
        val places = placesOf(salah)
        assertEquals(83, places.places.size)
        assertEquals(78, places.ayahs.size)
        assertEquals(31, places.surahs.size)
        assertEquals(WordRange(AyahKey(2, 3), 5, 5), places.places.first())
        assertEquals(salah, StudyWord.of(salah.code))
    }

    @Test
    fun a_root_s_forms_are_apart_the_most_frequent_first() = runAppTest {
        val forms = assertIs<AppResult.Success<RootForms>>(study.formsOf("صلو")).value
        assertEquals(99, forms.places)
        assertEquals(90, forms.ayahs)
        assertEquals(listOf(83, 12, 3, 1), forms.forms.map { it.places })
    }

    /** «عِلْم» and «عَلِمَ» are one word to a search typed without marks, and two to whoever studies them. */
    @Test
    fun two_forms_that_differ_in_their_marks_alone_stay_two() = runAppTest {
        val forms = assertIs<AppResult.Success<RootForms>>(study.formsOf("علم")).value
        val alike = listOf("عَلِمَ" to 382, "عِلْم" to 105, "عَلَّمَ" to 41)
        alike.forEach { (name, places) ->
            // The same marks may be typed in another order.
            val form = forms.forms.single { (word) ->
                word is StudyWord.Form && QuranText.markedForm(word.name) == QuranText.markedForm(name)
            }
            assertEquals(places, form.places, name)
        }
    }

    /** «يَٰقَوْمِ» is printed as one word: one place, though ordinary spelling writes two. */
    @Test
    fun a_call_printed_with_its_word_is_one_place() = runAppTest {
        val word = wordsOf(2, 54).first { it.root == "قوم" && it.position > 4 }
        assertEquals(1, placesOf(StudyWord.Root("قوم")).places.count { it.key == AyahKey(2, 54) && it.first == 5 })
        assertEquals(660, word.places)
    }

    @Test
    fun what_the_text_does_not_have_is_not_found() = runAppTest {
        assertEquals(AppResult.Failure(AppError.NotFound("99")), study.formsOf("99"))
        assertIs<AppResult.Failure>(study.placesOf(StudyWord.Form("صَلَوٰة", "قوم")))
        assertIs<AppResult.Failure>(study.wordsOf(AyahKey(1, 99)))
        listOf("", "form", "form/", "root/", "other/صلو", "root/صلو/x").forEach { assertNull(StudyWord.of(it), it) }
    }
}
