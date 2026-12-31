package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.OnPaper
import app.albayt.core.designsystem.component.AwaitedPage
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.AyahBarPopup
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.PageCaption
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.designsystem.component.turnTo
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.MushafPage
import app.albayt.core.ui.MushafPageHead
import app.albayt.core.ui.MushafPageLines
import app.albayt.core.ui.MushafPageNumber
import app.albayt.core.ui.PageFonts
import app.albayt.core.ui.PageLights
import app.albayt.core.ui.PageTouch
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.mushafTurnsAgainstTheWords
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.recite_here
import app.albayt.feature.live.resources.recite_page_error
import app.albayt.feature.live.resources.recite_retry
import app.albayt.feature.live.resources.recite_show
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/**
 * The Mushaf under a live, as its reciter reads from it (design v10 S3, S3b, S4): the printed page whole, swiped
 * right to left as in a Mushaf, each under its own line («سورة البقرة» and «الجزء ٢ ، الحزب ٣»), with the live's one
 * line of words ([caption]) and the page bar under it.
 *
 * - **The page is laid out by its width alone** and stands at the top of its room ([ScrolledPage.upright]): nothing
 *   that comes and goes under it, a line that he is not heard, its button, the foot of a break, makes its letters
 *   smaller, draws its words apart or moves them. Its width is the reader's, so its letters are the reader's. What
 *   its room does not hold is scrolled to.
 * - The recited ayah stands on its tinted band; in a break the ayah the listeners are shown stands in an outline.
 * - A page that a question opened ([LiveMushaf.aside]) opens at its ayah. No other shown ayah moves the page: he
 *   chose it where he was looking.
 * - A press on an ayah is where he is, or in a break what the listeners are shown. A finger held on one while he
 *   recites has its two acts beside it (S3b): «اعرضها» and «أنا هنا». The bar shows only once a turn is over and never
 *   under a sheet.
 *
 * The page is the one every screen draws ([MushafPageLines]). What the reader adds around it (its bars that hide, the
 * ayah's other acts, the player) is not a live's.
 */
@Composable
internal fun ReciteMushaf(
    mushaf: LiveMushaf,
    lit: LitAyah,
    caption: String,
    barHidden: Boolean,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val opening = mushaf.aside?.page ?: mushaf.opening
    if (opening == null) {
        Box(modifier.fillMaxSize().background(AppTheme.page.paper))
        return
    }
    val pager = rememberPagerState(initialPage = opening - 1) { MushafPage.COUNT }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { index ->
            onIntent(ReciteIntent.Shown(index + 1))
        }
    }
    val still = LocalReducedMotion.current
    LaunchedEffect(mushaf.turnTo) {
        val page = mushaf.turnTo ?: return@LaunchedEffect
        if (pager.settledPage != page - 1) pager.turnTo(page - 1, still)
        onIntent(ReciteIntent.Turned)
    }
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var area by remember { mutableStateOf(Rect.Zero) }
    val settled by remember { derivedStateOf { pager.currentPage == pager.settledPage } }
    HorizontalPager(
        state = pager,
        modifier = modifier.fillMaxSize().background(AppTheme.page.paper)
            .onGloballyPositioned { area = it.boundsInRoot() },
        reverseLayout = mushafTurnsAgainstTheWords(),
        beyondViewportPageCount = 1,
    ) { index ->
        val number = index + 1
        DisposableEffect(number) { onDispose { bounds.remove(number) } }
        Page(number, mushaf, lit, caption, format, onIntent) { at ->
            if (at == null) bounds.remove(number) else bounds[number] = at
        }
    }
    bounds[pager.currentPage + 1]?.takeIf { mushaf.pressed != null && settled && !barHidden && it.overlaps(area) }
        ?.let { OnPaper { PressedBar(it.intersect(area), area, onIntent) } }
}

/** S3b: the two acts of the pressed ayah, beside it. */
@Composable
private fun PressedBar(anchor: Rect, page: Rect, onIntent: (ReciteIntent) -> Unit) =
    AyahBarPopup(anchor = anchor, page = page, onDismiss = { onIntent(ReciteIntent.LetGo) }) {
        AyahBar(
            play = null,
            actions = listOf(
                AyahBarAction(AppIcon.Watch, stringResource(Res.string.recite_show)) { onIntent(ReciteIntent.ShowIt) },
                AyahBarAction(AppIcon.Here, stringResource(Res.string.recite_here)) { onIntent(ReciteIntent.HereIAm) },
            ),
        )
    }

/** Page [number] between its own line and what stands under it, in its own font, or why it is not there. */
@Composable
private fun Page(
    number: Int,
    mushaf: LiveMushaf,
    lit: LitAyah,
    caption: String,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    onBounds: (Rect?) -> Unit,
) {
    val state = mushaf.pages[number]
    val page = (state as? ScreenState.Content)?.data
    val scrolled = ScrolledPage(
        top = Space.s6,
        head = { MushafPageHead(page) },
        upright = true,
        toShown = lit.shown != null && lit.shown == mushaf.aside?.ayah,
    ) {
        PageCaption(caption, Modifier.padding(top = Space.s6))
        MushafPageNumber(number)
    }
    Box(Modifier.fillMaxSize().padding(horizontal = MARGIN)) {
        when {
            page != null -> MushafPageLines(
                page = page,
                fonts = PageFonts(
                    own = mushaf.fonts[number],
                    basmala = mushaf.fonts[ReciteViewModel.BASMALA_PAGE],
                    names = mushaf.surahNames,
                ),
                lights = PageLights(lit.recited, lit.shown, selected = { it == mushaf.pressed }, nudged = lit.nudged),
                touch = PageTouch(
                    onTap = { line, word -> onIntent(ReciteIntent.TapWord(number, line, word)) },
                    onLongPress = { line, word -> onIntent(ReciteIntent.HoldWord(number, line, word)) },
                    onSelectionBounds = onBounds,
                ),
                format = format,
                scrolled = scrolled,
            )
            state is ScreenState.Error || state is ScreenState.Offline -> OnPaper {
                EmptyState(
                    title = stringResource(Res.string.recite_page_error),
                    body = null,
                    action = stringResource(Res.string.recite_retry),
                    onAction = { onIntent(ReciteIntent.RetryPage(number)) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            else -> AwaitedPage(scrolled, framed = number <= MushafPage.FRAMED)
        }
    }
}

/** The reader's own margin («ضيقة», what it starts with): the page is as wide here as it is there. */
private val MARGIN = Space.s8
