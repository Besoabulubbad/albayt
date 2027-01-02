package app.albayt.core.audio.radio

import app.albayt.core.model.SleepTimer
import kotlin.time.Duration

/**
 * Why a listening to the radio is over: the person stopped it ([User], also a pause that came from outside the app,
 * which a radio takes as a stop), its timer ran out ([SleepTimer]), another sound began and the radio gave way
 * ([OtherSound]), or its sound could not be had ([Error]). A station has no end of its own.
 */
enum class RadioStop { User, SleepTimer, OtherSound, Error }

/**
 * What the radio's player tells for the usage counts (tracking plan, Q8): that a listening is over, why, and for
 * how long it sounded. Nothing of what was on air, and nothing of the station.
 */
fun interface RadioUsage {
    fun stopped(why: RadioStop, listened: Duration)

    companion object {
        val None: RadioUsage = RadioUsage { _, _ -> }
    }
}

/**
 * What the person chose for the radio (design v10 R1, R2, R3), as the player asks for it when a listening starts.
 * The domain answers from what is kept on the phone. They are the radio's own: the recitation's timer and its reciter
 * are other choices, kept apart.
 */
fun interface RadioChoices {
    suspend fun sleepTimer(): SleepTimer

    /** The station that is heard until another is chosen, by its code: the last one chosen (R3, «تكمل آخر محطة»). */
    suspend fun station(): String = FIRST_STATION

    companion object {
        /** Nothing chosen: no timer runs. */
        val Default: RadioChoices = RadioChoices { SleepTimer.Off }
    }
}
