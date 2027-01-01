package app.albayt.core.astronomy

import app.albayt.core.model.Culmination
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MonthNight
import app.albayt.core.model.MoonDay
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.Place
import app.albayt.core.model.RiseDelay
import app.albayt.core.model.Road
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.SunDay
import app.albayt.core.model.UpSpan
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.geoMoon
import io.github.cosinekitty.astronomy.illumination
import io.github.cosinekitty.astronomy.moonPhase
import io.github.cosinekitty.astronomy.searchAltitude
import io.github.cosinekitty.astronomy.searchHourAngle
import io.github.cosinekitty.astronomy.searchRiseSet
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant

/**
 * The sky over a place, computed on the device (docs/specs/screens.md §2; ADR 0017). Features reach it through use
 * cases; nothing here knows about screens or the network.
 */
@Suppress("TooManyFunctions") // one question of the sky each
interface Sky {
    fun moon(at: Instant): MoonState
    fun moonDay(place: Place, date: LocalDate, zone: TimeZone): MoonDay
    fun sunDay(place: Place, date: LocalDate, zone: TimeZone): SunDay

    /**
     * «الليلة n» at [at] for [place]; null where the sun does not set (polar summer), so no night can be counted.
     * By the count the person chose, or by [count] when one is named: the crescent's own evenings are always by
     * the app's rule.
     */
    fun lunarNight(place: Place, at: Instant, count: MonthCount? = null): LunarNight?

    /** Where the moon stands now, seen from [place] (refraction included). */
    fun moonPosition(place: Place, at: Instant): SkyPosition

    /**
     * How the moon leans for someone at [place], and where its light comes from; while it is down, as it will stand
     * when it next rises. With no place, as it stands when the sky's north is up.
     */
    fun moonStand(place: Place?, at: Instant): MoonStand

    /** The passage the moon is on at [at], or the next one if it is down, sampled every [stepMinutes]. */
    fun moonPath(place: Place, at: Instant, stepMinutes: Int = DEFAULT_STEP_MINUTES): SkyPath

    /** The first conjunction (new moon) after [after]. */
    fun nextNewMoon(after: Instant): Instant

    /** Every night of the lunar month [at] falls in, by «الليلة n»; null where the rule cannot apply. */
    fun lunarMonth(place: Place, at: Instant): LunarMonth?

    /**
     * The moon seen in the dark hours of the night that begins at the sunset [began] (a [LunarNight.began] or a
     * [MonthNight.began]): its rise and its set, or that it is never up in the dark.
     */
    fun nightMoon(place: Place, began: Instant): NightMoon

    /**
     * The first night that begins after [after], with the evening before it and the evening after (H6); null where
     * the rule cannot apply.
     */
    fun nextCrescent(place: Place, after: Instant): NextCrescent?

    companion object {
        const val DEFAULT_STEP_MINUTES = 10
    }
}

/**
 * The moon beside the sun and the stars (design v10, H8 and H9): the two paths across the sky, the hours each is up,
 * the nightly delay of moonrise, and the road both travel among the stars.
 */
interface SunAndStars {
    /** The passage the sun is on at [at], or the next one if it is down: the day beside the moon's night (H8). */
    fun sunPath(place: Place, at: Instant, stepMinutes: Int = Sky.DEFAULT_STEP_MINUTES): SkyPath

    /**
     * The sun's path on the day of the summer solstice nearest [at], for the dashed line of H8: June's in the
     * northern half of the earth, December's in the southern.
     */
    fun summerSunPath(place: Place, at: Instant, stepMinutes: Int = Sky.DEFAULT_STEP_MINUTES): SkyPath

    /** The stretches of [from]..[until] through which the sun is above the horizon, in time order. */
    fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan>

    /** The stretches of [from]..[until] through which the moon is above the horizon, in time order. */
    fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan>

    /** The next [count] moonrises from [from], each with how much later it comes than the one before. */
    fun riseDelays(place: Place, from: Instant, count: Int): List<RiseDelay>

    /**
     * The nights around the night [at] falls in, each with its moonrise and how much later that came than the one
     * before: the bars of H8. The board draws seven with the night itself third, for tonight and again for the
     * autumn full moon. Empty where the rule cannot apply.
     */
    fun nightRises(
        place: Place,
        at: Instant,
        nightsBefore: Int = NIGHTS_BEFORE,
        nightsAfter: Int = NIGHTS_AFTER,
    ): List<NightRise>

    /**
     * The road among the stars at [at] (H9). The angle to the nearest bright star is as seen from [place], or from
     * the earth's centre without one; the two differ by up to a degree.
     */
    fun road(at: Instant, place: Place? = null): Road

    companion object {
        const val NIGHTS_BEFORE = 2
        const val NIGHTS_AFTER = 4
    }
}

/**
 * [Sky] and [SunAndStars] on Astronomy Engine. [count] says which way the person counts the month; with none, the
 * app's own.
 */
class EngineSky(private val count: MonthCountSource = MonthCountSource { MonthCount.Crescent }) : Sky, SunAndStars {

    /** The count the person chose; the app's own until they choose the other. */
    fun monthCount(): MonthCount = count.current()

    override fun lunarNight(place: Place, at: Instant, count: MonthCount?): LunarNight? = when (count ?: monthCount()) {
        MonthCount.Crescent -> crescentNight(place, at)
        MonthCount.FullMoon -> try {
            FullMoonCount.night(place.observer(), at.toTime())
        } catch (_: LunarRule.NoSunset) {
            null
        }
    }

    override fun moon(at: Instant): MoonState {
        val time = at.toTime()
        val angle = moonPhase(time)
        return MoonState(
            at = at,
            phaseAngle = angle,
            phase = phaseName(angle),
            litFraction = illumination(Body.Moon, time).phaseFraction,
            distanceKm = geoMoon(time).length() * KM_PER_AU,
        )
    }

    override fun moonDay(place: Place, date: LocalDate, zone: TimeZone): MoonDay {
        val observer = place.observer()
        val start = date.atStartOfDayIn(zone).toTime()
        val end = start.addDays(1.0)
        return MoonDay(
            date = date,
            rise = eventWithin(Body.Moon, observer, Direction.Rise, start, end),
            set = eventWithin(Body.Moon, observer, Direction.Set, start, end),
            highest = culmination(Body.Moon, observer, start, end),
        )
    }

    override fun sunDay(place: Place, date: LocalDate, zone: TimeZone): SunDay {
        val observer = place.observer()
        val start = date.atStartOfDayIn(zone).toTime()
        val end = start.addDays(1.0)
        fun twilight(direction: Direction, altitude: Double) =
            searchAltitude(Body.Sun, observer, direction, start, 1.0, altitude)?.takeIf { it.ut < end.ut }?.toInstant()
        return SunDay(
            date = date,
            sunrise = eventWithin(Body.Sun, observer, Direction.Rise, start, end),
            sunset = eventWithin(Body.Sun, observer, Direction.Set, start, end),
            noon = culmination(Body.Sun, observer, start, end),
            civilDawn = twilight(Direction.Rise, CIVIL),
            civilDusk = twilight(Direction.Set, CIVIL),
            nauticalDawn = twilight(Direction.Rise, NAUTICAL),
            nauticalDusk = twilight(Direction.Set, NAUTICAL),
            astronomicalDawn = twilight(Direction.Rise, ASTRONOMICAL),
            astronomicalDusk = twilight(Direction.Set, ASTRONOMICAL),
        )
    }

    private fun crescentNight(place: Place, at: Instant): LunarNight? = try {
        val observer = place.observer()
        val time = at.toTime()
        var conjunction = LunarRule.previousNewMoon(time)
        var first = LunarRule.firstNight(observer, conjunction)
        if (first.ut > time.ut) {
            // Still in the last nights of the previous month.
            conjunction = LunarRule.previousNewMoon(conjunction.addDays(-1.0))
            first = LunarRule.firstNight(observer, conjunction)
        }
        var number = 1
        var began = first
        var next = LunarRule.sunsetAfter(observer, began)
        while (next.ut <= time.ut) {
            number++
            began = next
            next = LunarRule.sunsetAfter(observer, began)
        }
        LunarNight(
            number,
            began.toInstant(),
            first.toInstant(),
            conjunction.toInstant(),
            MonthNames.of(observer, first),
        )
    } catch (_: LunarRule.NoSunset) {
        null
    }

    override fun moonPosition(place: Place, at: Instant): SkyPosition {
        val hor = horizontal(Body.Moon, place.observer(), at.toTime())
        return SkyPosition(at, hor.azimuth, hor.altitude)
    }

    override fun moonStand(place: Place?, at: Instant): MoonStand = MoonView.from(place, at.toTime()).stand()

    override fun moonPath(place: Place, at: Instant, stepMinutes: Int): SkyPath =
        Paths.path(Body.Moon, place.observer(), at.toTime(), stepMinutes)

    override fun sunPath(place: Place, at: Instant, stepMinutes: Int): SkyPath =
        Paths.path(Body.Sun, place.observer(), at.toTime(), stepMinutes)

    override fun summerSunPath(place: Place, at: Instant, stepMinutes: Int): SkyPath =
        Paths.summerSunPath(place.observer(), at.toTime(), stepMinutes)

    override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> =
        Paths.upSpans(Body.Sun, place.observer(), from.toTime(), until.toTime())

    override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> =
        Paths.upSpans(Body.Moon, place.observer(), from.toTime(), until.toTime())

    override fun nextNewMoon(after: Instant): Instant = LunarRule.nextPhase(NEW, after.toTime()).toInstant()

    override fun lunarMonth(place: Place, at: Instant): LunarMonth? {
        val night = lunarNight(place, at) ?: return null
        val observer = place.observer()
        if (count.current() == MonthCount.FullMoon) {
            return try {
                FullMoonCount.month(observer, night) { moon(it.toInstant()) }
            } catch (_: LunarRule.NoSunset) {
                null
            }
        }
        return try {
            val conjunction = night.conjunction.toTime()
            val next = LunarRule.nextPhase(NEW, conjunction.addDays(1.0))
            val nextFirst = LunarRule.firstNight(observer, next)
            val nights = mutableListOf<MonthNight>()
            var began = night.monthBegan.toTime()
            while (began.ut < nextFirst.ut - MINUTE) {
                val moon = moon(began.toInstant())
                nights += MonthNight(nights.size + 1, began.toInstant(), moon.litFraction, moon.phase, moon.phaseAngle)
                began = LunarRule.sunsetAfter(observer, began)
            }
            LunarMonth(
                conjunction = night.conjunction,
                nextConjunction = next.toInstant(),
                nights = nights,
                ends = nextFirst.toInstant(),
                firstQuarter = LunarRule.nextPhase(FIRST_QUARTER, conjunction).toInstant(),
                fullMoon = LunarRule.nextPhase(FULL, conjunction).toInstant(),
                lastQuarter = LunarRule.nextPhase(LAST_QUARTER, conjunction).toInstant(),
                crescent = night.monthBegan,
                named = night.month,
            )
        } catch (_: LunarRule.NoSunset) {
            null
        }
    }

    override fun nightMoon(place: Place, began: Instant): NightMoon = Nights.moon(place.observer(), began.toTime())

    override fun riseDelays(place: Place, from: Instant, count: Int): List<RiseDelay> {
        val observer = place.observer()
        var previous = eventBefore(Body.Moon, observer, Direction.Rise, from.toTime()) ?: return emptyList()
        val result = mutableListOf<RiseDelay>()
        while (result.size < count) {
            val rise = eventAfter(Body.Moon, observer, Direction.Rise, previous.addDays(MINUTE)) ?: break
            val delay = rise.minutesAfter(previous) - MINUTES_IN_DAY
            result += RiseDelay(horizonEvent(Body.Moon, observer, rise), delay)
            previous = rise
        }
        return result
    }

    override fun nightRises(place: Place, at: Instant, nightsBefore: Int, nightsAfter: Int): List<NightRise> {
        val tonight = lunarNight(place, at) ?: return emptyList()
        val observer = place.observer()
        val sunsets = try {
            Nights.sunsetsAround(observer, tonight.began.toTime(), nightsBefore, nightsAfter)
        } catch (_: LunarRule.NoSunset) {
            return emptyList()
        }
        return sunsets.mapNotNull { lunarNight(place, it.addDays(MINUTE).toInstant()) }
            .map { Nights.rise(observer, it) }
    }

    override fun nextCrescent(place: Place, after: Instant): NextCrescent? {
        // The crescent is the app's own rule, however the person counts the month.
        val night = lunarNight(place, after, MonthCount.Crescent) ?: return null
        return try {
            val conjunction = LunarRule.nextPhase(NEW, night.conjunction.toTime().addDays(1.0))
            Crescents.around(place.observer(), conjunction)
        } catch (_: LunarRule.NoSunset) {
            null
        }
    }

    override fun road(at: Instant, place: Place?): Road = StarRoad.at(at.toTime(), place?.observer())

    /** The first rise or set of [body] between [start] and [end]. */
    private fun eventWithin(
        body: Body,
        observer: Observer,
        direction: Direction,
        start: Time,
        end: Time,
    ): HorizonEvent? {
        val time = searchRiseSet(body, observer, direction, start, 1.0)?.takeIf { it.ut < end.ut } ?: return null
        return horizonEvent(body, observer, time)
    }

    private fun culmination(body: Body, observer: Observer, start: Time, end: Time): Culmination? {
        val info = searchHourAngle(body, observer, 0.0, start)
        return if (info.time.ut < end.ut) Culmination(info.time.toInstant(), info.hor.altitude) else null
    }

    private fun phaseName(angle: Double): MoonPhaseName {
        val index = (((angle + HALF_SECTOR) % FULL_CIRCLE) / SECTOR).toInt()
        return MoonPhaseName.entries[index]
    }

    private companion object {
        const val CIVIL = -6.0
        const val NAUTICAL = -12.0
        const val ASTRONOMICAL = -18.0
        const val SECTOR = 45.0
        const val HALF_SECTOR = 22.5
        const val MINUTE = 1.0 / 1440
        const val NEW = 0.0
        const val FIRST_QUARTER = 90.0
        const val FULL = 180.0
        const val LAST_QUARTER = 270.0
    }
}
