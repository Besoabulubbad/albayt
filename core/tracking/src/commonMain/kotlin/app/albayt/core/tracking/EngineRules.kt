package app.albayt.core.tracking

/**
 * A report of the engine arrives. In يدوي it changes nothing. One from before the last resume is dropped: a person's
 * correction came after it. The rest are taken in the engine's own order, each once: one that arrives before an
 * earlier one waits for it, for as long as [TrackingNumbers.lateWithin] allows, and one whose number is passed is
 * dropped.
 */
internal fun TrackingState.heard(event: TrackingEvent.Heard, quran: QuranShape): Verdict {
    val numbers = automatic
    return when {
        numbers == null || !mode.follows -> no(TrackingRefusal.ByHand)
        !reciting -> no(TrackingRefusal.NotReciting)
        event.since < resumes -> no(TrackingRefusal.BeforeTheResume)
        event.since > resumes -> no(TrackingRefusal.NoSuchResume)
        event.number <= followed.heardUpTo || waiting.any { it.number == event.number } ->
            no(TrackingRefusal.HeardOrPassed)
        else -> {
            var next = followed
            val held = (waiting + Waiting(event.number, event.hearing)).sortedBy { it.number }.toMutableList()
            while (held.isNotEmpty() && (held.first().number == next.heardUpTo + 1 || held.size > numbers.lateWithin)) {
                val first = held.removeAt(0)
                next = Judge(this, numbers, quran).hear(next, first)
            }
            Verdict.Yes(copy(followed = next, waiting = held, quietSince = asOf))
        }
    }
}

/** One report, taken in its turn. */
private class Judge(val state: TrackingState, val numbers: TrackingNumbers, val quran: QuranShape) {

    fun hear(from: Followed, report: Waiting): Followed {
        val heard = from.copy(heardUpTo = report.number, confidence = null, pending = null, candidates = emptyList())
        val named = report.hearing.candidates.filter { !it.confidence.isNaN() }
        return when (report.hearing.state) {
            // «يستمع ليجد الموضع».
            EngineState.Acquiring -> heard.copy(head = Head.Finding)
            // «التتبّع متوقف ، آخر آية».
            EngineState.Lost -> heard.copy(head = Head.Stopped)
            // "Hold the last sure ayah, candidates go to the moderator." A place that is not in the Quran is none.
            EngineState.Ambiguous -> heard.copy(
                head = Head.Unsure,
                candidates = named.filter { quran.has(it.ayah, it.word) }.distinct(),
            )
            EngineState.Locked -> {
                // A place that is not in the Quran is none.
                val lock = named.maxByOrNull { it.confidence }?.takeIf { quran.has(it.ayah, it.word) }
                locked(heard.copy(run = after(from.run, lock)), from.pending, lock)
            }
        }
    }

    /**
     * The one event that can move the place. [lock] is the place the engine is surest of. It is taken when it is a
     * place of the Quran, inside the range in مقفل, and proven: by its confidence when it follows on from the shown
     * place, and by more when it is a jump; or, however sure each word of it is, by the run of words it ends
     * ([bearsOut]). Otherwise the place is held, and the head says so.
     */
    private fun locked(heard: Followed, pending: Pending?, lock: Candidate?): Followed {
        val held = heard.copy(head = Head.Unsure)
        val shown = heard.place
        return when {
            lock == null -> held
            // "A lock outside the range never moves the wheel. It produces one line for the moderator, once."
            // The ayah a person put the wheel on is not news to anyone, also when it is outside the range.
            !state.holds(lock.ayah) ->
                if (state.tellOutside && lock.ayah != shown?.ayah) held.copy(outside = lock.ayah) else held
            bornOut(heard.run, shown, lock) -> taken(heard, lock)
            shown != null && followsOn(shown, lock) -> goesOn(heard, shown, pending, lock)
            lock.confidence >= numbers.jumpConfidence ->
                agreed(heard, held, pending, lock, numbers.jumpLocks, numbers.jumpConfidence)
            else -> held
        }
    }

    /** The next word of the shown ayah is taken for its own confidence; a new ayah when its locks agree. */
    private fun goesOn(heard: Followed, shown: Place, pending: Pending?, lock: Candidate): Followed {
        val entering = lock.ayah != shown.ayah
        return when {
            lock.confidence < (if (entering) numbers.newAyahConfidence else numbers.followsConfidence) ->
                heard.copy(head = Head.Unsure)
            // Not yet sure that the reciter went on: the wheel waits for the next word and says nothing of it.
            entering -> agreed(heard, heard, pending, lock, numbers.newAyahLocks, numbers.newAyahConfidence)
            else -> taken(heard, lock)
        }
    }

    /**
     * [lock] is taken once so many [locks] in a row agree, each on a later word than the one before and none less
     * sure than [bar]; until then the wheel [waits]. The engine often reports the same word twice, a guess too, so a
     * word said again is the same evidence and not more.
     */
    @Suppress("LongParameterList") // what was heard, how the wheel waits, and the three things it waits for
    private fun agreed(
        heard: Followed,
        waits: Followed,
        pending: Pending?,
        lock: Candidate,
        locks: Int,
        bar: Double,
    ): Followed {
        val on = pending?.takeIf { it.least >= bar }
            ?.let { quran.ahead(Place(it.ayah, it.word), lock.ayah, lock.word, numbers.followsAhead) }
        val before = pending.takeIf { on != null }
        val now = (before?.locks ?: 0) + (if (on == 0) 0 else 1)
        val least = minOf(before?.least ?: lock.confidence, lock.confidence)
        return if (now >= locks) {
            taken(heard, lock)
        } else {
            waits.copy(pending = Pending(lock.ayah, lock.word, now, least))
        }
    }

    /** The run once [lock] is heard, or none while the numbers ask for none. */
    private fun after(run: Run?, lock: Candidate?): Run? {
        val asked = numbers.run ?: return null
        return if (lock == null) run else quran.readOn(run, lock, numbers, asked.confidence)
    }

    /** The words up to [lock] read on for long enough, whether from the [shown] place or somewhere else. */
    private fun bornOut(run: Run?, shown: Place?, lock: Candidate): Boolean {
        val asked = numbers.run
        val elsewhere = shown == null || !followsOn(shown, lock)
        return asked != null && run != null && quran.bearsOut(run, lock, elsewhere, asked)
    }

    private fun followsOn(shown: Place, lock: Candidate): Boolean =
        quran.ahead(shown, lock.ayah, lock.word, numbers.followsAhead) != null ||
            quran.behind(shown, lock.ayah, lock.word, numbers.followsBack) != null

    /** The recitation is where the lock says, and inside the range again: what was heard outside it is over. */
    private fun taken(heard: Followed, lock: Candidate): Followed = heard.copy(
        place = Place(lock.ayah, lock.word),
        setBy = SetBy.ALock,
        head = Head.Following,
        confidence = lock.confidence,
        outside = null,
    )
}
