package app.albayt.feature.moon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.platform.NotificationPermission
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_remind
import app.albayt.feature.moon.resources.moon_remind_all_off
import app.albayt.feature.moon.resources.moon_remind_allow
import app.albayt.feature.moon.resources.moon_remind_blocked
import app.albayt.feature.moon.resources.moon_remind_crescent
import app.albayt.feature.moon.resources.moon_remind_crescent_about
import app.albayt.feature.moon.resources.moon_remind_eclipses
import app.albayt.feature.moon.resources.moon_remind_eclipses_about
import app.albayt.feature.moon.resources.moon_remind_full
import app.albayt.feature.moon.resources.moon_remind_full_about
import app.albayt.feature.moon.resources.moon_remind_later
import app.albayt.feature.moon.resources.moon_remind_leave_text
import app.albayt.feature.moon.resources.moon_remind_leave_title
import app.albayt.feature.moon.resources.moon_remind_no_city
import app.albayt.feature.moon.resources.moon_remind_off
import app.albayt.feature.moon.resources.moon_remind_on
import app.albayt.feature.moon.resources.moon_remind_open_settings
import org.jetbrains.compose.resources.stringResource

/**
 * What a page with a reminder needs to know of the phone's leave to notify: whether notifications are [blocked]
 * (the person has not allowed them, or turned them off), and how to open the phone's own question or its settings.
 */
class NotifyLeave(val blocked: Boolean = false, val onOpenSettings: () -> Unit = {})

/**
 * The sheet «نبّهني» (design v10 H4c): three reminders, each off until the person turns it on, with one line that
 * says so. Without a city nothing can be worked out yet, and a line says the reminders come once one is chosen.
 * When something is on and the phone does not let the app notify, a line says so and offers the phone's settings.
 */
@Composable
internal fun ColumnScope.RemindersSheetContent(
    kinds: Set<MoonReminderKind>,
    hasCity: Boolean,
    leave: NotifyLeave,
    onRemind: (MoonReminderKind, Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    BasicText(
        stringResource(Res.string.moon_remind),
        style = AppTheme.text.subhead.copy(color = colors.text),
        modifier = Modifier.semantics { heading() },
    )
    RowList(inSheet = true) {
        ReminderRow(MoonReminderKind.Crescent, kinds, onRemind)
        Divider()
        ReminderRow(MoonReminderKind.FullMoon, kinds, onRemind)
        Divider()
        ReminderRow(MoonReminderKind.Eclipses, kinds, onRemind)
    }
    val quiet = AppTheme.text.caption.copy(color = colors.textMuted)
    BasicText(stringResource(Res.string.moon_remind_all_off), style = quiet)
    if (!hasCity) BasicText(stringResource(Res.string.moon_remind_no_city), style = quiet)
    if (leave.blocked && kinds.isNotEmpty()) {
        BasicText(stringResource(Res.string.moon_remind_blocked), style = AppTheme.text.meta.copy(color = colors.text))
        Button(
            stringResource(Res.string.moon_remind_open_settings),
            leave.onOpenSettings,
            Modifier.fillMaxWidth(),
            ButtonKind.Secondary,
        )
    }
}

@Composable
private fun ReminderRow(
    kind: MoonReminderKind,
    kinds: Set<MoonReminderKind>,
    onRemind: (MoonReminderKind, Boolean) -> Unit,
) {
    val (title, about) = when (kind) {
        MoonReminderKind.Crescent -> Res.string.moon_remind_crescent to Res.string.moon_remind_crescent_about
        MoonReminderKind.FullMoon -> Res.string.moon_remind_full to Res.string.moon_remind_full_about
        MoonReminderKind.Eclipses -> Res.string.moon_remind_eclipses to Res.string.moon_remind_eclipses_about
    }
    ListRow(
        title = stringResource(title),
        subtitle = stringResource(about),
        trailing = reminderSwitch(kind in kinds) { onRemind(kind, it) },
    )
}

/** A switch for a reminder, with what it says of itself to a screen reader. */
@Composable
internal fun reminderSwitch(on: Boolean, onChange: (Boolean) -> Unit) = RowTrailing.Toggle(
    checked = on,
    onCheckedChange = onChange,
    onLabel = stringResource(Res.string.moon_remind_on),
    offLabel = stringResource(Res.string.moon_remind_off),
)

/**
 * Asks before the phone asks (design v10, permissions): the first time a reminder is turned on while the app may
 * not notify, a small sheet says why it needs to. «اسمح» turns the reminder on and opens the phone's own question,
 * or its settings where the phone asks no more; «ليس الآن» leaves the reminder off and asks nothing, so it can be
 * asked again.
 */
class ReminderLeave internal constructor(private val notifications: NotificationPermission) {

    /** What turning the reminder on does, while the sheet waits for an answer. */
    private var pending by mutableStateOf<(() -> Unit)?>(null)

    val asking: Boolean get() = pending != null

    /** What the reminders' pages show of the phone's leave. */
    val leave: NotifyLeave get() = NotifyLeave(blocked = !notifications.allowed, onOpenSettings = ::openSettings)

    /** Turns a reminder on by [action]: at once where the app may notify, after the sheet where it may not. */
    fun turnOn(action: () -> Unit) {
        if (notifications.allowed) action() else pending = action
    }

    fun allow() {
        pending?.invoke()
        pending = null
        notifications.request(orSettings = true)
    }

    fun later() {
        pending = null
    }

    private fun openSettings() = notifications.request(orSettings = true)
}

@Composable
fun rememberReminderLeave(): ReminderLeave {
    val notifications = rememberNotificationPermission()
    return remember(notifications) { ReminderLeave(notifications) }
}

/** The sheet of [ReminderLeave], always dark like the moon's pages it stands over. */
@Composable
fun ReminderLeaveSheet(leave: ReminderLeave, reducedMotion: Boolean) = LeaveSheet(
    asking = leave.asking,
    words = stringResource(Res.string.moon_remind_leave_title) to stringResource(Res.string.moon_remind_leave_text),
    onAllow = leave::allow,
    onLater = leave::later,
    reducedMotion = reducedMotion,
)

/** A small sheet that says, before the phone asks, what its question is for: a title and one line, and two answers. */
@Composable
internal fun LeaveSheet(
    asking: Boolean,
    words: Pair<String, String>,
    onAllow: () -> Unit,
    onLater: () -> Unit,
    reducedMotion: Boolean,
) {
    AppTheme(mode = ThemeMode.Dark) {
        ModalSheet(
            visible = asking,
            onDismiss = onLater,
            reducedMotion = reducedMotion,
            // The two answers stay at the sheet's bottom while its words scroll (the board's Z5).
            actions = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                    modifier = Modifier.padding(top = Space.s4),
                ) {
                    Button(stringResource(Res.string.moon_remind_allow), onAllow, Modifier.fillMaxWidth())
                    Button(
                        stringResource(Res.string.moon_remind_later),
                        onLater,
                        Modifier.fillMaxWidth(),
                        ButtonKind.Secondary,
                    )
                }
            },
        ) {
            SheetText(title = words.first, text = words.second)
        }
    }
}
