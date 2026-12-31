package app.albayt.core.localization

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection

/**
 * The app's UI languages (ADR 0014). Arabic is the app's main language; English is offered beside it, and a person is
 * asked at the first use. Direction, digits and resources follow the language, never a hard-coded value.
 * Quran text is always Arabic and right to left, whatever the UI language.
 */
enum class AppLanguage(val tag: String, val direction: LayoutDirection) {
    Arabic("ar", LayoutDirection.Rtl),
    English("en", LayoutDirection.Ltr),
    ;

    companion object {
        /** The languages a person can choose, the main one first. */
        val offered: List<AppLanguage> = listOf(Arabic, English)
    }
}

/** The current UI language. Provided at the root of the app; Arabic until the person chooses. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.Arabic }
