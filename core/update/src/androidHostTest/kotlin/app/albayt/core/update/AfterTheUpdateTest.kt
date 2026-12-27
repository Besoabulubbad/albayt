package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.testing.runAppTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/**
 * The new version finds by itself that it was just updated (docs/specs/screens/shell.md, "After the install"). On the
 * owner's phone, with Android 17, going to 0.20.0 on 27 December 2026, the system stopped the app a second time as it
 * replaced it: the screen it had just opened again went, and so did its word to the new version. The process started
 * all the same, with no screen, and nothing told it anything; he was left before a closed app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AfterTheUpdateTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private var notifications = UpdateNotifications(context)
    private val replaced = Intent(Intent.ACTION_MY_PACKAGE_REPLACED)

    /** What the phone says of the app's install: it was replaced now, a day after it was first installed. */
    @Before
    fun justReplaced() {
        context.launchesScreen()
        val mine = shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName)
        mine.lastUpdateTime = System.currentTimeMillis()
        mine.firstInstallTime = mine.lastUpdateTime - A_DAY
        context.installedByItself()
    }

    @After
    fun forget() {
        UpdateParts.current = null
    }

    /** A new process of the app: it remembers nothing of the one before. */
    private fun starts(dispatchers: DispatcherProvider, android: Int = 37) {
        notifications = UpdateNotifications(context)
        val parts = UpdateParts(HandUpdater(), notifications, dispatchers)
        UpdateParts.current = parts
        AfterTheUpdate(parts, WayBack(context, notifications, android)).atStart()
    }

    private fun channels() = shown.allNotifications.map { it.channelId }

    @Test
    fun a_process_that_nobody_told_finds_that_it_was_updated_and_says_so() = runAppTest { dispatchers ->
        starts(dispatchers)
        testScheduler.advanceTimeBy(0.9.seconds)
        assertEquals(0, shown.size(), "Android is given a moment to say it, and to bring the screen")
        testScheduler.advanceTimeBy(0.2.seconds)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
        assertEquals(listOf("updates-done"), channels(), "over the screen: it closed under their hand")
        // And Android's clearing, should it come after, does not leave them with nothing.
        context.getSystemService(NotificationManager::class.java).cancelAll()
        testScheduler.advanceTimeBy(4.seconds)
        assertEquals(listOf("updates-done"), channels())
    }

    @Test
    fun nothing_is_said_when_the_screen_came_back() = runAppTest { dispatchers ->
        starts(dispatchers)
        notifications.appInFront()
        testScheduler.advanceTimeBy(20.seconds)
        notifications.appLeft()
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun a_screen_that_is_on_its_way_is_waited_for() = runAppTest { dispatchers ->
        context.hasScreens(1)
        starts(dispatchers)
        testScheduler.advanceTimeBy(3.seconds)
        assertEquals(0, shown.size())
        notifications.appInFront()
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun an_ordinary_start_says_nothing() = runAppTest { dispatchers ->
        val mine = shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName)
        mine.lastUpdateTime = System.currentTimeMillis() - A_DAY / 2
        starts(dispatchers)
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun a_developers_install_is_left_to_androids_word() = runAppTest { dispatchers ->
        shadowOf(context.packageManager).setInstallSourceInfo(context.packageName, "com.android.shell", null)
        starts(dispatchers)
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun told_and_found_it_is_said_once_whichever_comes_first() = runAppTest { dispatchers ->
        val manager = context.getSystemService(NotificationManager::class.java)
        for (android in listOf(36, 37)) {
            // Android's word comes at once, as it does when nothing goes wrong.
            starts(dispatchers, android)
            UpdatedReceiver(android).onReceive(context, replaced)
            testScheduler.advanceTimeBy(1.1.seconds)
            assertEquals(listOf("updates-done"), channels(), "Android $android")
            // The person swipes it away once the second look at it is over: nothing brings it back.
            testScheduler.advanceTimeBy(5.seconds)
            manager.cancelAll()
            testScheduler.advanceTimeBy(20.seconds)
            assertEquals(0, shown.size(), "Android $android")

            // It comes late, after the app has seen to it by itself.
            starts(dispatchers, android)
            testScheduler.advanceTimeBy(6.seconds)
            assertEquals(listOf("updates-done"), channels(), "Android $android")
            manager.cancelAll()
            UpdatedReceiver(android).onReceive(context, replaced)
            testScheduler.advanceTimeBy(20.seconds)
            assertEquals(0, shown.size(), "Android $android")
        }
    }

    private companion object {
        const val A_DAY = 86_400_000L
    }
}
