@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Ayah
import app.albayt.core.live.Event
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.PlanAsk
import app.albayt.core.live.Portion
import app.albayt.core.live.Repeat
import app.albayt.core.live.Replanned
import app.albayt.core.live.Weekday
import app.albayt.core.live.decide
import app.albayt.core.live.mayReplan
import app.albayt.core.live.openLive
import app.albayt.core.live.replan
import app.albayt.core.live.titleAsKept
import app.albayt.core.live.planFault as ruleOfPlans
import app.albayt.core.live.reminderRefusal as ruleOfReminders

// A live in the schedule, as a function asks the rules about it: set, changed, cancelled, and what the passing of
// time does to it before it begins. Nothing is decided here. A live that runs is `OnAir.kt`'s. A live crosses as the
// schedule keeps it, which is what its card is drawn from:
//
//   {"id","title","portion","day","minute","repeat","days","at","reciter","phase","asOf","openedAt",
//    "beganAt","revision","endReason","listeners"}
//
// - "portion" is {"kind":"Hizb"|"Juz"|"Surah","number"} or {"kind":"Range","from":{"surah","ayah"},"to":{…}};
// - "repeat" is "Once", "Daily" or "OnDays", with "days" the weekdays by their names;
// - "at" is the moment of the plan's day and minute where its reciter is, or null for a live set to begin now.
//
// A plan crosses as the first six of those. What must be told crosses as [{"to","what",…}]: the audience and the
// notice by their names in the rules, with the next time of a live that repeats and the reason of one that ended.

private fun portionFrom(said: dynamic): Portion = when (said.kind.unsafeCast<String>()) {
    "Hizb" -> Portion.Hizb(said.number.unsafeCast<Int>())
    "Juz" -> Portion.Juz(said.number.unsafeCast<Int>())
    "Surah" -> Portion.Surah(said.number.unsafeCast<Int>())
    "Range" -> Portion.Range(
        Ayah(said.from.surah.unsafeCast<Int>(), said.from.ayah.unsafeCast<Int>()),
        Ayah(said.to.surah.unsafeCast<Int>(), said.to.ayah.unsafeCast<Int>()),
    )
    else -> throw IllegalArgumentException("not a portion")
}

private fun portionAsSaid(portion: Portion): dynamic = when (portion) {
    is Portion.Hizb -> json("kind" to "Hizb", "number" to portion.number)
    is Portion.Juz -> json("kind" to "Juz", "number" to portion.number)
    is Portion.Surah -> json("kind" to "Surah", "number" to portion.number)
    is Portion.Range -> json(
        "kind" to "Range",
        "from" to json("surah" to portion.from.surah, "ayah" to portion.from.ayah),
        "to" to json("surah" to portion.to.surah, "ayah" to portion.to.ayah),
    )
}

private fun planFrom(said: dynamic): Plan = Plan(
    title = titleAsKept(said.title.unsafeCast<String>()),
    portion = portionFrom(said.portion),
    day = LocalDay(said.day.unsafeCast<Int>()),
    minute = said.minute.unsafeCast<Int>(),
    repeat = when (said.repeat.unsafeCast<String>()) {
        "Once" -> Repeat.Once
        "Daily" -> Repeat.Daily
        "OnDays" -> Repeat.OnDays(said.days.unsafeCast<Array<String>?>().orEmpty().map { Weekday.valueOf(it) }.toSet())
        else -> throw IllegalArgumentException("not a repeat")
    },
)

private fun momentOrNull(ms: Double?): Moment? = ms?.let(::moment)

/** A live in the schedule. Nobody is in one that has not begun, and the schedule keeps nothing of who is in one. */
internal fun planned(kept: dynamic): LiveState = LiveState(
    id = LiveId(kept.id.unsafeCast<String>()),
    plan = planFrom(kept),
    at = momentOrNull(kept.at.unsafeCast<Double?>()),
    reciter = PersonId(kept.reciter.unsafeCast<String>()),
    subjects = emptySet(),
    phase = Phase.valueOf(kept.phase.unsafeCast<String>()),
    asOf = moment(kept.asOf.unsafeCast<Double>()),
    revision = kept.revision.unsafeCast<Double?>()?.toLong() ?: 0,
    openedAt = moment(kept.openedAt.unsafeCast<Double>()),
    beganAt = momentOrNull(kept.beganAt.unsafeCast<Double?>()),
)

internal fun liveAsKept(live: LiveState): dynamic {
    val repeat = live.plan.repeat
    return json(
        "id" to live.id.value,
        "title" to live.plan.title,
        "portion" to portionAsSaid(live.plan.portion),
        "day" to live.plan.day.epochDay,
        "minute" to live.plan.minute,
        "repeat" to when (repeat) {
            Repeat.Once -> "Once"
            Repeat.Daily -> "Daily"
            is Repeat.OnDays -> "OnDays"
        },
        "days" to ((repeat as? Repeat.OnDays)?.days.orEmpty().sortedBy { it.ordinal }.map { it.name }.toTypedArray()),
        "at" to live.at?.let(::ms),
        "reciter" to live.reciter.value,
        "phase" to live.phase.name,
        "asOf" to ms(live.asOf),
        "openedAt" to ms(live.openedAt),
        "beganAt" to live.beganAt?.let(::ms),
        "revision" to live.revision.toDouble(),
        "endReason" to live.endReason?.name,
        "listeners" to live.listeners,
    )
}

/** [planFault][ruleOfPlans]: the fault's name, or null for a plan that may be a live's. */
@JsExport
fun planFault(plan: String): String? = ruleOfPlans(planFrom(read(plan)))?.name

/**
 * [openLive]: a live is set by [byId], for [atMs] or to begin now (null).
 * `{"refused":"NotAReciter"}` or `{"live":{…},"tell":[…]}`.
 */
@JsExport
@Suppress("LongParameterList")
fun setLive(id: String, byId: String, byRole: String, plan: String, atMs: Double?, nowMs: Double): String =
    when (
        val opening = openLive(
            LiveId(id),
            asker(byId, byRole, ""),
            planFrom(read(plan)),
            momentOrNull(atMs),
            moment(nowMs),
            emptySet(),
        )
    ) {
        is Opening.Refused -> text(json("refused" to opening.why.name))
        is Opening.Opened -> text(json("live" to liveAsKept(opening.state), "tell" to tells(opening.tell)))
    }

private fun answer(outcome: Outcome): String = when (outcome) {
    is Outcome.Done -> text(json("live" to liveAsKept(outcome.state), "tell" to tells(outcome.tell)))
    is Outcome.Refused -> text(
        json("refused" to outcome.why.name, "live" to liveAsKept(outcome.state), "tell" to tells(outcome.tell)),
    )
}

/** What the passing of time has done to [live] by [nowMs]: `{"live":{…},"tell":[…]}`. */
@JsExport
fun liveAt(live: String, nowMs: Double): String = answer(planned(read(live)).decide(Event.TimePassed(moment(nowMs))))

/**
 * [replan]: [live] is changed to [plan] at [atMs], or cancelled when [plan] is null.
 * `{"refused":"NotTheReciter"}`, `{"cancelled":true,"tell":[…]}` or `{"live":{…},"tell":[…]}`.
 */
@JsExport
@Suppress("LongParameterList")
fun replanLive(live: String, byId: String, byRole: String, plan: String?, atMs: Double?, nowMs: Double): String {
    val ask = if (plan == null) {
        PlanAsk.Cancel
    } else {
        PlanAsk.Change(planFrom(read(plan)), moment(atMs ?: throw IllegalArgumentException("a change names its hour")))
    }
    val kept = planned(read(live))
    val by = holder(byId, byRole)
    // Who is in a live that runs is not the schedule's to know, so time is not told to one: that it runs, or that
    // only its chat is left, is all that is asked of it here.
    if (kept.phase.running || kept.phase == Phase.AfterChat) {
        val why = mayReplan(by, kept.reciter, kept.phase, cancel = plan == null)
        return text(json("refused" to (why ?: throw IllegalStateException("a live that began is not replanned")).name))
    }
    return when (val answer = kept.replan(by, ask, moment(nowMs))) {
        is Replanned.Refused -> text(json("refused" to answer.why.name))
        is Replanned.Cancelled -> text(json("cancelled" to true, "tell" to tells(answer.tell)))
        is Replanned.Changed -> text(json("live" to liveAsKept(answer.state), "tell" to tells(answer.tell)))
    }
}

/**
 * [reminderRefusal][ruleOfReminders]: whether [byRole] may ask to be reminded of a live in [phase] (null: no such
 * live), or take that back. The refusal's name, or null.
 */
@JsExport
fun reminderRefusal(byRole: String, phase: String?, on: Boolean): String? =
    ruleOfReminders(role(byRole), phase?.let { Phase.valueOf(it) }, on)?.name
