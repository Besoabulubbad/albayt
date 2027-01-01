package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.study_soon
import org.jetbrains.compose.resources.stringResource

/**
 * A way into a part of the app that the house closed for this person (design v10 Q8L): it stays in its place with its
 * own [icon], says «قريبًا», and ends with the lock. Nothing of it is pressed.
 */
@Composable
fun LockedRow(title: String, icon: AppIcon) = ListRow(
    title = title,
    subtitle = stringResource(Res.string.study_soon),
    icon = icon,
    trailing = RowTrailing.Mark(AppIcon.Locked),
    onClick = null,
)
