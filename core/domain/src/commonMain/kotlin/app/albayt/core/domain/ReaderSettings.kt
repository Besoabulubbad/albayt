package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The page's side margins in the reader: narrow gives the larger type. */
enum class PageMargins { Narrow, Normal }

/** «لون الصفحة»: the Mushaf page's paper and ink follow the app's look, or are always light or always dark. */
enum class PageTheme { System, Light, Dark }

/**
 * The reading settings kept on the device (ADR 0023; design v10 Q5): the margins, the page's colour, whether the
 * reader's bars hide by themselves («أخفِ الأشرطة وحدها»), whether the screen stays on while the reader is in front
 * («أبقِ الشاشة مضيئة»), and what a tap on an ayah opens («الضغط على آية يفتح»).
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

    /** On until the person turns it off, as Q5 draws it: the phone does not dim or lock over an open page. */
    val keepScreenOn: Flow<Boolean> = preferences.observe(KEEP_SCREEN_ON).map { saved -> saved != OFF }

    /** Off until the person chooses «الدراسة مباشرة»: a tap on an ayah then opens its study, and not its tools. */
    val tapOpensStudy: Flow<Boolean> = preferences.observe(TAP_OPENS).map { saved -> saved == STUDY }

    suspend fun setMargins(margins: PageMargins) = preferences.put(MARGINS, margins.name)

    suspend fun setTheme(theme: PageTheme) = preferences.put(THEME, theme.name)

    /** Only the person's «off» is kept: what was never chosen, or is not a choice, hides. */
    suspend fun setHideBars(hide: Boolean) =
        if (hide) preferences.remove(HIDE_BARS) else preferences.put(HIDE_BARS, OFF)

    /** As for the bars: only the person's «off» is kept. */
    suspend fun setKeepScreenOn(keep: Boolean) =
        if (keep) preferences.remove(KEEP_SCREEN_ON) else preferences.put(KEEP_SCREEN_ON, OFF)

    /** Only the choice of the study is kept: the ayah's tools are what a tap opens by itself. */
    suspend fun setTapOpensStudy(study: Boolean) =
        if (study) preferences.put(TAP_OPENS, STUDY) else preferences.remove(TAP_OPENS)

    private companion object {
        const val MARGINS = "reader.margins"
        const val THEME = "reader.theme"
        const val HIDE_BARS = "reader.hideBars"
        const val KEEP_SCREEN_ON = "reader.keepScreenOn"
        const val TAP_OPENS = "reader.tapOpens"
        const val OFF = "off"
        const val STUDY = "study"
    }
}
