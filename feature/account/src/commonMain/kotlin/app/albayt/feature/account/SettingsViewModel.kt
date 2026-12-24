package app.albayt.feature.account

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.common.AppClock
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.TextSteps
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.Reminders
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

class SettingsViewModel(
    private val settings: AppSettings,
    private val updates: AppUpdates,
    private val clock: AppClock,
    private val month: MonthCountChoice,
    private val analytics: Analytics,
    reminders: Reminders,
) : ScreenViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState(update = UpdateRow(updates.running, updates.supported), reminders = reminders.supported),
) {

    init {
        // Read together, so each control is drawn once, where it stands.
        viewModelScope.launch {
            combine(settings.look, settings.earlyVersions, settings.textForm) { look, early, form ->
                Triple(look, early, form)
            }.collect { (look, early, form) ->
                setState { copy(look = look, earlyVersions = early, textForm = form) }
            }
        }
        viewModelScope.launch { month.count.collect { setState { copy(monthCount = it) } } }
        viewModelScope.launch {
            combine(
                updates.state,
                updates.checking,
                updates.lastCheck,
                updates.installing,
            ) { update, checking, last, installing ->
                UpdateRow(updates.running, updates.supported, update, checking, last?.let(::checkedAt), installing)
            }.collect { setState { copy(update = it) } }
        }
    }

    override fun handle(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Back -> sendEffect(SettingsEffect.Back)
            SettingsIntent.OpenMoonReminders -> sendEffect(SettingsEffect.OpenMoonReminders)
            SettingsIntent.OpenWhatWeKeep -> sendEffect(SettingsEffect.OpenWhatWeKeep)
            is SettingsIntent.ChooseMonthCount -> {
                counted(Setting.MonthStart, intent.count.code(), changed = intent.count != currentState.monthCount)
                viewModelScope.launch { month.choose(intent.count) }
            }
            is SettingsIntent.ChooseAppearance -> {
                val changed = intent.appearance != currentState.look?.appearance
                counted(Setting.Theme, intent.appearance.code(), changed)
                viewModelScope.launch { settings.setAppearance(intent.appearance) }
            }
            is SettingsIntent.ChooseTextStep -> {
                val step = intent.index.coerceIn(TextSteps.indices)
                counted(Setting.TextSize, TEXT_SIZES[step], changed = TextSteps[step] != currentState.look?.textScale)
                viewModelScope.launch { settings.setTextScale(TextSteps[step]) }
            }
            is SettingsIntent.ChooseTextForm -> {
                counted(Setting.TextForm, intent.form.code(), changed = intent.form != currentState.textForm)
                viewModelScope.launch { settings.setTextForm(intent.form) }
            }
            SettingsIntent.CheckNow -> viewModelScope.launch { updates.check() }
            is SettingsIntent.ChooseEarlyVersions -> viewModelScope.launch {
                val value = if (intent.on) SettingValue.On else SettingValue.Off
                counted(Setting.EarlyVersions, value, changed = intent.on != currentState.earlyVersions)
                settings.setEarlyVersions(intent.on)
                // Asked at once: turned on, it finds what the earlier place has; turned off, what was heard of
                // only there is taken back.
                updates.check()
            }
            SettingsIntent.Download -> sendEffect(SettingsEffect.Download)
            SettingsIntent.Install -> sendEffect(SettingsEffect.Install)
        }
    }

    /**
     * Which setting was changed and to which of its choices, as codes (tracking plan, Q12). A choice made again is
     * no change, and is not counted.
     */
    private fun counted(setting: Setting, value: SettingValue, changed: Boolean) {
        if (changed) analytics.log(AnalyticsEvent.SettingChange(setting, value))
    }

    private fun checkedAt(last: LastCheck): CheckedAt = if (last.reached) {
        val at = last.at.toLocalDateTime(clock.timeZone)
        CheckedAt.At(at.time, at.date, clock.today())
    } else {
        CheckedAt.Unreachable
    }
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
