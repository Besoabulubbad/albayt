package app.albayt.feature.dhikr

import app.albayt.core.common.AppResult
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * «تلاوة اليوم» (ADR 0062). The page shows the day as the rules give it ([DailyReading.day]) and hands every change
 * to them: nothing of the reading is worked out here.
 *
 * - **The filled button** opens the Mushaf at the place, in the reading's mode. The first press is the beginning:
 *   from then the recitations call.
 * - **A recitation's sheet** keeps each change at once, as a write that outlives the page. A change of the hour or
 *   the minute makes the time the person's own; «عُد إلى وقت الشمس» gives it back to the sun.
 * - **The day is read again** whenever the page comes back on screen: it may be another day, and the reader may
 *   have moved the place.
 *
 * Nothing here is counted: the tracking plan has no event of the daily reading.
 */
class DailyViewModel(private val reading: DailyReading) :
    ScreenViewModel<DailyUiState, DailyIntent, DailyEffect>(DailyUiState()) {

    private var watching: Job? = null

    init {
        watch()
    }

    private fun watch() {
        watching?.cancel()
        watching = launch(twiceIsSafe = true) {
            reading.day.collect { read ->
                setState {
                    when (read) {
                        is AppResult.Success -> copy(loading = false, failed = false, day = read.value)
                        is AppResult.Failure -> copy(loading = false, failed = true)
                    }
                }
            }
        }
    }

    override fun handle(intent: DailyIntent) {
        when (intent) {
            DailyIntent.Back -> sendEffect(DailyEffect.Back)
            DailyIntent.Shown -> watch()
            DailyIntent.Retry -> {
                setState { copy(loading = true, failed = false) }
                watch()
            }
            DailyIntent.Read -> read()
            DailyIntent.OpenCity -> sendEffect(DailyEffect.OpenCity)
            is DailyIntent.OpenTime -> setState { copy(time = intent.id, startFrom = null) }
            DailyIntent.Add -> write { reading.add()?.let { added -> setState { copy(time = added.id) } } }
            DailyIntent.CloseSheet -> setState { copy(time = null, startFrom = null) }
            is DailyIntent.Time -> currentState.sitting?.let { change(it, intent) }
            is DailyIntent.Hizb -> hizb(intent)
        }
    }

    private fun read() {
        val day = currentState.day ?: return
        val first = !day.begun
        write {
            if (first) reading.begin()
            sendEffect(DailyEffect.Read(day.page, first))
        }
    }

    /**
     * A press in a recitation's sheet. The change is made on the time as it is kept at that moment, so two presses
     * that follow each other at once (the call, then the switch) are both kept. The hour and the minute step from
     * the time the sheet shows: the person's own where they set one, the sun's where they have not.
     */
    private fun change(sitting: DailySitting, intent: DailyIntent.Time) {
        val id = sitting.time.id
        if (intent == DailyIntent.Time.Delete) {
            setState { copy(time = null) }
            write { reading.remove(id) }
            return
        }
        write {
            reading.change(id) { kept ->
                val shown = kept.own ?: sitting.minute
                when (intent) {
                    is DailyIntent.Time.On -> kept.copy(on = intent.on)
                    is DailyIntent.Time.Hour -> kept.copy(own = hour(shown, intent.by))
                    is DailyIntent.Time.Minute -> kept.copy(own = minute(shown, intent.by))
                    DailyIntent.Time.BySun -> if (kept.kind == DailyKind.Own) kept else kept.copy(own = null)
                    is DailyIntent.Time.Call -> kept.copy(call = intent.call)
                    DailyIntent.Time.Delete -> kept
                }
            }
        }
    }

    private fun hizb(intent: DailyIntent.Hizb) {
        when (intent) {
            DailyIntent.Hizb.Open -> show(currentState.day?.hizb?.number ?: return)
            is DailyIntent.Hizb.Step -> show(
                ((currentState.startFrom?.number ?: return) + intent.by).coerceIn(1, DailyRules.HIZBS),
            )
            DailyIntent.Hizb.Start -> {
                val chosen = currentState.startFrom ?: return
                setState { copy(startFrom = null) }
                write { reading.startFrom(chosen.number) }
            }
        }
    }

    private fun show(hizb: Int) {
        launch(twiceIsSafe = true) {
            reading.span(hizb)?.let { span -> setState { copy(startFrom = span, time = null) } }
        }
    }

    internal companion object {
        const val MINUTES_IN_AN_HOUR = 60
        const val MINUTE_STEP = 5
        const val LAST_HOUR = 23
        const val LAST_STEP = MINUTES_IN_AN_HOUR - MINUTE_STEP

        /** The minute of the day an hour before or after [minute], inside the day. */
        fun hour(minute: Int, by: Int): Int {
            val hour = (minute / MINUTES_IN_AN_HOUR + by).coerceIn(0, LAST_HOUR)
            return hour * MINUTES_IN_AN_HOUR + minute % MINUTES_IN_AN_HOUR
        }

        /**
         * The minute of the day a step of five before or after [minute], on the fives and inside its hour: from
         * 5:12 a step more is 5:15 and a step less 5:10.
         */
        fun minute(minute: Int, by: Int): Int {
            val inHour = minute % MINUTES_IN_AN_HOUR
            val stepped = when {
                inHour % MINUTE_STEP == 0 -> inHour + by * MINUTE_STEP
                by > 0 -> inHour - inHour % MINUTE_STEP + MINUTE_STEP
                else -> inHour - inHour % MINUTE_STEP
            }
            return minute - inHour + stepped.coerceIn(0, LAST_STEP)
        }
    }
}
