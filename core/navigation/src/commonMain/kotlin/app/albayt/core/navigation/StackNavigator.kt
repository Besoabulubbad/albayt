package app.albayt.core.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * The app's one history (design v10, brief §4): no tabs. The main page is at the bottom, every place opens on top of
 * the one before it, and Back always walks out the way you came in. Features see it as a [Navigator]; `app:shared`
 * creates the stack with `rememberNavBackStack`, so it survives process death.
 *
 * [onLeft] is told each time another place comes on screen, in the same moment and whichever way it came: the shell
 * puts the keyboard away then, so that no page leaves it to the next.
 */
class StackNavigator(private val stack: NavBackStack<NavKey>, private val onLeft: () -> Unit = {}) : Navigator {

    init {
        require(stack.firstOrNull() == HomeKey) { "The main page is the bottom of the history" }
    }

    /** The place on screen. */
    val top: AppNavKey get() = stack.last() as AppNavKey

    override fun goTo(key: AppNavKey) = moving {
        // Opening the place that is already on screen (a second tap before the first lands) opens it once.
        if (stack.last() != key) stack.add(key)
    }

    /** One step back; at the main page it is the platform's (the app closes). */
    override fun back(): Boolean {
        if (stack.size <= 1) return false
        moving { stack.removeAt(stack.lastIndex) }
        return true
    }

    override fun popTo(key: AppNavKey) = moving {
        while (stack.size > 1 && stack.last() != key) stack.removeAt(stack.lastIndex)
    }

    override fun returnTo(key: AppNavKey) {
        if (key in stack) popTo(key) else goTo(key)
    }

    override fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean) = moving {
        while (stack.size > 1 && (stack.last() as? AppNavKey)?.let(replaces) == true) stack.removeAt(stack.lastIndex)
        stack.add(key)
    }

    /** A notification, a widget or a shortcut: the main page, then [path], so Back from the target walks home. */
    override fun resetTo(path: List<AppNavKey>) = moving {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        path.filter { it != HomeKey }.forEach { stack.add(it) }
    }

    /** Does [move], and tells the shell if it brought another place on screen. */
    private inline fun moving(move: () -> Unit) {
        val left = stack.last()
        move()
        if (stack.last() != left) onLeft()
    }
}
