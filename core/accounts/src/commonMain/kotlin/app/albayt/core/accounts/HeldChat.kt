package app.albayt.core.accounts

import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.ReportedMessage
import app.albayt.core.live.SeenMessage
import app.albayt.core.live.crossing.messageFrom
import app.albayt.core.live.crossing.reportedMessageFrom
import app.albayt.core.live.named
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/** What an answer of the service says of a live's chat (docs/specs/live-chat-apart.md). */
internal sealed interface OfTheChat {
    /** The service is older than the app: the whole chat stands in the live's cut, as it always did. */
    data object InTheCut : OfTheChat

    /** Nothing: a press asks nothing of the chat, and what the phone holds of it stands. */
    data object NotSaid : OfTheChat

    /** What came since the phone last read ([whole]: all of it), as far as [upTo]: null for one that is not inside. */
    class Part(
        val upTo: Long?,
        val whole: Boolean,
        val lines: List<Line>,
        val gone: List<MessageId>,
        val reported: List<ReportedMessage>?,
    ) : OfTheChat

    /** A message, and its place among the others: the database's moment of its writing. */
    class Line(val message: SeenMessage, val order: Long)
}

/**
 * The chat of a live as this phone holds it, brought up to date by what the service sends of it: what is new or
 * changed, and what is to be shown no more. It is complete as far as [upTo]. So a part that was read less far has
 * nothing in it that is not here, however late it arrives, and is passed over; and every other is taken whole.
 *
 * [blocked] is the account's list: a message on its way while somebody was blocked is not shown either.
 */
internal class HeldChat(private val blocked: () -> Set<PersonId>) {
    private val lines = HashMap<MessageId, OfTheChat.Line>()

    /** How far this phone has read, as the service said it, or null when it holds nothing of the chat. */
    var upTo: Long? = null
        private set
    private var reported: List<ReportedMessage>? = null

    fun take(part: OfTheChat.Part) {
        val held = upTo
        if (part.upTo != null && held != null && part.upTo < held) return
        if (part.whole) lines.clear()
        part.lines.forEach { lines[it.message.id] = it }
        part.gone.forEach(lines::remove)
        upTo = part.upTo
        reported = part.reported
    }

    private fun messages(): List<SeenMessage> {
        val kept = blocked()
        return lines.values
            .filter { it.message.by !in kept }
            .sortedWith(compareBy<OfTheChat.Line> { it.order }.thenBy { it.message.id.value })
            .takeLast(MOST_SHOWN)
            .map { it.message }
    }

    /** [view] with the chat as it is held. */
    fun into(view: LiveView): LiveView = view.copy(
        messages = messages(),
        running = view.running?.copy(reportedMessages = reported.orEmpty()),
    )

    private companion object {
        /** As many as the service sends to one that comes in. */
        const val MOST_SHOWN = 400
    }
}

/** The faces a phone needs for [view], of those it was sent and those it had. */
internal fun <T> facesFor(view: LiveView, had: Map<PersonId, T>, sent: Map<PersonId, T>): Map<PersonId, T> {
    val named = view.named
    return had.filterKeys { it in named } + sent
}

/** What [given] says of the chat; null when it says something that is none. */
@Suppress("ReturnCount") // each thing a part must have, or the answer is not one
internal fun ofTheChat(given: JsonObject): OfTheChat? {
    val said = given["chat"] ?: return OfTheChat.InTheCut
    if (said is JsonNull) return OfTheChat.NotSaid
    val part = said as? JsonObject ?: return null
    val lines = (part["messages"] as? JsonArray)?.map { each ->
        val line = each as? JsonObject ?: return null
        OfTheChat.Line(messageFrom(line.asTree()) ?: return null, line.long("order") ?: return null)
    } ?: return null
    val gone = (part["gone"] as? JsonArray)?.map { MessageId((it as? JsonPrimitive)?.contentOrNull ?: return null) }
    val reported = (part["reported"] as? JsonArray)?.map { each ->
        (each as? JsonObject)?.let { reportedMessageFrom(it.asTree()) } ?: return null
    }
    val whole = (part["whole"] as? JsonPrimitive)?.booleanOrNull
    return if (gone == null || whole == null) null else OfTheChat.Part(part.long("upTo"), whole, lines, gone, reported)
}
