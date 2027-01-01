package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.ShapeCard
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.WrittenShape
import app.albayt.core.ui.Plural
import app.albayt.core.ui.placesCounted
import app.albayt.core.ui.pluralString
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_part_beside
import app.albayt.feature.study.resources.study_part_language
import app.albayt.feature.study.resources.study_part_places
import app.albayt.feature.study.resources.study_part_shapes
import app.albayt.feature.study.resources.study_shapes_few
import app.albayt.feature.study.resources.study_shapes_four
import app.albayt.feature.study.resources.study_shapes_many
import app.albayt.feature.study.resources.study_shapes_one
import app.albayt.feature.study.resources.study_shapes_other
import app.albayt.feature.study.resources.study_shapes_said
import app.albayt.feature.study.resources.study_shapes_three
import app.albayt.feature.study.resources.study_shapes_two
import app.albayt.feature.study.resources.study_shapes_zero
import org.jetbrains.compose.resources.stringResource

/** «المواضع ، الرسم ، الجوار ، اللغة»: the parts of a word's page. */
@Composable
internal fun PartsOfAWord(part: WordPart, onIntent: (WordStudyIntent) -> Unit) = SegmentedControl(
    options = listOf(
        stringResource(Res.string.study_part_places),
        stringResource(Res.string.study_part_shapes),
        stringResource(Res.string.study_part_beside),
        stringResource(Res.string.study_part_language),
    ),
    selected = part.ordinal,
    onSelect = { onIntent(WordStudyIntent.Show(WordPart.entries[it])) },
    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s8),
)

/**
 * «الرسم» (design v10 C2): how the Mushaf writes a form. One line says in how many ways; then a card for each way of
 * writing the word's own letters, with a chip for every whole written word of it, which opens its places.
 *
 * The page shows and counts. It never says why the Mushaf writes a word so.
 */
@Composable
internal fun Shapes(
    shapes: List<WrittenShape>,
    format: AppFormatter,
    onIntent: (WordStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
) = LazyColumn(
    modifier.fillMaxWidth(),
    contentPadding = PaddingValues(bottom = Space.s16),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    item(key = "said") {
        BasicText(
            stringResource(Res.string.study_shapes_said, ways(shapes.size, format)),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(horizontal = Space.s20),
        )
    }
    items(shapes, key = { it.letters }) { shape ->
        ShapeCard(
            letters = shape.letters,
            count = placesCounted(shape.places, format),
            wholes = shape.wholes.map { whole ->
                TextLink("${whole.word.letters} ${format.digits(whole.places)}") {
                    onIntent(WordStudyIntent.OpenWord(whole.word))
                }
            },
        )
    }
}

/** «صورة واحدة»، «صورتين»، «ثلاث صور»، «أربع صور», as the board writes them, and the digits after that. */
@Composable
private fun ways(count: Int, format: AppFormatter): String = when (count) {
    THREE -> stringResource(Res.string.study_shapes_three)
    FOUR -> stringResource(Res.string.study_shapes_four)
    else -> pluralString(Ways, count, format.digits(count))
}

private val Ways = Plural(
    Res.string.study_shapes_zero,
    Res.string.study_shapes_one,
    Res.string.study_shapes_two,
    Res.string.study_shapes_few,
    Res.string.study_shapes_many,
    Res.string.study_shapes_other,
)

private const val THREE = 3
private const val FOUR = 4
