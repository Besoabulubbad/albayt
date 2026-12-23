package app.albayt.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

class PluralsTest {

    @Test
    fun arabic_uses_all_six_forms_by_the_cldr_rules() {
        val expected = mapOf(
            0 to PluralCategory.Zero,
            1 to PluralCategory.One,
            2 to PluralCategory.Two,
            3 to PluralCategory.Few,
            10 to PluralCategory.Few,
            11 to PluralCategory.Many,
            22 to PluralCategory.Many,
            99 to PluralCategory.Many,
            100 to PluralCategory.Other,
            101 to PluralCategory.Other,
            102 to PluralCategory.Other,
            103 to PluralCategory.Few,
            111 to PluralCategory.Many,
            604 to PluralCategory.Few,
        )
        expected.forEach { (count, category) ->
            assertEquals(category, pluralCategory(AppLanguage.Arabic, count), "$count")
        }
    }

    @Test
    fun english_has_one_and_other() {
        assertEquals(PluralCategory.One, pluralCategory(AppLanguage.English, 1))
        listOf(0, 2, 22, 100).forEach { assertEquals(PluralCategory.Other, pluralCategory(AppLanguage.English, it)) }
    }
}
