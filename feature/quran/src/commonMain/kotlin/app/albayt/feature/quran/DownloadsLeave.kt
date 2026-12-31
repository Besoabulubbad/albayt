package app.albayt.feature.quran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
import app.albayt.feature.quran.resources.Res
import app.albayt.feature.quran.resources.downloads_leave_allow
import app.albayt.feature.quran.resources.downloads_leave_later
import app.albayt.feature.quran.resources.downloads_leave_text
import app.albayt.feature.quran.resources.downloads_leave_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The phone's leave to show a download in its notifications, asked for once, at the first download, by a sheet that
 * says why before the phone's own question (design v10, permissions; docs/specs/errors.md, C10). The download never
 * waits for the answer. After it, the row «أظهر التنزيل في الإشعارات» is the way.
 */
internal class DownloadsLeave(
    private val settings: AppSettings,
    private val notifications: NotificationPermission,
    private val scope: CoroutineScope,
) {
    /** Whether the sheet is up. */
    var asking by mutableStateOf(false)
        private set

    /** A download was asked for. */
    fun started() {
        if (notifications.allowed) return
        scope.launch {
            underNet {
                if (!settings.downloadsLeaveAsked.first()) {
                    settings.setDownloadsLeaveAsked()
                    asking = true
                }
            }
        }
    }

    fun allow() {
        asking = false
        notifications.request()
    }

    fun later() {
        asking = false
    }
}

@Composable
internal fun rememberDownloadsLeave(notifications: NotificationPermission): DownloadsLeave {
    val settings = koinInject<AppSettings>()
    val scope = rememberCoroutineScope()
    return remember(settings, notifications, scope) { DownloadsLeave(settings, notifications, scope) }
}

@Composable
internal fun DownloadsLeaveSheet(leave: DownloadsLeave, reducedMotion: Boolean) = ModalSheet(
    visible = leave.asking,
    onDismiss = leave::later,
    reducedMotion = reducedMotion,
    // The two answers stay at the sheet's bottom while its words scroll (the board's Z5).
    actions = {
        Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            Button(stringResource(Res.string.downloads_leave_allow), leave::allow, Modifier.fillMaxWidth())
            Button(
                stringResource(Res.string.downloads_leave_later),
                leave::later,
                Modifier.fillMaxWidth(),
                ButtonKind.Secondary,
            )
        }
    },
) {
    SheetText(
        title = stringResource(Res.string.downloads_leave_title),
        text = stringResource(Res.string.downloads_leave_text),
    )
}
