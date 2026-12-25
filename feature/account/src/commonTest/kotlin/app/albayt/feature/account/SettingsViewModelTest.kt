package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppClock
import app.albayt.core.data.MonthCountStore
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.NoAppUpdates
import app.albayt.core.platform.NoReminders
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** الإعدادات over the real settings (kept in memory here) and an updater the test moves by hand. */
class SettingsViewModelTest {

    private val running = AppVersion(1000, "0.1.0")
    private val release = AppRelease(AppVersion(1001, "0.1.1"), "https://example.org/a.apk", 10, "a".repeat(64), "", 0)
    private val preferences = Prefs()
    private val sent = RecordingSink()
    private val updates = HandUpdater(running)

    // 06:41 in UTC is 09:41 in Amman.
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.parse("2026-12-23T06:41:00Z")
    }

    private fun viewModel(updates: AppUpdates = this.updates, reminders: Reminders = NoReminders) =
        SettingsViewModel(
            AppSettings(preferences),
            updates,
            clock,
            MonthCountChoice(MonthCountStore(preferences)),
            Analytics(sent),
            reminders,
        )

    @Test
    fun the_form_of_quran_text_is_chosen_and_kept_and_a_change_of_it_is_counted() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(TextForm.Printed, viewModel.state.value.textForm, "the printed shape, until chosen")
        // The form a person starts with is never sent, also when it is chosen again.
        viewModel.onIntent(SettingsIntent.ChooseTextForm(TextForm.Printed))
        testScheduler.runCurrent()
        assertEquals(emptyList(), sent.events)

        listOf(TextForm.Bare, TextForm.Bare, TextForm.Marked, TextForm.Printed).forEach { form ->
            viewModel.onIntent(SettingsIntent.ChooseTextForm(form))
            testScheduler.runCurrent()
            assertEquals(form, viewModel.state.value.textForm)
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

    @Test
    fun a_changed_setting_is_counted_by_its_name_and_the_choice_as_codes() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        viewModel.onIntent(SettingsIntent.ChooseAppearance(Appearance.Dark))
        viewModel.onIntent(SettingsIntent.ChooseTextStep(2))
        viewModel.onIntent(SettingsIntent.ChooseMonthCount(MonthCount.FullMoon))
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        assertEquals(
            listOf(
                "setting_change{setting=theme, value=dark}",
                "setting_change{setting=text_size, value=130}",
                "setting_change{setting=month_start, value=full_moon}",
                "setting_change{setting=early_versions, value=on}",
            ),
            sent.events,
        )
    }

    @Test
    fun a_choice_made_again_is_not_counted_as_a_change() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        viewModel.onIntent(SettingsIntent.ChooseAppearance(Appearance.System))
        viewModel.onIntent(SettingsIntent.ChooseTextStep(0))
        viewModel.onIntent(SettingsIntent.ChooseMonthCount(MonthCount.Crescent))
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(false))
        testScheduler.runCurrent()
        assertTrue(sent.events.isEmpty(), sent.events.toString())
    }

    @Test
    fun the_row_of_what_we_keep_opens_its_page() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenWhatWeKeep)
            assertEquals(SettingsEffect.OpenWhatWeKeep, awaitItem())
        }
    }

    @Test
    fun the_month_is_counted_the_apps_own_way_until_the_other_is_chosen_and_the_choice_is_kept() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(MonthCount.Crescent, viewModel.state.value.monthCount)

        viewModel.onIntent(SettingsIntent.ChooseMonthCount(MonthCount.FullMoon))
        testScheduler.runCurrent()
        assertEquals(MonthCount.FullMoon, viewModel.state.value.monthCount)
        // Another start of the app finds what was chosen.
        val again = viewModel()
        testScheduler.runCurrent()
        assertEquals(MonthCount.FullMoon, again.state.value.monthCount)

        again.onIntent(SettingsIntent.ChooseMonthCount(MonthCount.Crescent))
        testScheduler.runCurrent()
        assertEquals(MonthCount.Crescent, again.state.value.monthCount)
    }

    @Test
    fun the_moons_row_is_there_where_the_app_can_remind_and_opens_its_reminders() = runAppTest {
        assertEquals(false, viewModel().state.value.reminders, "a build that cannot remind has no row")
        val can = object : Reminders {
            override val supported = true
            override fun replace(channel: ReminderChannel, reminders: List<Reminder>) = Unit
        }
        val viewModel = viewModel(reminders = can)
        assertEquals(true, viewModel.state.value.reminders)
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenMoonReminders)
            assertEquals(SettingsEffect.OpenMoonReminders, awaitItem())
        }
    }

    @Test
    fun the_look_is_read_from_the_device_and_a_choice_is_kept() = runAppTest {
        val viewModel = viewModel()
        assertNull(viewModel.state.value.look, "nothing is shown before it is read")
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.System, 1f), viewModel.state.value.look)

        viewModel.onIntent(SettingsIntent.ChooseAppearance(Appearance.Dark))
        viewModel.onIntent(SettingsIntent.ChooseTextStep(2))
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.Dark, 1.3f), viewModel.state.value.look)

        // Another start of the app finds what was chosen.
        val again = viewModel()
        testScheduler.runCurrent()
        assertEquals(Look(Appearance.Dark, 1.3f), again.state.value.look)
    }

    @Test
    fun a_step_outside_the_slider_is_held_to_its_ends() = runAppTest {
        val viewModel = viewModel()
        viewModel.onIntent(SettingsIntent.ChooseTextStep(99))
        testScheduler.runCurrent()
        assertEquals(2f, viewModel.state.value.look?.textScale)
        viewModel.onIntent(SettingsIntent.ChooseTextStep(-3))
        testScheduler.runCurrent()
        assertEquals(1f, viewModel.state.value.look?.textScale)
    }

    @Test
    fun the_updates_row_follows_the_update_through_its_states() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(UpdateRow(running, selfUpdating = true), viewModel.state.value.update)

        viewModel.onIntent(SettingsIntent.CheckNow)
        testScheduler.runCurrent()
        assertEquals(1, updates.checks)

        updates.checking.value = true
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.update.checking)

        updates.checking.value = false
        updates.lastCheck.value = LastCheck(clock.now(), reached = true)
        testScheduler.runCurrent()
        val today = LocalDate(2026, 12, 23)
        assertEquals(CheckedAt.At(LocalTime(9, 41), today, today), viewModel.state.value.update.checked)

        updates.lastCheck.value = LastCheck(clock.now(), reached = false)
        testScheduler.runCurrent()
        assertEquals(CheckedAt.Unreachable, viewModel.state.value.update.checked)

        updates.state.value = UpdateState.Available(release, required = false)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Available(release, required = false), viewModel.state.value.update.update)
    }

    @Test
    fun early_versions_are_off_until_chosen_and_each_change_asks_at_once() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.earlyVersions)

        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.earlyVersions)
        assertEquals(1, updates.checks, "turned on, it asks the earlier place at once")

        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(false))
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.earlyVersions)
        assertEquals(2, updates.checks, "turned off, what was heard of only there is taken back at once")

        // Another start of the app finds what was chosen.
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        val again = viewModel()
        assertNull(again.state.value.look, "the switch is drawn once, with the rest")
        testScheduler.runCurrent()
        assertEquals(true, again.state.value.earlyVersions)
    }

    @Test
    fun fetching_and_installing_are_the_shells_to_do_and_back_leaves() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.Download)
            assertEquals(SettingsEffect.Download, awaitItem())
            viewModel.onIntent(SettingsIntent.Install)
            assertEquals(SettingsEffect.Install, awaitItem())
            viewModel.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem())
        }
        assertEquals(0, updates.downloads, "the first time, the shell also asks for leave to notify")
        assertEquals(0, updates.installs, "the first time, the sheet before Android's question comes first")
    }

    @Test
    fun the_row_says_it_is_installing_for_as_long_as_androids_installer_has_the_update() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.update.installing)
        updates.installing.value = true
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.update.installing)
        // The person closes Android's question: «ثبّت» is back.
        updates.installing.value = false
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.update.installing)
    }

    @Test
    fun a_copy_that_its_store_updates_shows_its_version_only() = runAppTest {
        val viewModel = viewModel(NoAppUpdates(running))
        testScheduler.runCurrent()
        assertEquals(UpdateRow(running, selfUpdating = false), viewModel.state.value.update)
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

    private class HandUpdater(override val running: AppVersion) : AppUpdates {
        override val supported = true
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        override val checking = MutableStateFlow(false)
        override val installing = MutableStateFlow(false)
        override val lastCheck = MutableStateFlow<LastCheck?>(null)
        var checks = 0
        var downloads = 0
        var installs = 0

        override suspend fun check(): CheckOutcome {
            checks++
            return CheckOutcome.UpToDate
        }

        override fun download() {
            downloads++
        }

        override fun install(): InstallStart {
            installs++
            return InstallStart.Started
        }

        override fun openInstallPermission() = Unit
        override val installAsked = MutableStateFlow(false)
        override fun installTaken() = Unit
    }
}
