package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * One row of a long [RowList], as an item of a lazy list (the surahs of Q10): together the rows look like one list,
 * and only those on screen are built. The list's top corners belong to the [first] row and its bottom ones to the
 * [last]; every row but the first has the list's line over it. Like the list, it keeps 16 from the screen's sides.
 */
@Composable
fun RowListPart(
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val round = CornerSize(Radius.card)
    val square = ZeroCornerSize
    val top = if (first) round else square
    val bottom = if (last) round else square
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(AppTheme.colors.surface),
    ) {
        if (!first) Divider()
        content()
    }
}
