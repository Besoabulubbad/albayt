package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.person.PictureSet
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import org.jetbrains.compose.resources.stringResource

/**
 * Where a person chooses their picture (the board's A1c, under the page's own bar and its opening lines): the row
 * «حرف اسمك», then the pictures in the design's groups, each under its name («رجال», «نساء», «صغار», «من الطبيعة»).
 * It shows the choice it is given and reports a press; saving is the screen's.
 *
 * - **The letter:** one row of a list, the circle at 40 with the first letter of [name], [letterTitle] and
 *   [letterLine] («حرف اسمك», «يظهر ما لم تختر صورة»). A press on it gives the choice back ([onChoose] with no
 *   number). The board draws it with no mark, and so it is here: its line says when the letter shows.
 * - **The pictures:** four in a row at every width, each 56 across in a cell at least 64 high, 4 between cells and
 *   12 between rows, 16 from the screen's sides. On a wide screen the page's column keeps the row to its width.
 *   Nothing is written under a picture.
 * - **The chosen picture** ([chosen], the number the account keeps) has the ring of `accent` around it, as who is
 *   speaking has: `border.ring` wide and `border.ring` away. A number no picture has marks none.
 * - **A press** on a picture reports its number. The whole cell is the target.
 * - **A screen reader** hears one group of choices: the letter's row with its two lines, then each group's name as a
 *   heading and each picture by the plain name the design gives it («شابة ، شعر طويل»), chosen or not.
 * - **Text size** changes the words only: a picture is a drawing and keeps its size.
 */
@Composable
fun PicturePicker(
    name: String,
    chosen: Int?,
    onChoose: (Int?) -> Unit,
    letterTitle: String,
    letterLine: String,
    modifier: Modifier = Modifier,
) {
    val picked = Picture.of(chosen)
    Column(modifier.fillMaxWidth().selectableGroup().padding(bottom = Space.s16)) {
        RowList(Modifier.padding(bottom = Space.s8)) {
            LetterRow(name, letterTitle, letterLine, chosen = picked == null, onChoose = { onChoose(null) })
        }
        PictureSet.inOrder.forEach { set ->
            SectionHeader(stringResource(set.title), Modifier.padding(top = Space.s8, bottom = Space.s6))
            Column(
                modifier = Modifier.padding(horizontal = Space.screenGutter),
                verticalArrangement = Arrangement.spacedBy(Space.s12),
            ) {
                set.pictures.chunked(COLUMNS).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.s4)) {
                        row.forEach { picture ->
                            PictureCell(picture, picture == picked, { onChoose(picture.number) }, Modifier.weight(1f))
                        }
                        // A last row that is not full keeps its cells' width.
                        repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** «حرف اسمك»: a list's row (`.row`) with the letter's circle where a row's icon would be. */
@Composable
private fun LetterRow(name: String, title: String, line: String, chosen: Boolean, onChoose: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .semantics(mergeDescendants = true) { selected = chosen }
            .tappable(RectangleShape, Role.RadioButton, onChoose, ringInside = true)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.clearAndSetSemantics { }) {
            Circle(firstLetter(name), picture = null, Measure.avatar, AppTheme.text.button)
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
            BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
    }
}

/** `.avc`: one picture of the grid, 56 across in the middle of a cell at least 64 high. */
@Composable
private fun PictureCell(picture: Picture, chosen: Boolean, onChoose: () -> Unit, modifier: Modifier) {
    val spoken = stringResource(picture.spoken)
    Box(
        modifier = modifier
            .heightIn(min = Measure.avatarPickerCell)
            .semantics {
                contentDescription = spoken
                selected = chosen
            }
            .tappable(RoundedCornerShape(Radius.option), Role.RadioButton, onChoose),
        contentAlignment = Alignment.Center,
    ) {
        Circle(letter = "", picture, Measure.avatarPicker, AppTheme.text.button, ringed = chosen)
    }
}

/** `.avg`: four pictures in a row. */
private const val COLUMNS = 4
