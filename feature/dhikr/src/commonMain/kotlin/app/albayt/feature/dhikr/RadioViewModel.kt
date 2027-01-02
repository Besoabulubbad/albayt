package app.albayt.feature.dhikr

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.domain.Radio
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

/**
 * «إذاعة القرآن» (design v10 R1) and its settings (R3): the station the person chose, joined where it is on
 * air.
 *
 * - **The dial** starts the radio, and stops it while it plays or while its sound is on its way. There is no pause:
 *   the next start joins the present. «أعد المحاولة» is a start too.
 * - **«المحطة»** opens the stations (R2), each with the surah it is on, which is followed while the sheet is open. A
 *   choice closes it, is kept, and a radio that is heard joins the new station at once. It is the radio's alone: the
 *   reciter of the Mushaf's page stays. Not counted: the tracking plan does not name it.
 * - **«إعدادات الإذاعة»** opens from the gear, and from the row «مؤقت النوم», whose choice is made there and nowhere
 *   else. It stays open while choices are made in it. Opened from the row «الإذاعة» of الإعدادات, the page arrives
 *   with it open (`settingsOpen`), and it shows as soon as the kept choices are read.
 * - **«مؤقت النوم»** is the radio's own (the map of stage 4, point 34: each sound has its own). A choice is kept on
 *   the phone; while the radio plays it counts from the choice, and the same time chosen again starts it over.
 * - **«شغّلها عند فتح ذِكر»** is kept on the phone. What it does is the ذِكر page's ([DhikrViewModel]).
 * - **«افتح السورة التي تُتلى»** opens the Mushaf at the ayah on air at that moment. The radio is not touched by it:
 *   it plays on, or stays off. Two presses while the first is being worked out open the Mushaf once.
 *
 * **Counted** (tracking plan, Q8 and Q12): a start from here is `radio_play` from `radio`, sent by the radio's own
 * side when a listening begins, and so is every `radio_stop`; «افتح السورة التي تُتلى» sends `radio_open_surah`,
 * once for each time the Mushaf is opened; the switch sends `setting_change` of `radio_autoplay`, `on` or `off`,
 * when it changes. The timer's choice sends nothing: the plan's one `sleep_timer` is the reading settings'. Nothing
 * of the surah, the ayah or the station is in any of them.
 */
class RadioViewModel(private val radio: Radio, private val analytics: Analytics, settingsOpen: Boolean = false) :
    ScreenViewModel<RadioUiState, RadioIntent, RadioEffect>(RadioUiState(settingsOpen = settingsOpen)) {

    private var opening: Job? = null
    private var following: Job? = null

    init {
        launch { radio.air().collect { air -> setState { copy(air = air) } } }
        launch { radio.station.collect { setState { copy(station = it) } } }
        // The time left is said in whole minutes, so the row changes once a minute and not every second.
        val left = radio.sleepLeft.map { it?.wholeMinutesLeft() }.distinctUntilChanged()
        launch {
            combine(radio.sleepTimer, left, radio.autoplay) { timer, minutes, autoplay ->
                Triple(timer, minutes.takeIf { timer != SleepTimer.Off }, autoplay)
            }.collect { (timer, minutes, autoplay) ->
                setState { copy(sleepTimer = timer, sleepMinutesLeft = minutes, autoplay = autoplay) }
            }
        }
    }

    override fun handle(intent: RadioIntent) = when (intent) {
        RadioIntent.Back -> sendEffect(RadioEffect.Back)
        RadioIntent.Dial -> if (radio.state.value.active) radio.stop() else radio.play(RadioFrom.Radio)
        RadioIntent.Retry -> radio.play(RadioFrom.Radio)
        is RadioIntent.Settings -> setState { copy(settingsOpen = intent.open) }
        is RadioIntent.Stations -> showStations(intent.open)
        is RadioIntent.ChooseStation -> {
            showStations(open = false)
            write { radio.setStation(intent.station, RadioFrom.Radio) }
            Unit
        }
        is RadioIntent.ChooseTimer -> chooseTimer(intent.timer)
        is RadioIntent.Autoplay -> setAutoplay(intent.on)
        RadioIntent.OpenSurah -> openSurah()
    }

    private fun showStations(open: Boolean) {
        following?.cancel()
        setState { copy(stationsOpen = open) }
        if (open) following = launch { radio.stations.collect { setState { copy(stations = it) } } }
    }

    /** The sheet stays open: the segment that holds moves, and the row under it says what was chosen. */
    private fun chooseTimer(timer: SleepTimer) {
        write { radio.setSleepTimer(timer) }
    }

    /** Counted when it changes, never for the value it already has (tracking plan, "Where a setting starts"). */
    private fun setAutoplay(on: Boolean) {
        if (currentState.autoplay == on) return
        // Shown at once: the switch does not wait for the phone to keep it.
        setState { copy(autoplay = on) }
        analytics.log(
            AnalyticsEvent.SettingChange(Setting.RadioAutoplay, if (on) SettingValue.On else SettingValue.Off),
        )
        write { radio.setAutoplay(on) }
    }

    private fun openSurah() {
        if (opening?.isActive == true) return
        opening = launch {
            val verse = radio.verseOnAir() ?: return@launch
            analytics.log(AnalyticsEvent.RadioOpenSurah())
            sendEffect(RadioEffect.OpenMushaf(verse.toString()))
        }
    }
}

/** The minutes left, with the one under way counted: never less time than there is. */
internal fun Duration.wholeMinutesLeft(): Int = ((inWholeSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()

private const val SECONDS_PER_MINUTE = 60L
