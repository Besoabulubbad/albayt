package app.albayt.feature.mushaf

import app.albayt.core.domain.Passage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.QuranWord
import app.albayt.core.ui.verseQuote
import kotlin.test.Test
import kotlin.test.assertEquals

/** What «انسخ» and «شارك» carry (docs/guides/copy-and-accessibility.md §1): the verse and its place, in brackets. */
class QuotedVerseTest {

    /** Three words, then the mark with the ayah's number. */
    private val words = List(4) { QuranWord(it, AyahKey(1, 2), it + 1, "", if (it == 3) "٢" else "كلمة", it == 3) }

    @Test
    fun a_verse_is_between_its_brackets_and_its_place_is_under_it() {
        val text = verseQuote(passage(AyahKey(1, 2)).ayahs, "المكان")
        assertEquals("\uFD3F كلمة كلمة كلمة \uFD3E\n[المكان]", text, "its number is in the line under it")
    }

    @Test
    fun several_ayahs_are_held_by_one_pair() {
        val text = verseQuote(passage(AyahKey(1, 2), AyahKey(1, 3)).ayahs, "المكان")
        assertEquals(1, text.count { it == '\uFD3F' })
        assertEquals(1, text.count { it == '\uFD3E' })
        assertEquals(2, text.count { it == '٢' }, "each ayah ends with its number")
    }

    private fun passage(vararg keys: AyahKey) =
        Passage(keys.first(), keys.last(), keys.map { Ayah(it, 1, words, "") }, mapOf(1 to ""))
}
