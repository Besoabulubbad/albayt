package app.albayt.feature.shelf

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
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.StudyQuestion
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.notKept
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_collection_name
import app.albayt.feature.shelf.resources.shelf_collection_name_limit
import app.albayt.feature.shelf.resources.shelf_collection_name_taken
import app.albayt.feature.shelf.resources.shelf_collection_new
import app.albayt.feature.shelf.resources.shelf_collection_question
import app.albayt.feature.shelf.resources.shelf_collection_start
import app.albayt.feature.shelf.resources.shelf_collection_yours
import app.albayt.feature.shelf.resources.shelf_question_ask
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet that asks for a collection's name, for a new one («جديدة») and for one renamed («أعد التسمية»), as
 * «أضف إلى دراسة» asks in the reader (docs/specs/screens.md): its head, the field, in use with the keyboard up as
 * soon as it opens, a line under it that says how long a name may be, or that another collection has this name, and
 * its button, which stays at the sheet's bottom and cannot be pressed until the name can be kept.
 *
 * [name] is null while nothing is asked; what the sheet showed stays in it while it leaves. [head] and [button] are
 * the sheet's own words: «دراسة جديدة» and «أضف», or «أعد التسمية» and «احفظ».
 */
@Composable
internal fun NameSheet(
    name: TypedName?,
    head: String,
    button: String,
    format: AppFormatter,
    onTyped: (String) -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    reducedMotion: Boolean,
    below: @Composable () -> Unit = {},
) {
    val shown = lastOf(name)
    ModalSheet(
        visible = name != null,
        onDismiss = onDismiss,
        reducedMotion = reducedMotion,
        actions = { Button(button, onDone, Modifier.fillMaxWidth(), enabled = shown?.usable == true) },
    ) {
        if (shown != null) NameAsking(shown, asking = name != null, head, format, onTyped, onDone, below)
    }
}

/**
 * «دراسة جديدة» on the shelf (design v10 Q9e): the sheet of a name, and under it the [question] the study asks, which
 * may be left out, where its words are kept, and «ابدأ», which opens the study.
 */
@Composable
internal fun NewStudySheet(
    name: TypedName?,
    question: String,
    format: AppFormatter,
    onIntent: (ShelfIntent) -> Unit,
    reducedMotion: Boolean,
) = NameSheet(
    name = name,
    head = stringResource(Res.string.shelf_collection_new),
    button = stringResource(Res.string.shelf_collection_start),
    format = format,
    onTyped = { onIntent(ShelfIntent.NameTyped(it)) },
    onDone = { onIntent(ShelfIntent.NameDone) },
    onDismiss = { onIntent(ShelfIntent.NewCollection(asking = false)) },
    reducedMotion = reducedMotion,
) {
    val muted = AppTheme.colors.textMuted
    BasicText(
        stringResource(Res.string.shelf_collection_question),
        style = AppTheme.text.label.copy(color = muted),
        modifier = Modifier.padding(top = Space.s4),
    )
    WordsField(
        text = question,
        limit = StudyQuestion.LIMIT,
        placeholder = stringResource(Res.string.shelf_question_ask),
        format = format,
        onTyped = { onIntent(ShelfIntent.QuestionTyped(it)) },
    )
    BasicText(stringResource(Res.string.shelf_collection_yours), style = AppTheme.text.meta.copy(color = muted))
}

@Composable
private fun NameAsking(
    name: TypedName,
    asking: Boolean,
    head: String,
    format: AppFormatter,
    onTyped: (String) -> Unit,
    onDone: () -> Unit,
    below: @Composable () -> Unit,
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
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(head)
        NameField(
            value = name.text,
            onValueChange = onTyped,
            placeholder = stringResource(Res.string.shelf_collection_name),
            note = when {
                name.taken -> stringResource(Res.string.shelf_collection_name_taken)
                name.failed != null -> name.failed.notKept()
                else ->
                    stringResource(Res.string.shelf_collection_name_limit, format.digits(CollectionNames.MAX_LENGTH))
            },
            refusing = name.taken || name.failed != null,
            onDone = onDone,
            focusRequester = focus,
        )
        below()
    }
}

/** The head of a sheet (the board's `t-sub` over a sheet's list, Q3d), a heading for a screen reader. */
@Composable
internal fun SheetHead(text: String) {
    BasicText(
        text,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

/** [value], or the last one there was: what a sheet showed stays in it while it leaves. */
@Composable
internal fun <T : Any> lastOf(value: T?): T? {
    val kept = remember { arrayOfNulls<Any>(1) }
    if (value != null) kept[0] = value
    @Suppress("UNCHECKED_CAST")
    return kept[0] as T?
}
