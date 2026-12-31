package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.TextForm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's own settings (design v10 A3): what a person chose is kept, and what is kept is always a real choice. */
class AppSettingsTest {

    private val preferences = Prefs()
    private val settings = AppSettings(preferences)

    @Test
    fun that_reminders_do_not_arrive_is_said_once_until_it_is_taken_back() = runTest {
        assertEquals(false, settings.silentRemindersSaid.first())
        settings.setSilentRemindersSaid(true)
        assertEquals(true, AppSettings(preferences).silentRemindersSaid.first())
        settings.setSilentRemindersSaid(false)
        assertEquals(false, AppSettings(preferences).silentRemindersSaid.first())
    }

    @Test
    fun before_anything_is_chosen_the_app_follows_the_phone() = runTest {
        assertEquals(Look(Appearance.System, 1f), settings.look.first())
    }

    @Test
    fun a_choice_is_kept_and_read_back() = runTest {
        settings.setAppearance(Appearance.Dark)
        settings.setTextScale(1.5f)
        assertEquals(Look(Appearance.Dark, 1.5f), AppSettings(preferences).look.first())
    }

    @Test
    fun the_text_size_is_always_one_of_its_six_steps() = runTest {
        assertEquals(listOf(1f, 1.15f, 1.3f, 1.5f, 1.75f, 2f), TextSteps)
        // A size between two steps is kept as the nearest one.
        settings.setTextScale(1.2f)
        assertEquals(1.15f, settings.look.first().textScale)
        settings.setTextScale(9f)
        assertEquals(2f, settings.look.first().textScale)
        settings.setTextScale(0.2f)
        assertEquals(1f, settings.look.first().textScale)
    }

    @Test
    fun a_value_that_is_not_a_choice_falls_back_to_the_phones() = runTest {
        preferences.put("app.appearance", "Sepia")
        preferences.put("app.textScale", "large")
        assertEquals(Look(Appearance.System, 1f), settings.look.first())
    }

    @Test
    fun quran_text_outside_the_page_is_printed_until_another_form_is_chosen_and_the_choice_is_kept() = runTest {
        assertEquals(TextForm.Printed, settings.textForm.first())
        assertEquals(TextForm.Printed, settings.look.first().textForm, "the app's look carries it")
        TextForm.entries.forEach { form ->
            settings.setTextForm(form)
            assertEquals(form, AppSettings(preferences).textForm.first())
            assertEquals(Look(textForm = form), AppSettings(preferences).look.first())
        }
        // A value that is no choice, as an older or a newer version might have kept, reads as the default.
        preferences.put("app.textForm", "Plain")
        assertEquals(TextForm.Printed, settings.textForm.first())
    }

    @Test
    fun early_versions_are_off_until_chosen_and_the_choice_is_kept() = runTest {
        assertEquals(false, settings.earlyVersions.first())
        settings.setEarlyVersions(true)
        assertEquals(true, AppSettings(preferences).earlyVersions.first())
        settings.setEarlyVersions(false)
        assertEquals(false, AppSettings(preferences).earlyVersions.first())
    }

    @Test
    fun the_leave_to_notify_of_updates_is_asked_for_once_and_that_is_kept() = runTest {
        assertEquals(false, settings.updateLeaveAsked.first())
        settings.setUpdateLeaveAsked()
        assertEquals(true, AppSettings(preferences).updateLeaveAsked.first())
    }

    @Test
    fun whether_to_be_told_of_updates_is_nobodys_choice_until_the_person_makes_it_and_then_it_is_kept() = runTest {
        assertEquals(null, settings.updateNotices.first(), "never chosen: the app follows the phone's own leave")
        settings.setUpdateNotices(false)
        assertEquals(false, AppSettings(preferences).updateNotices.first())
        settings.setUpdateNotices(true)
        assertEquals(true, AppSettings(preferences).updateNotices.first())
    }

    @Test
    fun the_leave_to_notify_of_the_account_is_asked_for_once_of_its_own_and_that_is_kept() = runTest {
        settings.setUpdateLeaveAsked()
        assertEquals(false, settings.accountLeaveAsked.first(), "asked for the update is not asked for the account")
        settings.setAccountLeaveAsked()
        assertEquals(true, AppSettings(preferences).accountLeaveAsked.first())
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }
}
