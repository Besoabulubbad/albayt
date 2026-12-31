package app.albayt

import android.app.Activity
import android.content.Context
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.localization.speak
import app.albayt.core.localization.speaking

internal val Context.appLanguage: LanguageChoice get() = (applicationContext as AlbaytApplication).language

/**
 * Puts this window in the app's language, whatever the phone's is: called as it is attached to [base], the one moment
 * Android lets a window's configuration be set apart from the phone's.
 */
internal fun Activity.inAppLanguage(base: Context) {
    val language = base.appLanguage.language.value
    speak(language)
    base.speaking(language)?.let(::applyOverrideConfiguration)
}
