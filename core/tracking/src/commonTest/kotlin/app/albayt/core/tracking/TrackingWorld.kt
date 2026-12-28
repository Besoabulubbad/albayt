package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.live.Portion
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A Quran made of counts alone, for the tests: for each surah, the words of each of its ayahs; and its hizbs. No
 * verse is typed anywhere: the rules never see one. [read] is what each word is read like, a number each in the order
 * of recitation, two words with the same number being read the same; none are when it is not given.
 */
internal class Shape(
    private val words: List<List<Int>>,
    private val hizbs: List<Span>,
    val read: List<Int> = List(words.sumOf { it.sum() }) { it },
) : QuranShape {
    override fun ayahsIn(surah: Int): Int = words.getOrNull(surah - 1)?.size ?: 0
    override fun wordsIn(ayah: Ayah): Int = words.getOrNull(ayah.surah - 1)?.getOrNull(ayah.ayah - 1) ?: 0
    override fun hizb(number: Int): Span? = hizbs.getOrNull(number - 1)

    /** Every ayah, in order. */
    val ayahs: List<Ayah> = words.flatMapIndexed { surah, counts -> counts.indices.map { Ayah(surah + 1, it + 1) } }

    /** Every word of every ayah, in the order of recitation. */
    val places: List<Place> = ayahs.flatMap { ayah -> (1..wordsIn(ayah)).map { Place(ayah, it) } }

    /** Found by looking at every other word, which a Quran this small allows: not how [wordsReadAlike] finds it. */
    private val alike: Map<Place, Int> by lazy {
        places.indices.associate { at ->
            places[at] to read.indices.filter { it != at }.maxOf { other ->
                (0..minOf(at, other)).takeWhile { read[at - it] == read[other - it] }.size
            }
        }
    }

    override fun alike(ayah: Ayah, word: Int): Int = alike.getValue(Place(ayah, word))
}

/**
 * Three surahs: two ayahs of 3 and 2 words; three of 2, 4 and 1; one of 2. Two hizbs, the second from 2:2, so the
 * one juz is the whole of it.
 */
internal val TINY = Shape(
    words = listOf(listOf(3, 2), listOf(2, 4, 1), listOf(2)),
    hizbs = listOf(Span(Ayah(1, 1), Ayah(2, 1)), Span(Ayah(2, 2), Ayah(3, 1))),
)

/** The second surah of [TINY]: the range most tests hold the engine to. */
internal val MIDDLE = TrackingRange.Of(Portion.Surah(2))

internal val START = Moment(1_000_000)

/**
 * Numbers for the tests. THE TESTS' OWN, and nothing else's: no value here was measured, and none is a proposal for
 * the app (docs/specs/tracking-rules.md, "The numbers").
 */
@Suppress("LongParameterList") // one for each number of the rules
internal fun testNumbers(
    followsAhead: Int = 2,
    followsBack: Int = 1,
    followsConfidence: Double = 0.6,
    jumpConfidence: Double = 0.8,
    jumpLocks: Int = 1,
    quietAfter: Duration = 10.seconds,
    readsInASecond: Double = 1.0,
    lateWithin: Int = 0,
) = TrackingNumbers(
    followsAhead,
    followsBack,
    followsConfidence,
    jumpConfidence,
    jumpLocks,
    quietAfter,
    readsInASecond,
    lateWithin,
)

internal fun opened(
    range: TrackingRange = MIDDLE,
    automatic: TrackingNumbers? = testNumbers(),
    mode: Mode = if (automatic == null) Mode.ByHand else Mode.Locked,
    tellOutside: Boolean = true,
    quran: QuranShape = TINY,
): TrackingState =
    assertIs<TrackingOpening.Opened>(startTracking(range, quran, START, automatic, tellOutside, mode)).state

internal fun locked(surah: Int, ayah: Int, word: Int, confidence: Double = SURE): Hearing =
    Hearing(EngineState.Locked, listOf(Candidate(Ayah(surah, ayah), word, confidence)))

internal fun ambiguous(vararg places: Candidate): Hearing = Hearing(EngineState.Ambiguous, places.toList())

internal fun candidate(surah: Int, ayah: Int, word: Int, confidence: Double = SURE) =
    Candidate(Ayah(surah, ayah), word, confidence)

internal val ACQUIRING = Hearing(EngineState.Acquiring)
internal val LOST = Hearing(EngineState.Lost)

/** Confidences on the two sides of [testNumbers]'s two bars. */
internal const val SURE = 0.9
internal const val NEAR_ENOUGH = 0.7
internal const val FAINT = 0.5

/**
 * A live's tracking being driven: it gives each report of the engine the number and the resume a well-behaved
 * engine would, and each press its own mark.
 */
internal class Drive(var state: TrackingState, private val quran: QuranShape = TINY) {
    var now: Moment = state.asOf
    private var marks = 0
    var last: TrackingOutcome? = null
        private set

    /** Everything told since the drive began. */
    val told = mutableListOf<TrackingTell>()

    val place: Place? get() = state.followed.place
    val head: Head get() = state.head
    val listener: ListenerSees get() = state.forListeners()
    val runner: RunnerSees get() = state.forThoseWhoRun()
    val nextNumber: Long get() = (state.waiting.map { it.number } + state.followed.heardUpTo).max() + 1

    fun send(event: TrackingEvent): TrackingOutcome = state.decide(event, quran).also {
        state = it.state
        told += it.tell
        last = it
    }

    /** The engine's next report. */
    fun hear(hearing: Hearing, number: Long = nextNumber, since: Int = state.resumes): TrackingOutcome =
        send(TrackingEvent.Heard(since, number, hearing, now))

    fun act(act: Act, mark: Mark = Mark("press-${marks++}")): TrackingOutcome =
        send(TrackingEvent.Acted(mark, act, now))

    fun pass(time: Duration): TrackingOutcome {
        now += time
        return send(TrackingEvent.TimePassed(now))
    }

    fun recitation(on: Boolean): TrackingOutcome = send(TrackingEvent.Recitation(on, now))

    fun refused(outcome: TrackingOutcome, why: TrackingRefusal) {
        assertEquals(why, assertIs<TrackingOutcome.Refused>(outcome, "$outcome").why)
    }

    fun done(outcome: TrackingOutcome): TrackingOutcome.Done = assertIs<TrackingOutcome.Done>(outcome, "$outcome")

    /** What was told to [whom] by the last event. */
    fun toldTo(whom: Told): List<TrackingNotice> = last?.tell.orEmpty().filter { it.to == whom }.map { it.what }
}
