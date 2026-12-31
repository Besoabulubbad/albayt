package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_reminders_ok
import app.albayt.app.shared.resources.shell_reminders_open
import app.albayt.app.shared.resources.shell_reminders_text
import app.albayt.app.shared.resources.shell_reminders_title
import app.albayt.core.common.Problems
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.component.HeadNotice
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.MoonRemindersAsked
import app.albayt.core.platform.rememberNotificationPermission
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The line that says the moon's reminders a person asked for do not reach them, since the phone does not let the app
 * notify (docs/specs/errors.md, I11): notifications may be turned off long after a reminder was set, and until now
 * only the sheet «نبّهني» said so. It is said once, until the phone lets the app notify and stops again. Null while
 * there is nothing to say.
 */
@Composable
internal fun remindersLine(): (@Composable () -> Unit)? {
    val asked = koinInject<MoonRemindersAsked>()
    val settings = koinInject<AppSettings>()
    val notifications = rememberNotificationPermission()
    val scope = rememberCoroutineScope()
    val wanted by remember(asked) {
        asked.changes.map { (choices, _) -> choices.kinds.isNotEmpty() || choices.moments.isNotEmpty() }
    }.collectAsState(false)
    // Taken as said until the phone has answered, so that the line never shows for a moment and goes.
    val said by settings.silentRemindersSaid.collectAsState(true)
    LaunchedEffect(notifications.allowed) {
        underNet {
            if (notifications.allowed && settings.silentRemindersSaid.first()) settings.setSilentRemindersSaid(false)
        }
    }
    if (!wanted || said || notifications.allowed) return null

    fun read() {
        scope.launch { underNet { settings.setSilentRemindersSaid(true) }?.let(Problems::unanswered) }
    }
    return {
        HeadNotice(
            title = stringResource(Res.string.shell_reminders_title),
            text = stringResource(Res.string.shell_reminders_text),
            first = LineAction(stringResource(Res.string.shell_reminders_open)) {
                read()
                notifications.request(orSettings = true)
            },
            second = LineAction(stringResource(Res.string.shell_reminders_ok), ::read),
        )
    }
}
