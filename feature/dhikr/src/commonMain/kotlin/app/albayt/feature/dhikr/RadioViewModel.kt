package app.albayt.feature.dhikr

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.domain.Radio
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * «إذاعة القرآن» (design v10 R1): the app's one station, joined where it is on air.
 *
 * - **The dial** starts the radio, and stops it while it plays or while its sound is on its way. There is no pause:
 *   the next start joins the present. «أعد المحاولة» is a start too.
 * - **«مؤقت النوم»** is the radio's own (the map of stage 4, point 34: each sound has its own). A choice is kept on
 *   the phone and closes its sheet; while the radio plays it counts from the choice, and the same time chosen again
 *   starts it over.
 * - **«افتح السورة التي تُتلى»** opens the Mushaf at the ayah on air at that moment. The radio is not touched by it:
 *   it plays on, or stays off. Two presses while the first is being worked out open the Mushaf once.
 *
 * **Counted** (tracking plan, Q8): a start from here is `radio_play` from `radio`, sent by the radio's own side
 * when a listening begins, and so is every `radio_stop`; «افتح السورة التي تُتلى» sends `radio_open_surah`, once for
 * each time the Mushaf is opened. The timer's choice sends nothing: the plan's one `sleep_timer` is the reading
 * settings'. Nothing of the surah, the ayah or the station is in any of them.
 */
class RadioViewModel(private val radio: Radio, private val analytics: Analytics) :
    ScreenViewModel<RadioUiState, RadioIntent, RadioEffect>(RadioUiState()) {

    private var opening: Job? = null

    init {
        viewModelScope.launch { radio.air().collect { air -> setState { copy(air = air) } } }
        // The time left is said in whole minutes, so the row changes once a minute and not every second.
        val left = radio.sleepLeft.map { it?.wholeMinutesLeft() }.distinctUntilChanged()
        viewModelScope.launch {
            combine(radio.sleepTimer, left) { timer, minutes -> timer to minutes.takeIf { timer != SleepTimer.Off } }
                .collect { (timer, minutes) -> setState { copy(sleepTimer = timer, sleepMinutesLeft = minutes) } }
        }
    }

    override fun handle(intent: RadioIntent) = when (intent) {
        RadioIntent.Back -> sendEffect(RadioEffect.Back)
        RadioIntent.Dial -> if (radio.state.value.active) radio.stop() else radio.play(RadioFrom.Radio)
        RadioIntent.Retry -> radio.play(RadioFrom.Radio)
        is RadioIntent.TimerChoices -> setState { copy(choosingTimer = intent.open) }
        is RadioIntent.ChooseTimer -> chooseTimer(intent.timer)
        RadioIntent.OpenSurah -> openSurah()
    }

    private fun chooseTimer(timer: SleepTimer) {
        setState { copy(choosingTimer = false) }
        viewModelScope.launch { radio.setSleepTimer(timer) }
    }

    private fun openSurah() {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val verse = radio.verseOnAir() ?: return@launch
            analytics.log(AnalyticsEvent.RadioOpenSurah())
            sendEffect(RadioEffect.OpenMushaf(verse.toString()))
        }
    }
}

/** The minutes left, with the one under way counted: never less time than there is. */
internal fun Duration.wholeMinutesLeft(): Int = ((inWholeSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()

private const val SECONDS_PER_MINUTE = 60L
