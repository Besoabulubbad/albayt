package app.albayt.core.live

/** The place by hand, the shown ayah, the questions and the nudge (the brief, 7.4, 7.7 and 7.8). */
internal fun LiveState.place(by: Asker, ask: PlaceAsk): Verdict = when (ask) {
    is PlaceAsk.MovePlace -> movePlace(by, ask.ayah)
    is PlaceAsk.ShowAyah -> showAyah(by, ask.ayah)
    is PlaceAsk.AskAbout -> askAbout(by, ask)
    is PlaceAsk.TakeBackQuestion -> takeBackQuestion(by, ask)
    is PlaceAsk.Nudge -> nudge(by, ask)
    PlaceAsk.TakeBackNudge -> takeBackNudge(by)
}

/**
 * Where the recitation is, set by hand: the reciter's «أنا هنا» (S3b) or a moderator (M3). PROPOSED: in a break the
 * place is not moved, since there "verse tracking stays on the ayah the reciter chose" (the brief, 7.1).
 *
 * The ayah that is set already is set again: the Mac that hears him may have moved on in that very second, which the
 * live does not know yet, and a person's word is never lost. Only the same request, arriving twice, is one.
 */
private fun LiveState.movePlace(by: Asker, ayah: Ayah): Verdict = when {
    !runs(by) -> no(Refusal.NotAModerator)
    phase != Phase.Reciting -> no(Refusal.PlaceHeldInBreak)
    place == SetPlace(ayah, by.id, asOf) -> no(Refusal.AlreadySo)
    else -> yes(
        copy(place = SetPlace(ayah, by.id, asOf), placeCount = placeCount + 1),
        everyone(Notice.PlaceIs(ayah)),
    )
}

/**
 * The Mac that hears the reciter says where he is: [ayah], which the tracking's rules took, standing on [count] places
 * put by a person. One on a lower count is from before a person's word, and is nothing.
 *
 * While he recites, the live's number does not grow with it and nobody is told: the phones have it from the Mac, in the
 * live's own room. In a break that rests on the last place, and not on an ayah he chose, it is the ayah he ended with,
 * a moment late: the break rests on it, and everyone is told.
 */
internal fun Step.heard(count: Int, ayah: Ayah, now: Moment): Outcome {
    val live = state.copy(asOf = now)
    val set = SetPlace(ayah, by = null, at = now)
    val why = when {
        !live.phase.running -> if (live.phase == Phase.Ended) Refusal.LiveEnded else Refusal.NotBegun
        count != live.placeCount -> Refusal.TooLate
        live.place?.ayah == ayah -> Refusal.AlreadySo
        live.phase != Phase.Reciting && live.shown != live.place -> Refusal.PlaceHeldInBreak
        else -> null
    }
    return when {
        why != null -> Outcome.Refused(why, state, tell)
        live.phase == Phase.Reciting -> Outcome.Done(live.copy(place = set), tell)
        else -> {
            val late = change(now) {
                val shown = it.copy(place = set, shown = set, everShown = it.everShown + ayah)
                Step(shown, listOf(everyone(Notice.ShownIs(ayah))))
            }
            Outcome.Done(late.state, late.tell)
        }
    }
}

/**
 * «اعرضها»: the reciter's alone. While he recites it is the fixed ayah of the next break and nobody is told yet; in
 * a break it is shown at once.
 */
private fun LiveState.showAyah(by: Asker, ayah: Ayah): Verdict {
    val set = SetPlace(ayah, by.id, asOf)
    return when {
        !isReciter(by.id) -> no(Refusal.NotTheReciter)
        phase == Phase.Reciting -> if (chosen?.ayah == ayah) no(Refusal.AlreadySo) else yes(copy(chosen = set))
        shown?.ayah == ayah -> no(Refusal.AlreadySo)
        else -> yes(copy(shown = set, everShown = everShown + ayah), everyone(Notice.ShownIs(ayah)))
    }
}

/** "One question per person, ayah and subject." Those who run the live are told a count, never who asked. */
private fun LiveState.askAbout(by: Asker, ask: PlaceAsk.AskAbout): Verdict = when {
    ask.subject !in subjects -> no(Refusal.NoSuchSubject)
    questions.any { it.by == by.id && it.ayah == ask.ayah && it.subject == ask.subject } -> no(Refusal.AlreadySo)
    else -> copy(questions = questions + Question(by.id, ask.ayah, ask.subject, asOf)).counted(ask.ayah, ask.subject)
}

private fun LiveState.takeBackQuestion(by: Asker, ask: PlaceAsk.TakeBackQuestion): Verdict {
    val mine = questions.firstOrNull { it.by == by.id && it.ayah == ask.ayah && it.subject == ask.subject }
    return when {
        mine == null -> no(Refusal.NothingThere)
        asOf - mine.at > numbers.takeBackWithin -> no(Refusal.TooLate)
        else -> copy(questions = questions - mine).counted(ask.ayah, ask.subject)
    }
}

private fun LiveState.counted(ayah: Ayah, subject: SubjectId): Verdict =
    yes(
        this,
        thoseWhoRun(Notice.QuestionsAre(ayah, subject, questions.count { it.ayah == ayah && it.subject == subject })),
    )

/**
 * "From moderators only, at most one in ten seconds each, delivered to the reciter only", who is told whose it is. An
 * owner who recites holds a moderator's tools in his own live, but a nudge is to the reciter, and he does not nudge
 * himself.
 */
private fun LiveState.nudge(by: Asker, ask: PlaceAsk.Nudge): Verdict {
    val last = nudges[by.id]
    return when {
        !by.role.moderates -> no(Refusal.NotAModerator)
        isReciter(by.id) -> no(Refusal.NotForTheReciter)
        phase != Phase.Reciting -> no(Refusal.NotDuringBreak)
        last != null && asOf - last.at < numbers.nudgeEvery -> no(Refusal.TooSoon)
        else -> yes(
            copy(nudges = nudges + (by.id to Nudge(ask.ayah, ask.word, asOf))),
            Tell(Audience.TheReciter, Notice.Nudged(ask.ayah, ask.word, by.id)),
        )
    }
}

private fun LiveState.takeBackNudge(by: Asker): Verdict {
    val last = nudges[by.id]
    return when {
        !by.role.moderates -> no(Refusal.NotAModerator)
        isReciter(by.id) -> no(Refusal.NotForTheReciter)
        last == null || last.takenBack -> no(Refusal.NothingThere)
        asOf - last.at > numbers.takeBackWithin -> no(Refusal.TooLate)
        else -> yes(
            copy(nudges = nudges + (by.id to last.copy(takenBack = true))),
            Tell(Audience.TheReciter, Notice.NudgeTakenBack(by.id)),
        )
    }
}
