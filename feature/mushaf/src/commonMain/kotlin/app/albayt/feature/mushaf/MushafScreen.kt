package app.albayt.feature.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.OnPaper
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.AyahBarPopup
import app.albayt.core.designsystem.component.BarGround
import app.albayt.core.designsystem.component.BarWords
import app.albayt.core.designsystem.component.BarsOfAFittedPage
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.HidingBar
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PlayerBar
import app.albayt.core.designsystem.component.PlayerBarActions
import app.albayt.core.designsystem.component.PlayerBarLabels
import app.albayt.core.designsystem.component.PlayerBarState
import app.albayt.core.designsystem.component.ReaderTopBar
import app.albayt.core.designsystem.component.ReaderTopBarHeight
import app.albayt.core.designsystem.component.ReaderTopBarLabels
import app.albayt.core.designsystem.component.RepeatMode
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.designsystem.component.pageLinesHeight
import app.albayt.core.designsystem.component.printedPageWidth
import app.albayt.core.designsystem.component.turnTo
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PageMargins
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.model.Reciter
import app.albayt.core.ui.MushafPageHead
import app.albayt.core.ui.MushafPageLines
import app.albayt.core.ui.MushafPageNumber
import app.albayt.core.ui.PageFonts
import app.albayt.core.ui.PageLights
import app.albayt.core.ui.PageTouch
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.mushafTurnsAgainstTheWords
import app.albayt.core.ui.problem
import app.albayt.core.ui.said
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_back
import app.albayt.feature.mushaf.resources.reader_bookmark
import app.albayt.feature.mushaf.resources.reader_change_reciter
import app.albayt.feature.mushaf.resources.reader_close_player
import app.albayt.feature.mushaf.resources.reader_copy
import app.albayt.feature.mushaf.resources.reader_error
import app.albayt.feature.mushaf.resources.reader_fonts_body
import app.albayt.feature.mushaf.resources.reader_fonts_now
import app.albayt.feature.mushaf.resources.reader_fonts_progress
import app.albayt.feature.mushaf.resources.reader_fonts_title
import app.albayt.feature.mushaf.resources.reader_fonts_wifi
import app.albayt.feature.mushaf.resources.reader_listen
import app.albayt.feature.mushaf.resources.reader_loading
import app.albayt.feature.mushaf.resources.reader_more
import app.albayt.feature.mushaf.resources.reader_next
import app.albayt.feature.mushaf.resources.reader_pause
import app.albayt.feature.mushaf.resources.reader_play
import app.albayt.feature.mushaf.resources.reader_player_title
import app.albayt.feature.mushaf.resources.reader_previous
import app.albayt.feature.mushaf.resources.reader_repeat
import app.albayt.feature.mushaf.resources.reader_repeat_ayah
import app.albayt.feature.mushaf.resources.reader_repeat_off
import app.albayt.feature.mushaf.resources.reader_repeat_surah
import app.albayt.feature.mushaf.resources.reader_retry
import app.albayt.feature.mushaf.resources.reader_saved
import app.albayt.feature.mushaf.resources.reader_search
import app.albayt.feature.mushaf.resources.reader_settings
import app.albayt.feature.mushaf.resources.reader_share
import app.albayt.feature.mushaf.resources.reader_speed
import app.albayt.feature.mushaf.resources.reader_speed_075
import app.albayt.feature.mushaf.resources.reader_speed_1
import app.albayt.feature.mushaf.resources.reader_speed_125
import app.albayt.feature.mushaf.resources.reader_speed_15
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/**
 * The reader, stateless (design v10 Q2): the top bar (back, search, and the ⋮ that opens «إعدادات القراءة»), the
 * printed pages swiped right to left as in a Mushaf, each under its own line («سورة البقرة» and «الجزء ٢ ، الحزب ٣»),
 * and the page bar with «الصفحة ٢٣» and «من ٦٠٤» at its two ends. The top bar hides by itself and returns on a tap
 * outside the words (docs/specs/screens.md, "The reader's bars hide by themselves").
 *
 * - Nothing is drawn until the reading settings are read from the device ([MushafUiState.look]): the page never
 *   opens in one look and jumps to another.
 * - The paper and the ink are the theme's page colours (`AppTheme.page`), which the app's root sets from «لون
 *   الصفحة». What stands on the paper with no ground of its own takes the page's side with it ([OnPaper]): the top
 *   bar's controls, the words of a page that failed, the ayah bar and the line of confirmation, which are filled
 *   with the ink of the ground under them, and the player bar, which stands in the page's own column over its page
 *   bar. The sheets come over the scrim and keep the app's look.
 * - While the radio plays, its dock stands in the player bar's slot and the ayah on air is lit
 *   (docs/specs/screens/reader.md, "The radio on the Mushaf page").
 */
@Composable
fun MushafScreen(
    state: MushafUiState,
    onIntent: (MushafIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val look = state.look ?: return
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize()) {
        Reader(state, look, format, onIntent, reducedMotion)
        SettingsSheets(state, look, format, onIntent, reducedMotion)
        // «المزيد» (Q3b): the selection's place, and «ملاحظة». What it showed stays in it while it leaves.
        val note = lastOf(state.note)
        ModalSheet(
            visible = state.moreOpen && state.note != null,
            onDismiss = { onIntent(MushafIntent.More(open = false)) },
            reducedMotion = reducedMotion,
        ) {
            if (note != null) {
                MoreSheet(
                    note,
                    state.studyOpen,
                    state.studyLocked,
                    state.listening?.reciter,
                    format,
                    onIntent,
                )
            }
        }
        ModalSheet(
            visible = state.sharing,
            onDismiss = { onIntent(MushafIntent.AskShare(open = false)) },
            reducedMotion = reducedMotion,
        ) {
            lastOf(state.passage)?.let { ShareSheetRows(it, format, onIntent) }
        }
        CollectionSheets(state, format, onIntent, reducedMotion)
        ModalSheet(
            visible = state.askMobileData,
            onDismiss = { onIntent(MushafIntent.PostponeMobileData) },
            reducedMotion = reducedMotion,
            // The two answers stay at the sheet's bottom while its words scroll (the board's Z5).
            actions = { MobileDataAnswers(onIntent) },
        ) {
            MobileDataQuestion(format)
        }
    }
}

/**
 * «إعدادات القراءة», and the choices of one of its two listening rows, which take its place while they are open:
 * closing them comes back to it. The reciter's are opened from the page too, by the player bar and by «المزيد», and
 * then closing them comes back to the page. What is taller than a sheet's nine tenths of the screen scrolls inside it
 * (large text, a short screen).
 */
@Composable
private fun SettingsSheets(
    state: MushafUiState,
    look: ReadingLook,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val listening = state.listening
    val choosing = state.choosing.takeIf { listening != null }
    ModalSheet(
        visible = state.settingsOpen && choosing == null,
        onDismiss = { onIntent(MushafIntent.Settings(open = false)) },
        reducedMotion = reducedMotion,
    ) {
        val rows = SettingsRows(listening, PagesStatus(state.fontsProgress, state.mobileData))
        ReadingSettingsSheet(look, rows, state.studyOpen, state.studyLocked, format, onIntent)
    }
    // What the sheet showed stays in it while it leaves.
    val row = lastOf(choosing)
    ModalSheet(
        visible = choosing != null,
        onDismiss = { onIntent(MushafIntent.ListeningChoices(row = null)) },
        reducedMotion = reducedMotion,
    ) {
        if (row != null && listening != null) ListeningChoiceSheet(row, listening, format, onIntent)
    }
}

/**
 * What stands between the page and its page bar. The player bar stands on the paper: the page's side too. While the
 * radio plays its dock has that slot, and a live's while one is heard (one sound: never two of them). The daily
 * reading's foot has it only while no sound holds it (ADR 0062).
 */
@Composable
private fun FootSlot(
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val radio = state.radio
    val live = state.live
    when {
        state.playback.active -> OnPaper { Player(state, format, onIntent, reducedMotion) }
        radio != null -> OnPaper { RadioDock(radio, format, onIntent, reducedMotion) }
        live != null -> OnPaper { LiveDock(live, format, onIntent, reducedMotion) }
        state.daily != null -> OnPaper { DailyDock(state.daily, format, onIntent) }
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
    look: ReadingLook,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val opening = state.opening
    BoxWithConstraints(Modifier.fillMaxSize().background(AppTheme.page.paper)) {
        val wide = maxWidth > maxHeight
        val margin = pageMargin(wide, look.margins)
        // A control of the bar that a keyboard stands on is not taken from under it.
        var barFocused by remember { mutableStateOf(false) }
        BarGround(
            resting = state.barRests && !barFocused,
            onRest = { onIntent(MushafIntent.Rested) },
            onTap = { onIntent(MushafIntent.TapOutside) },
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(Modifier.fillMaxSize()) {
                if (!wide) Spacer(Modifier.height(ReaderTopBarHeight))
                // Upright, the page is fitted to its height, and the bars around it give way to it at large text.
                state.daily?.let { BarsOfAFittedPage(fitted = !wide) { OnPaper { DailyEndLine(it, format) } } }
                if (opening != null) {
                    Box(Modifier.weight(1f)) {
                        val number = @Composable { MushafPageNumber(state.current ?: opening, margin) }
                        val scrolled = if (wide) ScrolledPage(top = ReaderTopBarHeight, foot = number) else null
                        Pages(state, opening, format, onIntent, PageShape(margin, scrolled))
                    }
                    BarsOfAFittedPage(fitted = !wide) {
                        FootSlot(state, format, onIntent, reducedMotion)
                        if (!wide) MushafPageNumber(state.current ?: opening, margin)
                        FontsLine(state, format)
                    }
                } else if (state.failed) {
                    Failed(state.current ?: 1, onIntent)
                }
            }
            // The bar's controls are on the paper, so their focus ring takes the page's side.
            HidingBar(state.barShown, Modifier.onFocusChanged { barFocused = it.hasFocus }, reducedMotion) {
                // In the daily reading's mode the bar is the reading's own (T2).
                BarsOfAFittedPage(fitted = !wide) {
                    OnPaper { state.daily?.let { DailyTopBar(it, format, onIntent) } ?: TopBar(onIntent) }
                }
            }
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

/**
 * The page's side margin: the line over the page and the page bar stand at it too, in line with the verse.
 *
 * An upright screen wider than the app's column (an unfolded phone, a tablet) is wider than the page is at its height.
 * There the page keeps the shape it was printed in and stands in the middle, and its words are not drawn apart to
 * reach the edges. It is the same with a recitation under way: the page does not move sideways for the player bar.
 */
@Composable
private fun BoxWithConstraintsScope.pageMargin(wide: Boolean, margins: PageMargins): Dp {
    if (wide) return Space.s32
    val chosen = if (margins == PageMargins.Narrow) Space.s8 else Space.screenGutter
    if (maxWidth <= Size.columnMaxWidth) return chosen
    // The page's lines have what the top bar's room, the two lines around the page and its paper leave of the height.
    val lines = maxHeight - ReaderTopBarHeight - pageLinesHeight() - Space.s6 * 2
    return maxOf(chosen, (maxWidth - printedPageWidth(lines)) / 2)
}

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
        // The page the reader arrives at is shown, not read; every page settled on after a swipe is read. That is the
        // opening page the first time, and the page that was left when a person comes back from a search or a jump.
        onIntent(MushafIntent.Shown(pager.settledPage + 1, turned = false))
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { index ->
            onIntent(MushafIntent.Shown(index + 1, turned = true))
        }
    }
    // The reader turns to the page of the ayah being recited, or of the ayah on air.
    val lessMotion = LocalReducedMotion.current
    LaunchedEffect(state.follow) {
        val page = state.follow ?: return@LaunchedEffect
        pager.turnTo(page - 1, lessMotion)
        onIntent(MushafIntent.Followed)
    }
    // Where the selection is on each page, and the pages' area, to place the ayah bar beside it.
    val selectionBounds = remember { mutableStateMapOf<Int, Rect>() }
    var area by remember { mutableStateOf(Rect.Zero) }
    // The bar shows only on a page that holds part of the selection, once a page turn is over.
    val still by remember { derivedStateOf { pager.currentPage == pager.settledPage } }
    // It is a window of its own, over everything: an open sheet hides it.
    val barFits = state.selection != null && !state.sheetOpen && still
    // How much of the page's foot the line of confirmation takes while it shows: the bar keeps clear of it.
    var lineHeight by remember { mutableStateOf(0) }
    selectionBounds[pager.currentPage + 1]?.takeIf { barFits && it.overlaps(area) }?.let {
        val underBar = with(LocalDensity.current) { scrolled?.top?.toPx() ?: 0f }
        val free = area.copy(top = area.top + underBar, bottom = area.bottom - lineHeight)
        // The ayah bar is filled with the ink of the ground it floats over, so it takes the page's side.
        OnPaper { SelectionBar(state, it.intersect(area), free, format, onIntent) }
    }
    val beside = pagesBeside(pager, opening)
    val focus = remember { PagesFocus() }
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize().onGloballyPositioned { area = it.boundsInRoot() }
            .enteredAt { focus.of(pager.currentPage + 1) },
        reverseLayout = mushafTurnsAgainstTheWords(),
        beyondViewportPageCount = 1,
    ) { index ->
        val number = index + 1
        DisposableEffect(number) {
            onDispose {
                selectionBounds.remove(number)
                focus.forget(number)
            }
        }
        Box(Modifier.focusRequester(focus.of(number)).focusGroup()) {
            Page(number, state, format, onIntent, shape, waits = !beside.laidOut(number)) { bounds ->
                if (bounds == null) selectionBounds.remove(number) else selectionBounds[number] = bounds
            }
        }
    }
    // So is the line of confirmation.
    OnPaper { ReaderNotice(state, onIntent) { lineHeight = it } }
}

/**
 * Where a keyboard's focus goes when it comes to the pages from outside them: to the open one ([enteredAt]). Left to
 * itself it goes to the first word laid out, which is on the page beside, and the reader turned to that page by itself:
 * four seconds after a search was opened with a keyboard's Enter, as the bar left with the focus in it.
 */
private class PagesFocus {
    private val pages = HashMap<Int, FocusRequester>()
    fun of(page: Int): FocusRequester = pages.getOrPut(page, ::FocusRequester)
    fun forget(page: Int) {
        pages.remove(page)
    }
}

private fun Modifier.enteredAt(open: () -> FocusRequester): Modifier =
    focusProperties { onEnter = { open().requestFocus() } }.focusGroup()

/**
 * Which pages beside the open one are laid out (docs/specs/screens.md, "One page gives way to the next").
 *
 * A swipe needs the pages on both sides ready under the finger; arriving does not. Laid out with the open page, they
 * made its first frame three pages' work where one is seen. So the reader arrives with its open page alone, and the
 * two beside it follow once it has arrived, after the time a page takes to arrive (`motion.slow`): the next one
 * first, then the one before. A page that is moved before that, by a finger or by the recitation, has them at once.
 */
private class PagesBeside(private val opening: Int, private val ready: Int) {
    fun laidOut(page: Int): Boolean = when (page) {
        opening -> true
        opening + 1 -> ready >= NEXT
        else -> ready >= BOTH
    }

    companion object {
        const val NONE = 0
        const val NEXT = 1
        const val BOTH = 2
    }
}

@Composable
private fun pagesBeside(pager: PagerState, opening: Int): PagesBeside {
    var ready by remember(pager) { mutableIntStateOf(PagesBeside.NONE) }
    val moved by remember(pager) {
        derivedStateOf { pager.isScrollInProgress || pager.currentPage != opening - 1 }
    }
    LaunchedEffect(pager) {
        delay(Durations.slow.toLong())
        // Each in a frame of its own, clear of the frame in which the page that left is taken down.
        repeat(FRAMES_APART) { withFrameNanos { } }
        ready = maxOf(ready, PagesBeside.NEXT)
        repeat(FRAMES_APART) { withFrameNanos { } }
        ready = PagesBeside.BOTH
    }
    // Once moved, every page is laid out as it comes, as a pager's are.
    if (moved && ready != PagesBeside.BOTH) SideEffect { ready = PagesBeside.BOTH }
    return PagesBeside(opening, if (moved) PagesBeside.BOTH else ready)
}

/** The frames between the end of an arrival and the first page beside, and between the two pages beside. */
private const val FRAMES_APART = 2

/**
 * Page [number] under its own line, in its own font, or why it is not there. Upright the line stands over the page;
 * on a wide screen it is the head of what is scrolled. A page that [waits] to be laid out ([PagesBeside]) is its
 * paper alone, as one that is not read yet.
 */
@Composable
private fun Page(
    number: Int,
    state: MushafUiState,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    shape: PageShape,
    waits: Boolean,
    onSelectionBounds: (Rect?) -> Unit,
) {
    val loaded = (state.pages[number] as? ScreenState.Content)?.data.takeUnless { waits }
    val head = @Composable {
        BarsOfAFittedPage(fitted = shape.scrolled == null) { MushafPageHead(loaded, shape.margin) }
    }
    val scrolled = shape.scrolled?.headed(head)
    Column(Modifier.fillMaxSize()) {
        // The board's page keeps this much of its paper above its line.
        if (scrolled == null) Box(Modifier.padding(top = Space.s6)) { head() }
        if (!waits) PageBody(number, state, format, onIntent, PageShape(shape.margin, scrolled), onSelectionBounds)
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
    val edges = if (scrolled == null) {
        // The page's first line follows the line over it; under its last line the paper keeps what the board keeps.
        Modifier.padding(start = shape.margin, end = shape.margin, bottom = Space.s6)
    } else {
        Modifier.padding(horizontal = shape.margin)
    }
    Box(Modifier.fillMaxSize().then(edges)) {
        when (val page = state.pages[number]) {
            is ScreenState.Content -> MushafPageLines(
                page = page.data,
                fonts = PageFonts(state.fonts[number], state.fonts[MushafViewModel.BASMALA_PAGE], state.surahNames),
                // The ayah being recited is lit, or the one on air; with no sound, the verse a jump landed on.
                lights = PageLights(
                    recited = state.lit,
                    selected = { state.selection?.contains(it) == true },
                    heard = state.heard,
                ),
                touch = PageTouch(
                    onTap = { line, word -> onIntent(MushafIntent.TapWord(number, line, word)) },
                    onLongPress = { line, word -> onIntent(MushafIntent.LongPressWord(number, line, word)) },
                    onSelectionBounds = onSelectionBounds,
                ),
                format = format,
                scrolled = scrolled,
            )
            is ScreenState.Error, is ScreenState.Offline -> Failed(number, onIntent)
            ScreenState.Loading, ScreenState.Empty, null -> Unit
        }
    }
}

/** While the current page waits for its exact font and the download runs: «يُنزَّل خط المصحف الدقيق ، ١٢٠ من ٦٠٤». */
@Composable
private fun FontsLine(state: MushafUiState, format: AppFormatter) {
    val progress = state.fontsProgress ?: return
    val current = state.current ?: return
    if (!progress.running || state.fonts[current] is PageFont.Exact) return
    BarWords(listOf(AppTheme.text.caption), Modifier.fillMaxWidth(), below = Space.s4) {
        BasicText(
            stringResource(
                Res.string.reader_fonts_progress,
                format.digits(progress.present),
                format.digits(progress.total),
            ),
            // On the paper, like the page bar over it: the page's quiet colour.
            style = AppTheme.text.caption.copy(color = AppTheme.page.muted, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
    }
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
 * The player bar (design v10 Q4, ADR 0051) while a recitation is under way: «البقرة ١٥٢» with the reciter, its five
 * controls, and the close in its corner, which stops the recitation. Until the sound starts, its play button says
 * that it is loading.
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
        stringResource(Res.string.reader_player_title, format.surah(state.playingSurah), format.digits(current.ayah))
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
            reciter = (state.listening?.reciter ?: Reciter.Default).said(),
            playing = playback.playing,
            repeat = when (playback.repeat) {
                RecitationRepeat.Off -> RepeatMode.Off
                RecitationRepeat.Ayah -> RepeatMode.Ayah
                RecitationRepeat.Surah -> RepeatMode.Surah
            },
            speed = stringResource(speed),
            loading = playback.loading,
            problem = playback.problem(),
        ),
        actions = PlayerBarActions(
            onPlayPause = { control(PlayerControl.PlayPause) },
            onPrevious = { control(PlayerControl.Previous) },
            onNext = { control(PlayerControl.Next) },
            onRepeat = { control(PlayerControl.Repeat) },
            onSpeed = { control(PlayerControl.Speed) },
            onClose = { control(PlayerControl.Stop) },
            onReciter = { onIntent(MushafIntent.AskReciter) },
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
            close = stringResource(Res.string.reader_close_player),
            reciter = stringResource(Res.string.reader_change_reciter),
            loading = stringResource(Res.string.reader_loading),
        ),
        reducedMotion = reducedMotion,
    )
}

private const val SPEED_FAST = 1.25f
private const val SPEED_FASTER = 1.5f
private const val SPEED_SLOW = 0.75f

/**
 * The ayah bar beside the selection (design v10 Q3): استمع (from the ayah onwards, or exactly the selected ayahs),
 * انسخ, شارك, علامة, which is «محفوظة» with its mark filled once every selected ayah has its bookmark (Q3c), and
 * «المزيد», which is there while the selection has a place for a note: its ayahs are of one surah (Q3b). Above the
 * selection, or below it near the page's top; never over the line of confirmation.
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
                text?.let { copied ->
                    AyahBarAction(AppIcon.Copy, stringResource(Res.string.reader_copy)) {
                        onIntent(MushafIntent.Copy(copied))
                    }
                },
                text?.let { shared ->
                    AyahBarAction(AppIcon.Share, stringResource(Res.string.reader_share)) {
                        onIntent(
                            if (state.canBeClip) MushafIntent.AskShare(open = true) else MushafIntent.Share(shared),
                        )
                    }
                },
                AyahBarAction(
                    if (state.saved) AppIcon.Saved else AppIcon.Save,
                    stringResource(if (state.saved) Res.string.reader_saved else Res.string.reader_bookmark),
                ) { onIntent(MushafIntent.ToggleSave) },
                // What «المزيد» holds is a note, which is written on ayahs of one surah: with none to hold, a
                // control that opens nothing is not drawn.
                state.note?.let {
                    AyahBarAction(AppIcon.More, stringResource(Res.string.reader_more)) {
                        onIntent(MushafIntent.More(open = true))
                    }
                },
            ),
        )
    }
}

/** A page that could not be opened says so on the paper, in the look of the page's side, so its words are read. */
@Composable
private fun Failed(page: Int, onIntent: (MushafIntent) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OnPaper {
            EmptyState(
                title = stringResource(Res.string.reader_error),
                body = null,
                action = stringResource(Res.string.reader_retry),
                onAction = { onIntent(MushafIntent.Retry(page)) },
            )
        }
    }
}
