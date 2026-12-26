package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.AppSettings
import app.albayt.core.platform.NotificationPermission
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.notice_leave_allow
import app.albayt.feature.account.resources.notice_leave_later
import app.albayt.feature.account.resources.notice_leave_text
import app.albayt.feature.account.resources.notice_leave_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The phone's leave to notify of the account, asked for when it first means something (ADR 0054): a request to
 * recite was sent, and an answer will come to it. It is asked once, by a sheet with one plain line that says why,
 * before the phone's own question ([NoticeLeaveSheet]); sending never waits for it.
 *
 * Nothing is asked of a phone that already lets the app notify, of a person who turned the account's notices off,
 * or in a build whose service tells no phone: no page asks for a leave that would change nothing.
 */
internal class NoticeLeave(
    private val settings: AppSettings,
    private val notifications: NotificationPermission,
    private val notices: Notices,
    private val scope: CoroutineScope,
) {
    /** Whether the sheet is up. */
    var asking by mutableStateOf(false)
        private set

    /** A request was sent. */
    fun sent() {
        val wanted = (notices.state.value as? NoticesState.Here)?.wanted == true
        if (!wanted || notifications.allowed) return
        scope.launch {
            underNet {
                if (!settings.accountLeaveAsked.first()) {
                    settings.setAccountLeaveAsked()
                    asking = true
                }
            }
        }
    }

    /** «اسمح»: the phone's own question, or its settings where it asks no more. */
    fun allow() {
        asking = false
        notifications.request(orSettings = true)
    }

    /** «ليس الآن»: the app does not ask by itself again. */
    fun later() {
        asking = false
    }
}

/** The leave as a page holds it. Whenever the phone's answer changes, the seam reads the leave again. */
@Composable
internal fun rememberNoticeLeave(): NoticeLeave {
    val settings = koinInject<AppSettings>()
    val notices = koinInject<Notices>()
    val notifications = rememberNotificationPermission()
    val scope = rememberCoroutineScope()
    val allowed = notifications.allowed
    LaunchedEffect(notices, allowed) { notices.leaveAnswered() }
    return remember(settings, notifications, notices, scope) { NoticeLeave(settings, notifications, notices, scope) }
}

/**
 * Before the phone's own question about notifications (the sheet is X1's, with words for a request's answer):
 * «اسمح» opens the phone's question; «ليس الآن» does not, and the app does not ask by itself again.
 */
@Composable
internal fun NoticeLeaveSheet(visible: Boolean, onAllow: () -> Unit, onLater: () -> Unit, reducedMotion: Boolean) {
    ModalSheet(
        visible = visible,
        onDismiss = onLater,
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(stringResource(Res.string.notice_leave_allow), onAllow, Modifier.fillMaxWidth())
                Button(
                    stringResource(Res.string.notice_leave_later),
                    onLater,
                    Modifier.fillMaxWidth(),
                    ButtonKind.Secondary,
                )
            }
        },
    ) {
        SheetText(
            title = stringResource(Res.string.notice_leave_title),
            text = stringResource(Res.string.notice_leave_text),
        )
    }
}
