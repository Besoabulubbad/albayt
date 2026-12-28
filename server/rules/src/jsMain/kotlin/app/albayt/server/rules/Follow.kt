@file:OptIn(ExperimentalJsExport::class)

package app.albayt.server.rules

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.live.Portion
import app.albayt.core.tracking.Act
import app.albayt.core.tracking.Candidate
import app.albayt.core.tracking.EngineState
import app.albayt.core.tracking.Hearing
import app.albayt.core.tracking.Mark
import app.albayt.core.tracking.Mode
import app.albayt.core.tracking.RunNumbers
import app.albayt.core.tracking.TrackingEvent
import app.albayt.core.tracking.TrackingNumbers
import app.albayt.core.tracking.TrackingOpening
import app.albayt.core.tracking.TrackingOutcome
import app.albayt.core.tracking.TrackingRange
import app.albayt.core.tracking.TrackingRefusal
import app.albayt.core.tracking.TrackingState
import app.albayt.core.tracking.decide
import app.albayt.core.tracking.forListeners
import app.albayt.core.tracking.forThoseWhoRun
import app.albayt.core.tracking.startTracking
import kotlin.time.Duration.Companion.seconds

/**
 * The numbers the first trial gives (docs/research/verse-tracking.md, "What the numbers must be"). They are ADR 0060's
 * proposal, so they stand here, beside the one program that tries them, and in no part of the app. The words read in
 * a second are not that trial's: three is where the replays of a person's word begin (docs/specs/tracking-rules.md).
 */
internal val TRIED = TrackingNumbers(
    followsAhead = 8,
    followsBack = 3,
    followsConfidence = 0.5,
    jumpConfidence = 0.8,
    jumpLocks = 4,
    quietAfter = 15.seconds,
    readsInASecond = 3.0,
    lateWithin = 0,
    newAyahLocks = 2,
    newAyahConfidence = 0.6,
)

/**
 * A run of words, which reads on though no word of it is sure. **It did not pass:** on recordings it had not seen it
 * showed one wrong ayah that [TRIED] alone does not (docs/research/verse-tracking.md, "A run of words"). So it is off,
 * and whoever starts the program asks for it by name (`server/follow.sh --run`).
 */
internal val RUN = RunNumbers(confidence = 0.05, words = 3, elsewhere = 4)

/**
 * One live, followed by the app's own rules over what the engine reports. It begins with no place and no range, until
 * it is told the ayah a person put ([puts]) and the portion the reciter announced ([holdsTo]). [ayahs] is how many
 * ayahs each surah has, [words] how many words each ayah has and [alike] what [readAlike] says of each word, in the
 * Mushaf's order, all from the verse data. With [runs] a run of words is taken too ([RUN]). Every moment is the
 * program's own, in milliseconds. What each act answers is what is shown after it ([said]).
 */
@JsExport
class Follow(ayahs: Array<Int>, words: Array<Int>, alike: Array<Int>, runs: Boolean, at: Double) {
    private val quran = Counts(ayahs, words, alike)
    private var state: TrackingState = run {
        val numbers = if (runs) TRIED.copy(run = RUN) else TRIED
        val opened = startTracking(TrackingRange.Anywhere, quran, moment(at), numbers, mode = Mode.Open)
        (opened as TrackingOpening.Opened).state
    }
    private var reports = 0L
    private var starts = 0
    private var acts = 0

    /** The engine began to listen, or began again: it knows nothing of what came before. */
    fun begins(at: Double): String {
        starts += 1
        return after(TrackingEvent.Listening(Mark("the engine, $starts"), moment(at)))
    }

    /**
     * The engine's report: its state in its own [word], and the places it names in one row of numbers, four to a
     * place (surah, ayah, word, confidence). A word that is none of its four, or a row that is not whole, is no
     * report, and changes nothing.
     */
    fun hears(word: String, places: Array<Double>, at: Double): String {
        val said = EngineState.entries.find { it.name.equals(word, ignoreCase = true) }
        if (said == null || places.size % PLACE != 0) return said()
        val named = places.toList().chunked(PLACE).map { place ->
            val (surah, ayah, position) = place.map { it.toInt() }
            Candidate(Ayah(surah, ayah), ours(surah, ayah, position), confidence = place.last())
        }
        return after(TrackingEvent.Heard(state.resumes, reports, Hearing(said, named), moment(at)))
    }

    /** Time passed: an engine that has said nothing for too long is known to be quiet. */
    fun passes(at: Double): String = after(TrackingEvent.TimePassed(moment(at)))

    /** The reciter alone may be heard ([on]), or others may too and nobody is listened to. */
    fun recites(on: Boolean, at: Double): String = after(TrackingEvent.Recitation(on, moment(at)))

    /**
     * Held to a portion, given by its first and its last ayah ([surah, ayah, surah, ayah]), or to nothing when
     * [portion] is empty. It applies at once, and the place stays where it is. Whether it is a portion of the Quran.
     */
    fun holdsTo(portion: Array<Int>, at: Double): Boolean {
        val range = if (portion.isEmpty()) {
            TrackingRange.Anywhere
        } else {
            val (from, to) = portion.toList().chunked(2).map { (surah, ayah) -> Ayah(surah, ayah) }
            TrackingRange.Of(Portion.Range(from, to))
        }
        val set = state.decide(act(Act.SetRange(range, tellOutside = true), at), quran)
        if ((set as? TrackingOutcome.Refused)?.why == TrackingRefusal.NoSuchPlace) return false
        state = set.state
        val mode = if (portion.isEmpty()) Mode.Open else Mode.Locked
        state = state.decide(act(Act.SetMode(mode), at), quran).state
        return true
    }

    /**
     * The reciter or a moderator put the place on an ayah. It is there at once, and the engine is to begin again: what
     * it hears from now is judged from that ayah (docs/specs/tracking-rules.md, "A person's word holds").
     */
    fun puts(surah: Int, ayah: Int, at: Double): String = after(act(Act.GoTo(Ayah(surah, ayah)), at))

    private fun act(what: Act, at: Double): TrackingEvent {
        acts += 1
        return TrackingEvent.Acted(Mark("the person at the Mac, $acts"), what, moment(at))
    }

    /**
     * What a listener would be shown, and how sure the engine is: `{"head","ayah":[surah,ayah]|null,"confidence":
     * number|null,"maybe":[[surah,ayah]],"outside":[surah,ayah]|null}`. "maybe" is the places it cannot tell apart,
     * and "outside" the ayah heard from outside the portion. A listener never sees either.
     */
    fun said(): String {
        val sees = state.forListeners()
        val runs = state.forThoseWhoRun()
        val out: dynamic = js("({})")
        out.head = sees.head.name
        out.ayah = sees.place?.ayah?.let(::pair)
        out.confidence = runs.confidence
        out.maybe = runs.candidates.map { it.ayah }.distinct().map(::pair).toTypedArray()
        out.outside = runs.heardOutside?.let(::pair)
        return JSON.stringify(out.unsafeCast<Any>())
    }

    private fun after(event: TrackingEvent): String {
        val resumes = state.resumes
        if (event is TrackingEvent.Heard) reports += 1
        state = state.decide(event, quran).state
        // Told to begin again, the engine's reports are counted from 0 again.
        if (state.resumes != resumes) reports = 0
        return said()
    }

    private fun pair(ayah: Ayah): Array<Int> = arrayOf(ayah.surah, ayah.ayah)

    private companion object {
        /** The numbers that make a place: surah, ayah, word, confidence. */
        const val PLACE = 4
    }
}

private fun moment(at: Double): Moment = Moment(at.toLong())

/**
 * The engine's word [word] as our word. The two cut every ayah into the same words but one, 37:130, where our third
 * word is their third and fourth (docs/research/verse-tracking.md, "Are its words our words?").
 */
internal fun ours(surah: Int, ayah: Int, word: Int): Int =
    if (Ayah(surah, ayah) == CUT_OTHERWISE && word > ITS_WORDS) ITS_WORDS else word

private val CUT_OTHERWISE = Ayah(surah = 37, ayah = 130)
private const val ITS_WORDS = 3
