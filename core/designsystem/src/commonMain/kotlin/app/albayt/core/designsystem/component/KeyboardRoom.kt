package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity

/**
 * What may be written on: a page, which the app's shell puts in one of these, or a sheet, which is one by itself
 * ([ModalSheet]).
 *
 * - **While it holds a field, it ends above the phone's keyboard,** as high as the keyboard stands at that moment, so
 *   the field and what stands with it stay in sight.
 * - **Without one it has its whole room at once,** and the keyboard opens and closes over it. A page that is arrived
 *   at while the keyboard of the page before is still closing is laid out once, at its own size, and never grows
 *   (the owner's phone, 27 December 2026: the Mushaf's page was drawn small, then jumped).
 * - **Nobody has to say which it is.** Each field of the design system says so itself, where it is ([IsWrittenOn]),
 *   to the nearest room around it: a field in a sheet lifts the sheet and leaves the page under it as it is. So a
 *   page newly made with a field cannot be forgotten under the keyboard, and `:tooling:konsist` holds that every
 *   field says it.
 *
 * What is around it has already taken the phone's own bars, and a page that ended above the keyboard has taken the
 * keyboard: nothing is kept clear of twice.
 */
@Composable
fun KeyboardRoom(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val room = remember { WrittenRoom() }
    val keyboard = WindowInsets.ime
    // Asked here and not as the room is laid out: a field in a list, or in a sheet, is first composed while the room
    // around it is being laid out, and what that layout has read already is not read again for it. The keyboard's own
    // height is read in the layout alone, so nothing is composed anew as it moves.
    val kept = if (room.fields > 0) keyboard else NoKeyboard
    CompositionLocalProvider(LocalWrittenRoom provides room) {
        Box(modifier.windowInsetsPadding(kept), contentAlignment, content = content)
    }
}

/** Said by a field where it stands: the page or the sheet around it is written on, as long as the field is there. */
@Composable
internal fun IsWrittenOn() {
    val room = LocalWrittenRoom.current ?: return
    DisposableEffect(room) {
        room.fields++
        onDispose { room.fields-- }
    }
}

/**
 * Whether this page or sheet is written on now: it holds a field, and the phone's keyboard stands over the screen. What
 * is not needed for writing may then give its room to what is. It changes as the keyboard comes and goes, and not with
 * every step of its way.
 */
@Composable
fun isWrittenOnNow(): Boolean {
    val room = LocalWrittenRoom.current ?: return false
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    val isUp by remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
    return isUp && room.fields > 0
}

/** How many fields a [KeyboardRoom] holds. */
private class WrittenRoom {
    var fields by mutableIntStateOf(0)
}

private val LocalWrittenRoom = staticCompositionLocalOf<WrittenRoom?> { null }

/** What a room that is not written on keeps clear of. */
private val NoKeyboard = WindowInsets()
