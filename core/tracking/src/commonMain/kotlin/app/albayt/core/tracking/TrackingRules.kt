package app.albayt.core.tracking

import app.albayt.core.live.Moment

/**
 * The tracking of a live begins, with the live: in تلاوة, with no place. Listeners are shown none until a lock the
 * rules take or a person gives one.
 *
 * With no [automatic] numbers the mode is يدوي and cannot be anything else: the automatic mode is switched on by
 * handing its numbers in, and they come from the first trial (docs/specs/tracking-rules.md, "The numbers").
 */
fun startTracking(
    range: TrackingRange,
    quran: QuranShape,
    now: Moment,
    automatic: TrackingNumbers? = null,
    /** The brief, 7.7: "do not move; tell the moderator in one line". M4's switch turns the telling off. */
    tellOutside: Boolean = true,
    /** "مقفل (... the default)", the brief, 7.7; يدوي where there is no engine, or the reciter chose it (S2c). */
    mode: Mode = if (automatic == null) Mode.ByHand else Mode.Locked,
): TrackingOpening {
    val span = when (range) {
        TrackingRange.Anywhere -> null
        is TrackingRange.Of -> quran.span(range.portion) ?: return TrackingOpening.Refused(TrackingRefusal.NoSuchPlace)
    }
    if (mode.follows && automatic == null) return TrackingOpening.Refused(TrackingRefusal.NotSwitchedOn)
    val state = TrackingState(
        mode = mode,
        range = range,
        span = span,
        tellOutside = tellOutside,
        automatic = automatic,
        reciting = true,
        asOf = now,
        quietSince = now,
    )
    return TrackingOpening.Opened(state, listOfNotNull(state.resumeFrom().takeIf { state.listens }))
}

/**
 * The tracking's rules, whole: what an event does to what listeners are shown. It gives the next state with what
 * must be told to whom, or a refusal that says why. It has no clock, no sound and no network: the event carries its
 * moment, and a moment earlier than the state's own is read as the state's (time never goes back). [quran] is the
 * Quran's own counts, which the rules hold none of.
 */
fun TrackingState.decide(event: TrackingEvent, quran: QuranShape): TrackingOutcome {
    val now = if (event.at > asOf) event.at else asOf
    val before = at(now)
    val verdict = when (event) {
        is TrackingEvent.TimePassed -> Verdict.Yes(before)
        is TrackingEvent.Heard -> before.heard(event, quran)
        is TrackingEvent.Listening -> before.listening(event.mark)
        is TrackingEvent.Acted -> before.acted(event, quran)
        is TrackingEvent.Recitation -> before.recitation(event.on)
    }
    return when (verdict) {
        is Verdict.No -> before.stamped(this).let { TrackingOutcome.Refused(verdict.why, it, tells(it)) }
        is Verdict.Yes -> verdict.state.at(now).stamped(this).let { TrackingOutcome.Done(it, tells(it)) }
    }
}

internal sealed interface Verdict {
    data class No(val why: TrackingRefusal) : Verdict
    data class Yes(val state: TrackingState) : Verdict
}

internal fun no(why: TrackingRefusal): Verdict = Verdict.No(why)

/** The state at [now]: an engine that should be listening and has said nothing for too long is quiet. */
private fun TrackingState.at(now: Moment): TrackingState {
    val numbers = automatic
    return copy(asOf = now, quiet = numbers != null && listens && now - quietSince >= numbers.quietAfter)
}

/** The revision grows when something other than the moment changed. */
private fun TrackingState.stamped(from: TrackingState): TrackingState =
    if (copy(asOf = from.asOf, revision = from.revision) == from) this else copy(revision = from.revision + 1)

internal fun TrackingState.resumeFrom(): TrackingTell =
    TrackingTell(Told.TheEngine, TrackingNotice.ResumeFrom(resumes, followed.place?.ayah))

/** What must be told of the change from this state to [next]. Told from the states, so never told twice. */
private fun TrackingState.tells(next: TrackingState): List<TrackingTell> {
    val sees = next.forListeners()
    val outside = next.followed.outside
    val elsewhere = next.followed.elsewhere
    return listOfNotNull(
        TrackingTell(Told.Everyone, TrackingNotice.Shows(sees)).takeIf { sees != forListeners() },
        outside?.takeIf { it != followed.outside && next.tellOutside && next.mode == Mode.Locked }?.let {
            TrackingTell(Told.ThoseWhoRun, TrackingNotice.HeardOutside(it, next.followed.place?.ayah))
        },
        elsewhere?.takeIf { it != followed.elsewhere }?.let {
            TrackingTell(Told.ThoseWhoRun, TrackingNotice.HeardElsewhere(it, next.followed.place?.ayah))
        },
        TrackingTell(Told.ThoseWhoRun, TrackingNotice.RunnersChanged)
            .takeIf { next.forThoseWhoRun() != forThoseWhoRun() },
        next.resumeFrom().takeIf { next.resumes != resumes && next.listens },
    )
}

/** The engine is told where to resume from: what it heard before counts for nothing, and its count starts again. */
internal fun TrackingState.resumed(followed: Followed): TrackingState = copy(
    resumes = resumes + 1,
    followed = followed.copy(heardUpTo = Followed.NOTHING_HEARD, named = false),
    waiting = emptyList(),
    quietSince = asOf,
)

/** What only a report of the engine keeps alive: forgotten when the engine starts over or is not listened to. */
internal fun Followed.forgetting(): Followed =
    copy(confidence = null, pending = null, run = null, candidates = emptyList(), outside = null, elsewhere = null)

/** The engine began to listen, or began again: its reports count from here, and the head says it is finding. */
private fun TrackingState.listening(mark: Mark): Verdict = when {
    automatic == null || !mode.follows -> no(TrackingRefusal.ByHand)
    !reciting -> no(TrackingRefusal.NotReciting)
    mark in marks -> no(TrackingRefusal.AlreadySo)
    else -> Verdict.Yes(resumed(followed.forgetting().copy(head = Head.Finding)).copy(marks = marks + mark))
}

/** تلاوة began again, or stopped for a break. In a break the engine is not listened to, and the place is held. */
private fun TrackingState.recitation(on: Boolean): Verdict = when {
    on == reciting -> no(TrackingRefusal.AlreadySo)
    !on -> {
        // How long he recited since a person's word is kept over the break, and goes on being counted after it.
        val held = followed.held?.let { Held(since = asOf, before = it.recitedBy(asOf)) }
        Verdict.Yes(copy(reciting = false, followed = followed.forgetting().copy(held = held), waiting = emptyList()))
    }
    else -> {
        val held = followed.held?.copy(since = asOf)
        Verdict.Yes(copy(reciting = true).resumed(followed.forgetting().copy(held = held, head = Head.Finding)))
    }
}
