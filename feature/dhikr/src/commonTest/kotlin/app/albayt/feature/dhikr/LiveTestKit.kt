package app.albayt.feature.dhikr

import app.albayt.core.common.AppClock
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.standin.StandInHouse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** The phone's clock keeps the stand-in's time, in [timeZone]: "today" on a page is the service's day. */
internal class HouseClock(private val house: StandInHouse, override val timeZone: TimeZone = TimeZone.UTC) : AppClock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
}

/** A clock a test sets by hand. */
internal class HeldClock(var at: Instant, override val timeZone: TimeZone = TimeZone.UTC) : AppClock {
    override fun now(): Instant = at
}

/**
 * A schedule a test writes by hand, for the cases the stand-in's house does not start with: no live at all, a live
 * with no hour, a reciter with no name, a range of ayahs. It keeps nothing: [reminds] and [refreshes] are what was
 * asked of it.
 */
internal class WrittenSchedule(first: ScheduleState) : Schedule {
    override val state = MutableStateFlow(first)
    var refreshes = 0
    val reminds = mutableListOf<Pair<LiveId, Boolean>>()

    override suspend fun refresh(): Answer<Unit, Nothing> {
        refreshes++
        return Answer.Done(Unit)
    }

    override suspend fun remind(live: LiveId, on: Boolean): Answer<Unit, ScheduleRefusal> {
        reminds += live to on
        return Answer.Done(Unit)
    }

    override suspend fun tellOfEveryLive(on: Boolean): Answer<Unit, ScheduleRefusal> = Answer.Done(Unit)

    /** What was set, changed and cancelled, in order, and what the next of them is answered with. */
    val planned = mutableListOf<Triple<LiveId?, Plan?, Moment?>>()
    var answer: Answer<Unit, Refusal> = Answer.Done(Unit)

    override suspend fun set(plan: Plan, at: Moment?): Answer<LiveId, Refusal> {
        planned += Triple(null, plan, at)
        return when (val said = answer) {
            is Answer.Done -> Answer.Done(LiveId("set-${planned.size}"))
            is Answer.Refused -> said
            is Answer.Failed -> said
        }
    }

    override suspend fun change(live: LiveId, plan: Plan, at: Moment): Answer<Unit, Refusal> {
        planned += Triple(live, plan, at)
        return answer
    }

    override suspend fun cancel(live: LiveId): Answer<Unit, Refusal> {
        planned += Triple(live, null, null)
        return answer
    }
}

/** A card as the service sends it, with what a test does not care about filled in. */
@Suppress("LongParameterList") // one for each thing a card says, each with what most tests leave as it is
internal fun card(
    id: String,
    title: String = "تلاوة",
    portion: Portion = Portion.Hizb(1),
    reciter: String? = "أنس",
    at: Instant? = null,
    repeat: Repeat = Repeat.Once,
    phase: Phase = Phase.Scheduled,
    listeners: Int = 0,
    reminded: Boolean = false,
    by: PersonId = PersonId("reciter-of-$id"),
) = LiveCard(
    id = LiveId(id),
    title = title,
    portion = portion,
    reciter = Face(by, reciter, picture = null),
    at = at?.let { Moment(it.toEpochMilliseconds()) },
    repeat = repeat,
    phase = phase,
    listeners = listeners,
    reminded = reminded,
)

internal fun known(vararg lives: LiveCard, asOf: Instant = Instant.fromEpochMilliseconds(0)) =
    ScheduleState.Known(lives.toList(), everyLive = false, asOf = Moment(asOf.toEpochMilliseconds()))
