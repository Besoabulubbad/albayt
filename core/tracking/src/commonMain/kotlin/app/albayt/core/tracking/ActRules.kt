package app.albayt.core.tracking

import app.albayt.core.live.Ayah

/**
 * A person's act. It was allowed by the live's rules before it came here (docs/specs/tracking-rules.md, "Who may"),
 * and it always wins: the place is where the person said, and the engine resumes from it. An act whose mark was
 * taken already is the same press arriving twice.
 */
internal fun TrackingState.acted(event: TrackingEvent.Acted, quran: QuranShape): Verdict {
    if (event.mark in marks) return no(TrackingRefusal.AlreadySo)
    val verdict = when (val act = event.act) {
        is Act.SetMode -> setMode(act.mode)
        is Act.SetRange -> setRange(act.range, act.tellOutside, quran)
        is Act.Puts -> if (reciting) put(act.target(this, quran), quran) else no(TrackingRefusal.NotReciting)
    }
    return if (verdict is Verdict.Yes) Verdict.Yes(verdict.state.copy(marks = marks + event.mark)) else verdict
}

/** Where an act puts the place: an ayah, or the reason there is none. */
private sealed interface Target {
    data class At(val ayah: Ayah?) : Target
    data object NotOffered : Target
}

private fun Act.Puts.target(state: TrackingState, quran: QuranShape): Target = when (this) {
    is Act.Next -> Target.At(quran.after(from))
    is Act.Previous -> Target.At(quran.before(from))
    is Act.GoTo -> Target.At(ayah)
    is Act.Here -> Target.At(ayah)
    is Act.PutByHand -> Target.At(ayah)
    is Act.Choose -> Target.At(ayah).takeIf { state.forThoseWhoRun().candidates.any { it.ayah == ayah } }
        ?: Target.NotOffered
    is Act.GoToHeard -> Target.At(ayah).takeIf { state.forThoseWhoRun().heardOutside == ayah } ?: Target.NotOffered
}

/**
 * The place is put by hand: an ayah, with no word, which only a lock gives. It is not held to the range: a person's
 * act wins in every mode. What the engine heard before it counts for nothing, and the engine is told where to resume.
 */
private fun TrackingState.put(target: Target, quran: QuranShape): Verdict {
    val ayah = when (target) {
        Target.NotOffered -> return no(TrackingRefusal.NotOffered)
        is Target.At -> target.ayah?.takeIf { quran.has(it) } ?: return no(TrackingRefusal.NoSuchPlace)
    }
    val put = Followed(place = Place(ayah), setBy = SetBy.APerson, head = Head.Following)
    return if (followed == put && waiting.isEmpty()) no(TrackingRefusal.AlreadySo) else Verdict.Yes(resumed(put))
}

private fun TrackingState.setMode(to: Mode): Verdict = when {
    to == mode -> no(TrackingRefusal.AlreadySo)
    to.follows && automatic == null -> no(TrackingRefusal.NotSwitchedOn)
    // By hand there is no word: the ayah stays, and nothing the engine said stays with it.
    !to.follows -> Verdict.Yes(
        copy(
            mode = to,
            followed = followed.forgetting().copy(place = followed.place?.copy(word = null)),
            waiting = emptyList(),
        ),
    )
    // From يدوي: the engine is listened to again, from where a person left the place.
    !mode.follows -> Verdict.Yes(copy(mode = to).resumed(followed.forgetting().copy(head = Head.Finding)))
    // Between مقفل and مفتوح the engine goes on; what was half proven, and what was heard outside the range, do not.
    else -> Verdict.Yes(copy(mode = to, followed = followed.copy(pending = null, run = null, outside = null)))
}

/** "It applies at once." The place stays where it is, also when the new range does not hold it. */
private fun TrackingState.setRange(to: TrackingRange, tell: Boolean, quran: QuranShape): Verdict {
    val ayahs = when (to) {
        TrackingRange.Anywhere -> null
        is TrackingRange.Of -> quran.span(to.portion) ?: return no(TrackingRefusal.NoSuchPlace)
    }
    return if (to == range && ayahs == span && tell == tellOutside) {
        no(TrackingRefusal.AlreadySo)
    } else {
        Verdict.Yes(
            copy(
                range = to,
                span = ayahs,
                tellOutside = tell,
                followed = followed.copy(pending = null, run = null, outside = null),
            ),
        )
    }
}
