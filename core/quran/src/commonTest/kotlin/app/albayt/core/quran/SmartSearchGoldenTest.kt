package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The golden numbers of docs/specs/search-rules.md §9, on Android and iOS. The exhaustive suites (JVM) check every word
 * against an independent oracle; these are the results people quote, pinned with their ayahs.
 */
class SmartSearchGoldenTest : PlatformTest() {

    private val search by lazy {
        val dispatchers = TestDispatcherProvider()
        val provider = QuranDatabaseProvider(newTestStorage())
        IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers)
    }

    private suspend fun smart(text: String) = (search.smart(text) as AppResult.Success).value
    private suspend fun asWritten(text: String) =
        (search.smart(text, at = SearchStep.AsWritten) as AppResult.Success).value

    private fun keys(vararg pairs: Pair<Int, Int>) = pairs.map { (s, a) -> AyahKey(s, a) }
    private val SmartResult.keys get() = ayahs.map { it.key }
    private val ladder = listOf(SearchStep.AsWritten, SearchStep.AllWords, SearchStep.AllForms, SearchStep.Root)
    private val ofOneWord = listOf(SearchStep.AsWritten, SearchStep.Attached, SearchStep.AllForms, SearchStep.Root)

    @Test
    fun the_calls_are_found_as_written() = runAppTest {
        val believers = asWritten("يا ايها الذين امنوا")
        assertEquals(89, believers.ayahs.size)
        assertEquals(20, believers.keys.map { it.surah }.distinct().size)
        val people = asWritten("يا أيها الناس")
        assertEquals(20, people.ayahs.size)
        assertEquals(9, people.keys.map { it.surah }.distinct().size)
    }

    @Test
    fun as_written_allows_only_attached_letters_in_front() = runAppTest {
        assertEquals(
            keys(
                2 to 153, 2 to 155, 2 to 177, 2 to 249, 3 to 17, 3 to 142, 3 to 146, 8 to 46, 8 to 66, 16 to 126,
                21 to 85, 22 to 35, 33 to 35, 37 to 102, 47 to 31,
            ),
            asWritten("الصابرين").keys,
        )
        assertEquals(
            keys(
                7 to 194, 21 to 26, 25 to 63, 37 to 40, 37 to 74, 37 to 128, 37 to 160, 37 to 169, 39 to 10, 39 to 16,
                39 to 17, 43 to 19, 43 to 68, 44 to 18, 76 to 6,
            ),
            asWritten("عباد").keys,
        )
        assertEquals(keys(2 to 45, 2 to 153), asWritten("الصبر والصلاة").keys)
    }

    @Test
    fun the_ladder_widens_only_when_nothing_is_found() = runAppTest {
        val rivers = smart("انهار جنه")
        assertEquals(0, rivers.counts[SearchStep.AsWritten])
        assertEquals(SearchStep.AllWords, rivers.step)
        assertEquals(keys(2 to 266, 7 to 43, 13 to 35, 17 to 91, 29 to 58, 47 to 15), rivers.keys)
        assertEquals(listOf(0, 6, 42, 42), ladder.map { rivers.counts.getValue(it) })
        assertEquals(listOf(2, 2, 4, 7), ladder.map { smart("الصبر والصلاة").counts.getValue(it) })
    }

    /** What a search opens on since 2 January 2027 (search-rules §5, "What is attached"). */
    @Test
    fun a_word_is_found_with_what_is_attached_to_it() = runAppTest {
        val prayer = smart("صلاه")
        assertEquals(SearchStep.Attached, prayer.step)
        assertEquals(67, prayer.places)
        assertEquals(listOf(1, 63, 78, 90), ofOneWord.map { prayer.counts.getValue(it) })
        assertEquals(listOf(4, 19, 69, 93), ofOneWord.map { smart("صبر").counts.getValue(it) })
        assertEquals(listOf(15, 95, 235, 251), ofOneWord.map { smart("عباد").counts.getValue(it) })
        assertEquals(listOf(73, 79, 140, 313), ofOneWord.map { smart("رحمة").counts.getValue(it) })
        // Several words stay in a row: «صلاة الفجر», and never the two words apart.
        assertEquals(keys(24 to 58), smart("صلاة فجر").keys)
        val pain = smart("عذاب اليم")
        val readings = listOf(SearchStep.AsWritten, SearchStep.Attached, SearchStep.AllWords)
        assertEquals(listOf(46, 66, 70), readings.map { pain.counts.getValue(it) })
        // A word being typed is not read as longer ones while it is a word itself: «قل» is not «قلوب».
        val say = (search.smart("قل", typing = true) as AppResult.Success).value
        assertEquals(smart("قل").keys, say.keys)
    }

    @Test
    fun what_is_attached_leaves_the_word_the_same_word() = runAppTest {
        assertEquals(5, smart("اللهم").ayahs.size)
        listOf("إليه", "عليه", "إذ", "الذل").forEach { word ->
            assertEquals(asWritten(word).ayahs.size, smart(word).ayahs.size, word)
        }
        // «عالمين» is three ayahs of «عالِم» by itself, and with the article the word most people mean.
        assertTrue(AyahKey(1, 2) in smart("عالمين").keys)
        // «عبادة» is written like «عباد» with «ه» after it, and is another word.
        assertTrue(AyahKey(18, 110) !in smart("عباد").keys)
        // «لله» is «الله» with a letter in front.
        assertTrue(AyahKey(1, 2) in smart("الله").keys)
        // Of two, the first is the article: «أليم» is found by «الأليم».
        assertTrue(AyahKey(2, 10) in smart("الأليم").keys)
    }

    @Test
    fun every_drawing_finds_the_word() = runAppTest {
        // The Mushaf's drawing and the ordinary spelling find the same place (search-rules §2).
        assertTrue(AyahKey(2, 3) in smart("الصلوة").keys)
        assertTrue(AyahKey(2, 3) in smart("الصلاة").keys)
        assertTrue(AyahKey(2, 124) in smart("ابرهم").keys)
        assertTrue(AyahKey(2, 164) in smart("اليل").keys)
        assertEquals(smart("هذا").keys, smart("هاذا").keys)
        // The open taa: ordinary spelling finds the Mushaf's, but never the verb «لعنت» (7:38).
        assertTrue(AyahKey(7, 56) in smart("رحمة").keys)
        assertTrue(AyahKey(66, 11) in smart("امرأة").keys)
        assertTrue(AyahKey(7, 38) !in smart("لعنة").keys)
        assertTrue(AyahKey(3, 61) in smart("لعنة").keys)
        // One-letter openings are whole words.
        assertEquals(keys(50 to 1), smart("ق").keys)
    }

    @Test
    fun a_word_the_quran_does_not_have_is_read_as_its_nearest_spelling() = runAppTest {
        // «الانهر» is not a typo: it is the Mushaf's drawing «ٱلْأَنْهَٰرُ» without the small alif, found as written.
        assertTrue(asWritten("الانهر").ayahs.isNotEmpty())
        val typo = smart("الصابرن") // ي missing
        assertEquals(SearchStep.NearSpelling, typo.step)
        assertTrue("الصابرين" in typo.corrections.getValue("الصابرن"))
        assertTrue(AyahKey(2, 153) in typo.keys)
        // Words under four letters are never corrected: a two-letter word the Quran lacks finds nothing.
        val short = smart("ظز")
        assertEquals(null, short.step)
        assertTrue(short.corrections.isEmpty())
    }

    @Test
    fun a_word_still_being_typed_is_found_by_its_start() = runAppTest {
        val typing = (search.smart("الصبر والصل", typing = true) as AppResult.Success).value
        assertEquals(keys(2 to 45, 2 to 153), typing.keys)
    }

    /** What the owner typed on 1 January 2027 and did not find (search-rules §5). */
    @Test
    fun a_phrase_is_found_with_a_word_wrong_or_not_finished() = runAppTest {
        assertEquals(keys(3 to 7), smart("ولا يعلم تاويله الا الله").keys)
        assertEquals(SearchStep.Nearest, smart("ولا يعلم تاويله الا الله").step)
        assertEquals(keys(3 to 7), smart("وما يعلم تاويله الا الله").keys)
        assertEquals(keys(7 to 81, 27 to 55), smart("تاتون الرجال شهوه").keys)
        assertEquals(keys(7 to 81, 27 to 55), smart("الرجال شه").keys)
        assertTrue(AyahKey(3, 7) in smart("وما يعلم ت").keys)
    }

    @Test
    fun the_nearest_phrase_comes_before_the_words_apart_only_when_it_is_the_phrase_itself() = runAppTest {
        // A word in another form, a letter wrong: still the phrase.
        assertEquals(keys(2 to 256), smart("لا اكراه بالدين").keys)
        assertEquals(keys(40 to 60), smart("ادعوني استجيب لكم").keys)
        // Three names that are together in two ayahs, in no row: the words apart are the answer.
        val names = smart("موسى فرعون هامان")
        assertEquals(SearchStep.AllWords, names.step)
        assertEquals(keys(28 to 38, 29 to 39), names.keys)
    }

    @Test
    fun a_quoted_query_never_widens() = runAppTest {
        val quoted = smart("«انهار جنه»")
        assertEquals(null, quoted.step)
        assertEquals(setOf(SearchStep.AsWritten), quoted.counts.keys)
    }

    @Test
    fun a_reference_opens_its_place() = runAppTest {
        val words = ReferenceWords(
            page = setOf("ص"),
            juz = setOf("الجزء"),
            hizb = setOf("الحزب"),
            surah = setOf("سورة"),
        )
        assertEquals(Reference.Ayah(AyahKey(2, 219)), (search.reference("٢:٢١٩", words) as AppResult.Success).value)
        assertEquals(Reference.Page(562), (search.reference("ص ٥٦٢", words) as AppResult.Success).value)
        assertEquals(Reference.Page(255), (search.reference("٢٥٥", words) as AppResult.Success).value)
    }
}
