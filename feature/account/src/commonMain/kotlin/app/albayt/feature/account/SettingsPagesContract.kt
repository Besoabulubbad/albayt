package app.albayt.feature.account

import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

// The pages of الإعدادات (owner, 26 December 2026): each holds the settings of one place, and opens from الإعدادات
// and from that place.

/** «المظهر»: the appearance and the text size. [look] is null only until it is read from the device. */
data class AppearanceSettingsUiState(val look: Look? = null) : UiState

sealed interface AppearanceSettingsIntent : UiIntent {
    data object Back : AppearanceSettingsIntent
    data class ChooseAppearance(val appearance: Appearance) : AppearanceSettingsIntent

    /** One of the steps of «حجم الخط», by its place. */
    data class ChooseTextStep(val index: Int) : AppearanceSettingsIntent
}

/**
 * «عرض الآيات وأسماء السور»: the form of Quran text outside the Mushaf's page (ADR 0050). [form] is null only until
 * it is read from the device.
 */
data class TextFormSettingsUiState(val form: TextForm? = null) : UiState

sealed interface TextFormSettingsIntent : UiIntent {
    data object Back : TextFormSettingsIntent

    /** The printed shape, text with its marks, or text without them. */
    data class Choose(val form: TextForm) : TextFormSettingsIntent
}

/**
 * «القمر»: how the month is counted, and the way to the moon's reminders. [count] is null only until it is read from
 * the device. [reminders] says whether this build can remind: where it can, the group «التنبيهات» has the row
 * «القمر», which opens the moon's reminders (H4c).
 */
data class MoonSettingsUiState(val count: MonthCount? = null, val reminders: Boolean = false) : UiState

sealed interface MoonSettingsIntent : UiIntent {
    data object Back : MoonSettingsIntent

    /** «بداية الشهر»: from the crescent, or from the full moon. */
    data class ChooseMonthCount(val count: MonthCount) : MoonSettingsIntent

    /** The row «القمر» under «التنبيهات». */
    data object OpenReminders : MoonSettingsIntent
}

/** What a page of الإعدادات asks of the app's history. */
sealed interface SettingsPageEffect : UiEffect {
    data object Back : SettingsPageEffect

    /** Open the Moon page with its reminders. */
    data object OpenMoonReminders : SettingsPageEffect
}
