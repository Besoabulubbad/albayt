package app.albayt.core.live

/**
 * A reciter sets a live: for a later hour ([at], the moment of the plan's day and minute), or to begin now (null),
 * which puts it straight in his check before going live.
 *
 * A «قارئ» sets and begins a live, and so does an owner, who is then that live's reciter with everything the reciter
 * may do (the owner, 26 December 2026; docs/specs/live-rules.md, "Ruled"). Nobody else does.
 */
fun openLive(
    id: LiveId,
    by: Asker,
    plan: Plan,
    at: Moment?,
    now: Moment,
    subjects: Set<SubjectId>,
    numbers: LiveNumbers = LiveNumbers(),
): Opening = when {
    !by.role.signedIn -> Opening.Refused(Refusal.NeedsAccount)
    !by.role.recites -> Opening.Refused(Refusal.NotAReciter)
    // An hour that has passed is no hour to announce (this module's own; docs/specs/live-rules.md, "Proposed").
    at != null && at <= now -> Opening.Refused(Refusal.HourPassed)
    else -> {
        val live = LiveState(
            id = id,
            plan = plan,
            at = at,
            reciter = by.id,
            subjects = subjects,
            numbers = numbers,
            phase = if (at == null) Phase.AboutToBegin else Phase.Scheduled,
            asOf = now,
            openedAt = now,
        )
        Step(live).settled(now).let { Opening.Opened(it.state, it.tell) }
    }
}

/**
 * The live's rules, whole: what an event does to a live. It gives the next state with what must be told to whom, or
 * a refusal that says why. It has no network and no clock: the event carries its moment, and a moment earlier than
 * the state's own is read as the state's (time never goes back).
 *
 * The same function decides on the service, which is believed, and on a phone, which only shows or hides.
 */
fun LiveState.decide(event: Event): Outcome {
    val now = later(asOf, event.at)
    val before = Step(this).settled(now)
    return when (event) {
        is Event.TimePassed -> Outcome.Done(before.state, before.tell)
        is Event.PlaceHeard -> before.heard(event.count, event.ayah, now)
        is Event.Dropped -> before.change(now) { it.dropped(event) }.settled(now).done()
        is Event.RoleChanged -> before.change(now) { it.roleChanged(event.person, event.role) }.settled(now).done()
        is Event.Asked -> before.asked(event.by, event.ask, now)
    }
}

private fun Step.done(): Outcome = Outcome.Done(state, tell)

private fun Step.asked(by: Asker, ask: Ask, now: Moment): Outcome {
    // The role the service read from the sign-in is the truth of this request, also when the live had not heard.
    val known = if (state.knowsRoleOf(by)) this else change(now) { it.roleChanged(by.id, by.role) }.settled(now)
    return when (val verdict = known.state.judge(by, ask)) {
        is Verdict.No -> Outcome.Refused(verdict.why, known.state, known.tell)
        is Verdict.Yes -> known.change(now) { verdict.step }.settled(now).done()
    }
}

private fun LiveState.knowsRoleOf(by: Asker): Boolean {
    val asReciter = by.id != reciter || reciterHolds == by.role.recites || (phase.running && !reciterHolds)
    return asReciter && people[by.id]?.role.let { it == null || it == by.role }
}

/** The order every request is judged in: the live, then the person, then their part, then the state. */
private fun LiveState.judge(by: Asker, ask: Ask): Verdict {
    val refusal = closedTo(by, ask) ?: personRefusal(by, ask)
    if (refusal != null) return no(refusal)
    return when (ask) {
        is StateAsk -> state(by, ask)
        is PresenceAsk -> presence(by, ask)
        is StageAsk -> stage(by, ask)
        is ChatAsk -> chat(by, ask)
        is PlaceAsk -> place(by, ask)
    }
}

/** What the live's own phase, or a removal, refuses whoever asks. */
private fun LiveState.closedTo(by: Asker, ask: Ask): Refusal? = when {
    phase == Phase.Ended -> Refusal.LiveEnded
    // "A removed person's later requests are all refused" (docs/testing/live.md).
    by.id in removed -> Refusal.Removed
    ask == StateAsk.Begin -> Refusal.LiveEnded.takeIf { phase == Phase.AfterChat }
    phase == Phase.Scheduled || phase == Phase.AboutToBegin -> Refusal.NotBegun
    phase == Phase.AfterChat && !ask.worksInTheKeptChat -> Refusal.LiveEnded
    else -> null
}

/** In the kept chat there is no sound and no stage: only coming, going and the chat's own requests. */
private val Ask.worksInTheKeptChat: Boolean
    get() = this is ChatAsk || this is StageAsk.Remove || this is PresenceAsk && this != PresenceAsk.Enter(Way.Card)

/** What is refused for who the person is and how their phone is in the live. */
private fun LiveState.personRefusal(by: Asker, ask: Ask): Refusal? {
    val link = linkOf(by)
    return when {
        ask == StateAsk.Begin || ask is PresenceAsk.Enter -> null
        ask == PresenceAsk.Leave -> Refusal.NotInTheLive.takeIf { link == null }
        // "A visitor can listen and nothing else."
        !by.role.signedIn -> Refusal.NeedsAccount
        link == null || link.lostAt != null -> Refusal.NotInTheLive
        // "A person who listens from the card counts as a listener and can do nothing else."
        link.way == Way.Card -> Refusal.ListeningOnly
        else -> null
    }
}

// The reciter's button and the end.

private fun LiveState.state(by: Asker, ask: StateAsk): Verdict = when (ask) {
    StateAsk.Begin -> begin(by)
    StateAsk.StartBreak -> when {
        !isReciter(by.id) -> no(Refusal.NotTheReciter)
        phase != Phase.Reciting -> no(Refusal.AlreadySo)
        else -> yes(fixedForTheBreak().withTheRecitersMicrophone(open = false).copy(phase = Phase.Break), breakTells())
    }
    StateAsk.Resume -> when {
        !isReciter(by.id) -> no(Refusal.NotTheReciter)
        phase != Phase.Break -> no(Refusal.AlreadySo)
        else -> resume()
    }
    is StateAsk.End -> end(by, ask.keepChat)
}

/** "Who may end a live: the reciter at any time; a moderator only while the reciter is away" (point 13). */
private fun LiveState.end(by: Asker, keepChat: Boolean): Verdict = when {
    isReciter(by.id) -> Verdict.Yes(ending(EndReason.ByTheReciter, keepChat))
    !by.role.moderates -> no(Refusal.NotTheReciter)
    phase != Phase.ReciterAway -> no(Refusal.ReciterIsHere)
    // PROPOSED: the choice to keep the chat is drawn for the reciter alone (S7); a moderator's end keeps none.
    else -> Verdict.Yes(ending(EndReason.ByAModerator, keepChat = false))
}

private fun LiveState.breakTells(): List<Tell> = listOfNotNull(
    everyone(Notice.PhaseIs(Phase.Break)),
    shown?.let { everyone(Notice.ShownIs(it.ayah)) },
    everyone(Notice.StageChanged).takeIf { seatOf(reciter)?.micOpen == true },
)

/** "The live starts in تلاوة with the chat off" (the brief, 7.8). The reciter is on the stage, and heard. */
private fun LiveState.begin(by: Asker): Verdict = when {
    by.id != reciter -> no(Refusal.NotTheReciter)
    !by.role.recites || !reciterHolds -> no(Refusal.NotAReciter)
    phase.running -> no(Refusal.AlreadySo)
    else -> yes(
        copy(
            phase = Phase.Reciting,
            beganAt = asOf,
            people = mapOf(by.id to Present(by.role, mapOf(by.device to Link(Way.Inside, asOf)))),
            stage = listOf(Seat(by.id, by.device, micOpen = true)),
            chat = Chat(),
        ),
        everyone(Notice.PhaseIs(Phase.Reciting)),
        Tell(Audience.Reminded, Notice.Began),
    )
}

/** "When the reciter presses play: the chat closes, every microphone mutes, and everyone returns to the wheel." */
private fun LiveState.resume(): Verdict {
    val closed = stage.map { it.copy(micOpen = it.person == reciter) }
    return yes(
        copy(phase = Phase.Reciting, stage = closed, chat = chat.copy(open = false), chosen = null),
        listOfNotNull(
            everyone(Notice.PhaseIs(Phase.Reciting)),
            everyone(Notice.ChatIs(false)).takeIf { chat.open },
            everyone(Notice.StageChanged).takeIf { closed != stage },
        ),
    )
}

// Coming and going.

private fun LiveState.presence(by: Asker, ask: PresenceAsk): Verdict = when (ask) {
    is PresenceAsk.Enter -> enter(by, ask.way)
    PresenceAsk.Leave -> {
        val seatGoes = !isReciter(by.id) && seatOf(by.id)?.device == by.device
        val handGoes = handOf(by.id)?.device == by.device
        yes(
            withoutLink(by.id, by.device),
            listOfNotNull(
                everyone(Notice.StageChanged).takeIf { seatGoes },
                thoseWhoRun(Notice.HandGone(by.id)).takeIf { handGoes },
            ),
        )
    }
}

private fun LiveState.enter(by: Asker, way: Way): Verdict {
    val link = linkOf(by)
    if (link != null && link.way == way && link.lostAt == null) return no(Refusal.AlreadySo)
    // A phone that goes from the inside to the card can do nothing there: its seat and its hand go.
    val cleared = if (way == Way.Card && link != null) withoutLink(by.id, by.device) else this
    val links = cleared.people[by.id]?.links.orEmpty() + (by.device to Link(way, asOf))
    val entered = cleared.copy(people = cleared.people + (by.id to Present(by.role, links)))
    val back = isReciter(by.id) && way == Way.Inside && !isInside(by.id)
    return when {
        back -> entered.reciterIsBack(by)
        else -> yes(entered, listOfNotNull(everyone(Notice.StageChanged).takeIf { cleared.stage != stage }))
    }
}

/**
 * "If he returns: «عاد القارئ». The live stays in استراحة until he presses play" (point 13). His microphone is as he
 * left it: back within ten seconds, he recites on, or it is closed as he had closed it; later it is a break's.
 */
private fun LiveState.reciterIsBack(by: Asker): Verdict {
    val seated = copy(
        reciterLostAt = null,
        stage = stage.map { if (it.person == reciter) it.copy(device = by.device) else it },
    )
    return if (phase == Phase.ReciterAway) {
        yes(
            seated.copy(phase = Phase.Break),
            everyone(Notice.ReciterIsBack),
            everyone(Notice.PhaseIs(Phase.Break)),
        )
    } else {
        yes(seated)
    }
}

// What the service raises itself.

/** A phone's connection dropped. One that came back since, or is known to be lost, changes nothing. */
private fun LiveState.dropped(event: Event.Dropped): Step {
    val present = people[event.person]
    val link = present?.links?.get(event.device)?.takeIf { it.lostAt == null && it.since <= event.at }
    if (present == null || link == null) return Step(this)
    val seat = seatOf(event.person)?.takeIf { it.device == event.device && it.micOpen && !isReciter(event.person) }
    val links = present.links + (event.device to link.copy(lostAt = asOf))
    val lost = copy(
        people = people + (event.person to present.copy(links = links)),
        stage = if (seat == null) stage else stage.map { if (it == seat) it.copy(micOpen = false) else it },
    ).reciterMayBeLost()
    return Step(lost, listOfNotNull(everyone(Notice.StageChanged).takeIf { seat != null }))
}

/**
 * "A change takes effect at once, also in the middle of a live" (ADR 0040). PROPOSED (the map of stage 5, point 18):
 * a reciter who loses the role while his live runs is a reciter who is away, from that second, and does not become
 * this live's reciter again; a seat on the stage stays a seat. "The role" is any that may recite ([Role.recites]):
 * a «قارئ» whom the server makes an owner stays his live's reciter, and an owner made a member is away.
 */
internal fun LiveState.roleChanged(person: PersonId, role: Role): Step {
    val present = people[person]
    val known = if (present == null) this else copy(people = people + (person to present.copy(role = role)))
    val told = listOfNotNull(
        onlyTo(person, Notice.RoleIs(role)).takeIf { present != null && present.role != role },
        everyone(Notice.StageChanged).takeIf { present != null && present.role != role && seatOf(person) != null },
    )
    return when {
        person != reciter || phase == Phase.Ended || phase == Phase.AfterChat -> Step(known, told)
        !phase.running -> Step(known.copy(reciterHolds = role.recites), told)
        role.recites || !reciterHolds -> Step(known, told)
        else -> {
            val lost = known.copy(reciterHolds = false, reciterLostAt = reciterLostAt ?: asOf)
            val waiting = if (phase == Phase.ReciterAway) Step(lost) else lost.waitingForTheReciter()
            Step(waiting.state, told + waiting.tell)
        }
    }
}
