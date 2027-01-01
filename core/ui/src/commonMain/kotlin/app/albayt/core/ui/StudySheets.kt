package app.albayt.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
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
 * is asked for ([naming]). Where it is one ayah that is added ([ayah]), a study that holds it has its [sections],
 * by the study's id, as chips under its row.
 */
data class StudyPick(
    val studies: List<VerseCollection>?,
    val holding: Set<String>,
    val name: StudyName,
    val naming: Boolean,
    val sections: Map<String, List<StudySection>> = emptyMap(),
    val ayah: AyahKey? = null,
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

    /** A chip of the sections of a study that holds the ayah. */
    data class Section(val studyId: String, val pressed: SectionPressed) : StudyPicked

    /** «دراسة جديدة», and leaving its asking without a name. */
    data class Naming(val asking: Boolean) : StudyPicked
    data class Typed(val text: String) : StudyPicked

    /** «أضف», or the keyboard's done key. */
    data object Named : StudyPicked
}

/**
 * «أضف إلى دراسة» (design v10 Q3d), one sheet for an ayah and for a word: the person's studies, the last worked on
 * first, each with what it holds and a still check when what is being added is in it; a press puts it in or takes it
 * out. An ayah is filed from here too: a study that holds it and has sections shows them as chips under its row, with
 * the section it stands in for its line. The last row, «دراسة جديدة», asks for a name in a sheet of its own; closing
 * that one comes back here. Nothing is open while [pick] is null.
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
            NameButton(stringResource(Res.string.study_name_add), shown?.name) { onPicked(StudyPicked.Named) }
        },
    ) {
        if (shown != null) {
            NameAsking(
                shown.name,
                asking = pick?.naming == true,
                NameWords(
                    stringResource(Res.string.study_new),
                    stringResource(Res.string.study_name),
                    stringResource(Res.string.study_name_taken),
                ),
                format,
                onTyped = { onPicked(StudyPicked.Typed(it)) },
                onDone = { onPicked(StudyPicked.Named) },
            )
        }
    }
}

/** The button of a sheet that asks for a name, which cannot be pressed until the name can be kept. */
@Composable
internal fun NameButton(text: String, name: StudyName?, onClick: () -> Unit) =
    Button(text, onClick, Modifier.fillMaxWidth(), enabled = name?.usable == true)

@Composable
private fun StudyList(pick: StudyPick, format: AppFormatter, onPicked: (StudyPicked) -> Unit) {
    // The board keeps 8 between the head and the list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.study_add_to))
        RowList(inSheet = true) {
            pick.studies.orEmpty().forEach { study ->
                val holds = study.id in pick.holding
                val key = pick.ayah
                val sections = if (holds && key != null) pick.sections[study.id].orEmpty() else emptyList()
                ListRow(
                    title = study.name.orEmpty(),
                    // The phone's own word says whether what is being added is in it.
                    modifier = Modifier.semantics { selected = holds },
                    subtitle = inSections(sections.filter { key in it.ayahs }.map { it.name }, format)
                        ?: studyHolds(study, format),
                    icon = AppIcon.Collection,
                    trailing = if (holds) RowTrailing.Check else RowTrailing.None,
                    onClick = { onPicked(StudyPicked.In(study.id)) },
                )
                if (key != null && sections.isNotEmpty()) {
                    SectionChips(
                        sections,
                        key,
                        { onPicked(StudyPicked.Section(study.id, it)) },
                        // In line with the row's words, after its icon.
                        Modifier.padding(start = Space.rowPaddingH + Size.icon + Space.rowPartsGap, end = Space.s12),
                        none = true,
                    )
                }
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

/** The words of a sheet that asks for a name: its [head], the field's own [asks], and what a [taken] name is told. */
internal class NameWords(val head: String, val asks: String, val taken: String)

/**
 * A sheet asks for a name: the field, in use with the keyboard up as soon as the sheet opens, and under it how long a
 * name may be, or that another one has this name already.
 */
@Composable
internal fun NameAsking(
    name: StudyName,
    asking: Boolean,
    words: NameWords,
    format: AppFormatter,
    onTyped: (String) -> Unit,
    onDone: () -> Unit,
) {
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
        SheetHead(words.head)
        NameField(
            value = name.text,
            onValueChange = onTyped,
            placeholder = words.asks,
            note = when {
                name.taken -> words.taken
                failed != null -> failed.notKept()
                else -> stringResource(Res.string.study_name_limit, format.digits(name.limit))
            },
            refusing = name.taken || failed != null,
            onDone = onDone,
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
