package app.qurancommunity.core.designsystem.component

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.tokens.Border
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Space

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
            .drawBehind { drawCardPart(first, last, colors.surface, colors.line) }
            .padding(horizontal = Layout.cardPadding)
            .padding(
                top = if (first) Layout.cardPadding else Layout.cardGap,
                bottom = if (last) Layout.cardPadding else Space.s0,
            ),
        verticalArrangement = Arrangement.spacedBy(Layout.cardGap),
    ) {
        if (!first) Divider()
        content()
    }
}

/** The card's part behind this row: the whole card's shape, reaching past the row where the card goes on. */
private fun DrawScope.drawCardPart(first: Boolean, last: Boolean, surface: Color, line: Color) {
    val radius = Radius.l.toPx()
    val stroke = Border.hairline.toPx()
    val past = radius + radius // far enough that the corners fall outside the row
    val top = if (first) 0f else -past
    val bottom = size.height + if (last) 0f else past
    clipRect {
        drawRoundRect(surface, Offset(0f, top), Size(size.width, bottom - top), CornerRadius(radius))
        drawRoundRect(
            line,
            topLeft = Offset(stroke / 2, top + stroke / 2),
            size = Size(size.width - stroke, bottom - top - stroke),
            cornerRadius = CornerRadius(radius - stroke / 2),
            style = Stroke(stroke),
        )
    }
}
