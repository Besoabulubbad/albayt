package app.albayt.feature.live

import app.albayt.core.common.Problem
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import kotlinx.coroutines.Job

/**
 * The place as the reciter moves it, one press for each ayah: the ayah he pressed is lit at once ([ayah]) and the live
 * is told of it. While it is on its way he may press another: only the last one counts, and only it is told next. Once
 * the live says where it is, that is what is shown; and a press that did not come through goes, and is said ([failed]).
 */
internal class GoingTo(
    private val live: LiveId,
    private val lives: Lives,
    private val launch: (suspend () -> Unit) -> Job,
    private val changed: () -> Unit,
    private val failed: (Problem?) -> Unit,
) {
    private class Press(val to: Ayah, var from: Ayah?, val followed: Boolean) {
        var answered = false
    }

    private var press: Press? = null
    private var telling: Job? = null

    /** Where he says he is, until the live says it. */
    val ayah: Ayah? get() = press?.to

    /**
     * He is at [ayah], and the live says [from]. With [followed] the Mac hears him and moves the place: the ayah the
     * live says already is asked for all the same, since the Mac may have gone on in this very second. His press is
     * then told to the live whatever ayah the live comes to meanwhile.
     */
    fun to(ayah: Ayah, from: Ayah?, followed: Boolean = false) {
        val saysIt = press == null && ayah == from
        if (press?.to == ayah || saysIt && !followed) return
        press = Press(ayah, from, followed)
        changed()
        if (telling?.isActive != true) telling = launch(::tell)
    }

    /** The live says that it is at [place]. */
    fun isAt(place: Ayah?) {
        val now = press ?: return
        val there = place == now.to && (now.answered || !now.followed)
        if (there || now.answered && place != now.from) press = null else if (!now.answered) now.from = place
    }

    fun over() {
        telling?.cancel()
        press = null
    }

    private suspend fun tell() {
        while (true) {
            val now = press?.takeIf { !it.answered } ?: return
            val answer = lives.ask(live, PlaceAsk.MovePlace(now.to))
            now.answered = true
            val done = answer is Answer.Done || answer is Answer.Refused && answer.why == Refusal.AlreadySo
            if (!done && press === now) {
                press = null
                failed((answer as? Answer.Failed)?.let { Problem.of(it.cause) })
            }
            changed()
        }
    }
}
