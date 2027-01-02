package app.albayt.core.audio

import app.albayt.core.model.AyahKey
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import kotlin.time.Duration

/**
 * What the person chose for listening (design v10 Q5: «استمع حتى» and «مؤقت النوم»), as the player asks for it when
 * a recitation starts. The domain answers from what is kept on the device and from the Mushaf's own parts; the
 * player knows neither.
 */
interface ListeningChoices {
    /**
     * The last ayah a recitation that runs on from [from] recites, or null when it cannot be told: the recitation
     * then ends with the surah it is in. A chosen ayah that is behind [from] no longer holds, and is given up here.
     */
    suspend fun lastAyah(from: AyahKey): AyahKey?

    /**
     * Whether a recitation that runs on has no end: after the Mushaf's last ayah it goes on from its first. Asked
     * after [lastAyah], which may have given a chosen ayah up.
     */
    suspend fun goesRound(): Boolean = false

    suspend fun sleepTimer(): SleepTimer

    /** Who is heard: the one the person chose, or the first. */
    suspend fun reciter(): Reciter = Reciter.Default

    /** A recitation that ran on reached its end at [last]: a chosen ayah has done its work. */
    suspend fun reached(last: AyahKey) = Unit

    companion object {
        /** Nothing chosen: a recitation ends with its surah, and no timer runs. */
        val Default: ListeningChoices = object : ListeningChoices {
            override suspend fun lastAyah(from: AyahKey): AyahKey? = null
            override suspend fun sleepTimer(): SleepTimer = SleepTimer.Off
        }
    }
}

/**
 * Why a recitation the person started is no longer under way. [OtherSound] when another sound began and the
 * recitation gave way to it ([OneSound]).
 */
enum class RecitationStop { User, Finished, SleepTimer, OtherSound, Error }

/**
 * What the player tells for the usage counts (tracking plan, Q7): that a recitation started, and that it stopped,
 * why, and for how long it sounded. Nothing of what was recited.
 */
interface RecitationUsage {
    /** A recitation started from silence, or in place of another: of several selected ayahs when [selection]. */
    fun started(selection: Boolean)

    fun stopped(why: RecitationStop, listened: Duration)

    companion object {
        val None: RecitationUsage = object : RecitationUsage {
            override fun started(selection: Boolean) = Unit
            override fun stopped(why: RecitationStop, listened: Duration) = Unit
        }
    }
}
