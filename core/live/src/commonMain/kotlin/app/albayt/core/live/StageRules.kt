package app.albayt.core.live

/** The stage of nine, the hand and the microphones (the brief, 7.2, 7.5 and 7.7; the answers, points 11 and 13). */
internal fun LiveState.stage(by: Asker, ask: StageAsk): Verdict = when (ask) {
    StageAsk.RaiseHand -> raiseHand(by)
    StageAsk.TakeBackHand -> takeBackHand(by)
    is StageAsk.Accept -> answerHand(by, ask.person, accept = true)
    is StageAsk.Decline -> answerHand(by, ask.person, accept = false)
    StageAsk.ComeDown -> comeDown(by)
    StageAsk.OpenMic -> openMic(by)
    StageAsk.CloseMic -> closeMic(by)
    is StageAsk.Mute -> actOnASpeaker(by, ask.person, takeDown = false)
    is StageAsk.TakeDown -> actOnASpeaker(by, ask.person, takeDown = true)
    is StageAsk.Remove -> remove(by, ask.person)
}

private fun LiveState.takeBackHand(by: Asker): Verdict = when {
    handOf(by.id) == null -> no(Refusal.NoSuchRequest)
    else -> yes(copy(hands = hands.filterNot { it.person == by.id }), thoseWhoRun(Notice.HandGone(by.id)))
}

/** «غادر المنصة». The reciter's seat is his while the live runs. */
private fun LiveState.comeDown(by: Asker): Verdict = when {
    seatOf(by.id) == null -> no(Refusal.NotOnTheStage)
    isReciter(by.id) -> no(Refusal.NotForTheReciter)
    else -> yes(copy(stage = stage.filterNot { it.person == by.id }), everyone(Notice.StageChanged))
}

/** "One tap sends the request." A full stage does not refuse it: it waits for a seat (point 13). */
private fun LiveState.raiseHand(by: Asker): Verdict = when {
    seatOf(by.id) != null -> no(Refusal.AlreadyOnTheStage)
    handOf(by.id) != null -> no(Refusal.AlreadySo)
    else -> {
        val full = stage.size >= numbers.stageSeats
        yes(
            copy(hands = hands + Hand(by.id, by.device, asOf)),
            listOfNotNull(
                thoseWhoRun(Notice.HandRaised(by.id, full)),
                onlyTo(by.id, Notice.StageIsFullNow).takeIf { full },
            ),
        )
    }
}

/**
 * Accepting or declining a raised hand: the reciter's and the moderators', in a break ("Join requests: can be sent;
 * answered in the break", the brief, 7.1), and never one's own. An accepted person sits with the microphone closed:
 * the app asks the phone for it first (X2), and then asks here to open it.
 */
private fun LiveState.answerHand(by: Asker, person: PersonId, accept: Boolean): Verdict {
    val hand = handOf(person)
    return when {
        !runs(by) -> no(Refusal.NotAModerator)
        phase == Phase.Reciting -> no(Refusal.NotDuringRecitation)
        person == by.id -> no(Refusal.NotYourOwn)
        hand == null -> no(Refusal.NoSuchRequest)
        !accept -> yes(
            copy(hands = hands - hand),
            onlyTo(person, Notice.Declined),
            thoseWhoRun(Notice.HandGone(person)),
        )
        // "Never more than nine with the reciter."
        stage.size >= numbers.stageSeats -> no(Refusal.StageFull)
        else -> yes(
            copy(hands = hands - hand, stage = stage + Seat(person, hand.device, micOpen = false)),
            onlyTo(person, Notice.Accepted),
            everyone(Notice.StageChanged),
        )
    }
}

/**
 * "In تلاوة every microphone but the reciter's is closed, and an open request is refused." The reciter's own is his
 * to open and to close in either state (the owner, 27 December 2026; live-rules.md, "Ruled", 2); that it starts
 * closed in a break is engineering's. His seat may be on another of his phones: he is heard from the one whose
 * sound the voice server has.
 */
private fun LiveState.openMic(by: Asker): Verdict {
    val seat = seatOf(by.id)
    return when {
        seat == null -> no(Refusal.NotOnTheStage)
        isReciter(by.id) -> when {
            seat.micOpen -> no(Refusal.AlreadySo)
            else -> yes(withSeat(seat.copy(micOpen = true)), everyone(Notice.StageChanged))
        }
        phase == Phase.Reciting -> no(Refusal.OnlyTheReciterIsHeard)
        seat.device != by.device -> no(Refusal.SeatOnAnotherPhone)
        seat.micOpen -> no(Refusal.AlreadySo)
        else -> yes(withSeat(seat.copy(micOpen = true)), everyone(Notice.StageChanged))
    }
}

private fun LiveState.closeMic(by: Asker): Verdict {
    val seat = seatOf(by.id)
    return when {
        seat == null -> no(Refusal.NotOnTheStage)
        !seat.micOpen -> no(Refusal.AlreadySo)
        else -> yes(withSeat(seat.copy(micOpen = false)), everyone(Notice.StageChanged))
    }
}

/** Muting a speaker or taking them off the stage. "A moderator cannot mute or remove the reciter." */
private fun LiveState.actOnASpeaker(by: Asker, person: PersonId, takeDown: Boolean): Verdict {
    val seat = seatOf(person)
    return when {
        !runs(by) -> no(Refusal.NotAModerator)
        person == by.id -> no(Refusal.NotYourOwn)
        isReciter(person) -> no(Refusal.NotTheReciterEver)
        seat == null -> no(Refusal.NoSuchPerson)
        takeDown -> yes(copy(stage = stage - seat), onlyTo(person, Notice.TakenDown), everyone(Notice.StageChanged))
        !seat.micOpen -> no(Refusal.AlreadySo)
        else -> yes(
            withSeat(seat.copy(micOpen = false)),
            onlyTo(person, Notice.MutedByAModerator),
            everyone(Notice.StageChanged),
        )
    }
}

/** "They cannot rejoin this live": every later request of theirs is refused until it ends. */
private fun LiveState.remove(by: Asker, person: PersonId): Verdict = when {
    !runs(by) -> no(Refusal.NotAModerator)
    person == by.id -> no(Refusal.NotYourOwn)
    isReciter(person) -> no(Refusal.NotTheReciterEver)
    person !in people -> no(Refusal.NoSuchPerson)
    else -> yes(
        without(person).copy(removed = removed + person),
        listOfNotNull(
            onlyTo(person, Notice.RemovedFromTheLive),
            everyone(Notice.StageChanged).takeIf { seatOf(person) != null },
            thoseWhoRun(Notice.HandGone(person)).takeIf { handOf(person) != null },
        ),
    )
}
