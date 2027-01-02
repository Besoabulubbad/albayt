package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.GoOnCard
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.RowNote
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.StudyQuestion
import app.albayt.core.designsystem.component.StudySectionHeader
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.AyahGroup
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.OpenCollection
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.model.StudyWord
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ayahsCounted
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.problem
import app.albayt.core.ui.studyHolds
import app.albayt.core.ui.title
import app.albayt.core.ui.words
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_ayahs_empty_body
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_clip
import app.albayt.feature.shelf.resources.shelf_collection_empty_body
import app.albayt.feature.shelf.resources.shelf_collection_error
import app.albayt.feature.shelf.resources.shelf_collection_menu
import app.albayt.feature.shelf.resources.shelf_delete
import app.albayt.feature.shelf.resources.shelf_delete_body
import app.albayt.feature.shelf.resources.shelf_delete_study
import app.albayt.feature.shelf.resources.shelf_delete_title
import app.albayt.feature.shelf.resources.shelf_delete_yes
import app.albayt.feature.shelf.resources.shelf_empty_title
import app.albayt.feature.shelf.resources.shelf_export
import app.albayt.feature.shelf.resources.shelf_go_on
import app.albayt.feature.shelf.resources.shelf_go_on_place
import app.albayt.feature.shelf.resources.shelf_go_on_yes
import app.albayt.feature.shelf.resources.shelf_move_down
import app.albayt.feature.shelf.resources.shelf_move_up
import app.albayt.feature.shelf.resources.shelf_no_section
import app.albayt.feature.shelf.resources.shelf_note
import app.albayt.feature.shelf.resources.shelf_open_mushaf
import app.albayt.feature.shelf.resources.shelf_part_ayahs
import app.albayt.feature.shelf.resources.shelf_part_findings
import app.albayt.feature.shelf.resources.shelf_part_words
import app.albayt.feature.shelf.resources.shelf_question
import app.albayt.feature.shelf.resources.shelf_question_change
import app.albayt.feature.shelf.resources.shelf_remove
import app.albayt.feature.shelf.resources.shelf_remove_body
import app.albayt.feature.shelf.resources.shelf_remove_title
import app.albayt.feature.shelf.resources.shelf_remove_yes
import app.albayt.feature.shelf.resources.shelf_rename
import app.albayt.feature.shelf.resources.shelf_rename_save
import app.albayt.feature.shelf.resources.shelf_section_add
import app.albayt.feature.shelf.resources.shelf_to_section
import app.albayt.feature.shelf.resources.shelf_verse_menu
import org.jetbrains.compose.resources.stringResource

/**
 * One study opened, stateless (design v10 Q9 and Q9b; docs/specs/screens/study.md). The top bar has back, the study's
 * name with what it holds under it, and ⋮ for «أعد التسمية», «صدّر نصًّا» and «احذف الدراسة». Under it, where the build
 * has «دراسة», the page's three parts:
 *
 * - **«الكلمات»:** over them, the question the study asks, and the walk to go on with («تابع من حيث توقفت»); then the
 *   words it gathers from, each with its places and where its walk stopped; «أضف كلمة أو بحثًا»; and «دراسات متصلة».
 * - **«الآيات»:** its ayahs, in the person's own order: each whole, in the form chosen in الإعدادات (ADR 0050), with
 *   one line under it that says where it is, as a result of the search is drawn. A tap opens the Mushaf at the ayah;
 *   the ⋮ at the row's end moves it one place, files it under a section or takes it out.
 * - **«الخلاصات»:** what the person concluded, and «خلاصة جديدة» at the page's foot.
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
            Head(open, state.words, format, onIntent)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = Space.s16)) {
                rows(state, blocks, format, look, onIntent)
            }
            if (open != null && state.words && state.part == StudyPart.Findings) NewFinding(onIntent)
        }
        if (open != null) {
            Sheets(state, open, format, onIntent, reducedMotion)
            val arrange = { what: StudyArranging -> onIntent(CollectionIntent.Arrange(what)) }
            ArrangeSheets(state.asked, open, format, arrange, reducedMotion)
        }
    }
}

/** The head: back, the study's name over what it holds, and ⋮ once there is a collection to act on. */
@Composable
private fun Head(
    open: OpenCollection?,
    words: Boolean,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    val menu = TopBarAction(
        icon = AppIcon.Menu,
        label = stringResource(Res.string.shelf_collection_menu),
        onClick = { onIntent(CollectionIntent.Menu(open = true)) },
    )
    TopBar(
        title = open?.name.orEmpty(),
        back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(CollectionIntent.Back) },
        actions = if (open != null) listOf(menu) else emptyList(),
        subtitle = open?.let {
            val searches = it.words.count { row -> row.word is StudyWord.Search }
            if (words) {
                studyHolds(it.words.size - searches, it.verses.size, format, searches, it.findings.size)
            } else {
                studyHolds(0, it.verses.size, format)
            }
        },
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
        is ScreenState.Content -> {
            val part = if (state.words) state.part else StudyPart.Ayahs
            if (state.words) parts(collection.data, part, state.locked, format, onIntent)
            when (part) {
                StudyPart.Words -> words(collection.data, state.locked, format, onIntent)
                StudyPart.Ayahs -> ayahs(state, collection.data, look, format, onIntent)
                StudyPart.Findings -> findings(state.findings, format, onIntent)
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
 * What stands over the parts: over the words alone, the study's question and the walk to go on with; then the control
 * that chooses.
 */
private fun LazyListScope.parts(
    open: OpenCollection,
    part: StudyPart,
    locked: Boolean,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    val question = open.question?.takeIf { part == StudyPart.Words }
    if (question != null) {
        item(key = "question") {
            StudyQuestion(
                label = stringResource(Res.string.shelf_question),
                question = format.written(question),
                change = TextLink(stringResource(Res.string.shelf_question_change)) {
                    onIntent(CollectionIntent.Arrange(StudyArranging.AskQuestion))
                },
            )
        }
    }
    val goOn = open.goOn?.takeIf { part == StudyPart.Words && !locked }
    if (goOn != null) {
        item(key = "goOn") {
            val number = format.digits(goOn.stoppedAt ?: 1)
            GoOnCard(
                label = stringResource(Res.string.shelf_go_on),
                place = format.parts(
                    goOn.word.title(),
                    stringResource(Res.string.shelf_go_on_place, number, format.digits(goOn.places)),
                ),
                action = stringResource(Res.string.shelf_go_on_yes),
                onGoOn = { onIntent(CollectionIntent.OpenWord(goOn)) },
                modifier = Modifier.padding(bottom = Space.s10),
            )
        }
    }
    item(key = "parts") {
        SegmentedControl(
            options = listOf(
                stringResource(Res.string.shelf_part_words),
                stringResource(Res.string.shelf_part_ayahs),
                stringResource(Res.string.shelf_part_findings),
            ),
            selected = part.ordinal,
            onSelect = { onIntent(CollectionIntent.Show(StudyPart.entries[it])) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8),
            stacks = true,
        )
    }
}

/**
 * «الآيات», under the sections the person named, each with how many it holds and its own ⋮; those in none come last,
 * under «بلا قسم». An ayah may stand in several. Under them the way to a new section; and while the study has no ayah,
 * what will stand here and «افتح المصحف».
 */
private fun LazyListScope.ayahs(
    state: CollectionUiState,
    open: OpenCollection,
    look: VerseLook,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    if (open.verses.isEmpty()) {
        item(key = "empty") {
            EmptyState(
                title = stringResource(Res.string.shelf_empty_title),
                body = stringResource(
                    if (state.words) Res.string.shelf_ayahs_empty_body else Res.string.shelf_collection_empty_body,
                ),
                action = stringResource(Res.string.shelf_open_mushaf),
                onAction = { onIntent(CollectionIntent.OpenMushaf) },
            )
        }
    }
    val named = state.words && open.sections.isNotEmpty()
    // Where «دراسة» is closed the page is the plain list it was: its sections wait for it.
    val groups = if (named) open.groups else listOf(AyahGroup(null, open.verses))
    groups.forEach { group ->
        val section = group.section
        if (named) item(key = "section:${section?.id}", contentType = "section") { Section(group, format, onIntent) }
        items(
            group.verses,
            key = { "${section?.id}:${it.ayah.key}" },
            contentType = { state.form },
        ) { verse ->
            val row = AyahInStudy(verse.ayah.key, section?.id)
            Verse(verse, row, open.notes[verse.ayah.key], look, format, onIntent)
        }
    }
    if (state.words && (open.verses.isNotEmpty() || named)) {
        item(key = "new-section") {
            Button(
                stringResource(Res.string.shelf_section_add),
                { onIntent(CollectionIntent.Arrange(StudyArranging.NewSection)) },
                Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s8),
                kind = ButtonKind.Secondary,
                icon = AppIcon.Add,
            )
        }
    }
}

/** A section's heading: its name, how many ayahs it holds, and its ⋮, which «بلا قسم» does not have. */
@Composable
private fun Section(group: AyahGroup, format: AppFormatter, onIntent: (CollectionIntent) -> Unit) {
    val section = group.section
    val name = section?.name ?: stringResource(Res.string.shelf_no_section)
    StudySectionHeader(
        name = name,
        count = ayahsCounted(group.verses.size, format),
        menu = section?.let {
            TextLink(stringResource(Res.string.shelf_verse_menu, name)) {
                onIntent(CollectionIntent.Arrange(StudyArranging.OpenSectionMenu(it)))
            }
        },
    )
}

/**
 * An ayah of the study ([ListVerse]): a press opens the Mushaf at it; its ⋮ is a button of its own, «خيارات
 * البقرة ٤٥»; and where the ayah has a note of the person's own, the note's first line stands under it, a button of
 * its own that opens the note's page and is heard as «ملاحظة» and then the line.
 */
@Composable
private fun Verse(
    found: FoundAyah,
    row: AyahInStudy,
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
            onIntent(CollectionIntent.VerseMenu(row))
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
        items = studyMenu(open, state.words, onIntent),
        onDismiss = { onIntent(CollectionIntent.Menu(open = false)) },
        reducedMotion = reducedMotion,
    )
    VerseMenuSheet(state, open, onIntent, reducedMotion)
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
        text = stringResource(if (state.words) Res.string.shelf_delete_study else Res.string.shelf_delete_body),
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

/** The study's ⋮. Its question is asked for here while it has none: then no pencil stands beside one on the page. */
@Composable
private fun studyMenu(open: OpenCollection, parts: Boolean, onIntent: (CollectionIntent) -> Unit): List<MenuItem> {
    val rename = MenuItem(null, stringResource(Res.string.shelf_rename)) {
        onIntent(CollectionIntent.Rename(asking = true))
    }
    val question = MenuItem(null, stringResource(Res.string.shelf_question)) {
        onIntent(CollectionIntent.Arrange(StudyArranging.AskQuestion))
    }
    val export = MenuItem(null, stringResource(Res.string.shelf_export)) { onIntent(CollectionIntent.Export) }
    val delete = MenuItem(null, stringResource(Res.string.shelf_delete)) { onIntent(CollectionIntent.AskDelete) }
    return listOfNotNull(
        rename,
        question.takeIf { parts && open.question == null },
        export.takeIf { parts },
        delete,
    )
}

/**
 * The menu of an ayah's row: «ملاحظة», which opens the ayah's note to write or go on writing; «انقل إلى قسم»; «حرّك
 * لأعلى» unless it is the first, «حرّك لأسفل» unless it is the last; and «أزل من الدراسة». Moving is by the menu and
 * not by a pull on the row: it works the same for a finger and a screen reader.
 */
@Composable
private fun VerseMenuSheet(
    state: CollectionUiState,
    open: OpenCollection,
    onIntent: (CollectionIntent) -> Unit,
    reducedMotion: Boolean,
) {
    // What the menu showed stays in it while it leaves, also once its ayah has moved or gone.
    val row = state.verseMenu
    val items = lastOf(row?.let { verseMenu(it, open, state, onIntent) }).orEmpty()
    MenuSheet(
        visible = row != null,
        items = items,
        onDismiss = { onIntent(CollectionIntent.VerseMenu(null)) },
        reducedMotion = reducedMotion,
    )
}

@Composable
private fun verseMenu(
    row: AyahInStudy,
    open: OpenCollection,
    state: CollectionUiState,
    onIntent: (CollectionIntent) -> Unit,
): List<MenuItem> {
    val key = row.key
    val parts = state.words
    val shown = if (parts) open.beside(row) else open.verses.map { it.ayah.key }
    val at = shown.indexOf(key)
    if (at < 0) return emptyList()
    val file = MenuItem(null, stringResource(Res.string.shelf_to_section)) {
        onIntent(CollectionIntent.Arrange(StudyArranging.AskFile(key)))
    }
    val up = MenuItem(null, stringResource(Res.string.shelf_move_up)) {
        onIntent(CollectionIntent.Move(row, down = false))
    }
    val down = MenuItem(null, stringResource(Res.string.shelf_move_down)) {
        onIntent(CollectionIntent.Move(row, down = true))
    }
    val remove = MenuItem(null, stringResource(Res.string.shelf_remove)) { onIntent(CollectionIntent.AskRemove(key)) }
    val note = MenuItem(null, stringResource(Res.string.shelf_note)) { onIntent(CollectionIntent.OpenNote(key)) }
    val clip = MenuItem(null, stringResource(Res.string.shelf_clip)) { onIntent(CollectionIntent.MakeClip(key)) }
    return listOfNotNull(
        note,
        clip.takeIf { state.clips },
        file.takeIf { parts },
        up.takeIf { at > 0 },
        down.takeIf { at < shown.lastIndex },
        remove,
    )
}
