package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.common.AppClock
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.DeviceRadioChoices
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.Reminders
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.toLocalDateTime

/**
 * الإعدادات: what each row's line says is read from the device, the rows open their pages, and the update's row
 * follows the update. The settings themselves are changed on their own pages
 * ([AppearanceSettingsViewModel], [TextFormSettingsViewModel], [MoonSettingsViewModel]); «النسخ المبكرة» is changed
 * here, beside the update it belongs to.
 *
 * The row «الإذاعة» says the radio's two choices as they are kept ([radio]) and opens the radio's own page with the
 * sheet of its settings over it: the radio's settings have one form, the radio's.
 *
 * The row «ما نحفظه عنك» says what the page behind it lists: for a signed-in person that begins with what the
 * service keeps, as the session says it ([session]; docs/specs/realtime.md).
 */
@Suppress("LongParameterList") // the update, the clock, the session, and one for each place whose row says its choices
class SettingsViewModel(
    private val settings: AppSettings,
    private val updates: AppUpdates,
    private val clock: AppClock,
    month: MonthCountChoice,
    moonReminders: MoonReminderSettings,
    private val analytics: Analytics,
    reminders: Reminders,
    radio: DeviceRadioChoices,
    session: Session,
) : ScreenViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState(
        update = UpdateRow(updates.running, updates.supported),
        signedIn = session.state.value is SessionState.SignedIn,
    ),
) {

    init {
        // Read together, so each row is drawn once, with the line it stands at.
        launch {
            combine(
                settings.look,
                settings.earlyVersions,
                month.count,
                moonReminders.choices,
                combine(radio.sleepTimer, radio.autoplay, ::Pair),
            ) { look, early, count, asked, (timer, autoplay) ->
                // A reminder of the moon is one of its three kinds, or the bell of a notable moment.
                val reminding = asked.kinds.isNotEmpty() || asked.moments.isNotEmpty()
                val read: SettingsUiState.() -> SettingsUiState = {
                    copy(
                        look = look,
                        earlyVersions = early,
                        textForm = look.textForm,
                        monthCount = count,
                        moonReminders = reminding.takeIf { reminders.supported },
                        radioTimer = timer,
                        radioAutoplay = autoplay,
                    )
                }
                read
            }.collect { setState(it) }
        }
        // The privacy row's line follows who is there; while a sign-in is under way it stays as it was.
        launch {
            session.state.collect { state ->
                if (state !is SessionState.SigningIn) setState { copy(signedIn = state is SessionState.SignedIn) }
            }
        }
        launch {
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
            SettingsIntent.OpenAppearance -> sendEffect(SettingsEffect.Open(SettingsAppearanceKey))
            SettingsIntent.OpenTextForm -> sendEffect(SettingsEffect.Open(SettingsTextFormKey))
            SettingsIntent.OpenMoon -> sendEffect(SettingsEffect.Open(SettingsMoonKey))
            SettingsIntent.OpenRadio -> sendEffect(SettingsEffect.Open(RadioSettingsKey))
            SettingsIntent.OpenWhatWeKeep -> sendEffect(SettingsEffect.Open(WhatWeKeepKey))
            SettingsIntent.CheckNow -> launch { updates.check() }
            is SettingsIntent.ChooseEarlyVersions -> launch {
                val value = if (intent.on) SettingValue.On else SettingValue.Off
                analytics.counted(Setting.EarlyVersions, value, changed = intent.on != currentState.earlyVersions)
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
