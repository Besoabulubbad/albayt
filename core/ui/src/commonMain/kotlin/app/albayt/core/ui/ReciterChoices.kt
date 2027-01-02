package app.albayt.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.OnAirBars
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.model.Reciter
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.reciter_ali_jaber
import app.albayt.core.ui.resources.reciter_mahmoud_husary
import app.albayt.core.ui.resources.reciter_muhammad_ayyub
import app.albayt.core.ui.resources.reciter_saad_ghamdi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The reciter's name, which is their station's too. */
val Reciter.label: StringResource
    get() = when (this) {
        Reciter.AliJaber -> Res.string.reciter_ali_jaber
        Reciter.MuhammadAyyub -> Res.string.reciter_muhammad_ayyub
        Reciter.MahmoudHusary -> Res.string.reciter_mahmoud_husary
        Reciter.SaadGhamdi -> Res.string.reciter_saad_ghamdi
    }

@Composable
fun Reciter.said(): String = stringResource(label)

/**
 * «القارئ» in a sheet (ADR 0076; not drawn on the board: docs/design-requests.md, "Decided, not asked"): the reciters
 * by their names alone, and a check on the one who is heard, which a screen reader hears as selected.
 */
@Composable
fun ReciterChoices(chosen: Reciter, onChoose: (Reciter) -> Unit) = RowList(inSheet = true) {
    Reciter.entries.forEachIndexed { index, reciter ->
        if (index > 0) Divider()
        ListRow(
            title = reciter.said(),
            modifier = Modifier.semantics { selected = reciter == chosen },
            trailing = if (reciter == chosen) RowTrailing.Check else RowTrailing.None,
            onClick = { onChoose(reciter) },
        )
    }
}

/**
 * The radio's stations (design v10 R2), one for each reciter (ADR 0077): a box each, with the name and under it what
 * [line] says of it («الآن: سورة الكهف»), and the four bars at the end of the one that is [heard].
 */
@Composable
fun StationChoices(
    chosen: Reciter,
    onChoose: (Reciter) -> Unit,
    modifier: Modifier = Modifier,
    heard: Reciter? = null,
    line: @Composable (Reciter) -> String? = { null },
) = Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    Reciter.entries.forEach { reciter ->
        val bars: (@Composable () -> Unit)? = if (reciter == heard) ({ OnAirBars() }) else null
        OptionBox(reciter.said(), reciter == chosen, { onChoose(reciter) }, subtitle = line(reciter), end = bars)
    }
}
