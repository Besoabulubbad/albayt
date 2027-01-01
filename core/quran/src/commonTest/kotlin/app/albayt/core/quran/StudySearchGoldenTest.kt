package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.model.WrittenShape
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * «بحث متقدم» of «دراسة» by the numbers people quote (search-rules §11). That it is right for every word is proven by
 * `StudySearchProof`; these run on both platforms.
 */
class StudySearchGoldenTest : PlatformTest() {

    private val provider by lazy { QuranDatabaseProvider(newTestStorage()) }
    private val index by lazy { QuranTextIndex(provider, TestDispatcherProvider()) }
    private val searches by lazy {
        val dispatchers = TestDispatcherProvider()
        val search = IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers, index)
        IndexedStudySearches(search, index, dispatchers)
    }
    private val study by lazy { SqlQuranStudy(provider, TestDispatcherProvider(), index) }

    private suspend fun find(search: StudySearch) = assertIs<AppResult.Success<StudyFound>>(searches.find(search)).value

    private suspend fun drawn(text: String) = find(StudySearch(SoughtWord(text, WordWay.AsDrawn))).places.size

    private val salah = SoughtWord("الصلاة")
    private fun with(text: String, tie: WordTie) = StudySearch(salah, listOf(AddedWord(SoughtWord(text), tie)))

    @Test
    fun a_word_as_the_mushaf_writes_it() = runAppTest {
        assertEquals(65, drawn("الصلوة"))
        assertEquals(0, drawn("الصلاة"))
        assertEquals(6, drawn("صلاتهم"))
        assertEquals(1, drawn("صلوتهم"))
        val writings = assertIs<AppResult.Success<List<MushafWriting>>>(searches.writings("الصلاة")).value
        assertEquals(MushafWriting("ٱلصلوة", 58), writings.first())
        // The Mushaf's own writing, pressed, finds what the same word typed by hand finds.
        assertEquals(65, drawn(writings.first().letters))
    }

    /** A hamza over no letter is part of how a word is written, and a typed ء finds it. */
    @Test
    fun a_hamza_is_a_letter_of_a_written_word() = runAppTest {
        val writing = assertIs<AppResult.Success<List<MushafWriting>>>(searches.writings("الآخرة")).value.first()
        assertEquals("ٱل\u0640\u0654اخرة", writing.letters)
        assertEquals(drawn(writing.letters), drawn("الءاخرة"))
        assertEquals(0, drawn("الآخرة"))
    }

    @Test
    fun the_shapes_of_a_form_add_up_to_it() = runAppTest {
        val words = assertIs<AppResult.Success<List<AyahWord>>>(study.wordsOf(AyahKey(2, 43)))
        val form = assertIs<StudyWord.Form>(words.value[1].word)
        val shapes = assertIs<AppResult.Success<List<WrittenShape>>>(study.shapesOf(form)).value
        assertEquals(listOf("صلوة" to 67, "صلات" to 9, "صلوت" to 7), shapes.map { it.letters to it.places })
        assertEquals(listOf("ٱلصلوة" to 58), shapes.first().wholes.take(1).map { it.word.letters to it.places })
    }

    @Test
    fun a_second_word_stands_to_the_first_as_it_was_asked() = runAppTest {
        assertEquals(26, find(with("الزكاة", WordTie.SameAyah)).ayahs.size)
        // «وَٱسْتَعِينُوا۟ بِٱلصَّبْرِ وَٱلصَّلَوٰةِ»
        val patience = StudySearch(SoughtWord("الصبر"), listOf(AddedWord(salah, WordTie.RightAfter)))
        assertEquals(listOf(AyahKey(2, 45), AyahKey(2, 153)), find(patience).ayahs.map { it.match.key })
        // Either of two words finds no fewer than each of them.
        val either = find(with("الزكاة", WordTie.Either)).ayahs.size
        assertEquals(
            find(StudySearch(salah)).ayahs.size + find(StudySearch(SoughtWord("الزكاة"))).ayahs.size - 26,
            either,
        )
    }

    @Test
    fun a_second_word_in_the_ayah_beside_is_drawn_with_the_first() = runAppTest {
        // «لِإِيلَٰفِ قُرَيْشٍ» and after it «إِۦلَٰفِهِمْ رِحْلَةَ ٱلشِّتَآءِ وَٱلصَّيْفِ»
        val search = StudySearch(
            SoughtWord("قريش", WordWay.AsTyped),
            listOf(AddedWord(SoughtWord("الشتاء", WordWay.AsTyped), WordTie.NextAyah)),
        )
        val found = find(search).ayahs.single()
        assertEquals(AyahKey(106, 1), found.match.key)
        assertEquals(AyahKey(106, 2), found.beside.single().key)
    }

    @Test
    fun where_a_word_stands_and_what_is_left_out() = runAppTest {
        val say = StudySearch(SoughtWord("قل", WordWay.AsTyped), standing = WordStanding.First)
        assertEquals(AyahKey(109, 1), find(say.copy(area = SearchArea.Surahs(setOf(109)))).ayahs.single().match.key)
        val all = find(StudySearch(salah)).ayahs.size
        assertEquals(all - 26, find(StudySearch(salah, without = SoughtWord("الزكاة"))).ayahs.size)
    }

    @Test
    fun a_search_is_read_back_from_its_line_of_text() {
        val search = StudySearch(
            first = SoughtWord("ص/ل/و", WordWay.Root),
            added = listOf(AddedWord(SoughtWord("على", WordWay.AsDrawn), WordTie.Near)),
            area = SearchArea.Ayahs(AyahKey(2, 1), AyahKey(3, 200)),
            standing = WordStanding.Last,
            without = SoughtWord("الزكاة"),
        )
        assertEquals(StudyWord.Search(search), StudyWord.of(StudyWord.Search(search).code))
        listOf("search/", "search/x", "shape/ا", "").forEach { assertEquals(null, StudyWord.of(it), it) }
    }
}
