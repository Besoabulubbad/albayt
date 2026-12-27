package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The pass into a room's sound, on Firebase (docs/specs/realtime.md, "The pass into the voice"; ADR 0054, ADR 0059):
 * the seam's [VoiceDoor] over the function `voicePass`, asked as the account and the house are.
 *
 * - **The service decides, every time.** Who is given a pass is the function's to judge, with the shared rules
 *   (`voiceRefusal` for a live, "enter the room" for a request to recite); a refusal is its own word, passed on.
 * - **A pass is this phone's, for one room and ten minutes.** Its word is handed to whoever plays and is written
 *   nowhere: not on the phone, not in a log. It goes when the room is left ([handBack]), when who is signed in
 *   changes, and when the service's rules would no longer give it ([takenBack]).
 * - **The last asking is the one that counts.** An answer that arrives after the room was left, after another room
 *   was asked for, or for a person who is signed in no more, changes nothing that is shown.
 * - **A phone nobody is signed in on asks nobody** (ADR 0057), and is answered that it needs an account.
 *
 * [me] is who is signed in, or null; [ask] is one request to `voicePass` as that person; [ended] is told when the
 * service no longer knows them; [phone] is this phone as the live knows it.
 */
internal class VoiceDoorOnFirebase(
    private val me: () -> Account?,
    private val ask: suspend (JsonObject) -> Asked,
    private val ended: suspend () -> Unit,
    private val phone: DeviceId,
) : VoiceDoor {

    private val shown = MutableStateFlow<PassState>(PassState.None)
    override val state: StateFlow<PassState> = shown

    /** Grows with each asking, and with each thing that makes an earlier one's answer nobody's. */
    private var asking = 0
    private var whose: PersonId? = null

    /** Who is signed in changed: one person's pass is not the next one's. */
    fun follow(account: Account?) {
        if (account?.id == whose) return
        whose = account?.id
        handBack()
    }

    /** The pass goes when the rules would no longer give it for its room, as [stillGiven] says. */
    fun takenBack(stillGiven: (VoiceRoom) -> Boolean) {
        val room = (shown.value as? PassState.Given)?.pass?.room ?: return
        if (!stillGiven(room)) handBack()
    }

    override fun handBack() {
        asking += 1
        shown.value = PassState.None
    }

    override suspend fun ask(room: VoiceRoom): Answer<VoicePass, PassRefusal> {
        if (me() == null) return Answer.Refused(needsAccount(room)).also { shown.value = shownAs(room, it) }
        asking += 1
        val mine = asking
        shown.value = PassState.Asking(room)
        val answer = when (val asked = ask(asAsked(room))) {
            is Asked.Done -> passOf(room, asked.given)?.let { Answer.Done(it) } ?: Answer.Failed(Cause.Unexpected)
            is Asked.Refused -> refusal(room, asked.why)?.let { Answer.Refused(it) } ?: Answer.Failed(Cause.Unexpected)
            is Asked.Unknown -> Answer.Refused(needsAccount(room)).also { ended() }
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
        shown.update { if (asking == mine) shownAs(room, answer) else it }
        return answer
    }

    private fun shownAs(room: VoiceRoom, answer: Answer<VoicePass, PassRefusal>): PassState = when (answer) {
        is Answer.Done -> PassState.Given(answer.value)
        is Answer.Refused -> PassState.Refused(room, answer.why)
        is Answer.Failed -> PassState.Failed(room, answer.cause)
    }

    private fun asAsked(room: VoiceRoom): JsonObject = buildJsonObject {
        when (room) {
            is VoiceRoom.OfLive -> {
                put("ask", "live")
                put("live", room.live.value)
                put("phone", phone.value)
            }
            is VoiceRoom.OfRequest -> {
                put("ask", "request")
                put("person", room.person.value)
            }
        }
    }

    /** The pass in the function's answer, or null for an answer that is not one: nothing is guessed from it. */
    private fun passOf(room: VoiceRoom, given: JsonObject): VoicePass? {
        val word = given.word("pass")?.takeIf { it.isNotEmpty() }
        val until = given.long("until")
        return if (word == null || until == null) null else VoicePass(room, word, Moment(until))
    }

    /** The rules' own word as the seam's refusal, of the live or of the request. Null for a word they do not have. */
    private fun refusal(room: VoiceRoom, word: String): PassRefusal? = when (room) {
        is VoiceRoom.OfLive -> Refusal.entries.firstOrNull { it.name == word }?.let { PassRefusal.OfLive(it) }
        is VoiceRoom.OfRequest ->
            RequestRefusal.entries.firstOrNull { it.name == word }?.let { PassRefusal.OfRequest(it) }
    }

    private fun needsAccount(room: VoiceRoom): PassRefusal = when (room) {
        is VoiceRoom.OfLive -> PassRefusal.OfLive(Refusal.NeedsAccount)
        is VoiceRoom.OfRequest -> PassRefusal.OfRequest(RequestRefusal.NeedsAccount)
    }
}
