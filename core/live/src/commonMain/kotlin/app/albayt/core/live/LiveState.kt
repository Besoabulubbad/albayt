package app.albayt.core.live

import kotlin.jvm.JvmInline

@JvmInline
value class LiveId(val value: String)

@JvmInline
value class MessageId(val value: String)

/** A subject of a question. The owner's data (O7); the rules know it by its id only. */
@JvmInline
value class SubjectId(val value: String)

/**
 * Where a live is. The design names two states, تلاوة and استراحة (the brief, 7.1); the rest are what happens around
 * them (the answers, points 13 and 16; the brief, 7.8).
 */
enum class Phase {
    /** Announced for a later hour. */
    Scheduled,

    /** A little before its hour, or the reciter is in his check before going live (S2). */
    AboutToBegin,

    /** تلاوة: only the reciter is heard. */
    Reciting,

    /** استراحة. */
    Break,

    /** استراحة, by itself: the reciter's connection dropped and the live waits for him (point 13). */
    ReciterAway,

    /** Ended, with the chat kept for two hours (S7). No sound and no stage. */
    AfterChat,

    /** Ended. The state holds no chat text. */
    Ended,
    ;

    val running: Boolean get() = this == Reciting || this == Break || this == ReciterAway
}

/** How a phone is in the live: inside it, or only listening from its card («استمع», W2d). */
enum class Way { Inside, Card }

/** One phone's connection. [lostAt] is set while it is trying to return. */
data class Link(val way: Way, val since: Moment, val lostAt: Moment? = null)

/** A person in the live, with the phones they are in it from. */
data class Present(val role: Role, val links: Map<DeviceId, Link>)

/** A seat on the stage. It is on one phone: the one its request came from, where the microphone was allowed. */
data class Seat(val person: PersonId, val device: DeviceId, val micOpen: Boolean)

/** A raised hand: a request to join the stage. */
data class Hand(val person: PersonId, val device: DeviceId, val at: Moment)

/**
 * A place in the Quran: one that someone allowed to set it has set, or, with [by] null, one that was heard and that the
 * tracking's rules took (`:core:tracking`). [by] is never shown to listeners.
 */
data class SetPlace(val ayah: Ayah, val by: PersonId?, val at: Moment)

/**
 * A chat message. [reports] holds who reported it and when; nobody is shown them. [likes] and [dislikes] hold who
 * said «أعجبني» and «لم يعجبني» of it: a person is in one of them at most, and nobody is shown who they are.
 * [replyTo] is the message it answers, which may be in the chat no more; [mentions] are the people it names, each
 * where their name stands in [text].
 */
data class Message(
    val id: MessageId,
    val by: PersonId,
    val text: String,
    val at: Moment,
    val reports: Map<PersonId, Moment> = emptyMap(),
    val likes: Set<PersonId> = emptySet(),
    val dislikes: Set<PersonId> = emptySet(),
    val replyTo: MessageId? = null,
    val mentions: List<Mention> = emptyList(),
)

/**
 * A person named in a message: [length] places of its words from [start], counted as the text's own places are (a
 * `String`'s, the same on a phone and in the service), the first of them «@».
 */
data class Mention(val person: PersonId, val start: Int, val length: Int)

data class Chat(
    val open: Boolean = false,
    val messages: List<Message> = emptyList(),
    /** Stopped from writing until the live ends. */
    val stopped: Set<PersonId> = emptySet(),
    /** Reports of a person, with no message: who was reported, by whom and when. */
    val reportedPeople: Map<PersonId, Map<PersonId, Moment>> = emptyMap(),
    /**
     * When each person wrote within the last [LiveNumbers.messagesWithin]: what the guard against flooding counts. A
     * message that was deleted since is counted too, so deleting is no way round it.
     */
    val lately: Map<PersonId, List<Moment>> = emptyMap(),
)

/** A question is an ayah and a subject; there is no typing (the brief, 7.4). [by] never leaves the service. */
data class Question(val by: PersonId, val ayah: Ayah, val subject: SubjectId, val at: Moment)

/** A moderator's last nudge. It stays after it was taken back, so that taking back does not allow another sooner. */
data class Nudge(val ayah: Ayah, val word: Int?, val at: Moment, val takenBack: Boolean = false)

enum class EndReason {
    /** The reciter ended it. */
    ByTheReciter,

    /** A moderator ended it while the reciter was away. */
    ByAModerator,

    /** It ended by itself: the reciter was away and nobody attended it (L5's «انقطع اتصال القارئ»). */
    ReciterAway,

    /** It was never begun. */
    NotBegun,
}

/**
 * One live, whole. The service holds it and decides on it; a phone holds a copy to show or hide its controls. What a
 * phone is sent of it is the service's to cut: [Question.by], [Message.reports], who is in [Message.likes] and
 * [Message.dislikes], and [SetPlace.by] stay there.
 */
data class LiveState(
    val id: LiveId,
    val plan: Plan,
    /** The moment of the plan's day and minute, or null for a live that begins now. */
    val at: Moment?,
    val reciter: PersonId,
    /** False once he holds no role that may recite ([Role.recites], point 18): he is then a person like any other. */
    val reciterHolds: Boolean = true,
    val subjects: Set<SubjectId>,
    val numbers: LiveNumbers = LiveNumbers(),
    val phase: Phase,
    /** The last moment the state has seen. It never goes back. */
    val asOf: Moment,
    /** Grows by one with every change, so that of two copies the newer can be told. */
    val revision: Long = 0,
    val openedAt: Moment,
    val beganAt: Moment? = null,
    val endedAt: Moment? = null,
    val endReason: EndReason? = null,
    val people: Map<PersonId, Present> = emptyMap(),
    val stage: List<Seat> = emptyList(),
    val hands: List<Hand> = emptyList(),
    val removed: Set<PersonId> = emptySet(),
    val chat: Chat = Chat(),
    /**
     * Where the recitation is: an ayah that someone allowed to has set, or one the tracking's rules took. Null until
     * there is one: listeners never see a guessed verse.
     */
    val place: SetPlace? = null,
    /**
     * How many times a person has put the place. An ayah that was heard says which count it stands on, so that none
     * from before a person's word undoes it, however late it arrives.
     */
    val placeCount: Int = 0,
    /** The ayah the reciter chose to show while reciting («اعرضها», S3b): the fixed ayah of the next break. */
    val chosen: SetPlace? = null,
    /** The fixed ayah of the break. */
    val shown: SetPlace? = null,
    /** Every ayah that was shown in a break (S6's ticks; A2's "the reciter showed that ayah"). */
    val everShown: Set<Ayah> = emptySet(),
    val questions: List<Question> = emptyList(),
    val nudges: Map<PersonId, Nudge> = emptyMap(),
    /** When the reciter's last phone left or dropped; null while he is in the live. */
    val reciterLostAt: Moment? = null,
    /** When the live was last left with no moderator in it. */
    val moderatorsLeftAt: Moment? = null,
) {
    fun seatOf(person: PersonId): Seat? = stage.firstOrNull { it.person == person }

    fun handOf(person: PersonId): Hand? = hands.firstOrNull { it.person == person }

    /** This live's reciter, while he holds the role. */
    fun isReciter(person: PersonId): Boolean = reciterHolds && person == reciter

    /** In the live from a phone that is inside it and connected. */
    fun isInside(person: PersonId): Boolean =
        people[person]?.links?.values.orEmpty().any { it.way == Way.Inside && it.lostAt == null }

    /** Moderators in the live. One who only listens from the card is not moderating. */
    val moderatorsInside: Set<PersonId>
        get() = people.filter { (id, person) -> person.role.moderates && isInside(id) }.keys

    /** Holds a moderator's tools here and now. */
    fun moderates(person: PersonId): Boolean = person in moderatorsInside

    /**
     * «يستمعون». PROPOSED (the map of stage 5, points 9 and 34, where the documents give no definition): every person
     * in the live other than its reciter, inside or from the card, signed in or not, on the stage or not; each
     * counted once whatever the number of their phones; and still counted while a phone that lost its connection is
     * trying to return.
     */
    val listeners: Int get() = people.keys.count { !isReciter(it) }

    /** Hidden from everyone until a moderator keeps or deletes it (the answers, point 12). */
    fun isHidden(message: Message): Boolean = message.reports.size >= numbers.reportsThatHide

    /** Questions by ayah and subject: all the reciter and the moderators are given, never who asked. */
    fun questionCounts(): Map<Ayah, Map<SubjectId, Int>> =
        questions.groupBy { it.ayah }.mapValues { (_, asked) -> asked.groupingBy { it.subject }.eachCount() }

    /**
     * The messages [viewer] is shown: not the hidden ones, and none by a person they [blocked]. The list of blocked
     * people is the account's, kept across lives, so it is handed in.
     */
    fun chatFor(viewer: PersonId, blocked: Set<PersonId> = emptySet()): List<Message> =
        chat.messages.filter { !isHidden(it) && (it.by !in blocked || it.by == viewer) }

    /** «البلاغات»: the reported messages, for those who moderate. */
    val reportedMessages: List<Message> get() = chat.messages.filter { it.reports.isNotEmpty() }

    /**
     * The ayah a listener is shown, or null: the fixed ayah in a break, the place while reciting. Either was set by
     * the reciter or a moderator, or was heard and taken by the tracking's rules, or it is nothing.
     */
    val shownToListeners: Ayah?
        get() = when (phase) {
            Phase.Reciting -> place?.ayah
            Phase.Break, Phase.ReciterAway -> shown?.ayah
            Phase.Scheduled, Phase.AboutToBegin, Phase.AfterChat, Phase.Ended -> null
        }
}
