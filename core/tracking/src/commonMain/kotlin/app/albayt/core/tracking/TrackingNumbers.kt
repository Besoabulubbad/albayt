package app.albayt.core.tracking

import kotlin.time.Duration

/**
 * Every number the rules judge the engine by. NONE HAS A VALUE HERE, and none is measured: "the thresholds are set
 * from the replays, not guessed" (docs/testing/verse-tracking.md, layer 2), and the replays are the first trial's,
 * which is not written. Whoever switches the automatic mode on hands these in, from that trial's result; a test
 * hands in its own. Also their shape (that a jump is proven by confidence and by locks that agree, and that near is
 * counted in words) is these rules' proposal, for the trial to keep or change.
 *
 * A live with no numbers is by hand: see [TrackingState.automatic].
 */
data class TrackingNumbers(
    /** A lock this many words ahead of the shown place, or fewer, follows on from it. More is a jump. */
    val followsAhead: Int,
    /** A lock this many words behind the shown place, or fewer, follows on from it: a word said again. */
    val followsBack: Int,
    /** The least confidence at which a lock that follows on is taken. */
    val followsConfidence: Double,
    /** The least confidence at which a lock that is a jump counts. */
    val jumpConfidence: Double,
    /** How many locks in a row must agree on a jump, each following on from the one before, for it to be taken. */
    val jumpLocks: Int,
    /** With no word from the engine for this long, the tracking is stopped, and says so. */
    val quietAfter: Duration,
    /**
     * How many of the engine's reports may wait for one that was sent before them and has not arrived. None: each is
     * taken as it arrives, and one that arrives after a later one is dropped.
     */
    val lateWithin: Int,
    /**
     * The least confidence at which one lock is enough to leave the shown ayah for one that follows on from it. Under
     * it, [newAyahLocks] locks in a row must agree on the new ayah first. The least there is: what is enough for the
     * next word is enough for the next ayah.
     *
     * The first sound after an ayah ends is often taken by the engine for the next ayah's first word, also when the
     * reciter stopped to talk, went back or went elsewhere; at its second word a guess falls away and the truth does
     * not (docs/research/verse-tracking.md, "What the numbers must be").
     */
    val newAyahConfidence: Double = followsConfidence,
    /** How many locks in a row must agree on an ayah that follows on, when the first is not sure enough by itself. */
    val newAyahLocks: Int = 2,
) {
    init {
        require(followsAhead >= 1) { "The next word must follow on" }
        require(followsBack >= 0 && lateWithin >= 0) { "A count is not negative" }
        require(jumpLocks >= 1 && newAyahLocks >= 1) { "A jump, and a new ayah, need a lock" }
        require(newAyahConfidence >= followsConfidence) { "A new ayah needs no less than the next word" }
        require(quietAfter.isPositive()) { "Quiet takes time" }
        // "A far jump needs more evidence than the next word."
        require(jumpConfidence >= followsConfidence && (jumpLocks > 1 || jumpConfidence > followsConfidence)) {
            "A jump needs more evidence than the next word"
        }
    }
}
