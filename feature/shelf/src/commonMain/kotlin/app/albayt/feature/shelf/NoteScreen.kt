package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.OpenNote
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.NotePlace
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.lines
import app.albayt.core.ui.problem
import app.albayt.core.ui.words
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_ayah_run
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_collection_name_limit
import app.albayt.feature.shelf.resources.shelf_delete_yes
import app.albayt.feature.shelf.resources.shelf_note
import app.albayt.feature.shelf.resources.shelf_note_count
import app.albayt.feature.shelf.resources.shelf_note_delete
import app.albayt.feature.shelf.resources.shelf_note_delete_body
import app.albayt.feature.shelf.resources.shelf_note_delete_title
import app.albayt.feature.shelf.resources.shelf_note_error
import app.albayt.feature.shelf.resources.shelf_note_menu
import app.albayt.feature.shelf.resources.shelf_note_not_deleted
import app.albayt.feature.shelf.resources.shelf_note_not_kept
import app.albayt.feature.shelf.resources.shelf_note_write
import app.albayt.feature.shelf.resources.shelf_note_write_run
import app.albayt.feature.shelf.resources.shelf_retry
import org.jetbrains.compose.resources.stringResource

/**
 * The page a note is written on, stateless (docs/specs/screens.md, "Notes"; the board draws no such page). The top
 * bar has back, the note's place («البقرة ١٥٢», or «الملك ١ إلى ٥» for a run), and, once the place has a note, ⋮ for
 * «احذف الملاحظة». Under it the ayah the note is on, or every ayah of the run, each whole, in the form chosen in
 * الإعدادات (ADR 0050), as a collection's page draws one; then the field, of several lines.
 *
 * - There is no save button: what is typed is kept as it is typed ([NoteViewModel]).
 * - The ayahs and the field are one scrolled page, so a long run scrolls and the field follows it. The field is
 *   brought into sight when it is in use and when the room shrinks around it (the keyboard), as every field is.
 * - On a place with no note yet the field is in use, with the keyboard up, as soon as the page shows: the page was
 *   opened to write. A note that is there is shown first, and a press in the field goes on writing.
 * - Near the most a note may hold, the count stands under the field's end; once it holds all it may, the line under
 *   it says so, as the name of a collection does.
 * - While the place is read, grey blocks in the shape of a verse's row once the wait has lasted; a place that cannot
 *   be read says so, with «أعد المحاولة».
 */
@Composable
fun NoteScreen(
    state: NoteUiState,
    onIntent: (NoteIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.note is ScreenState.Loading)
    NoteContent(state, blocks, onIntent, modifier, reducedMotion)
}

/** The page with its loading [blocks] shown or not: the wait before them is [NoteScreen]'s. */
@Composable
internal fun NoteContent(
    state: NoteUiState,
    blocks: Boolean,
    onIntent: (NoteIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val open = state.note.dataOrNull
    Box(modifier.fillMaxSize()) {
        Column {
            Head(open, state.kept, format, onIntent)
            when (val note = state.note) {
                is ScreenState.Content -> Written(note.data, state, format, onIntent)
                ScreenState.Loading -> if (blocks) VerseRowBlocks()
                // A note is on the phone: its page never speaks of a connection, and is never empty.
                is ScreenState.Error, is ScreenState.Offline, ScreenState.Empty -> Unread(state, onIntent)
            }
        }
        Sheets(state, onIntent, reducedMotion)
    }
}

/**
 * The page that could not be read: what could not be done, then why and what the person can do, then the one button
 * (the board's U5; docs/specs/errors.md, row H5). A state that names no cause is something the app did not expect.
 */
@Composable
private fun Unread(state: NoteUiState, onIntent: (NoteIntent) -> Unit) {
    val problem = state.problem ?: state.note.problem() ?: Problem.of(Cause.Unexpected)
    val words = problem.words()
    EmptyState(
        title = stringResource(Res.string.shelf_note_error),
        body = words?.body,
        action = words?.action(ProblemButton.Retry, ProblemButton.Back),
        onAction = { onIntent(if (words?.button == ProblemButton.Back) NoteIntent.Back else NoteIntent.Retry) },
    )
}

/** The head: back, the note's place, and ⋮ once there is a note to act on. */
@Composable
private fun Head(open: OpenNote?, kept: Boolean, format: AppFormatter, onIntent: (NoteIntent) -> Unit) {
    val menu = TopBarAction(
        icon = AppIcon.Menu,
        label = stringResource(Res.string.shelf_note_menu),
        onClick = { onIntent(NoteIntent.Menu(open = true)) },
    )
    TopBar(
        // Until the place is read the bar says what the page is.
        title = open?.let { placeTitle(it.place, it.surahName, format) } ?: stringResource(Res.string.shelf_note),
        back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(NoteIntent.Back) },
        actions = if (open != null && kept) listOf(menu) else emptyList(),
    )
}

/** The ayahs, then the field, as one scrolled page. */
@Composable
private fun Written(note: OpenNote, state: NoteUiState, format: AppFormatter, onIntent: (NoteIntent) -> Unit) {
    // Each page's font is read once and held while the ayahs are on screen, not once for each row.
    val families = rememberPageFontFamilies(state.fonts.values)
    val look = remember(state.form, state.fonts, families) { VerseLook(state.form, state.fonts, families) }
    val focus = remember { FocusRequester() }
    val sight = remember { BringIntoViewRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Asked for once: not again when the phone is turned or the page comes back from under another.
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked && note.words == null) {
            focus.requestFocus()
            keyboard?.show()
            // Under ayahs longer than the screen the field is below it: once it is laid out, it is brought up.
            withFrameNanos { }
            sight.bringIntoView()
        }
        asked = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16)) {
        note.verses.forEach { verse -> ListVerse(verse, look, format, onClick = null) }
        NoteField(
            value = state.text,
            onValueChange = { onIntent(NoteIntent.Typed(it)) },
            placeholder = stringResource(
                if (note.place.single) Res.string.shelf_note_write else Res.string.shelf_note_write_run,
            ),
            modifier = Modifier
                .padding(horizontal = Space.screenGutter)
                .padding(top = Space.s12)
                .bringIntoViewRequester(sight),
            note = if (state.full) {
                stringResource(Res.string.shelf_collection_name_limit, format.digits(NoteWords.MAX_LENGTH))
            } else {
                null
            },
            refusing = state.full,
            count = state.count?.let { count ->
                stringResource(
                    Res.string.shelf_note_count,
                    format.digits(count),
                    format.digits(NoteWords.MAX_LENGTH),
                )
            },
            focusRequester = focus,
        )
        state.failed?.let { failed -> Failed(failed, state.failedBy, onIntent) }
    }
}

/**
 * What could not be done with the note, said under the field, with the way to try again at the line's end. From large
 * text the button goes under the words, at their end (design answers, "Sizes").
 */
@Composable
private fun Failed(failed: NoteFailure, by: Cause?, onIntent: (NoteIntent) -> Unit) {
    val what = stringResource(
        when (failed) {
            NoteFailure.Keep -> Res.string.shelf_note_not_kept
            NoteFailure.Delete -> Res.string.shelf_note_not_deleted
        },
    )
    // A full phone is the one cause the person can do something about; of the rest the row says what it always did.
    val words = if (by == Cause.Storage) "$what ${by.lines().words().body}" else what
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted)
    // Said when it comes, without moving the reader off the field.
    val said = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val again = @Composable {
        Button(stringResource(Res.string.shelf_retry), { onIntent(NoteIntent.TryAgain) }, kind = ButtonKind.Text)
    }
    val room = Modifier.fillMaxWidth().padding(start = Space.s20, end = Space.s8, top = Space.s4)
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(room, horizontalAlignment = Alignment.End) {
            BasicText(words, style = style, modifier = said.fillMaxWidth())
            again()
        }
    } else {
        Row(room, verticalAlignment = Alignment.CenterVertically) {
            BasicText(words, style = style, modifier = said.weight(1f))
            again()
        }
    }
}

/** What opens over the page: its menu, and the question before the note is deleted. */
@Composable
private fun Sheets(state: NoteUiState, onIntent: (NoteIntent) -> Unit, reducedMotion: Boolean) {
    MenuSheet(
        visible = state.menu,
        // Words alone, as the menus of a collection's page are.
        items = listOf(
            MenuItem(null, stringResource(Res.string.shelf_note_delete)) { onIntent(NoteIntent.AskDelete) },
        ),
        onDismiss = { onIntent(NoteIntent.Menu(open = false)) },
        reducedMotion = reducedMotion,
    )
    Question(
        visible = state.deleting,
        title = stringResource(Res.string.shelf_note_delete_title),
        text = stringResource(Res.string.shelf_note_delete_body),
        yes = stringResource(Res.string.shelf_delete_yes),
        onAnswer = { onIntent(NoteIntent.AnswerDelete(it)) },
        reducedMotion = reducedMotion,
    )
}

/** «البقرة ١٥٢», or for a run of ayahs «الملك ١ إلى ٥», as the board writes a run (Q1c). */
@Composable
internal fun placeTitle(place: NotePlace, surahName: String, format: AppFormatter): String = if (place.single) {
    format.reference(surahName, place.fromAyah)
} else {
    stringResource(
        Res.string.shelf_ayah_run,
        format.surah(surahName),
        format.digits(place.fromAyah),
        format.digits(place.toAyah),
    )
}
