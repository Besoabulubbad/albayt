package app.albayt.app.shared

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_mended_lost
import app.albayt.app.shared.resources.shell_mended_part
import app.albayt.app.shared.resources.shell_mended_title
import app.albayt.app.shared.resources.shell_newer_none
import app.albayt.app.shared.resources.shell_update_no_connection
import app.albayt.app.shared.resources.shell_usage_ok
import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.underNet
import app.albayt.core.database.KeptFile
import app.albayt.core.database.KeptNews
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.MarkMessage
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.TurningRing
import app.albayt.core.domain.Appearance
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.UpdateState
import app.albayt.core.ui.lines
import app.albayt.core.ui.words
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The person's things were kept by a newer version of the app (docs/specs/errors.md, row A1): this page says that they
 * are as they were, and leads to the update, which it looks for by itself. A build a store updates has no button.
 */
@Composable
internal fun NewerFilePage(appearance: Appearance, modifier: Modifier) {
    val updates = koinInject<AppUpdates>()
    val earlier = koinInject<EarlierToo>()
    val state by updates.state.collectAsState()
    val checking by updates.checking.collectAsState()
    val handing by updates.installing.collectAsState()
    val after by updates.afterInstall.collectAsState()
    val still = koinInject<MotionSettings>().reduceMotion
    val scope = rememberCoroutineScope()
    var outcome by remember { mutableStateOf<CheckOutcome?>(null) }
    var leaveAsked by remember { mutableStateOf(false) }
    val look: suspend () -> Unit = {
        underNet {
            outcome = updates.check()
            if (outcome == CheckOutcome.UpToDate && !earlier.asked) {
                earlier.asked = true
                outcome = updates.check()
            }
        }
    }
    LaunchedEffect(updates) { if (updates.supported) look() }
    // Back from Android's own question about installing, «ثبّت» goes on.
    LifecycleResumeEffect(updates) {
        if (leaveAsked) {
            leaveAsked = false
            updates.install()
        }
        onPauseOrDispose { }
    }
    val words = Cause.Kept.lines().words()
    val found = state as? UpdateState.Found
    InTheAppsPlace(appearance, modifier) {
        MarkMessage(
            title = words.line,
            text = if (found is UpdateState.Failed) failure(found.failure) else words.more.orEmpty(),
            caption = outcome.takeIf { found == null && !checking }?.said(),
        ) {
            when {
                !updates.supported -> Unit
                found != null -> UpdateSteps(
                    found,
                    Installing(handing, after, still),
                    onDownload = updates::download,
                    onInstall = {
                        if (updates.install() == InstallStart.NeedsPermission) {
                            leaveAsked = true
                            updates.openInstallPermission()
                        }
                    },
                )
                checking -> TurningRing(still = still)
                else -> Button(words.action.orEmpty(), { scope.launch { look() } }, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Why there is no update to fetch yet, where there is something to say. */
@Composable
private fun CheckOutcome.said(): String? = when (this) {
    CheckOutcome.Unreachable -> stringResource(Res.string.shell_update_no_connection)
    CheckOutcome.Unwell -> Cause.Service.lines().words().line
    CheckOutcome.UpToDate -> stringResource(Res.string.shell_newer_none)
    CheckOutcome.Found, CheckOutcome.Known -> null
}

/**
 * The app cannot open what the person keeps, so it cannot open at all: a phone with no room for the file at the first
 * start (docs/specs/errors.md, row A3). It says why, and tries again when it is asked to.
 */
@Composable
internal fun StoppedStart(cause: Cause, onRetry: () -> Unit, modifier: Modifier) {
    val words = cause.lines(again = true).words()
    InTheAppsPlace(Appearance.System, modifier) {
        MarkMessage(title = words.line, text = words.more.orEmpty()) {
            Button(words.action.orEmpty(), onRetry, Modifier.fillMaxWidth())
        }
    }
}

/**
 * The file was damaged (docs/specs/errors.md, row A2): said once, in the app's own sheet, with what became of what was
 * in it. A file that was read back whole is not spoken of.
 */
@Composable
internal fun MendedFileSheet() {
    val file = koinInject<KeptFile>()
    val news by file.news.collectAsState()
    val dispatchers = koinInject<DispatcherProvider>()
    val scope = rememberCoroutineScope()
    val told: () -> Unit = { scope.launch { underNet { withContext(dispatchers.io) { file.told() } } } }
    // What the sheet said stays in it while it leaves.
    var last by remember { mutableStateOf<KeptNews?>(null) }
    val damaged = news.takeIf { it == KeptNews.MendedInPart || it == KeptNews.Lost }
    LaunchedEffect(damaged) { if (damaged != null) last = damaged }
    ModalSheet(
        visible = damaged != null,
        onDismiss = told,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        actions = { Button(stringResource(Res.string.shell_usage_ok), told, Modifier.fillMaxWidth()) },
    ) {
        SheetText(
            title = stringResource(Res.string.shell_mended_title),
            text = stringResource(
                if ((damaged ?: last) == KeptNews.Lost) Res.string.shell_mended_lost else Res.string.shell_mended_part,
            ),
        )
    }
}
