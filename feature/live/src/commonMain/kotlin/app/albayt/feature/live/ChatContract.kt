package app.albayt.feature.live

import app.albayt.core.common.Problem
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Reaction
import app.albayt.core.live.Reported
import kotlinx.datetime.TimeZone

/**
 * The chat of a live as the person of this phone has it (design v10 L4a, L3j, S3d, S5; docs/specs/screens/live.md, "The
 * chat"). [LiveChat] makes it, and every page that shows a chat shows this.
 *
 * - [isOpen]: it is on: what was said is read, and more is written. [isTurnedOn]: how its switch stands, for whoever
 *   holds one: it follows the finger at once, and the chat follows the live.
 * - [lines]: what is read, the oldest first. What they sent and has not arrived stands last.
 * - [draft]: what they have typed and not sent, [typed] characters of the [longest] a message may be; a page counts
 *   aloud from [countedFrom].
 * - [writing]: how they stand with writing.
 * - [unread]: how many messages of others came since they last had the chat in sight. None while it is off: there is
 *   nothing to read then.
 * - [menu]: the message whose ⋮ is open.
 * - [zone]: the phone's own, in which a message's hour is said.
 * - [isComing]: it is on, and what was said in it is not on this phone yet, which was beside the live until now.
 *
 * Neither this nor a message prints what was written: people's words are in no log and in no report of a fault.
 */
data class ChatIs(
    val isOpen: Boolean = false,
    val isTurnedOn: Boolean = isOpen,
    val lines: List<ChatLine> = emptyList(),
    val draft: String = "",
    val typed: Int = 0,
    val longest: Int = LiveNumbers().messageLength,
    val countedFrom: Int = LiveNumbers().messageCounterFrom,
    val writing: Writing = Writing.Closed,
    val unread: Int = 0,
    val menu: ChatMenu? = null,
    val zone: TimeZone = TimeZone.UTC,
    val isComing: Boolean = false,
    /** The message that what is being written answers. */
    val replyingTo: Quoted? = null,
    /** The people whose name the letters after «@» begin: one of them may be put into the words. */
    val names: List<Writer> = emptyList(),
    /**
     * This person wrote more at once than the live takes ([LiveNumbers.messagesAtOnce]): what they sent last is in
     * the field again, and nothing is sent until the guard's time has passed («تمهّل قليلًا»).
     */
    val tooSoon: Boolean = false,
) {
    override fun toString() = "ChatIs(open $isOpen, ${lines.size} lines, $typed typed, $writing, $unread new)"
}

/** How a person stands with writing in a chat. */
enum class Writing {
    Open,

    /** The chat is off, and they had typed nothing. */
    Closed,

    /** The chat was closed while they wrote: what they typed stays in the field, and cannot be sent now. */
    ClosedOnWords,

    /** «أوقف المشرف الكتابة لك حتى نهاية البث» (L6c). */
    Stopped,

    /** A visitor reads, and writes once they have signed in (A4). */
    NeedsAccount,
}

/** What stands in the list of a chat. */
sealed interface ChatLine {
    /** The chat was opened for the [nth] time, by the reciter or, while he was away, by a moderator. */
    data class Opened(val nth: Int, val byTheReciter: Boolean) : ChatLine

    /** «اضغط مطولًا على رسالة لتردّ عليها.»: said once on a phone, the first time an open chat is seen on it. */
    data object Hint : ChatLine

    /** A message: the person's words as they typed them. [mine]: this person's own. [reported]: by this person. */
    data class Message(
        val id: MessageId,
        val by: Writer,
        val text: String,
        val at: Moment,
        val mine: Boolean = false,
        val reported: Boolean = false,
        val sending: Sending = Sending.Arrived,
        /** How many said «أعجبني» of it, and what this person said of it themselves. */
        val likes: Int = 0,
        val reaction: Reaction? = null,
        /** How many said «لم يعجبني»: known only to whoever runs the live. */
        val dislikes: Int? = null,
        /** This person may say either of it now: it is another's, the chat is on, and the service knows the two. */
        val mayReact: Boolean = false,
        /** The message it answers. */
        val quote: Quoted? = null,
        /** Where in [text] a person is named. */
        val names: List<IntRange> = emptyList(),
        /** It is said to this person. */
        val toMe: ToMe? = null,
        /** This person may answer it now: it has arrived, the chat is on, and the service knows an answer. */
        val mayReply: Boolean = false,
        /** What its menu holds for this person, in the menu's order. */
        val acts: List<ChatAct> = emptyList(),
    ) : ChatLine {
        override fun toString() = "Message(${id.value}, by ${by.id.value}, $sending)"
    }
}

/** Who wrote a message: the name they chose (null for none), their picture, and what they are in this live. */
data class Writer(val id: PersonId, val name: String?, val picture: Int?, val part: LivePart? = null)

/** What a person does in a live besides listening: he recites it, or they run it. Nothing more is told of a role. */
enum class LivePart { Reciter, Moderator }

/** Where a message of this person's is. */
sealed interface Sending {
    data object Arrived : Sending
    data object OnItsWay : Sending

    /** It did not arrive. [why] is null where the live would not take it; [mayAgain]: it can be tried once more. */
    data class NotSent(val why: Problem?, val mayAgain: Boolean) : Sending
}

/**
 * A message that another answers: whose it was and its words. With neither it is here no more: deleted, hidden, of
 * somebody this person blocked, or older than what the live still has.
 */
data class Quoted(val id: MessageId, val by: Writer? = null, val text: String? = null) {
    override fun toString() = "Quoted(${id.value}, ${if (text == null) "gone" else "here"})"
}

/** How a message is said to this person: it answers one of theirs, or it names them. */
enum class ToMe { Answers, Names }

/** What may be done with a message, or with who wrote it, from its ⋮ (L4e, M6). */
enum class ChatAct {
    Delete,

    /** Nothing more of theirs in this live. For whoever runs it. */
    StopWriting,

    /** Out of this live, with no way back into it. For whoever runs it; it is asked once more. */
    Remove,

    /** «بلّغ»: one press, and it can be taken back for five seconds. */
    Report,

    /** «احجب»: none of their messages is shown to this person, in this live and later ones. */
    Block,

    /** «ردّ»: what is written next answers this message. */
    Reply,

    /** «لم يعجبني»: it reaches those who run the live, and nobody else sees it. */
    Dislike,

    /** The same, taken back. */
    UndoDislike,
}

/** The open ⋮ of [message], with what this person may do. [removing]: removing them was pressed, and is asked again. */
data class ChatMenu(val message: ChatLine.Message, val acts: List<ChatAct>, val removing: Boolean = false)

/** What a page that shows a chat asks of it. */
sealed interface ChatIntent {
    data class Typed(val text: String) : ChatIntent
    data object Send : ChatIntent

    /** A message that did not arrive is tried once more. */
    data class Again(val id: MessageId) : ChatIntent
    data class OpenMenu(val id: MessageId) : ChatIntent

    /** «أعجبني» of a message was pressed: said, or taken back where it was this person's already. */
    data class Like(val id: MessageId) : ChatIntent

    /** What is written answers no message after all. */
    data object CancelReply : ChatIntent

    /** One of the people offered after «@» was chosen: their name goes into the words. */
    data class Name(val person: PersonId) : ChatIntent
    data object CloseMenu : ChatIntent

    /** Something is done with the message whose menu is open. */
    data class Do(val act: ChatAct) : ChatIntent

    /** The same with the message [id], by one of its own actions: a screen reader's way past the long press. */
    data class DoWith(val id: MessageId, val act: ChatAct) : ChatIntent

    /** The reciter's switch, and a moderator's while he is away. */
    data class Turn(val open: Boolean) : ChatIntent

    /** The chat came in sight, or left it: what was in sight is read. */
    data class InSight(val now: Boolean) : ChatIntent

    /** A visitor pressed the field. */
    data object SignIn : ChatIntent
}

/** What a page says once of its chat, in the one line it has for that. */
sealed interface ChatSaid {
    /** Something asked did not come through; [problem] is null where the live would not do it. */
    data class NotDone(val problem: Problem?) : ChatSaid

    /** «وصل بلاغك للمشرفين», with «تراجع» for as long as the rules let it be taken back. */
    data class ReportSent(val about: Reported) : ChatSaid

    /** [act] was done to [writer], and nothing else on the page shows it. */
    data class Done(val act: ChatAct, val writer: Writer) : ChatSaid

    /** «لم يعجبني» arrived: nothing on the page shows it, since nobody but those who run the live is shown it. */
    data object Disliked : ChatSaid
}
