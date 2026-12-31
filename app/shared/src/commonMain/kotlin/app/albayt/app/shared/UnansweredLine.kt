package app.albayt.app.shared

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.ui.ProblemLines
import app.albayt.core.ui.ShellLines
import app.albayt.core.ui.lines
import app.albayt.core.ui.words
import kotlinx.coroutines.delay

/**
 * A failure that reached the net and that no screen answered, said by the shell (docs/specs/errors.md, version 2,
 * "Nothing the net takes is silent"). A press whose work threw what nothing caught used to close the app; with the
 * net it did nothing, and nobody was told. Now the cause's own line stands over whatever page is in front, as the
 * design system's line of confirmation: «حدث خلل لم نتوقعه.» for what nothing foresaw.
 *
 * - It is the dark line with the mark of a failure in the place of a confirmation's check, and no red (the answers,
 *   round 5, "A failure that belongs to no page").
 * - It stays six seconds, two more than a confirmation, and then goes; it has no button, since the shell cannot do
 *   the page's work again.
 * - It is a polite live region: a screen reader says it once, when it appears.
 * - One line at a time. A failure that comes while a line stands takes its place and its time starts over, so three
 *   that fail at once are one line.
 * - A screen that says its own failure never reaches here (`ScreenViewModel.failed`), so there is no second line.
 *
 * [onSaid] is told each failure as its line is shown.
 */
@Composable
internal fun BoxScope.UnansweredLine(onSaid: (Cause) -> Unit = {}) {
    var standing by remember { mutableStateOf<Standing?>(null) }
    val tell by rememberUpdatedState(onSaid)
    LaunchedEffect(Unit) {
        var said = 0
        Problems.unanswered.collect { cause ->
            standing = Standing(++said, Problem.of(cause).lines())
            tell(cause)
        }
    }
    LaunchedEffect(Unit) {
        // What a page that closed left to be said, in its own sentence. It is no failure, and is not counted.
        var said = 0
        ShellLines.said.collect { named -> standing = Standing(--said, named.lines) }
    }
    val line = standing ?: return
    LaunchedEffect(line) {
        delay(LINE_MS)
        if (standing == line) standing = null
    }
    val words = line.lines?.words() ?: return
    PageColumn(Modifier.align(Alignment.BottomCenter)) {
        Toast(
            text = words.line,
            icon = AppIcon.Warning,
            modifier = Modifier.padding(Space.screenGutter).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** The line that stands now, numbered, so that two of one cause are two lines. */
private data class Standing(val number: Int, val lines: ProblemLines?)

/** How long the line of a failure that belongs to no page stays (the answers, round 5: six seconds). */
private const val LINE_MS = 6_000L
