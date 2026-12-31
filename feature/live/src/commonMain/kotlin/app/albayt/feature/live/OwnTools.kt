package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.LiveVerses
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.Job
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * What a moderator does in a live from the listener's page (design v10 M1, M2, M2b, M3, M5, M7, M8;
 * docs/specs/screens/live.md, "The moderator's tools"): the place moved by hand, the nudge and the stage; and with
 * parts of their own the ayah that is gone to by its name ([OwnGoTo]), the reports ([OwnReports]), and the end of a
 * live whose reciter is away ([OwnEnd]). Whether they may is the live's to say
 * ([app.albayt.core.live.Self.moderates]): for anybody else there are no tools.
 *
 * - **The place goes by one ayah for each press,** counted from where the last press left it, so that quick presses
 *   are each an ayah; only the last of them is told to the live, as the reciter's own presses are ([GoingTo]).
 * - **A nudge is at the ayah that is recited as they press,** or at the word they marked, of whichever ayah the wheel
 *   holds: a mistake is often heard as the recitation has gone on already. A mark holds the wheel on its ayah as a
 *   touch does, and goes with the nudge, and as the wheel leaves that ayah ([wheelIsAt]).
 * - **One nudge in ten seconds.** A press before that is answered here, in a line, and not sent: a button that is off
 *   would not say why.
 * - **«تراجع» is offered for as long as the service takes it,** counted from the press.
 */
@Suppress("TooManyFunctions") // one small step for each thing a moderator does
internal class OwnTools(
    private val live: LiveId,
    private val lives: Lives,
    verses: LiveVerses,
    ayahs: AyahByName,
    private val page: Page,
    private val time: TimeSource,
) {
    /** What this needs of the page it is part of. */
    interface Page {
        /** The place of the ayah that is recited, in the Mushaf's order, where it is on hand. */
        val reciterAt: Int?

        /** The ayah in the wheel's band: the recited one, or the one they rolled it to. */
        val inTheBand: Ayah?

        /** The ayah at [place] in the Mushaf's order, where it is on hand. */
        fun verse(place: Int): LiveVerse?
        fun launch(work: suspend () -> Unit): Job
        fun changed()
        fun say(said: LiveSaid)

        /** The line that offers «تراجع» goes with the nudge it speaks of. */
        fun theNudgeIsGone()

        /** The wheel is the recitation's again: it goes where they move it. */
        fun backToTheReciter()

        /** The wheel stays on the ayah it holds, for as long as after any touch. */
        fun holdTheWheel()
    }

    private var last: SeenLive? = null
    private var returning = false
    private var requests: List<JoinRequest> = emptyList()
    private var marked: MarkedWord? = null
    private var stage = false
    private var about: AboutPerson? = null
    private var busy = false
    private val press = OnePress(time)

    /** The parts that have a sheet of their own. */
    private val parts = Parts()
    private val goTo = OwnGoTo(verses, ayahs, parts)
    private val reports = OwnReports(live, lives, parts, time)
    private val end = OwnEnd(live, lives, parts)

    /** Where the presses have taken the place, until the live is there. */
    private var goal: Int? = null
    private val going = GoingTo(live, lives, { page.launch(it) }, page::changed) { problem ->
        goal = null
        val why = problem ?: Problem.of(Cause.Unexpected)
        if (!goTo.failed(why)) page.say(LiveSaid.NotDone(Pressed.MovePlace, why))
    }

    /** When the last nudge that the live took was pressed. */
    private var nudgedAt: TimeMark? = null
    private val numbers: LiveNumbers get() = last?.view?.numbers ?: LiveNumbers()

    private val reciting: Boolean get() = last?.view?.phase == Phase.Reciting && !returning

    /** What they have now, or null for whoever does not run the live. */
    val tools: ToolsAre?
        get() {
            val view = last?.view ?: return null
            val at = goal ?: page.reciterAt
            return ToolsAre(
                requests = requests,
                seats = view.numbers.stageSeats,
                place = at?.let(page::verse),
                goesBack = reciting && at != null && page.verse(at - 1) != null,
                goesOn = reciting && at != null && page.verse(at + 1) != null,
                nudges = reciting && view.place != null,
                marked = marked,
                goTo = goTo.sheet,
                stage = stage,
                about = about,
                busy = busy,
                reports = reports.reports,
                reportsSheet = reports.sheet,
                away = end.away,
            )
        }

    /** The live as it now is for this person; with [returning] as it was last seen, by a phone that lost it. */
    fun seen(now: SeenLive, returning: Boolean) {
        // The reciter runs his live from his own page: another phone of his is a listener's.
        if (!now.view.me.moderates || now.view.me.isReciter) return gone()
        last = now
        this.returning = returning
        requests = now.view.asking(now.faces, Duration.ZERO)
        going.isAt(now.view.place)
        if (going.ayah == null) {
            goal = null
            goTo.arrived()
        }
        if (now.view.phase != Phase.Reciting) {
            going.over()
            goal = null
            // In a break the place is held.
            goTo.close()
        }
        reports.seen(now)
        end.seen(now)
        if (now.view.phase != Phase.Reciting) marked = null
        if (now.view.stage.none { it.person == about?.person }) about = null
        page.changed()
    }

    /** Whether a word is marked: the wheel stays on its ayah then, also where the recitation comes to it. */
    val marks: Boolean get() = marked != null

    /** The wheel holds [ayah] now: a mark of another goes. */
    fun wheelIsAt(ayah: Ayah?) {
        if (marked?.ayah != ayah) marked = null
    }

    /** The live is over for this phone, or its person runs it no more. */
    fun gone() {
        if (last == null) return
        last = null
        going.over()
        goal = null
        requests = emptyList()
        marked = null
        stage = false
        about = null
        goTo.close()
        reports.gone()
        end.gone()
        page.theNudgeIsGone()
        page.changed()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing a moderator does: the list is the point
    fun does(intent: ToolIntent) {
        if (last == null) return
        when (intent) {
            ToolIntent.Back -> moves(-1)
            ToolIntent.On -> moves(1)
            is ToolIntent.Mark -> mark(intent.word)
            ToolIntent.LetGo -> marked = null
            ToolIntent.Nudge -> nudge()
            ToolIntent.TakeBackNudge -> takeBackNudge()
            ToolIntent.OpenStage -> stage = true
            ToolIntent.CloseStage -> {
                stage = false
                about = null
            }
            // Somebody who took their hand back, or was answered by another, has no request left: nothing is said.
            is ToolIntent.Accept -> ask(StageAsk.Accept(intent.person), soAlready = Refusal.NoSuchRequest)
            is ToolIntent.Decline -> ask(StageAsk.Decline(intent.person), soAlready = Refusal.NoSuchRequest)
            is ToolIntent.OpenPerson -> about = AboutPerson(intent.person)
            ToolIntent.ClosePerson -> about = null
            // One who left the stage meanwhile is muted and down already, and one who left the live is out of it.
            is ToolIntent.Mute -> ask(StageAsk.Mute(intent.person), soAlready = Refusal.NoSuchPerson)
            is ToolIntent.TakeDown -> ask(StageAsk.TakeDown(intent.person), soAlready = Refusal.NoSuchPerson)
            ToolIntent.AskRemove -> about = about?.copy(removing = true)
            is ToolIntent.Remove -> ask(StageAsk.Remove(intent.person), soAlready = Refusal.NoSuchPerson)
            is GoToIntent -> if (reciting || !intent.needsTheRecitation) goTo.does(intent)
            is ReportsIntent -> reports.does(intent)
            is EndIntent -> end.does(intent)
        }
        page.changed()
    }

    // The place.

    private fun moves(by: Int) {
        val from = goal ?: page.reciterAt ?: return
        val to = page.verse(from + by) ?: return
        if (reciting) movesTo(to)
    }

    private fun movesTo(verse: LiveVerse) {
        marked = null
        goal = verse.place
        page.backToTheReciter()
        // Where the Mac hears the reciter, a person's word is told whatever ayah it comes to in this very second.
        going.to(verse.address, last?.view?.place, followed = last?.head != PlaceHead.ByHand)
    }

    /** What can be asked for only while the live is recited: a break holds the place, and so does a lost connection. */
    private val GoToIntent.needsTheRecitation: Boolean get() = this == GoToIntent.Open || this is GoToIntent.Go

    /** What the parts need of these tools and of the page. */
    private inner class Parts : OwnGoTo.Tools, OwnReports.Page, OwnEnd.Page {
        override val place: Ayah? get() = last?.view?.place
        override fun launch(work: suspend () -> Unit): Job = page.launch(work)
        override fun changed() = page.changed()
        override fun say(said: LiveSaid) = page.say(said)
        override fun movesTo(verse: LiveVerse) = this@OwnTools.movesTo(verse)
    }

    // The nudge.

    private fun mark(word: MarkedWord) {
        if (!reciting || word.ayah != page.inTheBand) return
        marked = word.takeIf { it != marked }
        page.holdTheWheel()
    }

    private fun nudge() {
        val ayah = (marked?.ayah ?: last?.view?.place)?.takeIf { reciting } ?: return
        val before = nudgedAt
        if (before != null && before.elapsedNow() < numbers.nudgeEvery) return page.say(LiveSaid.NudgeTooSoon)
        val word = marked?.word
        val pressed = time.markNow()
        nudgedAt = pressed
        marked = null
        page.launch {
            val answer = lives.ask(live, PlaceAsk.Nudge(ayah, word))
            if (answer !is Answer.Done) nudgedAt = before
            when (answer) {
                is Answer.Done -> {
                    val left = numbers.takeBackWithin - pressed.elapsedNow()
                    page.say(LiveSaid.Nudged(ayah, word, left.coerceAtLeast(READ_AT_LEAST)))
                }
                is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.Nudge, Problem.of(answer.cause)))
                is Answer.Refused -> when (answer.why) {
                    // From another phone of theirs, a moment ago.
                    Refusal.TooSoon -> page.say(LiveSaid.NudgeTooSoon)
                    else -> refused(answer.why, Pressed.Nudge)
                }
            }
            page.changed()
        }
    }

    /** «تراجع». */
    private fun takeBackNudge() {
        page.theNudgeIsGone()
        page.launch {
            when (val answer = lives.ask(live, PlaceAsk.TakeBackNudge)) {
                is Answer.Done -> Unit
                is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.TakeBackNudge, Problem.of(answer.cause)))
                is Answer.Refused -> when (answer.why) {
                    Refusal.TooLate -> page.say(LiveSaid.NudgeStays)
                    Refusal.NothingThere -> Unit
                    else -> refused(answer.why, Pressed.TakeBackNudge)
                }
            }
            page.changed()
        }
    }

    // The stage.

    private fun ask(ask: Ask, soAlready: Refusal) {
        if (busy || !press.isAnother()) return
        busy = true
        page.launch {
            val answer = lives.ask(live, ask)
            busy = false
            when (answer) {
                is Answer.Done -> about = null
                is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.OnTheStage, Problem.of(answer.cause)))
                is Answer.Refused ->
                    if (answer.why == soAlready || answer.why == Refusal.AlreadySo) {
                        about = null
                    } else {
                        refused(answer.why, Pressed.OnTheStage)
                    }
            }
            page.changed()
        }
    }

    /** What the live's own state says by itself is not said again: it moved on, or their role did. */
    private fun refused(why: Refusal, pressed: Pressed) = when (why) {
        Refusal.NotDuringBreak, Refusal.NotDuringRecitation, Refusal.PlaceHeldInBreak, Refusal.NotAModerator,
        Refusal.LiveEnded, Refusal.Removed, Refusal.NotInTheLive, Refusal.StageFull,
        -> Unit
        else -> page.say(LiveSaid.NotDone(pressed, Problem.of(Cause.Unexpected)))
    }

    private companion object {
        /** An answer that took long still leaves the line up for long enough to be read. */
        val READ_AT_LEAST = 3.seconds
    }
}
