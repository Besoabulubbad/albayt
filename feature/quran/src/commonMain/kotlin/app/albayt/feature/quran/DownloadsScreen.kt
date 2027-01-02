package app.albayt.feature.quran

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.ChoiceRow
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MushafPage
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.Surah
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ReciterChoices
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.problem
import app.albayt.core.ui.said
import app.albayt.core.ui.words
import app.albayt.feature.quran.resources.Res
import app.albayt.feature.quran.resources.downloads_all
import app.albayt.feature.quran.resources.downloads_back
import app.albayt.feature.quran.resources.downloads_cancel
import app.albayt.feature.quran.resources.downloads_coming
import app.albayt.feature.quran.resources.downloads_delete
import app.albayt.feature.quran.resources.downloads_delete_body
import app.albayt.feature.quran.resources.downloads_delete_keep
import app.albayt.feature.quran.resources.downloads_delete_surah
import app.albayt.feature.quran.resources.downloads_delete_title
import app.albayt.feature.quran.resources.downloads_error
import app.albayt.feature.quran.resources.downloads_failed
import app.albayt.feature.quran.resources.downloads_get
import app.albayt.feature.quran.resources.downloads_gigabytes
import app.albayt.feature.quran.resources.downloads_here
import app.albayt.feature.quran.resources.downloads_megabytes
import app.albayt.feature.quran.resources.downloads_network
import app.albayt.feature.quran.resources.downloads_network_any
import app.albayt.feature.quran.resources.downloads_network_wifi
import app.albayt.feature.quran.resources.downloads_no_space
import app.albayt.feature.quran.resources.downloads_no_space_details
import app.albayt.feature.quran.resources.downloads_notify
import app.albayt.feature.quran.resources.downloads_notify_details
import app.albayt.feature.quran.resources.downloads_of
import app.albayt.feature.quran.resources.downloads_pages
import app.albayt.feature.quran.resources.downloads_pages_all
import app.albayt.feature.quran.resources.downloads_pages_get
import app.albayt.feature.quran.resources.downloads_pages_here
import app.albayt.feature.quran.resources.downloads_question_body
import app.albayt.feature.quran.resources.downloads_question_now
import app.albayt.feature.quran.resources.downloads_question_pages
import app.albayt.feature.quran.resources.downloads_question_title
import app.albayt.feature.quran.resources.downloads_question_wifi
import app.albayt.feature.quran.resources.downloads_recitation
import app.albayt.feature.quran.resources.downloads_reciter
import app.albayt.feature.quran.resources.downloads_stop
import app.albayt.feature.quran.resources.downloads_title
import app.albayt.feature.quran.resources.downloads_used
import app.albayt.feature.quran.resources.downloads_waiting_connection
import app.albayt.feature.quran.resources.downloads_waiting_space
import app.albayt.feature.quran.resources.downloads_waiting_turn
import app.albayt.feature.quran.resources.downloads_waiting_wifi
import org.jetbrains.compose.resources.stringResource

/**
 * «التنزيلات», stateless (design v10 Q10): the Mushaf's pages with the one choice of networks, then the recitation
 * with «نزّل كل القرآن» over a row for every surah.
 *
 * - **Kept from before v10, in the board's rows and buttons:** «المساحة المستخدمة», «أوقف التنزيل» while surahs are
 *   coming, the way to the phone's notifications, the word that the phone is full, and the question on mobile data
 *   for the recitation.
 * - **The question on mobile data** for the pages is the sheet of Q10b, word for word.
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
            LazyColumn(contentPadding = PaddingValues(bottom = Space.s24)) {
                item { Pages(state, format, onIntent, reducedMotion) }
                item { Recitation(state.recitation, format, onIntent, onNotify) }
                surahs(state, onIntent, format)
            }
        }
        DeleteSheet(state, format, onIntent, reducedMotion)
        ReciterSheet(state, onIntent, reducedMotion)
        MobileDataSheet(state.question, format, onIntent, reducedMotion)
    }
}

/** «صفحات المصحف»: where the pages are, and the networks every download may use. */
@Composable
private fun Pages(
    state: DownloadsUiState,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    SectionHeader(stringResource(Res.string.downloads_pages), Modifier.sectionSpace())
    RowList(Modifier.padding(bottom = Space.s8)) {
        PagesRow(state.pages, state.network, format, onIntent, reducedMotion)
        Divider()
        ChoiceRow(
            title = stringResource(Res.string.downloads_network),
            options = listOf(
                stringResource(Res.string.downloads_network_wifi),
                stringResource(Res.string.downloads_network_any),
            ),
            selected = if (state.network == MobileData.Allowed) 1 else 0,
            onSelect = { onIntent(DownloadsIntent.ChooseNetwork(mobileData = it == 1)) },
        )
    }
}

/**
 * «٦٠٤ صفحات», and under it where they are: all here with a check; coming, with how many are here and a bar;
 * waiting for Wi-Fi or for a connection, with the way to ask for them now. Before that is read from the device,
 * the row turns its ring.
 */
@Composable
private fun PagesRow(
    pages: FontsProgress?,
    network: MobileData,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val title = stringResource(Res.string.downloads_pages_all, format.digits(MushafPage.COUNT))
    if (pages == null) {
        ListRow(title, settings = true, trailing = RowTrailing.Busy(still = reducedMotion))
        return
    }
    val count = stringResource(Res.string.downloads_of, format.digits(pages.present), format.digits(pages.total))
    val details = when {
        pages.complete ->
            format.parts(stringResource(Res.string.downloads_pages_here), size(MushafFonts.TOTAL_BYTES, format))
        pages.running -> stringResource(Res.string.downloads_coming, count)
        network == MobileData.Allowed ->
            format.parts(stringResource(Res.string.downloads_waiting_connection), count)
        else -> format.parts(stringResource(Res.string.downloads_waiting_wifi), count)
    }
    val end = when {
        pages.complete -> RowTrailing.Check
        pages.running -> RowTrailing.Level(pages.present.toFloat() / pages.total, wide = true)
        else -> RowTrailing.Action(AppIcon.Download, stringResource(Res.string.downloads_pages_get)) {
            onIntent(DownloadsIntent.DownloadPages)
        }
    }
    ListRow(title, subtitle = details, settings = true, trailing = end)
}

/**
 * «التلاوة»: whose it is, with the way to another reciter's; then how much of it is on the phone, the word that the
 * phone is full, and, while something is coming and notifications are off, the way to see it from outside the app.
 */
@Composable
private fun Recitation(
    recitation: RecitationDownloads,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    onNotify: (() -> Unit)?,
) {
    SectionHeader(stringResource(Res.string.downloads_recitation), Modifier.sectionSpace())
    RowList(Modifier.padding(bottom = Space.s8)) {
        ListRow(
            stringResource(Res.string.downloads_reciter),
            subtitle = recitation.reciter.said(),
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(DownloadsIntent.AskReciter(open = true)) },
        )
        Divider()
        val used = size(recitation.usedBytes, format)
        val whole = Downloads.total(recitation.reciter)
        ListRow(
            stringResource(Res.string.downloads_used),
            subtitle = stringResource(Res.string.downloads_of, used, size(whole, format)),
            trailing = RowTrailing.Level(recitation.usedBytes.toFloat() / whole, wide = true),
        )
        if (recitation.noSpace) {
            Divider()
            ListRow(
                stringResource(Res.string.downloads_no_space),
                subtitle = stringResource(Res.string.downloads_no_space_details),
                icon = AppIcon.Warning,
            )
        }
        if (onNotify != null && recitation.queue.isNotEmpty()) {
            Divider()
            ListRow(
                stringResource(Res.string.downloads_notify),
                subtitle = stringResource(Res.string.downloads_notify_details),
                icon = AppIcon.Reminders,
                trailing = RowTrailing.Chevron,
                onClick = onNotify,
            )
        }
    }
}

/**
 * The button over the surahs and a row for each. While the list is being read nothing is drawn under the
 * recitation's head (design answers, point 24: nothing before 400 ms, and the list is on the phone); when it cannot
 * be read, the page says so with «أعد المحاولة».
 */
private fun LazyListScope.surahs(state: DownloadsUiState, onIntent: (DownloadsIntent) -> Unit, format: AppFormatter) {
    when (val surahs = state.surahs) {
        is ScreenState.Content -> {
            item { All(state.recitation, surahs.data.size, onIntent) }
            itemsIndexed(surahs.data, key = { _, surah -> surah.number }) { i, surah ->
                RowListPart(first = i == 0, last = i == surahs.data.lastIndex) {
                    SurahRow(surah, state.recitation.status(surah.number, state.network), format, onIntent)
                }
            }
        }
        // What could not be done, then why and what the person can do, then the one button (the board's U5).
        is ScreenState.Error, is ScreenState.Offline -> item {
            val words = (state.problem ?: surahs.problem())?.words()
            EmptyState(
                title = stringResource(Res.string.downloads_error),
                body = words?.body,
                action = words?.action(ProblemButton.Retry, ProblemButton.Back),
                onAction = {
                    onIntent(if (words?.button == ProblemButton.Back) DownloadsIntent.Back else DownloadsIntent.Retry)
                },
            )
        }
        ScreenState.Loading, ScreenState.Empty -> Unit
    }
}

/** «نزّل كل القرآن», or «أوقف التنزيل» while surahs are coming; nothing once all are here. */
@Composable
private fun All(recitation: RecitationDownloads, surahs: Int, onIntent: (DownloadsIntent) -> Unit) {
    if (recitation.present.size >= surahs) return
    val stops = recitation.queue.isNotEmpty()
    Button(
        text = stringResource(if (stops) Res.string.downloads_stop else Res.string.downloads_all),
        onClick = { onIntent(if (stops) DownloadsIntent.StopAll else DownloadsIntent.DownloadAll) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s8),
        kind = ButtonKind.Secondary,
        icon = if (stops) AppIcon.Close else AppIcon.Download,
    )
}

/** What [status] says in a surah's row: one of the eight things the board draws, or that its file is damaged. */
@Composable
private fun details(status: SurahStatus, format: AppFormatter): String = when (status) {
    is SurahStatus.Absent -> size(status.bytes, format)
    is SurahStatus.Here -> stringResource(Res.string.downloads_here)
    SurahStatus.Damaged -> SoundFailure.File.said()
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

/** A surah: what its row says, and the one thing to do with it. */
@Composable
private fun SurahRow(
    surah: Surah,
    status: SurahStatus,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
) {
    val cancel = RowTrailing.Action(
        AppIcon.Close,
        stringResource(Res.string.downloads_cancel, format.surah(surah.name)),
    ) {
        onIntent(DownloadsIntent.Cancel(surah.number))
    }
    val end = when (status) {
        is SurahStatus.Absent, SurahStatus.Failed ->
            RowTrailing.Action(AppIcon.Download, stringResource(Res.string.downloads_get, format.surah(surah.name))) {
                onIntent(DownloadsIntent.Download(surah.number))
            }
        // The board draws the bar alone; the way to stop this one surah stays after it.
        is SurahStatus.Coming -> RowTrailing.Level(status.percent / WHOLE.toFloat(), wide = true, stop = cancel)
        is SurahStatus.Waiting -> cancel
        is SurahStatus.Here, SurahStatus.Damaged ->
            RowTrailing.Action(
                AppIcon.Delete,
                stringResource(Res.string.downloads_delete_surah, format.surah(surah.name)),
            ) {
                onIntent(DownloadsIntent.AskDelete(surah))
            }
    }
    ListRow(format.surah(surah.name), subtitle = details(status, format), trailing = end)
}

/** «القارئ»: whose surahs the page shows, which is also who is heard. */
@Composable
private fun ReciterSheet(state: DownloadsUiState, onIntent: (DownloadsIntent) -> Unit, reducedMotion: Boolean) =
    ModalSheet(
        visible = state.choosingReciter,
        onDismiss = { onIntent(DownloadsIntent.AskReciter(open = false)) },
        reducedMotion = reducedMotion,
    ) {
        SheetTitle(stringResource(Res.string.downloads_reciter))
        ReciterChoices(state.recitation.reciter) { onIntent(DownloadsIntent.ChooseReciter(it)) }
    }

/** Deleting asks first: the surah and how much leaves the phone, «احذف» and «أبقِها». */
@Composable
private fun DeleteSheet(
    state: DownloadsUiState,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    // What was asked, and its size, stay in the sheet while it slides away.
    val asked = lastOf(state.deleting?.let { it to (state.recitation.present[it.number] ?: 0L) })
    ModalSheet(
        visible = state.deleting != null,
        onDismiss = { onIntent(DownloadsIntent.AnswerDelete(delete = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Answers {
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
                    kind = ButtonKind.Secondary,
                )
            }
        },
    ) {
        if (asked != null) {
            val (surah, bytes) = asked
            SheetText(
                title = stringResource(Res.string.downloads_delete_title, format.surah(surah.name)),
                text = stringResource(Res.string.downloads_delete_body, size(bytes, format)),
            )
        }
    }
}

/**
 * The question on mobile data (Q10b): «نزّل الآن» allows every network, «على Wi-Fi فقط» keeps to Wi-Fi, and closing
 * the sheet without an answer remembers nothing. Asked about the pages it is the board's sheet word for word; asked
 * about the recitation it keeps its own title and line, with the size of what was asked for.
 */
@Composable
private fun MobileDataSheet(
    question: NetworkQuestion?,
    format: AppFormatter,
    onIntent: (DownloadsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val asked = lastOf(question)
    ModalSheet(
        visible = question != null,
        onDismiss = { onIntent(DownloadsIntent.CloseQuestion) },
        reducedMotion = reducedMotion,
        actions = {
            Answers {
                Button(
                    stringResource(Res.string.downloads_question_now),
                    { onIntent(DownloadsIntent.AnswerNetwork(now = true)) },
                    Modifier.fillMaxWidth(),
                )
                Button(
                    stringResource(Res.string.downloads_question_wifi),
                    { onIntent(DownloadsIntent.AnswerNetwork(now = false)) },
                    Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                )
            }
        },
    ) {
        if (asked != null) {
            val bytes = size(asked.bytes, format)
            if (asked.pages) {
                SheetText(
                    title = stringResource(Res.string.downloads_pages_get),
                    text = stringResource(Res.string.downloads_question_pages, bytes),
                )
            } else {
                SheetText(
                    title = stringResource(Res.string.downloads_question_title),
                    text = stringResource(Res.string.downloads_question_body, bytes),
                )
            }
        }
    }
}

/** A sheet's two answers, the main one over the other; they stay at its bottom while its words scroll (Z5). */
@Composable
private fun Answers(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) { content() }
}

/** «٦٤ م.ب», «١٫٤ غ.ب»; under a megabyte counts as one. */
@Composable
private fun size(bytes: Long, format: AppFormatter): String = if (bytes >= GIGABYTE) {
    stringResource(Res.string.downloads_gigabytes, format.tenths((bytes * TENTHS + GIGABYTE / 2) / GIGABYTE))
} else {
    val megabytes = if (bytes == 0L) 0 else ((bytes + MEGABYTE / 2) / MEGABYTE).coerceAtLeast(1)
    stringResource(Res.string.downloads_megabytes, format.digits(megabytes))
}

/** The room above and below a group's title (the board's `.sec`). */
private fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)

private const val WHOLE = 100
private const val TENTHS = 10
private const val MEGABYTE = 1024L * 1024
private const val GIGABYTE = 1024 * MEGABYTE
