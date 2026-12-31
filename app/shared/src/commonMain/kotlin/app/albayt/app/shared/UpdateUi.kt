package app.albayt.app.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_notify_leave_allow
import app.albayt.app.shared.resources.shell_notify_leave_text
import app.albayt.app.shared.resources.shell_notify_leave_title
import app.albayt.app.shared.resources.shell_update_after_closed
import app.albayt.app.shared.resources.shell_update_after_notice
import app.albayt.app.shared.resources.shell_update_after_opens
import app.albayt.app.shared.resources.shell_update_after_opens_or_icon
import app.albayt.app.shared.resources.shell_update_after_opens_or_notice
import app.albayt.app.shared.resources.shell_update_available
import app.albayt.app.shared.resources.shell_update_bad_file
import app.albayt.app.shared.resources.shell_update_downloading
import app.albayt.app.shared.resources.shell_update_downloading_text
import app.albayt.app.shared.resources.shell_update_failed
import app.albayt.app.shared.resources.shell_update_install
import app.albayt.app.shared.resources.shell_update_installing
import app.albayt.app.shared.resources.shell_update_later
import app.albayt.app.shared.resources.shell_update_leave_continue
import app.albayt.app.shared.resources.shell_update_leave_text
import app.albayt.app.shared.resources.shell_update_leave_title
import app.albayt.app.shared.resources.shell_update_no_connection
import app.albayt.app.shared.resources.shell_update_no_space
import app.albayt.app.shared.resources.shell_update_now
import app.albayt.app.shared.resources.shell_update_ready
import app.albayt.app.shared.resources.shell_update_required_caption
import app.albayt.app.shared.resources.shell_update_required_text
import app.albayt.app.shared.resources.shell_update_required_title
import app.albayt.app.shared.resources.shell_update_retry
import app.albayt.app.shared.resources.shell_update_version
import app.albayt.core.common.Cause
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.HeadLine
import app.albayt.core.designsystem.component.LevelBar
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.designsystem.component.MarkMessage
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.TurningRing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.AppSettings
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.NotificationPermission
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.lines
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Whether «ثبّت» was pressed and Android's installer is not done ([now]), what becomes of the app after it ([after]),
 * and whether its ring stands still.
 */
internal class Installing(val now: Boolean, val after: AfterInstall, val still: Boolean)

/**
 * The update as one line under the main page's head (design v10 U1, U2, U5): a version is ready, it is on its way,
 * it is here, or it stopped and why. It stays until the person updates, and never blocks the page. While the
 * version waits for the person («حدّث», «ثبّت»), the line also says what it brings (owner, 24 December 2026).
 *
 * From «ثبّت» until Android's installer is done ([installing]) the line says so, with a turning ring where the
 * button was: the press is answered at once, however long Android takes to show its own screens. Under it, in the
 * version's place, is what becomes of the app: Android is about to close it.
 */
@Composable
internal fun UpdateLine(
    found: UpdateState.Found,
    installing: Installing,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val format = formatter()
    when (found) {
        is UpdateState.Available -> HeadLine(
            title = stringResource(Res.string.shell_update_available),
            text = stringResource(Res.string.shell_update_version, format.version(found.release.version.name)),
            icon = AppIcon.Download,
            action = LineAction(stringResource(Res.string.shell_update_now), onDownload),
            note = found.release.whatItBrings(),
        )
        is UpdateState.Downloading -> HeadLine(
            title = stringResource(Res.string.shell_update_downloading, format.percent(found.percent())),
            text = stringResource(Res.string.shell_update_downloading_text),
            icon = AppIcon.Download,
            progress = found.fraction,
        )
        is UpdateState.Ready -> HeadLine(
            title = stringResource(
                if (installing.now) Res.string.shell_update_installing else Res.string.shell_update_ready,
            ),
            text = if (installing.now) {
                installing.after.line()
            } else {
                stringResource(Res.string.shell_update_version, format.version(found.release.version.name))
            },
            icon = AppIcon.Download,
            action = LineAction(stringResource(Res.string.shell_update_install), onInstall),
            working = installing.now,
            still = installing.still,
            note = found.release.whatItBrings().takeUnless { installing.now },
        )
        is UpdateState.Failed -> HeadLine(
            title = stringResource(Res.string.shell_update_failed),
            text = failure(found.failure),
            icon = AppIcon.Warning,
            // An install the phone blocked has its file: the way on is to install, never to fetch again.
            action = if (found.failure == UpdateFailure.Blocked) {
                LineAction(stringResource(Res.string.shell_update_install), onInstall)
            } else {
                LineAction(stringResource(Res.string.shell_update_retry), onDownload)
            },
        )
    }
}

/** What becomes of the app once Android has installed its update: said before Android closes it. */
@Composable
private fun AfterInstall.line(): String = stringResource(
    when (this) {
        AfterInstall.OpensAgain -> Res.string.shell_update_after_opens
        AfterInstall.OpensOrNotice -> Res.string.shell_update_after_opens_or_notice
        AfterInstall.OpensOrStays -> Res.string.shell_update_after_opens_or_icon
        AfterInstall.NoticeOpens -> Res.string.shell_update_after_notice
        AfterInstall.StaysClosed -> Res.string.shell_update_after_closed
    },
)

/** What the version brings, as its release wrote it; null when it says nothing. */
@Composable
private fun AppRelease.whatItBrings(): String? =
    notes(english = LocalAppLanguage.current == AppLanguage.English).takeIf { it.isNotEmpty() }

/**
 * An update that is required (design v10 U4): a full page with only the update; nothing else can be opened. While
 * the version is on its way the button becomes its progress; a stop says why and offers to try again.
 */
@Composable
internal fun RequiredUpdate(
    found: UpdateState.Found,
    installing: Installing,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = formatter()
    val release = found.release
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MarkMessage(
            title = stringResource(Res.string.shell_update_required_title),
            text = when (found) {
                is UpdateState.Failed -> failure(found.failure)
                else -> stringResource(Res.string.shell_update_required_text)
            },
            caption = stringResource(
                Res.string.shell_update_required_caption,
                format.version(release.version.name),
                format.megabytes(release.size),
            ),
        ) {
            UpdateSteps(found, installing, onDownload, onInstall)
        }
    }
}

/**
 * The one button of a page that holds only the update, through the update's steps: fetch it, see it come, install
 * it, and try again what stopped.
 */
@Composable
internal fun UpdateSteps(
    found: UpdateState.Found,
    installing: Installing,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val format = formatter()
    when (found) {
        is UpdateState.Available ->
            Button(stringResource(Res.string.shell_update_now), onDownload, Modifier.fillMaxWidth())
        is UpdateState.Downloading -> Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            LevelBar(found.fraction, Modifier.fillMaxWidth())
            BasicText(
                stringResource(Res.string.shell_update_downloading, format.percent(found.percent())),
                style = AppTheme.text.meta.copy(
                    color = AppTheme.colors.textMuted,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        is UpdateState.Ready -> ToInstall(installing, onInstall)
        is UpdateState.Failed -> if (found.failure == UpdateFailure.Blocked) {
            Button(stringResource(Res.string.shell_update_install), onInstall, Modifier.fillMaxWidth())
        } else {
            Button(stringResource(Res.string.shell_update_retry), onDownload, Modifier.fillMaxWidth())
        }
    }
}

/**
 * On the required update's page, once the file is here: «ثبّت», then in its place a turning ring and the words that
 * say what is under way. What becomes of the app stands under both, since Android's own question covers the middle
 * of the page the moment «ثبّت» is pressed.
 */
@Composable
private fun ToInstall(installing: Installing, onInstall: () -> Unit) = Column(
    Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center)
    if (installing.now) {
        Column(
            Modifier.heightIn(min = Size.tapTarget),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s8, Alignment.CenterVertically),
        ) {
            TurningRing(still = installing.still)
            BasicText(stringResource(Res.string.shell_update_installing), style = style)
        }
    } else {
        Button(stringResource(Res.string.shell_update_install), onInstall, Modifier.fillMaxWidth())
    }
    BasicText(installing.after.line(), style = style)
}

/**
 * Before Android's own question (design v10 U3), the first time only: Android asks the person to allow installing
 * from this app, and this sheet says why first. «ليس الآن» keeps the fetched update and its line.
 */
@Composable
internal fun InstallLeaveSheet(visible: Boolean, onContinue: () -> Unit, onLater: () -> Unit, reducedMotion: Boolean) {
    ModalSheet(
        visible = visible,
        onDismiss = onLater,
        reducedMotion = reducedMotion,
        actions = {
            TwoAnswers(stringResource(Res.string.shell_update_leave_continue), onContinue, onLater)
        },
    ) {
        SheetText(
            title = stringResource(Res.string.shell_update_leave_title),
            text = stringResource(Res.string.shell_update_leave_text),
        )
    }
}

/**
 * «حدّث» as the shell does it, from the main page's line and from الإعدادات: it fetches the update, and the first time
 * it is pressed while the app may not notify, it asks for that leave, once, with a sheet before the phone's own
 * question ([NotifyLeaveSheet]; design requests, round 4, point 6). The download never waits for the answer.
 *
 * The same sheet is what the switch «تحديثات البيت» in الإعدادات brings when it is turned on without that leave
 * ([ask]): there the person asked, so it is shown each time, and «اسمح» opens the phone's settings where the phone
 * asks no more.
 */
internal class UpdateFetch(
    private val updates: AppUpdates,
    private val settings: AppSettings,
    private val notifications: NotificationPermission,
    private val scope: CoroutineScope,
) {
    /** Whether the sheet is up. */
    var asking by mutableStateOf(false)
        private set

    /** What «اسمح» does first, when the sheet was brought by the switch in الإعدادات. */
    private var allowed: (() -> Unit)? = null

    /** The switch «تحديثات البيت» was turned on while the app may not notify: [then] is done at «اسمح». */
    fun ask(then: () -> Unit) {
        allowed = then
        asking = true
    }

    fun press() {
        updates.download()
        if (!updates.supported || notifications.allowed) return
        scope.launch {
            underNet {
                if (!settings.updateLeaveAsked.first()) {
                    settings.setUpdateLeaveAsked()
                    asking = true
                }
            }
        }
    }

    /** «اسمح»: the phone's own question; for the switch, its settings too where the phone asks no more. */
    fun allow() {
        val fromTheSwitch = allowed
        asking = false
        allowed = null
        fromTheSwitch?.invoke()
        notifications.request(orSettings = fromTheSwitch != null)
    }

    /** «ليس الآن»: the app does not ask by itself again, and a switch that brought the sheet stays off. */
    fun later() {
        asking = false
        allowed = null
    }
}

@Composable
internal fun rememberUpdateFetch(updates: AppUpdates): UpdateFetch {
    val settings = koinInject<AppSettings>()
    val notifications = rememberNotificationPermission()
    val scope = rememberCoroutineScope()
    return remember(updates, settings, notifications, scope) { UpdateFetch(updates, settings, notifications, scope) }
}

/**
 * Before the phone's own question about notifications, once, the first time «حدّث» is pressed in the app (design
 * requests, round 4, point 6; the sheet is X1's, with words for the update). «اسمح» opens the phone's question;
 * «ليس الآن» does not, and the app does not ask by itself again.
 */
@Composable
internal fun NotifyLeaveSheet(visible: Boolean, onAllow: () -> Unit, onLater: () -> Unit, reducedMotion: Boolean) {
    ModalSheet(
        visible = visible,
        onDismiss = onLater,
        reducedMotion = reducedMotion,
        actions = { TwoAnswers(stringResource(Res.string.shell_notify_leave_allow), onAllow, onLater) },
    ) {
        SheetText(
            title = stringResource(Res.string.shell_notify_leave_title),
            text = stringResource(Res.string.shell_notify_leave_text),
        )
    }
}

/**
 * The two answers of a sheet that asks before the phone asks: the one that goes on, filled, over «ليس الآن». They
 * stay at the sheet's bottom while its words scroll (the board's Z5).
 */
@Composable
private fun TwoAnswers(yes: String, onYes: () -> Unit, onLater: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8), modifier = Modifier.padding(top = Space.s4)) {
        Button(yes, onYes, Modifier.fillMaxWidth())
        Button(stringResource(Res.string.shell_update_later), onLater, Modifier.fillMaxWidth(), ButtonKind.Secondary)
    }
}

@Composable
internal fun failure(failure: UpdateFailure): String = stringResource(
    when (failure) {
        UpdateFailure.NoConnection -> Res.string.shell_update_no_connection
        UpdateFailure.NoSpace -> Res.string.shell_update_no_space
        UpdateFailure.BadFile -> Res.string.shell_update_bad_file
        // From the shared words of a failure (docs/specs/errors.md, part 2). The three above are the design's
        // own (U5), and say the same.
        UpdateFailure.Service -> Cause.Service.lines().line
        UpdateFailure.Blocked -> NamedLine.InstallRefused.lines.line
        UpdateFailure.Unexpected -> Cause.Unexpected.lines().line
    },
)

@Composable
private fun formatter(): AppFormatter {
    val language = LocalAppLanguage.current
    return remember(language) { AppFormatter(language) }
}

private fun UpdateState.Downloading.percent(): Int = (fraction * PERCENT).toInt().coerceIn(0, PERCENT)

private const val PERCENT = 100
