package app.albayt.core.localization

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

/** The choice among the app's own defaults. */
class KeptLanguage : LanguageChoice {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val now = MutableStateFlow(offeredLanguage(defaults.stringForKey(KEY)))

    private val asking = MutableStateFlow(defaults.stringForKey(KEY) == null)

    override val language: StateFlow<AppLanguage> = now.asStateFlow()
    override val asks: StateFlow<Boolean> = asking.asStateFlow()

    override fun choose(language: AppLanguage) {
        val chosen = offeredLanguage(language.tag)
        defaults.setObject(chosen.tag, KEY)
        speak(chosen)
        now.value = chosen
        asking.value = false
    }

    private companion object {
        const val KEY = "app.language"
    }
}

actual fun speak(language: AppLanguage) {
    if (firstLanguage() != language.tag) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(language.tag), LANGUAGES)
    }
}

actual fun spokenLanguage(): AppLanguage = offeredLanguage(firstLanguage())

private fun firstLanguage(): String? =
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.substringBefore('-')

/** Where iOS keeps an app's own languages. */
private const val LANGUAGES = "AppleLanguages"
