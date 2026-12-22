package app.qurancommunity.core.audio.download

import android.app.Notification
import android.app.NotificationManager
import app.qurancommunity.core.audio.SurahNames
import app.qurancommunity.core.model.RecitationDownloads
import app.qurancommunity.core.testing.runAppTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the phone says about a download: where it is, and how it ended. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadNotificationsTest {

    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifications = DownloadNotifications(context, SurahNames { "البقرة" })

    @Test
    fun it_shows_the_surah_how_far_it_is_and_how_many_wait() = runAppTest {
        val start = RecitationDownloads(queue = listOf(2, 3, 4), fraction = 0.6f, running = true)
        val downloads = MutableStateFlow(start)
        val shown = mutableListOf<Notification>()
        val following = launch { notifications.follow(downloads) { shown += it } }
        advanceTimeBy(SECOND)
        assertEquals("تنزيل سورة البقرة", shown.last().title)
        assertEquals("٦٠٪ ، في الانتظار ٢", shown.last().text)
        assertEquals("أوقف التنزيل", shown.last().actions.single().title)

        downloads.value = start.copy(queue = listOf(4), fraction = 0.9f)
        advanceTimeBy(SECOND)
        assertEquals("٩٠٪", shown.last().text, "nothing waits after the last")
        following.cancel()
    }

    @Test
    fun each_ending_says_what_happened() {
        assertEquals("اكتمل التنزيل", ending(RecitationOutcome.Done, present = setOf(2)))
        assertEquals(null, ending(RecitationOutcome.Stopped, present = setOf(2)), "the reader knows")
        assertEquals("توقّف التنزيل", ending(RecitationOutcome.NoConnection))
        assertEquals("توقّف التنزيل", ending(RecitationOutcome.NoSpace))
        assertEquals("لم يكتمل التنزيل", ending(RecitationOutcome.Done, present = setOf(2), failed = setOf(3)))
        assertEquals(null, ending(RecitationOutcome.Done), "nothing was fetched")
    }

    /** The title of what is said at the end, or null when nothing is. */
    private fun ending(
        outcome: RecitationOutcome,
        present: Set<Int> = emptySet(),
        failed: Set<Int> = emptySet(),
    ): String? {
        manager.cancelAll()
        val after = RecitationDownloads(present = present.associateWith { 1L }, failed = failed)
        notifications.ended(outcome, before = RecitationDownloads(queue = listOf(2, 3)), after = after)
        return shadowOf(manager).allNotifications.singleOrNull()?.title
    }

    private val Notification.title get() = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    private val Notification.text get() = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    private companion object {
        const val SECOND = 1_001L
    }
}
