package app.albayt.core.localization

/** The plural forms a language may use (CLDR). Arabic uses all six; English uses [One] and [Other]. */
enum class PluralCategory { Zero, One, Two, Few, Many, Other }

/**
 * The plural form of [count] in [language], by the CLDR rules for whole numbers. The app chooses it from its own
 * language, never the device's, so «عمره ٢٢ يومًا» is right on a phone set to English (ADR 0014).
 *
 * Arabic: 0 zero, 1 one, 2 two, n % 100 in 3..10 few, n % 100 in 11..99 many, otherwise other.
 */
fun pluralCategory(language: AppLanguage, count: Long): PluralCategory {
    val n = kotlin.math.abs(count)
    return when (language) {
        AppLanguage.Arabic -> when {
            n == 0L -> PluralCategory.Zero
            n == 1L -> PluralCategory.One
            n == 2L -> PluralCategory.Two
            n % HUNDRED in FEW -> PluralCategory.Few
            n % HUNDRED in MANY -> PluralCategory.Many
            else -> PluralCategory.Other
        }
        AppLanguage.English -> if (n == 1L) PluralCategory.One else PluralCategory.Other
    }
}

/** [pluralCategory] for an Int. */
fun pluralCategory(language: AppLanguage, count: Int): PluralCategory = pluralCategory(language, count.toLong())

private const val HUNDRED = 100L
private val FEW = 3L..10L
private val MANY = 11L..99L
