package app.albayt.feature.account

import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * حسابي and its pages (design v10 A1 as a visitor, A3, A8, the sources), the six states of the update's row (U8),
 * and the switch «النسخ المبكرة» under it, off and on. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val accountSnapshots = listOf(
    SnapshotCase("account", fullMatrix = true) { AccountScreen({}, {}, {}) },
    // Also on a phone on its side and on a tablet: a page with nothing pinned keeps to its column and scrolls.
    SnapshotCase("settings", fullMatrix = true, screen = SnapshotScreen.Page) {
        SettingsScreen(settings(row(checked = today)), {})
    },
    SnapshotCase("settings_dark_large") {
        SettingsScreen(settings(row(checked = CheckedAt.Unreachable), Look(Appearance.Dark, 1.5f)), {})
    },
    // «بداية الشهر» with the count from the full moon chosen.
    SnapshotCase("settings_month_from_full_moon", fullMatrix = true) {
        SettingsScreen(settings(row(checked = today)).copy(monthCount = MonthCount.FullMoon), {})
    },
    // A build that cannot remind (the iPhone app, for now) has no «التنبيهات».
    // «عرض الآيات وأسماء السور» with each of its other two choices (ADR 0050); the first is the page as it opens.
    SnapshotCase("settings_form_marked", fullMatrix = true) {
        SettingsScreen(settings(row(checked = today)).copy(textForm = TextForm.Marked), {})
    },
    SnapshotCase("settings_form_bare", fullMatrix = true) {
        SettingsScreen(settings(row(checked = today)).copy(textForm = TextForm.Bare), {})
    },
    SnapshotCase("settings_no_reminders") { SettingsScreen(SettingsUiState(Look(), row(checked = today)), {}) },
    SnapshotCase("settings_before_read") { SettingsScreen(SettingsUiState(update = row()), {}) },
    SnapshotCase("settings_checking") { SettingsScreen(settings(row(checking = true)), {}, reducedMotion = true) },
    SnapshotCase("settings_available") {
        SettingsScreen(settings(row(UpdateState.Available(release, required = false))), {})
    },
    // A found version says what it brings, in a row of its own under the update's.
    SnapshotCase("settings_available_brings", fullMatrix = true) {
        val brings = release.copy(notes = "نعدّ ما يُستخدم في البيت بأعداد مجهولة لنحسّنه ، وتوقفه متى شئت")
        SettingsScreen(settings(row(UpdateState.Available(brings, required = false))), {})
    },
    SnapshotCase("settings_downloading") {
        SettingsScreen(settings(row(UpdateState.Downloading(release, required = false, fraction = 0.4f))), {})
    },
    SnapshotCase("settings_ready") { SettingsScreen(settings(row(UpdateState.Ready(release, required = false))), {}) },
    // From «ثبّت» until Android's installer is done: the row says so, with the ring where the button was.
    SnapshotCase("settings_installing") {
        val installing = row(UpdateState.Ready(release, required = false)).copy(installing = true)
        SettingsScreen(settings(installing), {}, reducedMotion = true)
    },
    SnapshotCase("settings_failed") {
        SettingsScreen(settings(row(UpdateState.Failed(release, required = false, UpdateFailure.NoSpace))), {})
    },
    SnapshotCase("settings_early_versions") {
        SettingsScreen(settings(row(checked = today)).copy(earlyVersions = true), {})
    },
    SnapshotCase("settings_store_copy") { SettingsScreen(settings(UpdateRow(running, selfUpdating = false)), {}) },
    SnapshotCase("about", fullMatrix = true) { AboutScreen(running, {}, {}, {}) },
    // «ما نحفظه عنك» (A9) with what exists today: the switch on, as it starts, and off.
    SnapshotCase("what_we_keep", fullMatrix = true) { WhatWeKeepScreen(WhatWeKeepUiState(counts = true, true), {}) },
    // In the app that updates itself: it is told at once of a new version, and says what that needs.
    SnapshotCase("what_we_keep_told", fullMatrix = true) {
        WhatWeKeepScreen(WhatWeKeepUiState(counts = true, counting = true, told = true), {})
    },
    SnapshotCase("what_we_keep_off") { WhatWeKeepScreen(WhatWeKeepUiState(counts = true, false), {}) },
    // Before the switch is read, and in a build that counts nothing: the page says nothing of counting.
    SnapshotCase("what_we_keep_before_read") { WhatWeKeepScreen(WhatWeKeepUiState(counts = true), {}) },
    SnapshotCase("what_we_keep_nothing_counted") { WhatWeKeepScreen(WhatWeKeepUiState(counts = false, true), {}) },
    SnapshotCase("sources", fullMatrix = true) { SourcesScreen({}) },
)

private val running = AppVersion(1000, "1.0")
private val release =
    AppRelease(AppVersion(1001, "1.1"), "https://example.org/a.apk", 25_165_824, "a".repeat(64), "", 0)
private val today = CheckedAt.At(LocalTime(9, 41), LocalDate(2026, 12, 23), LocalDate(2026, 12, 23))

private fun row(
    update: UpdateState = UpdateState.UpToDate,
    checking: Boolean = false,
    checked: CheckedAt? = null,
) = UpdateRow(running, selfUpdating = true, update, checking, checked)

/** As on a phone that can remind: the group «التنبيهات» is there. */
private fun settings(update: UpdateRow, look: Look = Look()) = SettingsUiState(look, update, reminders = true)
