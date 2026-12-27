package app.albayt.feature.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.part_not_here
import app.albayt.feature.account.resources.part_study
import app.albayt.feature.account.resources.sets_failed
import app.albayt.feature.account.resources.sets_last_known
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// What the pages of what an owner sets share (design v10 O6 to O8).

/**
 * What stands under the bar of a page of what an owner sets. With something [known], [content], and over it one line
 * where the service could not be asked again: why, and that this is what was last known. With nothing known, [blocks]
 * while the service is asked, once the wait has lasted; or why it could not be, with «أعد المحاولة».
 */
@Composable
internal fun KnownOrAsked(
    fetching: Fetching,
    known: Boolean,
    onRetry: () -> Unit,
    blocks: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val problem = (fetching as? Fetching.Failed)?.problem?.words()
    val waited = rememberLoadingBlocksShown(!known && problem == null)
    when {
        known -> {
            if (problem != null) {
                SystemLine(
                    stringResource(Res.string.sets_last_known, problem.line),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            content()
        }
        problem != null -> EmptyState(
            title = stringResource(Res.string.sets_failed),
            body = problem.body,
            action = problem.action(ProblemButton.Retry),
            onAction = onRetry,
            modifier = Modifier.padding(top = Space.s24),
        )
        waited -> blocks()
    }
}

/** A quiet line under a list or a card (the board's `t-cap`): what it means, or what waits. */
@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20, vertical = Space.s4),
    )
}

/** A line that says what became of a press, told to a screen reader when it comes. */
@Composable
internal fun SaidLine(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** A part's own name. */
internal fun AppPart.title(): StringResource = when (this) {
    AppPart.Study -> Res.string.part_study
}

/** «لم يصل قسم «دراسة» إلى البيت بعد. …», for a part whose place in the app is not built, and null for any other. */
@Composable
internal fun AppPart.waits(): String? =
    if (here) null else stringResource(Res.string.part_not_here, stringResource(title()))
