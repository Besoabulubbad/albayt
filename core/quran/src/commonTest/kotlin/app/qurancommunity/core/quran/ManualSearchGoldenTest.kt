package app.qurancommunity.core.quran

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.testing.TestDispatcherProvider
import app.qurancommunity.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «بحث متقدم» as a reader uses it, on Android and iOS (docs/specs/search-rules.md §6, §9). The roots' numbers are the
 * concordance's, and the marks' are counted from the text itself; the exhaustive suites (JVM) check everything else.
 */
class ManualSearchGoldenTest : PlatformTest() {

    private val search by lazy {
        val dispatchers = TestDispatcherProvider()
        val provider = QuranDatabaseProvider(newTestStorage())
        IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers)
    }

    private suspend fun find(query: ManualQuery) = (search.manual(query) as AppResult.Success).value

    private suspend fun root(text: String) =
        find(ManualQuery(text, forms = WordForms.Root)).let { Triple(it.places, it.ayahs.size, it.roots) }

    @Test
    fun a_root_finds_its_words_and_nothing_else() = runAppTest {
        assertEquals(Triple(103, 93, listOf("صبر")), root("صبر"))
        assertEquals(Triple(103, 93, listOf("صبر")), root("ص ب ر"))
        assertEquals(Triple(103, 93, listOf("صبر")), root("ص-ب-ر"))
        // Roots the Quran never writes as a word.
        assertEquals(Triple(10, 10, listOf("جبر")), root("جبر"))
        assertEquals(Triple(26, 26, listOf("جحم")), root("جحم"))
        // «وَفِي» (and in) is spelled the same and is not of the root.
        assertEquals(Triple(66, 64, listOf("وفي")), root("وفي"))
        // A hamza however it is written.
        assertEquals(root("شيأ"), root("شيء"))
        assertEquals(449, root("شيء").second)
    }

    @Test
    fun any_other_word_is_searched_by_its_root() = runAppTest {
        assertEquals(root("صبر"), root("الصابرين"))
        assertEquals(listOf("قول"), root("قالوا").third)
    }

    @Test
    fun every_form_includes_the_dictionary_form_and_no_neighbour() = runAppTest {
        assertEquals(8, find(ManualQuery("استضعف")).ayahs.size, "a dictionary form the Quran never writes so")
        // One word of «كبر» was linked to «كان» in the source, and brought all of its words.
        val great = find(ManualQuery("كبر")).ayahs.map { it.key }
        assertTrue(AyahKey(2, 266) in great && AyahKey(10, 71) in great)
        assertTrue(AyahKey(2, 10) !in great, "«بما كانوا يكذبون» is not of «كبر»")
    }

    @Test
    fun the_marks_typed_are_checked_and_the_others_are_not() = runAppTest {
        suspend fun marks(text: String) = find(ManualQuery(text, exactMarks = true)).places
        assertEquals(MULK_LETTERS, marks("ملك"))
        assertEquals(MULK, marks("مُلك"))
        assertEquals(1, marks("رحمه"), "«رَحِمَهُ» (6:16) is not «رحمة»")
    }

    @Test
    fun the_openings_of_one_letter_are_found() = runAppTest {
        listOf("ص" to 38, "ق" to 50, "ن" to 68).forEach { (letter, surah) ->
            assertEquals(AyahKey(surah, 1), find(ManualQuery(letter)).ayahs.single().key)
        }
    }

    @Test
    fun a_word_the_quran_does_not_have_comes_with_its_nearest_spelling() = runAppTest {
        val nothing = find(ManualQuery("الصابرينن"))
        assertTrue(nothing.ayahs.isEmpty())
        assertEquals("الصابرين", nothing.corrections.getValue("الصابرينن").first())
    }

    private companion object {
        /** «مَلِك», «مُلْك», «مَلَك» (31), and «مَٰلِكِ» (1:4, 3:26), which the Mushaf writes with the same letters. */
        const val MULK_LETTERS = 33
        const val MULK = 21
    }
}
