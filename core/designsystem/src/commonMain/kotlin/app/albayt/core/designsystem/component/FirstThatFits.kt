package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * One line that has several forms, the fullest first: the first of the [forms] whose parts stand beside each other
 * whole in the room there is, or else the last of them.
 *
 * [form] is given which one it is, and whether it is only measured. It is measured as wide as it may ever come to be,
 * with the longest of the words that may stand in it, so that a word that changes never changes the line. What is
 * measured is not shown, and a screen reader does not hear it.
 */
@Composable
fun FirstThatFits(
    forms: Int,
    modifier: Modifier = Modifier,
    form: @Composable (nth: Int, atItsWidest: Boolean) -> Unit,
) {
    require(forms > 0) { "A line has at least one form" }
    SubcomposeLayout(modifier) { limits ->
        val last = forms - 1
        val fits = (0 until last).firstOrNull { nth ->
            subcompose(FormSlot(nth, measured = true)) {
                Box(Modifier.clearAndSetSemantics { }) { form(nth, true) }
            }.all { it.maxIntrinsicWidth(limits.maxHeight) <= limits.maxWidth }
        } ?: last
        val laid = subcompose(FormSlot(fits, measured = false)) { form(fits, false) }.map { it.measure(limits) }
        layout(laid.maxOfOrNull { it.width } ?: 0, laid.maxOfOrNull { it.height } ?: 0) {
            laid.forEach { it.placeRelative(0, 0) }
        }
    }
}

private data class FormSlot(val nth: Int, val measured: Boolean)
