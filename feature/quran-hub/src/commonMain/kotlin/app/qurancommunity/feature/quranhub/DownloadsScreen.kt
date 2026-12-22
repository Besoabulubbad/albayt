package app.qurancommunity.feature.quranhub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.component.Button
import app.qurancommunity.core.designsystem.component.ButtonKind
import app.qurancommunity.core.designsystem.component.Card
import app.qurancommunity.core.designsystem.component.CardRow
import app.qurancommunity.core.designsystem.component.EmptyState
import app.qurancommunity.core.designsystem.component.HizbProgress
import app.qurancommunity.core.designsystem.component.ListRow
import app.qurancommunity.core.designsystem.component.ModalSheet
import app.qurancommunity.core.designsystem.component.RowTrailing
import app.qurancommunity.core.designsystem.component.SectionHeader
import app.qurancommunity.core.designsystem.component.SegmentedControl
import app.qurancommunity.core.designsystem.component.TopBar
import app.qurancommunity.core.designsystem.component.TopBarBack
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Space
import app.qurancommunity.core.domain.Downloads
import app.qurancommunity.core.domain.FontsProgress
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.MushafFonts
import app.qurancommunity.core.localization.AppFormatter
import app.qurancommunity.core.localization.LocalAppLanguage
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.ui.ScreenState
import app.qurancommunity.feature.quranhub.resources.Res
import app.qurancommunity.feature.quranhub.resources.downloads_all
import app.qurancommunity.feature.quranhub.resources.downloads_back
import app.qurancommunity.feature.quranhub.resources.downloads_cancel
import app.qurancommunity.feature.quranhub.resources.downloads_coming
import app.qurancommunity.feature.quranhub.resources.downloads_delete
import app.qurancommunity.feature.quranhub.resources.downloads_delete_body
import app.qurancommunity.feature.quranhub.resources.downloads_delete_keep
import app.qurancommunity.feature.quranhub.resources.downloads_delete_surah
import app.qurancommunity.feature.quranhub.resources.downloads_delete_title
import app.qurancommunity.feature.quranhub.resources.downloads_failed
import app.qurancommunity.feature.quranhub.resources.downloads_get
import app.qurancommunity.feature.quranhub.resources.downloads_gigabytes
import app.qurancommunity.feature.quranhub.resources.downloads_here
import app.qurancommunity.feature.quranhub.resources.downloads_megabytes
import app.qurancommunity.feature.quranhub.resources.downloads_mushaf
import app.qurancommunity.feature.quranhub.resources.downloads_network
import app.qurancommunity.feature.quranhub.resources.downloads_network_any
import app.qurancommunity.feature.quranhub.resources.downloads_network_wifi
import app.qurancommunity.feature.quranhub.resources.downloads_no_space
import app.qurancommunity.feature.quranhub.resources.downloads_notify
import app.qurancommunity.feature.quranhub.resources.downloads_notify_details
import app.qurancommunity.feature.quranhub.resources.downloads_pages
import app.qurancommunity.feature.quranhub.resources.downloads_pages_count
import app.qurancommunity.feature.quranhub.resources.downloads_pages_get
import app.qurancommunity.feature.quranhub.resources.downloads_question_body
import app.qurancommunity.feature.quranhub.resources.downloads_question_now
import app.qurancommunity.feature.quranhub.resources.downloads_question_title
import app.qurancommunity.feature.quranhub.resources.downloads_question_wifi
import app.qurancommunity.feature.quranhub.resources.downloads_recitation
import app.qurancommunity.feature.quranhub.resources.downloads_reciter
import app.qurancommunity.feature.quranhub.resources.downloads_stop
import app.qurancommunity.feature.quranhub.resources.downloads_title
import app.qurancommunity.feature.quranhub.resources.downloads_used
import app.qurancommunity.feature.quranhub.resources.downloads_waiting_connection
import app.qurancommunity.feature.quranhub.resources.downloads_waiting_space
import app.qurancommunity.feature.quranhub.resources.downloads_waiting_turn
import app.qurancommunity.feature.quranhub.resources.downloads_waiting_wifi
import app.qurancommunity.feature.quranhub.resources.quran_error
import app.qurancommunity.feature.quranhub.resources.quran_retry
import org.jetbrains.compose.resources.stringResource

/**
 * «التنزيلات», stateless (design v9 P3): the Mushaf's pages; the networks downloads may use; the recitation's space,
 * «نزّل كل القرآن», and every surah with its size and what can be done with it.
 */
@Composable
fun DownloadsScreen(
    state: DownloadsUiState,
    onIntent: (DownloadsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    /** Set while the phone's notifications are off for the app: turns them on. */
    onNotify: (() -> Unit)? = null,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize()) {
        Column {
            TopBar(
                stringResource(Res.string.downloads_title),
                back = TopBarBack(stringResource(Res.string.downloads_back)) { onIntent(DownloadsIntent.Back) },
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = Layout.screenPadding, vertical = Space.s12),
            ) {
                mushaf(state, format, onIntent)
                recitation(state, format, onIntent, onNotify)
            }
        }
        ModalSheet(
            visible = state.deleting != null,
            onDismiss = { onIntent(DownloadsIntent.AnswerDelete(delete = false)) },
            reducedMotion = reducedMotion,
        ) {
            state.deleting?.let { DeleteQuestion(it, state.recitation.present[it.number] ?: 0, format, onIntent) }
        }
        ModalSheet(
            visible = state.question != null,
            onDismiss = { onIntent(DownloadsIntent.AnswerNetwork(now = false)) },
            reducedMotion = reducedMotion,
        ) {
            state.question?.let { MobileDataQuestion(it, format, onIntent) }
        }
    }
}

/** An item above the surahs' rows, which sit together: the space under it is its own. */
private fun LazyListScope.spaced(content: @Composable () -> Unit) =
    item { Box(Modifier.padding(bottom = Space.s12)) { content() } }

/** The Mushaf's pages, and the networks: one choice for the pages and the recitation. */
private fun LazyListScope.mushaf(
    state: DownloadsUiState,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
) {
    spaced { SectionHeader(stringResource(Res.string.downloads_mushaf)) }
    spaced { state.pages?.let { Pages(it, state.network, format, onIntent) } }
    spaced { SectionHeader(stringResource(Res.string.downloads_network)) }
    spaced {
        SegmentedControl(
            options = listOf(
                stringResource(Res.string.downloads_network_wifi),
                stringResource(Res.string.downloads_network_any),
            ),
            selected = if (state.network == MobileData.Allowed) 1 else 0,
            onSelect = { onIntent(DownloadsIntent.ChooseNetwork(mobileData = it == 1)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun LazyListScope.recitation(
    state: DownloadsUiState,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    onNotify: (() -> Unit)?,
) {
    spaced {
        SectionHeader(
            format.parts(stringResource(Res.string.downloads_recitation), stringResource(Res.string.downloads_reciter)),
        )
    }
    spaced { Used(state.recitation.usedBytes, format) }
    if (state.recitation.noSpace) {
        spaced {
            BasicText(
                stringResource(Res.string.downloads_no_space),
                style = AppTheme.text.bodyS.copy(color = AppTheme.colors.danger),
            )
        }
    }
    if (onNotify != null && state.recitation.queue.isNotEmpty()) spaced { NotifyRow(onNotify) }
    when (val surahs = state.surahs) {
        is ScreenState.Content -> {
            spaced { All(state, surahs.data.size, format, onIntent) }
            itemsIndexed(surahs.data, key = { _, surah -> surah.number }) { i, surah ->
                CardRow(first = i == 0, last = i == surahs.data.lastIndex) {
                    SurahRow(surah, state.recitation.status(surah.number, state.network), format, onIntent)
                }
            }
        }
        is ScreenState.Error, is ScreenState.Offline -> spaced {
            EmptyState(
                title = stringResource(Res.string.quran_error),
                body = null,
                action = stringResource(Res.string.quran_retry),
                onAction = { onIntent(DownloadsIntent.Retry) },
            )
        }
        ScreenState.Loading, ScreenState.Empty -> Unit
    }
}

/** While something downloads and notifications are off: the way to see it from outside the app. */
@Composable
private fun NotifyRow(onNotify: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        ListRow(
            stringResource(Res.string.downloads_notify),
            subtitle = stringResource(Res.string.downloads_notify_details),
            icon = AppIcon.Reminders,
            trailing = RowTrailing.Chevron,
            onClick = onNotify,
        )
    }
}

/** «صفحات المصحف»: how many are here, and what the rest waits for. */
@Composable
private fun Pages(
    pages: FontsProgress,
    network: MobileData,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
) {
    val (here, all) = format.digits(pages.present) to format.digits(pages.total)
    val count = stringResource(Res.string.downloads_pages_count, here, all)
    val details = when {
        pages.complete ->
            format.parts(size(MushafFonts.TOTAL_BYTES, format), stringResource(Res.string.downloads_here))
        pages.running -> format.parts(
            stringResource(Res.string.downloads_coming, format.percent(pages.present * WHOLE / pages.total)),
            count,
        )
        network == MobileData.Allowed ->
            format.parts(stringResource(Res.string.downloads_waiting_connection), count)
        else -> format.parts(stringResource(Res.string.downloads_waiting_wifi), count)
    }
    val get = RowTrailing.Action(AppIcon.Download, stringResource(Res.string.downloads_pages_get)) {
        onIntent(DownloadsIntent.DownloadPages)
    }
    Card(Modifier.fillMaxWidth()) {
        ListRow(
            stringResource(Res.string.downloads_pages),
            subtitle = details,
            trailing = if (pages.complete || pages.running) RowTrailing.None else get,
        )
        if (!pages.complete) Progress(pages.present.toFloat() / pages.total)
    }
}

/** «المساحة المستخدمة», and how much of the whole recitation is here. */
@Composable
private fun Used(bytes: Long, format: AppFormatter) {
    Card(Modifier.fillMaxWidth()) {
        ListRow(stringResource(Res.string.downloads_used), trailing = RowTrailing.Value(size(bytes, format)))
        Progress(bytes.toFloat() / Downloads.RECITATION_BYTES)
    }
}

@Composable
private fun Progress(fraction: Float) {
    Box(Modifier.padding(start = Layout.rowPaddingH, end = Layout.rowPaddingH, bottom = Layout.rowPaddingV)) {
        HizbProgress(fraction)
    }
}

/** «نزّل كل القرآن» with what is left of it, or «أوقف التنزيل» while surahs are coming; nothing once all are here. */
@Composable
private fun All(state: DownloadsUiState, surahs: Int, format: AppFormatter, onIntent: (DownloadsIntent) -> Unit) {
    val recitation = state.recitation
    if (recitation.present.size >= surahs) return
    if (recitation.queue.isEmpty()) {
        val left = size(Downloads.RECITATION_BYTES - recitation.usedBytes, format)
        Button(
            format.parts(stringResource(Res.string.downloads_all), left),
            { onIntent(DownloadsIntent.DownloadAll) },
            Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
        )
    } else {
        Button(
            stringResource(Res.string.downloads_stop),
            { onIntent(DownloadsIntent.StopAll) },
            Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
        )
    }
}

/** A surah: its size, or where its download is, and the one thing to do with it. */
@Composable
private fun SurahRow(
    surah: Surah,
    status: SurahStatus,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
) {
    val details = when (status) {
        is SurahStatus.Absent -> size(status.bytes, format)
        is SurahStatus.Here -> format.parts(size(status.bytes, format), stringResource(Res.string.downloads_here))
        is SurahStatus.Coming -> stringResource(Res.string.downloads_coming, format.percent(status.percent))
        is SurahStatus.Waiting -> stringResource(
            when (status.reason) {
                SurahStatus.Reason.Turn -> Res.string.downloads_waiting_turn
                SurahStatus.Reason.Wifi -> Res.string.downloads_waiting_wifi
                SurahStatus.Reason.Connection -> Res.string.downloads_waiting_connection
                SurahStatus.Reason.Space -> Res.string.downloads_waiting_space
            },
        )
        SurahStatus.Failed -> stringResource(Res.string.downloads_failed)
    }
    val action = when (status) {
        is SurahStatus.Absent, SurahStatus.Failed ->
            RowTrailing.Action(AppIcon.Download, stringResource(Res.string.downloads_get, surah.name)) {
                onIntent(DownloadsIntent.Download(surah.number))
            }
        is SurahStatus.Coming, is SurahStatus.Waiting ->
            RowTrailing.Action(AppIcon.Close, stringResource(Res.string.downloads_cancel, surah.name)) {
                onIntent(DownloadsIntent.Cancel(surah.number))
            }
        is SurahStatus.Here ->
            RowTrailing.Action(AppIcon.Delete, stringResource(Res.string.downloads_delete_surah, surah.name)) {
                onIntent(DownloadsIntent.AskDelete(surah))
            }
    }
    ListRow(surah.name, subtitle = details, trailing = action)
    if (status is SurahStatus.Coming) Progress(status.percent / WHOLE.toFloat())
}

@Composable
private fun DeleteQuestion(surah: Surah, bytes: Long, format: AppFormatter, onIntent: (DownloadsIntent) -> Unit) {
    Question(
        title = stringResource(Res.string.downloads_delete_title, surah.name),
        body = stringResource(Res.string.downloads_delete_body, size(bytes, format)),
    )
    Button(
        stringResource(Res.string.downloads_delete),
        { onIntent(DownloadsIntent.AnswerDelete(delete = true)) },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.Danger,
    )
    Button(
        stringResource(Res.string.downloads_delete_keep),
        { onIntent(DownloadsIntent.AnswerDelete(delete = false)) },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.Text,
    )
}

@Composable
private fun MobileDataQuestion(
    question: NetworkQuestion,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
) {
    Question(
        title = stringResource(Res.string.downloads_question_title),
        body = stringResource(Res.string.downloads_question_body, size(question.bytes, format)),
    )
    Button(
        stringResource(Res.string.downloads_question_now),
        { onIntent(DownloadsIntent.AnswerNetwork(now = true)) },
        Modifier.fillMaxWidth(),
    )
    Button(
        stringResource(Res.string.downloads_question_wifi),
        { onIntent(DownloadsIntent.AnswerNetwork(now = false)) },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.Text,
    )
}

@Composable
private fun Question(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        BasicText(title, style = AppTheme.text.subhead.copy(color = AppTheme.colors.text))
        BasicText(body, style = AppTheme.text.bodyS.copy(color = AppTheme.colors.textMuted))
    }
}

/** «٦٤ م.ب», «١٫٤ غ.ب»; under a megabyte counts as one. */
@Composable
private fun size(bytes: Long, format: AppFormatter): String = if (bytes >= GIGABYTE) {
    stringResource(Res.string.downloads_gigabytes, format.tenths((bytes * TENTHS + GIGABYTE / 2) / GIGABYTE))
} else {
    val megabytes = if (bytes == 0L) 0 else ((bytes + MEGABYTE / 2) / MEGABYTE).coerceAtLeast(1)
    stringResource(Res.string.downloads_megabytes, format.digits(megabytes))
}

private const val WHOLE = 100
private const val TENTHS = 10
private const val MEGABYTE = 1024L * 1024
private const val GIGABYTE = 1024 * MEGABYTE
