package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * One row of a long [Card], as an item of a lazy list: together the rows look like one card with dividers, and only
 * those on screen are built. The card's top corners belong to the [first] row and its bottom ones to the [last].
 */
@Composable
fun CardRow(
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawCardPart(first, last, colors.surface) }
            .padding(horizontal = Space.s12)
            .padding(
                top = if (first) Space.s12 else Space.s8,
                bottom = if (last) Space.s12 else 0.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        if (!first) Divider()
        content()
    }
}

/** The card's part behind this row: the whole card's shape, reaching past the row where the card goes on. */
private fun DrawScope.drawCardPart(first: Boolean, last: Boolean, surface: Color) {
    val radius = Radius.card.toPx()
    val past = radius + radius // far enough that the corners fall outside the row
    val top = if (first) 0f else -past
    val bottom = size.height + if (last) 0f else past
    clipRect { drawRoundRect(surface, Offset(0f, top), Size(size.width, bottom - top), CornerRadius(radius)) }
}
