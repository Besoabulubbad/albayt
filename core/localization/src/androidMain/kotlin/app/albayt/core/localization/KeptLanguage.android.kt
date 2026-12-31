package app.albayt.core.localization

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * The choice in a small file of its own, where the phone reads before its first unlock after a restart: the alarm's
 * page is shown then too (ADR 0064). It is read at once, since the app's first word waits for it.
 *
 * [firstUse] says whether the app was put on this phone and never updated since; it is asked only while there is no
 * choice. A phone that had the app before the question came with an update, and is not asked.
 */
class KeptLanguage(context: Context, firstUse: () -> Boolean = { false }) : LanguageChoice {
    private val file = AtomicFile(File(context.createDeviceProtectedStorageContext().filesDir, FILE))
    private val now = MutableStateFlow(read())

    private val asking = MutableStateFlow(!file.baseFile.exists() && firstUse())

    override val language: StateFlow<AppLanguage> = now.asStateFlow()
    override val asks: StateFlow<Boolean> = asking.asStateFlow()

    override fun choose(language: AppLanguage) {
        val chosen = offeredLanguage(language.tag)
        write(chosen)
        speak(chosen)
        now.value = chosen
        asking.value = false
    }

    private fun read(): AppLanguage = offeredLanguage(
        try {
            file.readFully().decodeToString()
        } catch (_: IOException) {
            null // not chosen yet
        },
    )

    private fun write(language: AppLanguage) {
        val out = file.startWrite()
        try {
            out.write(language.tag.encodeToByteArray())
            file.finishWrite(out)
        } catch (e: IOException) {
            file.failWrite(out)
            throw e
        }
    }

    private companion object {
        const val FILE = "language"
    }
}

/** Whether the app came to this phone as it is and was never updated: Android keeps the two times. */
fun Context.neverUpdated(): Boolean =
    packageManager.getPackageInfo(packageName, 0).run { firstInstallTime == lastUpdateTime }

/**
 * What a window of the app changes of the phone's configuration, so that what Android itself draws and places in it (a
 * dialog, a menu of selected text) is in [language] too; null where the phone is in that language already. Nothing
 * else of the configuration is touched: a size of text left at 0 means "as the phone's".
 */
fun Context.speaking(language: AppLanguage): Configuration? {
    if (resources.configuration.locales[0].language == language.tag) return null
    return Configuration().apply {
        fontScale = 0f
        setLocale(Locale.forLanguageTag(language.tag))
    }
}

/**
 * What Android's own words (a notification's, `R.string`) are read from: this context in the app's language, whatever
 * the phone's is. Asked for each time words are read, so that they follow the choice.
 */
fun Context.inAppLanguage(): Context = speaking(spokenLanguage())?.let(::createConfigurationContext) ?: this

/**
 * The language the app was last told to speak. It is held here and not read from the process, since Android gives the
 * process the phone's language again whenever the phone changes, before the app is told.
 */
@Volatile
private var spoken = AppLanguage.Arabic

actual fun speak(language: AppLanguage) {
    spoken = language
    // A phone in this language keeps its own form of it, its country with it.
    if (Locale.getDefault().language != language.tag) LocaleList.setDefault(LocaleList.forLanguageTags(language.tag))
}

actual fun spokenLanguage(): AppLanguage = spoken
