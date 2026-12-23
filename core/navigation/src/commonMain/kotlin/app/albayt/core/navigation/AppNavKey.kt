package app.albayt.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Every place in the app that is built (design v10; docs/specs/screens.md). A key joins this list with its screen.
 * Keys carry only primitives (a page, a verse key as "surah:ayah"), so they survive process death and work as links
 * from a notification, a widget or a shortcut. Every key must be registered in [appNavSerializersModule] (a Konsist
 * test checks it).
 */
sealed interface AppNavKey : NavKey

/** The main page (H1): the bottom of the app's one history. */
@Serializable data object HomeKey : AppNavKey

/** The Moon page (H4). */
@Serializable data object MoonKey : AppNavKey

/** حسابي (A1), also for a visitor. */
@Serializable data object AccountKey : AppNavKey

/** الإعدادات (A3), with the update's row (U7). */
@Serializable data object SettingsKey : AppNavKey

/** «عن البيت» (A8). */
@Serializable data object AboutKey : AppNavKey

/** «مصادر النص والصوت», from «عن البيت». */
@Serializable data object SourcesKey : AppNavKey

/** قُرآن: the index (Q1). */
@Serializable data object QuranHubKey : AppNavKey

/** The Mushaf at [page], or at [verseKey], lit on arrival. */
@Serializable data class MushafKey(val page: Int? = null, val verseKey: String? = null) : AppNavKey

/** Search in the Quran (Q6), opened with [query] when one is given. */
@Serializable data class MushafSearchKey(val query: String? = null) : AppNavKey

/** «التنزيلات» (Q10): the recitation and the Mushaf's pages on the device. */
@Serializable data object DownloadsKey : AppNavKey
