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
        val opens = (26..28).toList()
        val closed = (29..36).toList()
        // Android 17 opens it again, and now and then takes that back: the person is told of both.
        assertEquals(
            mapOf(
                AfterInstall.OpensAgain to opens,
                AfterInstall.NoticeOpens to closed,
                AfterInstall.OpensOrNotice to listOf(37),
            ),
            after(),
        )
        // Without that leave there is no notice, and the person is told so before it closes.
        shown.setNotificationsEnabled(false)
        assertEquals(
            mapOf(
                AfterInstall.OpensAgain to opens,
                AfterInstall.StaysClosed to closed,
                AfterInstall.OpensOrStays to listOf(37),
            ),
            after(),
        )
    }

    @Test
    fun a_screen_is_on_its_way_only_when_android_has_a_task_with_a_screen_in_it() {
        context.hasScreens(null)
        assertFalse(on(37).screenComes(), "no task of the app")
        // What is left of one in the recent apps, with nothing running in it.
        context.hasScreens(0)
        assertFalse(on(37).screenComes())
        context.hasScreens(1)
        assertTrue(on(37).screenComes())
    }

    @Test
    fun the_app_has_just_updated_itself_only_for_a_moment_after_its_own_install() {
        val installed = 1_798_382_659_250
        fun after(moment: Long) = WayBack(context, notifications, 37) { installed + moment }.justUpdatedItself()
        val mine = shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName)
        mine.firstInstallTime = installed - 86_400_000
        mine.lastUpdateTime = installed
        assertFalse(after(1_000), "an install by hand, from a file")
        context.installedByItself()
        assertTrue(after(0))
        assertTrue(after(29_000))
        assertFalse(after(31_000), "an ordinary start, a while later")
        assertFalse(after(-1_000), "a clock that was set back says nothing")
        // The app's first install is no update, whoever made it.
        mine.firstInstallTime = installed
        assertFalse(after(1_000))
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
        for (android in LOWEST..LATEST) {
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
