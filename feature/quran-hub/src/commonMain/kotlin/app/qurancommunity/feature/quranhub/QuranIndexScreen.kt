package app.qurancommunity.feature.quranhub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.qurancommunity.core.designsystem.component.Card
import app.qurancommunity.core.designsystem.component.CardRow
import app.qurancommunity.core.designsystem.component.EmptyState
import app.qurancommunity.core.designsystem.component.IconButton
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
import app.qurancommunity.feature.quranhub.resources.downloads_invite
import app.qurancommunity.feature.quranhub.resources.downloads_invite_close
import app.qurancommunity.feature.quranhub.resources.downloads_invite_details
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
import org.jetbrains.compose.resources.StringResource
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
    ) {
        item { Spaced { Title(onIntent) } }
        item {
            Spaced(Edges) {
                SearchEntry(stringResource(Res.string.quran_search_placeholder), {
                    onIntent(QuranIndexIntent.OpenSearch)
                })
            }
        }
        if (state.invite) item(key = "invitation") { Spaced(Edges.animateItem()) { Invitation(onIntent) } }
        item {
            Spaced(Edges) {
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
        rows(state, format, onIntent)
    }
}

private val Edges = Modifier.padding(horizontal = Layout.screenPadding)

/** An item above the list's rows, which sit together: the space under it is its own. */
@Composable
private fun Spaced(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.padding(bottom = Space.s16)) { content() }
}

/** «القرآن», with the way to «التنزيلات» that is always there. */
@Composable
private fun Title(onIntent: (QuranIndexIntent) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ScreenTitle(stringResource(Res.string.quran_title), Modifier.weight(1f))
        IconButton(
            AppIcon.Download,
            stringResource(Res.string.downloads_title),
            { onIntent(QuranIndexIntent.OpenDownloads) },
            Modifier.padding(end = Space.s8),
        )
    }
}

/** Says once that القرآن can be listened to offline: until something is downloaded, or the card is closed. */
@Composable
private fun Invitation(onIntent: (QuranIndexIntent) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        ListRow(
            stringResource(Res.string.downloads_invite),
            subtitle = stringResource(Res.string.downloads_invite_details),
            icon = AppIcon.Download,
            trailing = RowTrailing.Action(AppIcon.Close, stringResource(Res.string.downloads_invite_close)) {
                onIntent(QuranIndexIntent.CloseInvitation)
            },
            onClick = { onIntent(QuranIndexIntent.OpenDownloads) },
        )
    }
}

/** The tab's rows, each an item: all 114 surahs at once would hold the first frame for most of a second. */
private fun LazyListScope.rows(
    state: QuranIndexUiState,
    format: AppFormatter,
    onIntent: (QuranIndexIntent) -> Unit,
) {
    when (val index = state.index) {
        is ScreenState.Content -> when (state.tab) {
            IndexTab.Surahs -> itemsIndexed(index.data.surahs, key = { _, surah -> "s${surah.number}" }) { i, surah ->
                CardRow(first = i == 0, last = i == index.data.surahs.lastIndex, Edges) {
                    SurahRow(surah, format, onIntent)
                }
            }
            IndexTab.Juz -> parts(index.data.juz, "j", Res.string.quran_juz, format, onIntent)
            IndexTab.Hizbs -> parts(index.data.hizbs, "h", Res.string.quran_hizb, format, onIntent)
        }
        is ScreenState.Error, is ScreenState.Offline -> item {
            EmptyState(
                title = stringResource(Res.string.quran_error),
                body = null,
                action = stringResource(Res.string.quran_retry),
                onAction = { onIntent(QuranIndexIntent.Retry) },
            )
        }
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

private fun LazyListScope.parts(
    parts: List<IndexPart>,
    key: String,
    title: StringResource,
    format: AppFormatter,
    onIntent: (QuranIndexIntent) -> Unit,
) = itemsIndexed(parts, key = { _, part -> "$key${part.number}" }) { i, part ->
    CardRow(first = i == 0, last = i == parts.lastIndex, Edges) {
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
