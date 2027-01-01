package app.albayt.feature.account

import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailyTime
import app.albayt.core.domain.Look
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.MonthCount
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** When the app last asked for a newer version, in the phone's own time. */
sealed interface CheckedAt {
    /** It asked at [time], today or on [day]. */
    data class At(val time: LocalTime, val day: LocalDate, val today: LocalDate) : CheckedAt

    /** It asked, and the place could not be reached. */
    data object Unreachable : CheckedAt

    /** It asked, and the place answered with no version: the phone's connection is not at fault. */
    data object Unwell : CheckedAt
}

/**
 * What the update's row shows (design v10 U7, U8). A build that does not update itself ([selfUpdating] false: the
 * store build, the iPhone app) shows its version only. [installing] is true from «ثبّت» until Android's installer
 * is done, closed or stopped: the row says so, with a turning ring where the button was. [after] is what becomes of
 * the app once it is installed: the row says it as soon as the file is here, since Android's own question covers the
 * row the moment «ثبّت» is pressed.
 */
data class UpdateRow(
    val running: AppVersion,
    val selfUpdating: Boolean,
    val update: UpdateState = UpdateState.UpToDate,
    val checking: Boolean = false,
    val checked: CheckedAt? = null,
    val installing: Boolean = false,
    val after: AfterInstall = AfterInstall.StaysClosed,
)

/**
 * الإعدادات (design v10 A3; owner, 26 December 2026): the rows that open each place's settings, and the update.
 *
 * - [look] is null only until it is read from the device, and everything a row's line says is read with it: the
 *   appearance and the text size, [textForm] (the form of Quran text outside the Mushaf's page, ADR 0050),
 *   [monthCount] (how the person counts the month) and [moonReminders].
 * - [moonReminders] is whether the moon reminds of anything: one of its three reminders, or a notable moment's bell.
 *   It is null in a build that cannot remind, whose row then says the count alone.
 * - [radioTimer] and [radioAutoplay] are the radio's own choices, «مؤقت النوم» and «شغّلها عند فتح ذِكر», as its
 *   settings keep them (design v10 R3). They are changed there, in the radio's sheet, and only said here.
 * - [dailyTimes] are the daily reading's recitations that are on (ADR 0062), which the row «تلاوة اليوم» names; they
 *   are changed on «أوقات التلاوة», which the row opens.
 * - [earlyVersions] is whether the person takes every tried version before it becomes the newest for everyone
 *   (ADR 0043).
 * - [updateNotices] is what the person chose on «تحديثات البيت» (the answers, round 4, point 6): to be told of a new
 *   version and of an update that is done, or not; null until they choose, and the switch then follows the phone's
 *   own leave. Whether the phone lets the app notify is not the page's to keep: the screen is handed it.
 * - [signedIn] is whether a person is signed in on this phone: the row «ما نحفظه عنك» then says the board's line,
 *   which names what an account keeps.
 * - [blocked] is how many people the signed-in person blocked, on the row «المحجوبون» (A3); null, and no row, for
 *   everyone else.
 * - [language] is the language of the app's own pages (ADR 0014), chosen here.
 * - [house] is the row on top of the page (O1), for the two who have one; null for everyone else, so in every
 *   published build.
 */
data class SettingsUiState(
    val look: Look? = null,
    val update: UpdateRow,
    val language: AppLanguage = AppLanguage.Arabic,
    val earlyVersions: Boolean = false,
    val updateNotices: Boolean? = null,
    val moonReminders: Boolean? = null,
    val monthCount: MonthCount = MonthCount.Crescent,
    val textForm: TextForm = TextForm.Printed,
    val radioTimer: SleepTimer = SleepTimer.Off,
    val radioAutoplay: Boolean = false,
    val dailyTimes: List<DailyTime> = DailyRules.standing,
    val signedIn: Boolean = false,
    val blocked: Int? = null,
    val house: HouseWay? = null,
    /**
     * How many requests to become a reciter wait for an answer, for a person who answers them and has no owner's
     * page to find them on (a «مشرف أول»): the row «طلبات التلاوة» stands under the row on top. Null: no such row.
     */
    val requests: Int? = null,
    /**
     * The row «أخبار حسابك» and what its line says: whether this phone is told of its person's account (ADR 0054).
     * Null: no such row, for a visitor and in a build whose service tells no phone.
     */
    val news: NewsLine? = null,
) : UiState

/** What the line of «أخبار حسابك» says. */
enum class NewsLine {
    /** The phone is told. */
    On,

    /** The person turned it off on this phone. */
    Off,

    /** The phone does not let the app notify. */
    PhoneRefuses,

    /** Wanted and allowed, and the service could not be given this phone when it was last tried. */
    Failed,
}

/**
 * The row on top of الإعدادات (design v10 O1): "only owners and «مشرف أول» see it". What it says and where it leads
 * follow what the seam says the person's role holds of the owner's page (docs/specs/realtime.md, `House`).
 */
enum class HouseWay {
    /** An owner: «إدارة البيت», which opens the owner's page (O2). */
    Owner,

    /** A «مشرف أول», who never sees that page: «الأدوار», which opens the search (O3b). */
    Roles,
}

sealed interface SettingsIntent : UiIntent {
    data object Back : SettingsIntent

    /** The row on top, «إدارة البيت» or «الأدوار» (O1). */
    data object OpenHouse : SettingsIntent

    /** «طلبات التلاوة», for a «مشرف أول». */
    data object OpenRequests : SettingsIntent

    /** «اللغة»: the language of the app's pages. */
    data class ChooseLanguage(val language: AppLanguage) : SettingsIntent

    /** The row «المظهر». */
    data object OpenAppearance : SettingsIntent

    /** The row «عرض الآيات وأسماء السور». */
    data object OpenTextForm : SettingsIntent
    data object OpenWallpapers : SettingsIntent

    /** The row «القمر». */
    data object OpenMoon : SettingsIntent

    /** The row «الإذاعة». */
    data object OpenRadio : SettingsIntent

    /** The row «تلاوة اليوم»: «أوقات التلاوة». */
    data object OpenDaily : SettingsIntent

    /** The row «أخبار حسابك». */
    data object OpenNews : SettingsIntent

    /** The row «ما نحفظه عنك» under «الخصوصية». */
    data object OpenWhatWeKeep : SettingsIntent

    /** The row «المحجوبون» under it. */
    data object OpenBlocked : SettingsIntent
    data object CheckNow : SettingsIntent

    /** The switch «النسخ المبكرة». */
    data class ChooseEarlyVersions(val on: Boolean) : SettingsIntent

    /**
     * The switch «تحديثات البيت». [phoneAllows] is whether the phone lets the app notify as it is pressed: turned on
     * without that leave, the choice waits for the sheet that asks before the phone does.
     */
    data class ChooseUpdateNotices(val on: Boolean, val phoneAllows: Boolean) : SettingsIntent

    /** «اسمح» on that sheet: the choice is kept, and the phone's own question follows. */
    data object AllowUpdateNotices : SettingsIntent

    /** «افتح الإعدادات», where the phone refuses what the person turned on. */
    data object OpenNotifySettings : SettingsIntent

    /** «حدّث» and «أعد المحاولة». */
    data object Download : SettingsIntent

    /** «ثبّت». */
    data object Install : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
    data object Back : SettingsEffect

    /** The app's shell installs: the first time, the sheet before Android's question comes first (U3). */
    data object Install : SettingsEffect

    /** The app's shell fetches the update: the first time, it also asks for leave to notify. */
    data object Download : SettingsEffect

    /** The sheet that asks before the phone asks for the leave to notify (X1, with the update's words). */
    data object AskNotifyLeave : SettingsEffect

    /** The phone's own question about notifications, or its settings where it asks no more. */
    data object OpenNotifySettings : SettingsEffect

    /** Open the page a row leads to. */
    data class Open(val key: AppNavKey) : SettingsEffect
}
