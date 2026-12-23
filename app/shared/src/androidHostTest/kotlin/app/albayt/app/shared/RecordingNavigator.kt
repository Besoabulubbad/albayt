package app.albayt.app.shared

import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.Tab

/** Keeps where a screen wanted to go in [opened], for the journeys. */
internal class RecordingNavigator(private val opened: MutableList<AppNavKey>) : Navigator {
    override fun goTo(key: AppNavKey) {
        opened += key
    }

    override fun back() = false
    override fun popTo(key: AppNavKey) = Unit
    override fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean) = Unit
    override fun openTab(tab: Tab) = Unit
    override fun resetTo(path: List<AppNavKey>) = Unit
}
