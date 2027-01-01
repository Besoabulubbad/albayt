package app.albayt.app.shared

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.withResumed
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.Entry
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.analytics.ShortcutCode
import app.albayt.core.analytics.WidgetCode
import app.albayt.core.analytics.WidgetLink
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.IndexDoor
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.WallpapersKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Where the app was asked to open from outside, until the shell has gone there: today a notification's tap. The
 * path is opened over the main page, so back makes sense (`Navigator.resetTo`).
 *
 * Every ask says the door it came through, and the page it opens is counted as reached through that door (tracking
 * plan, Q2). None is assumed: a widget, a shortcut or a link that opens a page this way names itself, so it is
 * never counted as a notification.
 */
object AppEntry {
    /**
     * A page asked for from outside: the [path] to it over the main page, and the [door] it was asked through.
     * [ownersPath] is the way there for a person who has the owner's page, where it is another.
     */
    internal class Asked(
        val path: List<AppNavKey>,
        val door: Entry,
        val ownersPath: List<AppNavKey>? = null,
        /** What is counted beside the page, for a door that has a count of its own (`shortcut_open`, `widget_open`). */
        val count: AnalyticsEvent? = null,
        /** The radio joins the present as its page opens, asked by this control. */
        val plays: RadioFrom? = null,
    )

    private val asked = MutableStateFlow<Asked?>(null)

    internal val ask: StateFlow<Asked?> = asked.asStateFlow()

    /** The tap on the downloads' notification. */
    fun openDownloads() = open(listOf(QuranHubKey, DownloadsKey), Entry.Notification)

    /** The tap on a notice that a role was given: حسابي, where the role is seen. */
    fun openAccount() = open(listOf(AccountKey), Entry.Notification)

    /** The tap on a notice of the person's own request to recite: its page, over حسابي, where its row is. */
    fun openRecitingRequest() = open(listOf(AccountKey, RecitingRequestKey), Entry.Notification)

    /**
     * The tap on a notice of a request to answer: «طلبات التلاوة», over the pages its row is reached through. That
     * is الإعدادات for a «مشرف أول», and «إدارة البيت» for an owner (docs/specs/screens/account.md, "The row of those
     * who answer"); which of the two the person is, the shell reads from the seam as it opens the page.
     */
    fun openRequestsToAnswer() {
        val settings = listOf(AccountKey, SettingsKey)
        asked.value = Asked(settings + HouseRequestsKey, Entry.Notification, settings + HouseKey + HouseRequestsKey)
    }

    /** The tap on a notice of a live the person asked to be reminded of: ذِكر, where that live stands. */
    fun openDhikr() = open(listOf(DhikrKey), Entry.Notification)

    /** A press on one of the shortcuts of the app's icon (docs/specs/screens/outside.md, G4). */
    fun openShortcut(place: OutsidePlace) {
        val radio = place == OutsidePlace.Radio
        asked.value = Asked(
            place.path(SearchDoor.Shortcut),
            Entry.Shortcut,
            count = place.shortcut()?.let(AnalyticsEvent::ShortcutOpen),
            plays = RadioFrom.Shortcut.takeIf { radio },
        )
    }

    /** A press on a door of one of the widgets of the home screen (docs/specs/screens/outside.md, G1 and G2). */
    fun openWidget(door: WidgetDoor) {
        asked.value = Asked(door.path(), Entry.Widget, count = door.count())
    }

    /** Opens [path] over the main page, as reached through [entry]. */
    internal fun open(path: List<AppNavKey>, entry: Entry) {
        asked.value = Asked(path, entry)
    }

    internal fun reached() {
        asked.value = null
    }
}

/**
 * [open]s what was asked for, once, in the [window] that is in front: one that is not there waits, and answers nothing
 * if it closes first. A shortcut is opened in a new window while the one before it, of the same process, is still
 * closing: that one took the ask, and the new one opened the main page (found on the emulator, 31 December 2026).
 */
internal suspend fun AppEntry.Asked.answeredIn(window: LifecycleOwner, open: (AppEntry.Asked) -> Unit) {
    window.withResumed {
        // Another window may have answered while this one waited.
        if (AppEntry.ask.value === this) {
            open(this)
            AppEntry.reached()
        }
    }
}

/** A place of the app that a shortcut leads to. Each opens over the pages it is reached through inside the app. */
enum class OutsidePlace { Search, Index, Radio, Daily }

private fun OutsidePlace.path(door: SearchDoor): List<AppNavKey> = when (this) {
    OutsidePlace.Search -> listOf(QuranHubKey, MushafSearchKey(from = door))
    OutsidePlace.Index -> listOf(QuranHubKey)
    OutsidePlace.Radio -> listOf(DhikrKey, RadioKey)
    OutsidePlace.Daily -> listOf(DhikrKey, DailyReadingKey)
}

/** The shortcut as it is counted. «تلاوة اليوم» has no code in the tracking plan, and is not counted. */
private fun OutsidePlace.shortcut(): ShortcutCode? = when (this) {
    OutsidePlace.Search -> ShortcutCode.Search
    OutsidePlace.Index -> ShortcutCode.Index
    OutsidePlace.Radio -> ShortcutCode.Radio
    OutsidePlace.Daily -> null
}

/** What a press on a widget opens, over the pages it is reached through inside the app. */
sealed interface WidgetDoor {
    /** The search with its keyboard up, or with one of the last searches ([again]) written in it. */
    data class Search(val again: String? = null) : WidgetDoor
    data object Index : WidgetDoor
    data object Juz : WidgetDoor
    data object Shelf : WidgetDoor
    data class Surah(val number: Int) : WidgetDoor

    /** «تلاوة اليوم»: the Mushaf at the [page] the reading goes on from, or its own page before the beginning. */
    data class Daily(val page: Int? = null) : WidgetDoor
    data object Radio : WidgetDoor
    data object Moon : WidgetDoor

    /** The wallpapers on [ground], from a widget's settings; all of them where it is null. */
    data class Wallpapers(val ground: WallpaperGround?) : WidgetDoor
}

private fun WidgetDoor.path(): List<AppNavKey> = when (this) {
    is WidgetDoor.Search -> listOf(QuranHubKey, MushafSearchKey(again, SearchDoor.Widget))
    WidgetDoor.Index -> listOf(QuranHubKey)
    WidgetDoor.Juz -> listOf(QuranHubTabKey(IndexDoor.Juz))
    WidgetDoor.Shelf -> listOf(QuranHubTabKey(IndexDoor.Shelf))
    is WidgetDoor.Surah -> listOf(QuranHubKey, MushafKey(verseKey = "$number:1"))
    is WidgetDoor.Daily ->
        listOfNotNull(DhikrKey, DailyReadingKey, page?.let { MushafKey(page = it, daily = true) })
    WidgetDoor.Radio -> listOf(DhikrKey, RadioKey)
    WidgetDoor.Moon -> listOf(MoonKey)
    is WidgetDoor.Wallpapers -> listOf(AccountKey, SettingsKey, WallpapersKey(ground?.name))
}

/**
 * The press as it is counted (`widget_open`): which door, never which surah and never what was searched for. The
 * tracking plan has no value for the radio's page nor for the daily reading. The radio's opening is counted as every
 * page's is, through the widget; the reading's is not counted at all.
 */
private fun WidgetDoor.count(): AnalyticsEvent? = when (this) {
    is WidgetDoor.Search -> AnalyticsEvent.WidgetOpen(WidgetCode.Quran, WidgetLink.Search)
    WidgetDoor.Index -> AnalyticsEvent.WidgetOpen(WidgetCode.Quran, WidgetLink.Index)
    WidgetDoor.Juz -> AnalyticsEvent.WidgetOpen(WidgetCode.Quran, WidgetLink.Juz)
    WidgetDoor.Shelf -> AnalyticsEvent.WidgetOpen(WidgetCode.Quran, WidgetLink.Shelf)
    is WidgetDoor.Surah -> AnalyticsEvent.WidgetOpen(WidgetCode.Quran, WidgetLink.Surah)
    is WidgetDoor.Daily, WidgetDoor.Radio, is WidgetDoor.Wallpapers -> null
    WidgetDoor.Moon -> AnalyticsEvent.WidgetOpen(WidgetCode.Moon, WidgetLink.Moon)
}
