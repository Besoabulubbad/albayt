package app.albayt.core.accounts

import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceHeard
import app.albayt.core.live.placeSeen
import app.albayt.core.realtime.SeenLive
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource

/** What the Mac that hears the reciter said in the voice room of [live]. */
internal data class HeardIn(val live: LiveId, val place: PlaceHeard)

/**
 * The place of one live as this phone was told it in the live's room (docs/specs/realtime.md, "The wheel that follows
 * him"). Which ayah is shown and what the head says is the live's own rule (`placeSeen`); here is what this phone alone
 * knows: the last it was told, also while the reciter's phone is away, and for how long of the recitation it was told
 * nothing.
 */
internal class HeardPlace(
    private val clock: TimeSource.WithComparableMarks,
    private val within: Duration = LiveNumbers().heardWithin,
) {
    private var heard: PlaceHeard? = null

    /** When it was last told, or when he pressed play, whichever is later; null while he does not recite. */
    private var from: ComparableTimeMark? = null

    fun told(place: PlaceHeard) {
        if (place == heard) return
        heard = place
        if (from != null) from = clock.markNow()
    }

    /** [live], as the service sent it, with the place this phone shows. */
    fun into(live: SeenLive): SeenLive {
        from = if (live.view.phase == Phase.Reciting) from ?: clock.markNow() else null
        val seen = live.view.placeSeen(heard, silent = silentIn() == Duration.ZERO)
        return live.copy(view = live.view.copy(place = seen.ayah), head = seen.head)
    }

    /** How long until the head says that the tracking stopped, if nothing is told; null when nothing is waited for. */
    fun silentIn(): Duration? =
        from?.takeIf { heard != null }?.let { (within - it.elapsedNow()).coerceAtLeast(Duration.ZERO) }
}
