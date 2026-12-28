package app.albayt.core.ui

import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.heard_closed
import app.albayt.core.ui.resources.heard_elsewhere
import app.albayt.core.ui.resources.heard_joining
import app.albayt.core.ui.resources.heard_network_allow
import app.albayt.core.ui.resources.heard_network_refused
import org.jetbrains.compose.resources.StringResource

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
