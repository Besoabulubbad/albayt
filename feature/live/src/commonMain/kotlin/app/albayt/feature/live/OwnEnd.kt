package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveId
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.Job

/**
 * «أنهِ البث» with whoever runs the live, while its reciter is away (design v10 M8; docs/specs/screens/live.md, "The
 * reciter is away"). It ends for everyone and cannot be undone, so it is asked once more. The rules give it to them
 * only while he is away: it goes as he returns, with the question that was open, and nothing is said but that he is
 * back.
 */
internal class OwnEnd(private val live: LiveId, private val lives: Lives, private val page: Page) {

    /** What this needs of the page it is part of. */
    interface Page {
        fun launch(work: suspend () -> Unit): Job
        fun changed()
        fun say(said: LiveSaid)
    }

    /** What they hold now; null while the reciter is here. */
    var away: AwayIs? = null
        private set

    fun seen(now: SeenLive) {
        away = if (now.view.phase == Phase.ReciterAway) away ?: AwayIs() else null
    }

    fun gone() {
        away = null
    }

    fun does(intent: EndIntent) {
        val now = away ?: return
        when (intent) {
            EndIntent.Ask -> away = now.copy(ending = true)
            EndIntent.DoNot -> away = now.copy(ending = false)
            EndIntent.End -> if (now.ending && !now.busy) end(now)
        }
    }

    private fun end(now: AwayIs) {
        away = now.copy(busy = true)
        page.launch {
            when (val answer = lives.ask(live, StateAsk.End())) {
                // The page says that it is over, once the live does: until then nothing takes another press.
                is Answer.Done -> Unit
                is Answer.Failed -> notDone(Problem.of(answer.cause))
                is Answer.Refused -> when (answer.why) {
                    // He is back, somebody else ended it, or they run it no more: the live's own state says which.
                    Refusal.ReciterIsHere, Refusal.LiveEnded, Refusal.Removed, Refusal.NotInTheLive,
                    Refusal.NotAModerator,
                    -> away = away?.let { AwayIs() }
                    else -> notDone(Problem.of(Cause.Unexpected))
                }
            }
            page.changed()
        }
    }

    /** The question stays, to be answered once more. */
    private fun notDone(problem: Problem) {
        away = away?.copy(busy = false)
        page.say(LiveSaid.NotDone(Pressed.EndTheLive, problem))
    }
}
