package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.SubjectRules
import app.albayt.core.live.SubjectsRefusal
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.name_save
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.place_1
import app.albayt.feature.account.resources.place_2
import app.albayt.feature.account.resources.place_3
import app.albayt.feature.account.resources.place_4
import app.albayt.feature.account.resources.place_5
import app.albayt.feature.account.resources.place_6
import app.albayt.feature.account.resources.subject_add
import app.albayt.feature.account.resources.subject_edit
import app.albayt.feature.account.resources.subject_edit_title
import app.albayt.feature.account.resources.subject_line
import app.albayt.feature.account.resources.subject_line_note
import app.albayt.feature.account.resources.subject_move
import app.albayt.feature.account.resources.subject_name
import app.albayt.feature.account.resources.subject_name_note
import app.albayt.feature.account.resources.subject_new_title
import app.albayt.feature.account.resources.subject_place_title
import app.albayt.feature.account.resources.subject_refused_changed
import app.albayt.feature.account.resources.subject_refused_few
import app.albayt.feature.account.resources.subject_refused_line_long
import app.albayt.feature.account.resources.subject_refused_most
import app.albayt.feature.account.resources.subject_refused_name
import app.albayt.feature.account.resources.subject_refused_name_long
import app.albayt.feature.account.resources.subject_refused_twice
import app.albayt.feature.account.resources.subject_remove
import app.albayt.feature.account.resources.subject_remove_text
import app.albayt.feature.account.resources.subject_remove_title
import app.albayt.feature.account.resources.subject_stays
import app.albayt.feature.account.resources.subjects_about
import app.albayt.feature.account.resources.subjects_changed
import app.albayt.feature.account.resources.subjects_note
import app.albayt.feature.account.resources.subjects_removed
import app.albayt.feature.account.resources.subjects_title
import app.albayt.feature.account.resources.subjects_wait
import app.albayt.feature.account.resources.take_no
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «مواضيع الأسئلة», stateless (design v10 O7; docs/specs/screens/account.md): the subjects in their order, each with
 * its name and its one line. The board draws a mark at a row's start, a pen at its end and a plus in the bar, and
 * its caption names four acts; read together:
 *
 * - **The plus adds,** and is there while there are fewer than six.
 * - **The pen changes** the name and the line, and holds the way to remove the subject.
 * - **The mark at the start moves** the subject: a sheet of the places, one press for each. Nothing asks for a drag.
 *
 * Each act is one ask, in a sheet that stays until it is answered.
 */
@Composable
fun SubjectsScreen(
    state: SubjectsUiState,
    onIntent: (SubjectsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val add = TopBarAction(AppIcon.Add, stringResource(Res.string.subject_add), { onIntent(SubjectsIntent.Add) })
    Box(modifier.fillMaxSize()) {
        HousePage(
            title = stringResource(Res.string.subjects_title),
            closed = state.closed,
            onBack = { onIntent(SubjectsIntent.Back) },
            actions = listOfNotNull(add.takeIf { state.mayAdd }),
        ) {
            KnownOrAsked(
                fetching = state.fetching,
                known = state.subjects.isNotEmpty(),
                onRetry = { onIntent(SubjectsIntent.Retry) },
                blocks = { LiveBlocks() },
            ) { Subjects(state, onIntent) }
        }
        if (state.closed == null) {
            WriteSheet(state.sheet as? SubjectSheet.Write, onIntent, reducedMotion)
            MoveSheet(state.sheet as? SubjectSheet.Move, onIntent, reducedMotion)
            RemoveSheet(state.sheet as? SubjectSheet.Remove, onIntent, reducedMotion)
        }
    }
}

@Composable
private fun Subjects(state: SubjectsUiState, onIntent: (SubjectsIntent) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
        BasicText(
            stringResource(Res.string.subjects_about),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(bottom = Space.s10),
        )
        RowList {
            state.subjects.forEachIndexed { index, subject ->
                if (index > 0) Divider()
                ListRow(
                    title = subject.name,
                    subtitle = subject.about.takeIf { it.isNotEmpty() },
                    start = RowTrailing.Action(
                        AppIcon.Order,
                        stringResource(Res.string.subject_move, subject.name),
                    ) { onIntent(SubjectsIntent.Move(subject.id)) },
                    trailing = RowTrailing.Action(
                        AppIcon.Edit,
                        stringResource(Res.string.subject_edit, subject.name),
                    ) { onIntent(SubjectsIntent.Edit(subject.id)) },
                )
            }
        }
        when (state.note) {
            SubjectsNote.ChangedElsewhere -> Res.string.subjects_changed
            SubjectsNote.RemovedElsewhere -> Res.string.subjects_removed
            null -> null
        }?.let { SaidLine(stringResource(it), Modifier.padding(horizontal = Space.s20).padding(top = Space.s8)) }
        Caption(stringResource(Res.string.subjects_note), Modifier.padding(top = Space.s8))
        Caption(stringResource(Res.string.subjects_wait))
    }
}

/**
 * A subject's name and its one line, new or as they are, over «احفظ». For one that is there, «احذف الموضوع» under it,
 * or why it may not go: there are two at least. While it is on its way nothing can be pressed; what the rules refuse,
 * and what could not be asked, is said under the fields, and the words stay.
 */
@Composable
private fun WriteSheet(sheet: SubjectSheet.Write?, onIntent: (SubjectsIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(SubjectsIntent.Close) },
        reducedMotion = reducedMotion,
        actions = {
            if (shown != null) {
                Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                    Button(
                        text = stringResource(Res.string.name_save),
                        onClick = { onIntent(SubjectsIntent.Confirm) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = shown.maySave,
                    )
                    if (shown.mayRemove) {
                        Button(
                            text = stringResource(Res.string.subject_remove),
                            onClick = { onIntent(SubjectsIntent.AskRemove) },
                            modifier = Modifier.fillMaxWidth(),
                            kind = ButtonKind.Danger,
                            enabled = !shown.saving,
                        )
                    }
                }
            }
        },
    ) {
        if (shown != null) Writing(shown, asking = sheet != null, onIntent, reducedMotion)
    }
}

@Composable
private fun Writing(
    sheet: SubjectSheet.Write,
    asking: Boolean,
    onIntent: (SubjectsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val format = formatter()
    val name = remember { FocusRequester() }
    val line = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asking) {
        // A new subject has nothing to read first: its name is in use as the sheet opens.
        if (asking && sheet.id == null) name.requestFocus()
        if (!asking) keyboard?.hide()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetTitle(
            stringResource(if (sheet.id == null) Res.string.subject_new_title else Res.string.subject_edit_title),
        )
        NameField(
            value = sheet.name,
            onValueChange = { onIntent(SubjectsIntent.Name(it)) },
            placeholder = stringResource(Res.string.subject_name),
            note = stringResource(Res.string.subject_name_note, format.digits(SubjectRules.LONGEST_NAME)),
            refusing = sheet.refused == SubjectsRefusal.SameNameTwice,
            onDone = { line.requestFocus() },
            focusRequester = name,
        )
        NameField(
            value = sheet.about,
            onValueChange = { onIntent(SubjectsIntent.About(it)) },
            placeholder = stringResource(Res.string.subject_line),
            note = stringResource(Res.string.subject_line_note, format.digits(SubjectRules.LONGEST_ABOUT)),
            onDone = { onIntent(SubjectsIntent.Confirm) },
            focusRequester = line,
        )
        Said(sheet, onIntent, reducedMotion)
        if (sheet.id != null && !sheet.mayRemove) {
            BasicText(
                stringResource(Res.string.subject_stays),
                style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.padding(horizontal = Space.s4),
            )
        }
    }
}

/** What became of a sheet's ask: on its way, refused and why, or not asked and why. */
@Composable
private fun ColumnScope.Said(sheet: SubjectSheet, onIntent: (SubjectsIntent) -> Unit, reducedMotion: Boolean) {
    Working(Res.string.name_saving, sheet.saving, reducedMotion)
    sheet.refused?.let { SaidLine(stringResource(it.words())) }
    Failure(Res.string.account_save_failed, sheet.failed) { onIntent(SubjectsIntent.Confirm) }
}

/** Where the subject stands: a box for each place, with the subject that is there now under its name. */
@Composable
private fun MoveSheet(sheet: SubjectSheet.Move?, onIntent: (SubjectsIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(SubjectsIntent.Close) },
        reducedMotion = reducedMotion,
    ) {
        if (shown != null) {
            val format = formatter()
            SheetTitle(stringResource(Res.string.subject_place_title, format.isolate(shown.subject.name)))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                shown.read.forEachIndexed { index, there ->
                    OptionBox(
                        title = stringResource(places[index]),
                        selected = index == shown.place,
                        onSelect = { onIntent(SubjectsIntent.To(index)) },
                        subtitle = there.name,
                        enabled = !shown.saving,
                    )
                }
            }
            Column { Said(shown, onIntent, reducedMotion) }
        }
    }
}

private val places: List<StringResource> = listOf(
    Res.string.place_1,
    Res.string.place_2,
    Res.string.place_3,
    Res.string.place_4,
    Res.string.place_5,
    Res.string.place_6,
)

/** The one question before a subject is removed: what it does and does not touch, then the act over «تراجع». */
@Composable
private fun RemoveSheet(sheet: SubjectSheet.Remove?, onIntent: (SubjectsIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(SubjectsIntent.Close) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(Res.string.subject_remove),
                    onClick = { onIntent(SubjectsIntent.Confirm) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Danger,
                    enabled = shown?.saving != true,
                )
                Button(
                    text = stringResource(Res.string.take_no),
                    onClick = { onIntent(SubjectsIntent.Close) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                    enabled = shown?.saving != true,
                )
            }
        },
    ) {
        if (shown != null) {
            SheetText(
                title = stringResource(Res.string.subject_remove_title, formatter().isolate(shown.subject.name)),
                text = stringResource(Res.string.subject_remove_text),
            )
            Said(shown, onIntent, reducedMotion)
        }
    }
}

/** Why the service would not keep the subjects, each in its own sentence; the two of a role close the page instead. */
private fun SubjectsRefusal.words(): StringResource = when (this) {
    SubjectsRefusal.NeedsAccount, SubjectsRefusal.NotForYourRole,
    SubjectsRefusal.ChangedElsewhere, SubjectsRefusal.NotTheSubjects,
    -> Res.string.subject_refused_changed
    SubjectsRefusal.TooFew -> Res.string.subject_refused_few
    SubjectsRefusal.TooMany -> Res.string.subject_refused_most
    SubjectsRefusal.NameMissing -> Res.string.subject_refused_name
    SubjectsRefusal.NameTooLong -> Res.string.subject_refused_name_long
    SubjectsRefusal.AboutTooLong -> Res.string.subject_refused_line_long
    SubjectsRefusal.SameNameTwice -> Res.string.subject_refused_twice
}
