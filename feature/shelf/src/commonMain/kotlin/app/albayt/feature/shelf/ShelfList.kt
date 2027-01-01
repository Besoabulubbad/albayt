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
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.ShelfBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.LockedRow
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.keptDay
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.problem
import app.albayt.core.ui.studyHolds
import app.albayt.core.ui.words
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_ayah_run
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
import app.albayt.feature.shelf.resources.shelf_no_notes
import app.albayt.feature.shelf.resources.shelf_noted_few
import app.albayt.feature.shelf.resources.shelf_noted_many
import app.albayt.feature.shelf.resources.shelf_noted_one
import app.albayt.feature.shelf.resources.shelf_noted_other
import app.albayt.feature.shelf.resources.shelf_noted_two
import app.albayt.feature.shelf.resources.shelf_noted_zero
import app.albayt.feature.shelf.resources.shelf_notes
import app.albayt.feature.shelf.resources.shelf_notes_few
import app.albayt.feature.shelf.resources.shelf_notes_many
import app.albayt.feature.shelf.resources.shelf_notes_on
import app.albayt.feature.shelf.resources.shelf_notes_one
import app.albayt.feature.shelf.resources.shelf_notes_other
import app.albayt.feature.shelf.resources.shelf_notes_two
import app.albayt.feature.shelf.resources.shelf_notes_yours
import app.albayt.feature.shelf.resources.shelf_notes_zero
import app.albayt.feature.shelf.resources.shelf_open_mushaf
import app.albayt.feature.shelf.resources.shelf_page
import app.albayt.feature.shelf.resources.shelf_retry
import app.albayt.feature.shelf.resources.shelf_tool_alike
import app.albayt.feature.shelf.resources.shelf_tool_alike_line
import app.albayt.feature.shelf.resources.shelf_tool_compare
import app.albayt.feature.shelf.resources.shelf_tool_compare_line
import app.albayt.feature.shelf.resources.shelf_tool_search
import app.albayt.feature.shelf.resources.shelf_tool_search_line
import app.albayt.feature.shelf.resources.shelf_tools
import org.jetbrains.compose.resources.StringResource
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
 * The shelf's lines (design v10 Q1c): «دراساتي» with «جديدة» and the studies as cards, two to a line,
 * then «علاماتي» and the bookmarks as one list, then «ملاحظاتي» and the notes as one list. With nothing kept, the
 * empty shelf's words and «افتح المصحف» (E1).
 * While it is read, grey blocks once the wait has lasted; if it cannot be read, that is said with «أعد المحاولة».
 *
 * Where the study is open, «أدوات الدراسة» stands after the studies, and under the words of an empty shelf too. Its
 * rows are drawn as the places they open are built (docs/specs/screens/study.md).
 */
private fun LazyListScope.shelfRows(
    state: ShelfUiState,
    blocks: Boolean,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
) {
    when (val shelf = state.shelf) {
        is ScreenState.Content -> kept(shelf.data, state, format, onIntent)
        ScreenState.Loading -> if (blocks) item(key = "shelf:blocks") { ShelfBlocks(Modifier.padding(top = Space.s10)) }
        ScreenState.Empty -> {
            item(key = "shelf:empty") {
                EmptyState(
                    title = stringResource(Res.string.shelf_empty_title),
                    body = stringResource(Res.string.shelf_empty_body),
                    action = stringResource(Res.string.shelf_open_mushaf),
                    onAction = { onIntent(ShelfIntent.OpenMushaf) },
                )
            }
            if (state.tools) tools(state.locked, onIntent)
        }
        // The shelf is on the phone: it never speaks of a connection.
        is ScreenState.Error, is ScreenState.Offline -> item(key = "shelf:error") {
            EmptyState(
                title = stringResource(Res.string.shelf_error),
                body = shelf.problem()?.words()?.body,
                action = stringResource(Res.string.shelf_retry),
                onAction = { onIntent(ShelfIntent.Retry) },
            )
        }
    }
}

/**
 * «أدوات الدراسة» (Q1c): the three ways to gather ayahs that begin with no ayah; [locked], each with its lock (Q8L).
 */
private fun LazyListScope.tools(locked: Boolean, onIntent: (ShelfIntent) -> Unit) {
    item(key = "shelf:tools") { SectionHeader(stringResource(Res.string.shelf_tools), Modifier.sectionSpace()) }
    item(key = "shelf:tools-rows") {
        RowList(Modifier.padding(bottom = Space.s8)) {
            Tool(locked, Res.string.shelf_tool_search, Res.string.shelf_tool_search_line, AppIcon.SearchOptions) {
                onIntent(ShelfIntent.OpenSearch)
            }
            Divider()
            Tool(locked, Res.string.shelf_tool_compare, Res.string.shelf_tool_compare_line, AppIcon.Compare) {
                onIntent(ShelfIntent.OpenCompare)
            }
            Divider()
            Tool(locked, Res.string.shelf_tool_alike, Res.string.shelf_tool_alike_line, AppIcon.Alike) {
                onIntent(ShelfIntent.OpenAlike)
            }
        }
    }
}

@Composable
private fun Tool(locked: Boolean, title: StringResource, line: StringResource, icon: AppIcon, onClick: () -> Unit) =
    if (locked) {
        LockedRow(stringResource(title), icon)
    } else {
        ListRow(
            title = stringResource(title),
            subtitle = stringResource(line),
            icon = icon,
            trailing = RowTrailing.Chevron,
            onClick = onClick,
        )
    }

private fun LazyListScope.kept(
    shown: ShelfShown,
    state: ShelfUiState,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
) {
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
        item(key = "shelf:no-collections") { PartLine(stringResource(Res.string.shelf_no_collections)) }
    }
    val lines = shown.collections.chunked(CARDS_IN_LINE)
    items(lines, key = { "shelf:c${it.first().collection.id}" }, contentType = { CARDS }) {
        CollectionCardLine(
            first = card(it.first(), shown, format, onIntent),
            second = it.getOrNull(1)?.let { second -> card(second, shown, format, onIntent) },
            modifier = Modifier.padding(bottom = Space.cardGap),
        )
    }
    if (state.tools) tools(state.locked, onIntent)
    item(key = "shelf:bookmarks") {
        SectionHeader(stringResource(Res.string.shelf_bookmarks), Modifier.sectionSpace())
    }
    if (shown.bookmarks.isEmpty()) {
        item(key = "shelf:no-bookmarks") { PartLine(stringResource(Res.string.shelf_no_bookmarks)) }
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
    notes(shown, format, onIntent)
}

/**
 * «ملاحظاتي», the shelf's third part: one line that says how many notes stand on how many ayahs, in the board's
 * words for it (Q1c: «٧ ملاحظات على ٥ آيات ، لك وحدك»), then the notes as one list, the last changed first: the
 * note's icon, its place («البقرة ١٥٣», or «الملك ١ إلى ٥» for a run), the note's first line, cut to one line, and
 * under it the day it last changed. A row opens the note's page.
 */
private fun LazyListScope.notes(shown: ShelfShown, format: AppFormatter, onIntent: (ShelfIntent) -> Unit) {
    item(key = "shelf:notes") {
        SectionHeader(stringResource(Res.string.shelf_notes), Modifier.padding(top = Space.s8).sectionSpace())
    }
    if (shown.notes.isEmpty()) {
        item(key = "shelf:no-notes") { PartLine(stringResource(Res.string.shelf_no_notes)) }
        return
    }
    item(key = "shelf:notes-count") {
        val count = shown.notes.size
        PartLine(
            format.parts(
                stringResource(
                    Res.string.shelf_notes_on,
                    pluralString(NotesCounted, count, format.digits(count)),
                    pluralString(AyahsNoted, shown.notedAyahs, format.digits(shown.notedAyahs)),
                ),
                stringResource(Res.string.shelf_notes_yours),
            ),
        )
    }
    val last = shown.notes.lastIndex
    itemsIndexed(shown.notes, { _, row -> "shelf:n${row.place}" }, { _, _ -> NOTE }) { index, row ->
        RowListPart(first = index == 0, last = index == last) {
            ListRow(
                title = placeTitle(row.place, row.surahName, format),
                subtitle = format.written(row.firstLine),
                icon = AppIcon.Note,
                trailing = RowTrailing.Chevron,
                note = keptDay(row.day, format),
                subtitleOnOneLine = true,
                onClick = { onIntent(ShelfIntent.OpenNote(row.place)) },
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
    stringResource(Res.string.shelf_ayah_run, format.surah(row.surahName), from, format.digits(row.last.ayah))
}

@Composable
private fun card(
    study: ShelfStudy,
    shown: ShelfShown,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
): CollectionCardWords = CollectionCardWords(
    name = study.collection.name.orEmpty(),
    details = if (shown.words) {
        studyHolds(study.collection, format)
    } else {
        studyHolds(0, study.collection.verseCount, format)
    },
    day = keptDay(study.day, format),
    onClick = { onIntent(ShelfIntent.OpenCollection(study.collection.id)) },
)

/**
 * One line under a part's heading, in `meta`, in line with the headings. For a part with nothing in it yet, while
 * another part has, it says what will stand here: the way to it is on the page already, «جديدة» for a collection,
 * the Mushaf for a bookmark and for a note. For the notes it says how many there are.
 */
@Composable
private fun PartLine(text: String) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(start = Space.s20, end = Space.s20, bottom = Space.s8),
    )
}

/** «جديدة» asks for the new study's name, and where the study is open for the question it asks. */
@Composable
private fun ShelfSheets(
    state: ShelfUiState,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
    reducedMotion: Boolean,
) {
    if (state.tools) {
        NewStudySheet(state.naming, state.question, format, onIntent, reducedMotion)
        return
    }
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

/** «ملاحظة واحدة»، «ملاحظتان»، «٧ ملاحظات»، «١٢ ملاحظة». */
private val NotesCounted = Plural(
    Res.string.shelf_notes_zero,
    Res.string.shelf_notes_one,
    Res.string.shelf_notes_two,
    Res.string.shelf_notes_few,
    Res.string.shelf_notes_many,
    Res.string.shelf_notes_other,
)

/** The ayahs after «على»: «آية واحدة»، «آيتين»، «٥ آيات»، «١٢ آية». */
private val AyahsNoted = Plural(
    Res.string.shelf_noted_zero,
    Res.string.shelf_noted_one,
    Res.string.shelf_noted_two,
    Res.string.shelf_noted_few,
    Res.string.shelf_noted_many,
    Res.string.shelf_noted_other,
)

private const val CARDS_IN_LINE = 2
private const val CARDS = "cards"
private const val BOOKMARK = "bookmark"
private const val NOTE = "note"
