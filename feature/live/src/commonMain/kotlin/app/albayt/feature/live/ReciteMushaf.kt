package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.OnPaper
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.AyahBarPopup
import app.albayt.core.designsystem.component.BandMark
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.PageCaption
import app.albayt.core.designsystem.component.PageHeadLine
import app.albayt.core.designsystem.component.PrintedAyah
import app.albayt.core.designsystem.component.PrintedLine
import app.albayt.core.designsystem.component.PrintedPage
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.designsystem.component.turnTo
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.printed
import app.albayt.core.designsystem.printedLineWidth
import app.albayt.core.designsystem.rememberMushafFontFamily
import app.albayt.core.designsystem.rememberSurahNameFontFamily
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.ReaderPage
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.recite_ayah_said
import app.albayt.feature.live.resources.recite_band_ayahs
import app.albayt.feature.live.resources.recite_band_order
import app.albayt.feature.live.resources.recite_here
import app.albayt.feature.live.resources.recite_hizb
import app.albayt.feature.live.resources.recite_juz
import app.albayt.feature.live.resources.recite_order
import app.albayt.feature.live.resources.recite_page
import app.albayt.feature.live.resources.recite_page_error
import app.albayt.feature.live.resources.recite_page_of
import app.albayt.feature.live.resources.recite_retry
import app.albayt.feature.live.resources.recite_show
import app.albayt.feature.live.resources.recite_surah
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/** What stands lit on the Mushaf page of a live: the recited ayah, or in a break the one the listeners are shown. */
@Stable
internal data class LitAyah(val recited: AyahKey?, val shown: AyahKey?)

/**
 * The Mushaf under a live, as its reciter reads from it (design v10 S3, S3b, S4): the printed page whole, swiped
 * right to left as in a Mushaf, each under its own line («سورة البقرة» and «الجزء ٢ ، الحزب ٣»), with the live's one
 * line of words ([caption]) and the page bar under it.
 *
 * - The recited ayah stands on its tinted band; in a break the ayah the listeners are shown stands in an outline.
 * - A pressed ayah has its two acts beside it (S3b): «اعرضها» and «أنا هنا». The bar shows only once a turn is over
 *   and never under a sheet.
 * - Where the room is too low for the page (a phone on its side, the largest text on a small phone), the page fills
 *   the width and is scrolled, as the reader's is, instead of shrinking to letters nobody can recite from.
 *
 * The page is the design system's own ([PrintedPage]), so it is drawn as the reader draws it. What the reader adds
 * around it (its bars that hide, the ayah's other acts, the player) is not a live's.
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
    BoxWithConstraints(modifier.fillMaxSize().background(AppTheme.page.paper)) {
        val opening = mushaf.opening ?: return@BoxWithConstraints
        // What stands around the page's lines grows with the text; the lines themselves never do.
        val around = with(LocalDensity.current) { AppTheme.text.caption.fontSize.toDp() } * AROUND + Space.s32
        val scrolls = maxHeight - around < maxWidth * LOWEST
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
        val foot = @Composable { page: Int ->
            PageCaption(caption)
            PageBar(
                page = stringResource(Res.string.recite_page, format.digits(page)),
                of = stringResource(Res.string.recite_page_of, format.digits(MushafPage.COUNT)),
            )
        }
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).onGloballyPositioned { area = it.boundsInRoot() },
                beyondViewportPageCount = 1,
            ) { index ->
                val number = index + 1
                DisposableEffect(number) { onDispose { bounds.remove(number) } }
                val under: (@Composable () -> Unit)? = if (scrolls) ({ foot(number) }) else null
                Page(number, mushaf, lit, format, onIntent, foot = under) { at ->
                    if (at == null) bounds.remove(number) else bounds[number] = at
                }
            }
            if (!scrolls) foot(pager.currentPage + 1)
        }
        bounds[pager.currentPage + 1]?.takeIf { mushaf.pressed != null && settled && !barHidden && it.overlaps(area) }
            ?.let { OnPaper { PressedBar(it.intersect(area), area, onIntent) } }
    }
}

/** The page's own line over it, and under it the caption and the page bar: three lines, in heights of their letters. */
private const val AROUND = 5

/**
 * How tall the room of the page's fifteen lines must be for its width: under it the letters would be less than about
 * three quarters of the size that the width gives them.
 */
private const val LOWEST = 0.95f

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

/** Page [number] under its own line, in its own font, or why it is not there. With a [foot] it is scrolled. */
@Composable
private fun Page(
    number: Int,
    mushaf: LiveMushaf,
    lit: LitAyah,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    foot: (@Composable () -> Unit)?,
    onBounds: (Rect?) -> Unit,
) {
    val state = mushaf.pages[number]
    val loaded = (state as? ScreenState.Content)?.data
    val head = @Composable { Head(loaded, format) }
    Column(Modifier.fillMaxSize()) {
        // The line keeps its room while the page is on its way, so the page's lines do not move when it comes.
        if (foot == null) Box(Modifier.padding(top = Space.s6)) { head() }
        Box(
            Modifier.fillMaxSize().padding(horizontal = Space.screenGutter)
                .then(if (foot == null) Modifier.padding(bottom = Space.s6) else Modifier),
        ) {
            when {
                loaded != null -> {
                    val font = mushaf.fonts[number] ?: PageFont.Fallback
                    val basmala = mushaf.fonts[ReciteViewModel.BASMALA_PAGE] ?: PageFont.Fallback
                    PrintedPage(
                        lines = lines(loaded, lit, mushaf.pressed, font, basmala, format),
                        framed = number <= MushafPage.FRAMED,
                        scrolled = foot?.let { ScrolledPage(top = Space.s2, head = head, foot = it) },
                        pageFont = rememberMushafFontFamily(font),
                        printedLineWidth = font.printedLineWidth(),
                        surahNames = rememberSurahNameFontFamily(mushaf.surahNames),
                        basmalaFont = (basmala as? PageFont.Exact)?.let { rememberMushafFontFamily(it) },
                        onWordTap = { line, word -> onIntent(ReciteIntent.TapWord(number, line, word)) },
                        onSelectionBounds = onBounds,
                    )
                }
                state is ScreenState.Error || state is ScreenState.Offline -> OnPaper {
                    EmptyState(
                        title = stringResource(Res.string.recite_page_error),
                        body = null,
                        action = stringResource(Res.string.recite_retry),
                        onAction = { onIntent(ReciteIntent.RetryPage(number)) },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

/** «سورة البقرة» for the surah open at the page's top, and «الجزء ٢ ، الحزب ٣». */
@Composable
private fun Head(page: ReaderPage?, format: AppFormatter) = PageHeadLine(
    surah = page?.let { stringResource(Res.string.recite_surah, it.surah.name) }.orEmpty(),
    place = page?.let {
        format.parts(
            stringResource(Res.string.recite_juz, format.digits(it.juz)),
            stringResource(Res.string.recite_hizb, format.digits(it.hizb)),
        )
    }.orEmpty(),
)

/**
 * The page's lines for the printed page, as the reader gives them: the surah bands, the basmala, and the words, each
 * with its ayah, which a screen reader is given by name and then in the words' own letters.
 */
@Composable
private fun lines(
    page: ReaderPage,
    lit: LitAyah,
    pressed: AyahKey?,
    font: PageFont,
    basmala: PageFont,
    format: AppFormatter,
): List<PrintedLine> {
    val ayahs = remember(page) {
        page.page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }.map { it.ayah }.distinct()
    }.associateWith { key ->
        val surah = page.bands[key.surah] ?: page.surah
        PrintedAyah(key, stringResource(Res.string.recite_ayah_said, surah.name, format.digits(key.ayah)))
    }
    return page.page.lines.map { line ->
        when (line) {
            is MushafLine.SurahTitle -> {
                val surah = page.bands.getValue(line.surah)
                PrintedLine.Band(
                    surah = surah.number,
                    name = stringResource(Res.string.recite_surah, surah.name),
                    details = format.parts(
                        pluralString(AYAHS, surah.ayahCount, format.digits(surah.ayahCount)),
                        stringResource(Res.string.recite_order, format.digits(surah.number)),
                    ),
                    start = BandMark(stringResource(Res.string.recite_band_order), format.digits(surah.number)),
                    end = BandMark(stringResource(Res.string.recite_band_ayahs), format.digits(surah.ayahCount)),
                )
            }
            is MushafLine.Basmala -> PrintedLine.Basmala(page.basmala.map { it.printed(basmala) })
            is MushafLine.Words -> PrintedLine.Words(
                words = line.words.map { it.printed(font, ayahs.getValue(it.ayah)) },
                centered = line.centered,
                highlighted = line.of(lit.recited),
                selected = line.of(pressed),
                shown = line.of(lit.shown),
            )
        }
    }
}

/** Which of a line's words are [ayah]'s. */
private fun MushafLine.Words.of(ayah: AyahKey?): Set<Int> =
    if (ayah == null) emptySet() else words.indices.filterTo(HashSet()) { words[it].ayah == ayah }
