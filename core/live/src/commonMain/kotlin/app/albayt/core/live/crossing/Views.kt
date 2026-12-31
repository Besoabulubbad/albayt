package app.albayt.core.live.crossing

import app.albayt.core.live.Asked
import app.albayt.core.live.Ayah
import app.albayt.core.live.DeviceId
import app.albayt.core.live.EndReason
import app.albayt.core.live.Hand
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Reaction
import app.albayt.core.live.ReportedMessage
import app.albayt.core.live.Role
import app.albayt.core.live.Running
import app.albayt.core.live.Seat
import app.albayt.core.live.SeenMessage
import app.albayt.core.live.Self
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way

/**
 * One phone's cut of a live as it leaves the service. It has a field for each of the cut's and for nothing else, so
 * what the cut cannot say does not cross. The rules' numbers are not sent: both sides are built from the same rules.
 */
fun LiveView.asTree(): Tree = mapOf(
    "id" to id.value,
    "title" to title,
    "portion" to portion.asTree(),
    "reciter" to reciter.value,
    "phase" to phase.name,
    "number" to revision,
    "asOf" to asOf.ms,
    "at" to at?.ms,
    "beganAt" to beganAt?.ms,
    "endedAt" to endedAt?.ms,
    "endReason" to endReason?.name,
    "listeners" to listeners,
    "stage" to stage.map { it.asTree() },
    "chatOpen" to chatOpen,
    "messages" to messages.map { it.asTree() },
    "place" to place?.asTree(),
    "placeCount" to placeCount,
    "shown" to shown.map { it.asTree() },
    "subjects" to subjects.map { it.value },
    "me" to me.asTree(),
    "running" to running?.asTree(),
    "moderators" to moderators.map { it.value },
    "reactions" to reactions,
    "replies" to replies,
)

/** A cut as it arrived, or null when anything of it is not what it must be. */
fun liveViewFrom(said: Tree): LiveView? = readOrNull {
    LiveView(
        id = LiveId(said.id("id")),
        title = said.text("title"),
        portion = said.portion("portion"),
        reciter = said.person("reciter"),
        phase = said.oneOf<Phase>("phase"),
        revision = said.long("number"),
        asOf = said.moment("asOf"),
        at = said.maybe("at") { moment(it) },
        beganAt = said.maybe("beganAt") { moment(it) },
        endedAt = said.maybe("endedAt") { moment(it) },
        endReason = said.maybe("endReason") { oneOf<EndReason>(it) },
        listeners = said.whole("listeners"),
        stage = said.trees("stage").map { it.seat() },
        chatOpen = said.yes("chatOpen"),
        messages = said.trees("messages").map { it.message() },
        place = said.maybe("place") { ayah(it) },
        placeCount = said.maybe("placeCount") { whole(it) } ?: 0,
        shown = said.ayat("shown").toSet(),
        subjects = said.texts("subjects").map(::SubjectId).toSet(),
        numbers = LiveNumbers(),
        me = said.tree("me").self(),
        running = said.maybe("running") { tree(it).running() },
        // A service older than the app does not say it.
        moderators = said.maybe("moderators") { texts(it).map(::PersonId).toSet() }.orEmpty(),
        reactions = said.maybe("reactions") { yes(it) } ?: false,
        replies = said.maybe("replies") { yes(it) } ?: false,
    )
}

internal fun Seat.asTree(): Tree = mapOf("person" to person.value, "phone" to device.value, "micOpen" to micOpen)

internal fun Tree.seat(): Seat = Seat(person("person"), DeviceId(id("phone")), yes("micOpen"))

internal fun Hand.asTree(): Tree = mapOf("person" to person.value, "phone" to device.value, "at" to at.ms)

internal fun Tree.hand(): Hand = Hand(person("person"), DeviceId(id("phone")), moment("at"))

/** A list of ayat: each is read as an ayah is, by the one field a map of it would have. */
internal fun Tree.ayat(field: String): List<Ayah> = trees(field).map { mapOf(field to it).ayah(field) }

private fun SeenMessage.asTree(): Tree = mapOf(
    "message" to id.value,
    "by" to by.value,
    "text" to text,
    "at" to at.ms,
    "reportedByMe" to reportedByMe,
    "likes" to likes,
    "mine" to mine?.name,
    "dislikes" to dislikes,
    "replyTo" to replyTo?.value,
    "mentions" to mentions.map { it.asTree() },
)

/** A message of a live's chat as it arrived apart from the live, or null when it is none. */
fun messageFrom(said: Tree): SeenMessage? = readOrNull { said.message() }

/** The same of a reported one, for those who run the live. */
fun reportedMessageFrom(said: Tree): ReportedMessage? = readOrNull { said.reportedMessage() }

// A service from before «أعجبني» says nothing of it: nobody did, then.
private fun Tree.message() = SeenMessage(
    id = MessageId(id("message")),
    by = person("by"),
    text = text("text"),
    at = moment("at"),
    reportedByMe = yes("reportedByMe"),
    likes = maybe("likes") { whole(it) } ?: 0,
    mine = maybe("mine") { oneOf<Reaction>(it) },
    dislikes = maybe("dislikes") { whole(it) },
    replyTo = maybe("replyTo") { MessageId(id(it)) },
    mentions = mentions(),
)

private fun Self.asTree(): Tree = mapOf(
    "person" to person.value,
    "role" to role.name,
    "way" to way?.name,
    "returning" to returning,
    "isReciter" to isReciter,
    "moderates" to moderates,
    "seat" to seat?.asTree(),
    "seatIsHere" to seatIsHere,
    "handUp" to handUp,
    "stoppedWriting" to stoppedWriting,
    "removed" to removed,
    "asked" to asked.map { mapOf("ayah" to it.ayah.asTree(), "subject" to it.subject.value) },
    "chosen" to chosen?.asTree(),
)

private fun Tree.self() = Self(
    person = person("person"),
    role = oneOf<Role>("role"),
    way = maybe("way") { oneOf<Way>(it) },
    returning = yes("returning"),
    isReciter = yes("isReciter"),
    moderates = yes("moderates"),
    seat = maybe("seat") { tree(it).seat() },
    seatIsHere = yes("seatIsHere"),
    handUp = yes("handUp"),
    stoppedWriting = yes("stoppedWriting"),
    removed = yes("removed"),
    asked = trees("asked").map { Asked(it.ayah("ayah"), SubjectId(it.id("subject"))) }.toSet(),
    chosen = maybe("chosen") { ayah(it) },
)

private fun Tree.reportedMessage() = ReportedMessage(
    MessageId(id("message")),
    person("by"),
    text("text"),
    moment("at"),
    whole("reports"),
    yes("hidden"),
)

private fun Running.asTree(): Tree = mapOf(
    "hands" to hands.map { it.asTree() },
    "questions" to questions.flatMap { (ayah, bySubject) ->
        bySubject.map { (subject, count) ->
            mapOf("ayah" to ayah.asTree(), "subject" to subject.value, "count" to count)
        }
    },
    "reportedMessages" to reportedMessages.map {
        mapOf(
            "message" to it.id.value,
            "by" to it.by.value,
            "text" to it.text,
            "at" to it.at.ms,
            "reports" to it.reports,
            "hidden" to it.hidden,
        )
    },
    "reportedPeople" to reportedPeople.map { mapOf("person" to it.key.value, "reports" to it.value) },
    "stoppedWriting" to stoppedWriting.map { it.value },
    "removed" to removed.map { it.value },
)

private fun Tree.running() = Running(
    hands = trees("hands").map { it.hand() },
    questions = trees("questions").groupBy { it.ayah("ayah") }.mapValues { (_, asked) ->
        asked.associate { SubjectId(it.id("subject")) to it.whole("count") }
    },
    reportedMessages = trees("reportedMessages").map { it.reportedMessage() },
    reportedPeople = trees("reportedPeople").associate { it.person("person") to it.whole("reports") },
    stoppedWriting = texts("stoppedWriting").map(::PersonId).toSet(),
    removed = texts("removed").map(::PersonId).toSet(),
)
