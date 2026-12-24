package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.model.City
import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MonthNight
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.NotableMoment
import kotlinx.datetime.DateTimePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

// ---- The month, night by night (design v10 H5)

/** The five nights of a month that have a name: the crescent, the two quarters, the full moon and the dark moon. */
enum class NightName { Crescent, FirstQuarter, Full, LastQuarter, Dark }

/**
 * One night of a month: its number and its moon at the sunset it begins at ([night]), its [name] if it has one, and
 * the moon seen in its dark hours ([moon]: its rise and its set, or that it is never up in the dark).
 */
data class MoonNight(val night: MonthNight, val name: NightName?, val moon: NightMoon)

/**
 * A lunar month at [city], every night of it, by the [count] the person chose.
 *
 * - [tonight] is the number of the night now, when this is the month now; null for any other month.
 * - [earlier] and [later] are moments in the month before and the month after, to ask for them with; each is null
 *   where that month cannot be counted (far in the north or the south, while the sun does not set).
 * - Times are shown in [zone], the city's own time. [asOf] is the moment all of it was computed at.
 */
data class MoonMonth(
    val city: City,
    val zone: TimeZone,
    val asOf: Instant,
    val name: HijriMonth,
    val nights: List<MoonNight>,
    val tonight: Int?,
    val earlier: Instant?,
    val later: Instant?,
    val count: MonthCount = MonthCount.Crescent,
    val commonMonth: Int? = null,
)

/** Computes a [MoonMonth] on the device. */
class GetMoonMonth(private val calendar: MoonCalendarRepository, private val clock: AppClock) {

    /**
     * The month [at] falls in at [city], or the month now when [at] is null; null where nights cannot be counted
     * there at that time.
     */
    operator fun invoke(city: City, at: Instant? = null): MoonMonth? {
        val now = clock.now()
        val month = calendar.lunarMonth(city.place, at ?: now) ?: return null
        // A night has one name: where two moments fall in one night, the earlier one names it.
        val names = buildMap {
            // The crescent's night: night 1 by the app's own count, a night in the middle counted from the full moon.
            (month.crescent?.let { month.nightAt(it) } ?: month.nights.first()).let {
                put(
                    it.number,
                    NightName.Crescent,
                )
            }
            listOf(
                month.firstQuarter to NightName.FirstQuarter,
                month.fullMoon to NightName.Full,
                month.lastQuarter to NightName.LastQuarter,
                month.nextConjunction to NightName.Dark,
            ).forEach { (moment, name) -> month.nightAt(moment)?.let { getOrPut(it.number) { name } } }
        }
        val before = month.nights.first().began - HALF_DAY
        val after = month.ends + HALF_DAY
        return MoonMonth(
            city = city,
            zone = city.zone(clock),
            asOf = now,
            name = month.month,
            nights = month.nights.map { MoonNight(it, names[it.number], calendar.nightMoon(city.place, it.began)) },
            tonight = month.nightAt(now)?.number,
            earlier = before.takeIf { calendar.lunarMonth(city.place, it) != null },
            later = after.takeIf { calendar.lunarMonth(city.place, it) != null },
            count = calendar.monthCount(),
            commonMonth = month.commonMonth,
        )
    }

    private companion object {
        val HALF_DAY = 12.hours
    }
}

// ---- The next crescent (design v10 H6)

/**
 * The next first night at [city]: the [month] it begins, how many nights away it is counting tonight ([nightsAway]:
 * «بعد ١٦ ليلة»), the western horizon on its evening ([first]), and the evenings [before] and [after] it. [asOf] is
 * the moment it was computed at.
 */
data class CrescentAhead(
    val city: City,
    val zone: TimeZone,
    val asOf: Instant,
    val month: HijriMonth,
    val nightsAway: Int,
    val before: CrescentEvening,
    val first: CrescentEvening,
    val after: CrescentEvening,
    val count: MonthCount = MonthCount.Crescent,
) {
    /**
     * Thin and low: under 5° above the horizon at sunset, or less than 40 minutes after the sun (design answers, "the
     * moon page"; the limits are the owner's to set). A reading of two numbers, never a ruling.
     */
    val hardToSee: Boolean
        get() = first.altitude < LOW_DEGREES || first.lagMinutes.let { it != null && it < SHORT_MINUTES }

    private companion object {
        const val LOW_DEGREES = 5.0
        const val SHORT_MINUTES = 40.0
    }
}

/** Computes [CrescentAhead] on the device. */
class GetNextCrescent(
    private val calendar: MoonCalendarRepository,
    private val sky: SkyRepository,
    private val clock: AppClock,
) {
    /** Null where the first night cannot be found (while the sun does not set). */
    operator fun invoke(city: City): CrescentAhead? {
        val now = clock.now()
        val crescent = calendar.nextCrescent(city.place, now) ?: return null
        // Counted from the sunset tonight began at, so that tonight is the first of the nights.
        val tonightBegan = sky.lunarNight(city.place, now)?.began ?: now
        return CrescentAhead(
            city = city,
            zone = city.zone(clock),
            asOf = now,
            month = crescent.month,
            nightsAway = ((crescent.first.sunset.time - tonightBegan) / 1.days).roundToInt().coerceAtLeast(1),
            before = crescent.before,
            first = crescent.first,
            after = crescent.after,
            count = calendar.monthCount(),
        )
    }
}

// ---- Notable moments (design v10 H10)

/**
 * The notable moments seen from [city], the coming ones in time order: the full moons that have a name, the year's
 * closest and farthest full moon, the moon near a planet, and eclipses. They cover the coming twelve months, and
 * always the next eclipse of each kind even when it is later.
 *
 * [tonight] is the night now, from its sunset to the next, so a moment in it can be said to be «الليلة»; null where
 * nights cannot be counted. [asOf] is the moment the list was computed at.
 */
data class MomentsAhead(
    val city: City,
    val zone: TimeZone,
    val asOf: Instant,
    val tonight: ClosedRange<Instant>?,
    val moments: List<NotableMoment>,
)

/** Computes [MomentsAhead] on the device. */
class GetNotableMoments(
    private val calendar: MoonCalendarRepository,
    private val sky: SkyRepository,
    private val clock: AppClock,
) {
    operator fun invoke(city: City): MomentsAhead {
        val now = clock.now()
        val zone = city.zone(clock)
        val until = now.plus(DateTimePeriod(months = MONTHS), zone)
        // Each month's dark moon and crescent have their own pages (H5, H6): the list keeps to what is rare.
        val within = calendar.moments(city.place, now, until, zone)
            .filter { it !is NotableMoment.NewMoon && it !is NotableMoment.Crescent }
        val eclipses = calendar.nextEclipses(city.place, now)
        val beyond = listOfNotNull(eclipses.lunar, eclipses.solar).filter { it.at > until }
        return MomentsAhead(
            city = city,
            zone = zone,
            asOf = now,
            tonight = sky.lunarNight(city.place, now)?.began?.let { it..(it + 1.days) },
            moments = (within + beyond).sortedBy { it.at },
        )
    }

    private companion object {
        const val MONTHS = 12
    }
}

// ---- The doors on tonight's page (design v10 H4)

/**
 * What the doors on tonight's page lead to, each with what its line says: tonight's moonrise against the sunset
 * ([rise]), the month and its length, the next crescent's evening, and the nearest notable moment. A part is null
 * where it cannot be computed for the city, and its door is then not shown. [cityId] is the city they were
 * computed for.
 */
data class MoonDoors(
    val cityId: Long,
    val month: MoonMonth?,
    val crescent: CrescentAhead?,
    val moments: MomentsAhead?,
    val rise: NightRise? = null,
)

/** Computes [MoonDoors] on the device. */
class GetMoonDoors(
    private val month: GetMoonMonth,
    private val crescent: GetNextCrescent,
    private val moments: GetNotableMoments,
    private val withSun: GetMoonWithSun,
) {
    operator fun invoke(city: City): MoonDoors = MoonDoors(
        cityId = city.id,
        month = month(city),
        crescent = crescent(city),
        moments = moments(city).takeIf { it.moments.isNotEmpty() },
        rise = withSun.riseTonight(city),
    )
}
