package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.platform.AppVersion
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * «أخبار حسابك» (ADR 0054; no frame of the design draws it): its page in each of its states, and its row in
 * الإعدادات with each of its lines. Light and dark at 100, 130 and 200 %, also at 320 dp, for the states a person
 * meets most.
 */
internal val newsSnapshots = listOf(
    // The page, as it is on a phone that is told: also on a phone on its side and on a tablet.
    SnapshotCase("settings_news", fullMatrix = true, screen = SnapshotScreen.Page) { AccountNewsScreen(told, {}) },
    // For one who answers the requests to recite, who is told of those too.
    SnapshotCase("settings_news_answers") { AccountNewsScreen(told.copy(answers = true), {}) },
    SnapshotCase("settings_news_off", fullMatrix = true) { AccountNewsScreen(told.copy(wanted = false), {}) },
    // The phone does not let the app notify: said over everything, with «اسمح».
    SnapshotCase("settings_news_phone_refuses", fullMatrix = true) {
        AccountNewsScreen(told.copy(allowed = false), {})
    },
    SnapshotCase("settings_news_working") { AccountNewsScreen(told.copy(working = true), {}, reducedMotion = true) },
    // A choice the service could not be told: turning off with no connection, and turning on with a service that
    // does not answer, a second time in a row.
    SnapshotCase("settings_news_off_offline", fullMatrix = true) {
        AccountNewsScreen(told.copy(failed = Problem.of(Cause.Offline), failedOn = false), {})
    },
    SnapshotCase("settings_news_on_service_again") {
        val failed = Problem.of(Cause.Service, again = true)
        AccountNewsScreen(told.copy(wanted = false, failed = failed, failedOn = true), {})
    },
    SnapshotCase("settings_news_closed") { AccountNewsScreen(AccountNewsUiState(), {}) },
    // The row, the last of the places' rows, with each of its four lines.
    SnapshotCase("settings_with_news", fullMatrix = true, screen = SnapshotScreen.Page) {
        SettingsScreen(settings(NewsLine.On), {})
    },
    SnapshotCase("settings_with_news_off") { SettingsScreen(settings(NewsLine.Off), {}) },
    SnapshotCase("settings_with_news_phone_refuses") { SettingsScreen(settings(NewsLine.PhoneRefuses), {}) },
    SnapshotCase("settings_with_news_failed") { SettingsScreen(settings(NewsLine.Failed), {}) },
    SnapshotCase("settings_with_news_dark_large") {
        SettingsScreen(settings(NewsLine.On).copy(look = Look(Appearance.Dark, 1.5f)), {})
    },
)

private val told = AccountNewsUiState(closed = false, wanted = true, allowed = true)

/** الإعدادات of a signed-in member whose phone can be told of their account. */
private fun settings(news: NewsLine) = SettingsUiState(
    look = Look(),
    update = UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true),
    moonReminders = false,
    signedIn = true,
    news = news,
)
