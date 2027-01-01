package app.albayt.feature.account

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperDesign
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailyTime
import app.albayt.core.domain.Look
import app.albayt.core.model.MonthCount
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.TextForm
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.platform.WallpaperPlace
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * حسابي and its pages (design v10 A1 as a visitor, A3, A8, the sources): الإعدادات as a short list, the three pages
 * its rows open, the six states of the update's row (U8), and the switch «النسخ المبكرة» under it, off and on.
 * Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val accountSnapshots = listOf(
    // حسابي in a build with no service, which is every published build: as it has been since it was built.
    SnapshotCase("account", fullMatrix = true) { AccountScreen(AccountUiState(AccountWho.Visitor()), {}) },
    // Also on a phone on its side and on a tablet: a page with nothing pinned keeps to its column and scrolls.
    SnapshotCase("settings", fullMatrix = true, screen = SnapshotScreen.Page) {
        SettingsScreen(settings(row(checked = today)), {})
    },
    SnapshotCase("settings_dark_large") {
        SettingsScreen(settings(row(checked = CheckedAt.Unreachable), Look(Appearance.Dark, 1.5f)), {})
    },
    // Each row's line with another choice than the one the app starts with, a reminder of the moon turned on, and
    // the radio with a timer chosen and starting when ذِكر is opened.
    SnapshotCase("settings_other_choices", fullMatrix = true) {
        val chosen = settings(row(checked = today), Look(Appearance.Light, 1.3f)).copy(
            textForm = TextForm.Bare,
            monthCount = MonthCount.FullMoon,
            moonReminders = true,
            radioTimer = SleepTimer.Thirty,
            radioAutoplay = true,
            // The morning's recitation off, and one the person added at ten in the evening.
            dailyTimes = listOf(
                DailyRules.standing.first(),
                DailyRules.standing.last(),
                DailyTime("own1", DailyKind.Own, own = 22 * 60),
            ),
        )
        SettingsScreen(chosen, {})
    },
    // Every recitation of the daily reading turned off.
    SnapshotCase("settings_daily_off") {
        SettingsScreen(settings(row(checked = today)).copy(dailyTimes = emptyList()), {})
    },
    // The radio's row with its timer at an hour, and not starting by itself.
    SnapshotCase("settings_radio_hour") {
        SettingsScreen(settings(row(checked = today)).copy(radioTimer = SleepTimer.Sixty), {})
    },
    // A build that cannot remind (the iPhone app, for now): the moon's row says the count alone.
    SnapshotCase("settings_no_reminders") {
        SettingsScreen(SettingsUiState(Look(), row(checked = today)), {})
    },
    // «المظهر»: the appearance and the text size. At 200% the phone's own text is already as large as text gets
    // here, and the slider says so.
    SnapshotCase("settings_appearance", fullMatrix = true, screen = SnapshotScreen.Page) {
        AppearanceSettingsScreen(AppearanceSettingsUiState(Look()), {})
    },
    SnapshotCase("settings_appearance_dark_large") {
        AppearanceSettingsScreen(AppearanceSettingsUiState(Look(Appearance.Dark, 1.5f)), {})
    },
    SnapshotCase("settings_appearance_before_read") { AppearanceSettingsScreen(AppearanceSettingsUiState(), {}) },
    // «عرض الآيات وأسماء السور» with each of its three choices (ADR 0050); the first is the page as it opens.
    SnapshotCase("settings_text_form", fullMatrix = true, screen = SnapshotScreen.Page) {
        TextFormSettingsScreen(TextFormSettingsUiState(TextForm.Printed), {})
    },
    SnapshotCase("settings_text_form_marked") {
        TextFormSettingsScreen(TextFormSettingsUiState(TextForm.Marked), {})
    },
    SnapshotCase("settings_text_form_bare") { TextFormSettingsScreen(TextFormSettingsUiState(TextForm.Bare), {}) },
    SnapshotCase("settings_text_form_before_read") { TextFormSettingsScreen(TextFormSettingsUiState(), {}) },
    // «الخلفيات» (P1): at one ground with the one that is up marked, all of them, and where the phone has no widgets.
    SnapshotCase("wallpapers_dark", fullMatrix = true, screen = SnapshotScreen.Page) {
        WallpapersScreen(WallpapersUiState(WallpaperGround.Dark, current = doorInTheDark), {})
    },
    SnapshotCase("wallpapers_all") { WallpapersScreen(WallpapersUiState(widgets = false), {}) },
    // One wallpaper (P2) on each ground, alone on the screen, and where the phone lets no app change its wallpaper.
    SnapshotCase("wallpaper_door_dark", fullMatrix = true) { WallpaperScreen(WallpaperUiState(doorInTheDark), {}) },
    SnapshotCase("wallpaper_evening") {
        WallpaperScreen(WallpaperUiState(Wallpaper(WallpaperDesign.Evening, WallpaperGround.Paper)), {})
    },
    SnapshotCase("wallpaper_arcade_lamp_alone") {
        val arcade = Wallpaper(WallpaperDesign.Arcade, WallpaperGround.Lamp)
        WallpaperScreen(WallpaperUiState(arcade, bare = true), {})
    },
    SnapshotCase("wallpaper_to_photos") {
        val morning = Wallpaper(WallpaperDesign.Morning, WallpaperGround.Light)
        WallpaperScreen(WallpaperUiState(morning, sets = false, widgets = false), {})
    },
    // Where it goes (P3), with the widgets to colour and without; then what came of it.
    SnapshotCase("wallpaper_where", fullMatrix = true) {
        WallpaperScreen(WallpaperUiState(doorInTheDark, asking = true, match = true), {}, reducedMotion = true)
    },
    SnapshotCase("wallpaper_where_stars") {
        val stars = Wallpaper(WallpaperDesign.Stars, WallpaperGround.Dark)
        val state = WallpaperUiState(stars, asking = true, place = WallpaperPlace.Both, match = false)
        WallpaperScreen(state, {}, reducedMotion = true)
    },
    SnapshotCase("wallpaper_up") {
        WallpaperScreen(WallpaperUiState(doorInTheDark, said = WallpaperSaid.Up(matched = true)), {})
    },
    SnapshotCase("wallpaper_failed", fullMatrix = true) {
        val failed = WallpaperSaid.Failed(Problem.of(Cause.Unexpected))
        WallpaperScreen(WallpaperUiState(doorInTheDark, said = failed), {})
    },
    SnapshotCase("wallpaper_photos_refused") {
        val refused = WallpaperSaid.Failed(Problem.of(Cause.Permission))
        val state = WallpaperUiState(doorInTheDark, sets = false, widgets = false, said = refused)
        WallpaperScreen(state, {})
    },
    // «القمر»: «بداية الشهر» with each of its two choices, and the way to the moon's reminders.
    SnapshotCase("settings_moon", fullMatrix = true, screen = SnapshotScreen.Page) {
        MoonSettingsScreen(MoonSettingsUiState(MonthCount.Crescent, reminders = true), {})
    },
    SnapshotCase("settings_moon_from_full_moon", fullMatrix = true) {
        MoonSettingsScreen(MoonSettingsUiState(MonthCount.FullMoon, reminders = true), {})
    },
    // A build that cannot remind (the iPhone app, for now) has no «التنبيهات».
    SnapshotCase("settings_moon_no_reminders") { MoonSettingsScreen(MoonSettingsUiState(MonthCount.Crescent), {}) },
    SnapshotCase("settings_moon_before_read") { MoonSettingsScreen(MoonSettingsUiState(reminders = true), {}) },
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
    // The file is here: the row says what becomes of the app after the install, by what the phone's Android does.
    SnapshotCase("settings_ready") { ToInstall(AfterInstall.OpensAgain) },
    // Android 17's, the longest of the five.
    SnapshotCase("settings_ready_opens_or_notice", fullMatrix = true) { ToInstall(AfterInstall.OpensOrNotice) },
    SnapshotCase("settings_ready_notice") { ToInstall(AfterInstall.NoticeOpens) },
    SnapshotCase("settings_ready_closed", fullMatrix = true) { ToInstall(AfterInstall.StaysClosed) },
    // From «ثبّت» until Android's installer is done: the row says so, with the ring where the button was.
    SnapshotCase("settings_installing") { ToInstall(AfterInstall.NoticeOpens, installing = true) },
    SnapshotCase("settings_failed") {
        SettingsScreen(settings(row(UpdateState.Failed(release, required = false, UpdateFailure.NoSpace))), {})
    },
    SnapshotCase("settings_early_versions") {
        SettingsScreen(settings(row(checked = today)).copy(earlyVersions = true), {})
    },
    // «تحديثات البيت» where the phone does not let the app notify: off and silent; turned on all the same, the row
    // says that the phone refuses, with the way to its settings.
    SnapshotCase("settings_notices_off") {
        SettingsScreen(settings(row(checked = today)), {}, phoneNotifies = false)
    },
    SnapshotCase("settings_notices_refused", fullMatrix = true) {
        SettingsScreen(settings(row(checked = today)).copy(updateNotices = true), {}, phoneNotifies = false)
    },
    SnapshotCase("settings_store_copy") { SettingsScreen(settings(UpdateRow(running, selfUpdating = false)), {}) },
    SnapshotCase("about", fullMatrix = true, screen = SnapshotScreen.Page) { AboutScreen(running, {}, {}, {}) },
    // «عن البيت» in a build that has a service: the rules' row joins it, as the board draws A8.
    SnapshotCase("about_with_rules", fullMatrix = true) { AboutScreen(running, {}, {}, {}, onRules = {}) },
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
    // The public privacy page asked for on a phone where nothing opens a page: its row gives the address.
    SnapshotCase("what_we_keep_page_unopened", fullMatrix = true) {
        WhatWeKeepScreen(WhatWeKeepUiState(counts = false, counting = true, pageUnopened = true), {})
    },
    SnapshotCase("sources", fullMatrix = true, screen = SnapshotScreen.Page) { SourcesScreen({}) },
    // A build that holds the voice library (ADR 0058): its line, last.
    SnapshotCase("sources_with_voice", fullMatrix = true) { SourcesScreen({}, voiceLibrary = true) },
) + signedInSnapshots + houseSnapshots + ownerSetsSnapshots + recitingSnapshots + newsSnapshots

private val running = AppVersion(1000, "1.0")
private val release =
    AppRelease(AppVersion(1001, "1.1"), "https://example.org/a.apk", 25_165_824, "a".repeat(64), "", 0)
private val today = CheckedAt.At(LocalTime(9, 41), LocalDate(2026, 12, 23), LocalDate(2026, 12, 23))

private fun row(
    update: UpdateState = UpdateState.UpToDate,
    checking: Boolean = false,
    checked: CheckedAt? = null,
) = UpdateRow(running, selfUpdating = true, update, checking, checked)

/** The update's row once the file is here, on a phone where [after] is what becomes of the app after the install. */
@Composable
private fun ToInstall(after: AfterInstall, installing: Boolean = false) {
    val row = row(UpdateState.Ready(release, required = false)).copy(installing = installing, after = after)
    SettingsScreen(settings(row), {}, reducedMotion = true)
}

/** As on a phone that can remind, with every reminder of the moon off, as they start. */
private fun settings(update: UpdateRow, look: Look = Look()) = SettingsUiState(look, update, moonReminders = false)

private val doorInTheDark = Wallpaper(WallpaperDesign.Door, WallpaperGround.Dark)
