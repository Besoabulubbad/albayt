package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.CollectionNames
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.StudyName
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.StudySheets
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_collect
import app.albayt.feature.mushaf.resources.reader_notice_copied
import app.albayt.feature.mushaf.resources.reader_notice_copied_many
import app.albayt.feature.mushaf.resources.reader_notice_removed
import app.albayt.feature.mushaf.resources.reader_notice_saved
import app.albayt.feature.mushaf.resources.reader_radio_failed
import app.albayt.feature.mushaf.resources.reader_radio_needs_connection
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The line of confirmation over the foot of the page (design v10 Q3c): 14 from the page's sides and 12 over what
 * stands under the page. «حُفظت في العلامات.» carries «أضف إلى دراسة», the way to the sheet of collections (Q3d),
 * and stays five seconds; every other line stays four.
 *
 * - It is on the page, so an open sheet covers it: it waits for the sheet to close, and its time starts then.
 * - It takes the touches on it, so a tap beside its words does not reach the ayah under it.
 * - [onHeight] says how much of the page's foot it takes, and 0 once it is gone, so the ayah bar keeps clear of it.
 */
@Composable
internal fun ReaderNotice(state: MushafUiState, onIntent: (MushafIntent) -> Unit, onHeight: (Int) -> Unit) {
    val notice = state.notice?.takeIf { !state.sheetOpen } ?: return
    LaunchedEffect(notice) {
        delay(if (notice == Notice.Saved) SAVED_MS else NOTICE_MS)
        onIntent(MushafIntent.NoticeShown)
    }
    DisposableEffect(Unit) { onDispose { onHeight(0) } }
    val saved = notice == Notice.Saved
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Toast(
            stringResource(notice.words()),
            modifier = Modifier
                .onSizeChanged { onHeight(it.height) }
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = notice.icon(),
            action = if (saved) stringResource(Res.string.reader_collect) else null,
            onAction = if (saved) ({ onIntent(MushafIntent.Collections(open = true)) }) else null,
        )
    }
}

private fun Notice.words(): StringResource = when (this) {
    Notice.Saved -> Res.string.reader_notice_saved
    Notice.Removed -> Res.string.reader_notice_removed
    Notice.Copied -> Res.string.reader_notice_copied
    Notice.CopiedMany -> Res.string.reader_notice_copied_many
    Notice.RadioFailed -> Res.string.reader_radio_failed
    Notice.RadioNeedsConnection -> Res.string.reader_radio_needs_connection
    Notice.LiveNotHeard -> SoundLine.Closed.line
}

/** The bookmark as Q3c draws it in the line, for the bookmark set and taken off. */
private fun Notice.icon(): AppIcon = when (this) {
    Notice.Saved, Notice.Removed -> AppIcon.Save
    Notice.RadioFailed, Notice.RadioNeedsConnection, Notice.LiveNotHeard -> AppIcon.OnAir
    Notice.Copied, Notice.CopiedMany -> AppIcon.Done
}

private const val NOTICE_MS = 4_000L
private const val SAVED_MS = 5_000L

/** «أضف إلى دراسة» (design v10 Q3d) over the selection: the sheet every page shares ([StudySheets]). */
@Composable
internal fun CollectionSheets(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) = StudySheets(
    pick = state.collecting?.let {
        StudyPick(it.collections, it.holding, it.name.asTyped(), it.naming, it.sections, it.ayah)
    },
    format = format,
    onPicked = { picked ->
        onIntent(
            when (picked) {
                StudyPicked.Closed -> MushafIntent.Collections(open = false)
                is StudyPicked.In -> MushafIntent.InCollection(picked.studyId)
                is StudyPicked.Section -> MushafIntent.InSection(picked.studyId, picked.pressed)
                is StudyPicked.Naming -> MushafIntent.NameCollection(picked.asking)
                is StudyPicked.Typed -> MushafIntent.NameTyped(picked.text)
                StudyPicked.Named -> MushafIntent.NameDone
            },
        )
    },
    reducedMotion = reducedMotion,
)

private fun NewName.asTyped() = StudyName(text, CollectionNames.MAX_LENGTH, usable, taken, failed)

/** The head of a sheet of the reader (the board's `t-sub` over the list of Q3d), a heading for a screen reader. */
@Composable
internal fun SheetHead(text: String) {
    BasicText(
        text,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

/** [value], or the last one there was. */
@Composable
internal fun <T : Any> lastOf(value: T?): T? {
    val kept = remember { arrayOfNulls<Any>(1) }
    if (value != null) kept[0] = value
    @Suppress("UNCHECKED_CAST")
    return kept[0] as T?
}
