package app.qurancommunity.app.shared

import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.navigation.Navigator
import app.qurancommunity.core.navigation.Tab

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
