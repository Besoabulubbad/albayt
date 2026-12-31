package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Ask
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.PersonId
import app.albayt.core.live.Refusal
import app.albayt.core.live.Reported
import app.albayt.core.live.ReportedMessage
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.Job
import kotlin.time.TimeSource

/**
 * What was reported in a live, with whoever runs it (design v10 M7; docs/specs/screens/live.md, "The reports"): the
 * messages, and then the people who were reported without one, each with what one press does about it. The service
 * sends how many reported and never who, so nothing here knows it either.
 *
 * - **What was reported most is first,** and the older first of two alike. While the list is open its rows keep their
 *   places, and what comes joins them at the end: a row never moves from under the finger that goes to it.
 * - **Nobody judges what was reported of themselves:** it is not in their list. Another who runs the live has it.
 * - **Stopping a writer or removing them takes the message too,** after it: what did not come through leaves the row.
 * - **What another moderator did first** is so already, and nothing is said of it.
 */
internal class OwnReports(
    private val live: LiveId,
    private val lives: Lives,
    private val page: Page,
    time: TimeSource,
) {
    /** What this needs of the page it is part of. */
    interface Page {
        fun launch(work: suspend () -> Unit): Job
        fun changed()
        fun say(said: LiveSaid)
    }

    private var last: SeenLive? = null
    private var isOpen = false
    private var removing: Reported? = null
    private var busy: Set<Reported> = emptySet()
    private val press = OnePress(time)

    /** What waits to be judged, in the order it stands in the list. */
    var reports: List<ReportIs> = emptyList()
        private set

    /** The list, where it is open. */
    val sheet: ReportsSheet?
        get() = if (isOpen) ReportsSheet(removing?.let { about -> reports.firstOrNull { it.about == about } }) else null

    fun seen(now: SeenLive) {
        last = now
        draw()
    }

    fun gone() {
        last = null
        isOpen = false
        removing = null
        reports = emptyList()
    }

    fun does(intent: ReportsIntent) {
        when (intent) {
            ReportsIntent.Open -> isOpen = true
            ReportsIntent.Close -> {
                isOpen = false
                removing = null
                draw()
            }
            is ReportsIntent.Judge -> judge(intent.about, intent.act)
            ReportsIntent.DoNotRemove -> removing = null
        }
    }

    private fun draw() {
        val now = last ?: return
        val all = now.messages() + now.people()
        val places = reports.withIndex().associate { (at, report) -> report.about to at }
        reports = if (isOpen) all.sortedBy { places[it.about] ?: places.size } else all
        if (reports.none { it.about == removing }) removing = null
    }

    private fun SeenLive.messages(): List<ReportIs> = view.running?.reportedMessages.orEmpty()
        .filter { it.by != view.me.person }
        .sortedWith(compareByDescending<ReportedMessage> { it.reports }.thenBy { it.at })
        .map { report(Reported.AMessage(it.id), it.by, it.reports, it.text, it.hidden) }

    /** When somebody was reported is not told: two alike stand always in the same order. */
    private fun SeenLive.people(): List<ReportIs> = view.running?.reportedPeople.orEmpty().entries
        .filter { it.key != view.me.person }
        .sortedWith(compareByDescending<Map.Entry<PersonId, Int>> { it.value }.thenBy { it.key.value })
        .map { (person, reports) -> report(Reported.APerson(person), person, reports) }

    private fun SeenLive.report(
        about: Reported,
        by: PersonId,
        reports: Int,
        words: String? = null,
        hidden: Boolean = false,
    ) = ReportIs(about, writer(by), reports, words, hidden, view.actsAbout(about, by), busy = about in busy)

    /** Nobody stops or removes the reciter, nor does what was done already. */
    private fun LiveView.actsAbout(about: Reported, by: PersonId): List<ReportAct> = listOfNotNull(
        ReportAct.Keep,
        ReportAct.Delete.takeIf { about is Reported.AMessage },
        ReportAct.StopWriting.takeIf { by != reciter && by !in running?.stoppedWriting.orEmpty() },
        ReportAct.Remove.takeIf { by != reciter && by !in running?.removed.orEmpty() },
    )

    private fun judge(about: Reported, act: ReportAct) {
        val report = reports.firstOrNull { it.about == about && act in it.acts && !it.busy } ?: return
        if (!press.isAnother()) return
        if (act == ReportAct.Remove && removing != about) {
            removing = about
            return
        }
        removing = null
        busy = busy + about
        draw()
        page.launch {
            does(act, report)
            busy = busy - about
            draw()
            page.changed()
        }
    }

    /** Each ask of [act] after the other. What is so already goes on to the next; what did not come through ends it. */
    private suspend fun does(act: ReportAct, report: ReportIs) {
        for (ask in act.asks(report)) {
            when (val answer = lives.ask(live, ask)) {
                is Answer.Done -> if (ask is ChatAsk.StopWriting) {
                    done(ChatAct.StopWriting, report.by)
                } else if (ask is StageAsk.Remove) {
                    done(ChatAct.Remove, report.by)
                }
                is Answer.Failed -> return notDone(Problem.of(answer.cause))
                is Answer.Refused -> when (answer.why) {
                    Refusal.AlreadySo, Refusal.NoSuchPerson, Refusal.NoSuchMessage, Refusal.NothingThere -> Unit
                    // The live's own state says it: it is over, or they run it no more.
                    Refusal.LiveEnded, Refusal.Removed, Refusal.NotInTheLive, Refusal.NotAModerator -> return
                    else -> return notDone(Problem.of(Cause.Unexpected))
                }
            }
        }
    }

    private fun ReportAct.asks(report: ReportIs): List<Ask> {
        val clears = when (val about = report.about) {
            is Reported.AMessage -> ChatAsk.DeleteMessage(about.id)
            is Reported.APerson -> ChatAsk.Keep(about)
        }
        return when (this) {
            ReportAct.Keep -> listOf(ChatAsk.Keep(report.about))
            ReportAct.Delete -> listOf(clears)
            ReportAct.StopWriting -> listOf(ChatAsk.StopWriting(report.by.id), clears)
            ReportAct.Remove -> listOf(StageAsk.Remove(report.by.id), clears)
        }
    }

    /** As it is said where the same is done from the message itself (M6). */
    private fun done(act: ChatAct, by: Writer) = page.say(LiveSaid.InChat(ChatSaid.Done(act, by)))

    private fun notDone(problem: Problem) = page.say(LiveSaid.NotDone(Pressed.AboutAReport, problem))
}
