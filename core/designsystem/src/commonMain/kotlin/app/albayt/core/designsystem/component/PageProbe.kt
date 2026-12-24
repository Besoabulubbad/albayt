package app.albayt.core.designsystem.component

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextStyle

/**
 * What a test reads a laid-out page from (docs/testing/quran.md, "The page check"). `PrintedPage` tells it of each word
 * as the word is placed: its line and its place in the line (both from 0, as the page was given them), what was
 * [drawn][PageProbe.placed], the style it was drawn in, and where it is. The line, its slot and the page are found
 * from there, as the layout's parents.
 *
 * The app sets no probe, and a page with none is laid out and drawn exactly as a page with one: the probe is told from
 * a callback the page has in any case, and takes part in no measure and no drawing. A screen reader is given nothing
 * of it.
 */
fun interface PageProbe {
    fun placed(line: Int, word: Int, drawn: String, style: TextStyle, at: LayoutCoordinates)
}

/** The probe of the test that is laying the page out; null in the app. */
val LocalPageProbe = staticCompositionLocalOf<PageProbe?> { null }
