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
    ) : ChatEntry

    /** «فتح القارئ المحادثة». */
    data class Line(override val key: String, val words: String) : ChatEntry
}
