package app.albayt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.SoundFailure
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.problem_back
import app.albayt.core.ui.resources.problem_file
import app.albayt.core.ui.resources.problem_file_recitation
import app.albayt.core.ui.resources.problem_gone
import app.albayt.core.ui.resources.problem_gone_city
import app.albayt.core.ui.resources.problem_gone_collection
import app.albayt.core.ui.resources.problem_gone_recitation
import app.albayt.core.ui.resources.problem_kept_newer
import app.albayt.core.ui.resources.problem_kept_newer_more
import app.albayt.core.ui.resources.problem_lost
import app.albayt.core.ui.resources.problem_lost_recitation
import app.albayt.core.ui.resources.problem_lost_waiting
import app.albayt.core.ui.resources.problem_not_kept
import app.albayt.core.ui.resources.problem_offline
import app.albayt.core.ui.resources.problem_offline_waiting
import app.albayt.core.ui.resources.problem_open_settings
import app.albayt.core.ui.resources.problem_permission_install
import app.albayt.core.ui.resources.problem_permission_location
import app.albayt.core.ui.resources.problem_permission_location_off
import app.albayt.core.ui.resources.problem_permission_notifications
import app.albayt.core.ui.resources.problem_retry
import app.albayt.core.ui.resources.problem_service
import app.albayt.core.ui.resources.problem_storage
import app.albayt.core.ui.resources.problem_storage_more
import app.albayt.core.ui.resources.problem_unexpected
import app.albayt.core.ui.resources.problem_unexpected_again
import app.albayt.core.ui.resources.problem_update
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The four buttons a failure can have (docs/specs/errors.md, part 2). «أعد المحاولة» is the only word for trying
 * again; a refused leave never has it, since trying again cannot change a leave.
 */
enum class ProblemButton(val label: StringResource) {
    /** «أعد المحاولة»: does the same thing again, from where it stopped where that can be. */
    Retry(Res.string.problem_retry),

    /** «افتح الإعدادات»: the phone's own settings for the app, where a leave is given. */
    OpenSettings(Res.string.problem_open_settings),

    /** «حدّث»: the app's own update. */
    Update(Res.string.problem_update),

    /** «رجوع»: the way back, where nothing can be done from this page. */
    Back(Res.string.problem_back),
}

/**
 * How a failure is said, in the one set of words every screen shares: what happened ([line]), a second sentence for
 * where there is room for one ([more]), and the one button ([button]; none where there is nothing for the person to
 * do, or where the page has its own way on).
 *
 * [toldOnce] is for a screen reader. The line of a problem the app is solving by itself is told once, when it
 * appears, and not again at each try: its screen marks it as a polite live region and changes nothing in it while it
 * stands.
 *
 * It is drawn by the design system's components as they are: a failed page by `EmptyState` (its own first line as
 * the title, these words as its body and its button), a line over a page by `Toast`, the line under the main page's
 * head by `HeadLine`, a row by `ListRow`.
 */
@Immutable
data class ProblemLines(
    val line: StringResource,
    val more: StringResource? = null,
    val button: ProblemButton? = null,
    val toldOnce: Boolean = false,
)

/**
 * The words of this problem where the screen knows its cause and nothing of what it is about; a screen that knows
 * more names it ([NamedLine]). Null where nothing is said: the app is solving it quietly.
 *
 * The form decides first (docs/specs/errors.md, "Solve it first, say it only when it cannot be solved"):
 * - [Problem.BeingSolved]: the design's line for work that goes on by itself, and no button.
 * - [Problem.NeedsPerson]: the cause's line with its button.
 * - [Problem.NotHere]: the cause's line and the way back.
 */
fun Problem.lines(): ProblemLines? = when (this) {
    is Problem.BeingSolved -> solving(cause)
    is Problem.NeedsPerson -> asking(cause, again)
    is Problem.NotHere -> asking(cause, again = false).let { said ->
        // What tells the person to try again is left out where they cannot: the line, and the way back.
        said.copy(more = said.more.takeIf { cause == Cause.Kept }, button = ProblemButton.Back)
    }
}

/**
 * The words of this cause once it is the person's to solve, for a place that holds a cause and no [Problem] (a row of
 * the update, a notification's reason).
 */
fun Cause.lines(again: Boolean = false): ProblemLines = asking(this, again)

/**
 * While the app solves it. Only a connection takes long enough to be said: the app waits for it, or is trying again
 * over one that was cut. Everything else it can solve by itself is solved quietly, or cannot be solved by it at all.
 */
private fun solving(cause: Cause): ProblemLines? = when (cause) {
    Cause.Offline -> ProblemLines(Res.string.problem_offline_waiting, toldOnce = true)
    Cause.Lost -> ProblemLines(Res.string.problem_lost, toldOnce = true)
    Cause.Service, Cause.Storage, Cause.File, Cause.Unexpected -> null
    Cause.Permission, Cause.Gone, Cause.Kept -> null
}

/**
 * Once it is the person's to solve. It has no `else`: a new cause does not compile until it has its words.
 *
 * Three causes are said here in words that fit whatever they are about, and have sentences of their own for what a
 * screen can name ([NamedLine]):
 * - A connection that was cut and is no longer tried is, for the person, no connection.
 * - A refused leave has no sentence that does not name the leave. A screen that asks for a leave names it; one that
 *   asks for none and meets this did not expect it, and says so, without «أعد المحاولة».
 * - Kept data that cannot be opened is, today, a newer version's. A damaged file has no line yet (version 6).
 */
private fun asking(cause: Cause, again: Boolean): ProblemLines = when (cause) {
    Cause.Offline, Cause.Lost -> ProblemLines(Res.string.problem_offline, button = ProblemButton.Retry)
    Cause.Service -> ProblemLines(Res.string.problem_service, button = ProblemButton.Retry)
    Cause.Storage ->
        ProblemLines(Res.string.problem_storage, Res.string.problem_storage_more, ProblemButton.Retry)
    Cause.File -> ProblemLines(Res.string.problem_file, button = ProblemButton.Retry)
    Cause.Permission -> ProblemLines(Res.string.problem_unexpected)
    Cause.Unexpected -> ProblemLines(
        line = Res.string.problem_unexpected,
        more = Res.string.problem_unexpected_again.takeIf { again },
        button = ProblemButton.Retry,
    )
    Cause.Gone -> ProblemLines(Res.string.problem_gone, button = ProblemButton.Back)
    Cause.Kept ->
        ProblemLines(Res.string.problem_kept_newer, Res.string.problem_kept_newer_more, ProblemButton.Update)
}

/**
 * The sentences that name what they are about, for the screen that knows it (docs/specs/errors.md, part 2). Each
 * belongs to one [cause]; a screen uses one in place of [Problem.lines] for a problem of that cause, once the app is
 * no longer solving it.
 *
 * A line with no button here is drawn with its page's own way on: to «التنزيلات», to the list of cities.
 */
enum class NamedLine(val cause: Cause, val lines: ProblemLines) {
    /** A recitation whose connection was cut, once the app no longer goes on by itself. */
    RecitationStopped(Cause.Lost, ProblemLines(Res.string.problem_lost_recitation, button = ProblemButton.Retry)),

    /** A surah kept on the phone whose file no longer reads. */
    RecitationDamaged(Cause.File, ProblemLines(Res.string.problem_file_recitation)),

    /** A surah withdrawn at its source. */
    RecitationWithdrawn(Cause.Gone, ProblemLines(Res.string.problem_gone_recitation)),

    /** The leave to notify is off. */
    NotificationsOff(
        Cause.Permission,
        ProblemLines(Res.string.problem_permission_notifications, button = ProblemButton.OpenSettings),
    ),

    /** The leave to know the phone's place was refused. */
    LocationRefused(
        Cause.Permission,
        ProblemLines(Res.string.problem_permission_location, button = ProblemButton.OpenSettings),
    ),

    /** The phone's own location service is turned off. */
    LocationOff(
        Cause.Permission,
        ProblemLines(Res.string.problem_permission_location_off, button = ProblemButton.OpenSettings),
    ),

    /** The phone's rules did not let the update be installed. */
    InstallRefused(Cause.Permission, ProblemLines(Res.string.problem_permission_install)),

    /** A collection that was deleted. */
    CollectionGone(Cause.Gone, ProblemLines(Res.string.problem_gone_collection, button = ProblemButton.Back)),

    /** The kept city is no longer in the app's list. */
    CityGone(Cause.Gone, ProblemLines(Res.string.problem_gone_city)),
}

/**
 * Why a recitation stopped, in the one set of words (docs/specs/errors.md, version 3): what the dock and the
 * reader's player bar say in their second line for as long as they stay. Their button is play, which goes on from
 * the ayah where the sound stopped, so the lines' own buttons are not drawn there.
 *
 * It has no `else`: a new kind of failure does not compile until it has its words.
 */
fun SoundFailure.lines(): ProblemLines = when (this) {
    SoundFailure.NoConnection -> Cause.Offline.lines()
    SoundFailure.ConnectionLost -> NamedLine.RecitationStopped.lines
    is SoundFailure.Service -> Cause.Service.lines()
    SoundFailure.File -> NamedLine.RecitationDamaged.lines
    SoundFailure.Gone -> NamedLine.RecitationWithdrawn.lines
    SoundFailure.Unknown -> Cause.Unexpected.lines()
}

/** [lines]' sentence as text. */
@Composable
fun SoundFailure.said(): String = stringResource(lines().line)

/**
 * What the dock and the player bar say of a sound that is silent, for as long as it is: why it stopped, or, while it
 * waits for its connection ([PlaybackState.held]), that it does. Null while there is nothing to say.
 */
@Composable
fun PlaybackState.problem(): String? {
    val lines = failure?.lines() ?: when (held) {
        null -> null
        SoundFailure.ConnectionLost -> ProblemLines(Res.string.problem_lost_waiting, toldOnce = true)
        else -> Problem.BeingSolved(Cause.Offline).lines()
    }
    return lines?.let { stringResource(it.line) }
}

/**
 * [ProblemLines] as text, for a screen to hand to the design system's components. [body] is the cause's sentences
 * together, for a component that has one place for them (`EmptyState`'s body, a row's second line).
 */
@Immutable
data class ProblemWords(
    val line: String,
    val more: String?,
    val button: ProblemButton?,
    val action: String?,
    val toldOnce: Boolean,
) {
    val body: String get() = listOfNotNull(line, more).joinToString(" ")

    /**
     * The button's word if it is one of those this screen [can] do, else null: a screen never draws a button it
     * cannot act on.
     */
    fun action(vararg can: ProblemButton): String? = action.takeIf { button in can }
}

/** The words of this problem in the app's language, or null where nothing is said. */
@Composable
fun Problem.words(): ProblemWords? = lines()?.words()

/** These lines in the app's language. */
@Composable
fun ProblemLines.words(): ProblemWords = ProblemWords(
    line = stringResource(line),
    more = more?.let { stringResource(it) },
    button = button,
    action = button?.let { stringResource(it.label) },
    toldOnce = toldOnce,
)

/** Under a field whose words could not be kept: «تعذّر الحفظ.», then why and what the person can do. */
@Composable
fun Cause.notKept(): String = stringResource(Res.string.problem_not_kept, lines(again = true).words().body)
