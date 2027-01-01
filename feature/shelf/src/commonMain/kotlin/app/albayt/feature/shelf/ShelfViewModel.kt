package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.CountBucket
import app.albayt.core.analytics.ScreenPart
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.analytics.ShelfItemKind
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.ShelfContent
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyQuestion
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.Job

/**
 * «المرجعيات» (design v10 Q1c, E1): the person's bookmarks, collections and notes, read from the device and
 * followed as they change. It is made when the index's third tab is first chosen, never before, so the index opens
 * as it did.
 *
 * Counted (tracking plan, Q6, Q13): a bookmark, a collection or a note opened from here (`shelf_open_item`), a
 * collection made here (`collection_create`), and the shelf's two dead ends, each once in a visit (`screen_state`
 * of `shelf`): that it cannot be read, and that nothing is kept on it. A visit lasts as long as this ViewModel,
 * which is as long as the index stays open under whatever is opened from it. Never which ayah or surah, and never
 * a collection's name or a note's words.
 */
class ShelfViewModel(
    private val shelf: Shelf,
    private val clock: AppClock,
    private val analytics: Analytics,
    private val door: StudyDoor? = null,
) : ScreenViewModel<ShelfUiState, ShelfIntent, ShelfEffect>(ShelfUiState(tools = door?.open == true)) {

    private var reading: Job? = null

    /** The dead ends this visit has said already: each is said once, however often it is met again. */
    private val deadEnds = mutableSetOf<ScreenStateCode>()

    init {
        read()
        door?.let { study -> launch { study.locked.collect { setState { copy(locked = it) } } } }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the shelf can be asked: the list is the point
    override fun handle(intent: ShelfIntent) = when (intent) {
        is ShelfIntent.OpenBookmark -> {
            analytics.log(AnalyticsEvent.ShelfOpenItem(ShelfItemKind.Bookmark))
            sendEffect(ShelfEffect.Navigate(MushafKey(verseKey = intent.first.toString())))
        }
        is ShelfIntent.OpenNote -> {
            analytics.log(AnalyticsEvent.ShelfOpenItem(ShelfItemKind.Note))
            val place = intent.place
            sendEffect(ShelfEffect.Navigate(NoteKey(place.surah, place.fromAyah, place.toAyah)))
        }
        is ShelfIntent.OpenCollection -> {
            analytics.log(AnalyticsEvent.ShelfOpenItem(ShelfItemKind.Collection))
            sendEffect(ShelfEffect.Navigate(CollectionKey(intent.id)))
        }
        ShelfIntent.OpenSearch -> sendEffect(ShelfEffect.Navigate(StudySearchStartKey))
        ShelfIntent.OpenCompare -> sendEffect(ShelfEffect.Navigate(StudyCompareKey()))
        ShelfIntent.OpenAlike -> sendEffect(ShelfEffect.Navigate(StudyAlikeKey))
        ShelfIntent.OpenMushaf -> sendEffect(ShelfEffect.Navigate(MushafKey()))
        is ShelfIntent.NewCollection -> setState {
            copy(naming = if (intent.asking) naming ?: TypedName() else null, question = "")
        }
        is ShelfIntent.NameTyped -> typed(intent.text)
        is ShelfIntent.QuestionTyped -> setState { copy(question = StudyQuestion.LIMIT.typed(intent.text)) }
        ShelfIntent.NameDone -> nameDone()
        ShelfIntent.Retry -> read()
    }

    /** Reads the shelf and follows it. A shelf that could not be read is read anew by «أعد المحاولة». */
    private fun read() {
        reading?.cancel()
        setState { copy(shelf = ScreenState.Loading) }
        reading = launch {
            shelf.content().collect { result ->
                val shown = when (result) {
                    is AppResult.Success -> ScreenState.fromData(result.value.shown()) { result.value.isEmpty }
                    is AppResult.Failure -> ScreenState.fromError(result.error)
                }
                setState { copy(shelf = shown) }
                countDeadEnd(shown)
            }
        }
    }

    /**
     * A shelf that cannot be read, and one with nothing on it, are the tab's dead ends. The shelf is on the phone,
     * so it never speaks of a connection: whatever kept it from being read is `error`.
     */
    private fun countDeadEnd(shown: ScreenState<ShelfShown>) {
        val state = when (shown) {
            is ScreenState.Error, is ScreenState.Offline -> ScreenStateCode.Error
            ScreenState.Empty -> ScreenStateCode.Empty
            is ScreenState.Content, ScreenState.Loading -> return
        }
        if (deadEnds.add(state)) analytics.log(AnalyticsEvent.ScreenState(ScreenPart.Shelf, state))
    }

    /** Each bookmark and each note with its day, as it is said now on the phone's own clock. */
    private fun ShelfContent.shown(): ShelfShown {
        val now = clock.now()
        return ShelfShown(
            collections = collections.map { ShelfStudy(it, KeptDay.of(it.changedAt, now, clock.timeZone)) },
            bookmarks = bookmarks.map { row ->
                val day = KeptDay.of(row.run.keptAt, now, clock.timeZone)
                ShelfBookmark(row.run.first, row.run.last, row.surahName, row.page, day)
            },
            notes = notes.map { row ->
                ShelfNote(row.place, row.surahName, row.firstLine, KeptDay.of(row.changedAt, now, clock.timeZone))
            },
            notedAyahs = notedAyahs,
            words = door?.open == true,
        )
    }

    /** The name as the field keeps it: no longer than a name may be, and said to be taken when a collection has it. */
    private fun typed(text: String) {
        setState {
            if (naming == null) return@setState this
            val name = CollectionNames.typed(text)
            copy(naming = TypedName(name, taken = collections().any { CollectionNames.same(it.name.orEmpty(), name) }))
        }
    }

    /**
     * The study is made, empty, and its card comes first; where the study is open it begins there and then. A name
     * taken meanwhile keeps the sheet, and so does one that could not be kept, with why.
     */
    private fun nameDone() {
        val name = currentState.naming?.takeIf { it.usable } ?: return
        write(onFailed = { cause -> setState { copy(naming = naming?.copy(failed = cause)) } }) {
            val made = shelf.create(name.text, currentState.question)
            if (made == null) {
                setState { copy(naming = naming?.copy(taken = true)) }
            } else {
                analytics.log(AnalyticsEvent.CollectionCreate(bucket(made.many)))
                setState { copy(naming = null, question = "") }
                if (currentState.tools) sendEffect(ShelfEffect.Navigate(CollectionKey(made.id)))
            }
        }
    }

    private fun ShelfUiState.collections(): List<VerseCollection> =
        this.shelf.dataOrNull?.collections.orEmpty().map { it.collection }

    /** How many collections the person has, as the tracking plan counts them. */
    private fun bucket(count: Int): CountBucket = when {
        count <= 1 -> CountBucket.One
        count <= FEW_COLLECTIONS -> CountBucket.TwoToFive
        else -> CountBucket.SixOrMore
    }

    private companion object {
        const val FEW_COLLECTIONS = 5
    }
}
