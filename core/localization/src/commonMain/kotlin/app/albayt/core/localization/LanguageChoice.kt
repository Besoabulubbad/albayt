package app.albayt.core.localization

import kotlinx.coroutines.flow.StateFlow

/**
 * The language of the app's own words, as one choice for the whole app (ADR 0014): its pages, its notifications, its
 * widgets and the alarm's page. Kept on this phone, and read before anything is drawn or said, so the app never
 * begins in one language and turns to another.
 *
 * Until the person chooses it is Arabic, whatever the phone's own language is.
 */
interface LanguageChoice {
    val language: StateFlow<AppLanguage>

    /**
     * Whether the person has still to be asked: at the app's first use on this phone, until they answer (the owner,
     * 31 December 2026). Whoever had the app before it asked is not asked: they stay in Arabic, and may choose
     * another in الإعدادات.
     */
    val asks: StateFlow<Boolean>

    /** Only a language that is offered can be chosen ([AppLanguage.offered]). */
    fun choose(language: AppLanguage)
}

/**
 * Has every word that is asked for from now on come in [language], on a page or outside one. The words' library finds
 * its language where the platform keeps this process's own, which is the phone's until the app says otherwise. So a
 * phone in English would be given English words in an Arabic page the day the first of them is written.
 */
expect fun speak(language: AppLanguage)

/** The language words come in now, for what is said outside a page: a notification, a widget. */
expect fun spokenLanguage(): AppLanguage

/** The language [tag] names, if it is offered; Arabic otherwise. */
internal fun offeredLanguage(tag: String?): AppLanguage =
    AppLanguage.offered.firstOrNull { it.tag == tag } ?: AppLanguage.Arabic
