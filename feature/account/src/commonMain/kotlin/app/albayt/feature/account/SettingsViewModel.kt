package app.albayt.feature.account

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppClock
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.TextSteps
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
    reminders: Reminders,
) : ScreenViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState(update = UpdateRow(updates.running, updates.supported), reminders = reminders.supported),
) {

    init {
        // Read together, so the switch is drawn once, where it stands.
        viewModelScope.launch {
            combine(settings.look, settings.earlyVersions) { look, early -> look to early }
                .collect { (look, early) -> setState { copy(look = look, earlyVersions = early) } }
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
            is SettingsIntent.ChooseMonthCount -> viewModelScope.launch { month.choose(intent.count) }
            is SettingsIntent.ChooseAppearance -> viewModelScope.launch { settings.setAppearance(intent.appearance) }
            is SettingsIntent.ChooseTextStep ->
                viewModelScope.launch { settings.setTextScale(TextSteps[intent.index.coerceIn(TextSteps.indices)]) }
            SettingsIntent.CheckNow -> viewModelScope.launch { updates.check() }
            is SettingsIntent.ChooseEarlyVersions -> viewModelScope.launch {
                settings.setEarlyVersions(intent.on)
                // Asked at once: turned on, it finds what the earlier place has; turned off, what was heard of
                // only there is taken back.
                updates.check()
            }
            SettingsIntent.Download -> sendEffect(SettingsEffect.Download)
            SettingsIntent.Install -> sendEffect(SettingsEffect.Install)
        }
    }

    private fun checkedAt(last: LastCheck): CheckedAt = if (last.reached) {
        val at = last.at.toLocalDateTime(clock.timeZone)
        CheckedAt.At(at.time, at.date, clock.today())
    } else {
        CheckedAt.Unreachable
    }
}
