package app.albayt.feature.shelf

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CollectionCardLine
import app.albayt.core.designsystem.component.CollectionCardWords
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.ShelfBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_ayah_run
import app.albayt.feature.shelf.resources.shelf_ayahs_few
import app.albayt.feature.shelf.resources.shelf_ayahs_many
import app.albayt.feature.shelf.resources.shelf_ayahs_one
import app.albayt.feature.shelf.resources.shelf_ayahs_other
import app.albayt.feature.shelf.resources.shelf_ayahs_two
import app.albayt.feature.shelf.resources.shelf_ayahs_zero
import app.albayt.feature.shelf.resources.shelf_bookmarks
import app.albayt.feature.shelf.resources.shelf_collection_add
import app.albayt.feature.shelf.resources.shelf_collection_new
import app.albayt.feature.shelf.resources.shelf_collections
import app.albayt.feature.shelf.resources.shelf_empty_body
import app.albayt.feature.shelf.resources.shelf_empty_title
import app.albayt.feature.shelf.resources.shelf_error
import app.albayt.feature.shelf.resources.shelf_new
import app.albayt.feature.shelf.resources.shelf_no_bookmarks
import app.albayt.feature.shelf.resources.shelf_no_collections
import app.albayt.feature.shelf.resources.shelf_open_mushaf
import app.albayt.feature.shelf.resources.shelf_page
import app.albayt.feature.shelf.resources.shelf_retry
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * The shelf's list, for the screen that shows it among its own lines: قُرآن's index, whose third tab it is (design
 * v10 Q1c). [rows] are its lines, each an item of that screen's list, so only those on screen are built; [sheets] is
 * what it opens over that screen, which draws them over everything of its own.
 */
@Stable
class ShelfList internal constructor(val rows: LazyListScope.() -> Unit, val sheets: @Composable () -> Unit)

/**
 * The shelf with its ViewModel and navigation. The screen that shows it calls this only once the shelf is asked for
 * (the tab is chosen): nothing of the shelf is made, read or drawn before that.
 */
@Composable
fun shelfList(navigator: Navigator, viewModel: ShelfViewModel = koinViewModel()): ShelfList {
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ShelfEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    val blocks = rememberLoadingBlocksShown(state.shelf is ScreenState.Loading)
    return shelfList(state, blocks, viewModel::onIntent, motion.reduceMotion)
}

/** The shelf's list for a [state], stateless. [blocks] is whether the grey blocks of a wait are shown yet. */
@Composable
internal fun shelfList(
    state: ShelfUiState,
    blocks: Boolean,
    onIntent: (ShelfIntent) -> Unit,
    reducedMotion: Boolean = false,
): ShelfList {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    return ShelfList(
        rows = { shelfRows(state, blocks, format, onIntent) },
        sheets = { ShelfSheets(state, format, onIntent, reducedMotion) },
    )
}

/**
 * The shelf's lines (design v10 Q1c): «مجموعاتي للدراسة» with «جديدة» and the collections as cards, two to a line,
 * then «علاماتي» and the bookmarks as one list. With nothing kept, the empty shelf's words and «افتح المصحف» (E1).
 * While it is read, grey blocks once the wait has lasted; if it cannot be read, that is said with «أعد المحاولة».
 *
 * The board's chips are not drawn: only «الكل» is on it, and no document says what the others would show. Nor are
 * the rows of «ادرس» and the «الكل» beside «علاماتي»: their places are not built (docs/specs/screens.md).
 */
private fun LazyListScope.shelfRows(
    state: ShelfUiState,
    blocks: Boolean,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
) {
    when (val shelf = state.shelf) {
        is ScreenState.Content -> kept(shelf.data, format, onIntent)
        ScreenState.Loading -> if (blocks) item(key = "shelf:blocks") { ShelfBlocks(Modifier.padding(top = Space.s10)) }
        ScreenState.Empty -> item(key = "shelf:empty") {
            EmptyState(
                title = stringResource(Res.string.shelf_empty_title),
                body = stringResource(Res.string.shelf_empty_body),
                action = stringResource(Res.string.shelf_open_mushaf),
                onAction = { onIntent(ShelfIntent.OpenMushaf) },
            )
        }
        // The shelf is on the phone: it never speaks of a connection.
        is ScreenState.Error, is ScreenState.Offline -> item(key = "shelf:error") {
            EmptyState(
                title = stringResource(Res.string.shelf_error),
                body = null,
                action = stringResource(Res.string.shelf_retry),
                onAction = { onIntent(ShelfIntent.Retry) },
            )
        }
    }
}

private fun LazyListScope.kept(shown: ShelfShown, format: AppFormatter, onIntent: (ShelfIntent) -> Unit) {
    item(key = "shelf:collections") {
        SectionHeader(
            title = stringResource(Res.string.shelf_collections),
            // The list keeps 10 from the tabs (the board's `.qlist`), over the heading's own room.
            modifier = Modifier.padding(top = Space.s10).sectionSpace(),
            link = stringResource(Res.string.shelf_new),
            onLink = { onIntent(ShelfIntent.NewCollection(asking = true)) },
            linkIcon = AppIcon.Add,
        )
    }
    if (shown.collections.isEmpty()) {
        item(key = "shelf:no-collections") { PartEmpty(stringResource(Res.string.shelf_no_collections)) }
    }
    items(shown.collections.chunked(CARDS_IN_LINE), key = { "shelf:c${it.first().id}" }, contentType = { CARDS }) {
        CollectionCardLine(
            first = card(it.first(), format, onIntent),
            second = it.getOrNull(1)?.let { second -> card(second, format, onIntent) },
            modifier = Modifier.padding(bottom = Space.cardGap),
        )
    }
    item(key = "shelf:bookmarks") {
        SectionHeader(stringResource(Res.string.shelf_bookmarks), Modifier.sectionSpace())
    }
    if (shown.bookmarks.isEmpty()) {
        item(key = "shelf:no-bookmarks") { PartEmpty(stringResource(Res.string.shelf_no_bookmarks)) }
    }
    val last = shown.bookmarks.lastIndex
    itemsIndexed(shown.bookmarks, { _, row -> "shelf:b${row.first}" }, { _, _ -> BOOKMARK }) { index, row ->
        RowListPart(first = index == 0, last = index == last) {
            ListRow(
                title = bookmarkTitle(row, format),
                subtitle = format.parts(
                    stringResource(Res.string.shelf_page, format.digits(row.page)),
                    keptDay(row.day, format),
                ),
                icon = AppIcon.Save,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(ShelfIntent.OpenBookmark(row.first)) },
            )
        }
    }
}

/** «البقرة ١٥٣», or for ayahs kept together «الملك ١ إلى ٥», as the board writes it. */
@Composable
private fun bookmarkTitle(row: ShelfBookmark, format: AppFormatter): String = if (row.first == row.last) {
    format.reference(row.surahName, row.first.ayah)
} else {
    val from = format.digits(row.first.ayah)
    stringResource(Res.string.shelf_ayah_run, row.surahName, from, format.digits(row.last.ayah))
}

@Composable
private fun card(
    collection: VerseCollection,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
): CollectionCardWords = CollectionCardWords(
    name = collection.name.orEmpty(),
    details = pluralString(Ayahs, collection.verseCount, format.digits(collection.verseCount)),
    onClick = { onIntent(ShelfIntent.OpenCollection(collection.id)) },
)

/**
 * One part of the shelf with nothing in it yet, while the other part has: one line that says what will stand here,
 * in `meta`, in line with the headings. The way to it is on the page already: «جديدة» for a collection, the Mushaf
 * for a bookmark.
 */
@Composable
private fun PartEmpty(text: String) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(start = Space.s20, end = Space.s20, bottom = Space.s8),
    )
}

/** «جديدة» asks for the new collection's name. */
@Composable
private fun ShelfSheets(
    state: ShelfUiState,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
    reducedMotion: Boolean,
) {
    NameSheet(
        name = state.naming,
        head = stringResource(Res.string.shelf_collection_new),
        button = stringResource(Res.string.shelf_collection_add),
        format = format,
        onTyped = { onIntent(ShelfIntent.NameTyped(it)) },
        onDone = { onIntent(ShelfIntent.NameDone) },
        onDismiss = { onIntent(ShelfIntent.NewCollection(asking = false)) },
        reducedMotion = reducedMotion,
    )
}

/** The room above and below a heading (the board's `.sec`). */
private fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)

/** «لا آيات»، «آية واحدة»، «آيتان»، «٧ آيات»، «١٢ آية». */
internal val Ayahs = Plural(
    Res.string.shelf_ayahs_zero,
    Res.string.shelf_ayahs_one,
    Res.string.shelf_ayahs_two,
    Res.string.shelf_ayahs_few,
    Res.string.shelf_ayahs_many,
    Res.string.shelf_ayahs_other,
)

private const val CARDS_IN_LINE = 2
private const val CARDS = "cards"
private const val BOOKMARK = "bookmark"
