package app.albayt.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.FirstThatFits
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.component.RoundMark
import app.albayt.core.designsystem.component.SteadyRoom
import app.albayt.core.designsystem.component.ToolAct
import app.albayt.core.designsystem.component.ToolFlag
import app.albayt.core.designsystem.component.ToolFlagAtItsWidest
import app.albayt.core.designsystem.component.ToolGoTo
import app.albayt.core.designsystem.component.ToolRow
import app.albayt.core.designsystem.component.ToolSteps
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_ask_short
import app.albayt.feature.live.resources.live_goto
import app.albayt.feature.live.resources.live_nudge
import app.albayt.feature.live.resources.live_nudge_word
import app.albayt.feature.live.resources.live_tool_back
import app.albayt.feature.live.resources.live_tool_back_said
import app.albayt.feature.live.resources.live_tool_on
import app.albayt.feature.live.resources.live_tool_on_said
import app.albayt.feature.live.resources.live_tool_stage
import org.jetbrains.compose.resources.stringResource

/**
 * The foot of the page for whoever runs the live (design v10 M1): under the wheel the way to an ayah by its name (M3),
 * the flag while something was reported (M7) and the two that move the place by one ayah; and in the bottom row the
 * hand with how many ask to join, which opens the stage (M5), «اسأل», and «نكز القارئ», the wide one. [chat] is the
 * chat's button, which joins the hand while the live is recited and its chat is on, as it joins a listener's (L3i). In
 * a break nothing is recited: it is the listener's own foot ([LiveFoot]), with the stage in the hand's place, and what
 * else they have there is over it ([BreakTools]).
 *
 * On a short screen all of them stand in one line, or the wheel would have less than a line of the ayah: the two steps
 * as their arrows where their words have no room, then the way to an ayah as its glass, and then without «اسأل».
 *
 * Somebody on the stage has their own microphone under it, as anyone does.
 */
@Composable
internal fun ToolsFoot(
    tools: ToolsAre,
    standing: Standing,
    ask: String?,
    room: ToolsRoom,
    level: () -> Float,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    chat: (@Composable () -> Unit)? = null,
) = Column {
    val does = { act: ToolIntent -> onIntent(LiveIntent.Tool(act)) }
    val enabled = room.enabled
    val stage = @Composable { StageRound(tools, enabled, format) { does(ToolIntent.OpenStage) } }
    if (!room.reciting) {
        LiveFoot(standing, ask, enabled, level, onIntent, stage = stage.takeIf { room.hasTheHand })
        return@Column
    }
    val onAsk = { onIntent(LiveIntent.Ask) }
    val row = placeActs(tools, enabled, format, does)
    if (!room.short) ToolRow(row.goTo, row.back, row.on, reports = row.reports)
    FootRow(
        hand = stage,
        chat = chat,
        wide = {
            if (room.short) {
                InOneLine(tools, ask, enabled, row, does, onAsk)
            } else {
                NudgeAndAsk(tools, ask, enabled, does, onAsk)
            }
        },
    )
    if (standing is Standing.Seated) LiveFoot(standing, ask = null, enabled, level, onIntent)
}

/** The row under the wheel, whichever way it is laid out: the way to an ayah, the flag, and the two steps. */
private class PlaceActs(val goTo: ToolAct, val back: ToolAct, val on: ToolAct, val reports: ToolAct?)

@Composable
private fun placeActs(
    tools: ToolsAre,
    enabled: Boolean,
    format: AppFormatter,
    does: (ToolIntent) -> Unit,
): PlaceActs {
    val goTo = stringResource(Res.string.live_goto)
    return PlaceActs(
        goTo = ToolAct(goTo, goTo, { does(GoToIntent.Open) }.takeIf { enabled }),
        back = ToolAct(
            stringResource(Res.string.live_tool_back),
            stringResource(Res.string.live_tool_back_said),
            { does(ToolIntent.Back) }.takeIf { enabled && tools.goesBack },
        ),
        on = ToolAct(
            stringResource(Res.string.live_tool_on),
            stringResource(Res.string.live_tool_on_said),
            { does(ToolIntent.On) }.takeIf { enabled && tools.goesOn },
        ),
        reports = flagOf(tools, enabled, format, does),
    )
}

/** The hand with its number: «٣ طلبات انضمام», and the way to the stage. */
@Composable
internal fun StageRound(tools: ToolsAre, enabled: Boolean, format: AppFormatter, onPress: () -> Unit) {
    val asks = tools.requests.size
    RoundAct(
        icon = AppIcon.Hand,
        label = stringResource(Res.string.live_tool_stage),
        onClick = onPress,
        mark = RoundMark.Count(format.digits(asks)).takeIf { asks > 0 },
        state = requestsSaid(asks, format).takeIf { asks > 0 },
        enabled = enabled,
    )
}

/**
 * «نكز القارئ», wide, with «اسأل» beside it at its own width. One over the other from large text (150%), and where the
 * two have no room beside each other at the longest that «نكز القارئ» comes to say ("two buttons side by side stack,
 * everywhere"), so that marking a word never moves them.
 */
@Composable
private fun NudgeAndAsk(
    tools: ToolsAre,
    ask: String?,
    enabled: Boolean,
    does: (ToolIntent) -> Unit,
    onAsk: () -> Unit,
) {
    val large = LocalDensity.current.fontScale >= TextScales.large
    if (ask == null) return NudgeByItself(tools, enabled, does)
    FirstThatFits(forms = if (large) 1 else 2) { nth, atItsWidest ->
        if (large || nth > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                NudgeByItself(tools, enabled, does)
                ShortAsk(ask, enabled, onAsk, Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                ShortAsk(ask, enabled, onAsk)
                Nudge(tools, enabled, does, Modifier.weight(1f), atAWord = atItsWidest || tools.marked != null)
            }
        }
    }
}

/** «نكز القارئ» as wide as there is room, which is as tall as its longest words make it, whichever it says now. */
@Composable
private fun NudgeByItself(tools: ToolsAre, enabled: Boolean, does: (ToolIntent) -> Unit) = SteadyRoom(
    tallest = { Nudge(tools, enabled, does, Modifier.fillMaxWidth(), atAWord = true) },
) { Nudge(tools, enabled, does, Modifier.fillMaxWidth()) }

/** What the line of a short screen has, from the fullest: each has less than the one before it. */
private enum class InLine { AllInWords, StepsAsArrows, WayAsItsGlass, WithoutAsk }

/**
 * Everything beside the hand on a short screen, in the fullest form that stands in one line. The flag is measured in it
 * whether it is there or not, and takes its room from the nudge when it comes: nothing else of the line moves.
 */
@Composable
private fun InOneLine(
    tools: ToolsAre,
    ask: String?,
    enabled: Boolean,
    row: PlaceActs,
    does: (ToolIntent) -> Unit,
    onAsk: () -> Unit,
) = FirstThatFits(forms = InLine.entries.size) { nth, atItsWidest ->
    val form = InLine.entries[nth]
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ask != null && form < InLine.WithoutAsk) ShortAsk(ask, enabled, onAsk)
        Nudge(tools, enabled, does, Modifier.weight(1f), atAWord = atItsWidest || tools.marked != null)
        if (atItsWidest) ToolFlagAtItsWidest() else row.reports?.let { ToolFlag(it) }
        ToolGoTo(row.goTo, inWords = form < InLine.WayAsItsGlass)
        ToolSteps(row.back, row.on, inWords = form == InLine.AllInWords)
    }
}

/** «نكز القارئ», or once a word is marked «انكز عند هذه الكلمة». */
@Composable
private fun Nudge(
    tools: ToolsAre,
    enabled: Boolean,
    does: (ToolIntent) -> Unit,
    modifier: Modifier,
    atAWord: Boolean = tools.marked != null,
) = Button(
    stringResource(if (atAWord) Res.string.live_nudge_word else Res.string.live_nudge),
    { does(ToolIntent.Nudge) },
    modifier,
    kind = ButtonKind.Secondary,
    icon = AppIcon.Nudge,
    enabled = enabled && tools.nudges,
)

/** «اسأل», which a screen reader hears whole ([says]: «اسأل عن الآية ١٥٢»). */
@Composable
private fun ShortAsk(says: String, enabled: Boolean, onPress: () -> Unit, modifier: Modifier = Modifier) = Button(
    stringResource(Res.string.live_ask_short),
    onPress,
    modifier,
    kind = ButtonKind.Secondary,
    icon = AppIcon.Ask,
    enabled = enabled,
    said = says,
)
