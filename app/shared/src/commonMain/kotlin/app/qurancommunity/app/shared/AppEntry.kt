package app.qurancommunity.app.shared

import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.navigation.DownloadsKey
import app.qurancommunity.core.navigation.QuranHubKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Where the app was asked to open from outside (a notification's tap), until the shell has gone there. The path is
 * walked from its tab's root, so back makes sense (`Navigator.resetTo`).
 */
object AppEntry {
    private val asked = MutableStateFlow<List<AppNavKey>?>(null)

    internal val path: StateFlow<List<AppNavKey>?> = asked.asStateFlow()

    fun openDownloads() {
        asked.value = listOf(QuranHubKey, DownloadsKey)
    }

    internal fun reached() {
        asked.value = null
    }
}
