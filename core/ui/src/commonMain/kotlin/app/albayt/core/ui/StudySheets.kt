package app.albayt.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.VerseCollection
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.study_add_to
import app.albayt.core.ui.resources.study_name
import app.albayt.core.ui.resources.study_name_add
import app.albayt.core.ui.resources.study_name_limit
import app.albayt.core.ui.resources.study_name_taken
import app.albayt.core.ui.resources.study_new
import org.jetbrains.compose.resources.stringResource

/**
 * «أضف إلى دراسة» as its sheet shows it (design v10 Q3d): the person's [studies] (null until they are read), those
 * that are [holding] what is being added, and the [name] typed for a new one, which takes the sheet's place while it
 * is asked for ([naming]).
 */
data class StudyPick(
    val studies: List<VerseCollection>?,
    val holding: Set<String>,
    val name: StudyName,
    val naming: Boolean,
)

/**
 * The name typed for a new study: whether it can be kept ([usable]), whether another study has it ([taken]), and why
 * it could not be kept when it was last asked for ([failed]). It is no longer than [limit].
 */
data class StudyName(
    val text: String,
    val limit: Int,
    val usable: Boolean = false,
    val taken: Boolean = false,
    val failed: Cause? = null,
)

/** What is done in the sheets of «أضف إلى دراسة». */
sealed interface StudyPicked {
    /** The sheet is left. */
    data object Closed : StudyPicked

    /** A study's row: what is being added goes into it, or comes out of it. */
    data class In(val studyId: String) : StudyPicked

    /** «دراسة جديدة», and leaving its asking without a name. */
    data class Naming(val asking: Boolean) : StudyPicked
    data class Typed(val text: String) : StudyPicked

    /** «أضف», or the keyboard's done key. */
    data object Named : StudyPicked
}

/**
 * «أضف إلى دراسة» (design v10 Q3d), one sheet for an ayah and for a word: the person's studies, the last worked on
 * first, each with what it holds and a still check when what is being added is in it; a press puts it in or takes it
 * out. The last row, «دراسة جديدة», asks for a name in a sheet of its own; closing that one comes back here. Nothing
 * is open while [pick] is null.
 */
@Composable
fun StudySheets(
    pick: StudyPick?,
    format: AppFormatter,
    onPicked: (StudyPicked) -> Unit,
    reducedMotion: Boolean,
) {
    // What a sheet showed stays in it while it leaves.
    val shown = lastOf(pick)
    ModalSheet(
        visible = pick != null && !pick.naming,
        onDismiss = { onPicked(StudyPicked.Closed) },
        reducedMotion = reducedMotion,
    ) {
        if (shown != null) StudyList(shown, format, onPicked)
    }
    ModalSheet(
        visible = pick?.naming == true,
        onDismiss = { onPicked(StudyPicked.Naming(asking = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Button(
                stringResource(Res.string.study_name_add),
                { onPicked(StudyPicked.Named) },
                Modifier.fillMaxWidth(),
                enabled = shown?.name?.usable == true,
            )
        },
    ) {
        if (shown != null) NameAsking(shown.name, asking = pick?.naming == true, format, onPicked)
    }
}

@Composable
private fun StudyList(pick: StudyPick, format: AppFormatter, onPicked: (StudyPicked) -> Unit) {
    // The board keeps 8 between the head and the list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.study_add_to))
        RowList(inSheet = true) {
            pick.studies.orEmpty().forEach { study ->
                val holds = study.id in pick.holding
                ListRow(
                    title = study.name.orEmpty(),
                    // The phone's own word says whether what is being added is in it.
                    modifier = Modifier.semantics { selected = holds },
                    subtitle = studyHolds(study, format),
                    icon = AppIcon.Collection,
                    trailing = if (holds) RowTrailing.Check else RowTrailing.None,
                    onClick = { onPicked(StudyPicked.In(study.id)) },
                )
                Divider()
            }
            ListRow(
                title = stringResource(Res.string.study_new),
                icon = AppIcon.Add,
                onClick = { onPicked(StudyPicked.Naming(asking = true)) },
            )
        }
    }
}

/**
 * «دراسة جديدة» asks for its name: the field, in use with the keyboard up as soon as the sheet opens, and under it
 * how long a name may be, or that one of the person's studies has this name already.
 */
@Composable
private fun NameAsking(name: StudyName, asking: Boolean, format: AppFormatter, onPicked: (StudyPicked) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asking) {
        if (asking) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            // The name was given, or the asking closed: the keyboard goes before the sheet has left.
            keyboard?.hide()
        }
    }
    val failed = name.failed
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.study_new))
        NameField(
            value = name.text,
            onValueChange = { onPicked(StudyPicked.Typed(it)) },
            placeholder = stringResource(Res.string.study_name),
            note = when {
                name.taken -> stringResource(Res.string.study_name_taken)
                failed != null -> failed.notKept()
                else -> stringResource(Res.string.study_name_limit, format.digits(name.limit))
            },
            refusing = name.taken || failed != null,
            onDone = { onPicked(StudyPicked.Named) },
            focusRequester = focus,
        )
    }
}

/** The head of a sheet that is one list (the board's `t-sub` in Q3d), a heading for a screen reader. */
@Composable
private fun SheetHead(text: String) = BasicText(
    text,
    style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
    modifier = Modifier.semantics { heading() },
)
