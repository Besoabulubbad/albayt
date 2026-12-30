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
    ) : ChatEntry

    /** «فتح القارئ المحادثة». */
    data class Line(override val key: String, val words: String) : ChatEntry
}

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
