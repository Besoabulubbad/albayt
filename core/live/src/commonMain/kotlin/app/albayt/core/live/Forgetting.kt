package app.albayt.core.live

/**
 * [person]'s account was deleted, at [now]: nothing of them stays in the live (ADR 0054, "deleting an account
 * deletes it ... at once"). They are out of it with their seat and their hand; what they wrote, asked, reported and
 * nudged is gone, and so is what was reported or decided of them. A place they had set stays, as the reciter's. No
 * notice names them: a hand of theirs is gone from the state, and nobody is told whose it was.
 *
 * PROPOSED: **a live whose reciter deleted his account ends,** when it runs. He cannot return to it and nobody else
 * can become its reciter, so waiting for him would be waiting for nobody.
 */
fun LiveState.forget(person: PersonId, now: Moment): Outcome.Done {
    val live = Step(this).settled(later(asOf, now))
    val gone = when {
        !live.state.phase.running && live.state.phase != Phase.AfterChat -> live
        else -> live.change(live.state.asOf) { it.forgotten(person) }.settled(live.state.asOf)
    }
    return Outcome.Done(gone.state, gone.tell)
}

private fun LiveState.forgotten(person: PersonId): Step {
    if (person == reciter && phase.running) return ending(EndReason.ReciterAway, keepChat = false)
    val seated = seatOf(person) != null
    val theirs = chat.messages.filter { it.by == person }
    val left = without(person).copy(
        removed = removed - person,
        chat = chat.without(person),
        place = place?.withoutItsSetter(person, reciter),
        chosen = chosen?.withoutItsSetter(person, reciter),
        shown = shown?.withoutItsSetter(person, reciter),
        questions = questions.filterNot { it.by == person },
        nudges = nudges - person,
    )
    return Step(
        left,
        listOfNotNull(
            everyone(Notice.StageChanged).takeIf { seated },
        ) + theirs.map { everyone(Notice.MessageGone(it.id)) },
    )
}

private fun Chat.without(person: PersonId): Chat = copy(
    messages = messages.filterNot { it.by == person }.map {
        it.copy(
            reports = it.reports - person,
            likes = it.likes - person,
            dislikes = it.dislikes - person,
            // Their name stays as the words another person wrote; it names nobody any more.
            mentions = it.mentions.filterNot { mention -> mention.person == person },
        )
    },
    stopped = stopped - person,
    reportedPeople = (reportedPeople - person).mapValues { it.value - person }.filterValues { it.isNotEmpty() },
    lately = lately - person,
)

private fun SetPlace.withoutItsSetter(person: PersonId, reciter: PersonId): SetPlace =
    if (by == person) copy(by = reciter) else this
