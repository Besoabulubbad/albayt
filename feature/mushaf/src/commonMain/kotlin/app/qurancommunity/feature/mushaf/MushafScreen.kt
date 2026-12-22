package app.qurancommunity.feature.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.ThemeMode
import app.qurancommunity.core.designsystem.component.AyahAction
import app.qurancommunity.core.designsystem.component.AyahBar
import app.qurancommunity.core.designsystem.component.AyahBarAction
import app.qurancommunity.core.designsystem.component.AyahBarPopup
import app.qurancommunity.core.designsystem.component.AyahSheet
import app.qurancommunity.core.designsystem.component.BandMark
import app.qurancommunity.core.designsystem.component.BarOverPage
import app.qurancommunity.core.designsystem.component.Button
import app.qurancommunity.core.designsystem.component.ButtonKind
import app.qurancommunity.core.designsystem.component.EmptyState
import app.qurancommunity.core.designsystem.component.MiniPlayer
import app.qurancommunity.core.designsystem.component.MiniPlayerActions
import app.qurancommunity.core.designsystem.component.MiniPlayerLabels
import app.qurancommunity.core.designsystem.component.MiniPlayerState
import app.qurancommunity.core.designsystem.component.ModalSheet
import app.qurancommunity.core.designsystem.component.PageBar
import app.qurancommunity.core.designsystem.component.PrintedLine
import app.qurancommunity.core.designsystem.component.PrintedPage
import app.qurancommunity.core.designsystem.component.ReaderTopBar
import app.qurancommunity.core.designsystem.component.ReaderTopBarLabels
import app.qurancommunity.core.designsystem.component.RepeatMode
import app.qurancommunity.core.designsystem.component.ScrolledPage
import app.qurancommunity.core.designsystem.component.SlidingTopBar
import app.qurancommunity.core.designsystem.component.Toast
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.printedLineWidth
import app.qurancommunity.core.designsystem.rememberMushafFontFamily
import app.qurancommunity.core.designsystem.rememberSurahNameFontFamily
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space
import app.qurancommunity.core.domain.AyahAbout
import app.qurancommunity.core.domain.MushafFonts
import app.qurancommunity.core.domain.PageMargins
import app.qurancommunity.core.domain.PageTheme
import app.qurancommunity.core.domain.ReaderPage
import app.qurancommunity.core.localization.AppFormatter
import app.qurancommunity.core.localization.LocalAppLanguage
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.RecitationRepeat
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.drawnWith
import app.qurancommunity.core.ui.Plural
import app.qurancommunity.core.ui.ScreenState
import app.qurancommunity.core.ui.pluralString
import app.qurancommunity.feature.mushaf.resources.Res
import app.qurancommunity.feature.mushaf.resources.reader_ask
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_few
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_many
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_one
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_other
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_two
import app.qurancommunity.feature.mushaf.resources.reader_ayahs_zero
import app.qurancommunity.feature.mushaf.resources.reader_back
import app.qurancommunity.feature.mushaf.resources.reader_band_ayahs
import app.qurancommunity.feature.mushaf.resources.reader_band_order
import app.qurancommunity.feature.mushaf.resources.reader_copy
import app.qurancommunity.feature.mushaf.resources.reader_doors_more
import app.qurancommunity.feature.mushaf.resources.reader_doors_one
import app.qurancommunity.feature.mushaf.resources.reader_doors_two
import app.qurancommunity.feature.mushaf.resources.reader_error
import app.qurancommunity.feature.mushaf.resources.reader_fonts_body
import app.qurancommunity.feature.mushaf.resources.reader_fonts_now
import app.qurancommunity.feature.mushaf.resources.reader_fonts_progress
import app.qurancommunity.feature.mushaf.resources.reader_fonts_title
import app.qurancommunity.feature.mushaf.resources.reader_fonts_wifi
import app.qurancommunity.feature.mushaf.resources.reader_hizb
import app.qurancommunity.feature.mushaf.resources.reader_index
import app.qurancommunity.feature.mushaf.resources.reader_juz
import app.qurancommunity.feature.mushaf.resources.reader_listen
import app.qurancommunity.feature.mushaf.resources.reader_listening_unavailable
import app.qurancommunity.feature.mushaf.resources.reader_meccan
import app.qurancommunity.feature.mushaf.resources.reader_medinan
import app.qurancommunity.feature.mushaf.resources.reader_more
import app.qurancommunity.feature.mushaf.resources.reader_next
import app.qurancommunity.feature.mushaf.resources.reader_notice_copied
import app.qurancommunity.feature.mushaf.resources.reader_notice_copied_many
import app.qurancommunity.feature.mushaf.resources.reader_notice_download_waits
import app.qurancommunity.feature.mushaf.resources.reader_notice_downloading
import app.qurancommunity.feature.mushaf.resources.reader_notice_removed
import app.qurancommunity.feature.mushaf.resources.reader_notice_saved
import app.qurancommunity.feature.mushaf.resources.reader_of
import app.qurancommunity.feature.mushaf.resources.reader_order
import app.qurancommunity.feature.mushaf.resources.reader_page
import app.qurancommunity.feature.mushaf.resources.reader_pause
import app.qurancommunity.feature.mushaf.resources.reader_play
import app.qurancommunity.feature.mushaf.resources.reader_previous
import app.qurancommunity.feature.mushaf.resources.reader_quarter
import app.qurancommunity.feature.mushaf.resources.reader_repeat
import app.qurancommunity.feature.mushaf.resources.reader_repeat_ayah
import app.qurancommunity.feature.mushaf.resources.reader_repeat_off
import app.qurancommunity.feature.mushaf.resources.reader_repeat_surah
import app.qurancommunity.feature.mushaf.resources.reader_retry
import app.qurancommunity.feature.mushaf.resources.reader_save
import app.qurancommunity.feature.mushaf.resources.reader_saved
import app.qurancommunity.feature.mushaf.resources.reader_search
import app.qurancommunity.feature.mushaf.resources.reader_settings
import app.qurancommunity.feature.mushaf.resources.reader_share
import app.qurancommunity.feature.mushaf.resources.reader_share_ref
import app.qurancommunity.feature.mushaf.resources.reader_sheet_title
import app.qurancommunity.feature.mushaf.resources.reader_speed
import app.qurancommunity.feature.mushaf.resources.reader_speed_075
import app.qurancommunity.feature.mushaf.resources.reader_speed_1
import app.qurancommunity.feature.mushaf.resources.reader_speed_125
import app.qurancommunity.feature.mushaf.resources.reader_speed_15
import app.qurancommunity.feature.mushaf.resources.reader_stop_listening
import app.qurancommunity.feature.mushaf.resources.reader_surah
import app.qurancommunity.feature.mushaf.resources.reader_surahs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/**
 * The reader, stateless (design v8 C2): the top bar (back, the surah, «الجزء ، الحزب ، الربع», search, index), the
 * printed pages swiped right to left as in a Mushaf, and «الصفحة n من ٦٠٤».
 */
@Composable
fun MushafScreen(
    state: MushafUiState,
    onIntent: (MushafIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    // «كالتطبيق» keeps the app's theme as it is; «فاتح» and «داكن» override it for the reader alone.
    when (state.look.theme) {
        PageTheme.System -> ReaderContent(state, format, onIntent, modifier, reducedMotion)
        PageTheme.Light -> AppTheme(mode = ThemeMode.Light) {
            ReaderContent(state, format, onIntent, modifier, reducedMotion)
        }
        PageTheme.Dark -> AppTheme(mode = ThemeMode.Dark) {
            ReaderContent(state, format, onIntent, modifier, reducedMotion)
        }
    }
}

@Composable
private fun ReaderContent(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    modifier: Modifier,
    reducedMotion: Boolean,
) {
    Box(modifier.fillMaxSize()) {
        Reader(state, format, onIntent)
        ModalSheet(
            visible = state.settingsOpen,
            onDismiss = { onIntent(MushafIntent.Settings(open = false)) },
            reducedMotion = reducedMotion,
        ) {
            ReadingSettingsSheet(
                look = state.look,
                download = FontDownload(state.fontsProgress, state.mobileData),
                format = format,
                onChoose = { onIntent(MushafIntent.Choose(it)) },
                onNetwork = { onIntent(MushafIntent.AnswerMobileData(allow = it)) },
                onDownloads = { onIntent(MushafIntent.OpenDownloads) },
            )
        }
        // «المزيد»: the selection's details: one ayah's doors and «اسأل عنها في المجتمع», or a range's title.
        ModalSheet(
            visible = state.moreOpen && state.passage != null,
            onDismiss = { onIntent(MushafIntent.More(open = false)) },
            reducedMotion = reducedMotion,
        ) {
            val passage = state.passage
            val about = state.about
            if (passage != null && passage.from == passage.to && about != null) {
                Sheet(about, state.saved, format, onIntent)
            } else if (passage != null) {
                RangeSheet(passage, format, onIntent)
            }
            if (passage != null) RecitationRow(passage, state.recitation, format, onIntent)
        }
        ModalSheet(
            visible = state.askMobileData,
            onDismiss = { onIntent(MushafIntent.PostponeMobileData) },
            reducedMotion = reducedMotion,
        ) {
            MobileDataQuestion(format, onIntent)
        }
        // Over the sheet, so the confirmation is seen while the sheet is open.
        Notice(state.notice, onIntent, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * The top bar, the pages and the page's number. On a wide screen (a phone on its side) the page fills the width and is
 * scrolled: the top bar slides away while reading down, and the page's number follows the last line.
 */
@Composable
private fun Reader(state: MushafUiState, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val opening = state.opening
    BoxWithConstraints(Modifier.fillMaxSize().background(AppTheme.colors.mushafBg)) {
        val wide = maxWidth > maxHeight
        val density = LocalDensity.current
        val bar = remember { BarOverPage() }
        var barHeight by remember { mutableStateOf(Size.topBar) }
        Column(Modifier.fillMaxSize()) {
            if (!wide) TopBar(state, format, onIntent)
            if (opening != null) {
                Box(Modifier.weight(1f).nestedScroll(bar)) {
                    val number = @Composable { PageNumber(state.current ?: opening, format) }
                    val scrolled = if (wide) ScrolledPage(top = barHeight, foot = number) else null
                    Pages(state, opening, format, onIntent, scrolled, onTurned = bar::show)
                    if (wide) {
                        SlidingTopBar(bar.shown) {
                            TopBar(
                                state,
                                format,
                                onIntent,
                                Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } },
                            )
                        }
                    }
                }
                if (state.playback.active) Player(state, format, onIntent)
                if (!wide) PageNumber(state.current ?: opening, format)
                FontsLine(state, format)
            } else if (state.failed) {
                Failed(state.current ?: 1, onIntent)
            }
        }
    }
}

@Composable
private fun TopBar(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = state.current?.let { (state.pages[it] as? ScreenState.Content)?.data }
    ReaderTopBar(
        surah = current?.surah?.name.orEmpty(),
        place = current?.let { place(it, format) }.orEmpty(),
        labels = ReaderTopBarLabels(
            back = stringResource(Res.string.reader_back),
            surahs = stringResource(Res.string.reader_surahs),
            search = stringResource(Res.string.reader_search),
            index = stringResource(Res.string.reader_index),
            settings = stringResource(Res.string.reader_settings),
        ),
        onSettings = { onIntent(MushafIntent.Settings(open = true)) },
        onBack = { onIntent(MushafIntent.Back) },
        onSurahs = { onIntent(MushafIntent.OpenIndex) },
        onSearch = { onIntent(MushafIntent.OpenSearch) },
        onIndex = { onIntent(MushafIntent.OpenIndex) },
        modifier = modifier,
    )
}

/** «الصفحة n من ٦٠٤». */
@Composable
private fun PageNumber(page: Int, format: AppFormatter) = PageBar(
    page = stringResource(Res.string.reader_page, format.digits(page)),
    of = stringResource(Res.string.reader_of, format.digits(MushafPage.COUNT)),
)

@Composable
private fun Pages(
    state: MushafUiState,
    opening: Int,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    scrolled: ScrolledPage?,
    onTurned: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = opening - 1) { MushafPage.COUNT }
    LaunchedEffect(pager) {
        // The opening page is shown, not read; every page settled on after a swipe is read.
        onIntent(MushafIntent.Shown(opening, turned = false))
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { index ->
            onTurned()
            onIntent(MushafIntent.Shown(index + 1, turned = true))
        }
    }
    // The reader turns to the page of the ayah being recited.
    LaunchedEffect(state.follow) {
        val page = state.follow ?: return@LaunchedEffect
        pager.animateScrollToPage(page - 1)
        onIntent(MushafIntent.Followed)
    }
    // Where the selection is on each page, and the pages' area, to place the ayah bar beside it.
    val selectionBounds = remember { mutableStateMapOf<Int, Rect>() }
    var area by remember { mutableStateOf(Rect.Zero) }
    // The bar shows only on a page that holds part of the selection, once a page turn is over.
    val still by remember { derivedStateOf { pager.currentPage == pager.settledPage } }
    // It is a window of its own, over everything: an open sheet hides it.
    val barFits = state.selection != null && !state.sheetOpen && still
    selectionBounds[pager.currentPage + 1]?.takeIf { barFits && it.overlaps(area) }?.let {
        val underBar = with(LocalDensity.current) { scrolled?.top?.toPx() ?: 0f }
        SelectionBar(state, it.intersect(area), area.copy(top = area.top + underBar), format, onIntent)
    }
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize().onGloballyPositioned { area = it.boundsInRoot() },
        beyondViewportPageCount = 1,
    ) { index ->
        val number = index + 1
        DisposableEffect(number) { onDispose { selectionBounds.remove(number) } }
        Page(number, state, format, onIntent, scrolled) { bounds ->
            if (bounds == null) selectionBounds.remove(number) else selectionBounds[number] = bounds
        }
    }
}

/** Page [number] in its own font, or why it is not there. */
@Composable
private fun Page(
    number: Int,
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    scrolled: ScrolledPage?,
    onSelectionBounds: (Rect?) -> Unit,
) {
    val font = state.fonts[number] ?: PageFont.Fallback
    val family = rememberMushafFontFamily(font)
    val names = rememberSurahNameFontFamily(state.surahNames)
    val basmalaFont = state.fonts[MushafViewModel.BASMALA_PAGE] ?: PageFont.Fallback
    val basmalaFamily = (basmalaFont as? PageFont.Exact)?.let { rememberMushafFontFamily(it) }
    val side = if (state.look.margins == PageMargins.Narrow) Space.s8 else Layout.screenPadding
    val edges = if (scrolled == null) {
        Modifier.padding(horizontal = side, vertical = Space.s8)
    } else {
        Modifier.padding(horizontal = Space.s32)
    }
    Box(Modifier.fillMaxSize().then(edges)) {
        when (val page = state.pages[number]) {
            is ScreenState.Content -> PrintedPage(
                // The ayah being recited is lit; otherwise the verse a jump landed on.
                lines = lines(
                    page.data,
                    state.playback.current ?: state.highlight,
                    selection(state),
                    font,
                    basmalaFont,
                    format,
                ),
                framed = number <= MushafPage.FRAMED,
                scrolled = scrolled,
                pageFont = family,
                printedLineWidth = font.printedLineWidth(),
                surahNames = names,
                basmalaFont = basmalaFamily,
                onWordTap = { line, word -> onIntent(MushafIntent.TapWord(number, line, word)) },
                onWordLongPress = { line, word -> onIntent(MushafIntent.LongPressWord(number, line, word)) },
                onEmptyTap = { onIntent(MushafIntent.CloseSheet) },
                onSelectionBounds = onSelectionBounds,
            )
            is ScreenState.Error, is ScreenState.Offline -> Failed(number, onIntent)
            ScreenState.Loading, ScreenState.Empty, null -> Unit
        }
    }
}

/** Whether an ayah is lit as selected: the tapped one, or one in the long-pressed range. */
private fun selection(state: MushafUiState): (AyahKey) -> Boolean = { key -> state.selection?.contains(key) == true }

/** The page's lines for the printed page: the surah bands, the basmala, and the words (the arrival verse lit). */
@Composable
private fun lines(
    page: ReaderPage,
    highlight: AyahKey?,
    selected: (AyahKey) -> Boolean,
    font: PageFont,
    basmalaFont: PageFont,
    format: AppFormatter,
): List<PrintedLine> =
    page.page.lines.map { line ->
        when (line) {
            is MushafLine.SurahTitle -> {
                val surah = page.bands.getValue(line.surah)
                PrintedLine.Band(
                    surah = surah.number,
                    start = BandMark(
                        stringResource(Res.string.reader_band_order),
                        format.digits(surah.number),
                    ),
                    end = BandMark(
                        stringResource(Res.string.reader_band_ayahs),
                        format.digits(surah.ayahCount),
                    ),
                    name = stringResource(Res.string.reader_surah, surah.name),
                    details = format.parts(
                        stringResource(
                            if (surah.place == RevelationPlace.Meccan) {
                                Res.string.reader_meccan
                            } else {
                                Res.string.reader_medinan
                            },
                        ),
                        pluralString(Ayahs, surah.ayahCount, format.digits(surah.ayahCount)),
                        stringResource(Res.string.reader_order, format.digits(surah.number)),
                    ),
                )
            }
            is MushafLine.Basmala -> PrintedLine.Basmala(page.basmala.map { it.drawnWith(basmalaFont) })
            is MushafLine.Words -> PrintedLine.Words(
                words = line.words.map { it.drawnWith(font) },
                centered = line.centered,
                highlighted = line.words.indices.filterTo(HashSet()) { line.words[it].ayah == highlight },
                selected = line.words.indices.filterTo(HashSet()) { selected(line.words[it].ayah) },
            )
        }
    }

/**
 * The ayah sheet (design v8 C3): «البقرة ، الآية ٢٥٥», the doors it is in, احفظ / شارك / انسخ, and «اسأل عنها في
 * المجتمع». «استمع» and «من هنا» join with the audio player (Phase 8), «استمع» as the filled one.
 */
@Composable
private fun Sheet(about: AyahAbout, saved: Boolean, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val key = about.ayah.key
    val text = about.ayah.words.joinToString(" ") { it.text } + "\n" +
        stringResource(Res.string.reader_share_ref, about.surahName, format.digits(key.ayah))
    AyahSheet(
        title = stringResource(Res.string.reader_sheet_title, about.surahName, format.digits(key.ayah)),
        actions = listOf(
            AyahAction(
                icon = if (saved) AppIcon.Saved else AppIcon.Save,
                label = stringResource(if (saved) Res.string.reader_saved else Res.string.reader_save),
                onClick = { onIntent(MushafIntent.ToggleSave) },
            ),
            AyahAction(AppIcon.Share, stringResource(Res.string.reader_share), { onIntent(MushafIntent.Share(text)) }),
            AyahAction(AppIcon.Copy, stringResource(Res.string.reader_copy), { onIntent(MushafIntent.Copy(text)) }),
        ),
        ask = AyahAction(AppIcon.Ask, stringResource(Res.string.reader_ask), { onIntent(MushafIntent.Ask) }),
        doors = doorsLine(about.doors, format),
    )
}

/** «في باب: الصبر»، «في بابين: الصبر ، الشكر»، «في أبواب: …»; nothing when it is in none. */
@Composable
private fun doorsLine(doors: List<String>, format: AppFormatter): String? = when (doors.size) {
    0 -> null
    1 -> stringResource(Res.string.reader_doors_one, doors.single())
    2 -> stringResource(Res.string.reader_doors_two, format.parts(doors))
    else -> stringResource(Res.string.reader_doors_more, format.parts(doors))
}

/** The confirmation after an action, for four seconds (design v8 §6 Toast). */
@Composable
private fun Notice(notice: Notice?, onIntent: (MushafIntent) -> Unit, modifier: Modifier) {
    if (notice == null) return
    LaunchedEffect(notice) {
        delay(NOTICE_MS)
        onIntent(MushafIntent.NoticeShown)
    }
    val text = when (notice) {
        Notice.Saved -> stringResource(Res.string.reader_notice_saved)
        Notice.Removed -> stringResource(Res.string.reader_notice_removed)
        Notice.Copied -> stringResource(Res.string.reader_notice_copied)
        Notice.CopiedMany -> stringResource(Res.string.reader_notice_copied_many)
        Notice.ListeningUnavailable -> stringResource(Res.string.reader_listening_unavailable)
        Notice.Downloading -> stringResource(Res.string.reader_notice_downloading)
        Notice.DownloadWaitsForWifi -> stringResource(Res.string.reader_notice_download_waits)
    }
    Box(modifier.padding(Layout.screenPadding)) {
        val icon = when (notice) {
            Notice.Saved -> AppIcon.Saved
            Notice.ListeningUnavailable -> AppIcon.Reciter
            Notice.Downloading, Notice.DownloadWaitsForWifi -> AppIcon.Download
            else -> AppIcon.Done
        }
        Toast(text, icon = icon)
    }
}

private const val NOTICE_MS = 4_000L

/** While the current page waits for its exact font and the download runs: «يُنزَّل خط المصحف الدقيق ، ١٢٠ من ٦٠٤». */
@Composable
private fun FontsLine(state: MushafUiState, format: AppFormatter) {
    val progress = state.fontsProgress ?: return
    val current = state.current ?: return
    if (!progress.running || state.fonts[current] is PageFont.Exact) return
    BasicText(
        stringResource(
            Res.string.reader_fonts_progress,
            format.digits(progress.present),
            format.digits(progress.total),
        ),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth().padding(bottom = Space.s4),
    )
}

/** The one-time question on mobile data (ADR 0013): the size, then «نزّل الآن» or «على Wi-Fi فقط». */
@Composable
private fun MobileDataQuestion(format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val megabytes = MushafFonts.TOTAL_BYTES / BYTES_PER_MEGABYTE
    BasicText(
        stringResource(Res.string.reader_fonts_title),
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
    )
    BasicText(
        stringResource(Res.string.reader_fonts_body, format.digits(megabytes)),
        style = AppTheme.text.bodyS.copy(color = AppTheme.colors.textMuted),
    )
    Button(
        stringResource(Res.string.reader_fonts_now),
        { onIntent(MushafIntent.AnswerMobileData(allow = true)) },
        Modifier.fillMaxWidth(),
    )
    Button(
        stringResource(Res.string.reader_fonts_wifi),
        { onIntent(MushafIntent.AnswerMobileData(allow = false)) },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.Text,
    )
}

/** The mini player (design v8 §6) while a recitation is under way: «البقرة ، الآية ٣» and its controls. */
@Composable
private fun Player(state: MushafUiState, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val playback = state.playback
    val current = playback.current
    val title = if (current != null && state.playingSurah != null) {
        stringResource(Res.string.reader_sheet_title, state.playingSurah, format.digits(current.ayah))
    } else {
        ""
    }
    val speed = when (playback.speed) {
        SPEED_FAST -> Res.string.reader_speed_125
        SPEED_FASTER -> Res.string.reader_speed_15
        SPEED_SLOW -> Res.string.reader_speed_075
        else -> Res.string.reader_speed_1
    }
    val control = { pressed: PlayerControl -> onIntent(MushafIntent.Player(pressed)) }
    MiniPlayer(
        state = MiniPlayerState(
            title = title,
            playing = playback.playing,
            repeat = when (playback.repeat) {
                RecitationRepeat.Off -> RepeatMode.Off
                RecitationRepeat.Ayah -> RepeatMode.Ayah
                RecitationRepeat.Surah -> RepeatMode.Surah
            },
            speed = stringResource(speed),
        ),
        actions = MiniPlayerActions(
            onPlayPause = { control(PlayerControl.PlayPause) },
            onPrevious = { control(PlayerControl.Previous) },
            onNext = { control(PlayerControl.Next) },
            onRepeat = { control(PlayerControl.Repeat) },
            onSpeed = { control(PlayerControl.Speed) },
            onOptions = { control(PlayerControl.Stop) },
        ),
        labels = MiniPlayerLabels(
            play = stringResource(Res.string.reader_play),
            pause = stringResource(Res.string.reader_pause),
            previous = stringResource(Res.string.reader_previous),
            next = stringResource(Res.string.reader_next),
            repeat = stringResource(Res.string.reader_repeat),
            repeatOff = stringResource(Res.string.reader_repeat_off),
            repeatAyah = stringResource(Res.string.reader_repeat_ayah),
            repeatSurah = stringResource(Res.string.reader_repeat_surah),
            speed = stringResource(Res.string.reader_speed),
            options = stringResource(Res.string.reader_stop_listening),
        ),
    )
}

private const val SPEED_FAST = 1.25f
private const val SPEED_FASTER = 1.5f
private const val SPEED_SLOW = 0.75f

/**
 * The ayah bar beside the selection (owner, 2026-12-04): play (from the ayah onwards, or exactly the selected ayahs),
 * save, share, copy and «المزيد». Above the selection, or below it near the page's top.
 */
@Composable
private fun SelectionBar(
    state: MushafUiState,
    anchor: Rect,
    page: Rect,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
) {
    val passage = state.passage
    val text = passage?.let { passageText(it, format) }
    AyahBarPopup(
        anchor = anchor,
        page = page,
        onDismiss = { onIntent(MushafIntent.CloseSheet) },
    ) {
        AyahBar(
            play = AyahBarAction(AppIcon.Play, stringResource(Res.string.reader_listen)) {
                onIntent(MushafIntent.PlaySelection)
            },
            actions = listOfNotNull(
                AyahBarAction(
                    if (state.saved) AppIcon.Saved else AppIcon.Save,
                    stringResource(if (state.saved) Res.string.reader_saved else Res.string.reader_save),
                ) { onIntent(MushafIntent.ToggleSave) },
                text?.let { shared ->
                    AyahBarAction(AppIcon.Share, stringResource(Res.string.reader_share)) {
                        onIntent(MushafIntent.Share(shared))
                    }
                },
                text?.let { copied ->
                    AyahBarAction(AppIcon.Copy, stringResource(Res.string.reader_copy)) {
                        onIntent(MushafIntent.Copy(copied))
                    }
                },
                AyahBarAction(AppIcon.More, stringResource(Res.string.reader_more)) {
                    onIntent(MushafIntent.More(open = true))
                },
            ),
        )
    }
}

/** «الجزء ٢٩ ، الحزب ٥٧ ، الربع ١». */
@Composable
private fun place(page: ReaderPage, format: AppFormatter): String = format.parts(
    stringResource(Res.string.reader_juz, format.digits(page.juz)),
    stringResource(Res.string.reader_hizb, format.digits(page.hizb)),
    stringResource(Res.string.reader_quarter, format.digits(page.quarter)),
)

@Composable
private fun Failed(page: Int, onIntent: (MushafIntent) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState(
            title = stringResource(Res.string.reader_error),
            body = null,
            action = stringResource(Res.string.reader_retry),
            onAction = { onIntent(MushafIntent.Retry(page)) },
        )
    }
}

/** «آية واحدة»، «آيتان»، «٧ آيات»، «٣٠ آية». */
private val Ayahs = Plural(
    Res.string.reader_ayahs_zero,
    Res.string.reader_ayahs_one,
    Res.string.reader_ayahs_two,
    Res.string.reader_ayahs_few,
    Res.string.reader_ayahs_many,
    Res.string.reader_ayahs_other,
)
