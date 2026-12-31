package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A subject a question is asked under. The owner's data (O7). */
data class Subject(val id: SubjectId, val name: String, val about: String? = null)

/**
 * A live as this phone is sent it: the rules' own cut for this person ([view]), with the faces of the people it
 * names and the subjects of its questions. A person the view names and [faces] does not hold is one whose account
 * is gone. Whoever a notice named to this phone ([app.albayt.core.live.names]) keeps their face for as long as the
 * phone is in the live: one answer brings it, and the page may read the notice after the next.
 *
 * [voices] is what each person on the stage is called in the live's voice room, so that a page can show whose voice
 * is heard ([Voice.levels]). It is empty where the service does not say (one older than the app): a page then knows
 * only what the rules say, that while the live is recited nobody but the reciter is heard.
 *
 * [head] is what the wheel's head says of the view's place. Where the Mac hears the reciter, the place is the ayah it
 * heard, by the live's rules (`placeSeen`), and moves without a word of the service; otherwise a person put it.
 */
data class SeenLive(
    val view: LiveView,
    val faces: Map<PersonId, Face>,
    val subjects: List<Subject>,
    val voices: Map<PersonId, VoiceName> = emptyMap(),
    val head: PlaceHead = PlaceHead.ByHand,
)

/** How this phone is in a live. */
sealed interface LiveLink {
    /** In none. */
    data object Out : LiveLink

    /** «جارٍ الدخول». */
    data class Joining(val live: LiveId) : LiveLink

    /**
     * Following the live, as it changes. It stays so when the live ends or this person is removed, so that a
     * screen can say so; [SeenLive.view] tells which.
     */
    data class In(val seen: SeenLive) : LiveLink

    /** «انقطع الاتصال ، نعيد المحاولة.» The live is shown as it was last seen. */
    data class Returning(val seen: SeenLive) : LiveLink

    /** «تعذّر الاتصال»: the phone stopped trying. Entering again is the way back. */
    data class Lost(val live: LiveId, val cause: Cause) : LiveLink
}

/**
 * A live, from one phone: entering it to listen, every request the rules know, and the live as it changes.
 *
 * A phone follows one live at a time: entering another leaves the first. Listening from the card and being inside
 * are one connection with two ways, so going from one to the other is an [Ask] like any other and the sound has no
 * gap.
 */
interface Lives {
    val state: StateFlow<LiveLink>

    /**
     * What this person is told as it happens (a hand accepted, a message hidden, the reciter away): the moments,
     * where [state] is what they add up to. A notice missed while the phone was away is not sent again; [state]
     * is always whole.
     */
    val told: Flow<Notice>

    /**
     * Asks [ask] of [live], as the person signed in on this phone, or as a visitor. Every request of the rules
     * goes this way, entering and leaving too, and the rules' refusal comes back as it is.
     *
     * Leaving always ends the following, whatever the rules answer (a live that ended cannot be left, and is).
     */
    suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal>
}
