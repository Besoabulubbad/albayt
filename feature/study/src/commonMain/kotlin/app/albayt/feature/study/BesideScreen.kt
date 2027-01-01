package app.albayt.feature.study

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.ScreenState
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_back
import app.albayt.feature.study.resources.study_word_error
import org.jetbrains.compose.resources.stringResource

/**
 * «الكل» of one list of «الجوار», stateless (design v10 C3): «قبلها مباشرة» over the word it is of, and every word that
 * stands so, each with its count and a press away from its places.
 */
@Composable
fun BesideScreen(state: BesideUiState, onIntent: (BesideIntent) -> Unit, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val blocks = rememberLoadingBlocksShown(state.rows is ScreenState.Loading)
    Column(modifier.fillMaxSize()) {
        TopBar(
            title = state.side.label(),
            subtitle = state.form?.name,
            back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(BesideIntent.Back) },
        )
        when (val rows = state.rows) {
            is ScreenState.Content -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = Space.s8, bottom = Space.s16),
            ) {
                itemsIndexed(rows.data, { _, row -> row.word.code }) { index, row ->
                    RowListPart(first = index == 0, last = index == rows.data.lastIndex) {
                        NeighbourRow(row, format) { onIntent(BesideIntent.Open(row.word)) }
                    }
                }
            }
            ScreenState.Loading -> if (blocks) VerseRowBlocks()
            else -> Trouble(
                stringResource(Res.string.study_word_error),
                rows,
                state.problem,
                onRetry = { onIntent(BesideIntent.Retry) },
                onBack = { onIntent(BesideIntent.Back) },
            )
        }
    }
}
