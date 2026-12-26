package app.albayt.feature.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.news_allow
import app.albayt.feature.account.resources.news_answer
import app.albayt.feature.account.resources.news_answer_about
import app.albayt.feature.account.resources.news_closed
import app.albayt.feature.account.resources.news_failed_off
import app.albayt.feature.account.resources.news_failed_on
import app.albayt.feature.account.resources.news_kept
import app.albayt.feature.account.resources.news_message
import app.albayt.feature.account.resources.news_message_about
import app.albayt.feature.account.resources.news_names_nobody
import app.albayt.feature.account.resources.news_refused
import app.albayt.feature.account.resources.news_requests
import app.albayt.feature.account.resources.news_requests_about
import app.albayt.feature.account.resources.news_role
import app.albayt.feature.account.resources.news_role_about
import app.albayt.feature.account.resources.news_switch
import app.albayt.feature.account.resources.news_switch_off
import app.albayt.feature.account.resources.news_switch_on
import app.albayt.feature.account.resources.news_what
import app.albayt.feature.account.resources.news_working
import app.albayt.feature.account.resources.settings_news
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «أخبار حسابك» (ADR 0054): one switch, what the phone is told of under it, and what is kept for it.
 *
 * - **The switch** says in its second line which it is now. While the service is told of a choice a line says so,
 *   and the switch waits; a choice it could not be told is said under it, in its cause's words, with «أعد المحاولة».
 * - **Where the phone does not let the app notify,** a line says so with «اسمح», over everything else: the switch's
 *   choice is kept, and nothing arrives until the phone allows it.
 * - **What the phone is told of** is a list of plain rows: the answer to the person's request, a new message in its
 *   conversation, a role given; and, for one who answers requests, those. Each says what its notice does not say.
 * - **What is kept for it** is said last: this phone's address at the notification service, and when it goes.
 * - **Closed** to a person nobody is signed in as: its bar, one line, and the way back.
 */
@Composable
fun AccountNewsScreen(
    state: AccountNewsUiState,
    onIntent: (AccountNewsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val onBack = { onIntent(AccountNewsIntent.Back) }
    Page(stringResource(Res.string.settings_news), onBack, modifier) {
        if (state.closed) {
            EmptyState(
                title = stringResource(Res.string.news_closed),
                body = null,
                action = stringResource(Res.string.account_back),
                onAction = onBack,
                modifier = Modifier.padding(top = Space.s24),
                icon = AppIcon.Locked,
            )
            return@Page
        }
        if (!state.allowed) PhoneRefuses(onIntent)
        RowList(Modifier.padding(top = Space.s4)) {
            ListRow(
                title = stringResource(Res.string.news_switch),
                subtitle = stringResource(if (state.wanted) Res.string.news_switch_on else Res.string.news_switch_off),
                icon = AppIcon.Reminders,
                trailing = RowTrailing.Toggle(
                    checked = state.wanted,
                    onCheckedChange = { onIntent(AccountNewsIntent.Choose(it)) },
                    onLabel = stringResource(Res.string.settings_on),
                    offLabel = stringResource(Res.string.settings_off),
                ),
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20)) {
            Working(Res.string.news_working, state.working, reducedMotion)
            Failure(
                what = if (state.failedOn) Res.string.news_failed_on else Res.string.news_failed_off,
                problem = state.failed,
                onRetry = { onIntent(AccountNewsIntent.Retry) },
            )
        }
        SectionHeader(stringResource(Res.string.news_what), Modifier.sectionSpace())
        RowList {
            What(Res.string.news_answer, Res.string.news_answer_about)
            Divider()
            What(Res.string.news_message, Res.string.news_message_about)
            Divider()
            What(Res.string.news_role, Res.string.news_role_about)
            if (state.answers) {
                Divider()
                What(Res.string.news_requests, Res.string.news_requests_about)
            }
        }
        Note(Res.string.news_names_nobody, Modifier.padding(top = Space.s8))
        Note(Res.string.news_kept, Modifier.padding(top = Space.s4, bottom = Space.s24))
    }
}

/** The phone does not let the app notify: one line that says so, and «اسمح». */
@Composable
private fun PhoneRefuses(onIntent: (AccountNewsIntent) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Space.s8)) {
        BasicText(
            stringResource(Res.string.news_refused),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20),
        )
        // As wide as the rows under it.
        Button(
            text = stringResource(Res.string.news_allow),
            onClick = { onIntent(AccountNewsIntent.Allow) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8),
            kind = ButtonKind.Secondary,
        )
    }
}

/** One thing the phone is told of, and under it what its notice does not say. Nothing to press. */
@Composable
private fun What(title: StringResource, about: StringResource) {
    ListRow(title = stringResource(title), subtitle = stringResource(about))
}

/** A line of plain words under the rows. */
@Composable
private fun Note(words: StringResource, modifier: Modifier = Modifier) {
    BasicText(
        stringResource(words),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20),
    )
}
