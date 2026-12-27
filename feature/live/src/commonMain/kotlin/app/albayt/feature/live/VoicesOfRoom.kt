package app.albayt.feature.live

import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.realtime.VoiceName

/** The names a live's room has for its people, with what the rules say of who is heard now. */
internal data class VoicesOfRoom(
    val names: Map<PersonId, VoiceName> = emptyMap(),
    val phase: Phase = Phase.Ended,
    val reciter: PersonId? = null,
) {
    /** The [voices] of the room as the people of the stage. */
    fun heard(voices: Map<VoiceName, Float>): StageHeard = if (!phase.running || reciter == null) {
        StageHeard(inBreak = false, emptyMap())
    } else {
        StageHeard(inBreak = phase != Phase.Reciting, heardOnStage(voices, names, phase, reciter))
    }
}
