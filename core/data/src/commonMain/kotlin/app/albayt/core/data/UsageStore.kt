package app.albayt.core.data

import app.albayt.core.common.KeptApart
import app.albayt.core.common.Problems
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

/**
 * The usage switch as the app reads it when it starts: whether counting is [off], and whether "on" was read from
 * the place apart from the person's database ([apart]).
 */
data class UsageSwitch(val off: Boolean, val apart: Boolean)

/**
 * What the phone remembers about usage counts (ADR 0039): that the person turned them off, how many times the app
 * was opened until the line about them has been shown, and that the line was answered. Kept on this device, and
 * never sent anywhere.
 *
 * **The switch does not live only in the person's database** (tracking plan, rule 1; the analysis agent's decision
 * of 25 December 2026). Android deletes a database it finds damaged, and with it went the word that the person had
 * turned counting off: they were counted again from the next start, without a word. So the choice is also kept
 * [apart] from the database, written there first and read from there first:
 *
 * - Either place saying "off" is off. The database is a second witness, never the only one.
 * - A place apart that cannot be read is off.
 * - A database that cannot be read is off too, unless the place apart says, in so many words, that counting is on.
 * - A database that was damaged and lost some of what it held, or that a newer version made, says nothing by its
 *   silence: it is taken as one that cannot be read.
 * - An install from before this was kept in two places is carried over at its first start: what the database says
 *   is written apart.
 */
class UsageStore(
    private val preferences: PreferencesRepository,
    private val apart: KeptApart,
    /** Whether the database, once read, is all the person's own: not a mended one, nor an empty one in its place. */
    private val whole: () -> Boolean = { true },
) {

    /**
     * Whether the person turned counting off. Asked once, as the app starts and before anything is counted, so it
     * waits for the device's small table of settings.
     */
    fun turnedOff(): Boolean = read().off

    /** The switch, read as the app starts: the place apart first, then the database. */
    fun read(): UsageSwitch {
        val said = try {
            apart.get(SWITCH)
        } catch (unreadable: Exception) {
            // Cannot be read means off. It is no surprise to hide: the one place is told.
            Problems.caught(unreadable)
            return UsageSwitch(off = true, apart = false)
        }
        if (said == OFF_APART) return UsageSwitch(off = true, apart = true)
        val saidOn = said == ON_APART
        return when (inDatabase()) {
            // The database cannot be read: only the place apart's own word that counting is on keeps it on.
            null -> UsageSwitch(off = !saidOn, apart = saidOn)
            true -> UsageSwitch(off = true, apart = false).also { apart.put(SWITCH, OFF_APART) }
            false -> UsageSwitch(off = false, apart = saidOn).also { if (!saidOn) apart.put(SWITCH, ON_APART) }
        }
    }

    /** What the database says of the switch: off, not off, or null when it cannot be read. */
    private fun inDatabase(): Boolean? = try {
        // With no word of "off" in a file that lost some of its words, nothing is known.
        runBlocking { preferences.get(OFF) != null }.takeIf { off -> off || whole() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (unreadable: Exception) {
        Problems.caught(unreadable)
        null
    }

    /**
     * Keeps the choice, apart first and then in the database.
     *
     * Off is written to both, and each is tried whatever the other did: one of them is enough to stay off. On is
     * written apart first, and only if that was kept is the database told: a phone that could not keep "on" apart
     * would read "off" at its next start, so the switch is not said to be on.
     */
    suspend fun setTurnedOff(off: Boolean) {
        val kept = apart.put(SWITCH, if (off) OFF_APART else ON_APART)
        if (off) {
            preferences.put(OFF, YES)
        } else {
            check(kept) { "the switch could not be kept" }
            preferences.remove(OFF)
        }
    }

    /**
     * Whether the person held a role when the app last knew (tracking plan, rule 6; the map of stage 5, point 22):
     * kept beside the switch, apart from the database, so that a person who holds a role is not counted from the
     * app's first moment, before any service has answered and with no connection at all. A place that cannot be
     * read says "held": not counting is the safe answer.
     */
    fun heldRole(): Boolean = try {
        apart.get(ROLE) == HELD
    } catch (unreadable: Exception) {
        Problems.caught(unreadable)
        true
    }

    /** Keeps whether the person holds a role, and answers whether that was kept. */
    fun setHeldRole(held: Boolean): Boolean = apart.put(ROLE, if (held) HELD else null)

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

        /** The switch in the place apart, and its two words: a place that says neither was never told. */
        private const val SWITCH = "switch"
        private const val OFF_APART = "off"
        private const val ON_APART = "on"

        /** That the person holds a role, in the place apart: one word, or nothing. */
        private const val ROLE = "role"
        private const val HELD = "held"
        private const val OPENS = "usage.opens"
        private const val TOLD = "usage.told"
        private const val YES = "yes"
    }
}
