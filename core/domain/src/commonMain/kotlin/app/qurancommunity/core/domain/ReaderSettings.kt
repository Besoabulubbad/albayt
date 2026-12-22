package app.qurancommunity.core.domain

import app.qurancommunity.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The page's side margins in the reader: narrow gives the larger type. */
enum class PageMargins { Narrow, Normal }

/** The reader's page colours: the app's theme, or always light or always dark. */
enum class PageTheme { System, Light, Dark }

/**
 * The reading settings kept on the device (ADR 0023): the margins and the page theme.
 */
class ReaderSettings(private val preferences: PreferencesRepository) {
    val margins: Flow<PageMargins> = preferences.observe(MARGINS).map { saved ->
        PageMargins.entries.firstOrNull { it.name == saved } ?: PageMargins.Narrow
    }

    val theme: Flow<PageTheme> = preferences.observe(THEME).map { saved ->
        PageTheme.entries.firstOrNull { it.name == saved } ?: PageTheme.System
    }

    suspend fun setMargins(margins: PageMargins) = preferences.put(MARGINS, margins.name)

    suspend fun setTheme(theme: PageTheme) = preferences.put(THEME, theme.name)

    private companion object {
        const val MARGINS = "reader.margins"
        const val THEME = "reader.theme"
    }
}
