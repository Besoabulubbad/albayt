package app.qurancommunity.feature.quranhub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.qurancommunity.core.designsystem.component.Card
import app.qurancommunity.core.designsystem.component.Divider
import app.qurancommunity.core.designsystem.component.EmptyState
import app.qurancommunity.core.designsystem.component.IndexRow
import app.qurancommunity.core.designsystem.component.ListRow
import app.qurancommunity.core.designsystem.component.RowTrailing
import app.qurancommunity.core.designsystem.component.ScreenTitle
import app.qurancommunity.core.designsystem.component.SearchEntry
import app.qurancommunity.core.designsystem.component.SegmentedControl
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Space
import app.qurancommunity.core.domain.IndexPart
import app.qurancommunity.core.localization.AppFormatter
import app.qurancommunity.core.localization.LocalAppLanguage
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.navigation.LocalScrollToTop
import app.qurancommunity.core.ui.Plural
import app.qurancommunity.core.ui.ScreenState
import app.qurancommunity.core.ui.pluralString
import app.qurancommunity.feature.quranhub.resources.Res
import app.qurancommunity.feature.quranhub.resources.downloads_entry
import app.qurancommunity.feature.quranhub.resources.downloads_title
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_few
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_many
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_one
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_other
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_two
import app.qurancommunity.feature.quranhub.resources.quran_ayahs_zero
import app.qurancommunity.feature.quranhub.resources.quran_error
import app.qurancommunity.feature.quranhub.resources.quran_hizb
import app.qurancommunity.feature.quranhub.resources.quran_juz
import app.qurancommunity.feature.quranhub.resources.quran_meccan
import app.qurancommunity.feature.quranhub.resources.quran_medinan
import app.qurancommunity.feature.quranhub.resources.quran_page
import app.qurancommunity.feature.quranhub.resources.quran_retry
import app.qurancommunity.feature.quranhub.resources.quran_search_placeholder
import app.qurancommunity.feature.quranhub.resources.quran_starts_at
import app.qurancommunity.feature.quranhub.resources.quran_tab_hizbs
import app.qurancommunity.feature.quranhub.resources.quran_tab_juz
import app.qurancommunity.feature.quranhub.resources.quran_tab_surahs
import app.qurancommunity.feature.quranhub.resources.quran_title
import org.jetbrains.compose.resources.stringResource

/**
 * القرآن's index, stateless (design v8 C1): the title, the search way in, السور / الأجزاء / الأحزاب, and the rows.
 * Each row opens the Mushaf at its first page. Play joins the rows with the audio player (Phase 8).
 */
@Composable
fun QuranIndexScreen(state: QuranIndexUiState, onIntent: (QuranIndexIntent) -> Unit, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val list = rememberLazyListState()
    val scrollToTop = LocalScrollToTop.current
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) list.animateScrollToItem(0) }
    LazyColumn(
        state = list,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s16),
    ) {
        item { ScreenTitle(stringResource(Res.string.quran_title)) }
        item {
            Padded {
                SearchEntry(stringResource(Res.string.quran_search_placeholder), {
                    onIntent(QuranIndexIntent.OpenSearch)
                })
            }
        }
        item {
            Padded {
                Card(Modifier.fillMaxWidth()) {
                    ListRow(
                        stringResource(Res.string.downloads_title),
                        subtitle = stringResource(Res.string.downloads_entry),
                        icon = AppIcon.Download,
                        trailing = RowTrailing.Chevron,
                        onClick = { onIntent(QuranIndexIntent.OpenDownloads) },
                    )
                }
            }
        }
        item {
            Padded {
                SegmentedControl(
                    options = listOf(
                        stringResource(Res.string.quran_tab_surahs),
                        stringResource(Res.string.quran_tab_juz),
                        stringResource(Res.string.quran_tab_hizbs),
                    ),
                    selected = state.tab.ordinal,
                    onSelect = { onIntent(QuranIndexIntent.SelectTab(IndexTab.entries[it])) },
                )
            }
        }
        item { Padded { Rows(state, format, onIntent) } }
    }
}

@Composable
private fun Padded(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = Layout.screenPadding)) { content() }
}

@Composable
private fun Rows(state: QuranIndexUiState, format: AppFormatter, onIntent: (QuranIndexIntent) -> Unit) {
    when (val index = state.index) {
        is ScreenState.Content -> Card(Modifier.fillMaxWidth()) {
            when (state.tab) {
                IndexTab.Surahs -> index.data.surahs.forEachIndexed { i, surah ->
                    if (i > 0) Divider()
                    SurahRow(surah, format, onIntent)
                }
                IndexTab.Juz -> PartRows(index.data.juz, Res.string.quran_juz, format, onIntent)
                IndexTab.Hizbs -> PartRows(index.data.hizbs, Res.string.quran_hizb, format, onIntent)
            }
        }
        is ScreenState.Error, is ScreenState.Offline -> EmptyState(
            title = stringResource(Res.string.quran_error),
            body = null,
            action = stringResource(Res.string.quran_retry),
            onAction = { onIntent(QuranIndexIntent.Retry) },
        )
        ScreenState.Loading, ScreenState.Empty -> Unit
    }
}

@Composable
private fun SurahRow(surah: Surah, format: AppFormatter, onIntent: (QuranIndexIntent) -> Unit) {
    val place = stringResource(
        if (surah.place == RevelationPlace.Meccan) Res.string.quran_meccan else Res.string.quran_medinan,
    )
    IndexRow(
        number = format.digits(surah.number),
        title = surah.name,
        details = format.parts(
            place,
            pluralString(Ayahs, surah.ayahCount, format.digits(surah.ayahCount)),
            stringResource(Res.string.quran_page, format.digits(surah.firstPage)),
        ),
        onClick = { onIntent(QuranIndexIntent.OpenPage(surah.firstPage)) },
    )
}

@Composable
private fun PartRows(
    parts: List<IndexPart>,
    title: org.jetbrains.compose.resources.StringResource,
    format: AppFormatter,
    onIntent: (QuranIndexIntent) -> Unit,
) {
    parts.forEachIndexed { i, part ->
        if (i > 0) Divider()
        IndexRow(
            number = format.digits(part.number),
            title = stringResource(title, format.digits(part.number)),
            details = format.parts(
                stringResource(Res.string.quran_starts_at, format.reference(part.surahName, part.ayah)),
                stringResource(Res.string.quran_page, format.digits(part.firstPage)),
            ),
            onClick = { onIntent(QuranIndexIntent.OpenPage(part.firstPage)) },
        )
    }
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
