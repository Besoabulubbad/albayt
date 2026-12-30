package app.albayt.core.platform

import androidx.compose.runtime.Composable
import kotlin.time.Instant

/**
 * A notification to show at a moment, whether or not the app is open then. One that says something true only
 * [until] a later moment leaves the phone by itself then, and is not shown at all if it would come after it.
 */
data class Reminder(
    val id: String,
    val at: Instant,
    val title: String,
    val text: String,
    val until: Instant? = null,
)

/**
 * The kind of reminder, as the phone's settings list it, so that a person can turn that kind off there: its [name]
 * («القمر») and one line [about] it.
 *
 * - A kind that is [heard] comes with the phone's own notification sound (a recitation's time, ADR 0062); any other
 *   is a silent line, as the design's reminders are.
 * - With an [action], each of its reminders has that one press in words under it («اقرأ الآن»; the board's T6),
 *   which opens the app as a press on the reminder itself does.
 * - A kind that shows [oneAtATime] has one reminder on the phone at most: the next takes the place of the one
 *   before it.
 */
data class ReminderChannel(
    val id: String,
    val name: String,
    val about: String,
    val heard: Boolean = false,
    val action: String? = null,
    val oneAtATime: Boolean = false,
)

/**
 * Reminders the app is asked for (design v10 H4c): each is shown at its moment as a quiet notification. They are
 * kept on the phone and set with the phone's own alarm clock; nothing is sent anywhere, and no server knows of them.
 */
interface Reminders {
    /** Whether this build can remind at all. Where it cannot, nothing that asks for a reminder is drawn. */
    val supported: Boolean

    /**
     * Sets [reminders] as everything to come on [channel], in the place of what was set there before. A reminder
     * whose moment has passed is not kept.
     */
    fun replace(channel: ReminderChannel, reminders: List<Reminder>)

    /** Takes away what the kind with [channel] shows on the phone now: the person has come to what it told of. */
    fun dismiss(channel: String) = Unit
}

/** A build that cannot remind. */
object NoReminders : Reminders {
    override val supported: Boolean = false

    override fun replace(channel: ReminderChannel, reminders: List<Reminder>) = Unit
}

/**
 * Calls [onOpened] with a channel's id when a press on one of its reminders opened the app, or brought it to the
 * front. Each press is told once.
 */
@Composable
expect fun ReminderOpened(onOpened: (channel: String) -> Unit)
