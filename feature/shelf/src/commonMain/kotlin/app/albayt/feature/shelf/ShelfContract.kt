package app.albayt.feature.shelf

import app.albayt.core.common.Cause
import app.albayt.core.domain.CollectionNames
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * A row of «علاماتي» (design v10 Q1c): the ayahs [first] to [last] of the surah [surahName], one ayah when they are
 * the same; the [page] the first is printed on; and the [day] they were kept, as it is said today.
 */
data class ShelfBookmark(
    val first: AyahKey,
    val last: AyahKey,
    val surahName: String,
    val page: Int,
    val day: KeptDay,
)

/**
 * A row of «ملاحظاتي»: the note's [place] in the surah [surahName], the note's [firstLine], and the [day] it last
 * changed, as it is said today.
 */
data class ShelfNote(val place: NotePlace, val surahName: String, val firstLine: String, val day: KeptDay)

/** A card of «دراساتي»: the study, and the [day] it was last worked on, as it is said today. */
data class ShelfStudy(val collection: VerseCollection, val day: KeptDay)

/**
 * What the shelf shows while something is kept: the [collections], the last worked on first; the [bookmarks], the last
 * kept first; and the [notes], the last changed first, which stand on [notedAyahs] different ayahs in all.
 * [words] is whether a card says how many words its study gathers from: not where «دراسة» is closed.
 */
data class ShelfShown(
    val collections: List<ShelfStudy>,
    val bookmarks: List<ShelfBookmark>,
    val notes: List<ShelfNote> = emptyList(),
    val notedAyahs: Int = 0,
    val words: Boolean = false,
)

/**
 * A name being typed for a collection, and whether another of the person's collections is [taken] by it already.
 * [failed] is why it could not be kept when it was last asked for; the next letter typed takes that away.
 */
data class TypedName(val text: String = "", val taken: Boolean = false, val failed: Cause? = null) {
    /** Whether the name can be kept: something of it shows, and no other collection has it. */
    val usable: Boolean get() = !taken && CollectionNames.kept(text) != null
}

/**
 * «المرجعيات» (design v10 Q1c; empty, E1): [shelf] is what is kept, `Empty` while nothing is; [naming] is the name
 * being typed for a new study while «جديدة» asks for it, with the [question] it asks, and null while it does not.
 * [tools], «أدوات الدراسة» is shown: this version has the study; [locked], its rows are there and the house has closed
 * them for this person (Q8L).
 */
data class ShelfUiState(
    val shelf: ScreenState<ShelfShown> = ScreenState.Loading,
    val naming: TypedName? = null,
    val question: String = "",
    val tools: Boolean = false,
    val locked: Boolean = false,
) : UiState

sealed interface ShelfIntent : UiIntent {
    /** A bookmark's row: the Mushaf opens at its first ayah. */
    data class OpenBookmark(val first: AyahKey) : ShelfIntent

    /** A note's row: its page opens. */
    data class OpenNote(val place: NotePlace) : ShelfIntent

    /** A collection's card. */
    data class OpenCollection(val id: String) : ShelfIntent

    /** «بحث متقدم» of «أدوات الدراسة»: where it starts (Q7a). */
    data object OpenSearch : ShelfIntent

    /** «قارن كلمتين» (Q7e) and «الآيات المتشابهة», the two tools under it. */
    data object OpenCompare : ShelfIntent
    data object OpenAlike : ShelfIntent

    /** «افتح المصحف» of the empty shelf: where the reading was left, or its first page. */
    data object OpenMushaf : ShelfIntent

    /** «جديدة», and leaving its sheet without making anything. */
    data class NewCollection(val asking: Boolean) : ShelfIntent
    data class NameTyped(val text: String) : ShelfIntent

    /** The question the new study asks, where the study is open. */
    data class QuestionTyped(val text: String) : ShelfIntent

    /** «أضف», or the keyboard's done key. */
    data object NameDone : ShelfIntent
    data object Retry : ShelfIntent
}

sealed interface ShelfEffect : UiEffect {
    data class Navigate(val key: AppNavKey) : ShelfEffect
}
