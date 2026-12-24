package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.TestDispatcherProvider
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * After the app replaced itself, the new version says that the update is done: on some phones the app stays closed
 * (found on the owner's phone, 23 December 2026).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdatedReceiverTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val notifications = UpdateNotifications(context)
    private val replaced = Intent(Intent.ACTION_MY_PACKAGE_REPLACED)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    @After
    fun forget() {
        UpdateParts.current = null
    }

    private fun anAppThatUpdatesItself() {
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, TestDispatcherProvider())
    }

    @Test
    fun the_new_version_says_that_the_update_is_done() {
        anAppThatUpdatesItself()
        UpdatedReceiver().onReceive(context, replaced)
        val notification = shown.allNotifications.single()
        assertEquals("اكتمل تحديث البيت", notification.title())
        assertEquals("الإصدار ٠٫١٫٠ ، اضغط لتفتح البيت.", notification.text())
    }

    @Test
    fun it_takes_the_place_of_the_notification_that_said_the_file_was_ready() {
        anAppThatUpdatesItself()
        notifications.show(UpdateState.Ready(testRelease(), required = false))
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
    }

    @Test
    fun a_build_that_asks_nowhere_for_updates_says_nothing_when_it_is_installed_over() {
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals(0, shown.size())
    }

    @Test
    fun another_message_is_not_taken_for_it() {
        anAppThatUpdatesItself()
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(0, shown.size())
    }

    @Test
    fun nothing_is_said_while_the_app_is_on_screen() {
        anAppThatUpdatesItself()
        notifications.appInFront()
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals(0, shown.size())
    }
}
