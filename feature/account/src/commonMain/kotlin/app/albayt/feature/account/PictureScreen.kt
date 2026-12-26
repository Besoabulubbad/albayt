package app.albayt.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.PicturePicker
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_failed_because
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.picture_letter
import app.albayt.feature.account.resources.picture_letter_line
import app.albayt.feature.account.resources.picture_text
import app.albayt.feature.account.resources.picture_title
import org.jetbrains.compose.resources.stringResource

/**
 * «صورتك», stateless (design v10 A1c): the page's two opening lines, then the design system's picker, which draws
 * the row «حرف اسمك» and the thirty-six pictures under their four groups' names and marks the chosen one.
 *
 * A choice that could not be kept is said in a line at the page's foot, over the pictures wherever the page was
 * scrolled to, in its cause's own words, with «أعد المحاولة». The line stays until the choice is made again or
 * another is made.
 *
 * Nothing is drawn for a page with nobody to choose for: it is leaving.
 */
@Composable
fun PictureScreen(state: PictureUiState, onIntent: (PictureIntent) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Page(stringResource(Res.string.picture_title), { onIntent(PictureIntent.Back) }, Modifier) {
            val name = state.name ?: return@Page
            BasicText(
                stringResource(Res.string.picture_text),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(bottom = Space.s10),
            )
            PicturePicker(
                name = name,
                chosen = state.chosen,
                onChoose = { onIntent(PictureIntent.Choose(it)) },
                letterTitle = stringResource(Res.string.picture_letter),
                letterLine = stringResource(Res.string.picture_letter_line),
            )
        }
        val words = state.failed?.words()
        if (words != null) {
            val said = stringResource(
                Res.string.account_failed_because,
                stringResource(Res.string.account_save_failed),
                words.body,
            )
            val retry = words.action(ProblemButton.Retry)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Toast(
                    said,
                    modifier = Modifier
                        .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    icon = AppIcon.Warning,
                    action = retry,
                    onAction = if (retry != null) ({ onIntent(PictureIntent.Retry) }) else null,
                )
            }
        }
    }
}
