package app.qurancommunity.buildlogic.quran

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Each word's codes in its page's font (QPC V1, the 1405H print), from QUL's word-by-word file, with its one error
 * corrected. A page font holds the page's words in reading order, one code after the other, so the whole Mushaf is
 * checked against that order: a shifted, repeated or missing word fails the build instead of a page.
 */
internal object PageGlyphs {

    data class Glyph(val id: Int, val surah: Int, val ayah: Int, val position: Int, val codes: String)

    /** The codes of a page's words, in order. The gap holds the presentation forms' own marks, which no page uses. */
    private val ORDER: List<Char> = ('ﭑ'..'ﮱ') + ('ﯓ'..'ﱝ')

    private const val JOINED_PAGE = 254
    private val JOINED_FIRST = Triple(13, 37, 8)
    private val JOINED_SECOND = Triple(13, 37, 9)

    fun read(file: File): List<Glyph> = Json.parseToJsonElement(file.readText()).jsonObject.values
        .map { it.jsonObject }
        .map { word ->
            Glyph(
                id = word.int("id"), surah = word.int("surah"), ayah = word.int("ayah"), position = word.int("word"),
                // A space only parts a word's own codes (36:52:6, 37:130:3); the font's words carry their spacing.
                codes = word.getValue("text").jsonPrimitive.content.replace(" ", ""),
            )
        }
        .sortedBy { it.id }

    private fun JsonObject.int(key: String) = getValue(key).jsonPrimitive.content.toInt()

    /**
     * [glyphs] as printed. In 13:37 the 1405H font draws «بَعْدَ مَا» as one glyph, and QUL's file counts two, so each
     * word after it on page 254 has its neighbour's code and 13:42's mark has none. The pair's glyph stays on its first
     * word, the second has none, and the rest of the page moves back by one code. Quran.com's data and the font's line
     * widths agree (docs/adr/0033-one-printing-1405.md).
     */
    fun corrected(glyphs: List<Glyph>, pageOf: (Int) -> Int): List<Glyph> {
        val first = glyphs.single { it.key == JOINED_FIRST }
        val second = glyphs.single { it.key == JOINED_SECOND }
        val expected = ORDER.indexOf('ﮏ').let { "${ORDER[it]}" to "${ORDER[it + 1]}" }
        check(first.codes == expected.first && second.codes == expected.second) {
            "13:37 is not as QUL shipped it (${first.codes}, ${second.codes}): check whether the correction still applies"
        }
        val rest = glyphs.filter { it.id >= second.id && pageOf(it.id) == JOINED_PAGE }
        val codes = rest.joinToString("") { it.codes }
        var at = 0
        val moved = rest.associate { word ->
            word.id to if (word.id == second.id) "" else codes.substring(at, at + word.codes.length).also { at += it.length }
        }
        return glyphs.map { word -> moved[word.id]?.let { word.copy(codes = it) } ?: word }
    }

    /** Every page's codes, read in order, are the font's own order from its first word: none skipped, none twice. */
    fun validate(glyphs: List<Glyph>, pageOf: (Int) -> Int) {
        glyphs.groupBy { pageOf(it.id) }.forEach { (page, words) ->
            val codes = words.joinToString("") { it.codes }
            check(codes.toList() == ORDER.take(codes.length)) { "Page $page's words are not in its font's order" }
        }
        val blank = glyphs.filter { it.codes.isEmpty() }.map { it.key }
        check(blank == listOf(JOINED_SECOND)) { "Words without a glyph: $blank" }
    }

    private val Glyph.key get() = Triple(surah, ayah, position)
}
