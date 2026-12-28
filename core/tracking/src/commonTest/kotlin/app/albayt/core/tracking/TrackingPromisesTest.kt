package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.live.Portion
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Layer 2 of docs/testing/verse-tracking.md as properties: the promises hold after every event of every sequence a
 * small case can produce, walked in full to a depth from each of its starts, and of long generated sequences over
 * generated Qurans, with generated numbers, time, breaks, late and repeated reports in them.
 */
@Suppress("LargeClass") // one check for each promise
class TrackingPromisesTest {

    /** What the test itself has seen happen, to hold the state against. */
    private class Seen {
        /** The surest place of every `locked` report that was sent. */
        val locks = mutableSetOf<Place>()

        /** Every ayah a person's act put the place at, worked out by the test. */
        val put = mutableSetOf<Ayah>()

        /** The marks of the acts and of the starts that were taken. */
        val marks = mutableSetOf<Mark>()

        /** Every word of the Quran the engine locked on since it was last begun with, in order. */
        val row = mutableListOf<Candidate>()

        /** The ayah a person's word holds the place on, and how long was recited since they said it. */
        var held: Ayah? = null
        var recitedSince: Duration = Duration.ZERO
    }

    private inline fun hold(holds: Boolean, what: () -> String) {
        if (!holds) fail(what())
    }

    private fun Hearing.surest(): Candidate? =
        candidates.filter { !it.confidence.isNaN() }.maxByOrNull { it.confidence }

    /** Where a person's act puts the place, by the test's own count of the ayahs. */
    private fun Shape.target(act: Act.Puts): Ayah? = when (act) {
        is Act.Next -> ayahs.getOrNull(ayahs.indexOf(act.from) + 1).takeIf { act.from in ayahs }
        is Act.Previous -> ayahs.getOrNull(ayahs.indexOf(act.from) - 1)
        is Act.GoTo -> act.ayah
        is Act.Here -> act.ayah
        is Act.Choose -> act.ayah
        is Act.GoToHeard -> act.ayah
        is Act.PutByHand -> act.ayah
    }

    /** One event, with every promise checked on what it leaves. Returns the next state. */
    private fun step(quran: Shape, state: TrackingState, event: TrackingEvent, seen: Seen): TrackingState {
        val outcome = state.decide(event, quran)
        val next = outcome.state
        val done = outcome is TrackingOutcome.Done
        val target = ((event as? TrackingEvent.Acted)?.act as? Act.Puts)?.let { quran.target(it) }
        if (done && target != null) seen.put += target
        if (event is TrackingEvent.Heard) quran.note(event.hearing, done, seen)
        if (state.reciting) seen.recitedSince += next.asOf - state.asOf
        checkWhatArrivesAgain(state, event, outcome, seen)

        // A refusal changes nothing but the moment, and what the moment itself brought.
        hold(
            done || next.copy(asOf = state.asOf, quiet = state.quiet, revision = state.revision) == state,
        ) { "a refused event changed the state: $event" }

        checkThePlace(quran, state, event, next, done, target, seen)
        if (done) checkWhatTheRunProves(quran, state, event, next, seen)
        checkWhatIsHeld(state, event, next, target.takeIf { done }, seen)
        checkByHand(state, event, outcome)
        checkWhatIsShown(quran, next, seen)
        checkWhoIsTold(state, outcome)

        // Nothing goes back, and the revision grows with a change and with nothing else.
        hold(next.asOf >= state.asOf && next.resumes >= state.resumes) { "the state went back after $event" }
        val changed = next.copy(asOf = state.asOf, revision = state.revision) != state
        hold(next.revision == state.revision + if (changed) 1 else 0) { "the revision is wrong after $event" }
        // Reports wait in order, only for one that is missing, and never more than may.
        val waiting = next.waiting.map { it.number }
        hold(waiting == waiting.sorted().distinct() && waiting.size <= (next.automatic?.lateWithin ?: 0)) {
            "too many reports wait, or out of order, after $event"
        }
        hold(waiting.isEmpty() || next.listens && waiting.first() > next.followed.heardUpTo + 1) {
            "a report waits for nothing after $event"
        }
        // An event that arrives twice leaves the state as the first left it.
        hold(next == next.decide(event, quran).state) { "the same event twice changed the tracking: $event" }
        return next
    }

    /** What the engine said it is sure of: every place of it, and of those [taken] the Quran's own, in order. */
    private fun Shape.note(sent: Hearing, taken: Boolean, seen: Seen) {
        val surest = sent.surest()?.takeIf { sent.state == EngineState.Locked } ?: return
        seen.locks += Place(surest.ayah, surest.word)
        if (taken && has(surest.ayah, surest.word)) seen.row += surest
    }

    private fun checkWhatTheRunProves(
        quran: Shape,
        state: TrackingState,
        event: TrackingEvent,
        next: TrackingState,
        seen: Seen,
    ) = when (event) {
        is TrackingEvent.Heard -> {
            checkTheRun(quran, event, next, seen)
            checkNothingProvenIsHeld(quran, state, event, next, seen)
        }
        is TrackingEvent.TimePassed -> Unit
        // Whatever a person does, a break and a new beginning are the end of every run.
        else -> seen.row.clear()
    }

    /** A person's word, the ayah they [put], holds from when it was said until the engine has moved the place. */
    private fun checkWhatIsHeld(
        state: TrackingState,
        event: TrackingEvent,
        next: TrackingState,
        put: Ayah?,
        seen: Seen,
    ) {
        if (put != null) {
            // The first place of a live corrects nothing, and holds nothing.
            seen.held = put.takeIf { state.followed.place != null }
            seen.recitedSince = Duration.ZERO
        } else if (event is TrackingEvent.Heard && next.followed.place != state.followed.place) {
            seen.held = null
        }
        hold((next.followed.held != null) == (seen.held != null)) { "held, or not, wrongly after $event" }
    }

    /** A press or a start whose mark was taken is taken once, however late it arrives again; so is a stale report. */
    private fun checkWhatArrivesAgain(
        state: TrackingState,
        event: TrackingEvent,
        outcome: TrackingOutcome,
        seen: Seen,
    ) {
        val mark = (event as? TrackingEvent.Acted)?.mark ?: (event as? TrackingEvent.Listening)?.mark
        if (mark != null) {
            hold(mark !in seen.marks || outcome is TrackingOutcome.Refused) { "$event was taken a second time" }
            if (outcome is TrackingOutcome.Done) seen.marks += mark
        }
        // What the engine heard before the last resume counts for nothing: a person's correction came after it.
        if (event is TrackingEvent.Heard && event.since != state.resumes) {
            hold(outcome is TrackingOutcome.Refused) { "$event is not of resume ${state.resumes}, and was taken" }
        }
    }

    /**
     * Whether [to] follows on from [from], by the test's own count of the words: within the numbers' words ahead or
     * behind; and only ahead of an ayah a person's word holds. A place with no word stands for its whole ayah.
     */
    private fun Shape.followsOn(from: Place?, to: Place, numbers: TrackingNumbers, held: Boolean): Boolean {
        if (from == null) return false
        if (from.word == null && from.ayah == to.ayah) return true
        val at = places.indexOf(to)
        val last = places.indexOf(Place(from.ayah, from.word ?: wordsIn(from.ayah)))
        val first = places.indexOf(Place(from.ayah, from.word ?: 1))
        return at - last in 0..numbers.followsAhead || !held && first - at in 0..numbers.followsBack
    }

    /** What the test counts of a run: its words, those of its last ayah, and those right after one another. */
    private data class Counted(val words: Int, val own: Int, val unbroken: Int)

    /**
     * The different words the engine named one after another that read on, up to the last of [row]: by the words' own
     * numbers in the whole Quran, and from everything it said. None when the last of them is not the furthest, or was
     * not heard well enough.
     */
    private fun Shape.run(row: List<Candidate>, numbers: TrackingNumbers, least: Double): Counted? {
        val furthest = mutableListOf<Int>()
        val borne = mutableSetOf<Int>()
        for (lock in row) {
            val at = places.indexOf(Place(lock.ayah, lock.word))
            val last = furthest.lastOrNull()
            if (last == null || at > last + numbers.followsAhead || at < last - numbers.followsBack) {
                furthest.clear()
                borne.clear()
            }
            if (at > (furthest.lastOrNull() ?: -1)) furthest += at
            if (at == furthest.last() && lock.confidence >= least) borne += at
        }
        val lock = row.lastOrNull() ?: return null
        val at = places.indexOf(Place(lock.ayah, lock.word))
        if (at != furthest.last() || lock.confidence < least) return null
        val own = borne.count { places[it].ayah == lock.ayah }
        return Counted(borne.size, own, unbroken = generateSequence(at) { it - 1 }.takeWhile { it in borne }.count())
    }

    /** Whether the words up to the last of [row] prove its place, by the test's own count, [from] the shown place. */
    @Suppress("ReturnCount") // no numbers for it, no word, no run
    private fun Shape.provenByItsRun(
        row: List<Candidate>,
        from: Place?,
        numbers: TrackingNumbers,
        held: Boolean,
    ): Boolean {
        val asked = numbers.run ?: return false
        val lock = row.lastOrNull() ?: return false
        val counted = run(row, numbers, asked.confidence) ?: return false
        val follows = followsOn(from, Place(lock.ayah, lock.word), numbers, held)
        val alike = alike(lock.ayah, lock.word)
        return counted.own >= 2 && counted.own >= minOf(asked.words, wordsIn(lock.ayah)) &&
            counted.unbroken > alike && (follows || counted.words - alike >= asked.elsewhere)
    }

    /** What the state keeps of the run is what the test counts, and without numbers for it nothing is kept. */
    @Suppress("ReturnCount") // by hand, no numbers for it, reports that wait, nothing to count
    private fun checkTheRun(quran: Shape, event: TrackingEvent.Heard, next: TrackingState, seen: Seen) {
        val numbers = next.automatic ?: return
        val run = next.followed.run
        val asked = numbers.run
        if (asked == null) return hold(run == null) { "a run is kept that no number asks for, after $event" }
        // Reports that wait are not yet heard by the rules.
        if (numbers.lateWithin > 0) return
        hold((run == null) == seen.row.isEmpty()) { "the run is $run after ${seen.row}" }
        val counted = quran.run(seen.row, numbers, asked.confidence) ?: return
        hold(run != null && counted == Counted(run.words, run.own, run.unbroken)) { "$run is $counted" }
    }

    /**
     * A far jump needs more evidence than the next word: the jump's own confidence, and its locks in a row; or a run
     * of words that is long enough.
     */
    private fun checkTheEvidence(
        quran: Shape,
        state: TrackingState,
        event: TrackingEvent.Heard,
        after: Place,
        seen: Seen,
    ) {
        val numbers = state.automatic ?: return fail("a lock was taken with no numbers")
        val lock = event.hearing.surest() ?: return fail("a lock that names nothing was taken")
        if (quran.provenByItsRun(seen.row, state.followed.place, numbers, held = seen.held != null)) return
        val held = state.followed.held != null
        val again = state.followed.pending?.let { it.ayah == lock.ayah && it.word == lock.word } == true &&
            !state.wasWhole(numbers)
        hold(lock.confidence >= numbers.followsConfidence) { "$lock is too faint to be taken at all" }
        if (!quran.followsOn(state.followed.place, after, numbers, held)) {
            hold(lock.confidence >= numbers.jumpConfidence) { "$lock is too faint for a jump" }
            hold((state.followed.pending?.locks ?: 0) >= numbers.jumpLocks - 1) { "$lock jumped with too few locks" }
            hold(numbers.jumpLocks == 1 || (state.followed.pending?.least ?: 0.0) >= numbers.jumpConfidence) {
                "$lock jumped on locks too faint for a jump"
            }
            hold(!again) { "$lock jumped on a word said again" }
        } else if (after.ayah != state.followed.place?.ayah) {
            hold(lock.confidence >= numbers.newAyahConfidence) { "$lock is too faint for a new ayah" }
            hold((state.followed.pending?.locks ?: 0) >= numbers.newAyahLocks - 1) {
                "$lock came to a new ayah with too few locks"
            }
            hold(!again) { "$lock came to a new ayah on a word said again" }
        }
    }

    /** The shown place changes only on a lock, or by a person's act. */
    private fun checkThePlace(
        quran: Shape,
        state: TrackingState,
        event: TrackingEvent,
        next: TrackingState,
        done: Boolean,
        target: Ayah?,
        seen: Seen,
    ) {
        val before = state.followed.place
        val after = next.followed.place
        if (before == after) return
        hold(done) { "a refused event moved the place: $event" }
        when (event) {
            is TrackingEvent.Acted -> when (event.act) {
                is Act.Puts -> hold(after == target?.let(::Place)) { "$event put the place at $after" }
                is Act.SetMode -> hold(!next.mode.follows && after == before?.copy(word = null)) {
                    "$event moved the place to $after"
                }
                is Act.SetRange -> fail("the range moved the place: $event")
            }
            is TrackingEvent.Heard -> checkALockMovedIt(quran, state, event, next, seen)
            is TrackingEvent.Listening, is TrackingEvent.Recitation, is TrackingEvent.TimePassed ->
                fail("the place moved on $event")
        }
    }

    /** A report of the engine moved the place: then it was a lock, on a word of the Quran, inside the range. */
    private fun checkALockMovedIt(
        quran: Shape,
        state: TrackingState,
        event: TrackingEvent.Heard,
        next: TrackingState,
        seen: Seen,
    ) {
        val after = next.followed.place ?: return fail("a report of the engine took the place away: $event")
        val word = after.word ?: return fail("a report of the engine left $after with no word: $event")
        hold(after in seen.locks) { "$after was never locked on" }
        hold(quran.has(after.ayah, word)) { "$after is not in the Quran" }
        hold(next.followed.setBy == SetBy.ALock) { "$after was locked on, and is set by a person" }
        // In مقفل a lock outside the range never moves the wheel.
        hold(next.holds(after.ayah)) { "the wheel left the range for $after" }
        // When no report may wait, it is this very report that moved it, and it is a lock.
        if (state.automatic?.lateWithin == 0) {
            val lock = event.hearing.surest()
            hold(event.hearing.state == EngineState.Locked && after == lock?.let { Place(it.ayah, it.word) }) {
                "the place moved on $event"
            }
            hold(next.head == Head.Following) { "a lock was taken, and the head does not follow" }
            checkTheEvidence(quran, state, event, after, seen)
            checkItAgrees(quran, state, after, seen)
        }
    }

    /** A row that was whole already, and waited only for him to have come so far, needs no later word. */
    private fun TrackingState.wasWhole(numbers: TrackingNumbers): Boolean =
        followed.held != null && (followed.pending?.locks ?: 0) >= numbers.jumpLocks

    /**
     * A lock its run proves is taken, whatever it was before: nothing that is proven is held back, but by a person's
     * word that he cannot have read on to it from.
     */
    @Suppress("ReturnCount") // whatever says that nothing is proven here
    private fun checkNothingProvenIsHeld(
        quran: Shape,
        state: TrackingState,
        event: TrackingEvent.Heard,
        next: TrackingState,
        seen: Seen,
    ) {
        val numbers = state.automatic ?: return
        if (numbers.lateWithin > 0 || event.hearing.state != EngineState.Locked) return
        val lock = event.hearing.surest()?.takeIf { quran.has(it.ayah, it.word) && next.holds(it.ayah) } ?: return
        if (!quran.provenByItsRun(seen.row, state.followed.place, numbers, held = seen.held != null)) return
        if (!quran.agrees(Place(lock.ayah, lock.word), seen, numbers)) return
        hold(next.followed.place == Place(lock.ayah, lock.word) && next.head == Head.Following) {
            "$lock is proven by its run, and the wheel is at ${next.followed.place}"
        }
        hold(next.forThoseWhoRun().confidence == lock.confidence) { "a confidence the engine did not say, for $lock" }
    }

    /**
     * A person's word holds: what takes the place from it is a word of the ayah they named, or one after it that is
     * near, or no further than was read since. Never anything before it. Counted by the test itself.
     */
    private fun checkItAgrees(quran: Shape, state: TrackingState, after: Place, seen: Seen) {
        val named = seen.held ?: return
        val numbers = state.automatic ?: return fail("a lock was taken with no numbers")
        hold(quran.agrees(after, seen, numbers)) { "$after took the place from $named after ${seen.recitedSince}" }
    }

    /** Whether [place] is of the ayah a person's word holds the place on, or after it and no further than he can be. */
    private fun Shape.agrees(place: Place, seen: Seen, numbers: TrackingNumbers): Boolean {
        val named = seen.held ?: return true
        val on = places.indexOf(place) - places.indexOf(Place(named, wordsIn(named)))
        val read = seen.recitedSince.inWholeMilliseconds * numbers.readsInASecond / 1000
        return place.ayah == named || on in 1..maxOf(numbers.followsAhead, read.toInt())
    }

    /** In يدوي, and with the automatic mode not switched on, nothing of the engine changes anything. */
    private fun checkByHand(state: TrackingState, event: TrackingEvent, outcome: TrackingOutcome) {
        val next = outcome.state
        hold(next.mode.follows == (next.head != Head.ByHand)) { "the head and the mode disagree after $event" }
        hold(next.automatic != null || !next.mode.follows) { "an automatic mode with no numbers after $event" }
        val engines = event is TrackingEvent.Heard || event is TrackingEvent.Listening
        if (engines && !state.mode.follows) {
            hold(outcome is TrackingOutcome.Refused && outcome.why == TrackingRefusal.ByHand) { "$event was taken" }
            hold(next.copy(asOf = state.asOf) == state) { "by hand, the engine changed something: $event" }
            hold(outcome.tell.isEmpty()) { "by hand, the engine made something be told: $event" }
        }
        if (!next.reciting || !next.mode.follows) {
            hold(!next.quiet && next.waiting.isEmpty()) { "an engine nobody listens to, kept: $event" }
        }
    }

    /** What a listener is shown is in the Quran and was locked on or put by a person; the rest is for the runners. */
    private fun checkWhatIsShown(quran: Shape, next: TrackingState, seen: Seen) {
        val sees = next.forListeners()
        val place = sees.place
        if (place != null) {
            hold(quran.has(place.ayah)) { "${place.ayah} is not an ayah" }
            hold(place.word == null || quran.has(place.ayah, place.word)) { "$place is not a word of its ayah" }
            when (next.followed.setBy) {
                SetBy.APerson -> hold(place.word == null && place.ayah in seen.put) { "nobody put the place at $place" }
                SetBy.ALock -> hold(
                    if (place.word == null) seen.locks.any { it.ayah == place.ayah } else place in seen.locks,
                ) { "$place was never locked on" }
                null -> fail("$place is shown, set by nothing")
            }
        }
        hold(sees.head != Head.Following || place != null) { "following, with no place" }
        checkWhatRunnersSee(quran, next)
    }

    /** What the engine only heard is for those who run the live, and is offered only while it is so. */
    private fun checkWhatRunnersSee(quran: Shape, next: TrackingState) {
        val sees = next.forListeners()
        val runner = next.forThoseWhoRun()
        hold(runner.candidates.isEmpty() || sees.head == Head.Unsure) { "candidates offered while ${sees.head}" }
        hold(runner.candidates.all { quran.has(it.ayah, it.word) }) { "a candidate that is not in the Quran" }
        hold(runner.candidates.all { it.inRange == next.holds(it.ayah) && (!it.taken || it.inRange) }) {
            "a candidate outside the range is marked taken"
        }
        hold(runner.candidates.filter { it.taken }.map { it.ayah }.distinct().size <= 1) { "two candidates taken" }
        hold(runner.lost == (sees.head == Head.Stopped)) { "lost and the head disagree" }
        hold(!runner.lost || next.quiet || next.followed.named) { "it lost a place it never named" }
        val outside = runner.heardOutside
        hold(outside == null || next.mode == Mode.Locked && next.tellOutside && !next.holds(outside)) {
            "$outside is offered as heard outside the range, and is not"
        }
        val elsewhere = runner.heardElsewhere
        hold(elsewhere == null || next.followed.held != null && next.holds(elsewhere) && next.listens) {
            "$elsewhere is offered as heard elsewhere, and nobody's word holds the place"
        }
    }

    /** Everyone is told what listeners see, and only that; a line about the range is told once, to the runners. */
    private fun checkWhoIsTold(state: TrackingState, outcome: TrackingOutcome) {
        val next = outcome.state
        val shows = outcome.tell.filter { it.what is TrackingNotice.Shows }
        val changed = state.forListeners() != next.forListeners()
        val shown = TrackingTell(Told.Everyone, TrackingNotice.Shows(next.forListeners()))
        hold(
            shows == listOfNotNull(shown.takeIf { changed }),
        ) { "listeners were not told what they see: ${outcome.tell}" }
        hold(outcome.tell.all { (it.to == Told.Everyone) == (it.what is TrackingNotice.Shows) }) {
            "everyone was told what is not theirs: ${outcome.tell}"
        }
        hold(outcome.tell.all { (it.to == Told.TheEngine) == (it.what is TrackingNotice.ResumeFrom) }) {
            "the engine's word went elsewhere: ${outcome.tell}"
        }
        val lines = outcome.tell.map { it.what }.filterIsInstance<TrackingNotice.HeardOutside>()
        hold(lines.size <= 1) { "two lines for one event" }
        lines.forEach { line ->
            hold(line.ayah == next.followed.outside && line.ayah != state.followed.outside) { "$line, told again" }
            hold(next.mode == Mode.Locked && next.tellOutside && !next.holds(line.ayah)) { "$line, of the range" }
            hold(line.stayedOn == next.followed.place?.ayah && line.stayedOn != line.ayah) { "$line, and it moved" }
        }
        val elsewhere = outcome.tell.map { it.what }.filterIsInstance<TrackingNotice.HeardElsewhere>()
        hold(elsewhere.size <= 1) { "two lines for one event" }
        elsewhere.forEach { line ->
            hold(line.ayah == next.followed.elsewhere && line.ayah != state.followed.elsewhere) { "$line, told again" }
            hold(line.stayedOn == next.followed.place?.ayah) { "$line, and it moved" }
        }
        val resumed = outcome.tell.map { it.what }.filterIsInstance<TrackingNotice.ResumeFrom>()
        hold(
            resumed == listOfNotNull(next.resumeFrom().what.takeIf { next.resumes != state.resumes && next.listens }),
        ) {
            "the engine was not told where to resume: ${outcome.tell}"
        }
    }

    // Every sequence of a small case.

    private var marks = 0
    private fun mark() = Mark("mark-${marks++}")

    /** Every event the small case can be sent in [state]: about forty, of which the walk takes each. */
    private fun everyEvent(state: TrackingState): List<TrackingEvent> {
        val at = state.asOf
        val shown = state.followed.place?.ayah
        val newest = (state.waiting.map { it.number } + state.followed.heardUpTo).max()
        fun heard(hearing: Hearing, number: Long = newest + 1, since: Int = state.resumes) =
            TrackingEvent.Heard(since, number, hearing, at)
        val reports = listOf(
            ACQUIRING, LOST,
            locked(2, 1, 1), locked(2, 1, 2, NEAR_ENOUGH), locked(2, 2, 1), locked(2, 2, 4),
            locked(2, 3, 1, NEAR_ENOUGH), locked(2, 3, 1, FAINT),
            // Outside the second surah, and not in the Quran at all.
            locked(1, 1, 1), locked(3, 1, 1), locked(2, 2, 5),
            ambiguous(candidate(2, 2, 1), candidate(1, 1, 1)),
            ambiguous(candidate(2, 1, 1, NEAR_ENOUGH), candidate(2, 3, 1)),
        ).map { heard(it) } + listOf(
            // One sent after a report that has not arrived, the one that was missing, one twice, one from before.
            heard(locked(2, 2, 2), number = newest + 2),
            heard(LOST, number = newest + 2),
            heard(locked(2, 1, 2), number = state.followed.heardUpTo + 1),
            heard(locked(2, 3, 1), number = state.followed.heardUpTo),
            heard(locked(2, 2, 3), number = 0, since = state.resumes - 1),
        )
        val acts = listOf(
            Act.Next(shown ?: Ayah(2, 1)), Act.Previous(shown ?: Ayah(2, 2)),
            Act.GoTo(Ayah(2, 3)), Act.GoTo(Ayah(3, 1)), Act.GoTo(Ayah(9, 9)), Act.Here(Ayah(2, 1)),
            Act.PutByHand(Ayah(2, 2)), Act.Choose(Ayah(2, 2)), Act.Choose(Ayah(1, 1)),
            Act.GoToHeard(Ayah(1, 1)), Act.GoToHeard(Ayah(3, 1)),
            Act.SetMode(Mode.Locked), Act.SetMode(Mode.Open), Act.SetMode(Mode.ByHand),
            Act.SetRange(MIDDLE, tellOutside = true), Act.SetRange(TrackingRange.Anywhere, tellOutside = true),
            Act.SetRange(TrackingRange.Of(Portion.Hizb(1)), tellOutside = false),
        ).map { TrackingEvent.Acted(mark(), it, at) }
        val quiet = state.automatic?.quietAfter ?: 10.seconds
        return reports + acts + listOf(
            TrackingEvent.Recitation(true, at),
            TrackingEvent.Recitation(false, at),
            TrackingEvent.TimePassed(at + 1.seconds),
            TrackingEvent.TimePassed(at + quiet),
            TrackingEvent.Listening(mark(), at),
        )
    }

    /** Where the walk starts from: each mode, cold and with a place, in the recitation and in a break. */
    private fun starts(): List<TrackingState> {
        fun TrackingState.after(vararg events: (TrackingState) -> TrackingEvent): TrackingState =
            events.fold(this) { state, event -> state.decide(event(state), TINY).state }
        val first: (TrackingState) -> TrackingEvent = { TrackingEvent.Heard(it.resumes, 0, locked(2, 2, 1), it.asOf) }
        val locked = opened()
        return listOf(
            locked,
            locked.after(first),
            locked.after(first, { TrackingEvent.Recitation(false, it.asOf) }),
            opened(automatic = testNumbers(jumpLocks = 2, lateWithin = 2)),
            opened(mode = Mode.Open, automatic = testNumbers(lateWithin = 1)).after(first),
            opened(mode = Mode.ByHand),
            opened(automatic = null),
            opened(automatic = testNumbers().copy(run = RunNumbers(FAINT, words = 2, elsewhere = 3))).after(first),
        )
    }

    private fun walk(state: TrackingState, seen: Seen, depth: Int): Int {
        if (depth == 0) return 1
        var walked = 0
        for (event in everyEvent(state)) {
            val after = Seen().also {
                it.locks += seen.locks
                it.put += seen.put
                it.row += seen.row
                it.held = seen.held
                it.recitedSince = seen.recitedSince
            }
            walked += walk(step(TINY, state, event, after), after, depth - 1)
        }
        return walked
    }

    @Test
    fun `the promises hold after every sequence of three events from every start of a small case`() {
        var walked = 0
        for (start in starts()) {
            // What was locked on or put before the walk began is the start's own.
            val seen = Seen()
            start.followed.place?.let { seen.locks += it }
            start.followed.run?.let { seen.row += Candidate(it.ayah, it.word, SURE) }
            walked += walk(start, seen, DEPTH)
        }
        assertEquals(WALKED, walked, "forty kinds of event, three deep, from eight starts")
    }

    // Generated sequences over generated Qurans.

    private fun Random.shape(): Shape {
        val words = List(nextInt(2, 6)) { List(nextInt(1, 7)) { nextInt(1, 7) } }
        val ayahs = words.flatMapIndexed { surah, counts -> counts.indices.map { Ayah(surah + 1, it + 1) } }
        // Two hizbs, cut anywhere: one juz.
        val cut = nextInt(1, ayahs.size)
        // Few enough kinds of word that several in a row are read the same at two places.
        val kinds = nextInt(2, 12)
        return Shape(
            words,
            listOf(Span(ayahs.first(), ayahs[cut - 1]), Span(ayahs[cut], ayahs.last())),
            read = List(words.sumOf { it.sum() }) { nextInt(kinds) },
        )
    }

    private fun Random.numbers(): TrackingNumbers {
        val follows = listOf(0.3, 0.5, 0.7).random(this)
        val locks = nextInt(1, 4)
        return TrackingNumbers(
            followsAhead = nextInt(1, 6),
            followsBack = nextInt(0, 4),
            followsConfidence = follows,
            jumpConfidence = if (locks > 1 && nextBoolean()) follows else follows + 0.2,
            jumpLocks = locks,
            quietAfter = nextInt(5, 30).seconds,
            readsInASecond = listOf(0.0, 0.5, 3.0).random(this),
            // Half of them wait for no report: there the evidence for each lock is checked by itself.
            lateWithin = if (nextBoolean()) 0 else nextInt(1, 4),
            newAyahLocks = nextInt(1, 4),
            newAyahConfidence = if (nextBoolean()) follows else follows + 0.1,
            run = nextInt(2, 4).takeIf { nextBoolean() }?.let { words ->
                RunNumbers(listOf(0.05, 0.2, 0.6).random(this), words, elsewhere = words + nextInt(1, 4))
            },
        )
    }

    private fun Random.range(quran: Shape): TrackingRange = when (nextInt(5)) {
        0 -> TrackingRange.Anywhere
        1 -> TrackingRange.Of(Portion.Hizb(nextInt(1, 3)))
        2 -> TrackingRange.Of(Portion.Juz(1))
        3 -> TrackingRange.Of(Portion.Surah(nextInt(1, 3)))
        else -> quran.ayahs.random(this).let { from ->
            TrackingRange.Of(Portion.Range(from, quran.ayahs.filter { it >= from }.random(this)))
        }
    }

    /** A place of [quran], or now and then one that is not in it. */
    private fun Random.anyPlace(quran: Shape): Candidate = when (nextInt(12)) {
        0 -> Candidate(Ayah(nextInt(0, 8), nextInt(0, 9)), nextInt(0, 9), nextDouble())
        else -> quran.places.random(this).let { Candidate(it.ayah, it.word ?: 1, nextDouble()) }
    }

    /**
     * What an engine that mostly follows would say next: a word or two on from the shown place, or from the last word
     * it named wherever that was, sure of it or not; or anything.
     */
    private fun Random.hearing(quran: Shape, state: TrackingState): Hearing {
        val run = state.followed.run?.takeIf { nextInt(4) != 0 }
        val shown = run?.let { Place(it.ayah, it.word) } ?: state.followed.place
        val least = if (run == null) 0.4 else 0.0
        val on = if (shown == null) -1 else quran.places.indexOf(Place(shown.ayah, shown.word ?: 1))
        val next = quran.places.getOrNull(on + nextInt(0, 3))?.takeIf { on >= 0 }
        return when (nextInt(10)) {
            0 -> ACQUIRING
            1 -> LOST
            2 -> Hearing(EngineState.Ambiguous, List(nextInt(0, 4)) { anyPlace(quran) })
            3, 4 -> Hearing(EngineState.Locked, List(nextInt(0, 3)) { anyPlace(quran) })
            else -> if (next == null) {
                Hearing(EngineState.Locked, listOf(anyPlace(quran)))
            } else {
                Hearing(EngineState.Locked, listOf(Candidate(next.ayah, next.word ?: 1, nextDouble(least, 1.0))))
            }
        }
    }

    private fun Random.act(quran: Shape, state: TrackingState): Act {
        val ayah = if (nextInt(10) == 0) Ayah(nextInt(0, 8), nextInt(0, 9)) else quran.ayahs.random(this)
        val runner = state.forThoseWhoRun()
        return when (nextInt(12)) {
            0, 1 -> Act.Next(state.followed.place?.ayah ?: ayah)
            2 -> Act.Previous(state.followed.place?.ayah ?: ayah)
            3, 4, 5 -> listOf(Act.GoTo(ayah), Act.Here(ayah), Act.PutByHand(ayah)).random(this)
            6 -> Act.Choose(runner.candidates.randomOrNull(this)?.ayah ?: ayah)
            7 -> Act.GoToHeard(runner.heardOutside ?: runner.heardElsewhere ?: ayah)
            8, 9 -> Act.SetMode(Mode.entries.random(this))
            else -> Act.SetRange(range(quran), nextBoolean())
        }
    }

    private fun Random.event(
        quran: Shape,
        state: TrackingState,
        at: Moment,
        sent: List<TrackingEvent> = emptyList(),
    ): TrackingEvent {
        val newest = (state.waiting.map { it.number } + state.followed.heardUpTo).max()
        return when (nextInt(20)) {
            0 -> TrackingEvent.TimePassed(at)
            1 -> TrackingEvent.Recitation(nextBoolean(), at)
            2 -> TrackingEvent.Listening(mark(), at)
            3, 4, 5 -> TrackingEvent.Acted(mark(), act(quran, state), at)
            // Something that was sent before, arriving again.
            6 -> sent.randomOrNull(this) ?: TrackingEvent.TimePassed(at)
            // A report sent after one that has not arrived, the one that was missing, and one from before a resume.
            7 -> TrackingEvent.Heard(state.resumes, newest + nextInt(2, 4), hearing(quran, state), at)
            8 -> TrackingEvent.Heard(state.resumes, state.followed.heardUpTo + 1, hearing(quran, state), at)
            9 -> TrackingEvent.Heard(state.resumes - nextInt(-1, 2), nextLong(0, 5), hearing(quran, state), at)
            else -> TrackingEvent.Heard(state.resumes, newest + 1, hearing(quran, state), at)
        }
    }

    @Test
    fun `the promises hold through long generated sequences over generated Qurans`() {
        repeat(SEQUENCES) { seed ->
            val random = Random(seed)
            val quran = random.shape()
            val automatic = random.numbers().takeIf { random.nextInt(8) != 0 }
            val mode = if (automatic == null) Mode.ByHand else Mode.entries.random(random)
            var state = opened(random.range(quran), automatic, mode, tellOutside = random.nextBoolean(), quran = quran)
            val seen = Seen()
            val sent = mutableListOf<TrackingEvent>()
            var at = START
            repeat(LENGTH) {
                // Mostly a moment later; now and then a long silence, and now and then a moment that is past.
                at += when (random.nextInt(30)) {
                    0 -> 40.seconds
                    1 -> (-3).seconds
                    else -> 0.3.seconds
                }
                val event = random.event(quran, state, at, sent)
                sent += event
                state = step(quran, state, event, seen)
            }
        }
    }

    // Twice, late, out of order.

    /** [reports], numbered as they are listed, arriving in the order [arrival] gives, each at the same moment. */
    private fun arrive(start: TrackingState, reports: List<Hearing>, arrival: List<Int>): TrackingState =
        arrival.fold(start) { state, number ->
            state.decide(TrackingEvent.Heard(state.resumes, number.toLong(), reports[number], START), TINY).state
        }

    private fun <T> permutations(of: List<T>): List<List<T>> =
        if (of.size <= 1) listOf(of) else of.flatMap { first -> permutations(of - first).map { listOf(first) + it } }

    @Test
    fun `reports that arrive twice late or out of order give what they give in order`() {
        val kinds = listOf(
            ACQUIRING,
            LOST,
            locked(2, 1, 1),
            locked(2, 1, 2, NEAR_ENOUGH),
            locked(2, 2, 4),
            locked(2, 3, 1, NEAR_ENOUGH),
            locked(1, 1, 1),
            ambiguous(candidate(2, 2, 1), candidate(1, 1, 1)),
        )
        val orders = permutations(List(ROW) { it })
        val byItsRun = testNumbers(lateWithin = ROW).copy(run = RunNumbers(NEAR_ENOUGH, words = 2, elsewhere = 3))
        val starts = listOf(
            opened(automatic = testNumbers(lateWithin = ROW)),
            opened(automatic = testNumbers(jumpLocks = 2, lateWithin = ROW), mode = Mode.Open),
            opened(automatic = byItsRun),
        )
        // Every row of four reports of the eight kinds, in every order of arrival.
        val rows = starts.sumOf { start ->
            (0 until kinds.size.pow(ROW)).sumOf { code ->
                everyOrder(start, List(ROW) { kinds[code / kinds.size.pow(it) % kinds.size] }, orders)
            }
        }
        assertEquals(starts.size * kinds.size.pow(ROW) * orders.size, rows)
        assertEquals(ROWS, rows)
    }

    /** [reports] in each of [orders], the last of them arriving twice and the first once more after all. */
    private fun everyOrder(start: TrackingState, reports: List<Hearing>, orders: List<List<Int>>): Int {
        val inOrder = arrive(start, reports, orders.first())
        assertTrue(inOrder.waiting.isEmpty())
        for (order in orders) {
            val arrived = arrive(start, reports, order + order.last() + order.first())
            // The revision counts the changes on the way, which differ; everything else is the same.
            hold(arrived.copy(revision = inOrder.revision) == inOrder) {
                "$reports arriving as $order gave ${arrived.forListeners()}, not ${inOrder.forListeners()}"
            }
        }
        return orders.size
    }

    private fun Int.pow(times: Int): Int = (1..times).fold(1) { product, _ -> product * this }

    @Test
    fun `at every moment what was taken is what the reports up to there give in order`() {
        repeat(SEQUENCES) { seed ->
            val random = Random(seed)
            val quran = random.shape()
            val numbers = random.numbers()
            val range = random.range(quran)
            fun start(late: Int) = opened(range, numbers.copy(lateWithin = late), Mode.Open, quran = quran)
            // A stream of reports, each a word or so on from the last, arriving a little shuffled, some twice.
            var imagined = start(0)
            val stream = List(STREAM) { number ->
                val heard = TrackingEvent.Heard(0, number.toLong(), random.hearing(quran, imagined), START)
                imagined = imagined.decide(heard, quran).state
                heard
            }
            val arrival = stream.chunked(random.nextInt(1, 6)).flatMap { it.shuffled(random) }
                .flatMap { if (random.nextInt(6) == 0) listOf(it, it) else listOf(it) }
            var state = start(numbers.lateWithin)
            val taken = mutableListOf<TrackingEvent.Heard>()
            for (heard in arrival) {
                val outcome = state.decide(heard, quran)
                if (outcome is TrackingOutcome.Done) taken += heard
                state = outcome.state
                val upTo = taken.filter { it.number <= state.followed.heardUpTo }.sortedBy { it.number }
                val inOrder = upTo.fold(start(0)) { before, report -> before.decide(report, quran).state }
                assertEquals(inOrder.followed, state.followed, "seed $seed, after $heard")
                assertEquals(inOrder.forListeners(), state.forListeners(), "seed $seed, after $heard")
            }
        }
    }

    @Test
    fun `the state at a moment does not depend on how often time was said to pass`() {
        repeat(SEQUENCES) { seed ->
            val random = Random(seed)
            val quran = random.shape()
            var plain = opened(random.range(quran), random.numbers(), quran = quran)
            var ticked = plain
            var at = START
            repeat(LENGTH / 4) {
                val gap = random.nextInt(0, 20).seconds
                val event = random.event(quran, plain, at + gap)
                // The same event to both; one of them is also told of the time on the way to it.
                if (event.at > at) {
                    ticked = ticked.decide(TrackingEvent.TimePassed(at + gap / 2), quran).state
                    ticked = ticked.decide(TrackingEvent.TimePassed(at + gap), quran).state
                }
                at += gap
                plain = plain.decide(event, quran).state
                ticked = ticked.decide(event, quran).state
                assertEquals(plain.copy(revision = 0), ticked.copy(revision = 0), "seed $seed, after $event")
            }
        }
    }

    @Test
    fun `with no numbers nothing an engine says ever changes anything`() {
        repeat(SEQUENCES) { seed ->
            val random = Random(seed)
            val quran = random.shape()
            var state = opened(random.range(quran), automatic = null, quran = quran)
            val seen = Seen()
            repeat(LENGTH / 4) {
                val event = random.event(quran, state, START)
                val before = state
                state = step(quran, state, event, seen)
                hold(state.mode == Mode.ByHand && state.head == Head.ByHand) { "it left يدوي on $event" }
                hold(event is TrackingEvent.Acted || event is TrackingEvent.Recitation || state == before) {
                    "seed $seed: $event changed the tracking"
                }
            }
        }
    }

    private companion object {
        const val DEPTH = 3
        const val WALKED = 512_000
        const val SEQUENCES = 300
        const val LENGTH = 200
        const val ROW = 4
        const val STREAM = 60
        const val ROWS = 294_912
    }
}
