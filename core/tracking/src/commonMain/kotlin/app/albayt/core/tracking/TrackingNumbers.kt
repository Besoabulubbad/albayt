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
    /** How many locks in a row must agree on a jump, each on a later word than the one before, for it to be taken. */
    val jumpLocks: Int,
    /** With no word from the engine for this long, the tracking is stopped, and says so. */
    val quietAfter: Duration,
    /**
     * How many words he reads on in a second, at the most. A jump agrees with a person's word when he can have come so
     * far since they said it; a longer one does not take the place away. None: only what follows on from it agrees.
     */
    val readsInASecond: Double,
    /**
     * How many of the engine's reports may wait for one that was sent before them and has not arrived. None: each is
     * taken as it arrives, and one that arrives after a later one is dropped.
     */
    val lateWithin: Int,
    /**
     * How many locks in a row, each on a later word, must agree before the wheel leaves the shown ayah for one that
     * follows on from it. One: the next ayah is taken as the next word is.
     *
     * The first sound after an ayah ends is often taken by the engine for the next ayah's first word, however sure it
     * says it is, also when the reciter stopped to talk, went back or went elsewhere. At its second word a guess
     * falls away and the truth does not (docs/research/verse-tracking.md, "What the numbers must be").
     */
    val newAyahLocks: Int = 1,
    /** The least confidence of each of those locks. */
    val newAyahConfidence: Double = followsConfidence,
    /** When words that read on are proof though none is sure by itself, or null: only sure words move the wheel. */
    val run: RunNumbers? = null,
) {
    init {
        require(followsAhead >= 1) { "The next word must follow on" }
        require(followsBack >= 0 && lateWithin >= 0) { "A count is not negative" }
        require(jumpLocks >= 1 && newAyahLocks >= 1) { "A jump, and a new ayah, need a lock" }
        require(newAyahConfidence >= followsConfidence) { "A new ayah needs no less than the next word" }
        require(quietAfter.isPositive()) { "Quiet takes time" }
        require(readsInASecond >= 0) { "Nobody recites backwards" }
        // "A far jump needs more evidence than the next word."
        require(jumpConfidence >= followsConfidence && (jumpLocks > 1 || jumpConfidence > followsConfidence)) {
            "A jump needs more evidence than the next word"
        }
    }
}

/**
 * When a [Run] of words is proof (docs/specs/tracking-rules.md, "A run of words"). NONE HAS A VALUE HERE either: they
 * are the replays' to give (docs/research/verse-tracking.md, "A run of words").
 */
data class RunNumbers(
    /** A word the engine is less sure of than this bears nothing out: that is how talk sounds to it. */
    val confidence: Double,
    /** How many of its own words an ayah needs before the wheel comes to it; all of a shorter one, and never one. */
    val words: Int,
    /** For a place that does not follow on: how many words more than are read the same at another place. */
    val elsewhere: Int,
) {
    init {
        require(confidence > 0 && confidence <= 1) { "A word that does not fit at all bears nothing out" }
        require(words >= 2) { "One word is no run" }
        // "A far jump needs more evidence than the next word."
        require(elsewhere > words) { "A place elsewhere needs a longer run than the next ayah" }
    }
}
