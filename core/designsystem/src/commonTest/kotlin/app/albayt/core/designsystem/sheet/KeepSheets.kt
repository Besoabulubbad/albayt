package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetSurface
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * Keeping an ayah (the board's Q3c and Q3d): the line that says it was saved, with its way on; a collection's row with
 * and without its check; and the field for a name, empty, typed, and refusing a name. Sample copy only. Light and
 * dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val keepSnapshots = listOf(
    SnapshotCase("keep", fullMatrix = true) { KeepSheet() },
)

private val noop: () -> Unit = {}

@Composable
private fun KeepSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    Toast(
        "حُفظت في العلامات.",
        Modifier.padding(horizontal = Space.s14),
        icon = AppIcon.Save,
        action = "أضف إلى مجموعة",
        onAction = noop,
    )
    SheetSurface {
        RowList(inSheet = true) {
            ListRow(
                "الصبر",
                subtitle = "٤ آيات",
                icon = AppIcon.Collection,
                trailing = RowTrailing.Check,
                onClick = noop,
            )
            Divider()
            ListRow("آيات الدعاء", subtitle = "١٢ آية", icon = AppIcon.Collection, onClick = noop)
            Divider()
            ListRow("مجموعة جديدة", icon = AppIcon.Add, onClick = noop)
        }
    }
    SheetSurface(actions = { Button("أضف", noop, Modifier.fillMaxWidth(), enabled = false) }) {
        NameField("", {}, placeholder = "اسم المجموعة", note = "حتى ٤٠ حرفًا.")
        NameField("آيات الدعاء", {}, placeholder = "اسم المجموعة", note = "حتى ٤٠ حرفًا.")
        NameField("الصبر", {}, placeholder = "اسم المجموعة", note = "لديك مجموعة بهذا الاسم.", refusing = true)
    }
}
