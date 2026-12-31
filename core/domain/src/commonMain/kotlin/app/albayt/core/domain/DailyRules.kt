package app.albayt.core.domain

import app.albayt.core.model.SunDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The three times the sun gives a day, each as a minute of that day; null where the day has no such moment. */
data class SunMinutes(val dawn: Int?, val morning: Int?, val evening: Int?) {
    fun of(kind: DailyKind): Int? = when (kind) {
        DailyKind.Dawn -> dawn
        DailyKind.Morning -> morning
        DailyKind.Evening -> evening
        DailyKind.Own -> null
    }
}

/** The place after a page was shown, and the hizb that showing it finished, if it finished one. */
data class DailyMove(val place: DailyPlace, val finished: Int? = null)

/**
 * The daily reading's rules, with no clock and nothing kept (ADR 0062; docs/specs/screens/daily-reading.md, "The
 * rules"): the recommended times, the place, and which of a day's recitations were read.
 */
object DailyRules {
    const val HIZBS = 60
    const val MINUTES_IN_A_DAY = 1440
    const val MINUTES_IN_AN_HOUR = 60

    /** The three and what the person added, at most. */
    const val MOST_TIMES = 6

    /** What the page recommends, in one sentence, and never checks. */
    const val RECOMMENDED_A_DAY = 2

    /** The days it takes at [RECOMMENDED_A_DAY]: the sentence's «في شهر». */
    const val DAYS_AT_THE_RECOMMENDED = HIZBS / RECOMMENDED_A_DAY

    const val DAWN = "dawn"
    const val MORNING = "morning"
    const val EVENING = "evening"

    /** The three recitations that stand from the start, each at the sun's time with a notification. */
    val standing: List<DailyTime> = listOf(
        DailyTime(DAWN, DailyKind.Dawn),
        DailyTime(MORNING, DailyKind.Morning),
        DailyTime(EVENING, DailyKind.Evening),
    )

    /** Where a night has no first light (high latitudes in summer), الفجر is this long before sunrise. */
    val BEFORE_SUNRISE = 90.minutes

    /** الصباح is this long after sunrise: "when light come or a bit after" (the owner). */
    val AFTER_SUNRISE = 20.minutes

    /** The three times with no city, or on a day the sun gives none: the board's T0, «٥:٠٠ ص ، ٧:٠٠ ص ، ٦:٠٠ م». */
    private const val FIXED_DAWN = 5 * 60
    private const val FIXED_MORNING = 7 * 60
    private const val FIXED_EVENING = 18 * 60

    /** A time the person adds is offered at this minute, to be changed. */
    const val OFFERED = 21 * 60

    /** The hizb after [hizb]: after the sixtieth, the first. */
    fun after(hizb: Int): Int = hizb % HIZBS + 1

    /**
     * The sun's three times on [date], as minutes of that day in [zone]: الفجر at the first light of dawn (the sun
     * 18° under the horizon) or [BEFORE_SUNRISE] where the night has none, الصباح [AFTER_SUNRISE], المساء at sunset.
     * A moment that falls outside [date] in [zone] is not given.
     */
    fun sunMinutes(sun: SunDay, date: LocalDate, zone: TimeZone): SunMinutes {
        fun Instant?.minute(): Int? =
            this?.toLocalDateTime(zone)?.takeIf { it.date == date }?.let { it.hour * HOUR + it.minute }
        val rise = sun.sunrise?.time
        return SunMinutes(
            dawn = (sun.astronomicalDawn?.takeIf { rise == null || it < rise } ?: rise?.minus(BEFORE_SUNRISE))
                .minute(),
            morning = rise?.plus(AFTER_SUNRISE).minute(),
            evening = sun.sunset?.time.minute(),
        )
    }

    /** The minute of the day [time] is at: the person's own, the sun's, or the fixed one where the sun gives none. */
    fun minute(time: DailyTime, sun: SunMinutes?): Int = time.own ?: sun?.of(time.kind) ?: fixed(time.kind)

    /** Whether [time] is at the sun's own time that day. */
    fun bySun(time: DailyTime, sun: SunMinutes?): Boolean = time.own == null && sun?.of(time.kind) != null

    /** The minute a recitation of [kind] is at where the sun gives none. */
    fun fixed(kind: DailyKind): Int = when (kind) {
        DailyKind.Dawn -> FIXED_DAWN
        DailyKind.Morning -> FIXED_MORNING
        DailyKind.Evening -> FIXED_EVENING
        DailyKind.Own -> OFFERED
    }

    /**
     * The place after [page] was shown in the reading's mode. Inside the hizb in hand, the furthest page stands.
     * The page after its last, turned to from its last, finishes it: the next hizb is in hand, at that page where
     * it is one of its own. Any other page (a jump elsewhere in the Mushaf) changes nothing, and neither does a
     * page no hizb has: the Mushaf's last hizb is finished by its button alone.
     */
    fun reached(place: DailyPlace, spans: List<HizbSpan>, page: Int): DailyMove {
        val span = spans.firstOrNull { it.number == place.hizb } ?: return DailyMove(place)
        val turnedPastIt = page == span.lastPage + 1 && place.page == span.lastPage
        return when {
            page in span.firstPage..span.lastPage -> DailyMove(place.copy(page = maxOf(place.page ?: page, page)))
            turnedPastIt && spans.any { page in it.firstPage..it.lastPage } -> {
                val next = spans.firstOrNull { it.number == after(place.hizb) }
                val inNext = next != null && page in next.firstPage..next.lastPage
                DailyMove(DailyPlace(after(place.hizb), page.takeIf { inNext }), finished = place.hizb)
            }
            else -> DailyMove(place)
        }
    }

    /** The place after the hizb in hand was said to be finished: the next one, not begun. */
    fun finished(place: DailyPlace): DailyPlace = DailyPlace(after(place.hizb))

    /** How many pages of [span] were turned: on its third page, two. */
    fun read(place: DailyPlace, span: HizbSpan): Int =
        ((place.page ?: span.firstPage) - span.firstPage).coerceIn(0, span.pages - 1)

    /**
     * Which of a day's recitations were read, by their places in [times] (in the order of the day): each of [done]
     * ticks the last recitation whose time was not after it (the first of the day, where it was before all), or
     * the next one that is not ticked yet. One that finds them all ticked ticks nothing.
     */
    fun ticked(times: List<Instant>, done: List<Instant>): Set<Int> = readIn(times, done.map { DailyDone(0, it) }).keys

    /**
     * The same, with what was read in each: for each recitation of [times] that was read, by its place, the hizb
     * finished in it. A day's row says it («الحزب ٢», T1).
     */
    fun readIn(times: List<Instant>, done: List<DailyDone>): Map<Int, Int> {
        val read = mutableMapOf<Int, Int>()
        done.sortedBy { it.at }.forEach { one ->
            val from = times.indexOfLast { it <= one.at }.coerceAtLeast(0)
            (from until times.size).firstOrNull { it !in read }?.let { read[it] = one.hizb }
        }
        return read
    }

    private const val HOUR = 60
}
