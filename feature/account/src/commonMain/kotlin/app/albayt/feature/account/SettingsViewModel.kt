package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.DailyReadingStore
import app.albayt.core.domain.DeviceRadioChoices
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.navigation.BlockedKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.Reminders
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestsState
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
 *
 * The row on top (O1) is there for an owner and for a «مشرف أول», and for nobody else: it follows what the seam says
 * the person's role holds of the owner's page ([house]). A build with no service says that it holds nothing, so no
 * published build has the row; and a person whose role is taken loses the row as the service says so. The app only
 * shows or hides: what the pages behind the row may do is the service's to decide.
 *
 * The row «أخبار حسابك» is the last of the places' rows, for a signed-in person in a build whose service tells phones
 * ([notices]; ADR 0054): its line says whether this phone is told, and it opens its own page.
 */
@Suppress("LongParameterList") // the update, the clock, the seam, and one for each place whose row says its choices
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
    house: House,
    private val requests: RecitingRequests,
    notices: Notices,
    private val language: LanguageChoice,
    own: OwnAccount = NoService.account,
    daily: DailyReadingStore? = null,
) : ScreenViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState(
        update = UpdateRow(updates.running, updates.supported),
        language = language.language.value,
        signedIn = session.state.value is SessionState.SignedIn,
        house = wayOf(house.state.value),
        requests = requestsOf(house.state.value, requests.state.value),
        news = newsOf(notices.state.value),
        blocked = blockedOf(own.state.value),
    ),
) {

    init {
        // Read together, so each row is drawn once, with the line it stands at.
        launch {
            combine(
                settings.look,
                combine(settings.earlyVersions, settings.updateNotices, ::Pair),
                month.count,
                moonReminders.choices,
                combine(radio.sleepTimer, radio.autoplay, ::Pair),
            ) { look, (early, notices), count, asked, (timer, autoplay) ->
                // A reminder of the moon is one of its three kinds, or the bell of a notable moment.
                val reminding = asked.kinds.isNotEmpty() || asked.moments.isNotEmpty()
                val read: SettingsUiState.() -> SettingsUiState = {
                    copy(
                        look = look,
                        earlyVersions = early,
                        updateNotices = notices,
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
        launch { language.language.collect { chosen -> setState { copy(language = chosen) } } }
        launch { own.state.collect { state -> setState { copy(blocked = blockedOf(state)) } } }
        // The row «تلاوة اليوم» names the recitations that are on.
        daily?.let { store ->
            launch { store.times.collect { times -> setState { copy(dailyTimes = times.filter { it.on }) } } }
        }
        // The privacy row's line follows who is there; while a sign-in is under way it stays as it was.
        launch {
            session.state.collect { state ->
                if (state !is SessionState.SigningIn) setState { copy(signedIn = state is SessionState.SignedIn) }
            }
        }
        // The row on top follows the person's role, as the service says it: given or taken, it comes or goes.
        launch { house.state.collect { state -> setState { copy(house = wayOf(state)) } } }
        // The requests to recite, for one who answers them and has no owner's page: the row follows the role too.
        launch {
            combine(house.state, requests.state, ::requestsOf).collect { waiting ->
                val came = currentState.requests == null && waiting != null
                setState { copy(requests = waiting) }
                // Whether or not this phone is told of a new request, it is asked for once the row is this person's.
                if (came) launch { requests.refresh() }
            }
        }
        // «أخبار حسابك» is there for whoever this phone can be told of their account, and says how it stands.
        launch { notices.state.collect { state -> setState { copy(news = newsOf(state)) } } }
        launch {
            combine(
                updates.state,
                updates.checking,
                updates.lastCheck,
                updates.installing,
                updates.afterInstall,
            ) { update, checking, last, installing, after ->
                UpdateRow(
                    running = updates.running,
                    selfUpdating = updates.supported,
                    update = update,
                    checking = checking,
                    checked = last?.let(::checkedAt),
                    installing = installing,
                    after = after,
                )
            }.collect { setState { copy(update = it) } }
        }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each row and each press, and nothing decided in any
    override fun handle(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Back -> sendEffect(SettingsEffect.Back)
            SettingsIntent.OpenHouse -> openHouse()
            SettingsIntent.OpenRequests -> openRequests()
            is SettingsIntent.ChooseLanguage -> language.choose(intent.language)
            SettingsIntent.OpenAppearance -> sendEffect(SettingsEffect.Open(SettingsAppearanceKey))
            SettingsIntent.OpenTextForm -> sendEffect(SettingsEffect.Open(SettingsTextFormKey))
            SettingsIntent.OpenWallpapers -> sendEffect(SettingsEffect.Open(WallpapersKey()))
            SettingsIntent.OpenMoon -> sendEffect(SettingsEffect.Open(SettingsMoonKey))
            SettingsIntent.OpenRadio -> sendEffect(SettingsEffect.Open(RadioSettingsKey))
            SettingsIntent.OpenDaily -> sendEffect(SettingsEffect.Open(DailyTimesKey))
            SettingsIntent.OpenNews -> openNews()
            SettingsIntent.OpenWhatWeKeep -> sendEffect(SettingsEffect.Open(WhatWeKeepKey))
            SettingsIntent.OpenBlocked -> sendEffect(SettingsEffect.Open(BlockedKey))
            SettingsIntent.CheckNow -> launch { updates.check() }
            is SettingsIntent.ChooseEarlyVersions -> {
                val value = if (intent.on) SettingValue.On else SettingValue.Off
                analytics.counted(Setting.EarlyVersions, value, changed = intent.on != currentState.earlyVersions)
                // The choice is kept though the page closes; asking for an update with it ends with the page.
                val kept = write { settings.setEarlyVersions(intent.on) }
                launch {
                    kept.join()
                    // Asked at once: turned on, it finds what the earlier place has; turned off, what was heard of
                    // only there is taken back.
                    updates.check()
                }
            }
            is SettingsIntent.ChooseUpdateNotices ->
                // Turned on while the phone does not let the app notify: the sheet asks first, and keeps it.
                if (intent.on && !intent.phoneAllows) {
                    sendEffect(SettingsEffect.AskNotifyLeave)
                } else {
                    write { settings.setUpdateNotices(intent.on) }
                }
            SettingsIntent.AllowUpdateNotices -> write { settings.setUpdateNotices(true) }
            SettingsIntent.OpenNotifySettings -> sendEffect(SettingsEffect.OpenNotifySettings)
            SettingsIntent.Download -> sendEffect(SettingsEffect.Download)
            SettingsIntent.Install -> sendEffect(SettingsEffect.Install)
        }
    }

    /** The row on top: the owner's page for an owner, the search for a «مشرف أول», and nothing for anyone else. */
    private fun openHouse() {
        when (currentState.house) {
            HouseWay.Owner -> sendEffect(SettingsEffect.Open(HouseKey))
            HouseWay.Roles -> sendEffect(SettingsEffect.Open(HouseAccountsKey))
            null -> Unit
        }
    }

    /** «أخبار حسابك», for whoever has the row. */
    private fun openNews() {
        if (currentState.news != null) sendEffect(SettingsEffect.Open(SettingsAccountNewsKey))
    }

    /** «طلبات التلاوة», for the one who has the row. */
    private fun openRequests() {
        if (currentState.requests != null) sendEffect(SettingsEffect.Open(HouseRequestsKey))
    }

    private fun checkedAt(last: LastCheck): CheckedAt = when (last.cause) {
        null -> {
            val at = last.at.toLocalDateTime(clock.timeZone)
            CheckedAt.At(at.time, at.date, clock.today())
        }
        Cause.Service -> CheckedAt.Unwell
        else -> CheckedAt.Unreachable
    }

    private companion object {
        /** An owner has the list of everyone; a «مشرف أول» finds one person at a time and has no list. */
        fun wayOf(state: HouseState): HouseWay? = when {
            state.browses -> HouseWay.Owner
            state.finds -> HouseWay.Roles
            else -> null
        }

        /**
         * An owner finds the requests to recite on the owner's page. Anyone else who answers them (a «مشرف أول»)
         * has no such page, and finds them here.
         */
        fun requestsOf(house: HouseState, requests: RequestsState): Int? =
            if (house.browses) null else waiting(requests)

        /** The line of «أخبار حسابك», or null where nothing tells this phone and the row is not drawn. */
        fun newsOf(state: NoticesState): NewsLine? = when {
            state !is NoticesState.Here -> null
            !state.wanted -> NewsLine.Off
            !state.allowed -> NewsLine.PhoneRefuses
            state.failed != null -> NewsLine.Failed
            else -> NewsLine.On
        }
    }
}

/** How many people the signed-in person blocked; null while nobody is signed in. */
private fun blockedOf(own: OwnAccountState): Int? = own.blocked.size.takeIf { own.account != null }
