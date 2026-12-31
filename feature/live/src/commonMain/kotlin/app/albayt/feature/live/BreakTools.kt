package app.albayt.feature.live

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.AwayTools
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.ReportsRow
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.ToolAct
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_end_note
import app.albayt.feature.live.resources.recite_end_no
import app.albayt.feature.live.resources.recite_end_title
import app.albayt.feature.live.resources.recite_end_yes
import org.jetbrains.compose.resources.stringResource

/**
 * What whoever runs the live has in a break besides the stage's hand: the flag, while something was reported (M7), and
 * while the reciter is away what he holds otherwise, the chat's switch and the end (M8). They stand over the page's
 * foot, or with the chat on over its field, where its hand is.
 */
@Composable
internal fun BreakTools(
    state: LiveUiState,
    enabled: Boolean,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
) = Column {
    val tools = state.tools ?: return@Column
    val does = { act: ToolIntent -> onIntent(LiveIntent.Tool(act)) }
    flagOf(tools, enabled, format, does)?.let { ReportsRow(it) }
    if (tools.away != null) {
        val end = stringResource(Res.string.recite_end_yes)
        AwayTools(
            title = howTheChatStands(state.chat.isTurnedOn),
            longest = howTheChatStands(isOn = true),
            toggle = chatToggle(state.chat, enabled) { onIntent(LiveIntent.InChat(it)) },
            end = ToolAct(end, end, { does(EndIntent.Ask) }.takeIf { enabled }),
        )
    }
}

/** «أنهِ البث؟», the reciter's own question (S7), with what it does where he is not there to be asked. */
@Composable
internal fun EndForHimSheet(state: LiveUiState, onIntent: (LiveIntent) -> Unit, still: Boolean) {
    val page = state.page as? LivePage.OnAir
    val away = state.tools?.away
    val does = { act: EndIntent -> onIntent(LiveIntent.Tool(act)) }
    ModalSheet(
        visible = page != null && away?.ending == true,
        onDismiss = { does(EndIntent.DoNot) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            TwoAnswers(
                stay = stringResource(Res.string.recite_end_no),
                go = stringResource(Res.string.recite_end_yes),
                enabled = page?.takesPresses == true && away?.busy == false,
                onStay = { does(EndIntent.DoNot) },
                onGo = { does(EndIntent.End) },
            )
        },
    ) {
        SheetText(
            title = stringResource(Res.string.recite_end_title),
            text = stringResource(Res.string.live_end_note),
        )
    }
}
