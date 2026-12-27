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
 * Where the recitation is, set by hand: the reciter's «أنا هنا» (S3b) or a moderator (M3). Listeners are shown only
 * a place that one of them set; until then the live has none. PROPOSED: in a break the place is not moved, since
 * there "verse tracking stays on the ayah the reciter chose" (the brief, 7.1). The place the listening engine finds
 * joins with `:core:tracking`, which hands the live a place only when it is sure.
 */
private fun LiveState.movePlace(by: Asker, ayah: Ayah): Verdict = when {
    !runs(by) -> no(Refusal.NotAModerator)
    phase != Phase.Reciting -> no(Refusal.PlaceHeldInBreak)
    place?.ayah == ayah -> no(Refusal.AlreadySo)
    else -> yes(copy(place = SetPlace(ayah, by.id, asOf)), everyone(Notice.PlaceIs(ayah)))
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
