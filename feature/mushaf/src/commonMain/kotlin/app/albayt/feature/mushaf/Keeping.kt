package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.CollectionNames
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Ayahs
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.pluralString
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_collect
import app.albayt.feature.mushaf.resources.reader_collection_add
import app.albayt.feature.mushaf.resources.reader_collection_name
import app.albayt.feature.mushaf.resources.reader_collection_name_limit
import app.albayt.feature.mushaf.resources.reader_collection_name_taken
import app.albayt.feature.mushaf.resources.reader_collection_new
import app.albayt.feature.mushaf.resources.reader_listening_unavailable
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
 * stands under the page. «حُفظت في العلامات.» carries «أضف إلى مجموعة», the way to the sheet of collections (Q3d),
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
    Notice.ListeningUnavailable -> Res.string.reader_listening_unavailable
    Notice.RadioFailed -> Res.string.reader_radio_failed
    Notice.RadioNeedsConnection -> Res.string.reader_radio_needs_connection
    Notice.LiveNotHeard -> SoundLine.Closed.line
}

/** The bookmark as Q3c draws it in the line, for the bookmark set and taken off. */
private fun Notice.icon(): AppIcon = when (this) {
    Notice.Saved, Notice.Removed -> AppIcon.Save
    Notice.ListeningUnavailable -> AppIcon.Reciter
    Notice.RadioFailed, Notice.RadioNeedsConnection, Notice.LiveNotHeard -> AppIcon.OnAir
    Notice.Copied, Notice.CopiedMany -> AppIcon.Done
}

private const val NOTICE_MS = 4_000L
private const val SAVED_MS = 5_000L

/**
 * «أضف إلى مجموعة» (design v10 Q3d), over the selection: the person's collections, each with how many ayahs it
 * holds and a still check when it holds every selected ayah; a tap puts them in or takes them out. The last row,
 * «مجموعة جديدة», asks for a name in a sheet of its own, which takes this one's place; closing it comes back here.
 */
@Composable
internal fun CollectionSheets(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val open = state.collecting
    // What a sheet showed stays in it while it leaves.
    val shown = lastOf(open)
    ModalSheet(
        visible = open != null && !open.naming,
        onDismiss = { onIntent(MushafIntent.Collections(open = false)) },
        reducedMotion = reducedMotion,
    ) {
        if (shown != null) CollectionList(shown, format, onIntent)
    }
    ModalSheet(
        visible = open?.naming == true,
        onDismiss = { onIntent(MushafIntent.NameCollection(asking = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Button(
                stringResource(Res.string.reader_collection_add),
                { onIntent(MushafIntent.NameDone) },
                Modifier.fillMaxWidth(),
                enabled = shown?.name?.usable == true,
            )
        },
    ) {
        if (shown != null) NameAsking(shown.name, asking = open?.naming == true, format, onIntent)
    }
}

/** The head of a sheet of the reader (the board's `t-sub` over the list of Q3d), a heading for a screen reader. */
@Composable
internal fun SheetHead(text: String) {
    BasicText(
        text,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun CollectionList(collecting: Collecting, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    // The board keeps 8 between the head and the list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.reader_collect))
        RowList(inSheet = true) {
            collecting.collections.orEmpty().forEach { collection ->
                val holds = collection.id in collecting.holding
                ListRow(
                    title = collection.name.orEmpty(),
                    // The phone's own word says whether the selection is in it.
                    modifier = Modifier.semantics { selected = holds },
                    subtitle = pluralString(Ayahs, collection.verseCount, format.digits(collection.verseCount)),
                    icon = AppIcon.Collection,
                    trailing = if (holds) RowTrailing.Check else RowTrailing.None,
                    onClick = { onIntent(MushafIntent.InCollection(collection.id)) },
                )
                Divider()
            }
            ListRow(
                title = stringResource(Res.string.reader_collection_new),
                icon = AppIcon.Add,
                onClick = { onIntent(MushafIntent.NameCollection(asking = true)) },
            )
        }
    }
}

/**
 * «مجموعة جديدة» asks for its name: the field, in use with the keyboard up as soon as the sheet opens, and under it
 * how long a name may be, or that one of the person's collections has this name already.
 */
@Composable
private fun NameAsking(name: NewName, asking: Boolean, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asking) {
        if (asking) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            // The name was given, or the asking closed: the keyboard goes before the sheet has left.
            keyboard?.hide()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.reader_collection_new))
        NameField(
            value = name.text,
            onValueChange = { onIntent(MushafIntent.NameTyped(it)) },
            placeholder = stringResource(Res.string.reader_collection_name),
            note = if (name.taken) {
                stringResource(Res.string.reader_collection_name_taken)
            } else {
                stringResource(Res.string.reader_collection_name_limit, format.digits(CollectionNames.MAX_LENGTH))
            },
            refusing = name.taken,
            onDone = { onIntent(MushafIntent.NameDone) },
            focusRequester = focus,
        )
    }
}

/** [value], or the last one there was. */
@Composable
internal fun <T : Any> lastOf(value: T?): T? {
    val kept = remember { arrayOfNulls<Any>(1) }
    if (value != null) kept[0] = value
    @Suppress("UNCHECKED_CAST")
    return kept[0] as T?
}
