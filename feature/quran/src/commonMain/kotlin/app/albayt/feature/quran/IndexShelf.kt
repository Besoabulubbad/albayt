package app.albayt.feature.quran

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * «المرجعيات», the index's third tab (the board's Q1c), as the feature that owns the shelf draws it. A feature never
 * depends on another (docs/architecture/modules.md), so the app's shell, which sees both, hands the shelf to the
 * index. [rows] are the tab's lines, each an item of the index's own list; [over] is what the shelf opens over the
 * index: its sheets.
 *
 * The index asks for it only while the tab is the chosen one. Until then nothing of the shelf is made, read or
 * drawn, so the index opens as it did before it had this tab.
 */
@Stable
class IndexShelf(val rows: LazyListScope.() -> Unit, val over: @Composable () -> Unit = {})

/** A shelf that draws nothing: the tab of a picture or a test that is about the index's own lists. */
internal val NoShelf: @Composable () -> IndexShelf = { IndexShelf(rows = {}) }
