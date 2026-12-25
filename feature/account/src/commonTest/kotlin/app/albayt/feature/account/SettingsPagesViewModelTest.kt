package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.data.MonthCountStore
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.NoReminders
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pages of الإعدادات over the real settings, kept in memory here: «المظهر», «عرض الآيات وأسماء السور» and
 * «القمر». Each reads its setting from the device, keeps a choice on it, and counts a change of it, as الإعدادات did
 * while it held them on one page.
 */
class SettingsPagesViewModelTest {

    private val preferences = Prefs()
    private val sent = RecordingSink()

    private fun appearance() = AppearanceSettingsViewModel(AppSettings(preferences), Analytics(sent))

    private fun textForm() = TextFormSettingsViewModel(AppSettings(preferences), Analytics(sent))

    private fun moon(reminders: Reminders = NoReminders) =
        MoonSettingsViewModel(MonthCountChoice(MonthCountStore(preferences)), Analytics(sent), reminders)

    // ---- «المظهر»

    @Test
    fun the_look_is_read_from_the_device_and_a_choice_is_kept() = runAppTest {
        val page = appearance()
        assertNull(page.state.value.look, "nothing is shown before it is read")
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.System, 1f), page.state.value.look)

        page.onIntent(AppearanceSettingsIntent.ChooseAppearance(Appearance.Dark))
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(2))
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.Dark, 1.3f), page.state.value.look)

        // Another start of the app finds what was chosen.
        val again = appearance()
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.Dark, 1.3f), again.state.value.look)
    }

    @Test
    fun a_step_outside_the_slider_is_held_to_its_ends() = runAppTest {
        val page = appearance()
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(99))
        testScheduler.runCurrent()
        assertEquals(2f, page.state.value.look?.textScale)
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(-3))
        testScheduler.runCurrent()
        assertEquals(1f, page.state.value.look?.textScale)
    }

    @Test
    fun a_changed_look_is_counted_by_its_name_and_the_choice_as_codes() = runAppTest {
        val page = appearance()
        testScheduler.runCurrent()
        // The look a person starts with is never sent, also when it is chosen again.
        page.onIntent(AppearanceSettingsIntent.ChooseAppearance(Appearance.System))
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(0))
        testScheduler.runCurrent()
        assertTrue(sent.events.isEmpty(), sent.events.toString())

        page.onIntent(AppearanceSettingsIntent.ChooseAppearance(Appearance.Dark))
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(2))
        testScheduler.runCurrent()
        page.onIntent(AppearanceSettingsIntent.ChooseAppearance(Appearance.Light))
        page.onIntent(AppearanceSettingsIntent.ChooseTextStep(5))
        testScheduler.runCurrent()
        assertEquals(
            listOf(
                "setting_change{setting=theme, value=dark}",
                "setting_change{setting=text_size, value=130}",
                "setting_change{setting=theme, value=light}",
                "setting_change{setting=text_size, value=200}",
            ),
            sent.events,
        )
    }

    // ---- «عرض الآيات وأسماء السور»

    @Test
    fun the_form_of_quran_text_is_chosen_and_kept_and_a_change_of_it_is_counted() = runAppTest {
        val page = textForm()
        assertNull(page.state.value.form, "nothing is shown before it is read")
        testScheduler.runCurrent()
        assertEquals(TextForm.Printed, page.state.value.form, "the printed shape, until chosen")
        // The form a person starts with is never sent, also when it is chosen again.
        page.onIntent(TextFormSettingsIntent.Choose(TextForm.Printed))
        testScheduler.runCurrent()
        assertEquals(emptyList(), sent.events)

        listOf(TextForm.Bare, TextForm.Bare, TextForm.Marked, TextForm.Printed).forEach { form ->
            page.onIntent(TextFormSettingsIntent.Choose(form))
            testScheduler.runCurrent()
            assertEquals(form, page.state.value.form)
        }
        assertEquals(TextForm.Printed, AppSettings(preferences).textForm.first(), "kept on the phone")
        assertEquals(
            listOf(
                "setting_change{setting=text_form, value=plain}",
                "setting_change{setting=text_form, value=with_marks}",
                "setting_change{setting=text_form, value=printed}",
            ),
            sent.events,
        )
    }

    // ---- «القمر»

    @Test
    fun the_month_is_counted_the_apps_own_way_until_the_other_is_chosen_and_the_choice_is_kept() = runAppTest {
        val page = moon()
        assertNull(page.state.value.count, "nothing is shown before it is read")
        testScheduler.runCurrent()
        assertEquals(MonthCount.Crescent, page.state.value.count)

        page.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.FullMoon))
        testScheduler.runCurrent()
        assertEquals(MonthCount.FullMoon, page.state.value.count)
        // Another start of the app finds what was chosen.
        val again = moon()
        testScheduler.runCurrent()
        assertEquals(MonthCount.FullMoon, again.state.value.count)

        again.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.Crescent))
        testScheduler.runCurrent()
        assertEquals(MonthCount.Crescent, again.state.value.count)
    }

    @Test
    fun a_changed_count_is_counted_and_one_chosen_again_is_not() = runAppTest {
        val page = moon()
        testScheduler.runCurrent()
        page.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.Crescent))
        testScheduler.runCurrent()
        assertTrue(sent.events.isEmpty(), sent.events.toString())

        page.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.FullMoon))
        testScheduler.runCurrent()
        page.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.FullMoon))
        page.onIntent(MoonSettingsIntent.ChooseMonthCount(MonthCount.Crescent))
        testScheduler.runCurrent()
        assertEquals(
            listOf(
                "setting_change{setting=month_start, value=full_moon}",
                "setting_change{setting=month_start, value=crescent}",
            ),
            sent.events,
        )
    }

    @Test
    fun the_reminders_row_is_there_where_the_app_can_remind_and_opens_the_moons_reminders() = runAppTest {
        assertEquals(false, moon().state.value.reminders, "a build that cannot remind has no row")
        val can = object : Reminders {
            override val supported = true
            override fun replace(channel: ReminderChannel, reminders: List<Reminder>) = Unit
        }
        val page = moon(reminders = can)
        assertEquals(true, page.state.value.reminders)
        page.effects.test {
            page.onIntent(MoonSettingsIntent.OpenReminders)
            assertEquals(SettingsPageEffect.OpenMoonReminders, awaitItem())
        }
    }

    // ---- Each of them

    @Test
    fun back_leaves_each_page() = runAppTest {
        val appearance = appearance()
        appearance.effects.test {
            appearance.onIntent(AppearanceSettingsIntent.Back)
            assertEquals(SettingsPageEffect.Back, awaitItem())
        }
        val form = textForm()
        form.effects.test {
            form.onIntent(TextFormSettingsIntent.Back)
            assertEquals(SettingsPageEffect.Back, awaitItem())
        }
        val moon = moon()
        moon.effects.test {
            moon.onIntent(MoonSettingsIntent.Back)
            assertEquals(SettingsPageEffect.Back, awaitItem())
        }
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
