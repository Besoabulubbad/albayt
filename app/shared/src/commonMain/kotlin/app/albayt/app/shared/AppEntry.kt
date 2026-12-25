package app.albayt.app.shared

import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.QuranHubKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Where the app was asked to open from outside (a notification's tap), until the shell has gone there. The path is
 * opened over the main page, so back makes sense (`Navigator.resetTo`).
 */
object AppEntry {
    private val asked = MutableStateFlow<List<AppNavKey>?>(null)

    internal val path: StateFlow<List<AppNavKey>?> = asked.asStateFlow()

    fun openDownloads() = open(listOf(QuranHubKey, DownloadsKey))

    /**
     * Opens [path] over the main page. The app's journey tests reach a page this way while nothing on a screen opens
     * it yet: ذِكر, until the main page's row opens.
     */
    internal fun open(path: List<AppNavKey>) {
        asked.value = path
    }

    internal fun reached() {
        asked.value = null
    }
}
