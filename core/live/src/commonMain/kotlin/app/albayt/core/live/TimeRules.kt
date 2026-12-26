package app.albayt.core.live

/** Something the passing of time brings, and the moment it is due. */
private class Due(val at: Moment, val make: (LiveState) -> Step)

/**
 * Brings the state to [now]: everything time has made due is done, each at its own moment and in their order, so
 * that the state at a moment does not depend on how often the service said that time passed.
 */
internal tailrec fun Step.settled(now: Moment): Step {
    val instantly = state.instantly()
    if (instantly != null) return change(state.asOf) { instantly }.settled(now)
    val due = state.due()
    if (due == null || due.at > now) return copy(state = state.copy(asOf = later(state.asOf, now)))
    return change(due.at, due.make).settled(now)
}

/** What a state cannot stay in for a moment. */
private fun LiveState.instantly(): Step? = when {
    // "With no moderator in the live, it ends by itself ... as soon as fewer than 3 listeners remain" (point 13).
    phase == Phase.ReciterAway && moderatorsInside.isEmpty() && listeners < numbers.fewestListeners ->
        ending(EndReason.ReciterAway, keepChat = false)
    // PROPOSED (the map of stage 5, point 37): the kept chat is "with the moderators", so it closes when none of
    // those who hold its switch is in it.
    phase == Phase.AfterChat && moderatorsInside.isEmpty() && !isInside(reciter) -> afterChatOver()
    else -> null
}

private fun LiveState.due(): Due? = listOfNotNull(
    dueBeforeItBegins(),
    dueLostPhone(),
    dueReciterAway(),
    dueUnattended(),
    dueKeptChat(),
).minByOrNull { it.at }

private fun LiveState.dueBeforeItBegins(): Due? = when (phase) {
    Phase.Scheduled -> at?.let { hour ->
        Due(hour - numbers.remindBefore) { live ->
            Step(
                live.copy(phase = Phase.AboutToBegin),
                listOf(Tell(Audience.Reminded, Notice.AboutToBegin), everyone(Notice.PhaseIs(Phase.AboutToBegin))),
            )
        }
    }
    // PROPOSED (this module): a live nobody began ends an hour after its hour, so that one that repeats goes on.
    // Those who were told that it is about to begin are told that it did not.
    Phase.AboutToBegin -> Due((at ?: openedAt) + numbers.notBegunAfter) { live ->
        val ended = live.ending(EndReason.NotBegun, keepChat = false)
        if (live.toldItIsNear) ended.copy(tell = ended.tell + calledOff()) else ended
    }
    else -> null
}

/** A phone that lost its connection has stopped trying: its person is in the live from it no longer. */
private fun LiveState.dueLostPhone(): Due? {
    if (!phase.running && phase != Phase.AfterChat) return null
    val lost = people.flatMap { (person, present) ->
        present.links.mapNotNull { (device, link) -> link.lostAt?.let { Triple(it, person, device) } }
    }.filterNot { (_, person, _) -> isReciter(person) }.minByOrNull { it.first } ?: return null
    val (lostAt, person, device) = lost
    return Due(lostAt + numbers.connectionGivesUpAfter) { live ->
        val seatGoes = live.seatOf(person)?.device == device
        val handGoes = live.handOf(person)?.device == device
        Step(
            live.withoutLink(person, device),
            listOfNotNull(
                everyone(Notice.StageChanged).takeIf { seatGoes },
                thoseWhoRun(Notice.HandGone(person)).takeIf { handGoes },
            ),
        )
    }
}

/** "Ten seconds after his connection drops, the live moves to استراحة by itself" (point 13). */
private fun LiveState.dueReciterAway(): Due? =
    reciterLostAt?.takeIf { phase == Phase.Reciting || phase == Phase.Break }
        ?.let { lostAt -> Due(lostAt + numbers.reciterAwayAfter) { it.waitingForTheReciter() } }

/** "Ten minutes after the reciter dropped, or after the last moderator left if that was later" (point 13). */
private fun LiveState.dueUnattended(): Due? =
    reciterLostAt?.takeIf { phase == Phase.ReciterAway && moderatorsInside.isEmpty() }
        ?.let { lostAt ->
            Due(later(lostAt, moderatorsLeftAt) + numbers.unattendedEndsAfter) {
                it.ending(EndReason.ReciterAway, keepChat = false)
            }
        }

private fun LiveState.dueKeptChat(): Due? =
    endedAt?.takeIf { phase == Phase.AfterChat }?.let { Due(it + numbers.chatKeptFor) { live -> live.afterChatOver() } }
