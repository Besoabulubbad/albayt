package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import app.albayt.core.platform.AfterInstall
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What a person is told of the app before Android closes it for its update, on every Android the app runs on, and
 * what of it the app does itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WayBackTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val shown = shadowOf(manager)
    private val notifications = UpdateNotifications(context)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    private fun on(android: Int) = WayBack(context, notifications, android)

    private fun after(): Map<AfterInstall, List<Int>> = (LOWEST..LATEST).groupBy { on(it).after() }

    @Test
    fun what_becomes_of_the_app_follows_the_phones_android_and_its_leave_to_notify() {
        val opens = (26..28) + 37
        val closed = (29..36).toList()
        assertEquals(mapOf(AfterInstall.OpensAgain to opens, AfterInstall.NoticeOpens to closed), after())
        // Without that leave there is no notice, and the person is told so before it closes.
        shown.setNotificationsEnabled(false)
        assertEquals(mapOf(AfterInstall.OpensAgain to opens, AfterInstall.StaysClosed to closed), after())
    }

    @Test
    fun either_of_the_two_channels_turned_off_is_no_notice() {
        notifications.done(HandUpdater().running, over = false)
        notifications.done(HandUpdater().running, over = true)
        listOf("updates", "updates-done").forEach { id ->
            val channel = manager.getNotificationChannel(id)
            val before = channel.importance
            channel.importance = NotificationManager.IMPORTANCE_NONE
            assertEquals(AfterInstall.StaysClosed, on(36).after(), id)
            channel.importance = before
            assertEquals(AfterInstall.NoticeOpens, on(36).after(), id)
        }
    }

    @Test
    fun the_app_opens_its_own_screen_only_where_android_lets_it() {
        (LOWEST..LATEST).forEach { android ->
            on(android).openItself()
            val opened = shadowOf(context).nextStartedActivity
            if (android <= 28) {
                assertEquals(ComponentName(context, Screen::class.java), opened?.component, "Android $android")
            } else {
                assertNull(opened, "Android $android would stop it")
            }
        }
    }

    @Test
    fun an_install_is_the_apps_own_only_when_android_says_that_this_app_installed_it() {
        val packages = shadowOf(context.packageManager)
        assertFalse(on(36).updatedItself(), "installed by hand, from a file")
        packages.setInstallSourceInfo(context.packageName, "com.android.shell", "com.android.shell")
        assertFalse(on(36).updatedItself())
        packages.setInstallSourceInfo(context.packageName, context.packageName, context.packageName)
        assertTrue(on(36).updatedItself())
    }

    private companion object {
        /** The lowest Android the app runs on, and the one it is built for. */
        const val LOWEST = 26
        const val LATEST = 37
    }
}
