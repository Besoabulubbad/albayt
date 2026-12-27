package app.albayt.feature.dhikr

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Radio
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.live.titleAsKept
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * «بث جديد» (design v10 S1): a «قارئ» or an owner sets a live, over the seam's schedule; and, opened for a live they
 * set, that live's page, where its plan is changed or it is taken off the schedule (docs/specs/screens/dhikr.md,
 * "«بث جديد»").
 *
 * - **The service decides.** The page holds a plan to the rules' own `planFault` before it asks, so its button is
 *   off until the plan is whole; who may set, change or cancel is the service's to say, and its refusal is said in
 *   that refusal's own sentence.
 * - **The day and the hour are the phone's own,** where its person is. The moment they are is worked out here and
 *   sent beside the plan; the service works it out again from the plan and the phone's time zone.
 * - **A new live starts at the next whole hour,** today or, after eleven at night, tomorrow; it does not repeat, and
 *   recites the first hizb. Nothing is chosen for the person beyond that.
 * - **With «أيام محددة» the day's own weekday is always one of the days** (the rules' `DayNotAmongDays`: "on Monday,
 *   repeating: Friday" is no plan). It is chosen by itself, cannot be let go while it is the day's own, and follows
 *   the day when the day is moved. The days the person chose themselves stay where they put them.
 * - **A live's own page reads its plan from the schedule.** A live that is not there is said to be gone, and
 *   nothing of it is offered.
 * - **«الآن» sets a live to begin at once,** in a build that has a sound for a live ([begins]), and its check
 *   opens in this page's place; the live itself is begun there and not here. It has no hour and does not repeat: a
 *   repeat goes on from an hour that was chosen. In a build with no sound neither «الآن» nor «لاحقًا» is offered, and
 *   the page says that beginning comes later.
 * - **Set for later, changed or cancelled, the page closes:** the live is then on ذِكر, as the service has it.
 */
@Suppress("TooManyFunctions") // one for each thing a form of nine controls does
class LivePlanViewModel(
    private val schedule: Schedule,
    private val radio: Radio,
    private val clock: AppClock,
    private val live: LiveId?,
    /** Whether this build, on this phone, has a sound for a live: only there is one begun from the app. */
    begins: Boolean = false,
    numbers: LiveNumbers = LiveNumbers(),
) : ScreenViewModel<LivePlanUiState, LivePlanIntent, LivePlanEffect>(first(clock, numbers, live, begins)) {

    /**
     * The weekdays the person chose themselves, or that the live already had: every chosen day but the plan's own,
     * which is never theirs to let go and so is not kept here. What the page shows is these and the day's own.
     */
    private var chosen: Set<Weekday> = emptySet()

    /** What «أعد المحاولة» does again. */
    private var last: LivePlanIntent? = null
    private var failures = 0

    init {
        if (live != null) launch { read(live) }
    }

    /** The plan of the live this page is for, once the schedule is known; or that there is no such live. */
    private suspend fun read(id: LiveId) {
        val known = schedule.state.first { it is ScheduleState.Known || it is ScheduleState.NotHere }
        val card = (known as? ScheduleState.Known)?.lives?.firstOrNull { it.id == id }
        if (card == null || card.phase != Phase.Scheduled && card.phase != Phase.AboutToBegin) {
            setState { copy(gone = true) }
            return
        }
        val planned = planned(card)
        chosen = planned.days - planned.day.weekday
        val name = if (planned.kind == PortionKind.Surah) radio.surahName(planned.number) else null
        setState { planned.copy(surah = name, ready = true).withItsDay().checked() }
    }

    private fun planned(card: LiveCard): LivePlanUiState {
        val (kind, number) = when (val portion = card.portion) {
            is Portion.Hizb -> PortionKind.Hizb to portion.number
            is Portion.Juz -> PortionKind.Juz to portion.number
            is Portion.Surah -> PortionKind.Surah to portion.number
            // No picker is drawn for a range's two ends: a live that has one is shown at its first surah.
            is Portion.Range -> PortionKind.Surah to portion.from.surah
        }
        val at = card.at?.let { Instant.fromEpochMilliseconds(it.ms).toLocalDateTime(clock.timeZone) }
        val repeat = card.repeat
        return currentState.copy(
            kind = kind,
            number = number,
            title = card.title,
            day = at?.date ?: currentState.day,
            hour = at?.hour ?: currentState.hour,
            minute = at?.minute ?: currentState.minute,
            repeat = when (repeat) {
                Repeat.Once -> RepeatKind.Once
                Repeat.Daily -> RepeatKind.Daily
                is Repeat.OnDays -> RepeatKind.Days
            },
            days = (repeat as? Repeat.OnDays)?.days.orEmpty(),
            near = card.phase == Phase.AboutToBegin,
        )
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page asks: the list is the point
    override fun handle(intent: LivePlanIntent) {
        when (intent) {
            LivePlanIntent.Back -> sendEffect(LivePlanEffect.Back)
            is LivePlanIntent.Kind -> kind(intent.kind)
            is LivePlanIntent.Step -> number((currentState.number + intent.by).coerceIn(1, currentState.lastNumber))
            is LivePlanIntent.Title -> change { copy(title = intent.text) }
            // Only a new live has the choice: one already set has its hour, and is moved by it.
            is LivePlanIntent.AtOnce -> if (currentState.begins && live == null) change { copy(atOnce = intent.now) }
            is LivePlanIntent.Day -> day(intent.by)
            is LivePlanIntent.Hour -> change { copy(hour = (hour + intent.by).coerceIn(0, LAST_HOUR)) }
            is LivePlanIntent.Minute -> change {
                copy(
                    minute = (minute + intent.by * MINUTES).coerceIn(0, LAST_MINUTE),
                )
            }
            is LivePlanIntent.Repeats -> change { copy(repeat = intent.repeat) }
            is LivePlanIntent.Weekly -> weekly(intent.day)
            LivePlanIntent.Submit -> submit()
            LivePlanIntent.AskCancel -> if (live != null && !currentState.busy) {
                setState {
                    copy(
                        cancelling = true,
                        said = null,
                    )
                }
            }
            LivePlanIntent.Cancel -> cancel()
            LivePlanIntent.Keep -> setState { copy(cancelling = false) }
            LivePlanIntent.Retry -> last?.let(::handle)
            LivePlanIntent.SaidRead -> setState { copy(said = null) }
        }
    }

    /**
     * A change to the form: what was said of the last press goes, the day's own weekday is among the days, and the
     * hour is held against the clock again.
     */
    private fun change(make: LivePlanUiState.() -> LivePlanUiState) {
        if (currentState.busy) return
        setState { make().copy(said = null).withItsDay().checked() }
    }

    /** A weekday is chosen or let go. The day's own is neither: it is one of the days for as long as it is the day. */
    private fun weekly(weekday: Weekday) {
        if (currentState.busy || weekday == currentState.day.weekday) return
        chosen = if (weekday in chosen) chosen - weekday else chosen + weekday
        change { this }
    }

    /**
     * The days as the page shows them, and as the plan is sent: the person's own, and the day's. A live that does
     * not repeat on chosen days has none; what the person chose is kept for when they open the segment again.
     */
    private fun LivePlanUiState.withItsDay(): LivePlanUiState =
        copy(days = if (repeat == RepeatKind.Days) chosen + day.weekday else emptySet())

    /** The weekday of a day, by the rules' own count: the one `planFault` holds the plan to. */
    private val LocalDate.weekday: Weekday get() = LocalDay(toEpochDays().toInt()).weekday

    private fun kind(kind: PortionKind) {
        if (kind == currentState.kind) return
        change { copy(kind = kind, number = 1, surah = null) }
        if (kind == PortionKind.Surah) named(1)
    }

    private fun number(number: Int) {
        change { copy(number = number, surah = null) }
        if (currentState.kind == PortionKind.Surah) named(number)
    }

    /** The surah's name, from the bundled text: when it cannot be read the stepper says the surah by its number. */
    private fun named(number: Int) {
        launch {
            val name = radio.surahName(number)
            setState { if (kind == PortionKind.Surah && this.number == number) copy(surah = name) else this }
        }
    }

    private fun day(by: Int) = change {
        val next = day.plus(DatePeriod(days = by))
        val last = today.plus(DatePeriod(days = DAYS_AHEAD))
        copy(day = if (next < today) today else if (next > last) last else next)
    }

    private fun LivePlanUiState.checked(): LivePlanUiState {
        val now = clock.now()
        return copy(today = now.toLocalDateTime(clock.timeZone).date, passed = at() <= now)
    }

    private fun LivePlanUiState.at(): Instant = day.atTime(LocalTime(hour, minute)).toInstant(clock.timeZone)

    private fun LivePlanUiState.plan(): Plan = Plan(
        title = titleAsKept(title),
        portion = when (kind) {
            PortionKind.Hizb -> Portion.Hizb(number)
            PortionKind.Juz -> Portion.Juz(number)
            PortionKind.Surah -> Portion.Surah(number)
        },
        day = LocalDay(day.toEpochDays().toInt()),
        minute = hour * MINUTES_IN_AN_HOUR + minute,
        repeat = when (repeat) {
            RepeatKind.Once -> Repeat.Once
            RepeatKind.Daily -> Repeat.Daily
            RepeatKind.Days -> Repeat.OnDays(days)
        },
    )

    private fun submit() {
        setState { checked() }
        val state = currentState
        if (state.busy || !state.whole || !state.ready) return
        last = LivePlanIntent.Submit
        setState { copy(busy = true, said = null) }
        write {
            val at = Moment(state.at().toEpochMilliseconds())
            val answer = when {
                live != null -> schedule.change(live, state.plan(), at)
                state.atOnce -> schedule.set(planNow(state), at = null)
                else -> schedule.set(state.plan(), at)
            }
            answered(answer) { PlanSaid.NotSet(it) }
        }
    }

    /** The plan of a live that begins now: its day and its minute are this moment's, and it is once. */
    private fun planNow(state: LivePlanUiState): Plan {
        val now = clock.now().toLocalDateTime(clock.timeZone)
        return state.copy(day = now.date, hour = now.hour, minute = now.minute, repeat = RepeatKind.Once).plan()
    }

    private fun cancel() {
        val id = live ?: return
        if (currentState.busy) return
        last = LivePlanIntent.Cancel
        setState { copy(busy = true, cancelling = false, said = null) }
        write { answered(schedule.cancel(id)) { PlanSaid.NotCancelled(it) } }
    }

    /** Granted, the page closes: the schedule has already changed. Otherwise the page says why, in one line. */
    private fun answered(answer: Answer<*, Refusal>, failed: (Problem) -> PlanSaid) {
        when (answer) {
            is Answer.Done -> {
                failures = 0
                val begins = (answer.value as? LiveId).takeIf { currentState.atOnce }
                setState { copy(busy = false) }
                sendEffect(if (begins != null) LivePlanEffect.OpenRecite(begins) else LivePlanEffect.Back)
            }
            is Answer.Refused -> setState {
                copy(busy = false, said = said(answer.why), gone = gone || answer.why == Refusal.LiveEnded).checked()
            }
            is Answer.Failed -> setState {
                copy(
                    busy = false,
                    said = failed(Problem.of(answer.cause, again = failures++ > 0)),
                )
            }
        }
    }

    private fun said(why: Refusal): PlanSaid = when (why) {
        Refusal.HourPassed -> PlanSaid.HourPassed
        Refusal.NotAReciter -> PlanSaid.NotAReciter
        Refusal.NotTheReciter -> PlanSaid.NotYours
        Refusal.AlreadyBegun -> PlanSaid.Begun
        Refusal.LiveEnded -> PlanSaid.Gone
        Refusal.NeedsAccount -> PlanSaid.NeedsAccount
        else -> PlanSaid.Refused
    }

    /** Work of this page that failed and that nothing caught, while a request was on its way: it was not done. */
    override fun failed(cause: Cause) {
        if (!currentState.busy) return super.failed(cause)
        val problem = Problem.of(cause, again = failures++ > 0)
        setState {
            copy(
                busy = false,
                said = if (last == LivePlanIntent.Cancel) PlanSaid.NotCancelled(problem) else PlanSaid.NotSet(problem),
            )
        }
    }

    private companion object {
        const val LAST_HOUR = 23
        const val MINUTES = 5
        const val LAST_MINUTE = 55
        const val MINUTES_IN_AN_HOUR = 60

        /** How far ahead a day can be chosen. Ours: two months, which the stepper can still be walked to. */
        const val DAYS_AHEAD = 60

        /** A new live: the next whole hour, which after eleven at night is tomorrow's first. */
        fun first(clock: AppClock, numbers: LiveNumbers, live: LiveId?, begins: Boolean): LivePlanUiState {
            val now = clock.now()
            val next: LocalDateTime = (now + 1.hours).toLocalDateTime(clock.timeZone)
            return LivePlanUiState(
                live = live,
                ready = live == null,
                longest = numbers.titleLength,
                today = now.toLocalDateTime(clock.timeZone).date,
                day = next.date,
                hour = next.hour,
                minute = 0,
                begins = begins,
                // «الآن» is the board's own first choice, for a live that is not set yet.
                atOnce = begins && live == null,
            )
        }
    }
}
