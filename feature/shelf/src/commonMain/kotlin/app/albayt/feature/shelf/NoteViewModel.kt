package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.causeOf
import app.albayt.core.domain.NoteKept
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.Notes
import app.albayt.core.domain.OpenNote
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The page a note is written on (docs/specs/screens.md, "Notes"), for the note of one [place].
 *
 * **Kept as typed.** There is no save button.
 * - What is typed is kept [KEEP_AFTER] after a key: a key that comes while a keeping waits is kept with it, so what
 *   is on the screen is never older on the device than that wait.
 * - It is kept at once when the app leaves the front, and when the page is closed, whichever way it is closed: the
 *   keeping then outlives this ViewModel ([Notes.keepAfterLeaving]).
 * - Nothing is kept, and nothing deleted, unless the person typed in this visit: a page that only showed a note, or
 *   could not read it, leaves the note as it was.
 * - A field emptied of everything that shows deletes the note.
 *
 * Its ayahs are drawn in the form chosen in الإعدادات ([VerseListLook], ADR 0050); for «رسم المصحف» the font of each
 * ayah's page is in hand before the ayahs are shown, so a verse is drawn once.
 *
 * Counted (tracking plan, Q6 and Q13): `note_save` once in a visit, the first time what was typed is kept, with
 * whether the place had no note when the page opened; and a page that cannot be read, once (`screen_state`).
 * Never the note's words, their length, or where the note is.
 *
 * What goes wrong (docs/specs/errors.md, rows H5 to H7). A page that cannot be read says its cause's line with
 * «أعد المحاولة». Once the field shows, a failure never takes the page, since the page holds what the person typed:
 * a keeping or a deleting that failed is said in a row under the field, with «أعد المحاولة», and the words stay in
 * the field. Work of this page that throws what nothing caught takes the page only before the field shows
 * ([failed]).
 */
class NoteViewModel(
    private val place: NotePlace,
    private val notes: Notes,
    private val look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<NoteUiState, NoteIntent, NoteEffect>(NoteUiState()) {

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    /** Each page whose font is followed, with the first font it was given. */
    private val firstFonts = mutableMapOf<Int, CompletableDeferred<PageFont>>()

    /** The keeping that waits its moment after a key; null while none waits. */
    private var waiting: Job? = null

    /** Whether the person typed in this visit: until then the note on the device is not touched. */
    private var typed = false

    /** Whether the place had a note when the page opened; null until that is read. */
    private var hadNote: Boolean? = null

    /** The words the device holds for this place, as far as this page knows; null while it holds none. */
    private var onDevice: String? = null
    private var counted = false
    private var failureCounted = false

    /** The following of the chosen form, which the ayahs wait for. */
    private var following: Job? = null

    /** The reading of the place, while one is under way. */
    private var reading: Job? = null

    /** How many times in a row the page could not be read: the second says more than the first. */
    private var failures = 0

    init {
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: NoteIntent) = when (intent) {
        NoteIntent.Back -> sendEffect(NoteEffect.Back)
        NoteIntent.Retry -> read()
        is NoteIntent.Typed -> typed(intent.text)
        NoteIntent.Left -> keepAtOnce()
        NoteIntent.TryAgain ->
            if (currentState.failed == NoteFailure.Delete) answerDelete(delete = true) else keepAtOnce()
        is NoteIntent.Menu -> setState { copy(menu = intent.open) }
        NoteIntent.AskDelete -> setState { copy(menu = false, deleting = true) }
        is NoteIntent.AnswerDelete -> answerDelete(intent.delete)
    }

    /**
     * The page is closed, by its arrow, the phone's Back or any other way: what it held is kept all the same. A
     * person who typed and left before the moment after their key is counted here, since that keeping outlives the
     * page and tells it nothing.
     */
    override fun onCleared() {
        if (typed) {
            val words = NoteWords.kept(currentState.text)
            if (words != null && words != onDevice) count()
            notes.keepAfterLeaving(place, currentState.text)
        }
        super.onCleared()
    }

    /**
     * Reads the place's ayahs and its note, in the form the person chose. A page that could not be read is read anew
     * by «أعد المحاولة». Both are reading, which can be done twice with no harm, so each is tried once more by
     * itself before the page says that it failed.
     */
    private fun read() {
        reading?.cancel()
        setState { copy(note = ScreenState.Loading, problem = null) }
        if (following?.isActive != true) {
            following = launch(twiceIsSafe = true) {
                look.form.collect { form ->
                    // The fonts first, so the ayahs change their form once.
                    if (form == TextForm.Printed) follow(currentState.note.dataOrNull)
                    setState { copy(form = form) }
                    formRead.complete(Unit)
                }
            }
        }
        reading = launch(twiceIsSafe = true) {
            formRead.await()
            when (val opened = notes.open(place)) {
                is AppResult.Success -> {
                    val note = opened.value
                    if (currentState.form == TextForm.Printed) follow(note)
                    hadNote = hadNote ?: (note.words != null)
                    if (!typed) onDevice = note.words
                    failures = 0
                    // What the person typed meanwhile is theirs: it is never replaced by what was read.
                    setState {
                        copy(
                            note = ScreenState.Content(note),
                            problem = null,
                            text = if (typed) text else note.words.orEmpty(),
                            kept = if (typed) kept else note.words != null,
                        )
                    }
                }
                is AppResult.Failure -> unread(ScreenState.fromError(opened.error), Problem.of(opened.error, again()))
            }
        }
    }

    private fun again() = failures > 0

    /** The page cannot show its place: it says why, in the cause's own line, and counts the dead end once. */
    private fun unread(state: ScreenState<OpenNote>, problem: Problem) {
        setState { copy(note = state, problem = problem) }
        failures++
        if (!failureCounted) {
            failureCounted = true
            analytics.log(AnalyticsEvent.ScreenState(ScreenName.Note, ScreenStateCode.Error))
        }
    }

    /**
     * What nothing caught, in any work of this page.
     * - Before the field shows, the page says so and «أعد المحاولة» reads it anew.
     * - Once it shows, the page stays as it is, with what was typed in its field, and the failure is written down.
     *   A keeping or a deleting that fails does not come here: each answers by itself ([Notes.keep],
     *   [Notes.delete]) and is said in the row under the field. What is left is a page font being followed, and a
     *   verse without its font is drawn with the fallback.
     */
    override fun failed(cause: Cause) {
        // A reading that has said it failed says it once, however many of its pieces failed with it.
        if (currentState.note is ScreenState.Content || currentState.problem != null) return
        unread(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again()))
    }

    /** The field's words, kept to a note's length. They are kept on the device a moment after. */
    private fun typed(text: String) {
        // Only a page that shows its field can be typed in.
        if (currentState.note !is ScreenState.Content) return
        val words = NoteWords.typed(text)
        if (words == currentState.text) return
        typed = true
        setState { copy(text = words) }
        if (waiting == null) {
            waiting = launch {
                delay(KEEP_AFTER)
                waiting = null
                keep()
            }
        }
    }

    /** Whatever waits is kept now, without its wait. */
    private fun keepAtOnce() {
        if (!typed) return
        waiting?.cancel()
        waiting = null
        launch { keep() }
    }

    /** Keeps what the field holds now, and says on the page whether it could. */
    private suspend fun keep() {
        val text = currentState.text
        when (val result = notes.keep(place, text)) {
            is AppResult.Success -> {
                val did = result.value
                val there = did != NoteKept.Removed && did != NoteKept.Nothing
                onDevice = if (there) NoteWords.kept(text) else null
                if (did == NoteKept.Written || did == NoteKept.Changed) count()
                setState { copy(kept = there, failed = null) }
            }
            is AppResult.Failure ->
                setState { copy(failed = NoteFailure.Keep, failedBy = causeOf(result.error)) }
        }
    }

    /** Once in a visit: the note was written or changed. `new` says the place had no note when the page opened. */
    private fun count() {
        if (counted) return
        counted = true
        analytics.log(AnalyticsEvent.NoteSave(new = hadNote == false))
    }

    /** «احذف»: the note goes, and its page closes. What waited to be kept is dropped with it. */
    private fun answerDelete(delete: Boolean) {
        setState { copy(deleting = false) }
        if (!delete) return
        waiting?.cancel()
        waiting = null
        launch {
            when (val result = notes.delete(place)) {
                is AppResult.Success -> {
                    // The field is emptied with the note, so closing the page keeps nothing in its place.
                    onDevice = null
                    setState { copy(text = "", kept = false, failed = null) }
                    sendEffect(NoteEffect.Back)
                }
                is AppResult.Failure ->
                    setState { copy(failed = NoteFailure.Delete, failedBy = causeOf(result.error)) }
            }
        }
    }

    /**
     * Follows the font of each page the ayahs of [note] are printed on, and waits for what each is now: its own
     * font, or the fallback. So a verse is drawn once, in the shape it has, and changes only when its font arrives
     * later.
     */
    private suspend fun follow(note: OpenNote?) {
        note?.verses.orEmpty().map { it.ayah.page }.distinct().map { page ->
            firstFonts.getOrPut(page) {
                CompletableDeferred<PageFont>().also { first ->
                    launch {
                        try {
                            look.font(page).collect { font ->
                                setState { copy(fonts = fonts + (page to font)) }
                                first.complete(font)
                            }
                        } finally {
                            // A following that ended before its first font is begun anew by the next reading.
                            if (!first.isCompleted) firstFonts.remove(page)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    companion object {
        /** How long after a key what is typed is kept on the device. */
        val KEEP_AFTER: Duration = 500.milliseconds
    }
}
