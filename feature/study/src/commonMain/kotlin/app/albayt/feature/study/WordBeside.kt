package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.Neighbours
import app.albayt.core.model.WordSide
import app.albayt.core.ui.name
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.beside_after
import app.albayt.feature.study.resources.beside_all
import app.albayt.feature.study.resources.beside_before
import app.albayt.feature.study.resources.beside_first
import app.albayt.feature.study.resources.beside_last
import app.albayt.feature.study.resources.beside_said
import app.albayt.feature.study.resources.beside_with
import org.jetbrains.compose.resources.stringResource

/**
 * «الجوار» (design v10 C3): what stands beside a form in the Quran, in three lists of three rows, the most
 * frequent first: right before it, right after it, and with it in the ayah. A row opens the places where the two
 * stand so; «الكل» opens the whole list, where there is more than is shown.
 *
 * The page counts. It never says what a word means by what stands beside it.
 */
@Composable
internal fun Beside(
    neighbours: Neighbours,
    format: AppFormatter,
    onIntent: (WordStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lists = WordSide.entries.map { it to neighbours.of(it) }.filter { (_, rows) -> rows.isNotEmpty() }
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        items(lists, key = { (side, _) -> side.name }) { (side, rows) ->
            val more = rows.size > ROWS
            Column {
                SectionHeader(
                    side.label(),
                    Modifier.padding(bottom = Space.s6),
                    link = if (more) stringResource(Res.string.beside_all) else null,
                    onLink = { onIntent(WordStudyIntent.OpenSide(side)) },
                )
                RowList {
                    rows.take(ROWS).forEachIndexed { i, row ->
                        if (i > 0) Divider()
                        NeighbourRow(row, format) { onIntent(WordStudyIntent.OpenWord(row.word)) }
                    }
                }
            }
        }
        if (lists.any { (_, rows) -> rows.size > ROWS }) {
            item(key = "said") {
                BasicText(
                    stringResource(Res.string.beside_said),
                    style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier.padding(horizontal = Space.s20),
                )
            }
        }
    }
}

/** «أَقَامَ ٣٩»، «أول الآية ٤». */
@Composable
internal fun NeighbourRow(row: NeighbourCount, format: AppFormatter, onClick: () -> Unit) = ListRow(
    title = row.word.by.name() ?: stringResource(
        if (row.word.side == WordSide.Before) Res.string.beside_first else Res.string.beside_last,
    ),
    trailing = RowTrailing.Counted(format.digits(row.count)),
    strongTitle = true,
    onClick = onClick,
)

/** «قبلها مباشرة»، «بعدها مباشرة»، «معها في الآية». */
@Composable
internal fun WordSide.label(): String = stringResource(
    when (this) {
        WordSide.Before -> Res.string.beside_before
        WordSide.After -> Res.string.beside_after
        WordSide.With -> Res.string.beside_with
    },
)

private const val ROWS = 3
