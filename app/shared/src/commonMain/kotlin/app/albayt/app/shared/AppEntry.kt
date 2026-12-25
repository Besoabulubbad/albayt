package app.albayt.app.shared

import app.albayt.core.analytics.Entry
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.QuranHubKey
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
    /** A page asked for from outside: the [path] to it over the main page, and the [door] it was asked through. */
    internal class Asked(val path: List<AppNavKey>, val door: Entry)

    private val asked = MutableStateFlow<Asked?>(null)

    internal val ask: StateFlow<Asked?> = asked.asStateFlow()

    /** The tap on the downloads' notification. */
    fun openDownloads() = open(listOf(QuranHubKey, DownloadsKey), Entry.Notification)

    /**
     * Opens [path] over the main page, as reached through [entry]. The app's journey tests reach a page this way
     * while nothing on a screen opens it yet: ذِكر, until the main page's row opens.
     */
    internal fun open(path: List<AppNavKey>, entry: Entry) {
        asked.value = Asked(path, entry)
    }

    internal fun reached() {
        asked.value = null
    }
}
