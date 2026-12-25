package app.albayt.feature.shelf

import app.albayt.core.domain.CollectionNames
import app.albayt.core.model.AyahKey
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.AppNavKey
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

/** What the shelf shows while something is kept: the [collections], the last made first, and the [bookmarks]. */
data class ShelfShown(val collections: List<VerseCollection>, val bookmarks: List<ShelfBookmark>)

/** A name being typed for a collection, and whether another of the person's collections is [taken] by it already. */
data class TypedName(val text: String = "", val taken: Boolean = false) {
    /** Whether the name can be kept: something of it shows, and no other collection has it. */
    val usable: Boolean get() = !taken && CollectionNames.kept(text) != null
}

/**
 * «المرجعيات» (design v10 Q1c; empty, E1): [shelf] is what is kept, `Empty` while nothing is; [naming] is the name
 * being typed for a new collection while «جديدة» asks for it, and null while it does not.
 */
data class ShelfUiState(
    val shelf: ScreenState<ShelfShown> = ScreenState.Loading,
    val naming: TypedName? = null,
) : UiState

sealed interface ShelfIntent : UiIntent {
    /** A bookmark's row: the Mushaf opens at its first ayah. */
    data class OpenBookmark(val first: AyahKey) : ShelfIntent

    /** A collection's card. */
    data class OpenCollection(val id: String) : ShelfIntent

    /** «افتح المصحف» of the empty shelf: where the reading was left, or its first page. */
    data object OpenMushaf : ShelfIntent

    /** «جديدة», and leaving its sheet without making anything. */
    data class NewCollection(val asking: Boolean) : ShelfIntent
    data class NameTyped(val text: String) : ShelfIntent

    /** «أضف», or the keyboard's done key. */
    data object NameDone : ShelfIntent
    data object Retry : ShelfIntent
}

sealed interface ShelfEffect : UiEffect {
    data class Navigate(val key: AppNavKey) : ShelfEffect
}
