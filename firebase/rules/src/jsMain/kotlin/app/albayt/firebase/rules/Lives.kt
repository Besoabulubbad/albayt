@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Audience
import app.albayt.core.live.Ayah
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.Link
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Notice
import app.albayt.core.live.Opening
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.PlanAsk
import app.albayt.core.live.Portion
import app.albayt.core.live.Present
import app.albayt.core.live.Repeat
import app.albayt.core.live.Replanned
import app.albayt.core.live.Seat
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Tell
import app.albayt.core.live.Way
import app.albayt.core.live.Weekday
import app.albayt.core.live.decide
import app.albayt.core.live.openLive
import app.albayt.core.live.replan
import app.albayt.core.live.titleAsKept
import app.albayt.core.live.planFault as ruleOfPlans
import app.albayt.core.live.reminderRefusal as ruleOfReminders

// A live in the schedule, as a function asks the rules about it: set, changed, cancelled, begun, ended, and what the
// passing of time does to it. Nothing is decided here. A live crosses as the service keeps it:
//
//   {"id","title","portion","day","minute","repeat","days","at","reciter","phase","asOf","openedAt",
//    "beganAt","beganOn","revision"}
//
// - "portion" is {"kind":"Hizb"|"Juz"|"Surah","number"} or {"kind":"Range","from":{"surah","ayah"},"to":{…}};
// - "repeat" is "Once", "Daily" or "OnDays", with "days" the weekdays by their names;
// - "at" is the moment of the plan's day and minute where its reciter is, or null for a live set to begin now;
// - "beganOn" is the phone its reciter began it from, where he is in it.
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

private fun liveFrom(kept: dynamic): LiveState {
    val phase = Phase.valueOf(kept.phase.unsafeCast<String>())
    val reciter = PersonId(kept.reciter.unsafeCast<String>())
    val beganAt = momentOrNull(kept.beganAt.unsafeCast<Double?>())
    val beganOn = kept.beganOn.unsafeCast<String?>()
    // Its reciter is in a live he began, from the phone he began it on: that is all of who is in it that is kept
    // until the live itself is built.
    val there = phase.running && beganAt != null && beganOn != null
    val device = DeviceId(beganOn ?: "")
    return LiveState(
        id = LiveId(kept.id.unsafeCast<String>()),
        plan = planFrom(kept),
        at = momentOrNull(kept.at.unsafeCast<Double?>()),
        reciter = reciter,
        subjects = emptySet(),
        phase = phase,
        asOf = moment(kept.asOf.unsafeCast<Double>()),
        revision = kept.revision.unsafeCast<Double?>()?.toLong() ?: 0,
        openedAt = moment(kept.openedAt.unsafeCast<Double>()),
        beganAt = beganAt,
        people = if (there && beganAt != null) {
            mapOf(
                reciter to Present(role(kept.reciterRole.unsafeCast<String>()), mapOf(device to inside(beganAt))),
            )
        } else {
            emptyMap()
        },
        stage = if (there) listOf(Seat(reciter, device, micOpen = phase == Phase.Reciting)) else emptyList(),
    )
}

private fun inside(since: Moment): Link = Link(Way.Inside, since)

private fun liveAsKept(live: LiveState): dynamic {
    val repeat = live.plan.repeat
    val seat = live.seatOf(live.reciter)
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
        "reciterRole" to live.people[live.reciter]?.role?.name,
        "phase" to live.phase.name,
        "asOf" to ms(live.asOf),
        "openedAt" to ms(live.openedAt),
        "beganAt" to live.beganAt?.let(::ms),
        "beganOn" to seat?.device?.value,
        "revision" to live.revision.toDouble(),
        "endReason" to live.endReason?.name,
        "listeners" to live.listeners,
    )
}

private fun audienceName(to: Audience): String = when (to) {
    Audience.Everyone -> "Everyone"
    Audience.ThoseWhoRun -> "ThoseWhoRun"
    Audience.TheReciter -> "TheReciter"
    is Audience.OnlyTo -> "OnlyTo"
    Audience.Reminded -> "Reminded"
    Audience.TheService -> "TheService"
}

/** A notice by its name; the two the service acts on carry what it needs of them. */
private fun told(tell: Tell): dynamic {
    val to = audienceName(tell.to)
    return when (val what = tell.what) {
        Notice.AboutToBegin -> json("to" to to, "what" to "AboutToBegin")
        Notice.Began -> json("to" to to, "what" to "Began")
        Notice.CalledOff -> json("to" to to, "what" to "CalledOff")
        is Notice.Ended -> json("to" to to, "what" to "Ended", "reason" to what.reason.name)
        is Notice.NextTimeIs -> json(
            "to" to to,
            "what" to "NextTimeIs",
            "day" to what.next.day.epochDay,
            "minute" to what.next.minute,
            "portion" to what.next.portion?.let(::portionAsSaid),
        )
        else -> json("to" to to, "what" to "Other")
    }
}

private fun tells(tell: List<Tell>): Array<dynamic> = tell.map(::told).toTypedArray()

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
fun liveAt(live: String, nowMs: Double): String = answer(liveFrom(read(live)).decide(Event.TimePassed(moment(nowMs))))

/**
 * Its reciter begins [live] from [device], or ends it ([ask] is "Begin" or "End"): the state alone, since nothing
 * of who else is in a live is kept yet. `{"live","tell"}`, with `"refused"` when the rules said no: the live is
 * then as the time of the request had left it.
 */
@JsExport
@Suppress("LongParameterList")
fun liveAsk(live: String, byId: String, byRole: String, device: String, ask: String, nowMs: Double): String {
    val asked = when (ask) {
        "Begin" -> StateAsk.Begin
        "End" -> StateAsk.End()
        else -> throw IllegalArgumentException("not asked of a live here")
    }
    return answer(liveFrom(read(live)).decide(Event.Asked(asker(byId, byRole, device), asked, moment(nowMs))))
}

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
    return when (val answer = liveFrom(read(live)).replan(holder(byId, byRole), ask, moment(nowMs))) {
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
