package app.albayt.feature.shelf

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppResult
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

/**
 * One collection opened (design v10 Q9; docs/specs/screens.md, "«المرجعيات»"): its ayahs, followed as they change,
 * and what the person does with it: move an ayah one place, take one out, rename the collection, delete it.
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
 */
class CollectionViewModel(
    private val id: String,
    private val shelf: Shelf,
    private val look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<CollectionUiState, CollectionIntent, CollectionEffect>(CollectionUiState()) {

    private var reading: Job? = null

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    /** Each page whose font is followed, with the first font it was given. */
    private val firstFonts = mutableMapOf<Int, CompletableDeferred<PageFont>>()

    private var closed = false

    /** The dead ends this visit has said already: each is said once, however often it is met again. */
    private val deadEnds = mutableSetOf<ScreenStateCode>()

    init {
        viewModelScope.launch {
            look.form.collect { form ->
                // The fonts first, so the ayahs change their form once.
                if (form == TextForm.Printed) follow(currentState.collection.dataOrNull)
                setState { copy(form = form) }
                formRead.complete(Unit)
            }
        }
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: CollectionIntent) = when (intent) {
        CollectionIntent.Back -> sendEffect(CollectionEffect.Back)
        CollectionIntent.Retry -> read()
        is CollectionIntent.OpenAyah ->
            sendEffect(CollectionEffect.Navigate(MushafKey(verseKey = intent.key.toString())))
        is CollectionIntent.OpenNote -> {
            setState { copy(verseMenu = null) }
            sendEffect(CollectionEffect.Navigate(NoteKey(intent.key.surah, intent.key.ayah, intent.key.ayah)))
        }
        CollectionIntent.OpenMushaf -> sendEffect(CollectionEffect.Navigate(MushafKey()))
        is CollectionIntent.Menu -> setState { copy(menu = intent.open) }
        is CollectionIntent.VerseMenu -> setState { copy(verseMenu = intent.key) }
        is CollectionIntent.Move -> {
            setState { copy(verseMenu = null) }
            launch { shelf.move(id, intent.key, intent.down) }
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

    /** Reads the collection and follows it. One that could not be read is read anew by «أعد المحاولة». */
    private fun read() {
        reading?.cancel()
        setState { copy(collection = ScreenState.Loading) }
        reading = viewModelScope.launch {
            formRead.await()
            shelf.collection(id).collect { result ->
                when (result) {
                    is AppResult.Success -> show(result.value)
                    is AppResult.Failure -> {
                        setState { copy(collection = ScreenState.fromError(result.error)) }
                        countDeadEnd(ScreenStateCode.Error)
                    }
                }
            }
        }
    }

    private suspend fun show(collection: OpenCollection?) {
        if (collection == null) {
            if (!closed) sendEffect(CollectionEffect.Back)
            closed = true
            return
        }
        if (currentState.form == TextForm.Printed) follow(collection)
        setState { copy(collection = ScreenState.Content(collection)) }
        // With no ayah the page shows its empty words and «افتح المصحف»: a dead end, whoever emptied it.
        if (collection.verses.isEmpty()) countDeadEnd(ScreenStateCode.Empty)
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
                    viewModelScope.launch {
                        look.font(page).collect { font ->
                            setState { copy(fonts = fonts + (page to font)) }
                            first.complete(font)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    /** «احذف»: the collection goes, and its page closes when it is seen to be gone. */
    private fun answerDelete(delete: Boolean) {
        setState { copy(deleting = false) }
        if (delete) launch { shelf.delete(id) }
    }

    private fun answerRemove(remove: Boolean) {
        val key: AyahKey? = currentState.removing
        setState { copy(removing = null) }
        if (remove && key != null) launch { shelf.remove(id, key) }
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
        launch {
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

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
