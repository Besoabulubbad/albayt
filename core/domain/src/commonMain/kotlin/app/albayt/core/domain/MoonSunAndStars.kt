package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.NightRise
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Road
import app.albayt.core.model.SkyPath
import app.albayt.core.model.UpSpan
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

// ---- The moon with the sun (design v10 H8)

/**
 * One line of a day, from the noon before a night to the noon after it, with the stretches of it through which the
 * sun is up and the stretches through which the moon is («متى يظهر كلٌّ منهما»).
 */
data class DayLine(val from: Instant, val until: Instant, val sunUp: List<UpSpan>, val moonUp: List<UpSpan>)

/**
 * A week of moonrises, night by night: how many minutes later each came than the one before, and how long after
 * its night's sunset. [tonight] is the number of the night the week is drawn around.
 */
data class RiseWeek(val nights: List<NightRise>, val tonight: Int) {
    /** The least delay of the week, in minutes; null where no night of it has one. */
    val leastDelay: Double? get() = nights.mapNotNull { it.delayMinutes }.minOrNull()

    /** The night whose moonrise is nearest its sunset. */
    val nearestSunset: NightRise?
        get() = nights.filter { it.afterSunsetMinutes != null }.minByOrNull { abs(it.afterSunsetMinutes ?: 0.0) }

    /**
     * The longest run of nights, one after the other, on which the moon rises near sunset: within [NEAR_MINUTES] of
     * it, before or after («يشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية»).
     */
    val nightsNearSunset: Int
        get() {
            var longest = 0
            var run = 0
            nights.forEach { night ->
                val near = night.afterSunsetMinutes?.let { abs(it) <= NEAR_MINUTES } == true
                run = if (near) run + 1 else 0
                longest = maxOf(longest, run)
            }
            return longest
        }

    private companion object {
        /** How close to sunset is "near" it: the same forty minutes that make a crescent's stay short (H6). */
        const val NEAR_MINUTES = 40.0
    }
}

/**
 * The moon read against the sun at [city] (H8).
 *
 * - [night] is the night now. [day] is its line, from the noon before it to the noon after.
 * - [tonight] and [tomorrow] are the moonrises of the night now and of the one after it, each against its sunset;
 *   [allNight] says the moon of tonight is up from its sunset to the sunrise after.
 * - [moon], [sun] and [summerSun] are the three paths across the sky: the moon's passage of [night] (the one it is
 *   on as the night begins, or the next), the sun's of the day beside it, and the sun's on the longest day, for
 *   comparison.
 * - [winterFullMoon] is true on the night of the full moon nearest the shortest day, which walks the summer sun's
 *   road.
 * - [week] is the seven nights around tonight; [autumnWeek] the seven around the evening of the next full moon
 *   nearest the start of autumn, [autumnFullMoon].
 */
data class MoonWithSun(
    val city: City,
    val zone: TimeZone,
    val asOf: Instant,
    val night: LunarNight,
    val day: DayLine,
    val tonight: NightRise?,
    val tomorrow: NightRise?,
    val allNight: Boolean,
    val moon: SkyPath,
    val sun: SkyPath,
    val summerSun: SkyPath,
    val winterFullMoon: Boolean,
    val week: RiseWeek,
    val autumnWeek: RiseWeek?,
    val autumnFullMoon: Instant,
)

/** Computes [MoonWithSun] on the device. */
class GetMoonWithSun(
    private val stars: SunAndStarsRepository,
    private val sky: SkyRepository,
    private val calendar: MoonCalendarRepository,
    private val clock: AppClock,
) {
    /** Null where nights cannot be counted for the city (the sun does not set there now). */
    operator fun invoke(city: City): MoonWithSun? {
        val now = clock.now()
        val place = city.place
        val zone = city.zone(clock)
        val night = sky.lunarNight(place, now) ?: return null
        val rises = stars.nightRises(place, now)
        val tonight = rises.firstOrNull { it.night.isSameAs(night) }
        val dark = calendar.nightMoon(place, night.began)
        val autumn = stars.nextHarvestFullMoon(place, now)
        // The week of the autumn full moon is drawn around the evening of its date, as the board draws it.
        val autumnEvening = autumn.toLocalDateTime(zone).date.atTime(LATE_EVENING).toInstant(zone)
        val autumnNights = stars.nightRises(place, autumnEvening)
        return MoonWithSun(
            city = city,
            zone = zone,
            asOf = now,
            night = night,
            day = dayAround(night, city, zone),
            tonight = tonight,
            tomorrow = rises.getOrNull(rises.indexOf(tonight) + 1).takeIf { tonight != null },
            allNight = dark.seen && dark.rise.let { it == null || it.time <= night.began } &&
                dark.set.let { it == null || it.time >= dark.darkEnds },
            // The passage of this night: the one the moon is on as the night begins, or the next. By day the
            // night is still the one that began at the last sunset, and the page stays on its moon.
            moon = sky.moonPath(place, night.began),
            sun = stars.sunPath(place, now),
            summerSun = stars.summerSunPath(place, now),
            winterFullMoon = calendar.moments(place, night.began, night.began + 1.days, zone)
                .any { it is NotableMoment.WinterFullMoon },
            week = RiseWeek(rises, night.number),
            autumnWeek = autumnNights.takeIf { it.isNotEmpty() }?.let { nights ->
                RiseWeek(nights, nights.getOrNull(AROUND)?.night?.number ?: nights.first().night.number)
            },
            autumnFullMoon = autumn,
        )
    }

    /**
     * Only tonight's moonrise against its sunset: the line the door on tonight's page says. Null where nights cannot
     * be counted or the night has no moonrise known.
     */
    fun riseTonight(city: City): NightRise? {
        val now = clock.now()
        val night = sky.lunarNight(city.place, now) ?: return null
        return stars.nightRises(city.place, now).firstOrNull { it.night.isSameAs(night) }
    }

    /** From the noon before the night's sunset to the noon after: the day that holds the night whole. */
    private fun dayAround(night: LunarNight, city: City, zone: TimeZone): DayLine {
        val noon = night.began.toLocalDateTime(zone).date.atTime(NOON).toInstant(zone)
        val until = noon + 1.days
        return DayLine(noon, until, stars.sunUp(city.place, noon, until), stars.moonUp(city.place, noon, until))
    }

    private companion object {
        val NOON = LocalTime(12, 0)
        val LATE_EVENING = LocalTime(23, 0)

        /** The place in a week of the night it is drawn around: two nights come before it. */
        const val AROUND = 2
    }
}

/**
 * Whether two computed nights are the same night. The same sunset computed twice can differ by a hair, so they are
 * matched by their number and by beginning within the same hour.
 */
internal fun LunarNight.isSameAs(other: LunarNight): Boolean =
    number == other.number && (began - other.began).absoluteValue < 1.hours

// ---- Why it changes (design v10 H9)

/**
 * Why the moon changes, from tonight's real positions at [city] (H9): the angle between the moon and the sun
 * ([phaseAngle], which with [phase] says how much of the lit half is seen), the [road] the two travel among the
 * stars with where each is on it, and how much later the moon rises tonight ([delayMinutes], null where it has no
 * rise to compare).
 */
data class MoonRoad(
    val city: City,
    val asOf: Instant,
    val night: LunarNight?,
    val phase: MoonPhaseName,
    val phaseAngle: Double,
    val road: Road,
    val delayMinutes: Double?,
)

/** Computes [MoonRoad] on the device. */
class GetMoonRoad(
    private val stars: SunAndStarsRepository,
    private val sky: SkyRepository,
    private val clock: AppClock,
) {
    operator fun invoke(city: City): MoonRoad {
        val now = clock.now()
        val moon = sky.moon(now)
        val night = sky.lunarNight(city.place, now)
        val tonight = stars.nightRises(city.place, now).firstOrNull { night != null && it.night.isSameAs(night) }
        return MoonRoad(
            city = city,
            asOf = now,
            night = night,
            phase = moon.phase,
            phaseAngle = moon.phaseAngle,
            road = stars.road(city.place, now),
            delayMinutes = tonight?.delayMinutes,
        )
    }
}
