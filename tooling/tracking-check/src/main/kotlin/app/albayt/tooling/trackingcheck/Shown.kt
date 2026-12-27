package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.tracking.Act
import app.albayt.core.tracking.Hearing
import app.albayt.core.tracking.ListenerSees
import app.albayt.core.tracking.Mark
import app.albayt.core.tracking.Mode
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.TrackingEvent
import app.albayt.core.tracking.TrackingNumbers
import app.albayt.core.tracking.TrackingOpening
import app.albayt.core.tracking.TrackingRange
import app.albayt.core.tracking.decide
import app.albayt.core.tracking.forListeners
import app.albayt.core.tracking.startTracking

/** An ayah as it was recited: from when to when in the recording, in milliseconds. */
data class Recited(val ayah: Ayah, val from: Long, val to: Long)

/** One report of the engine, and how much of the sound it had been given when it came, in milliseconds. */
class Report(val at: Long, val hearing: Hearing)

/** What a listener is shown from [at] on. */
class Change(val at: Long, val sees: ListenerSees)

/**
 * What a listener of this recitation would have been shown, by the app's own rules: every report is handed to them
 * as the engine sends it, and time passes between the reports. With [begins], the reciter named his first ayah as he
 * began, as he does in a live («أنا هنا», S3b); without it the engine finds the place alone.
 */
@Suppress("LongParameterList") // everything a live is begun with
fun shown(
    reports: List<Report>,
    range: TrackingRange,
    mode: Mode,
    numbers: TrackingNumbers,
    quran: QuranShape,
    until: Long,
    begins: Ayah? = null,
): List<Change> {
    val opened = startTracking(range, quran, Moment(0), numbers, mode = mode)
    var state = (opened as TrackingOpening.Opened).state
    val out = mutableListOf(Change(0, state.forListeners()))
    fun tell(event: TrackingEvent, at: Long) {
        state = state.decide(event, quran).state
        val sees = state.forListeners()
        if (sees != out.last().sees) out += Change(at, sees)
    }
    tell(TrackingEvent.Listening(Mark("the engine"), Moment(0)), 0)
    if (begins != null) tell(TrackingEvent.Acted(Mark("the reciter"), Act.Here(begins), Moment(0)), 0)
    var passed = 0L
    reports.forEachIndexed { number, report ->
        while (passed + STEP <= report.at) {
            passed += STEP
            tell(TrackingEvent.TimePassed(Moment(passed)), passed)
        }
        val heard = TrackingEvent.Heard(state.resumes, number.toLong(), report.hearing, Moment(report.at))
        tell(heard, report.at)
    }
    while (passed + STEP <= until) {
        passed += STEP
        tell(TrackingEvent.TimePassed(Moment(passed)), passed)
    }
    return out
}

private const val STEP = 500L
