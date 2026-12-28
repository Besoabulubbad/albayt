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
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.PersonRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_failed_because
import app.albayt.feature.account.resources.accounts_nameless
import app.albayt.feature.account.resources.blocked_empty_text
import app.albayt.feature.account.resources.blocked_failed
import app.albayt.feature.account.resources.blocked_text
import app.albayt.feature.account.resources.blocked_title
import app.albayt.feature.account.resources.blocked_undo
import app.albayt.feature.account.resources.blocked_zero
import org.jetbrains.compose.resources.stringResource

/**
 * «المحجوبون», stateless (docs/specs/screens/account.md): what being blocked means, in one sentence, and a row for
 * each person with «ألغِ الحجب». With nobody in it the page says so, and where a person is blocked from.
 */
@Composable
fun BlockedScreen(state: BlockedUiState, onIntent: (BlockedIntent) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Page(stringResource(Res.string.blocked_title), { onIntent(BlockedIntent.Back) }, Modifier) {
            if (state.people.isEmpty()) {
                EmptyState(
                    title = stringResource(Res.string.blocked_zero),
                    body = stringResource(Res.string.blocked_empty_text),
                    action = null,
                    onAction = {},
                )
                return@Page
            }
            BasicText(
                stringResource(Res.string.blocked_text),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(bottom = Space.s10),
            )
            RowList {
                state.people.forEachIndexed { index, person ->
                    if (index > 0) Divider()
                    PersonRow(
                        name = person.name ?: stringResource(Res.string.accounts_nameless),
                        picture = person.picture,
                        trailing = RowTrailing.Button(
                            stringResource(Res.string.blocked_undo),
                            onClick = { onIntent(BlockedIntent.Unblock(person.id)) },
                        ),
                    )
                }
            }
        }
        NotLetGo(state, onIntent)
    }
}

/** Why the last «ألغِ الحجب» was not done, over the page's foot. */
@Composable
private fun NotLetGo(state: BlockedUiState, onIntent: (BlockedIntent) -> Unit) {
    val words = state.failed?.words() ?: return
    val retry = words.action(ProblemButton.Retry)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Toast(
            stringResource(Res.string.account_failed_because, stringResource(Res.string.blocked_failed), words.body),
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Warning,
            action = retry,
            onAction = if (retry != null) ({ onIntent(BlockedIntent.Retry) }) else null,
        )
    }
}
