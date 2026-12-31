package app.albayt.core.designsystem.component

import androidx.compose.runtime.Immutable

/** What stands in a chat's list, by its [key]: a message, or a line between two of them. */
@Immutable
sealed interface ChatEntry {
    val key: String

    /**
     * A message: who wrote it ([name], their [picture] and, for one who runs the live, their [role]), at what [time],
     * and its [words] as they were typed. [mine]: it was written on this phone. [onItsWay]: it was sent and has not
     * arrived yet. [notSent]: why it did not arrive; with [again], what tries once more. [marked]: its menu is open.
     *
     * A screen reader hears all of it as one, with [state] at its end («تُرسل الآن»); and its ⋮ as [menu] with the
     * writer's name. With no [menu] there is no ⋮.
     *
     * [like]: «أعجبني» at its end, before the ⋮; with none there is nothing there. [note]: one thing more that is
     * said of it to this person alone, in `caption` after the time.
     *
     * [quote]: the message it answers, over it. [names]: where in [words] a person is named. [call]: that it is said
     * to this person («ردّ عليك»), a tag after the time.
     *
     * [acts]: what its menu holds, which a screen reader is given as the message's own actions (L4e), so that nothing
     * of it is behind a long press alone.
     */
    data class Message(
        override val key: String,
        val name: String,
        val time: String,
        val words: String,
        val menu: String?,
        val picture: Int? = null,
        val role: PersonRole? = null,
        val mine: Boolean = false,
        val onItsWay: Boolean = false,
        val state: String? = null,
        val notSent: String? = null,
        val again: String? = null,
        val marked: Boolean = false,
        val like: ChatLike? = null,
        val note: String? = null,
        val quote: ChatQuote? = null,
        val names: List<IntRange> = emptyList(),
        val call: String? = null,
        val acts: List<ChatActSaid> = emptyList(),
    ) : ChatEntry

    /** «فتح القارئ المحادثة». */
    data class Line(override val key: String, val words: String) : ChatEntry
}

/**
 * What a message answers: whose it was ([name], with their [picture]) and one line of its [words], or with no [name]
 * that it is here no more. A screen reader hears [said]. [key] is the answered message's own in the list: a press
 * goes to it; with none there is nowhere to go, and it is not pressed.
 */
@Immutable
data class ChatQuote(
    val words: String,
    val said: String,
    val name: String? = null,
    val key: String? = null,
    val picture: Int? = null,
)

/**
 * One whose name may be put into what is written: [said] is what a screen reader hears of the press («اذكر سارة»),
 * and [role] the tag of one who runs the live.
 */
@Immutable
data class ChatName(
    val key: String,
    val name: String,
    val said: String,
    val picture: Int? = null,
    val role: PersonRole? = null,
)

/** One thing a message's menu holds, as a screen reader is offered it: its [label], and the [key] it is told by. */
@Immutable
data class ChatActSaid(val key: String, val label: String)

/**
 * «أعجبني» of a message: how many said it ([count], as it is written; null for nobody), and whether this person did
 * ([mine]). A screen reader hears [said] with the writer's name, the count, and [state] where it is theirs. With
 * [pressable] false it shows and is not pressed: one's own message, or a person who may not say it.
 */
@Immutable
data class ChatLike(
    val said: String,
    val count: String? = null,
    val mine: Boolean = false,
    val state: String? = null,
    val pressable: Boolean = true,
)

/** What a chat's list does for one of its messages. [finger]: one is on it, or left it. */
internal class MessagePresses(
    val menu: () -> Unit,
    val again: () -> Unit,
    val like: () -> Unit,
    val quote: (String) -> Unit,
    val act: (String) -> Unit,
    val finger: (Boolean) -> Unit,
)
