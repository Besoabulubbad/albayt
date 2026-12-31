package app.albayt.core.update

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Looper
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The hand-over to Android's installer (ADR 0010): the checked file goes into one install session for this app,
 * Android's question is shown, and each way the install can end is told apart.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidInstallerTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val sessions = context.packageManager.packageInstaller
    private val folder: File = Files.createTempDirectory("update").toFile().goesWithTheTests()
    private val app = ByteArray(40_000) { (it % 97).toByte() }
    private val release = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt.apk",
        size = app.size.toLong(),
        sha256 = MessageDigest.getInstance("SHA-256").digest(app).joinToString("") { "%02x".format(it) },
        notes = "",
        lowestAllowed = 0,
    )

    /** An installer over a file that was fetched and passed its checks. */
    private suspend fun installer(dispatchers: TestDispatcherProvider, free: Long = Long.MAX_VALUE): AndroidInstaller {
        val file = PhoneAppFile(HttpClient(MockEngine { respond(app) }), folder, { true }, dispatchers)
        file.fetch(release) {}
        assertTrue(file.check(release))
        return AndroidInstaller(context, file, dispatchers, WayBack(context, UpdateNotifications(context))) { free }
    }

    private fun answer(status: Int, question: Intent? = null) {
        val id = sessions.allSessions.single().sessionId
        val intent = Intent()
            .putExtra(PackageInstaller.EXTRA_SESSION_ID, id)
            .putExtra(PackageInstaller.EXTRA_STATUS, status)
            .putExtra(Intent.EXTRA_INTENT, question)
        InstallAnswerReceiver().onReceive(context, intent)
    }

    private suspend fun TestScope.ends(dispatchers: TestDispatcherProvider, status: Int): InstallEnd {
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        answer(status)
        return end.await()
    }

    @Test
    fun a_file_that_cannot_be_handed_over_is_no_room_only_on_a_phone_with_no_room() = runAppTest { dispatchers ->
        listOf(
            app.size - 1L to InstallEnd.NoSpace,
            app.size.toLong() to InstallEnd.NotHandedOver,
        ).forEach { (free, end) ->
            val installer = installer(dispatchers, free)
            // The checked file goes from under the hand-over: it cannot be read, whatever room the phone has.
            folder.listFiles().orEmpty().forEach { it.delete() }
            assertEquals(end, installer.install(release), "with $free free")
        }
    }

    @Test
    fun the_checked_file_goes_into_one_session_for_this_app() = runAppTest { dispatchers ->
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        val session = sessions.allSessions.single()
        assertEquals(context.packageName, session.appPackageName)
        assertFalse(end.isCompleted, "the hand-over waits for Android's answer")
        answer(PackageInstaller.STATUS_FAILURE_ABORTED)
        assertEquals(InstallEnd.Declined, end.await())
    }

    @Test
    fun androids_question_is_shown_to_the_person() = runAppTest { dispatchers ->
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        answer(PackageInstaller.STATUS_PENDING_USER_ACTION, question = Intent(CONFIRM))
        val started = assertNotNull(shadowOf(context).nextStartedActivity)
        assertEquals(CONFIRM, started.action)
        assertFalse(end.isCompleted, "the question is not the answer")
        answer(PackageInstaller.STATUS_FAILURE_ABORTED)
        assertEquals(InstallEnd.Declined, end.await())
    }

    @Test
    fun each_way_an_install_ends_is_told_apart() = runAppTest { dispatchers ->
        val ends = listOf(
            PackageInstaller.STATUS_FAILURE_ABORTED to InstallEnd.Declined,
            PackageInstaller.STATUS_FAILURE_BLOCKED to InstallEnd.Blocked,
            PackageInstaller.STATUS_FAILURE to InstallEnd.Declined,
            PackageInstaller.STATUS_FAILURE_STORAGE to InstallEnd.NoSpace,
            PackageInstaller.STATUS_FAILURE_INVALID to InstallEnd.Refused,
            PackageInstaller.STATUS_FAILURE_CONFLICT to InstallEnd.Refused,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE to InstallEnd.Refused,
        )
        ends.forEach { (status, end) ->
            assertEquals(end, ends(dispatchers, status), "status $status")
            sessions.allSessions.toList().forEach { sessions.abandonSession(it.sessionId) }
        }
    }

    @Test
    fun a_session_android_ends_without_its_answer_still_ends_the_wait() = runAppTest { dispatchers ->
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        val id = sessions.allSessions.single().sessionId
        // Android ends the session, and its answer never reaches the app.
        shadowOf(sessions).setSessionFails(id)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(end.isCompleted, "the answer that says why is given a moment to arrive first")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
        assertEquals(InstallEnd.Declined, end.await(), "nobody is left looking at an install that is over")
    }

    @Test
    fun the_answer_that_says_why_wins_over_the_bare_end_of_the_session() = runAppTest { dispatchers ->
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        val id = sessions.allSessions.single().sessionId
        shadowOf(sessions).setSessionFails(id)
        shadowOf(Looper.getMainLooper()).idle()
        answer(PackageInstaller.STATUS_FAILURE_STORAGE)
        assertEquals(InstallEnd.NoSpace, end.await())
    }

    @Test
    fun a_hand_over_that_is_cancelled_takes_its_session_back() = runAppTest { dispatchers ->
        val installer = installer(dispatchers)
        val end = async { installer.install(release) }
        testScheduler.runCurrent()
        assertEquals(1, sessions.allSessions.size)
        end.cancelAndJoin()
        assertTrue(sessions.allSessions.isEmpty(), "no session is left waiting")
    }

    private companion object {
        const val CONFIRM = "android.content.pm.action.CONFIRM_INSTALL"
    }
}
