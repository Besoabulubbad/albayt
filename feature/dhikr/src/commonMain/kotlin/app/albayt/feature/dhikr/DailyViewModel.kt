package app.albayt.feature.dhikr

import app.albayt.core.common.AppResult
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.DailyTime
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * «تلاوة اليوم» (ADR 0062; the board's T0 to T7). The pages show the day as the rules give it ([DailyReading.day])
 * and hand every change to them: nothing of the reading is worked out here.
 *
 * - **«ابدأ»** of the first opening begins the reading: from then the recitations call, and the page is the day's.
 * - **The filled button** opens the Mushaf at the place, in the reading's mode. When the page comes back and a
 *   hizb was just finished there, it is «أتممت الحزب» until the person reads on or leaves.
 * - **A recitation's sheet** keeps each change at once, as a write that outlives the page. A time chosen on the
 *   clock is the person's own; «مع الشمس» gives it back to the sun.
 * - **The leave to notify** is asked for once in a visit at most, by the app's own sheet first: at «ابدأ» where a
 *   recitation calls, and when a recitation is set to call.
 * - **The day is read again** whenever the page comes back on screen: it may be another day, and the reader may
 *   have moved the place.
 *
 * Nothing here is counted: the tracking plan has no event of the daily reading.
 */
class DailyViewModel(private val reading: DailyReading) :
    ScreenViewModel<DailyUiState, DailyIntent, DailyEffect>(DailyUiState()) {

    private var watching: Job? = null

    /** Whether the sheet before the phone's question was shown in this visit. It is not shown twice. */
    private var asked = false

    /** Whether this is the page of the sixty hizbs, which reads them with the day. */
    private var listed = false

    init {
        watch()
        launch(twiceIsSafe = true) { reading.chosenCity.collect { city -> setState { copy(city = city?.name) } } }
    }

    private fun watch() {
        watching?.cancel()
        watching = launch(twiceIsSafe = true) {
            reading.day.collect { read ->
                when (read) {
                    is AppResult.Success -> {
                        val day = read.value
                        setState {
                            copy(
                                loading = false,
                                failed = false,
                                day = day,
                                upcoming = day.upcoming(reading.now()),
                                finished = finished.takeUnless { anotherInHand(day) },
                            )
                        }
                    }
                    is AppResult.Failure -> setState { copy(loading = false, failed = true) }
                }
            }
        }
    }

    /** Whether the hizb «أتممت الحزب» names as the next is no longer the one in hand: another was chosen since. */
    private fun DailyUiState.anotherInHand(now: DailyDay): Boolean {
        val next = (finished ?: return false).number % DailyRules.HIZBS + 1
        return day?.hizb?.number == next && now.hizb.number != next
    }

    override fun handle(intent: DailyIntent) {
        when (intent) {
            is DailyIntent.Way -> sendEffect(intent.leads())
            DailyIntent.Shown -> watch()
            DailyIntent.Returned -> returned()
            DailyIntent.Retry -> retry()
            is DailyIntent.Begin -> begin(intent.mayNotify)
            DailyIntent.Read -> read()
            is DailyIntent.OpenTime -> setState { copy(time = intent.id, startFrom = null) }
            DailyIntent.CloseSheet -> setState { copy(time = null, startFrom = null) }
            is DailyIntent.Kept -> keep(intent)
            is DailyIntent.Time -> currentState.sitting?.let { change(it, intent) }
            is DailyIntent.Leave -> leave(intent)
            is DailyIntent.Hizb -> hizb(intent)
        }
    }

    private fun DailyIntent.Way.leads(): DailyEffect = when (this) {
        DailyIntent.Back -> DailyEffect.Back
        DailyIntent.OpenCity -> DailyEffect.OpenCity
        DailyIntent.OpenTimes -> DailyEffect.OpenTimes
        DailyIntent.OpenHizbs -> DailyEffect.OpenHizbs
        DailyIntent.Sound -> DailyEffect.ChooseSound
    }

    private fun retry() {
        setState { copy(loading = true, failed = false) }
        watch()
        if (listed) list()
    }

    /** A press that changes what is kept, from a row outside a sheet. */
    private fun keep(intent: DailyIntent.Kept) {
        when (intent) {
            is DailyIntent.NextCall -> nextCall(intent)
            is DailyIntent.Switch -> write { reading.change(intent.id) { it.copy(on = intent.on) } }
            DailyIntent.Add -> add()
            is DailyIntent.Snooze -> write { reading.snooze(intent.on) }
        }
    }

    /** Back on «تلاوة اليوم»: a hizb that was just finished in the Mushaf is said once, then the day is read. */
    private fun returned() {
        val done = reading.takeFinished()
        if (done != null) launch(twiceIsSafe = true) { reading.span(done)?.let { setState { copy(finished = it) } } }
        watch()
    }

    private fun begin(mayNotify: Boolean) {
        val calls = currentState.day?.sittings.orEmpty().any { it.time.on && it.time.call != DailyCall.None }
        if (calls) ask(mayNotify)
        write { reading.begin() }
    }

    /** The sheet before the phone's question, where the phone does not let the app notify yet: once in a visit. */
    private fun ask(mayNotify: Boolean) {
        if (mayNotify || asked) return
        asked = true
        setState { copy(asking = true) }
    }

    private fun leave(intent: DailyIntent.Leave) {
        setState { copy(asking = false) }
        if (intent == DailyIntent.Leave.Allow) sendEffect(DailyEffect.AskToNotify)
    }

    private fun read() {
        val day = currentState.day ?: return
        setState { copy(finished = null) }
        sendEffect(DailyEffect.Read(day.page))
    }

    private fun add() = write {
        val added = reading.add() ?: return@write
        setState { copy(time = added.id, startFrom = null) }
        sendEffect(DailyEffect.PickTime(added.own ?: DailyRules.OFFERED))
    }

    /** The chip of the first opening: the call after the one that stands, round and round. */
    private fun nextCall(intent: DailyIntent.NextCall) {
        // Notice, Alarm, None, and round again: the order the sheet lists them in.
        val ring = CALLS.filter { intent.alarms || it != DailyCall.Alarm }
        var chosen = DailyCall.None
        write {
            reading.change(intent.id) { kept ->
                chosen = ring[(ring.indexOf(kept.call) + 1) % ring.size]
                kept.copy(call = chosen)
            }
            // Before the beginning nothing calls yet: «ابدأ» is where the leave is asked for.
            if (chosen != DailyCall.None && currentState.day?.begun == true) ask(intent.mayNotify)
        }
    }

    /**
     * A press in a recitation's sheet. The change is made on the time as it is kept at that moment, so two presses
     * that follow each other at once are both kept. The hour and the minute step from the time the sheet shows:
     * the person's own where they set one, the sun's where they have not.
     */
    private fun change(sitting: DailySitting, intent: DailyIntent.Time) {
        val id = sitting.time.id
        when (intent) {
            DailyIntent.Time.Delete -> {
                setState { copy(time = null) }
                write { reading.remove(id) }
                return
            }
            DailyIntent.Time.Choose -> {
                sendEffect(DailyEffect.PickTime(sitting.minute))
                return
            }
            is DailyIntent.Time.Call -> if (intent.call != DailyCall.None && currentState.day?.begun == true) {
                ask(intent.mayNotify)
            }
            else -> Unit
        }
        write { reading.change(id) { kept -> kept.with(intent, shown = kept.own ?: sitting.minute) } }
    }

    /** The time as [intent] leaves it; [shown] is the minute its sheet shows, which the steppers step from. */
    private fun DailyTime.with(intent: DailyIntent.Time, shown: Int): DailyTime = when (intent) {
        is DailyIntent.Time.At -> copy(own = intent.minute.coerceIn(0, DailyRules.MINUTES_IN_A_DAY - 1))
        is DailyIntent.Time.Hour -> copy(own = hour(shown, intent.by))
        is DailyIntent.Time.Minute -> copy(own = minute(shown, intent.by))
        DailyIntent.Time.BySun -> if (kind == DailyKind.Own) this else copy(own = null)
        is DailyIntent.Time.Call -> copy(call = intent.call)
        DailyIntent.Time.Choose, DailyIntent.Time.Delete -> this
    }

    private fun hizb(intent: DailyIntent.Hizb) {
        when (intent) {
            DailyIntent.Hizb.Shown -> {
                listed = true
                watch()
                list()
            }
            is DailyIntent.Hizb.Ask -> {
                val asked = currentState.hizbs?.firstOrNull { it.number == intent.number } ?: return
                // The place is already there: nothing would move, so nothing is asked.
                if (currentState.day?.let { it.hizb.number == asked.number && it.page == asked.firstPage } == true) {
                    sendEffect(DailyEffect.Back)
                } else {
                    setState { copy(startFrom = asked) }
                }
            }
            DailyIntent.Hizb.Start -> {
                val chosen = currentState.startFrom ?: return
                setState { copy(startFrom = null) }
                write {
                    reading.startFrom(chosen.number)
                    sendEffect(DailyEffect.Back)
                }
            }
        }
    }

    /** The sixty. Where they cannot be read the day cannot either, and the page says so once ([watch]). */
    private fun list() {
        launch(twiceIsSafe = true) { reading.spans()?.let { read -> setState { copy(hizbs = read) } } }
    }

    internal companion object {
        /** The ways a recitation calls, in the order its sheet lists them. */
        val CALLS = listOf(DailyCall.Notice, DailyCall.Alarm, DailyCall.None)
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
