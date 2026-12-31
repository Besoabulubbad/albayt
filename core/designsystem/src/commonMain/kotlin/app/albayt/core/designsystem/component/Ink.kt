package app.albayt.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult

/**
 * Letters as they stand in a drawing, for something drawn beside them to keep clear of: a word's [layout], drawn from
 * [topLeft].
 *
 * **It is a layout of its own, and never the one the verse is drawn from.** A layout keeps the style it was last drawn
 * in, and these letters are drawn as an outline: the verse's own would be drawn thick at its next look (found by
 * `VerseWheelTest`, 28 December 2026).
 */
internal class Ink(val layout: TextLayoutResult, val topLeft: Offset)
