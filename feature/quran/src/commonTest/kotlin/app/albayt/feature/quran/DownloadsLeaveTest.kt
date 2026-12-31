package app.albayt.feature.quran

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.platform.NotificationPermission
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Before the phone's own question at the first download, a sheet says why; it comes once, and only if needed. */
class DownloadsLeaveTest {

    private val settings = AppSettings(Prefs())
    private val phone = Phone()

    @Test
    fun the_first_download_brings_the_sheet_and_only_its_yes_brings_the_phones_question() = runTest {
        val leave = DownloadsLeave(settings, phone, this)
        leave.started()
        testScheduler.advanceUntilIdle()
        assertTrue(leave.asking)
        assertEquals(0, phone.asked, "the phone is not asked before the sheet is answered")
        leave.allow()
        assertFalse(leave.asking)
        assertEquals(1, phone.asked)
    }

    @Test
    fun after_not_now_no_later_download_asks_again() = runTest {
        val leave = DownloadsLeave(settings, phone, this)
        leave.started()
        testScheduler.advanceUntilIdle()
        leave.later()
        assertFalse(leave.asking)
        leave.started()
        testScheduler.advanceUntilIdle()
        assertFalse(leave.asking)
        val nextStart = DownloadsLeave(settings, phone, this)
        nextStart.started()
        testScheduler.advanceUntilIdle()
        assertFalse(nextStart.asking, "nor after the app was closed")
        assertEquals(0, phone.asked)
    }

    @Test
    fun a_phone_that_already_allows_it_is_asked_nothing() = runTest {
        phone.allowed = true
        val leave = DownloadsLeave(settings, phone, this)
        leave.started()
        testScheduler.advanceUntilIdle()
        assertFalse(leave.asking)
        phone.allowed = false
        leave.started()
        testScheduler.advanceUntilIdle()
        assertTrue(leave.asking, "the one asking was not spent while there was nothing to ask")
    }

    private class Phone : NotificationPermission {
        override var allowed = false
        var asked = 0

        override fun request(orSettings: Boolean) {
            asked++
        }
    }

    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }

        override suspend fun remove(key: String) {
            values.value -= key
        }
    }
}
