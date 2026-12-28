package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import kotlin.time.Duration

/** Who put the shown place where it is. */
enum class SetBy { ALock, APerson }

/**
 * A jump, or a new ayah, that the engine locked on and that is not yet proven: where its last lock was, how many
 * agreed so far, and the confidence of the least sure of them.
 */
data class Pending(val ayah: Ayah, val word: Int, val locks: Int, val least: Double)

/**
 * A person's word that the engine has not agreed with yet: while it holds, no jump takes the place, however sure.
 * [since] is when it was said, or when the recitation last began again after it, and [before] how long was recited
 * after it by then: nobody reads on in a break.
 */
data class Held(val since: Moment, val before: Duration = Duration.ZERO) {
    /** How long was recited since the person's word, by [now] in the recitation. */
    fun recitedBy(now: Moment): Duration = before + (now - since)
}

/** One report of the engine that waits for an earlier one. */
data class Waiting(val number: Long, val hearing: Hearing)

/**
 * What the engine's reports, taken in their own order, and the people's acts have brought.
 *
 * [place] is only ever a place a lock gave that the rules took, or an ayah a person set: listeners never see a
 * guessed verse.
 */
data class Followed(
    val place: Place? = null,
    val setBy: SetBy? = null,
    /** What the engine last said of the place. Never [Head.ByHand]: that is the mode's. */
    val head: Head = Head.Finding,
    /** The confidence of the lock that was last taken, while the place is being followed. */
    val confidence: Double? = null,
    val pending: Pending? = null,
    /** The words named one after another that read on, up to the last lock; null while they are not weighed. */
    val run: Run? = null,
    /** The places an ambiguous report named, while it is the last thing heard. For those who run the live only. */
    val candidates: List<Candidate> = emptyList(),
    /** The ayah last heard from outside the range and not gone to. For those who run the live only. */
    val outside: Ayah? = null,
    /** A person put the place, and the engine has not gone on from it yet. Null once it has. */
    val held: Held? = null,
    /** The ayah a jump was proven to while a person's word held the place. For those who run the live only. */
    val elsewhere: Ayah? = null,
    /** The number of the last report taken since the last resume, or [NOTHING_HEARD]. */
    val heardUpTo: Long = NOTHING_HEARD,
    /** The engine has named a place since the last resume. Before that it has none to lose. */
    val named: Boolean = false,
) {
    companion object {
        const val NOTHING_HEARD = -1L
    }
}

/**
 * The tracking of one live, whole: 7.11's `verse` and `tracking`. Whoever is believed holds it and decides on it
 * ([decide]); a phone is sent a cut of it ([forListeners], [forThoseWhoRun]).
 */
data class TrackingState(
    val mode: Mode,
    val range: TrackingRange,
    /** The ayahs of [range], from the Quran's own data, or null for anywhere. */
    val span: Span?,
    /** M4's switch: whether those who run the live are told of an ayah heard from outside the range. */
    val tellOutside: Boolean,
    /**
     * The numbers the engine is judged by, or null while the automatic mode is not switched on: then the mode is
     * يدوي and stays so, and nothing an engine says changes anything.
     */
    val automatic: TrackingNumbers?,
    /** The live is in تلاوة. Outside it the place is held, by the engine and by people alike. */
    val reciting: Boolean,
    /** The last moment the state has seen. It never goes back. */
    val asOf: Moment,
    /** Grows by one with every change, so that of two copies the newer can be told. */
    val revision: Long = 0,
    /** How many times the engine was told where to resume from. A report from before the last one is dropped. */
    val resumes: Int = 0,
    val followed: Followed = Followed(),
    /** Reports that arrived before one that was sent earlier, in their order, at most [TrackingNumbers.lateWithin]. */
    val waiting: List<Waiting> = emptyList(),
    /** When the engine was last heard from, or last told where to resume. */
    val quietSince: Moment,
    /** The engine has said nothing for [TrackingNumbers.quietAfter] while it should be listening. */
    val quiet: Boolean = false,
    /** The marks of what was taken, so that a press or a start that arrives twice is one. */
    val marks: Set<Mark> = emptySet(),
) {
    /** The engine is being listened to: an automatic mode, in the recitation. */
    val listens: Boolean get() = automatic != null && mode.follows && reciting

    val head: Head
        get() = when {
            !mode.follows -> Head.ByHand
            quiet -> Head.Stopped
            else -> followed.head
        }

    /** Whether [ayah] is one مقفل follows the engine to. In مفتوح, and with the range open, every ayah is. */
    fun holds(ayah: Ayah): Boolean = mode != Mode.Locked || span == null || ayah in span
}

/** What a listener is shown (L3a, L3h). It has no field for a candidate or for anything the engine only heard. */
data class ListenerSees(val place: Place?, val head: Head)

/** One of the places the engine could not tell apart, as those who run the live are offered it (M3b). */
data class Offered(
    val ayah: Ayah,
    val word: Int,
    val confidence: Double,
    /** «ضمن النطاق», or «خارج النطاق». */
    val inRange: Boolean,
    /** «اخترنا التي في النطاق»: the only one inside the range. Listeners are not shown it until a lock says so. */
    val taken: Boolean,
)

/** What those who run the live are shown beside what every listener is (M1, M3, M3b, M4). */
data class RunnerSees(
    val mode: Mode,
    val range: TrackingRange,
    val span: Span?,
    val tellOutside: Boolean,
    /** Whether مقفل and مفتوح can be chosen: the automatic mode is switched on. */
    val automatic: Boolean,
    /** «موضعان محتملان», with «اختر». */
    val candidates: List<Offered>,
    /** «سمعنا آية من خارج النطاق», with «اذهب إليها». */
    val heardOutside: Ayah?,
    /** The ayah heard while a person's word holds the place elsewhere, with «اذهب إليها». */
    val heardElsewhere: Ayah?,
    /** «إن ضاع الموضع», with «ضعها يدويًا». */
    val lost: Boolean,
    /** What M3's «ثقة عالية» is read from: the confidence of the lock being followed, or null. */
    val confidence: Double?,
)

fun TrackingState.forListeners(): ListenerSees = ListenerSees(followed.place, head)

fun TrackingState.forThoseWhoRun(): RunnerSees {
    val named = if (head == Head.Unsure) followed.candidates else emptyList()
    val inside = named.filter { holds(it.ayah) }.map { it.ayah }.distinct()
    return RunnerSees(
        mode = mode,
        range = range,
        span = span,
        tellOutside = tellOutside,
        automatic = automatic != null,
        candidates = named
            .map { Offered(it.ayah, it.word, it.confidence, holds(it.ayah), inside.size == 1 && it.ayah in inside) }
            .sortedWith(compareByDescending<Offered> { it.inRange }.thenByDescending { it.confidence }),
        heardOutside = followed.outside.takeIf { mode == Mode.Locked },
        heardElsewhere = followed.elsewhere,
        lost = head == Head.Stopped,
        confidence = followed.confidence.takeIf { head == Head.Following },
    )
}
