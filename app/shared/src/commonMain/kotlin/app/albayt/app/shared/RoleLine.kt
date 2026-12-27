package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_role_done
import app.albayt.app.shared.resources.shell_role_given
import app.albayt.app.shared.resources.shell_role_moderator
import app.albayt.app.shared.resources.shell_role_moderator_where
import app.albayt.app.shared.resources.shell_role_owner
import app.albayt.app.shared.resources.shell_role_owner_where
import app.albayt.app.shared.resources.shell_role_reciter
import app.albayt.app.shared.resources.shell_role_reciter_where
import app.albayt.app.shared.resources.shell_role_senior
import app.albayt.app.shared.resources.shell_role_senior_where
import app.albayt.app.shared.resources.shell_role_taken
import app.albayt.core.designsystem.component.HeadLine
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.RoleChanged
import app.albayt.core.domain.RoleNews
import app.albayt.core.live.Role
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The line that says a role was given or taken (design v10 H1e), when its person has not read it yet, for the place
 * under the main page's head: after the app's update and before the line about usage data. «تمّ» takes it away. Null
 * while there is nothing to say.
 */
@Composable
internal fun roleLine(): (@Composable () -> Unit)? {
    val news = koinInject<RoleNews>()
    LaunchedEffect(news) { news.follow() }
    val changed by news.line.collectAsState()
    return changed?.let { { RoleLine(it, onRead = news::read) } }
}

/**
 * A role given says which, and where what comes with it is; a role taken is "one quiet line" and says only that. Both
 * name the role and never describe the person, so each holds for anyone (docs/design-requests.md).
 */
@Composable
internal fun RoleLine(changed: RoleChanged, onRead: () -> Unit) {
    val given = changed.now.holdsARole
    val role = (if (given) changed.now else changed.was).words() ?: return
    HeadLine(
        title = stringResource(
            if (given) Res.string.shell_role_given else Res.string.shell_role_taken,
            stringResource(role.name),
        ),
        icon = AppIcon.Rules,
        text = if (given) stringResource(role.where) else null,
        action = LineAction(stringResource(Res.string.shell_role_done), onRead),
    )
}

/** A role as a sentence names it, and where what it gives is found. */
private class RoleWords(val name: StringResource, val where: StringResource)

private fun Role.words(): RoleWords? = when (this) {
    Role.Visitor, Role.Member -> null
    Role.Reciter -> RoleWords(Res.string.shell_role_reciter, Res.string.shell_role_reciter_where)
    Role.Moderator -> RoleWords(Res.string.shell_role_moderator, Res.string.shell_role_moderator_where)
    Role.SeniorModerator -> RoleWords(Res.string.shell_role_senior, Res.string.shell_role_senior_where)
    Role.Owner, Role.TopOwner -> RoleWords(Res.string.shell_role_owner, Res.string.shell_role_owner_where)
}
