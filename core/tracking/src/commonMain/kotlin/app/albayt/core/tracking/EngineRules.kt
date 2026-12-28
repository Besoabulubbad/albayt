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
            // «التتبّع متوقف ، آخر آية». An engine that began and has named no place yet is still finding it.
            EngineState.Lost -> heard.copy(head = if (from.named) Head.Stopped else Head.Finding)
            // "Hold the last sure ayah, candidates go to the moderator." A place that is not in the Quran is none.
            EngineState.Ambiguous -> {
                val places = named.filter { quran.has(it.ayah, it.word) }.distinct()
                heard.copy(head = Head.Unsure, candidates = places, named = from.named || places.isNotEmpty())
            }
            EngineState.Locked -> {
                // A place that is not in the Quran is none.
                val lock = named.maxByOrNull { it.confidence }?.takeIf { quran.has(it.ayah, it.word) }
                val now = heard.copy(run = after(from.run, lock), named = from.named || lock != null)
                locked(now, from.pending, lock)
            }
        }
    }

    /**
     * The one event that can move the place. [lock] is the place the engine is surest of. It is taken when it is a
     * place of the Quran, inside the range in مقفل, and proven: by its confidence when it follows on from the shown
     * place, and by more when it is a jump; or, however sure each word of it is, by the run of words it ends
     * ([bearsOut]). Otherwise the place stays, and the head says that it is not sure.
     */
    private fun locked(heard: Followed, pending: Pending?, lock: Candidate?): Followed {
        val stays = heard.copy(head = Head.Unsure)
        val shown = heard.place
        return when {
            lock == null -> stays
            // "A lock outside the range never moves the wheel. It produces one line for the moderator, once."
            // The ayah a person put the wheel on is not news to anyone, also when it is outside the range.
            !state.holds(lock.ayah) ->
                if (state.tellOutside && lock.ayah != shown?.ayah) stays.copy(outside = lock.ayah) else stays
            bornOut(heard, lock) -> readTo(heard, stays, pending, lock)
            shown != null && followsOn(heard, shown, lock) -> goesOn(heard, shown, pending, lock)
            lock.confidence >= numbers.jumpConfidence -> jumps(heard, stays, pending, lock)
            else -> stays
        }
    }

    /** The next word of the shown ayah is taken for its own confidence; a new ayah when its locks agree. */
    private fun goesOn(heard: Followed, shown: Place, pending: Pending?, lock: Candidate): Followed {
        val entering = lock.ayah != shown.ayah
        return when {
            lock.confidence < (if (entering) numbers.newAyahConfidence else numbers.followsConfidence) ->
                heard.copy(head = Head.Unsure)
            // Not yet sure that the reciter went on: the wheel waits for the next word and says nothing of it.
            entering -> {
                val row = row(pending, lock, numbers.newAyahConfidence)
                if (row.locks >= numbers.newAyahLocks) taken(heard, lock) else heard.copy(pending = row)
            }
            else -> taken(heard, lock)
        }
    }

    /**
     * A jump is taken once so many locks in a row agree on it. While a person's word holds the place, it must besides
     * be one he can have read on to since: any other, however sure, is only offered to those who run the live.
     */
    private fun jumps(heard: Followed, stays: Followed, pending: Pending?, lock: Candidate): Followed {
        val row = row(pending, lock, numbers.jumpConfidence)
        return when {
            row.locks < numbers.jumpLocks -> stays.copy(pending = row)
            canHaveComeTo(heard, lock) -> taken(heard, lock)
            else -> stays.copy(pending = row, elsewhere = lock.ayah)
        }
    }

    private fun canHaveComeTo(heard: Followed, lock: Candidate): Boolean {
        val held = heard.held ?: return true
        val named = heard.place ?: return true
        val words = held.recitedBy(state.asOf).inWholeMilliseconds * numbers.readsInASecond / MILLISECONDS
        return quran.ahead(named, lock.ayah, lock.word, words.toInt()) != null
    }

    /**
     * The locks in a row with [lock], each on a later word than the one before and none less sure than [bar]. The
     * engine often reports the same word twice, a guess too, so a word said again is the same evidence and not more.
     */
    private fun row(pending: Pending?, lock: Candidate, bar: Double): Pending {
        val on = pending?.takeIf { it.least >= bar }
            ?.let { quran.ahead(Place(it.ayah, it.word), lock.ayah, lock.word, numbers.followsAhead) }
        val before = pending.takeIf { on != null }
        val now = (before?.locks ?: 0) + (if (on == 0) 0 else 1)
        return Pending(lock.ayah, lock.word, now, minOf(before?.least ?: lock.confidence, lock.confidence))
    }

    /** The run once [lock] is heard, or none while the numbers ask for none. */
    private fun after(run: Run?, lock: Candidate?): Run? {
        val asked = numbers.run ?: return null
        return if (lock == null) run else quran.readOn(run, lock, numbers, asked.confidence)
    }

    /** The words up to [lock] read on for long enough, whether from the shown place or somewhere else. */
    private fun bornOut(heard: Followed, lock: Candidate): Boolean {
        val asked = numbers.run ?: return false
        val run = heard.run ?: return false
        return quran.bearsOut(run, lock, elsewhere = heard.place?.let { followsOn(heard, it, lock) } != true, asked)
    }

    /**
     * [lock] is proven by the words before it. While a person's word holds the place it is taken as a jump is: when it
     * goes on from the ayah they named, or he can have read on to it since. Otherwise it is only offered.
     */
    private fun readTo(heard: Followed, stays: Followed, pending: Pending?, lock: Candidate): Followed {
        val goesOn = heard.place?.let { followsOn(heard, it, lock) } == true
        val offered = stays.copy(elsewhere = lock.ayah)
        return when {
            goesOn || canHaveComeTo(heard, lock) -> taken(heard, lock)
            lock.confidence >= numbers.jumpConfidence -> jumps(heard, offered, pending, lock)
            else -> offered
        }
    }

    /** Near ahead of the shown place, or a word or two behind it; but never behind the ayah a person has just named. */
    private fun followsOn(heard: Followed, shown: Place, lock: Candidate): Boolean =
        quran.ahead(shown, lock.ayah, lock.word, numbers.followsAhead) != null ||
            heard.held == null && quran.behind(shown, lock.ayah, lock.word, numbers.followsBack) != null

    /**
     * The recitation is where the lock says, and inside the range again: what was heard outside it is over, and so is
     * the hold of a person's word, with which this agrees.
     */
    private fun taken(heard: Followed, lock: Candidate): Followed = heard.copy(
        place = Place(lock.ayah, lock.word),
        setBy = SetBy.ALock,
        head = Head.Following,
        confidence = lock.confidence,
        outside = null,
        held = null,
        elsewhere = null,
    )

    private companion object {
        const val MILLISECONDS = 1000.0
    }
}
