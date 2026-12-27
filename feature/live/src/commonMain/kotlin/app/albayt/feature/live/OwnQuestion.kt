package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Subject
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.Job
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** An ayah a question is about: its place in the Quran and its surah's name, as the wheel held it at the press. */
data class AskedAbout(val ayah: Ayah, val surahName: String)

/** «سؤالك عن البقرة ١٥١» (L3e): the subjects, those already asked about this ayah, and the one that is [chosen]. */
data class AskSheet(
    val about: AskedAbout,
    val subjects: List<Subject>,
    val asked: Set<SubjectId> = emptySet(),
    val chosen: SubjectId? = null,
)

/**
 * This person's questions in a live (design v10 L3e, L3f; docs/specs/screens/live.md, "A question about an ayah"): an
 * ayah and one of the live's own subjects, with nothing typed. The service counts one for each person, ayah and
 * subject, and tells the reciter how many and never who.
 *
 * - **The ayah is the one the button named as it was pressed.** The sheet keeps it while the recitation goes on.
 * - **One that was asked is shown as asked,** and not offered again. The live says which they are, from whichever
 *   of the person's phones they came.
 * - **«تراجع» is offered for as long as the service takes it.** Its five seconds begin when the question arrives there;
 *   so the line is over five seconds after the press, however long the answer took.
 */
internal class OwnQuestion(
    private val live: LiveId,
    private val lives: Lives,
    private val page: Page,
    private val time: TimeSource,
) {
    /** What this needs of the page it is part of. */
    interface Page {
        fun launch(work: suspend () -> Unit): Job
        fun changed()
        fun say(said: LiveSaid)

        /** The line that offers «تراجع» goes with the question it speaks of. */
        fun theQuestionIsGone()

        /** The wheel is the recitation's again (L3f). */
        fun backToTheReciter()
        fun signIn()
    }

    /** What this person has asked in this live, as the live says it. */
    private var asked: Set<Pair<Ayah, SubjectId>> = emptySet()

    /** The last one sent and still to be taken back, and what was chosen for an ayah and did not get through. */
    private var last: Pair<Ayah, SubjectId>? = null
    private var kept: Pair<Ayah, SubjectId>? = null
    private var signedIn = false
    private var returning = false

    /** How long the rules take a question back for («تراجع», five seconds). */
    private var takesBackWithin = LiveNumbers().takeBackWithin

    var subjects: List<Subject> = emptyList()
        private set
    var sheet: AskSheet? = null
        private set

    /** The live as it now is for this person; with [returning] as it was last seen, by a phone that lost it. */
    fun seen(now: SeenLive, returning: Boolean) {
        // He answers them: his own second phone offers him none.
        subjects = if (now.view.me.isReciter) emptyList() else now.subjects
        signedIn = now.view.me.role.signedIn
        takesBackWithin = now.view.numbers.takeBackWithin
        this.returning = returning
        asked = now.view.me.asked.map { it.ayah to it.subject }.toSet()
        sheet = sheet?.let {
            val before = askedOf(it.about.ayah)
            it.copy(subjects = subjects, asked = before, chosen = it.chosen.takeIf { chosen -> chosen !in before })
        }
        page.changed()
    }

    /** The live is over for this phone. */
    fun gone() {
        subjects = emptyList()
        sheet = null
        last = null
        page.changed()
    }

    /** «اسأل عن الآية ١٥١». */
    fun open(about: AskedAbout) {
        if (returning || subjects.isEmpty()) return
        if (!signedIn) return page.signIn()
        val asked = askedOf(about.ayah)
        val chosen = kept?.takeIf { it.first == about.ayah }?.second?.takeIf { it !in asked }
        sheet = AskSheet(about, subjects, asked, chosen)
        page.changed()
    }

    fun choose(subject: SubjectId) {
        val now = sheet ?: return
        if (subject in now.asked || now.subjects.none { it.id == subject }) return
        sheet = now.copy(chosen = subject)
        page.changed()
    }

    fun close() {
        sheet = null
        page.changed()
    }

    /** «أرسل السؤال» "closes the sheet, returns the wheel to the reciter, and shows one line" (the brief, 7.4). */
    fun send() {
        val now = sheet ?: return
        val subject = now.subjects.firstOrNull { it.id == now.chosen } ?: return
        if (returning) return
        val question = now.about.ayah to subject.id
        sheet = null
        kept = question
        page.changed()
        page.backToTheReciter()
        val pressed = time.markNow()
        page.launch {
            when (val answer = lives.ask(live, PlaceAsk.AskAbout(question.first, question.second))) {
                is Answer.Done -> {
                    kept = null
                    last = question
                    val left = takesBackWithin - pressed.elapsedNow()
                    page.say(LiveSaid.QuestionSent(now.about, subject.name, left.coerceAtLeast(READ_AT_LEAST)))
                }
                is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.SendQuestion, Problem.of(answer.cause)))
                is Answer.Refused -> refused(answer.why)
            }
            page.changed()
        }
    }

    private fun refused(why: Refusal) = when (why) {
        // On another phone of theirs a moment ago, or by a request that arrived twice.
        Refusal.AlreadySo -> {
            kept = null
            page.say(LiveSaid.QuestionAskedBefore)
        }
        Refusal.NeedsAccount -> page.signIn()
        // The live's own state says it.
        Refusal.LiveEnded, Refusal.Removed -> Unit
        else -> page.say(LiveSaid.NotDone(Pressed.SendQuestion, Problem.of(Cause.Unexpected)))
    }

    /** «تراجع». */
    fun takeBack() {
        val question = last ?: return
        last = null
        page.theQuestionIsGone()
        page.launch {
            when (val answer = lives.ask(live, PlaceAsk.TakeBackQuestion(question.first, question.second))) {
                is Answer.Done -> Unit
                is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.TakeBackQuestion, Problem.of(answer.cause)))
                is Answer.Refused -> when (answer.why) {
                    Refusal.TooLate -> page.say(LiveSaid.QuestionStays)
                    // It is gone already, or the live is.
                    Refusal.NothingThere, Refusal.LiveEnded, Refusal.Removed -> Unit
                    else -> page.say(LiveSaid.NotDone(Pressed.TakeBackQuestion, Problem.of(Cause.Unexpected)))
                }
            }
            page.changed()
        }
    }

    private fun askedOf(ayah: Ayah): Set<SubjectId> = asked.filter { it.first == ayah }.map { it.second }.toSet()

    private companion object {
        /** An answer that took long still leaves the line up for long enough to be read. */
        val READ_AT_LEAST = 3.seconds
    }
}
