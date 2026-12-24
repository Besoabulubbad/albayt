package app.albayt.feature.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.AyahAction
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.AyahBarPopup
import app.albayt.core.designsystem.component.AyahSheet
import app.albayt.core.designsystem.component.BandMark
import app.albayt.core.designsystem.component.BarGround
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.HidingBar
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.PageHeadLine
import app.albayt.core.designsystem.component.PlayerBar
import app.albayt.core.designsystem.component.PlayerBarActions
import app.albayt.core.designsystem.component.PlayerBarLabels
import app.albayt.core.designsystem.component.PlayerBarState
import app.albayt.core.designsystem.component.PrintedAyah
import app.albayt.core.designsystem.component.PrintedLine
import app.albayt.core.designsystem.component.PrintedPage
import app.albayt.core.designsystem.component.ReaderTopBar
import app.albayt.core.designsystem.component.ReaderTopBarHeight
import app.albayt.core.designsystem.component.ReaderTopBarLabels
import app.albayt.core.designsystem.component.RepeatMode
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.printed
import app.albayt.core.designsystem.printedLineWidth
import app.albayt.core.designsystem.rememberMushafFontFamily
import app.albayt.core.designsystem.rememberSurahNameFontFamily
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.AyahAbout
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.ReaderPage
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_ayahs_few
import app.albayt.feature.mushaf.resources.reader_ayahs_many
import app.albayt.feature.mushaf.resources.reader_ayahs_one
import app.albayt.feature.mushaf.resources.reader_ayahs_other
import app.albayt.feature.mushaf.resources.reader_ayahs_two
import app.albayt.feature.mushaf.resources.reader_ayahs_zero
import app.albayt.feature.mushaf.resources.reader_back
import app.albayt.feature.mushaf.resources.reader_band_ayahs
import app.albayt.feature.mushaf.resources.reader_band_order
import app.albayt.feature.mushaf.resources.reader_copy
import app.albayt.feature.mushaf.resources.reader_error
import app.albayt.feature.mushaf.resources.reader_fonts_body
import app.albayt.feature.mushaf.resources.reader_fonts_now
import app.albayt.feature.mushaf.resources.reader_fonts_progress
import app.albayt.feature.mushaf.resources.reader_fonts_title
import app.albayt.feature.mushaf.resources.reader_fonts_wifi
import app.albayt.feature.mushaf.resources.reader_hizb
import app.albayt.feature.mushaf.resources.reader_juz
import app.albayt.feature.mushaf.resources.reader_listen
import app.albayt.feature.mushaf.resources.reader_listening_unavailable
import app.albayt.feature.mushaf.resources.reader_loading
import app.albayt.feature.mushaf.resources.reader_more
import app.albayt.feature.mushaf.resources.reader_next
import app.albayt.feature.mushaf.resources.reader_notice_copied
import app.albayt.feature.mushaf.resources.reader_notice_copied_many
import app.albayt.feature.mushaf.resources.reader_notice_download_waits
import app.albayt.feature.mushaf.resources.reader_notice_downloading
import app.albayt.feature.mushaf.resources.reader_notice_removed
import app.albayt.feature.mushaf.resources.reader_notice_saved
import app.albayt.feature.mushaf.resources.reader_of
import app.albayt.feature.mushaf.resources.reader_order
import app.albayt.feature.mushaf.resources.reader_page
import app.albayt.feature.mushaf.resources.reader_pause
import app.albayt.feature.mushaf.resources.reader_play
import app.albayt.feature.mushaf.resources.reader_player_reciter
import app.albayt.feature.mushaf.resources.reader_player_title
import app.albayt.feature.mushaf.resources.reader_previous
import app.albayt.feature.mushaf.resources.reader_repeat
import app.albayt.feature.mushaf.resources.reader_repeat_ayah
import app.albayt.feature.mushaf.resources.reader_repeat_off
import app.albayt.feature.mushaf.resources.reader_repeat_surah
import app.albayt.feature.mushaf.resources.reader_retry
import app.albayt.feature.mushaf.resources.reader_save
import app.albayt.feature.mushaf.resources.reader_saved
import app.albayt.feature.mushaf.resources.reader_search
import app.albayt.feature.mushaf.resources.reader_settings
import app.albayt.feature.mushaf.resources.reader_share
import app.albayt.feature.mushaf.resources.reader_share_ref
import app.albayt.feature.mushaf.resources.reader_sheet_title
import app.albayt.feature.mushaf.resources.reader_speed
import app.albayt.feature.mushaf.resources.reader_speed_075
import app.albayt.feature.mushaf.resources.reader_speed_1
import app.albayt.feature.mushaf.resources.reader_speed_125
import app.albayt.feature.mushaf.resources.reader_speed_15
import app.albayt.feature.mushaf.resources.reader_stop_listening
import app.albayt.feature.mushaf.resources.reader_surah
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/**
 * The reader, stateless (design v10 Q2): the top bar (back, search, and the ⋮ that opens «إعدادات القراءة»), the
 * printed pages swiped right to left as in a Mushaf, each under its own line («سورة البقرة» and «الجزء ٢ ، الحزب ٣»),
 * and the page bar with «الصفحة ٢٣» and «من ٦٠٤» at its two ends. The top bar hides by itself and returns on a tap
 * outside the words (docs/specs/screens.md, "The reader's bars hide by themselves").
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
        Reader(state, format, onIntent, reducedMotion)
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
        // «المزيد»: the selection's details: one ayah's sheet, or a range's.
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
            // The two answers stay at the sheet's bottom while its words scroll (the board's Z5).
            actions = { MobileDataAnswers(onIntent) },
        ) {
            MobileDataQuestion(format)
        }
        // Over the sheet, so the confirmation is seen while the sheet is open.
        Notice(state.notice, onIntent, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * The top bar, the pages and the page bar. The top bar lies over a room of its own at the top, which stays when the
 * bar is hidden: the page is fitted once and never moves. On a wide screen (a phone on its side) the page fills the
 * width and is scrolled, from under that room, and the page bar follows the last line.
 */
@Composable
private fun Reader(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val opening = state.opening
    BoxWithConstraints(Modifier.fillMaxSize().background(AppTheme.page.paper)) {
        val wide = maxWidth > maxHeight
        val margin = pageMargin(wide, state.look.margins)
        BarGround(
            resting = state.barRests,
            onRest = { onIntent(MushafIntent.Rested) },
            onTap = { onIntent(MushafIntent.TapOutside) },
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(Modifier.fillMaxSize()) {
                if (!wide) Spacer(Modifier.height(ReaderTopBarHeight))
                if (opening != null) {
                    Box(Modifier.weight(1f)) {
                        val number = @Composable { PageNumber(state.current ?: opening, format, margin) }
                        val scrolled = if (wide) ScrolledPage(top = ReaderTopBarHeight, foot = number) else null
                        Pages(state, opening, format, onIntent, PageShape(margin, scrolled))
                    }
                    if (state.playback.active) Player(state, format, onIntent, reducedMotion)
                    if (!wide) PageNumber(state.current ?: opening, format, margin)
                    FontsLine(state, format)
                } else if (state.failed) {
                    Failed(state.current ?: 1, onIntent)
                }
            }
            HidingBar(state.barShown, reducedMotion = reducedMotion) { TopBar(onIntent) }
        }
    }
}

/**
 * The reader's top bar (Q2): back, search, and the ⋮, which opens «إعدادات القراءة» and says so. The board's switch
 * «قراءة ، دراسة» joins with «دراسة» (docs/specs/screens.md, "The reader's bars").
 */
@Composable
private fun TopBar(onIntent: (MushafIntent) -> Unit) {
    ReaderTopBar(
        labels = ReaderTopBarLabels(
            back = stringResource(Res.string.reader_back),
            search = stringResource(Res.string.reader_search),
            menu = stringResource(Res.string.reader_settings),
        ),
        onBack = { onIntent(MushafIntent.Back) },
        onSearch = { onIntent(MushafIntent.OpenSearch) },
        onMenu = { onIntent(MushafIntent.Settings(open = true)) },
    )
}

/** The page's side margin: the line over the page and the page bar stand at it too, in line with the verse. */
private fun pageMargin(wide: Boolean, margins: PageMargins): Dp = when {
    wide -> Space.s32
    margins == PageMargins.Narrow -> Space.s8
    else -> Space.screenGutter
}

/** «الصفحة ٢٣» and «من ٦٠٤», at the two ends of the page bar. */
@Composable
private fun PageNumber(page: Int, format: AppFormatter, margin: Dp) = PageBar(
    page = stringResource(Res.string.reader_page, format.digits(page)),
    of = stringResource(Res.string.reader_of, format.digits(MushafPage.COUNT)),
    margin = margin,
)

/**
 * The line over a page: «سورة البقرة» for the surah open at its top, and «الجزء ٢ ، الحزب ٣». It keeps its room while
 * the page is not there yet, so the page's lines do not move when it comes.
 */
@Composable
private fun PageHead(page: ReaderPage?, format: AppFormatter, margin: Dp) = PageHeadLine(
    surah = page?.let { stringResource(Res.string.reader_surah, it.surah.name) }.orEmpty(),
    place = page?.let { place(it, format) }.orEmpty(),
    margin = margin,
)

/** How a page stands on this screen: its side [margin], and how it is [scrolled] on a wide screen (else it fits). */
private class PageShape(val margin: Dp, val scrolled: ScrolledPage?)

@Composable
private fun Pages(
    state: MushafUiState,
    opening: Int,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    shape: PageShape,
) {
    val scrolled = shape.scrolled
    val pager = rememberPagerState(initialPage = opening - 1) { MushafPage.COUNT }
    LaunchedEffect(pager) {
        // The opening page is shown, not read; every page settled on after a swipe is read.
        onIntent(MushafIntent.Shown(opening, turned = false))
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { index ->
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
        Page(number, state, format, onIntent, shape) { bounds ->
            if (bounds == null) selectionBounds.remove(number) else selectionBounds[number] = bounds
        }
    }
}

/**
 * Page [number] under its own line, in its own font, or why it is not there. Upright the line stands over the page;
 * on a wide screen it is the head of what is scrolled.
 */
@Composable
private fun Page(
    number: Int,
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    shape: PageShape,
    onSelectionBounds: (Rect?) -> Unit,
) {
    val loaded = (state.pages[number] as? ScreenState.Content)?.data
    val head = @Composable { PageHead(loaded, format, shape.margin) }
    val scrolled = shape.scrolled?.headed(head)
    Column(Modifier.fillMaxSize()) {
        // The board's page keeps this much of its paper above its line.
        if (scrolled == null) Box(Modifier.padding(top = Space.s6)) { head() }
        PageBody(number, state, format, onIntent, PageShape(shape.margin, scrolled), onSelectionBounds)
    }
}

@Composable
private fun PageBody(
    number: Int,
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    shape: PageShape,
    onSelectionBounds: (Rect?) -> Unit,
) {
    val scrolled = shape.scrolled
    val font = state.fonts[number] ?: PageFont.Fallback
    val family = rememberMushafFontFamily(font)
    val names = rememberSurahNameFontFamily(state.surahNames)
    val basmalaFont = state.fonts[MushafViewModel.BASMALA_PAGE] ?: PageFont.Fallback
    val basmalaFamily = (basmalaFont as? PageFont.Exact)?.let { rememberMushafFontFamily(it) }
    val edges = if (scrolled == null) {
        // The page's first line follows the line over it; under its last line the paper keeps what the board keeps.
        Modifier.padding(start = shape.margin, end = shape.margin, bottom = Space.s6)
    } else {
        Modifier.padding(horizontal = shape.margin)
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
                onSelectionBounds = onSelectionBounds,
            )
            is ScreenState.Error, is ScreenState.Offline -> Failed(number, onIntent)
            ScreenState.Loading, ScreenState.Empty, null -> Unit
        }
    }
}

/** Whether an ayah is lit as selected: the tapped one, or one in the long-pressed range. */
private fun selection(state: MushafUiState): (AyahKey) -> Boolean = { key -> state.selection?.contains(key) == true }

/**
 * The page's lines for the printed page: the surah bands, the basmala, and the words (the arrival verse lit). Each word
 * goes with its ayah, which a screen reader is given by name and then word by word in the words' own letters.
 */
@Composable
private fun lines(
    page: ReaderPage,
    highlight: AyahKey?,
    selected: (AyahKey) -> Boolean,
    font: PageFont,
    basmalaFont: PageFont,
    format: AppFormatter,
): List<PrintedLine> {
    val ayahs = spokenAyahs(page, format)
    return page.page.lines.map { line ->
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
                        pluralString(Ayahs, surah.ayahCount, format.digits(surah.ayahCount)),
                        stringResource(Res.string.reader_order, format.digits(surah.number)),
                    ),
                )
            }
            is MushafLine.Basmala -> PrintedLine.Basmala(page.basmala.map { it.printed(basmalaFont) })
            is MushafLine.Words -> PrintedLine.Words(
                words = line.words.map { it.printed(font, ayahs.getValue(it.ayah)) },
                centered = line.centered,
                highlighted = line.words.indices.filterTo(HashSet()) { line.words[it].ayah == highlight },
                selected = line.words.indices.filterTo(HashSet()) { selected(line.words[it].ayah) },
            )
        }
    }
}

/**
 * The page's ayahs as a screen reader names them, each before its own words: «البقرة ، الآية ٢٥٥», as the ayah's sheet
 * names it. An ayah's surah is the one open at the top of the page, or one whose band is on the page.
 */
@Composable
private fun spokenAyahs(page: ReaderPage, format: AppFormatter): Map<AyahKey, PrintedAyah> {
    val keys = remember(page) {
        page.page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }.map { it.ayah }.distinct()
    }
    return keys.associateWith { key ->
        val surah = page.bands[key.surah] ?: page.surah
        PrintedAyah(key, stringResource(Res.string.reader_sheet_title, surah.name, format.digits(key.ayah)))
    }
}

/** The ayah sheet (design v8 C3): «البقرة ، الآية ٢٥٥», then احفظ / شارك / انسخ. */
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
        ask = null,
    )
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
    Box(modifier.padding(Space.screenGutter)) {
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
private fun MobileDataQuestion(format: AppFormatter) {
    val megabytes = MushafFonts.TOTAL_BYTES / BYTES_PER_MEGABYTE
    BasicText(
        stringResource(Res.string.reader_fonts_title),
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
    )
    BasicText(
        stringResource(Res.string.reader_fonts_body, format.digits(megabytes)),
        style = AppTheme.text.body.copy(color = AppTheme.colors.textMuted),
    )
}

@Composable
private fun MobileDataAnswers(onIntent: (MushafIntent) -> Unit) {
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

/**
 * The player bar (design v10 Q4) while a recitation is under way: «البقرة ١٥٢» with the reciter, and its six
 * controls. Until the sound starts, its play button says that it is loading.
 */
@Composable
private fun Player(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val playback = state.playback
    val current = playback.current
    val title = if (current != null && state.playingSurah != null) {
        stringResource(Res.string.reader_player_title, state.playingSurah, format.digits(current.ayah))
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
    PlayerBar(
        state = PlayerBarState(
            title = title,
            reciter = stringResource(Res.string.reader_player_reciter),
            playing = playback.playing,
            repeat = when (playback.repeat) {
                RecitationRepeat.Off -> RepeatMode.Off
                RecitationRepeat.Ayah -> RepeatMode.Ayah
                RecitationRepeat.Surah -> RepeatMode.Surah
            },
            speed = stringResource(speed),
            loading = playback.loading,
        ),
        actions = PlayerBarActions(
            onPlayPause = { control(PlayerControl.PlayPause) },
            onPrevious = { control(PlayerControl.Previous) },
            onNext = { control(PlayerControl.Next) },
            onRepeat = { control(PlayerControl.Repeat) },
            onSpeed = { control(PlayerControl.Speed) },
            onStop = { control(PlayerControl.Stop) },
        ),
        labels = PlayerBarLabels(
            play = stringResource(Res.string.reader_play),
            pause = stringResource(Res.string.reader_pause),
            previous = stringResource(Res.string.reader_previous),
            next = stringResource(Res.string.reader_next),
            repeat = stringResource(Res.string.reader_repeat),
            repeatOff = stringResource(Res.string.reader_repeat_off),
            repeatAyah = stringResource(Res.string.reader_repeat_ayah),
            repeatSurah = stringResource(Res.string.reader_repeat_surah),
            speed = stringResource(Res.string.reader_speed),
            stop = stringResource(Res.string.reader_stop_listening),
            loading = stringResource(Res.string.reader_loading),
        ),
        reducedMotion = reducedMotion,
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

/** «الجزء ٢٩ ، الحزب ٥٧». */
@Composable
private fun place(page: ReaderPage, format: AppFormatter): String = format.parts(
    stringResource(Res.string.reader_juz, format.digits(page.juz)),
    stringResource(Res.string.reader_hizb, format.digits(page.hizb)),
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
