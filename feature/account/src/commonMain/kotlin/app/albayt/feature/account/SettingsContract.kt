package app.albayt.feature.account

import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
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
}

/**
 * What the update's row shows (design v10 U7, U8). A build that does not update itself ([selfUpdating] false: the
 * store build, the iPhone app) shows its version only. [installing] is true from «ثبّت» until Android's installer
 * is done, closed or stopped: the row says so, with a turning ring where the button was.
 */
data class UpdateRow(
    val running: AppVersion,
    val selfUpdating: Boolean,
    val update: UpdateState = UpdateState.UpToDate,
    val checking: Boolean = false,
    val checked: CheckedAt? = null,
    val installing: Boolean = false,
)

/**
 * الإعدادات (design v10 A3), with what is built: the appearance, the text size and the update. [look] is null only
 * until it is read from the device, and [earlyVersions] is read with it: whether the person takes every tried
 * version before it becomes the newest for everyone (ADR 0043). [reminders] says whether this build can remind:
 * where it can, the group «التنبيهات» has the row «القمر», which opens the moon's reminders (H4c). [monthCount]
 * is how the person counts the month: the app's own way, from the crescent, or from the full moon. [textForm] is
 * the form of Quran text outside the Mushaf's page: a verse in a list, and a surah's name (ADR 0050).
 */
data class SettingsUiState(
    val look: Look? = null,
    val update: UpdateRow,
    val earlyVersions: Boolean = false,
    val reminders: Boolean = false,
    val monthCount: MonthCount = MonthCount.Crescent,
    val textForm: TextForm = TextForm.Printed,
) : UiState

sealed interface SettingsIntent : UiIntent {
    data object Back : SettingsIntent
    data class ChooseAppearance(val appearance: Appearance) : SettingsIntent

    /** One of the steps of «حجم الخط», by its place. */
    data class ChooseTextStep(val index: Int) : SettingsIntent
    data object CheckNow : SettingsIntent

    /** The switch «النسخ المبكرة». */
    data class ChooseEarlyVersions(val on: Boolean) : SettingsIntent

    /** «حدّث» and «أعد المحاولة». */
    data object Download : SettingsIntent

    /** «ثبّت». */
    data object Install : SettingsIntent

    /** «بداية الشهر»: from the crescent, or from the full moon. */
    data class ChooseMonthCount(val count: MonthCount) : SettingsIntent

    /** «عرض الآيات وأسماء السور»: the printed shape, text with its marks, or text without them. */
    data class ChooseTextForm(val form: TextForm) : SettingsIntent

    /** The row «القمر» under «التنبيهات». */
    data object OpenMoonReminders : SettingsIntent

    /** The row «ما نحفظه عنك» under «الخصوصية». */
    data object OpenWhatWeKeep : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
    data object Back : SettingsEffect

    /** The app's shell installs: the first time, the sheet before Android's question comes first (U3). */
    data object Install : SettingsEffect

    /** The app's shell fetches the update: the first time, it also asks for leave to notify. */
    data object Download : SettingsEffect

    /** Open the Moon page with its reminders. */
    data object OpenMoonReminders : SettingsEffect

    data object OpenWhatWeKeep : SettingsEffect
}
