package app.albayt.feature.account

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppClock
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.TextSteps
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.LastCheck
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

class SettingsViewModel(
    private val settings: AppSettings,
    private val updates: AppUpdates,
    private val clock: AppClock,
) : ScreenViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState(update = UpdateRow(updates.running, updates.supported)),
) {

    init {
        viewModelScope.launch { settings.look.collect { setState { copy(look = it) } } }
        viewModelScope.launch {
            combine(updates.state, updates.checking, updates.lastCheck) { update, checking, last ->
                UpdateRow(updates.running, updates.supported, update, checking, last?.let(::checkedAt))
            }.collect { setState { copy(update = it) } }
        }
    }

    override fun handle(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Back -> sendEffect(SettingsEffect.Back)
            is SettingsIntent.ChooseAppearance -> viewModelScope.launch { settings.setAppearance(intent.appearance) }
            is SettingsIntent.ChooseTextStep ->
                viewModelScope.launch { settings.setTextScale(TextSteps[intent.index.coerceIn(TextSteps.indices)]) }
            SettingsIntent.CheckNow -> viewModelScope.launch { updates.check() }
            SettingsIntent.Download -> updates.download()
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
