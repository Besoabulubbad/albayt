package app.albayt.core.live

/**
 * Why a plan cannot be a live's as it is written (S1). The page that writes it holds itself to this before it asks,
 * so none of these is ever said to a person as a refusal: a plan that arrives at the service with one of them is a
 * request the app should never have sent.
 */
enum class PlanFault {
    /** Nothing but spaces where the title stands. */
    NoTitle,

    /** Longer than the longest title. */
    TitleTooLong,

    /** A hizb that is not one of the sixty, a juz of the thirty or a surah of the 114; a range upside down. */
    NoSuchPortion,

    /** A minute that is not one of a day's. */
    NoSuchMinute,

    /** «أيام محددة» with no day chosen. */
    NoDays,

    /** «أيام محددة», and the plan's own day is not one of them: "on Monday, repeating: Friday". */
    DayNotAmongDays,
}

/** A title as it is kept: without the spaces around it, and with one space wherever there were several. */
fun titleAsKept(title: String): String = nameAsKept(title)

/**
 * What is wrong with [plan] as a live's plan, or null. PROPOSED (no document gives a title's length): a title is 1
 * to 60 characters once the spaces around it are gone ([LiveNumbers.titleLength]).
 *
 * **A live that repeats on chosen days has its first time on one of them** (engineering's ruling, 2026-12-26;
 * design-requests.md, "Decided, not asked"). The repeat only ever says which day comes after a time
 * ([Repeat.dayAfter]), so by themselves the rules would keep "Monday, repeating: Friday" as one time on a Monday
 * and then every Friday: a schedule no reciter means, and a line no listener can read. A plan whose day is not
 * among its days is a fault, on the reciter's own calendar, where both are written. The next time of a repeat is
 * always one of its days, so only a plan that is sent can have it.
 *
 * Whether an ayah of a range exists is not asked here: the rules hold none of the Quran's data (docs/specs/
 * live-rules.md, "Left for the pieces that follow").
 */
fun planFault(plan: Plan, numbers: LiveNumbers = LiveNumbers()): PlanFault? {
    val title = titleAsKept(plan.title)
    val repeat = plan.repeat
    return when {
        title.isEmpty() -> PlanFault.NoTitle
        title.length > numbers.titleLength -> PlanFault.TitleTooLong
        !plan.portion.exists -> PlanFault.NoSuchPortion
        plan.minute !in 0 until MINUTES_IN_A_DAY -> PlanFault.NoSuchMinute
        repeat is Repeat.OnDays && repeat.days.isEmpty() -> PlanFault.NoDays
        repeat is Repeat.OnDays && plan.day.weekday !in repeat.days -> PlanFault.DayNotAmongDays
        else -> null
    }
}

internal val Portion.exists: Boolean
    get() = when (this) {
        is Portion.Hizb -> number in 1..Portion.HIZBS
        is Portion.Juz -> number in 1..Portion.HIZBS / Portion.HIZBS_IN_A_JUZ
        is Portion.Surah -> number in 1..Portion.SURAHS
        is Portion.Range ->
            from.surah in 1..Portion.SURAHS && to.surah in 1..Portion.SURAHS &&
                from.ayah >= 1 && to.ayah >= 1 &&
                (from.surah < to.surah || from.surah == to.surah && from.ayah <= to.ayah)
    }

/** What is asked of a live's place in the schedule, before it begins. */
sealed interface PlanAsk {
    /** Another title, portion, day, hour or repeat. [at] is the moment of the new plan's day and minute. */
    data class Change(val plan: Plan, val at: Moment) : PlanAsk

    /** Take it off the schedule. */
    data object Cancel : PlanAsk
}

/** What is answered to [PlanAsk]. */
sealed interface Replanned {
    /** The live as it now stands in the schedule. */
    data class Changed(val state: LiveState, val tell: List<Tell>) : Replanned

    /** It is off the schedule, and nothing of it is kept. */
    data class Cancelled(val tell: List<Tell>) : Replanned

    data class Refused(val why: Refusal) : Replanned
}

/**
 * Who may change or cancel a live that has not begun (the map of stage 5, "What this stage needs and no frame
 * draws", 12). PROPOSED, where every document is silent:
 *
 * - **Whoever set it,** while it has not begun. To change it he must still hold a role that may recite; to cancel
 *   it he need not: a person who lost the role takes off the schedule what he can no longer begin.
 * - **An owner,** any live: the schedule is the house's, and a live whose reciter cannot be reached is not left on
 *   it for an hour past its time.
 * - Nobody else. A live that has begun is ended, not cancelled; one that is over is gone.
 *
 * The same function says it on a phone, which shows or hides the two controls, and where it is believed.
 */
fun mayReplan(by: Holder, reciter: PersonId, phase: Phase, cancel: Boolean): Refusal? = when {
    phase == Phase.Ended || phase == Phase.AfterChat -> Refusal.LiveEnded
    !by.role.signedIn -> Refusal.NeedsAccount
    by.id != reciter && !by.role.isOwner -> Refusal.NotTheReciter
    phase.running -> Refusal.AlreadyBegun
    !cancel && !by.role.recites -> Refusal.NotAReciter
    else -> null
}

/**
 * A live that has not begun is changed, or taken off the schedule ([mayReplan]). Like every request it carries the
 * service's moment, and is judged on the live as that moment finds it: one whose hour passed an hour ago is over.
 *
 * - **A change** gives the live its new plan and hour, which must not have passed ([Refusal.HourPassed]). It is
 *   "about to begin" again only from ten minutes before the new hour.
 * - **Those who were told it is about to begin** are told that it is not so any more ([Notice.CalledOff]) when it is
 *   cancelled, or moved to an hour that is not near; a live that stays near is told of once.
 */
fun LiveState.replan(by: Holder, ask: PlanAsk, now: Moment): Replanned {
    val before = Step(this).settled(later(asOf, now))
    val live = before.state
    val refusal = mayReplan(by, live.reciter, live.phase, cancel = ask is PlanAsk.Cancel)
    if (refusal != null) return Replanned.Refused(refusal)
    val told = live.toldItIsNear
    return when (ask) {
        PlanAsk.Cancel -> Replanned.Cancelled(before.tell + listOfNotNull(calledOff().takeIf { told }))
        is PlanAsk.Change -> if (ask.at <= live.asOf) {
            Replanned.Refused(Refusal.HourPassed)
        } else {
            val moved = before.change(
                live.asOf,
            ) { Step(it.copy(plan = ask.plan, at = ask.at, phase = Phase.Scheduled)) }
                .settled(live.asOf)
            val near = moved.state.phase == Phase.AboutToBegin
            val tell = when {
                // Told once already, and still near: nobody is told a second time.
                told && near -> moved.tell.filterNot { it.to == Audience.Reminded }
                told -> listOf(calledOff()) + moved.tell
                else -> moved.tell
            }
            Replanned.Changed(moved.state, tell)
        }
    }
}

/** Why «ذكّرني», or "tell me of every live", was refused. */
enum class ReminderRefusal {
    /** There is no such live, or it is over. */
    NoSuchLive,

    /** It has begun: there is nothing left to be reminded of. */
    AlreadyBegun,

    /**
     * Nobody is signed in. A reminder is sent to a phone, and a phone's address is kept only with an account
     * (ADR 0054, amended): a visitor is offered the way in, and no second way to keep an address is built.
     */
    NeedsAccount,
}

/**
 * Whether [by] may ask to be reminded of a live in [phase] (null: there is no such live), or take that back
 * ([on] false). A reminder is its person's, kept with their account for each live.
 */
fun reminderRefusal(by: Role, phase: Phase?, on: Boolean): ReminderRefusal? = when {
    !by.signedIn -> ReminderRefusal.NeedsAccount
    phase == null || phase == Phase.Ended || phase == Phase.AfterChat -> ReminderRefusal.NoSuchLive
    on && phase.running -> ReminderRefusal.AlreadyBegun
    else -> null
}

/** Those who asked were told, ten minutes before its hour, that this live is about to begin. */
internal val LiveState.toldItIsNear: Boolean get() = phase == Phase.AboutToBegin && at != null

internal fun calledOff() = Tell(Audience.Reminded, Notice.CalledOff)

private const val MINUTES_IN_A_DAY = 24 * 60
