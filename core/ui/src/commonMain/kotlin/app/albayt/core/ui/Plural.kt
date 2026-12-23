package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.PluralCategory
import app.albayt.core.localization.pluralCategory
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A text with a plural form per [PluralCategory] («عمره يوم»، «عمره يومان»، «عمره ٣ أيام»، «عمره ٢٢ يومًا»…). Compose's
 * `pluralStringResource` follows the device's locale; this follows the app's language, so Arabic plurals are right on
 * any phone (ADR 0014). A language with fewer forms points several categories at one string.
 */
class Plural(
    val zero: StringResource,
    val one: StringResource,
    val two: StringResource,
    val few: StringResource,
    val many: StringResource,
    val other: StringResource,
) {
    fun of(category: PluralCategory): StringResource = when (category) {
        PluralCategory.Zero -> zero
        PluralCategory.One -> one
        PluralCategory.Two -> two
        PluralCategory.Few -> few
        PluralCategory.Many -> many
        PluralCategory.Other -> other
    }
}

/** The form of [plural] for [count] in the app's language, with [args] filled in (the count already formatted). */
@Composable
fun pluralString(plural: Plural, count: Int, vararg args: Any): String =
    stringResource(plural.of(pluralCategory(LocalAppLanguage.current, count)), *args)
