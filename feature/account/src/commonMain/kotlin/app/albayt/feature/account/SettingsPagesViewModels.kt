package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.TextSteps
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.Reminders
import app.albayt.core.ui.ScreenViewModel

/** «المظهر»: the appearance and the text size, read from the device and kept on it. */
class AppearanceSettingsViewModel(private val settings: AppSettings, private val analytics: Analytics) :
    ScreenViewModel<AppearanceSettingsUiState, AppearanceSettingsIntent, SettingsPageEffect>(
        AppearanceSettingsUiState(),
    ) {

    init {
        launch { settings.look.collect { setState { copy(look = it) } } }
    }

    override fun handle(intent: AppearanceSettingsIntent) {
        when (intent) {
            AppearanceSettingsIntent.Back -> sendEffect(SettingsPageEffect.Back)
            is AppearanceSettingsIntent.ChooseAppearance -> {
                val changed = intent.appearance != currentState.look?.appearance
                analytics.counted(Setting.Theme, intent.appearance.code(), changed)
                launch { settings.setAppearance(intent.appearance) }
            }
            is AppearanceSettingsIntent.ChooseTextStep -> {
                val step = intent.index.coerceIn(TextSteps.indices)
                val changed = TextSteps[step] != currentState.look?.textScale
                analytics.counted(Setting.TextSize, TEXT_SIZES[step], changed)
                launch { settings.setTextScale(TextSteps[step]) }
            }
        }
    }
}

/** «عرض الآيات وأسماء السور»: the form of Quran text outside the page, read from the device and kept on it. */
class TextFormSettingsViewModel(private val settings: AppSettings, private val analytics: Analytics) :
    ScreenViewModel<TextFormSettingsUiState, TextFormSettingsIntent, SettingsPageEffect>(TextFormSettingsUiState()) {

    init {
        launch { settings.textForm.collect { setState { copy(form = it) } } }
    }

    override fun handle(intent: TextFormSettingsIntent) {
        when (intent) {
            TextFormSettingsIntent.Back -> sendEffect(SettingsPageEffect.Back)
            is TextFormSettingsIntent.Choose -> {
                analytics.counted(Setting.TextForm, intent.form.code(), changed = intent.form != currentState.form)
                launch { settings.setTextForm(intent.form) }
            }
        }
    }
}

/** «القمر»: how the month is counted, read from the device and kept on it, and the way to the moon's reminders. */
class MoonSettingsViewModel(
    private val month: MonthCountChoice,
    private val analytics: Analytics,
    reminders: Reminders,
) : ScreenViewModel<MoonSettingsUiState, MoonSettingsIntent, SettingsPageEffect>(
    MoonSettingsUiState(reminders = reminders.supported),
) {

    init {
        launch { month.count.collect { setState { copy(count = it) } } }
    }

    override fun handle(intent: MoonSettingsIntent) {
        when (intent) {
            MoonSettingsIntent.Back -> sendEffect(SettingsPageEffect.Back)
            MoonSettingsIntent.OpenReminders -> sendEffect(SettingsPageEffect.OpenMoonReminders)
            is MoonSettingsIntent.ChooseMonthCount -> {
                analytics.counted(Setting.MonthStart, intent.count.code(), changed = intent.count != currentState.count)
                launch { month.choose(intent.count) }
            }
        }
    }
}

/**
 * Which setting was changed and to which of its choices, as codes (tracking plan, Q12). A choice made again is no
 * change, and is not counted.
 */
internal fun Analytics.counted(setting: Setting, value: SettingValue, changed: Boolean) {
    if (changed) log(AnalyticsEvent.SettingChange(setting, value))
}

private fun Appearance.code(): SettingValue = when (this) {
    Appearance.System -> SettingValue.System
    Appearance.Light -> SettingValue.Light
    Appearance.Dark -> SettingValue.Dark
}

private fun TextForm.code(): SettingValue = when (this) {
    TextForm.Printed -> SettingValue.Printed
    TextForm.Marked -> SettingValue.WithMarks
    TextForm.Bare -> SettingValue.Plain
}

private fun MonthCount.code(): SettingValue = when (this) {
    MonthCount.Crescent -> SettingValue.Crescent
    MonthCount.FullMoon -> SettingValue.FullMoon
}

/** The steps of «حجم الخط» as their codes, in the order of [TextSteps]. */
private val TEXT_SIZES = listOf(
    SettingValue.Size100,
    SettingValue.Size115,
    SettingValue.Size130,
    SettingValue.Size150,
    SettingValue.Size175,
    SettingValue.Size200,
)
