package app.albayt.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

/**
 * What the phone remembers about usage counts (ADR 0039): that the person turned them off, how many times the app
 * was opened until the line about them has been shown, and that the line was answered. Kept on this device, and
 * never sent anywhere.
 */
class UsageStore(private val preferences: PreferencesRepository) {

    /**
     * Whether the person turned counting off. Asked once, as the app starts and before anything is counted, so it
     * waits for the device's small table of settings.
     */
    fun turnedOff(): Boolean = runBlocking { preferences.get(OFF) != null }

    suspend fun setTurnedOff(off: Boolean) = if (off) preferences.put(OFF, YES) else preferences.remove(OFF)

    /** How many times the app was opened, counted only until the line has been answered. */
    val opens: Flow<Int> = preferences.observe(OPENS).map { it?.toIntOrNull() ?: 0 }

    suspend fun opened() {
        if (preferences.get(TOLD) != null) return
        val before = preferences.get(OPENS)?.toIntOrNull() ?: 0
        if (before < ENOUGH) preferences.put(OPENS, (before + 1).toString())
    }

    /** Whether the line that says counting is on was answered, by either of its buttons. */
    val told: Flow<Boolean> = preferences.observe(TOLD).map { it != null }

    suspend fun setTold() {
        preferences.put(TOLD, YES)
        preferences.remove(OPENS)
    }

    companion object {
        /** The line shows from the second time the app is opened (design answers, round 3). */
        const val ENOUGH = 2

        private const val OFF = "usage.off"
        private const val OPENS = "usage.opens"
        private const val TOLD = "usage.told"
        private const val YES = "yes"
    }
}
