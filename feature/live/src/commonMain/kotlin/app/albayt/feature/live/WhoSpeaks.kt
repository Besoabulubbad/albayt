package app.albayt.feature.live

import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.realtime.LEVELS_EVERY
import app.albayt.core.realtime.VoiceName
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The [voices] of a live's room as the people of its stage: how loud each is, by who they are. What a person is
 * called in the room is the service's to say ([names]).
 *
 * While the live is recited ([phase]) only its [reciter] is heard, by the rules and by the voice server: whatever is
 * heard then is him, also where the service did not say the names (one older than the app). In a break a voice whose
 * name was not said is nobody's, and is shown at nobody's circle.
 */
internal fun heardOnStage(
    voices: Map<VoiceName, Float>,
    names: Map<PersonId, VoiceName>,
    phase: Phase,
    reciter: PersonId,
): Map<PersonId, Float> {
    if (phase == Phase.Reciting) {
        val his = names[reciter]?.let { voices[it] } ?: voices.values.maxOrNull().takeIf { reciter !in names }
        return if (his == null || his <= 0f) emptyMap() else mapOf(reciter to his)
    }
    return names.mapNotNull { (person, name) -> voices[name]?.takeIf { it > 0f }?.let { person to it } }.toMap()
}

/**
 * What is heard of a live now, for its page to draw: how loud each person of the stage is ([levels], 0 to 1, as it
 * was measured; a person who is not there is silent), and in a break who speaks ([speaking]) and which of them has
 * the strip's first place ([first]). While the live is recited the last two are empty: who is heard then is the rules'
 * to say.
 */
internal data class VoicesHeard(
    val levels: Map<PersonId, Float> = emptyMap(),
    val speaking: Set<PersonId> = emptySet(),
    val first: PersonId? = null,
)

/**
 * Who speaks in a break, and who of them stands first: a person keeps it through a breath, and nobody gets it for a
 * cough. It is told how loud each person is and how long it was so, and knows no clock.
 *
 * - Somebody speaks once they were heard for [BEGINS] in one go, and until they were not heard for [ENDS]. The gaps
 *   between syllables, as long as [GAP], are part of one go; the time of a gap itself is not counted as heard.
 * - The first place is the one's who began, until they end, or until another speaks while they are silent.
 */
internal class WhoSpeaks {
    private class Voice {
        var heardFor = Duration.ZERO
        var silentFor = Duration.ZERO
        var speaks = false

        /** For the time [after] they were [heard], or silent. */
        fun hears(heard: Boolean, after: Duration) {
            silentFor = if (heard) Duration.ZERO else silentFor + after
            if (heard) heardFor += after else if (silentFor > GAP) heardFor = Duration.ZERO
            speaks = if (speaks) silentFor < ENDS else heardFor >= BEGINS
        }
    }

    private val voices = LinkedHashMap<PersonId, Voice>()

    val speaking: Set<PersonId> get() = voices.filterValues { it.speaks }.keys.toSet()
    var first: PersonId? = null
        private set

    /** Nobody is heard and nobody was a moment ago: time changes nothing here. */
    val isAtRest: Boolean get() = voices.isEmpty()

    /** For the time [after], each person is as loud as [levels] says. */
    fun next(levels: Map<PersonId, Float>, after: Duration) {
        levels.filterValues { it >= HEARD }.keys.forEach { voices.getOrPut(it, ::Voice) }
        voices.forEach { (person, voice) -> voice.hears((levels[person] ?: 0f) >= HEARD, after) }
        voices.values.removeAll { !it.speaks && it.heardFor == Duration.ZERO }
        val silent = voices[first]?.let { !it.speaks || it.heardFor == Duration.ZERO } != false
        if (silent) {
            val another = voices.entries.firstOrNull { it.value.speaks && it.value.heardFor > Duration.ZERO }?.key
            first = another ?: first?.takeIf { voices[it]?.speaks == true }
        }
    }

    /** The break is over: nobody speaks. */
    fun nobody() {
        voices.clear()
        first = null
    }

    companion object {
        /** Quieter than this is a room and not a voice. */
        const val HEARD = 0.15f
        val BEGINS = 300.milliseconds
        val GAP = 120.milliseconds
        val ENDS = 2.seconds
    }
}

/** The people of a live's stage as they are heard: whether it is a break, and how loud each is. */
internal data class StageHeard(val inBreak: Boolean, val levels: Map<PersonId, Float>)

/**
 * What a page draws of [StageHeard]: the levels as they come, and in a break who speaks, followed step by step for as
 * long as anybody does. While nobody is heard nothing is worked out and nothing changes.
 */
internal fun Flow<StageHeard>.asHeard(): Flow<VoicesHeard> {
    val stage = this
    return flow {
        coroutineScope {
            val latest = stage.stateIn(this)
            val who = WhoSpeaks()
            while (true) {
                val now = latest.value
                if (now.inBreak) who.next(now.levels, LEVELS_EVERY) else who.nobody()
                emit(VoicesHeard(now.levels, who.speaking, who.first))
                if (who.isAtRest) latest.first { it != now } else delay(LEVELS_EVERY)
            }
        }
    }.distinctUntilChanged()
}
