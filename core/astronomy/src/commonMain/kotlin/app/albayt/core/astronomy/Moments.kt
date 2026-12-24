package app.albayt.core.astronomy

import app.albayt.core.model.MonthCount
import app.albayt.core.model.NextEclipses
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.Planet
import app.albayt.core.model.SolarEclipseKind
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.EclipseKind
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.LocalSolarEclipseInfo
import io.github.cosinekitty.astronomy.LunarEclipseInfo
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.geoMoon
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.nextLocalSolarEclipse
import io.github.cosinekitty.astronomy.nextLunarEclipse
import io.github.cosinekitty.astronomy.nextMoonQuarter
import io.github.cosinekitty.astronomy.searchLocalSolarEclipse
import io.github.cosinekitty.astronomy.searchLunarEclipse
import io.github.cosinekitty.astronomy.searchMoonQuarter
import io.github.cosinekitty.astronomy.searchRiseSet
import io.github.cosinekitty.astronomy.seasons
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Instant

/** «لحظات مميزة» (docs/specs/screens.md §2), computed on the device. */
interface NotableMoments {
    /**
     * Every moment between [from] and [to], in time order. Without a [place], only the moments that need none (the
     * new moon, the year's closest and farthest full moons); the others depend on where the reader is.
     */
    fun between(place: Place?, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment>

    /**
     * The first eclipse of the moon and the first of the sun that can be seen from [place] and end after [after],
     * however far ahead, by the same rules as [between].
     */
    fun nextEclipses(place: Place, after: Instant): NextEclipses

    /**
     * «بدر الحصاد» at or after [after]: the full moon nearest an autumn equinox of the place's half of the earth.
     * [SunAndStars.nightRises] around this moment gives the week whose moonrises slip the least.
     */
    fun nextHarvestFullMoon(place: Place, after: Instant): Instant
}

/** [NotableMoments] on Astronomy Engine, with the owner's rules (2026-12-02): partial and total eclipses only, seen
 * from the place; a planet within 3° with both up in a dark sky. */
class EngineMoments(private val sky: Sky = EngineSky()) : NotableMoments {

    override fun between(place: Place?, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> {
        val start = from.toTime()
        val end = to.toTime()
        val moments = mutableListOf<NotableMoment>()
        // Whole calendar years (the year's closest and farthest), plus a lunation each side (nearest a solstice).
        val firstYear = LocalDate(from.toLocalDateTime(zone).year, 1, 1).atStartOfDayIn(zone).toTime()
        val afterLastYear = LocalDate(to.toLocalDateTime(zone).year + 1, 1, 1).atStartOfDayIn(zone).toTime()
        val fullMoons = fullMoons(firstYear.addDays(-HALF_LUNATION * 2), afterLastYear.addDays(HALF_LUNATION * 2))
        moments += newMoons(start, end)
        moments += fullMoonDistances(fullMoons, zone)
        if (place != null) {
            val observer = place.observer()
            moments += crescents(place, start, end)
            moments += seasonalFullMoons(fullMoons, north = place.latitude >= 0)
            moments += lunarEclipses(observer, start, end)
            moments += solarEclipses(observer, start, end)
            moments += planetMeetings(observer, start, end)
        }
        return moments.filter { it.at >= from && it.at < to }.sortedBy { it.at }
    }

    private fun newMoons(start: Time, end: Time): List<NotableMoment> =
        quarters(start, end, NEW).map { NotableMoment.NewMoon(it.toInstant()) }

    /** Night 1 of each month whose conjunction falls in the window. */
    private fun crescents(place: Place, start: Time, end: Time): List<NotableMoment> =
        quarters(start.addDays(-CRESCENT_LOOKBACK_DAYS), end, NEW).mapNotNull { conjunction ->
            val probe = conjunction.addDays(CRESCENT_PROBE_DAYS).toInstant()
            val night = sky.lunarNight(place, probe, MonthCount.Crescent)
                ?: return@mapNotNull null
            val sameMonth = abs(night.conjunction.toEpochMilliseconds() - conjunction.toInstant().toEpochMilliseconds())
            if (sameMonth < MILLIS_PER_HOUR) NotableMoment.Crescent(night.monthBegan, night.conjunction) else null
        }

    private fun fullMoons(start: Time, end: Time): List<Time> = quarters(start, end, FULL)

    /** The closest and the farthest full moon of each calendar year (in [zone]) the window touches. */
    private fun fullMoonDistances(fullMoons: List<Time>, zone: TimeZone): List<NotableMoment> =
        fullMoons.groupBy { it.toInstant().toLocalDateTime(zone).year }.values
            .filter { it.size >= MIN_FULL_MOONS_PER_YEAR } // the lunation margins are partial years: left out
            .flatMap { year ->
                val distances = year.map { it to geoMoon(it).length() * KM_PER_AU }
                val closest = distances.minBy { it.second }
                val farthest = distances.maxBy { it.second }
                listOf(
                    NotableMoment.FullMoonDistance(closest.first.toInstant(), closest.second, closest = true),
                    NotableMoment.FullMoonDistance(farthest.first.toInstant(), farthest.second, closest = false),
                )
            }

    /** The full moon nearest each winter solstice and each autumn equinox of the place's hemisphere. */
    private fun seasonalFullMoons(fullMoons: List<Time>, north: Boolean): List<NotableMoment> {
        if (fullMoons.isEmpty()) return emptyList()
        val years = fullMoons.map { it.toInstant().toLocalDateTime(TimeZone.UTC).year }.distinct().sorted()
        return years.flatMap { year ->
            val s = seasons(year)
            val winter = if (north) s.decemberSolstice else s.juneSolstice
            val autumn = if (north) s.septemberEquinox else s.marchEquinox
            listOfNotNull(
                nearest(fullMoons, winter)?.let { NotableMoment.WinterFullMoon(it.toInstant()) },
                nearest(fullMoons, autumn)?.let { NotableMoment.HarvestFullMoon(it.toInstant()) },
            )
        }
    }

    /** The full moon nearest [instant], if one lies within half a lunation of it. */
    private fun nearest(fullMoons: List<Time>, instant: Time): Time? =
        fullMoons.minBy { abs(it.ut - instant.ut) }.takeIf { abs(it.ut - instant.ut) <= HALF_LUNATION }

    override fun nextEclipses(place: Place, after: Instant): NextEclipses {
        val observer = place.observer()
        val start = after.toTime().addDays(-1.0)
        return NextEclipses(
            lunar = lunarEclipsesFrom(start).take(ECLIPSES_TO_TRY).mapNotNull { seenFrom(observer, it) }
                .firstOrNull { it.partialEnds > after },
            solar = solarEclipsesFrom(observer, start).take(ECLIPSES_TO_TRY).mapNotNull { seen(it) }
                .firstOrNull { it.ends > after },
        )
    }

    override fun nextHarvestFullMoon(place: Place, after: Instant): Instant {
        val year = after.toLocalDateTime(TimeZone.UTC).year
        return (year - 1..year + 2).firstNotNullOf { candidate ->
            val s = seasons(candidate)
            val autumn = if (place.latitude >= 0) s.septemberEquinox else s.marchEquinox
            val around = fullMoons(autumn.addDays(-HALF_LUNATION * 2), autumn.addDays(HALF_LUNATION * 2))
            nearest(around, autumn)?.toInstant()?.takeIf { it >= after }
        }
    }

    private fun lunarEclipses(observer: Observer, start: Time, end: Time): List<NotableMoment> =
        lunarEclipsesFrom(start.addDays(-1.0)).takeWhile { it.peak.ut < end.ut + 1.0 }
            .mapNotNull { seenFrom(observer, it) }.toList()

    private fun lunarEclipsesFrom(start: Time): Sequence<LunarEclipseInfo> =
        generateSequence(searchLunarEclipse(start)) { nextLunarEclipse(it.peak) }

    /** A partial or total eclipse of the moon with the moon up at the place during it; null for any other. */
    private fun seenFrom(observer: Observer, eclipse: LunarEclipseInfo): NotableMoment.LunarEclipse? {
        if (eclipse.kind != EclipseKind.Partial && eclipse.kind != EclipseKind.Total) return null
        val begins = eclipse.peak.addDays(-eclipse.sdPartial / MINUTES_PER_DAY)
        val ends = eclipse.peak.addDays(eclipse.sdPartial / MINUTES_PER_DAY)
        if (!moonUpDuring(observer, begins, ends)) return null
        val total = eclipse.kind == EclipseKind.Total
        return NotableMoment.LunarEclipse(
            at = eclipse.peak.toInstant(),
            total = total,
            partialBegins = begins.toInstant(),
            partialEnds = ends.toInstant(),
            totalBegins = if (total) eclipse.peak.offsetMinutes(-eclipse.sdTotal) else null,
            totalEnds = if (total) eclipse.peak.offsetMinutes(eclipse.sdTotal) else null,
            moonAtBegin = altitude(Body.Moon, observer, begins),
            moonAtPeak = altitude(Body.Moon, observer, eclipse.peak),
            moonAtEnd = altitude(Body.Moon, observer, ends),
        )
    }

    /** The moon above the horizon at some minute of the partial phase. */
    private fun moonUpDuring(observer: Observer, begins: Time, ends: Time): Boolean =
        generateSequence(begins) { it.addDays(1.0 / MINUTES_PER_DAY) }.takeWhile { it.ut <= ends.ut }
            .any { altitude(Body.Moon, observer, it) > 0 }

    private fun solarEclipses(observer: Observer, start: Time, end: Time): List<NotableMoment> =
        solarEclipsesFrom(observer, start.addDays(-1.0)).takeWhile { it.peak.time.ut < end.ut + 1.0 }
            .mapNotNull { seen(it) }.toList()

    private fun solarEclipsesFrom(observer: Observer, start: Time): Sequence<LocalSolarEclipseInfo> =
        generateSequence(searchLocalSolarEclipse(start, observer)) { nextLocalSolarEclipse(it.peak.time, observer) }

    /** An eclipse of the sun at the place with the sun up at a contact or at the peak; null for any other. */
    private fun seen(eclipse: LocalSolarEclipseInfo): NotableMoment.SolarEclipse? {
        if (listOf(eclipse.partialBegin, eclipse.peak, eclipse.partialEnd).none { it.altitude > 0 }) return null
        return NotableMoment.SolarEclipse(
            at = eclipse.peak.time.toInstant(),
            kind = when (eclipse.kind) {
                EclipseKind.Total -> SolarEclipseKind.Total
                EclipseKind.Annular -> SolarEclipseKind.Annular
                else -> SolarEclipseKind.Partial
            },
            obscuration = eclipse.obscuration,
            begins = eclipse.partialBegin.time.toInstant(),
            ends = eclipse.partialEnd.time.toInstant(),
            centralBegins = eclipse.totalBegin?.time?.toInstant(),
            centralEnds = eclipse.totalEnd?.time?.toInstant(),
        )
    }

    /**
     * Each night (sunset to sunrise), the closest the moon comes to each bright planet while both are above the
     * horizon and the sun is at least 6° below it, sampled every 10 minutes; kept when that is within 3°.
     */
    private fun planetMeetings(observer: Observer, start: Time, end: Time): List<NotableMoment> {
        val result = mutableListOf<NotableMoment>()
        var sunset = searchRiseSet(Body.Sun, observer, Direction.Set, start.addDays(-1.0), 2.0)
        while (sunset != null && sunset.ut < end.ut) {
            val sunrise = searchRiseSet(Body.Sun, observer, Direction.Rise, sunset, 1.0)
            if (sunrise != null) result += meetingsInNight(observer, sunset, sunrise)
            sunset = sunrise?.let { searchRiseSet(Body.Sun, observer, Direction.Set, it, 2.0) }
        }
        return result
    }

    private fun meetingsInNight(observer: Observer, sunset: Time, sunrise: Time): List<NotableMoment> =
        PLANETS.mapNotNull { (planet, body) ->
            // Cheap filter: skip the night unless the two are within reach (the moon's parallax is about 1°).
            val coarse = geoVector(Body.Moon, sunset, Aberration.Corrected)
                .angleWith(geoVector(body, sunset, Aberration.Corrected))
            if (coarse > MEETING_DEGREES + COARSE_MARGIN_DEGREES) return@mapNotNull null
            val (time, separation) = closestVisible(observer, body, sunset, sunrise) ?: return@mapNotNull null
            NotableMoment.MoonNearPlanet(time.toInstant(), planet, separation).takeIf { separation <= MEETING_DEGREES }
        }

    private fun closestVisible(observer: Observer, body: Body, from: Time, to: Time): Pair<Time, Double>? =
        generateSequence(from) { it.addDays(MEETING_STEP_MINUTES / MINUTES_PER_DAY) }.takeWhile { it.ut <= to.ut }
            .filter { altitude(Body.Sun, observer, it) <= DARK_SKY && altitude(Body.Moon, observer, it) > 0 }
            .filter { altitude(body, observer, it) > 0 }
            .map { it to separation(observer, body, it) }
            .minByOrNull { it.second }

    /** The angle between the moon and [body] as seen from the place (topocentric, so the moon's parallax counts). */
    private fun separation(observer: Observer, body: Body, time: Time): Double {
        val moon = equator(Body.Moon, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val other = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        return moon.vec.angleWith(other.vec)
    }

    private fun altitude(body: Body, observer: Observer, time: Time): Double = horizontal(body, observer, time).altitude

    private fun quarters(start: Time, end: Time, quarter: Int): List<Time> {
        val result = mutableListOf<Time>()
        var info = searchMoonQuarter(start)
        while (info.time.ut < end.ut) {
            if (info.quarter == quarter) result += info.time
            info = nextMoonQuarter(info)
        }
        return result
    }

    private fun Time.offsetMinutes(minutes: Double) = addDays(minutes / MINUTES_PER_DAY).toInstant()

    private companion object {
        const val NEW = 0
        const val FULL = 2
        const val MEETING_DEGREES = 3.0
        const val COARSE_MARGIN_DEGREES = 10.0 // the moon moves up to ~9° in a long night, plus ~1° of parallax
        const val MEETING_STEP_MINUTES = 10.0
        const val DARK_SKY = -6.0
        const val MINUTES_PER_DAY = 1440.0
        const val HALF_LUNATION = 14.8
        const val MIN_FULL_MOONS_PER_YEAR = 12
        const val CRESCENT_LOOKBACK_DAYS = 5.0
        const val CRESCENT_PROBE_DAYS = 5.0
        const val MILLIS_PER_HOUR = 3_600_000L
        const val ECLIPSES_TO_TRY = 200 // far more than any place waits for one it can see
        val PLANETS = listOf(
            Planet.Mercury to Body.Mercury,
            Planet.Venus to Body.Venus,
            Planet.Mars to Body.Mars,
            Planet.Jupiter to Body.Jupiter,
            Planet.Saturn to Body.Saturn,
        )
    }
}
