package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.StudyQuestion
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.model.StudySection
import app.albayt.core.model.StudyWord
import app.albayt.core.ui.SectionChips
import app.albayt.core.ui.SectionNameSheet
import app.albayt.core.ui.notKept
import app.albayt.core.ui.studyHolds
import app.albayt.core.ui.title
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_delete_yes
import app.albayt.feature.shelf.resources.shelf_move_down
import app.albayt.feature.shelf.resources.shelf_move_up
import app.albayt.feature.shelf.resources.shelf_question
import app.albayt.feature.shelf.resources.shelf_question_ask
import app.albayt.feature.shelf.resources.shelf_remove
import app.albayt.feature.shelf.resources.shelf_remove_title
import app.albayt.feature.shelf.resources.shelf_remove_word_body
import app.albayt.feature.shelf.resources.shelf_remove_yes
import app.albayt.feature.shelf.resources.shelf_rename
import app.albayt.feature.shelf.resources.shelf_rename_save
import app.albayt.feature.shelf.resources.shelf_section_delete
import app.albayt.feature.shelf.resources.shelf_section_delete_body
import app.albayt.feature.shelf.resources.shelf_section_delete_title
import app.albayt.feature.shelf.resources.shelf_section_keep
import app.albayt.feature.shelf.resources.shelf_tie_to
import app.albayt.feature.shelf.resources.shelf_to_section
import app.albayt.feature.shelf.resources.shelf_untie
import app.albayt.feature.shelf.resources.shelf_untie_said
import org.jetbrains.compose.resources.stringResource

/**
 * What opens over a study's page while it is arranged ([StudyAsked]): the ⋮ of a word and of a section, the question
 * before one goes, a section's name, the sections an ayah stands in, the study's own question, and its ties.
 */
@Composable
internal fun ArrangeSheets(
    asked: StudyAsked?,
    open: OpenCollection,
    format: AppFormatter,
    onArrange: (StudyArranging) -> Unit,
    reducedMotion: Boolean,
) {
    val leave = { onArrange(StudyArranging.Leave) }
    val items = when (asked) {
        is StudyAsked.WordMenu -> wordMenu(asked.word, open, onArrange)
        is StudyAsked.SectionMenu -> sectionMenu(asked.section, onArrange)
        else -> null
    }
    MenuSheet(
        visible = items != null,
        // What the menu showed stays in it while it leaves.
        items = lastOf(items).orEmpty(),
        onDismiss = leave,
        reducedMotion = reducedMotion,
    )
    Goes(asked, format, onArrange, reducedMotion)
    val naming = asked as? StudyAsked.NameSection
    SectionNameSheet(
        name = naming?.name,
        format = format,
        onNaming = { onArrange(StudyArranging.Naming(it)) },
        reducedMotion = reducedMotion,
        renames = stringResource(Res.string.shelf_rename).takeIf { naming?.section != null },
    )
    val filed = lastOf(asked as? StudyAsked.File)
    ModalSheet(visible = asked is StudyAsked.File, onDismiss = leave, reducedMotion = reducedMotion) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            SheetHead(stringResource(Res.string.shelf_to_section))
            if (filed != null) {
                SectionChips(
                    open.sections,
                    filed.key,
                    { onArrange(StudyArranging.File(it)) },
                    none = true,
                    adds = true,
                )
            }
        }
    }
    QuestionSheet(asked as? StudyAsked.Question, format, onArrange, reducedMotion)
    TieSheet(asked as? StudyAsked.Tie, format, onArrange, reducedMotion)
}

@Composable
private fun wordMenu(
    word: StudyWord,
    open: OpenCollection,
    onArrange: (StudyArranging) -> Unit,
): List<MenuItem> {
    val at = open.words.indexOfFirst { it.word == word }
    val up = MenuItem(null, stringResource(Res.string.shelf_move_up)) {
        onArrange(StudyArranging.MoveWord(word, down = false))
    }
    val down = MenuItem(null, stringResource(Res.string.shelf_move_down)) {
        onArrange(StudyArranging.MoveWord(word, down = true))
    }
    val out = MenuItem(null, stringResource(Res.string.shelf_remove)) { onArrange(StudyArranging.AskTakeOut(word)) }
    return listOfNotNull(up.takeIf { at > 0 }, down.takeIf { at in 0 until open.words.lastIndex }, out)
}

@Composable
private fun sectionMenu(section: StudySection, onArrange: (StudyArranging) -> Unit): List<MenuItem> = listOf(
    MenuItem(null, stringResource(Res.string.shelf_rename)) { onArrange(StudyArranging.Rename(section)) },
    MenuItem(null, stringResource(Res.string.shelf_section_delete)) {
        onArrange(StudyArranging.AskDelete(section))
    },
)

/** The question before a word is taken out of the study, and before a section is deleted. */
@Composable
private fun Goes(
    asked: StudyAsked?,
    format: AppFormatter,
    onArrange: (StudyArranging) -> Unit,
    reducedMotion: Boolean,
) {
    val word = lastOf((asked as? StudyAsked.TakeOut)?.word)
    Question(
        visible = asked is StudyAsked.TakeOut,
        title = word?.let { stringResource(Res.string.shelf_remove_title, it.title()) }.orEmpty(),
        text = stringResource(Res.string.shelf_remove_word_body),
        yes = stringResource(Res.string.shelf_remove_yes),
        onAnswer = { onArrange(if (it) StudyArranging.TakeOut else StudyArranging.Leave) },
        reducedMotion = reducedMotion,
    )
    val section = lastOf((asked as? StudyAsked.DeleteSection)?.section)
    Question(
        visible = asked is StudyAsked.DeleteSection,
        title = section?.let {
            stringResource(Res.string.shelf_section_delete_title, format.written(it.name))
        }.orEmpty(),
        text = stringResource(Res.string.shelf_section_delete_body),
        yes = stringResource(Res.string.shelf_delete_yes),
        onAnswer = { onArrange(if (it) StudyArranging.Delete else StudyArranging.Leave) },
        reducedMotion = reducedMotion,
        keep = stringResource(Res.string.shelf_section_keep),
    )
}

/** «سؤال الدراسة» being written. One that is emptied and kept takes the question away. */
@Composable
private fun QuestionSheet(
    asked: StudyAsked.Question?,
    format: AppFormatter,
    onArrange: (StudyArranging) -> Unit,
    reducedMotion: Boolean,
) {
    val shown = lastOf(asked)
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asked != null) {
        if (asked != null) {
            focus.requestFocus()
            keyboard?.show()
        } else if (shown != null) {
            keyboard?.hide()
        }
    }
    ModalSheet(
        visible = asked != null,
        onDismiss = { onArrange(StudyArranging.Leave) },
        reducedMotion = reducedMotion,
        actions = {
            Button(
                stringResource(Res.string.shelf_rename_save),
                { onArrange(StudyArranging.QuestionDone) },
                Modifier.fillMaxWidth(),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            SheetHead(stringResource(Res.string.shelf_question))
            WordsField(
                text = shown?.text.orEmpty(),
                limit = StudyQuestion.LIMIT,
                placeholder = stringResource(Res.string.shelf_question_ask),
                format = format,
                onTyped = { onArrange(StudyArranging.QuestionTyped(it)) },
                focusRequester = focus,
                wrong = shown?.failed?.notKept(),
            )
        }
    }
}

/**
 * «اربط بدراسة»: the person's other studies, the last worked on first. A press ties one to this study; one that is tied
 * says so with its button, «فكّ الربط».
 */
@Composable
private fun TieSheet(
    asked: StudyAsked.Tie?,
    format: AppFormatter,
    onArrange: (StudyArranging) -> Unit,
    reducedMotion: Boolean,
) {
    val shown = lastOf(asked)
    ModalSheet(
        visible = asked != null,
        onDismiss = { onArrange(StudyArranging.Leave) },
        reducedMotion = reducedMotion,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            SheetHead(stringResource(Res.string.shelf_tie_to))
            RowList(inSheet = true) {
                shown?.others.orEmpty().forEachIndexed { index, (study, tied) ->
                    if (index > 0) Divider()
                    val name = format.written(study.name.orEmpty())
                    ListRow(
                        title = name,
                        subtitle = studyHolds(study, format),
                        icon = AppIcon.Collection,
                        trailing = if (tied) {
                            RowTrailing.Button(
                                stringResource(Res.string.shelf_untie),
                                { onArrange(StudyArranging.Tie(study.id, tied = false)) },
                                said = stringResource(Res.string.shelf_untie_said, name),
                            )
                        } else {
                            RowTrailing.None
                        },
                        onClick = if (tied) null else ({ onArrange(StudyArranging.Tie(study.id, tied = true)) }),
                    )
                }
            }
        }
    }
}
