package app.albayt.core.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

/**
 * One ring of an alarm (ADR 0062): the moment, and what its page and its notification say.
 *
 * - [title] and [text] are the notification's two lines («تلاوة اليوم ، الفجر ، ٦:٠٨ ص», «الحزب ٣ ، البقرة ، من
 *   الصفحة ٢٢»).
 * - [time] is the moment as a clock shows it («٦:٠٨ ص»).
 * - [look] is a word of the asker's own that says which drawing its page has.
 * - [name], [what] and [where] are the page's own words, apart: whose alarm it is («الفجر»), what it calls to
 *   («الحزب ٣») and from where («البقرة ، من الصفحة ٢٢»). An alarm that was set before the page had them comes with
 *   none, and its page then shows [title] and [text].
 * - [canWait] is whether it offers «بعد عشر دقائق»: the person may turn that answer off, and then it has two.
 */
data class AlarmCall(
    val id: String,
    val at: Instant,
    val title: String,
    val text: String,
    val time: String,
    val look: String,
    val name: String = "",
    val what: String = "",
    val where: String = "",
    val canWait: Boolean = true,
)

/**
 * What an alarm says that is not one call's own: the kind's [name] and one line [about] it, as the phone's settings
 * list it; its three answers ([read], [later], [notNow]); and the kind the silent line is left on once it is quiet
 * ([quiet]).
 */
data class AlarmWords(
    val name: String,
    val about: String,
    val read: String,
    val later: String,
    val notNow: String,
    val quiet: ReminderChannel,
)

/**
 * Alarms like the phone's clock (ADR 0062): each rings at its minute on a phone that sleeps, lights the screen, and
 * shows its page over a locked screen until it is answered. They are kept on the phone and set with the phone's own
 * alarm clock; no server knows of them.
 */
interface Alarms {
    /** Whether this build can ring at all. Where it cannot, nothing offers an alarm. */
    val supported: Boolean

    /** The alarm that rings now, null while none does: its page shows it, and closes when it is null again. */
    val ringing: StateFlow<AlarmCall?>

    /**
     * Whether the phone lets the app ring at the exact minute. Where it does not, an alarm is still set, and may be
     * some minutes late.
     */
    fun exact(): Boolean

    /** Sets [calls] as every alarm to come, in the place of what was set before. A passed moment is not kept. */
    fun replace(words: AlarmWords, calls: List<AlarmCall>)

    /** «بعد عشر دقائق»: the alarm that rings is quiet, and rings once more after [SNOOZE_MINUTES]. */
    fun later()

    /** The alarm that rings is quiet, and nothing follows: «ليس الآن», and «اقرأ الآن» once the app is open. */
    fun stop()

    /**
     * Shows the phone's own page for the alarm's kind, where its sound is chosen among the phone's sounds. The app
     * ships no sound and keeps no choice: the phone does.
     */
    fun chooseSound() = Unit

    /**
     * The size of text the person reads at, said by the app each time it is known: the alarm's page is drawn at it,
     * and may be shown when the person's settings cannot be read (ADR 0064).
     */
    fun pageTextScale(scale: Float) = Unit

    companion object {
        const val SNOOZE_MINUTES = 10

        /** Unanswered for this long, an alarm is quiet by itself and leaves one silent line. */
        const val RINGS_FOR_MINUTES = 5

        /** What a reminder's press says it came from when it was the alarm's «اقرأ الآن». */
        const val READ_NOW = "alarm.read"
    }
}

/** A build that cannot ring. */
object NoAlarms : Alarms {
    override val supported: Boolean = false
    override val ringing: StateFlow<AlarmCall?> = MutableStateFlow(null)
    override fun exact(): Boolean = false
    override fun replace(words: AlarmWords, calls: List<AlarmCall>) = Unit
    override fun later() = Unit
    override fun stop() = Unit
}

/**
 * The phone's leave to ring at the exact minute, which a person gives in the phone's own settings: whether it is
 * [given], and [open], which shows that setting. Where a phone asks for no such leave it is always given.
 */
class ExactAlarmLeave(val given: Boolean, val open: () -> Unit)

/** Remembers the [ExactAlarmLeave], read again each time the app comes back to the front. */
@Composable
expect fun rememberExactAlarmLeave(): ExactAlarmLeave
