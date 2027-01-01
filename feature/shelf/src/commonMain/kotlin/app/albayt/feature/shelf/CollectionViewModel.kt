package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.ShellLines
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll

/**
 * One study opened (design v10 Q9, Q9b; docs/specs/screens/study.md): its words and its ayahs, followed as they
 * change, and what the person does with it: go on with a word's places, move an ayah one place, take one out, rename
 * the study, delete it. Where «دراسة» is closed ([StudyDoor]) it has only its ayahs.
 *
 * - Its ayahs are drawn in the form chosen in الإعدادات ([VerseListLook], ADR 0050); for «رسم المصحف» the font of
 *   each ayah's page is in hand before the ayah is shown, so a verse is drawn once.
 * - An ayah that has a note of its own shows the note's first line under it; a press on the line, or «ملاحظة» in
 *   the ayah's menu, opens the note's page. The note is the ayah's, not the collection's.
 * - A collection that is no longer there (it was deleted, here or before the app was killed) closes its page.
 * - Taking an ayah out and deleting the collection each ask first. Neither takes a bookmark off.
 *
 * Counted (tracking plan, Q13): a collection that cannot be read, and one that shows with no ayah in it, each once
 * in a visit (`screen_state`). Nothing about a collection's name, its ayahs, or what is done with them.
 *
 * What goes wrong (docs/specs/errors.md, versions 1 and 6). A collection that cannot be read is said with its cause's
 * line and «أعد المحاولة». Work of this page that throws what nothing caught ends the page the same way, as something
 * the app did not expect, and «أعد المحاولة» reads the collection anew. What the person asked to change and could not
 * be kept leaves the page as it is: a new name stays in its sheet with why, and the rest is said by the shell.
 */
class CollectionViewModel(
    private val id: String,
    private val shelf: Shelf,
    private val look: VerseListLook,
    private val analytics: Analytics,
    door: StudyDoor? = null,
) : ScreenViewModel<CollectionUiState, CollectionIntent, CollectionEffect>(
    CollectionUiState(words = door?.open == true),
) {

    private var reading: Job? = null

    /** The following of the chosen form, which the ayahs wait for. */
    private var following: Job? = null

    /** How many times in a row the page has failed: the second says more than the first. */
    private var failures = 0

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    /** Each page whose font is followed, with the first font it was given. */
    private val firstFonts = mutableMapOf<Int, CompletableDeferred<PageFont>>()

    /** The study has been shown in this visit: its part is the person's from then on. */
    private var opened = false
    private var closed = false

    /** The person pressed «احذف» on this page. */
    private var deletedHere = false

    /** The dead ends this visit has said already: each is said once, however often it is met again. */
    private val deadEnds = mutableSetOf<ScreenStateCode>()

    init {
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: CollectionIntent) {
        when (intent) {
            CollectionIntent.Back -> sendEffect(CollectionEffect.Back)
            CollectionIntent.Retry -> read()
            is CollectionIntent.OpenAyah ->
                sendEffect(CollectionEffect.Navigate(MushafKey(verseKey = intent.key.toString())))
            is CollectionIntent.Show -> setState { copy(part = intent.part) }
            is CollectionIntent.OpenWord -> openWord(intent.word)
            CollectionIntent.AddWord -> sendEffect(CollectionEffect.Navigate(MushafSearchKey()))
            is CollectionIntent.OpenNote -> {
                setState { copy(verseMenu = null) }
                sendEffect(CollectionEffect.Navigate(NoteKey(intent.key.surah, intent.key.ayah, intent.key.ayah)))
            }
            CollectionIntent.OpenMushaf -> sendEffect(CollectionEffect.Navigate(MushafKey()))
            is CollectionIntent.Menu -> setState { copy(menu = intent.open) }
            is CollectionIntent.VerseMenu -> setState { copy(verseMenu = intent.key) }
            is CollectionIntent.Move -> {
                setState { copy(verseMenu = null) }
                write(onFailed = ::overThePage) { shelf.move(id, intent.key, intent.down) }
            }
            is CollectionIntent.AskRemove -> setState { copy(verseMenu = null, removing = intent.key) }
            is CollectionIntent.AnswerRemove -> answerRemove(intent.remove)
            is CollectionIntent.Rename -> setState {
                val name = collection.dataOrNull?.name
                copy(menu = false, renaming = if (intent.asking && name != null) TypedName(name) else null)
            }
            is CollectionIntent.NameTyped -> typed(intent.text)
            CollectionIntent.NameDone -> nameDone()
            CollectionIntent.AskDelete -> setState { copy(menu = false, deleting = true) }
            is CollectionIntent.AnswerDelete -> answerDelete(intent.delete)
        }
    }

    /**
     * Reads the collection and follows it, in the form the person chose. One that could not be read is read anew by
     * «أعد المحاولة». Both are reading, which can be done twice with no harm, so each is tried once more by itself
     * before the page says that it failed.
     */
    private fun read() {
        reading?.cancel()
        setState { copy(collection = ScreenState.Loading, problem = null) }
        if (following?.isActive != true) {
            following = launch(twiceIsSafe = true) {
                look.form.collect { form ->
                    // The fonts first, so the ayahs change their form once.
                    if (form == TextForm.Printed) follow(currentState.collection.dataOrNull)
                    setState { copy(form = form) }
                    formRead.complete(Unit)
                }
            }
        }
        reading = launch(twiceIsSafe = true) {
            formRead.await()
            shelf.collection(id).collect { result ->
                when (result) {
                    is AppResult.Success -> show(result.value)
                    is AppResult.Failure -> {
                        fail(ScreenState.fromError(result.error), Problem.of(result.error, again()))
                        analytics.problem(result.error, ProblemPart.Shelf)
                    }
                }
            }
        }
    }

    private fun again() = failures > 0

    /** The page cannot show the collection: it says why, in the cause's own line, and counts the dead end. */
    private fun fail(state: ScreenState<OpenCollection>, problem: Problem) {
        setState { copy(collection = state, problem = problem) }
        failures++
        countDeadEnd(ScreenStateCode.Error)
    }

    /** What nothing caught, in any work of this page: the page says so, and «أعد المحاولة» reads it anew. */
    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again()))
        analytics.problem(cause, ProblemPart.Shelf)
    }

    private suspend fun show(collection: OpenCollection?) {
        if (collection == null) {
            if (!closed) {
                sendEffect(CollectionEffect.Back)
                // The person who deleted it here knows; whoever finds it gone is told, on the page it returns to.
                if (!deletedHere) ShellLines.say(NamedLine.CollectionGone)
            }
            closed = true
            return
        }
        if (currentState.form == TextForm.Printed) follow(collection)
        failures = 0
        // Chosen once, as the page opens: a word put in from its own page does not turn this one.
        val opens = if (words(collection)) StudyPart.Words else StudyPart.Ayahs
        val part = if (opened) currentState.part else opens
        opened = true
        setState { copy(collection = ScreenState.Content(collection), part = part, problem = null) }
        // With nothing in it the page shows its empty words and «افتح المصحف»: a dead end, whoever emptied it.
        if (collection.verses.isEmpty() && !words(collection)) countDeadEnd(ScreenStateCode.Empty)
    }

    /**
     * Follows the font of each page the ayahs of [collection] are printed on, and waits for what each is now: its
     * own font, or the fallback. So a verse is drawn once, in the shape it has, and changes only when its font
     * arrives later.
     */
    private suspend fun follow(collection: OpenCollection?) {
        collection?.verses.orEmpty().map { it.ayah.page }.distinct().map { page ->
            firstFonts.getOrPut(page) {
                CompletableDeferred<PageFont>().also { first ->
                    launch {
                        look.font(page).collect { font ->
                            setState { copy(fonts = fonts + (page to font)) }
                            first.complete(font)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    private fun words(collection: OpenCollection) = currentState.words && collection.words.isNotEmpty()

    /**
     * A word's places one by one, from where this study's walk stopped; the page of a word, or of a search, that has
     * only one.
     */
    private fun openWord(row: StudyWordRow) {
        val word = row.word
        val key = when {
            row.places > 1 -> StudyWalkKey(word.code, studyId = id)
            word is StudyWord.Search -> StudyFoundKey(word.search.code)
            else -> StudyWordKey(word.code)
        }
        sendEffect(CollectionEffect.Navigate(key))
    }

    /** A change to the ayahs. The page still holds them when it fails, so the failure is said over it. */
    private fun overThePage(cause: Cause) = Problems.unanswered(cause)

    /** «احذف»: the collection goes, and its page closes when it is seen to be gone. */
    private fun answerDelete(delete: Boolean) {
        setState { copy(deleting = false) }
        if (!delete) return
        deletedHere = true
        write(onFailed = { cause ->
            deletedHere = false
            Problems.unanswered(cause)
        }) { shelf.delete(id) }
    }

    private fun answerRemove(remove: Boolean) {
        val key: AyahKey? = currentState.removing
        setState { copy(removing = null) }
        if (remove && key != null) write(onFailed = ::overThePage) { shelf.remove(id, key) }
    }

    /** The name as the field keeps it: no longer than a name may be, and said to be taken when another has it. */
    private fun typed(text: String) {
        setState {
            if (renaming == null) return@setState this
            val name = CollectionNames.typed(text)
            val others = collection.dataOrNull?.otherNames.orEmpty()
            copy(renaming = TypedName(name, taken = others.any { CollectionNames.same(it, name) }))
        }
    }

    /** «احفظ»: the collection takes the name. A name taken meanwhile keeps the sheet, and says so. */
    private fun nameDone() {
        val name = currentState.renaming?.takeIf { it.usable } ?: return
        write(onFailed = { cause -> setState { copy(renaming = renaming?.copy(failed = cause)) } }) {
            if (shelf.rename(id, name.text)) {
                setState { copy(renaming = null) }
            } else {
                setState { copy(renaming = renaming?.copy(taken = true)) }
            }
        }
    }

    /**
     * A collection that cannot be read, and one with no ayah in it, are dead ends: each is counted once in a visit,
     * however often it is tried again or shown again.
     */
    private fun countDeadEnd(state: ScreenStateCode) {
        if (deadEnds.add(state)) analytics.log(AnalyticsEvent.ScreenState(ScreenName.Collection, state))
    }
}
