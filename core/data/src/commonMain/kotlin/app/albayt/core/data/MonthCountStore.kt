package app.albayt.core.data

import app.albayt.core.model.MonthCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.Volatile

/**
 * Which way the person counts the month (owner, 24 December 2026): the app's own, from the crescent, until they
 * choose the count from the full moon in الإعدادات. Kept on this device, and never sent anywhere.
 *
 * The engine asks for it each time it counts a night, from wherever it is counting, so the answer is kept in hand:
 * it is read from the device once, the first time it is asked for, and from then on it follows what is chosen.
 */
class MonthCountStore(private val preferences: PreferencesRepository) {

    @Volatile
    private var inHand: MonthCount? = null

    val count: Flow<MonthCount> = preferences.observe(KEY).map(::read)

    /** The first asking waits for the device's small table of settings; the engine never counts on the main thread. */
    fun current(): MonthCount = inHand ?: runBlocking { read(preferences.get(KEY)) }.also { inHand = it }

    suspend fun choose(count: MonthCount) {
        inHand = count
        if (count == MonthCount.Crescent) preferences.remove(KEY) else preferences.put(KEY, count.name)
    }

    private fun read(kept: String?): MonthCount =
        MonthCount.entries.firstOrNull { it.name == kept } ?: MonthCount.Crescent

    private companion object {
        const val KEY = "moon.count"
    }
}
