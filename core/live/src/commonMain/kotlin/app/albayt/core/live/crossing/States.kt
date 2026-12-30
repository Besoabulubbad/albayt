package app.albayt.core.live.crossing

import app.albayt.core.live.Chat
import app.albayt.core.live.DeviceId
import app.albayt.core.live.EndReason
import app.albayt.core.live.Link
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.Message
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.Nudge
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Present
import app.albayt.core.live.Question
import app.albayt.core.live.Role
import app.albayt.core.live.SetPlace
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way

/**
 * A live whole, as the service keeps it while it runs (docs/specs/realtime.md, "A live, on Firebase"). It never
 * goes to a phone: what a phone is sent is its cut ([LiveView.asTree]). The rules' numbers are not kept with it.
 */
fun LiveState.asTree(): Tree = plan.asTree() + mapOf(
    "id" to id.value,
    "at" to at?.ms,
    "reciter" to reciter.value,
    "reciterHolds" to reciterHolds,
    "subjects" to subjects.map { it.value },
    "phase" to phase.name,
    "asOf" to asOf.ms,
    "number" to revision,
    "openedAt" to openedAt.ms,
    "beganAt" to beganAt?.ms,
    "endedAt" to endedAt?.ms,
    "endReason" to endReason?.name,
    "people" to people.entries.associate { (id, present) -> id.value to present.asTree() },
    "stage" to stage.map { it.asTree() },
    "hands" to hands.map { it.asTree() },
    "removed" to removed.map { it.value },
    "chat" to chat.asTree(),
    "place" to place?.asTree(),
    "placeCount" to placeCount,
    "chosen" to chosen?.asTree(),
    "shown" to shown?.asTree(),
    "everShown" to everShown.map { it.asTree() },
    "questions" to questions.map {
        mapOf("by" to it.by.value, "ayah" to it.ayah.asTree(), "subject" to it.subject.value, "at" to it.at.ms)
    },
    "nudges" to nudges.map { (person, nudge) ->
        mapOf(
            "by" to person.value,
            "ayah" to nudge.ayah.asTree(),
            "word" to nudge.word,
            "at" to nudge.at.ms,
            "takenBack" to nudge.takenBack,
        )
    },
    "reciterLostAt" to reciterLostAt?.ms,
    "moderatorsLeftAt" to moderatorsLeftAt?.ms,
)

/** A live as it was kept, or null when anything of it is not what it must be: a live is never half read. */
fun liveStateFrom(kept: Tree): LiveState? = readOrNull {
    LiveState(
        id = LiveId(kept.id("id")),
        plan = kept.plan(),
        at = kept.maybe("at") { moment(it) },
        reciter = kept.person("reciter"),
        reciterHolds = kept.yes("reciterHolds"),
        subjects = kept.texts("subjects").map(::SubjectId).toSet(),
        phase = kept.oneOf<Phase>("phase"),
        asOf = kept.moment("asOf"),
        revision = kept.long("number"),
        openedAt = kept.moment("openedAt"),
        beganAt = kept.maybe("beganAt") { moment(it) },
        endedAt = kept.maybe("endedAt") { moment(it) },
        endReason = kept.maybe("endReason") { oneOf<EndReason>(it) },
        people = kept.tree("people").let { people ->
            people.keys.associate { PersonId(it) to people.tree(it).present() }
        },
        stage = kept.trees("stage").map { it.seat() },
        hands = kept.trees("hands").map { it.hand() },
        removed = kept.texts("removed").map(::PersonId).toSet(),
        chat = kept.tree("chat").chat(),
        place = kept.maybe("place") { tree(it).setPlace() },
        // A live that began under a service older than this has none.
        placeCount = kept.maybe("placeCount") { whole(it) } ?: 0,
        chosen = kept.maybe("chosen") { tree(it).setPlace() },
        shown = kept.maybe("shown") { tree(it).setPlace() },
        everShown = kept.ayat("everShown").toSet(),
        questions = kept.trees("questions").map {
            Question(it.person("by"), it.ayah("ayah"), SubjectId(it.id("subject")), it.moment("at"))
        },
        nudges = kept.trees("nudges").associate {
            it.person("by") to
                Nudge(it.ayah("ayah"), it.maybe("word") { word -> whole(word) }, it.moment("at"), it.yes("takenBack"))
        },
        reciterLostAt = kept.maybe("reciterLostAt") { moment(it) },
        moderatorsLeftAt = kept.maybe("moderatorsLeftAt") { moment(it) },
    )
}

/** "lost" says in one word what the pass into the voice asks of a phone (`voiceRefusal`, `:firebase:rules`). */
private fun Present.asTree(): Tree = mapOf(
    "role" to role.name,
    "phones" to links.entries.associate { (phone, link) ->
        phone.value to mapOf(
            "way" to link.way.name,
            "since" to link.since.ms,
            "lostAt" to link.lostAt?.ms,
            "lost" to (link.lostAt != null),
        )
    },
)

private fun Tree.present(): Present = Present(
    role = oneOf<Role>("role"),
    links = tree("phones").let { phones ->
        phones.keys.associate { phone ->
            val link = phones.tree(phone)
            DeviceId(phone) to Link(
                link.oneOf<Way>("way"),
                link.moment("since"),
                link.maybe("lostAt") { moment(it) },
            )
        }
    },
)

private fun SetPlace.asTree(): Tree = mapOf("ayah" to ayah.asTree(), "by" to by?.value, "at" to at.ms)

private fun Tree.setPlace() = SetPlace(ayah("ayah"), maybe("by") { person(it) }, moment("at"))

private fun Chat.asTree(): Tree = mapOf(
    "open" to open,
    "messages" to messages.map {
        mapOf(
            "message" to it.id.value,
            "by" to it.by.value,
            "text" to it.text,
            "at" to it.at.ms,
            "reports" to it.reports.asTree(),
            "likes" to it.likes.map { person -> person.value },
            "dislikes" to it.dislikes.map { person -> person.value },
            "replyTo" to it.replyTo?.value,
            "mentions" to it.mentions.map { mention -> mention.asTree() },
        )
    },
    "stopped" to stopped.map { it.value },
    "reportedPeople" to reportedPeople.entries.associate { (person, reports) -> person.value to reports.asTree() },
    "lately" to lately.entries.associate { (person, wrote) -> person.value to wrote.map { it.ms } },
)

private fun Tree.chat() = Chat(
    open = yes("open"),
    messages = trees("messages").map {
        Message(
            MessageId(it.id("message")),
            it.person("by"),
            it.text("text"),
            it.moment("at"),
            it.tree("reports").reports(),
            // A message kept from before «أعجبني» says nothing of it.
            it.maybe("likes") { field -> texts(field) }.orEmpty().mapTo(LinkedHashSet(), ::PersonId),
            it.maybe("dislikes") { field -> texts(field) }.orEmpty().mapTo(LinkedHashSet(), ::PersonId),
            it.maybe("replyTo") { field -> MessageId(id(field)) },
            it.mentions(),
        )
    },
    stopped = texts("stopped").map(::PersonId).toSet(),
    reportedPeople = tree("reportedPeople").let { people ->
        people.keys.associate { PersonId(it) to people.tree(it).reports() }
    },
    // A live kept by a service from before the guard says nothing of it.
    lately = maybe("lately") { tree(it) }?.let { people ->
        people.keys.associate { PersonId(it) to people.moments(it) }
    }.orEmpty(),
)

private fun Map<PersonId, Moment>.asTree(): Tree = entries.associate { (person, at) -> person.value to at.ms }

private fun Tree.reports(): Map<PersonId, Moment> = keys.associate { PersonId(it) to moment(it) }
