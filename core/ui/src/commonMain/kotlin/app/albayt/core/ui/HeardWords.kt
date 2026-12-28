package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.heard_card
import app.albayt.core.ui.resources.heard_card_away
import app.albayt.core.ui.resources.heard_card_break
import app.albayt.core.ui.resources.heard_card_place
import app.albayt.core.ui.resources.heard_closed
import app.albayt.core.ui.resources.heard_dock
import app.albayt.core.ui.resources.heard_dock_away
import app.albayt.core.ui.resources.heard_dock_break
import app.albayt.core.ui.resources.heard_dock_place
import app.albayt.core.ui.resources.heard_elsewhere
import app.albayt.core.ui.resources.heard_failed
import app.albayt.core.ui.resources.heard_joining
import app.albayt.core.ui.resources.heard_network_allow
import app.albayt.core.ui.resources.heard_network_later
import app.albayt.core.ui.resources.heard_network_refused
import app.albayt.core.ui.resources.heard_network_text
import app.albayt.core.ui.resources.heard_network_title
import app.albayt.core.ui.resources.problem_lost
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// The sound of a live on this phone, in the one set of words every place says it with: the live's own page, its card
// on ذِكر, its dock on the main page and in the reader (docs/specs/live-heard-beside.md). No feature knows another, so
// what they share is here.

/** The lines of a live's sound that is not heard, or not yet, which need nothing but themselves. */
enum class SoundLine(val line: StringResource) {
    /** On its way, or joined again after its connection dropped. */
    Joining(Res.string.heard_joining),

    /** The same person hears it on another phone. */
    OtherPhone(Res.string.heard_elsewhere),

    /** The voice server closed the room. */
    Closed(Res.string.heard_closed),

    /** The phone may not reach the devices of its network, which carry the sound (ADR 0059). */
    NetworkRefused(Res.string.heard_network_refused),

    /** «اسمح»: the answer to it, on the sheet and as the button of the line above. */
    NetworkAllow(Res.string.heard_network_allow),
}

/** «تعذّر وصل الصوت ، لا اتصال الآن.»: the sound that failed, and its cause in the words every failure has. */
@Composable
fun soundFailed(problem: Problem): String = stringResource(Res.string.heard_failed, problem.words()?.body.orEmpty())

/**
 * What the card of a live says while this phone hears it (W2d): «تستمع الآن ، البقرة ١٥٢». The place is the one the
 * service sent, an address and no verse; with none the line is «تستمع الآن».
 */
@Composable
fun HeardNow.onCard(format: AppFormatter): String = when (this) {
    HeardNow.Joining -> stringResource(Res.string.heard_joining)
    is HeardNow.Reciting -> at.said(Res.string.heard_card_place, Res.string.heard_card, format)
    HeardNow.Break -> stringResource(Res.string.heard_card_break)
    HeardNow.ReciterAway -> stringResource(Res.string.heard_card_away)
    HeardNow.Returning -> stringResource(Res.string.problem_lost)
}

/** What the dock of a live says under its title (W2e): «مباشر ، تلاوة ، البقرة ١٥٢». */
@Composable
fun HeardNow.inDock(format: AppFormatter): String = when (this) {
    HeardNow.Joining -> stringResource(Res.string.heard_joining)
    is HeardNow.Reciting -> at.said(Res.string.heard_dock_place, Res.string.heard_dock, format)
    HeardNow.Break -> stringResource(Res.string.heard_dock_break)
    HeardNow.ReciterAway -> stringResource(Res.string.heard_dock_away)
    HeardNow.Returning -> stringResource(Res.string.problem_lost)
}

@Composable
private fun HeardPlace?.said(placed: StringResource, without: StringResource, format: AppFormatter): String =
    if (this == null) stringResource(without) else stringResource(placed, format.reference(surah, ayah))

/**
 * The sheet before the phone's own question about devices on its network, in the manner of X1: what the leave is for,
 * «اسمح», which opens that question ([onAllow]), and «ليس الآن», the scrim and Back, which ask nothing ([onLater]).
 */
@Composable
fun NetworkLeaveSheet(visible: Boolean, onAllow: () -> Unit, onLater: () -> Unit, reducedMotion: Boolean) {
    ModalSheet(
        visible = visible,
        onDismiss = onLater,
        reducedMotion = reducedMotion,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.heard_network_allow),
                onFirst = onAllow,
                second = stringResource(Res.string.heard_network_later),
                onSecond = onLater,
            )
        },
    ) {
        SheetText(
            title = stringResource(Res.string.heard_network_title),
            text = stringResource(Res.string.heard_network_text),
        )
    }
}
