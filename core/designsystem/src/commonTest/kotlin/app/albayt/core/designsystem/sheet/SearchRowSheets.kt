package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.OpenPlaceRow
import app.albayt.core.designsystem.component.RecentSearchRow
import app.albayt.core.designsystem.component.SearchHead
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.testing.SnapshotCase

/**
 * The flat rows of the search (the board's `.srh` and `.srq`, Q6b and Q6c): the line over a list, a recent search,
 * and the row that opens a place. They reach the screen's sides, so the sheet gives them no gutter. Sample copy
 * only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val searchRowSnapshots = listOf(
    SnapshotCase("searchRows", fullMatrix = true) { SearchRowsSheet() },
)

private val noop: () -> Unit = {}

private const val LONG = "الصبر الصلاة الزكاة الصدقة الإنفاق الإحسان البر التقوى الخشوع الذكر"

@Composable
private fun SearchRowsSheet() = Column {
    SearchHead("آخر ما بحثت عنه", action = TextLink("امسح", noop))
    // The third is a search of ten words: its row grows, and nothing is cut.
    listOf("الصبر والصلاة", "عباد الرحمن", LONG).forEach {
        RecentSearchRow(it, noop, removeLabel = "امسح $it", onRemove = noop)
    }
    SearchHead("٥٧ موضعًا في ٥٦ آية")
    OpenPlaceRow("افتح الرحمن ٥٢", noop, meta = "الآية ٥٢ من ٧٨")
    OpenPlaceRow("افتح سورة الرحمن", noop, meta = "الصفحة ٥٣١")
    OpenPlaceRow("افتح الصفحة ٢٥٥", noop)
}
