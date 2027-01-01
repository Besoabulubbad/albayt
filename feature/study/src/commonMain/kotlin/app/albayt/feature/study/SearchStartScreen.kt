package app.albayt.feature.study

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.KeptSearchRow
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordTie
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.name
import app.albayt.core.ui.placesCounted
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.compare_line
import app.albayt.feature.study.resources.compare_title
import app.albayt.feature.study.resources.search_in_study
import app.albayt.feature.study.resources.search_kept
import app.albayt.feature.study.resources.search_kept_error
import app.albayt.feature.study.resources.search_start_phrase
import app.albayt.feature.study.resources.search_start_phrase_line
import app.albayt.feature.study.resources.search_start_places
import app.albayt.feature.study.resources.search_start_places_line
import app.albayt.feature.study.resources.search_start_together
import app.albayt.feature.study.resources.search_start_together_line
import app.albayt.feature.study.resources.search_start_what
import app.albayt.feature.study.resources.search_title
import app.albayt.feature.study.resources.study_back
import org.jetbrains.compose.resources.stringResource

/**
 * Where «بحث متقدم» starts, stateless (design v10 Q7a): what the person wants to gather, each row opening the
 * conditions already set for it, and under them the searches their studies keep, the last used first. Two kept
 * searches of one name also say their conditions.
 */
@Composable
fun SearchStartScreen(
    state: SearchStartUiState,
    onIntent: (SearchStartIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Column(modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(Res.string.search_title),
            back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(SearchStartIntent.Back) },
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Space.s8, bottom = Space.s16)) {
            item(key = "what") {
                SectionHeader(
                    stringResource(Res.string.search_start_what),
                    Modifier.padding(bottom = Space.s8),
                )
            }
            item(key = "starts") { Starts(onIntent) }
            kept(state, format, onIntent)
        }
    }
}

@Composable
private fun Starts(onIntent: (SearchStartIntent) -> Unit) = RowList {
    Start(
        stringResource(Res.string.search_start_places),
        stringResource(Res.string.search_start_places_line),
        AppIcon.Word,
    ) { onIntent(SearchStartIntent.Start(SearchStart.Places)) }
    Divider()
    Start(
        stringResource(Res.string.search_start_together),
        stringResource(Res.string.search_start_together_line),
        AppIcon.WordsTogether,
    ) { onIntent(SearchStartIntent.Start(SearchStart.Together)) }
    Divider()
    Start(
        stringResource(Res.string.search_start_phrase),
        stringResource(Res.string.search_start_phrase_line),
        AppIcon.Phrase,
    ) { onIntent(SearchStartIntent.Start(SearchStart.Phrase)) }
    Divider()
    Start(
        stringResource(Res.string.compare_title),
        stringResource(Res.string.compare_line),
        AppIcon.Compare,
    ) { onIntent(SearchStartIntent.Compare) }
}

@Composable
private fun Start(title: String, line: String, icon: AppIcon, onClick: () -> Unit) =
    ListRow(title, subtitle = line, icon = icon, trailing = RowTrailing.Chevron, onClick = onClick)

/** «بحوث محفوظة»; nothing while they are read and when there are none, and one line when they cannot be read. */
private fun LazyListScope.kept(
    state: SearchStartUiState,
    format: AppFormatter,
    onIntent: (SearchStartIntent) -> Unit,
) {
    val kept = state.kept
    if (kept is ScreenState.Loading || kept is ScreenState.Empty) return
    item(key = "kept") {
        SectionHeader(
            stringResource(Res.string.search_kept),
            Modifier.padding(top = Space.s16, bottom = Space.s8),
        )
    }
    if (kept is ScreenState.Content) {
        val rows = kept.data
        itemsIndexed(rows, { _, row -> "kept:" + row.search.code }) { index, row ->
            RowListPart(first = index == 0, last = index == rows.lastIndex) {
                val name = row.search.name()
                val twin = rows.any { it !== row && it.search.words() == row.search.words() }
                ListRow(
                    title = name,
                    subtitle = format.parts(
                        listOf(found(row, format), stringResource(Res.string.search_in_study, row.studyName)),
                    ),
                    note = if (twin) row.search.inWords(state.surahNames, format) else null,
                    icon = AppIcon.SearchOptions,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(SearchStartIntent.Run(row)) },
                )
            }
        }
    } else {
        item(key = "trouble") {
            Trouble(
                stringResource(Res.string.search_kept_error),
                kept,
                problem = null,
                onRetry = { onIntent(SearchStartIntent.Retry) },
                onBack = { onIntent(SearchStartIntent.Back) },
            )
        }
    }
}

/** The words of a search and how they stand, which are all its short name says. */
private fun StudySearch.words() = listOf(first.text) + added.map { it.word.text to it.tie }

/** «٢٦ آية» for words that are in an ayah together; «٥ مواضع» for a word, a phrase, and words one after another. */
@Composable
private fun found(row: KeptSearchRow, format: AppFormatter): String =
    if (row.search.added.any { it.tie != WordTie.RightAfter }) {
        ayahsCounted(row.ayahs, format)
    } else {
        placesCounted(row.places, format)
    }
