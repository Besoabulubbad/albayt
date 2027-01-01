package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.domain.WordsLimit
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.lines
import app.albayt.core.ui.words
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_collection_name_limit
import app.albayt.feature.shelf.resources.shelf_note_count
import app.albayt.feature.shelf.resources.shelf_retry
import org.jetbrains.compose.resources.stringResource

/**
 * The field a person's own words of several lines are written in: a note's, a note's on a root, a finding's, and a
 * study's question. Near the most it may hold ([limit]) the count stands under its end; once it holds all it may, the
 * line under it says so, or [wrong], why what was written could not be kept. Otherwise that line is [about], where
 * the page has something to say of the words.
 */
@Composable
internal fun WordsField(
    text: String,
    limit: WordsLimit,
    placeholder: String,
    format: AppFormatter,
    onTyped: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    about: String? = null,
    wrong: String? = null,
    finding: Boolean = false,
) {
    val full = text.length >= limit.most
    NoteField(
        value = text,
        onValueChange = onTyped,
        placeholder = placeholder,
        modifier = modifier,
        note = when {
            wrong != null -> wrong
            full -> stringResource(Res.string.shelf_collection_name_limit, format.digits(limit.most))
            else -> about
        },
        refusing = full || wrong != null,
        count = if (text.length >= limit.near) {
            stringResource(Res.string.shelf_note_count, format.digits(text.length), format.digits(limit.most))
        } else {
            null
        },
        focusRequester = focusRequester,
        study = finding,
    )
}

/**
 * What could not be done with the words on the page, said under their field ([what]: «تعذّر حفظ الملاحظة.»), with the
 * way to try again at the line's end. From large text the button goes under the words, at their end (design answers,
 * "Sizes"). A full phone is the one cause the person can do something about; of the rest the row says [what] alone.
 */
@Composable
internal fun NotDone(what: String, by: Cause?, onTryAgain: () -> Unit) {
    val words = if (by == Cause.Storage) "$what ${by.lines().words().body}" else what
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted)
    // Said when it comes, without moving the reader off the field.
    val said = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val again = @Composable { Button(stringResource(Res.string.shelf_retry), onTryAgain, kind = ButtonKind.Text) }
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

/**
 * A page whose words could not be read: what could not be done, then why and what the person can do, then the one
 * button (the board's U5). A page with no [problem] named is something the app did not expect.
 */
@Composable
internal fun Unread(title: String, problem: Problem?, onRetry: () -> Unit, onBack: () -> Unit) {
    val words = (problem ?: Problem.of(Cause.Unexpected)).words()
    EmptyState(
        title = title,
        body = words?.body,
        action = words?.action(ProblemButton.Retry, ProblemButton.Back),
        onAction = if (words?.button == ProblemButton.Back) onBack else onRetry,
    )
}
