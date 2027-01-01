package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.tokens.Space
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_keep
import org.jetbrains.compose.resources.stringResource

/**
 * A question before something is taken away, in a sheet: what will happen, in a title and one line, then the answer
 * that does it, in the look of a deletion, over «أبقِها», or [keep] where what goes is a «هو» in Arabic. Leaving the
 * sheet without an answer keeps everything.
 */
@Composable
internal fun Question(
    visible: Boolean,
    title: String,
    text: String,
    yes: String,
    onAnswer: (Boolean) -> Unit,
    reducedMotion: Boolean,
    keep: String? = null,
) {
    ModalSheet(
        visible = visible,
        onDismiss = { onAnswer(false) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(yes, { onAnswer(true) }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
                Button(
                    keep ?: stringResource(Res.string.shelf_keep),
                    { onAnswer(false) },
                    Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                )
            }
        },
    ) {
        SheetText(title = title, text = text)
    }
}
