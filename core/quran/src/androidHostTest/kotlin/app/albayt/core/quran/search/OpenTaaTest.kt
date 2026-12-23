package app.albayt.core.quran.search

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The open taa (docs/specs/search-rules.md §2): exactly these places of the Mushaf get the ordinary ة spelling, counted
 * from the raw sources. A new place, a lost place or a verb let in (7:38 «لعنت») changes a count and fails.
 */
class OpenTaaTest {

    @Test
    fun `the open taa covers exactly the 52 places of the Uthmani list`() {
        val sources = QuranSources.instance
        val found = mutableMapOf<String, MutableList<String>>()
        sources.ayahs.forEach { ayah ->
            ayah.tokens.forEachIndexed { w, token ->
                val m = ayah.groups.indexOfFirst { w in it }
                if (ayah.groups[m].first != ayah.groups[m].last) return@forEachIndexed
                val lemma = ayah.lemmas[m]?.let { OracleText.normalise(it.filterNot(Char::isWhitespace)) }
                val form = OracleText.normalise(token)
                if (SmartOracle.openTaa(form, lemma) != null) {
                    val stem = SmartOracle.OPEN_TAA.first { form.endsWith(it) }
                    found.getOrPut(stem) { mutableListOf() } += "${ayah.key.surah}:${ayah.key.ayah}"
                }
            }
        }
        assertEquals(
            mapOf(
                "رحمت" to 7, "نعمت" to 11, "امرات" to 7, "سنت" to 5, "لعنت" to 2, "معصيت" to 2, "كلمت" to 5,
                "بقيت" to 1, "قرت" to 1, "فطرت" to 1, "شجرت" to 1, "جنت" to 1, "ابنت" to 1, "مرضات" to 4,
                "غيابت" to 2, "بينت" to 1,
            ),
            found.mapValues { it.value.size },
        )
        assertEquals(listOf("3:61", "24:7"), found.getValue("لعنت"), "the verb at 7:38 must stay out")
    }
}
