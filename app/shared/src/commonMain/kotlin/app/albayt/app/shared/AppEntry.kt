package app.albayt.app.shared

import app.albayt.core.analytics.Entry
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.SettingsKey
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
    internal class Asked(val path: List<AppNavKey>, val door: Entry, val ownersPath: List<AppNavKey>? = null)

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

    /** Opens [path] over the main page, as reached through [entry]. */
    internal fun open(path: List<AppNavKey>, entry: Entry) {
        asked.value = Asked(path, entry)
    }

    internal fun reached() {
        asked.value = null
    }
}
