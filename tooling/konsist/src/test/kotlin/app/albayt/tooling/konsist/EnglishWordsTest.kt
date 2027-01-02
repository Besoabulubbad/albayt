package app.albayt.tooling.konsist

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The app's words in English stand beside the Arabic ones, one for one (docs/guides/english-words.md): in a place
 * that has any, each text has its English or is among those that stay in Arabic; the blanks a text is filled at are
 * the same in both; and no English text has an Arabic letter, an exclamation mark or a straight apostrophe.
 */
class EnglishWordsTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    private val pairs = listOf("app", "core", "feature").flatMap { File(root, it).listFiles().orEmpty().toList() }
        .flatMap { module -> English.flatMap { File(module, it).listFiles().orEmpty().toList() } }
        .associateWith { File(it.parentFile.parentFile, "values/${it.name}") }

    @Test
    fun `every text has its English, or is known to stay in Arabic`() {
        assertTrue(pairs.isNotEmpty())
        val without = pairs.flatMap { (english, arabic) -> words(arabic).keys - words(english).keys }.toSet()
        assertEquals(StaysArabic, without.filterNot { it.startsWith(TYPED) }.toSet())
    }

    @Test
    fun `an English text answers to an Arabic one, with the same blanks`() {
        pairs.forEach { (english, arabic) ->
            val known = words(arabic)
            words(english).forEach { (key, text) ->
                val original = checkNotNull(known[key]) { "$key is in ${english.path} and has no Arabic" }
                assertEquals(blanks(original), blanks(text), "$key: $text")
            }
        }
    }

    @Test
    fun `an English text is written as the app writes`() {
        val wrong = pairs.keys.flatMap { words(it).entries }.filter { (_, text) -> Unwritten.containsMatchIn(text) }
        assertEquals(emptyList(), wrong)
    }

    private fun words(file: File): Map<String, String> {
        val texts = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until texts.length).map { texts.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent }
    }

    private fun blanks(text: String) = Blank.findAll(text).map { it.value }.toSortedSet()

    private companion object {
        /** The words the pages share, and those of Android's own notices. */
        val English = listOf("src/commonMain/composeResources/values-en", "src/androidMain/res/values-en")

        val Blank = Regex("""%\d\$[sd]""")
        val Unwritten = Regex("[\u0600-\u06ff!']")

        /** What the search's field knows a page, a juz, a hizb and a surah by: the search stays in Arabic. */
        const val TYPED = "place_words_"

        /** What is printed on the Mushaf's paper, and what is in both languages at once: the languages' own names. */
        val StaysArabic = setOf(
            "language_app",
            "language_app_in_english",
            "language_title",
            "language_title_in_english",
            "language_arabic",
            "language_english",
            "language_note",
            "language_note_in_english",
            "settings_language_arabic",
            "settings_language_english",
            // Said on the clip itself, as on a page.
            "clip_on_it_voice",
            "clip_on_it_house",
            "clip_on_it_surah",
            "clip_on_it_part",
            "mushaf_surah",
            "mushaf_juz",
            "mushaf_hizb",
            "mushaf_page",
            "mushaf_page_of",
            "mushaf_band_order",
            "mushaf_band_ayahs",
        )
    }
}
