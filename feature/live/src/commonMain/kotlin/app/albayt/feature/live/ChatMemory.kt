package app.albayt.feature.live

import app.albayt.core.live.LiveId
import app.albayt.core.live.Mention
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId

/**
 * What people typed in the chat of a live and has not arrived, kept for as long as the app runs, so that whoever leaves
 * the page and comes back finds it (docs/specs/screens/live.md, "The chat").
 *
 * It is in the phone's memory and nowhere else: on no disk, in no copy of the phone, in no log and in no count. It is
 * forgotten when the live ends. It is kept by person, so that one who signs in after another is not shown their words.
 */
class ChatMemory {
    private val typed = HashMap<Pair<LiveId, PersonId>, Typed>()

    internal fun of(live: LiveId, person: PersonId): Typed = typed.getOrPut(live to person) { Typed() }

    internal fun forget(live: LiveId) {
        typed.keys.removeAll { it.first == live }
    }

    /**
     * The words in the field, with the message they answer and the names that were chosen into them; and what was
     * sent and has not arrived, in the order it was sent.
     */
    internal class Typed(
        var draft: String = "",
        var unsent: List<Unsent> = emptyList(),
        var replyTo: MessageId? = null,
        var picked: List<Picked> = emptyList(),
    )

    /** A name that was chosen from the list after «@»: whose it is, and as it stands in the words, «@» first. */
    internal data class Picked(val person: PersonId, val token: String) {
        override fun toString() = "Picked(${person.value})"
    }

    /** Its [id] is made when it is sent, so that a message that arrives twice is one message. */
    internal data class Unsent(
        val id: MessageId,
        val text: String,
        val at: Moment,
        val sending: Sending,
        val replyTo: MessageId? = null,
        val mentions: List<Mention> = emptyList(),
    ) {
        override fun toString() = "Unsent(${id.value}, $sending)"
    }
}
