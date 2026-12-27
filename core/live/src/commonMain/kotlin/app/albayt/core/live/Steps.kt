package app.albayt.core.live

/** A state on its way through one event, with what is to be told so far. */
internal data class Step(val state: LiveState, val tell: List<Tell> = emptyList()) {
    /**
     * One change, made at [at]. The revision grows when something changed, and the moment the live was left with no
     * moderator is noted here, for every change alike.
     */
    fun change(at: Moment, make: (LiveState) -> Step): Step {
        val from = state.copy(asOf = later(state.asOf, at))
        val made = make(from)
        val watched = if (from.moderatorsInside.isNotEmpty() && made.state.moderatorsInside.isEmpty()) {
            made.state.copy(moderatorsLeftAt = from.asOf)
        } else {
            made.state
        }
        val next = if (watched == from) from else watched.copy(revision = from.revision + 1)
        return Step(next, tell + made.tell)
    }
}

/** What the rules say to a request: no, and why; or yes, with the state it leaves and what is told. */
internal sealed interface Verdict {
    data class No(val why: Refusal) : Verdict
    data class Yes(val step: Step) : Verdict
}

internal fun no(why: Refusal): Verdict = Verdict.No(why)

internal fun yes(state: LiveState, vararg tell: Tell): Verdict = Verdict.Yes(Step(state, tell.toList()))

internal fun yes(state: LiveState, tell: List<Tell>): Verdict = Verdict.Yes(Step(state, tell))

internal fun everyone(what: Notice) = Tell(Audience.Everyone, what)

internal fun thoseWhoRun(what: Notice) = Tell(Audience.ThoseWhoRun, what)

internal fun onlyTo(person: PersonId, what: Notice) = Tell(Audience.OnlyTo(person), what)

/** The reciter or a moderator: who accepts, declines, mutes, takes down, removes and moves the place. */
internal fun LiveState.runs(by: Asker): Boolean = isReciter(by.id) || by.role.moderates

internal fun LiveState.linkOf(by: Asker): Link? = people[by.id]?.links?.get(by.device)

// What several rules do to the state.

/** Takes one phone out. Its seat and its raised hand go with it; the reciter's seat is his while the live runs. */
internal fun LiveState.withoutLink(person: PersonId, device: DeviceId): LiveState {
    val present = people[person] ?: return this
    val links = present.links - device
    val seatGoes = !isReciter(person) && seatOf(person)?.device == device
    return copy(
        people = if (links.isEmpty()) people - person else people + (person to present.copy(links = links)),
        stage = if (seatGoes) stage.filterNot { it.person == person } else stage,
        hands = hands.filterNot { it.person == person && it.device == device },
    ).reciterMayBeLost()
}

/** Takes a person out whole. */
internal fun LiveState.without(person: PersonId): LiveState = copy(
    people = people - person,
    stage = stage.filterNot { it.person == person },
    hands = hands.filterNot { it.person == person },
).reciterMayBeLost()

/** Notes the moment the reciter was last in the live, once he is in it from no phone. */
internal fun LiveState.reciterMayBeLost(): LiveState {
    val heIsTheReciter = phase.running && reciterHolds
    return if (heIsTheReciter && reciterLostAt == null && !isInside(reciter)) copy(reciterLostAt = asOf) else this
}

internal fun LiveState.withSeat(seat: Seat): LiveState =
    copy(stage = stage.map { if (it.person == seat.person) seat else it })

/** The stage with the reciter's own microphone [open] or closed. */
internal fun LiveState.withTheRecitersMicrophone(open: Boolean): LiveState =
    copy(stage = stage.map { if (it.person == reciter) it.copy(micOpen = open) else it })

/** The fixed ayah of a break that starts now: the one the reciter chose, or the last one recited. */
internal fun LiveState.fixedForTheBreak(): LiveState {
    val fixed = chosen ?: place ?: shown
    return copy(shown = fixed, chosen = null, everShown = everShown + listOfNotNull(fixed?.ayah))
}

/** استراحة by itself: the live waits for its reciter. He is not heard; the others are as a break has them. */
internal fun LiveState.waitingForTheReciter(): Step {
    val held = if (phase == Phase.Reciting) fixedForTheBreak() else this
    val next = held.withTheRecitersMicrophone(open = false).copy(phase = Phase.ReciterAway)
    return Step(next, listOf(everyone(Notice.ReciterIsAway), everyone(Notice.PhaseIs(Phase.ReciterAway))))
}

/** The live ends. With [keepChat] its chat stays for two hours; otherwise nothing of it stays. */
internal fun LiveState.ending(reason: EndReason, keepChat: Boolean): Step {
    val next = plan.next(recited = beganAt != null)?.let { Tell(Audience.TheService, Notice.NextTimeIs(it)) }
    val ended = copy(endedAt = asOf, endReason = reason)
    val state = if (keepChat) ended.afterChat() else ended.over()
    return Step(state, listOfNotNull(everyone(Notice.Ended(reason, keepChat)), next))
}

/** Ended, the chat kept: no sound, no stage, and nobody who was only listening. */
private fun LiveState.afterChat(): LiveState {
    val inside = people
        .mapValues { (_, person) -> person.copy(links = person.links.filterValues { it.way == Way.Inside }) }
        .filterValues { it.links.isNotEmpty() }
    return copy(
        phase = Phase.AfterChat,
        people = inside,
        stage = emptyList(),
        hands = emptyList(),
        nudges = emptyMap(),
        chosen = null,
        chat = chat.copy(open = true),
    )
}

/** Over: the chat's text, its reports and everyone's place in the live are gone. */
internal fun LiveState.over(): LiveState = copy(
    phase = Phase.Ended,
    people = emptyMap(),
    stage = emptyList(),
    hands = emptyList(),
    nudges = emptyMap(),
    chosen = null,
    chat = Chat(),
)

/** The two hours are over, or a moderator closed the chat. */
internal fun LiveState.afterChatOver(): Step =
    Step(over(), listOf(everyone(Notice.ChatIs(false)), everyone(Notice.PhaseIs(Phase.Ended))))
