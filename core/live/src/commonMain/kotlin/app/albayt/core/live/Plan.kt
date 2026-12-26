package app.albayt.core.live

import kotlin.jvm.JvmInline

/**
 * An ayah's address. Whether it exists in the Quran is not this module's to know: it holds none of the Quran's data,
 * and the place it is given is checked where the text is (`:core:quran`).
 */
data class Ayah(val surah: Int, val ayah: Int)

/** What a live recites (the brief, 7.8 and 7.11). */
sealed interface Portion {
    data class Hizb(val number: Int) : Portion
    data class Juz(val number: Int) : Portion
    data class Surah(val number: Int) : Portion
    data class Range(val from: Ayah, val to: Ayah) : Portion

    /** The last hizb this portion recites, when that can be said without the Quran's data. */
    fun lastHizb(): Int? = when (this) {
        is Hizb -> number
        is Juz -> number * HIZBS_IN_A_JUZ
        is Surah, is Range -> null
    }

    companion object {
        const val HIZBS = 60
        const val HIZBS_IN_A_JUZ = 2
        const val SURAHS = 114

        /**
         * "Each time, the portion is filled in with the hizb after the last one recited" (the answers, point 16).
         * PROPOSED (the map of stage 5, point 43): the first hizb when nothing was recited yet; and, this module's
         * own, the first again after the sixtieth.
         */
        fun after(lastHizb: Int?): Portion = Hizb(if (lastHizb == null) 1 else lastHizb % HIZBS + 1)
    }
}

enum class Weekday { Monday, Tuesday, Wednesday, Thursday, Friday, Saturday, Sunday }

/** A day of the reciter's own calendar, as a count of days from 1 January 1970. */
@JvmInline
value class LocalDay(val epochDay: Int) {
    val weekday: Weekday get() = Weekday.entries[(epochDay + THURSDAY).mod(Weekday.entries.size)]

    operator fun plus(days: Int): LocalDay = LocalDay(epochDay + days)

    private companion object {
        /** 1 January 1970 was a Thursday. */
        const val THURSDAY = 3
    }
}

/** «يتكرر»: لا، كل يوم، أيام محددة (the answers, point 16). */
sealed interface Repeat {
    data object Once : Repeat
    data object Daily : Repeat
    data class OnDays(val days: Set<Weekday>) : Repeat

    /** The next day of this repeat after [day], or null when there is none. */
    fun dayAfter(day: LocalDay): LocalDay? = when (this) {
        Once -> null
        Daily -> day + 1
        is OnDays -> (1..Weekday.entries.size).map { day + it }.firstOrNull { it.weekday in days }
    }
}

/**
 * What the reciter set before a live (S1). [day] and [minute] are his own day and the minute of his day: "the hour
 * is the reciter's local hour and stays the same hour for him when clocks change" (the answers, point 16). Which
 * moment that is belongs to whoever knows his time zone, so the rules are handed the moment beside the plan.
 *
 * [moderators] are the people he asked to attend. PROPOSED: it gives nobody a tool; whoever holds a moderator's role
 * moderates any live they are in.
 */
data class Plan(
    val title: String,
    val portion: Portion,
    val day: LocalDay,
    val minute: Int,
    val repeat: Repeat = Repeat.Once,
    val moderators: Set<PersonId> = emptySet(),
)

/**
 * The next time of a live that repeats. [portion] is null when the hizb after the last one recited cannot be said
 * without the Quran's data (the live recited a surah or a range): the service fills it, with [Portion.after].
 */
data class NextTime(val day: LocalDay, val minute: Int, val portion: Portion?)

/**
 * The time after this one, or null for a live that does not repeat. A live that was [recited] moves on to the hizb
 * after it; one that was never begun keeps its portion.
 */
fun Plan.next(recited: Boolean): NextTime? {
    val day = repeat.dayAfter(day) ?: return null
    val portion = if (recited) portion.lastHizb()?.let { Portion.after(it) } else portion
    return NextTime(day, minute, portion)
}
