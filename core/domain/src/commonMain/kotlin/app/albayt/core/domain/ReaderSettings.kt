package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The page's side margins in the reader: narrow gives the larger type. */
enum class PageMargins { Narrow, Normal }

/** The reader's page colours: the app's theme, or always light or always dark. */
enum class PageTheme { System, Light, Dark }

/**
 * The reading settings kept on the device (ADR 0023): the margins, the page theme, and whether the reader's bars hide
 * by themselves («أخفِ الأشرطة وحدها», design v10 Q5).
 */
class ReaderSettings(private val preferences: PreferencesRepository) {
    val margins: Flow<PageMargins> = preferences.observe(MARGINS).map { saved ->
        PageMargins.entries.firstOrNull { it.name == saved } ?: PageMargins.Narrow
    }

    val theme: Flow<PageTheme> = preferences.observe(THEME).map { saved ->
        PageTheme.entries.firstOrNull { it.name == saved } ?: PageTheme.System
    }

    /** On until the person turns it off: the top bar leaves a few seconds after the last touch, and on a page turn. */
    val hideBars: Flow<Boolean> = preferences.observe(HIDE_BARS).map { saved -> saved != OFF }

    suspend fun setMargins(margins: PageMargins) = preferences.put(MARGINS, margins.name)

    suspend fun setTheme(theme: PageTheme) = preferences.put(THEME, theme.name)

    /** Only the person's «off» is kept: what was never chosen, or is not a choice, hides. */
    suspend fun setHideBars(hide: Boolean) =
        if (hide) preferences.remove(HIDE_BARS) else preferences.put(HIDE_BARS, OFF)

    private companion object {
        const val MARGINS = "reader.margins"
        const val THEME = "reader.theme"
        const val HIDE_BARS = "reader.hideBars"
        const val OFF = "off"
    }
}
