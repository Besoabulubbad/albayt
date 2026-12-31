package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.RowNote
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.OpenCollection
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.problem
import app.albayt.core.ui.words
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_collection_empty_body
import app.albayt.feature.shelf.resources.shelf_collection_error
import app.albayt.feature.shelf.resources.shelf_collection_menu
import app.albayt.feature.shelf.resources.shelf_delete
import app.albayt.feature.shelf.resources.shelf_delete_body
import app.albayt.feature.shelf.resources.shelf_delete_title
import app.albayt.feature.shelf.resources.shelf_delete_yes
import app.albayt.feature.shelf.resources.shelf_empty_title
import app.albayt.feature.shelf.resources.shelf_move_down
import app.albayt.feature.shelf.resources.shelf_move_up
import app.albayt.feature.shelf.resources.shelf_note
import app.albayt.feature.shelf.resources.shelf_open_mushaf
import app.albayt.feature.shelf.resources.shelf_remove
import app.albayt.feature.shelf.resources.shelf_remove_body
import app.albayt.feature.shelf.resources.shelf_remove_title
import app.albayt.feature.shelf.resources.shelf_remove_yes
import app.albayt.feature.shelf.resources.shelf_rename
import app.albayt.feature.shelf.resources.shelf_rename_save
import app.albayt.feature.shelf.resources.shelf_verse_menu
import org.jetbrains.compose.resources.stringResource

/**
 * One collection opened, stateless (design v10 Q9, its lower part; docs/specs/screens.md, "«المرجعيات»"). The top bar
 * has back, the collection's name with how many ayahs it holds under it, and ⋮ for «أعد التسمية» and «احذف
 * المجموعة». Under it its ayahs, in the person's own order: each whole, in the form chosen in الإعدادات (ADR 0050),
 * with one line under it that says where it is, as a result of the search is drawn. A tap opens the Mushaf at the
 * ayah; the ⋮ at the row's end moves it one place or takes it out.
 *
 * While the collection is read, grey blocks stand in the shape of its rows once the wait has lasted (design answers
 * §24); a collection with no ayah says what will stand here, with «افتح المصحف»; one that cannot be read says so.
 */
@Composable
fun CollectionScreen(
    state: CollectionUiState,
    onIntent: (CollectionIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.collection is ScreenState.Loading)
    CollectionContent(state, blocks, onIntent, modifier, reducedMotion)
}

/** The page with its loading [blocks] shown or not: the wait before them is [CollectionScreen]'s. */
@Composable
internal fun CollectionContent(
    state: CollectionUiState,
    blocks: Boolean,
    onIntent: (CollectionIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val open = state.collection.dataOrNull
    // Each page's font is read once and held while the ayahs are on screen, not once for each row.
    val families = rememberPageFontFamilies(state.fonts.values)
    val look = remember(state.form, state.fonts, families) { VerseLook(state.form, state.fonts, families) }
    Box(modifier.fillMaxSize()) {
        Column {
            Head(open, format, onIntent)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.s16)) {
                rows(state, blocks, format, look, onIntent)
            }
        }
        if (open != null) Sheets(state, open, format, onIntent, reducedMotion)
    }
}

/** The head: back, the collection's name over how many ayahs it holds, and ⋮ once there is a collection to act on. */
@Composable
private fun Head(open: OpenCollection?, format: AppFormatter, onIntent: (CollectionIntent) -> Unit) {
    val menu = TopBarAction(
        icon = AppIcon.Menu,
        label = stringResource(Res.string.shelf_collection_menu),
        onClick = { onIntent(CollectionIntent.Menu(open = true)) },
    )
    TopBar(
        title = open?.name.orEmpty(),
        back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(CollectionIntent.Back) },
        actions = if (open != null) listOf(menu) else emptyList(),
        subtitle = open?.let { pluralString(Ayahs, it.verses.size, format.digits(it.verses.size)) },
    )
}

private fun LazyListScope.rows(
    state: CollectionUiState,
    blocks: Boolean,
    format: AppFormatter,
    look: VerseLook,
    onIntent: (CollectionIntent) -> Unit,
) {
    when (val collection = state.collection) {
        is ScreenState.Content -> if (collection.data.verses.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(Res.string.shelf_empty_title),
                    body = stringResource(Res.string.shelf_collection_empty_body),
                    action = stringResource(Res.string.shelf_open_mushaf),
                    onAction = { onIntent(CollectionIntent.OpenMushaf) },
                )
            }
        } else {
            items(collection.data.verses, key = { it.ayah.key.toString() }, contentType = { state.form }) { verse ->
                Verse(verse, collection.data.notes[verse.ayah.key], look, format, onIntent)
            }
        }
        ScreenState.Loading -> if (blocks) item(key = "blocks") { VerseRowBlocks() }
        // A collection is on the phone: it never speaks of a connection. One with no ayah is content, not this.
        // What could not be done, then why and what the person can do, then the one button (the board's U5).
        is ScreenState.Error, is ScreenState.Offline, ScreenState.Empty -> item(key = "error") {
            // A state that names no cause is something the app did not expect.
            val problem = state.problem ?: collection.problem() ?: Problem.of(Cause.Unexpected)
            val words = problem.words()
            EmptyState(
                title = stringResource(Res.string.shelf_collection_error),
                body = words?.body,
                action = words?.action(ProblemButton.Retry, ProblemButton.Back),
                onAction = {
                    onIntent(if (words?.button == ProblemButton.Back) CollectionIntent.Back else CollectionIntent.Retry)
                },
            )
        }
    }
}

/**
 * An ayah of the collection ([ListVerse]): a press opens the Mushaf at it; its ⋮ is a button of its own, «خيارات
 * البقرة ٤٥»; and where the ayah has a note of the person's own, the note's first line stands under it, a button of
 * its own that opens the note's page and is heard as «ملاحظة» and then the line.
 */
@Composable
private fun Verse(
    found: FoundAyah,
    note: String?,
    look: VerseLook,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    val key = found.ayah.key
    val reference = format.reference(found.surahName, key.ayah)
    val named = stringResource(Res.string.shelf_note)
    ListVerse(
        found = found,
        look = look,
        format = format,
        onClick = { onIntent(CollectionIntent.OpenAyah(key)) },
        menu = TextLink(stringResource(Res.string.shelf_verse_menu, reference)) {
            onIntent(CollectionIntent.VerseMenu(key))
        },
        note = note?.let { line ->
            RowNote(
                format.written(line),
                spoken = format.heard(listOf(named, line)),
            ) { onIntent(CollectionIntent.OpenNote(key)) }
        },
    )
}

/** What opens over the page: its two menus, the sheet that renames, and the two questions. */
@Composable
private fun Sheets(
    state: CollectionUiState,
    open: OpenCollection,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
    reducedMotion: Boolean,
) {
    MenuSheet(
        visible = state.menu,
        // Words alone: the design's icons have none for renaming (docs/design-requests.md, "Decided, not asked").
        items = listOf(
            MenuItem(null, stringResource(Res.string.shelf_rename)) {
                onIntent(CollectionIntent.Rename(asking = true))
            },
            MenuItem(null, stringResource(Res.string.shelf_delete)) { onIntent(CollectionIntent.AskDelete) },
        ),
        onDismiss = { onIntent(CollectionIntent.Menu(open = false)) },
        reducedMotion = reducedMotion,
    )
    VerseMenuSheet(state.verseMenu, open, onIntent, reducedMotion)
    NameSheet(
        name = state.renaming,
        head = stringResource(Res.string.shelf_rename),
        button = stringResource(Res.string.shelf_rename_save),
        format = format,
        onTyped = { onIntent(CollectionIntent.NameTyped(it)) },
        onDone = { onIntent(CollectionIntent.NameDone) },
        onDismiss = { onIntent(CollectionIntent.Rename(asking = false)) },
        reducedMotion = reducedMotion,
    )
    Question(
        visible = state.deleting,
        title = stringResource(Res.string.shelf_delete_title, open.name),
        text = stringResource(Res.string.shelf_delete_body),
        yes = stringResource(Res.string.shelf_delete_yes),
        onAnswer = { onIntent(CollectionIntent.AnswerDelete(it)) },
        reducedMotion = reducedMotion,
    )
    val removing = lastOf(state.removing?.let { key -> open.verses.firstOrNull { it.ayah.key == key } })
    Question(
        visible = state.removing != null,
        title = removing?.let { verse ->
            stringResource(Res.string.shelf_remove_title, format.reference(verse.surahName, verse.ayah.key.ayah))
        }.orEmpty(),
        text = stringResource(Res.string.shelf_remove_body),
        yes = stringResource(Res.string.shelf_remove_yes),
        onAnswer = { onIntent(CollectionIntent.AnswerRemove(it)) },
        reducedMotion = reducedMotion,
    )
}

/**
 * The menu of an ayah's row: «ملاحظة», which opens the ayah's note to write or go on writing; «حرّك لأعلى» unless
 * it is the first, «حرّك لأسفل» unless it is the last; and «أزل من المجموعة». Moving is by the menu and not by a
 * pull on the row: it works the same for a finger and a screen reader.
 */
@Composable
private fun VerseMenuSheet(
    key: AyahKey?,
    open: OpenCollection,
    onIntent: (CollectionIntent) -> Unit,
    reducedMotion: Boolean,
) {
    // What the menu showed stays in it while it leaves, also once its ayah has moved or gone.
    val items = lastOf(key?.let { verseMenu(it, open, onIntent) }).orEmpty()
    MenuSheet(
        visible = key != null,
        items = items,
        onDismiss = { onIntent(CollectionIntent.VerseMenu(null)) },
        reducedMotion = reducedMotion,
    )
}

@Composable
private fun verseMenu(key: AyahKey, open: OpenCollection, onIntent: (CollectionIntent) -> Unit): List<MenuItem> {
    val at = open.verses.indexOfFirst { it.ayah.key == key }
    if (at < 0) return emptyList()
    val up = MenuItem(null, stringResource(Res.string.shelf_move_up)) {
        onIntent(CollectionIntent.Move(key, down = false))
    }
    val down = MenuItem(null, stringResource(Res.string.shelf_move_down)) {
        onIntent(CollectionIntent.Move(key, down = true))
    }
    val remove = MenuItem(null, stringResource(Res.string.shelf_remove)) { onIntent(CollectionIntent.AskRemove(key)) }
    val note = MenuItem(null, stringResource(Res.string.shelf_note)) { onIntent(CollectionIntent.OpenNote(key)) }
    return listOfNotNull(note, up.takeIf { at > 0 }, down.takeIf { at < open.verses.lastIndex }, remove)
}
