package app.albayt.feature.quran

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.IndexPage
import app.albayt.core.designsystem.component.IndexRow
import app.albayt.core.designsystem.component.IndexRowBlocks
import app.albayt.core.designsystem.component.IndexTabs
import app.albayt.core.designsystem.component.JuzBand
import app.albayt.core.designsystem.component.JuzBandBlocks
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.QuarterRow
import app.albayt.core.designsystem.component.SearchEntry
import app.albayt.core.designsystem.component.SurahCalligraphy
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.rememberSurahNameFontFamily
import app.albayt.core.domain.IndexPart
import app.albayt.core.domain.IndexQuarter
import app.albayt.core.domain.JuzListEntry
import app.albayt.core.domain.SurahListEntry
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.Surah
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.quran.resources.Res
import app.albayt.feature.quran.resources.downloads_title
import app.albayt.feature.quran.resources.quran_ayahs_few
import app.albayt.feature.quran.resources.quran_ayahs_many
import app.albayt.feature.quran.resources.quran_ayahs_one
import app.albayt.feature.quran.resources.quran_ayahs_other
import app.albayt.feature.quran.resources.quran_ayahs_two
import app.albayt.feature.quran.resources.quran_ayahs_zero
import app.albayt.feature.quran.resources.quran_back
import app.albayt.feature.quran.resources.quran_begins_at
import app.albayt.feature.quran.resources.quran_error
import app.albayt.feature.quran.resources.quran_hizb
import app.albayt.feature.quran.resources.quran_hizb_half
import app.albayt.feature.quran.resources.quran_hizb_quarter
import app.albayt.feature.quran.resources.quran_hizb_three_quarters
import app.albayt.feature.quran.resources.quran_index_retry
import app.albayt.feature.quran.resources.quran_juz
import app.albayt.feature.quran.resources.quran_menu
import app.albayt.feature.quran.resources.quran_menu_text_form
import app.albayt.feature.quran.resources.quran_page
import app.albayt.feature.quran.resources.quran_search_placeholder
import app.albayt.feature.quran.resources.quran_tab_juz
import app.albayt.feature.quran.resources.quran_tab_shelf
import app.albayt.feature.quran.resources.quran_tab_surahs
import app.albayt.feature.quran.resources.quran_title
import org.jetbrains.compose.resources.stringResource

/**
 * قُرآن's index, stateless (the board's Q1, Q1b and Q1c): the top bar with its ⋮ menu, the search way in, the tabs,
 * and the list of the chosen tab. A row opens the Mushaf at its first page. While the index loads, grey blocks stand
 * in the shape of the list once the wait has lasted (design answers §24).
 *
 * The third tab, «المرجعيات», shows [shelf], the list of the feature that owns the shelf ([IndexShelf]). It is asked
 * for only while that tab is the chosen one.
 */
@Composable
fun QuranIndexScreen(
    state: QuranIndexUiState,
    onIntent: (QuranIndexIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    shelf: @Composable () -> IndexShelf = NoShelf,
) {
    val blocks = rememberLoadingBlocksShown(state.index is ScreenState.Loading)
    QuranIndexContent(state, blocks, onIntent, modifier, reducedMotion, shelf)
}

/** The index with its loading [blocks] shown or not: the wait before them is [QuranIndexScreen]'s. */
@Composable
internal fun QuranIndexContent(
    state: QuranIndexUiState,
    blocks: Boolean,
    onIntent: (QuranIndexIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    shelf: @Composable () -> IndexShelf = NoShelf,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val names = rememberSurahNameFontFamily(state.surahNames)
    // Each tab's list keeps the place it was scrolled to.
    val lists = IndexTab.entries.map { tab -> key(tab) { rememberLazyListState() } }
    // «المرجعيات» is another feature's list: it is made, read and drawn only while its tab is the chosen one, so the
    // index opens as it did before it had this tab.
    val shelved = if (state.tab == IndexTab.Shelf) shelf() else null
    Box(modifier.fillMaxSize()) {
        IndexPage(
            head = { Head(onIntent) },
            field = {
                SearchEntry(stringResource(Res.string.quran_search_placeholder), {
                    onIntent(QuranIndexIntent.OpenSearch)
                })
            },
            tabs = { Tabs(state.tab, onIntent) },
            listState = lists[state.tab.ordinal],
        ) {
            if (shelved != null) shelved.rows(this) else rows(state, blocks, names, format, onIntent)
        }
        MenuSheet(
            visible = state.menu,
            items = listOf(
                MenuItem(AppIcon.Download, stringResource(Res.string.downloads_title)) {
                    onIntent(QuranIndexIntent.OpenDownloads)
                },
                // How surah names and verses in lists are drawn is قُرآن's own setting: its page opens from here too.
                MenuItem(AppIcon.MushafAndListening, stringResource(Res.string.quran_menu_text_form)) {
                    onIntent(QuranIndexIntent.OpenTextForm)
                },
            ),
            onDismiss = { onIntent(QuranIndexIntent.CloseMenu) },
            reducedMotion = reducedMotion,
        )
        // What the shelf opens (the sheet that asks a new collection's name) stands over all of the index.
        shelved?.over?.invoke()
    }
}

/** The head (the board's Q1): back to the main page, «قُرآن», and ⋮ for the menu. */
@Composable
private fun Head(onIntent: (QuranIndexIntent) -> Unit) {
    TopBar(
        title = stringResource(Res.string.quran_title),
        back = TopBarBack(stringResource(Res.string.quran_back)) { onIntent(QuranIndexIntent.Back) },
        actions = listOf(
            TopBarAction(
                icon = AppIcon.Menu,
                label = stringResource(Res.string.quran_menu),
                onClick = { onIntent(QuranIndexIntent.OpenMenu) },
            ),
        ),
    )
}

/** The tabs, in the order of [IndexTab]: «سورة», «الجزء», «المرجعيات». */
@Composable
private fun Tabs(tab: IndexTab, onIntent: (QuranIndexIntent) -> Unit) {
    IndexTabs(
        tabs = listOf(
            stringResource(Res.string.quran_tab_surahs),
            stringResource(Res.string.quran_tab_juz),
            stringResource(Res.string.quran_tab_shelf),
        ),
        selected = tab.ordinal,
        onSelect = { onIntent(QuranIndexIntent.SelectTab(IndexTab.entries[it])) },
    )
}

/** The tab's lines, each an item: only those on screen are built, so 114 surahs do not hold the first frame. */
private fun LazyListScope.rows(
    state: QuranIndexUiState,
    blocks: Boolean,
    names: FontFamily?,
    format: AppFormatter,
    onIntent: (QuranIndexIntent) -> Unit,
) {
    when (val index = state.index) {
        is ScreenState.Content -> when (state.tab) {
            IndexTab.Surahs -> items(index.data.surahList, key = { it.key }, contentType = { it.type }) { entry ->
                when (entry) {
                    is SurahListEntry.JuzStart -> JuzStartBand(entry.juz, format)
                    is SurahListEntry.Chapter -> SurahRow(entry.surah, names, format, onIntent)
                }
            }
            IndexTab.Juz -> items(index.data.juzList, key = { it.key }, contentType = { it.type }) { entry ->
                when (entry) {
                    is JuzListEntry.Band -> JuzStartBand(entry.juz, format, head = true)
                    is JuzListEntry.Quarter -> QuarterOfHizb(entry.quarter, format, onIntent)
                }
            }
            // The shelf's own rows stand in the list in place of these ([QuranIndexContent]).
            IndexTab.Shelf -> Unit
        }
        ScreenState.Loading -> if (blocks) {
            item(contentType = BAND) { JuzBandBlocks() }
            items(LOADING_ROWS, contentType = { ROW }) { IndexRowBlocks() }
        }
        // The index is read from the app's own data, so it has no empty or offline form: what cannot be read says so.
        is ScreenState.Error, is ScreenState.Offline, ScreenState.Empty -> item {
            EmptyState(
                title = stringResource(Res.string.quran_error),
                body = null,
                action = stringResource(Res.string.quran_index_retry),
                onAction = { onIntent(QuranIndexIntent.Retry) },
            )
        }
    }
}

private val SurahListEntry.key: String
    get() = when (this) {
        is SurahListEntry.JuzStart -> "j${juz.number}"
        is SurahListEntry.Chapter -> "s${surah.number}"
    }

/** Rows are reused for rows and bands for bands as the list scrolls. */
private val SurahListEntry.type: String
    get() = when (this) {
        is SurahListEntry.JuzStart -> BAND
        is SurahListEntry.Chapter -> ROW
    }

private val JuzListEntry.key: String
    get() = when (this) {
        is JuzListEntry.Band -> "j${juz.number}"
        is JuzListEntry.Quarter -> "q${quarter.hizb}.${quarter.part}"
    }

private val JuzListEntry.type: String
    get() = when (this) {
        is JuzListEntry.Band -> BAND
        is JuzListEntry.Quarter -> ROW
    }

@Composable
private fun JuzStartBand(juz: IndexPart, format: AppFormatter, head: Boolean = false) {
    JuzBand(
        title = stringResource(Res.string.quran_juz, format.digits(juz.number)),
        page = format.digits(juz.firstPage),
        pageSpoken = stringResource(Res.string.quran_page, format.digits(juz.firstPage)),
        head = head,
    )
}

/**
 * A quarter's row (Q1b). It says where the quarter begins by the surah's name and the ayah's number: the board's
 * opening words are not shown, since a verse is never cut.
 */
@Composable
private fun QuarterOfHizb(quarter: IndexQuarter, format: AppFormatter, onIntent: (QuranIndexIntent) -> Unit) {
    val hizb = format.digits(quarter.hizb)
    QuarterRow(
        part = quarter.part,
        hizb = hizb,
        partSpoken = stringResource(PartsOfHizb[quarter.part], hizb),
        title = stringResource(
            Res.string.quran_begins_at,
            format.surah(quarter.surahName),
            format.digits(quarter.ayah),
        ),
        page = format.digits(quarter.firstPage),
        pageSpoken = stringResource(Res.string.quran_page, format.digits(quarter.firstPage)),
        onClick = { onIntent(QuranIndexIntent.OpenPage(quarter.firstPage)) },
    )
}

/** What a screen reader hears for each pie: «الحزب ١٩»، «ربع الحزب ١٩»، «نصف الحزب ١٩»، «ثلاثة أرباع الحزب ١٩». */
private val PartsOfHizb = listOf(
    Res.string.quran_hizb,
    Res.string.quran_hizb_quarter,
    Res.string.quran_hizb_half,
    Res.string.quran_hizb_three_quarters,
)

@Composable
private fun SurahRow(surah: Surah, names: FontFamily?, format: AppFormatter, onIntent: (QuranIndexIntent) -> Unit) {
    IndexRow(
        number = format.digits(surah.number),
        title = format.surah(surah.name),
        details = pluralString(Ayahs, surah.ayahCount, format.digits(surah.ayahCount)),
        page = format.digits(surah.firstPage),
        pageSpoken = stringResource(Res.string.quran_page, format.digits(surah.firstPage)),
        onClick = { onIntent(QuranIndexIntent.OpenPage(surah.firstPage)) },
        calligraphy = names?.let { SurahCalligraphy(surah.number, it) },
    )
}

/** «آية واحدة»، «آيتان»، «٧ آيات»، «٢٨٦ آية». */
internal val Ayahs = Plural(
    Res.string.quran_ayahs_zero,
    Res.string.quran_ayahs_one,
    Res.string.quran_ayahs_two,
    Res.string.quran_ayahs_few,
    Res.string.quran_ayahs_many,
    Res.string.quran_ayahs_other,
)

private const val ROW = "row"
private const val BAND = "band"

/** Enough grey rows to fill a tall screen; only those on screen are built. */
private const val LOADING_ROWS = 16
