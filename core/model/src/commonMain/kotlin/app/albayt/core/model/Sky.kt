package app.albayt.core.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Where the sky is computed for: the user's approximate location or chosen city (docs/specs/screens.md §2, §12). */
data class Place(val latitude: Double, val longitude: Double, val elevationMeters: Double = 0.0)

/** The eight phases, each 45° of the moon's elongation from the sun, centred on new, quarters and full. */
enum class MoonPhaseName {
    New, WaxingCrescent, FirstQuarter, WaxingGibbous, Full, WaningGibbous, LastQuarter, WaningCrescent,
}

/**
 * The moon at an instant, the same everywhere on Earth: [phaseAngle] is its ecliptic elongation from the sun
 * (0 new, 90 first quarter, 180 full, 270 last quarter), [litFraction] 0..1, [distanceKm] from Earth's centre.
 */
data class MoonState(
    val at: Instant,
    val phaseAngle: Double,
    val phase: MoonPhaseName,
    val litFraction: Double,
    val distanceKm: Double,
)

/** A rise or set: when, and the compass direction (degrees from north, clockwise). */
data class HorizonEvent(val time: Instant, val azimuth: Double)

/** The highest point: when, and how high (degrees above the horizon). */
data class Culmination(val time: Instant, val altitude: Double)

/** The moon over a local day at a place. Any event can be missing: the moon skips a rise or set about once a month. */
data class MoonDay(val date: LocalDate, val rise: HorizonEvent?, val set: HorizonEvent?, val highest: Culmination?)

/**
 * The sun over a local day at a place, with the three twilights' start (morning) and end (evening): civil (−6°),
 * nautical (−12°), astronomical (−18°). Missing where the sun or the twilight does not reach that point (high
 * latitudes).
 */
data class SunDay(
    val date: LocalDate,
    val sunrise: HorizonEvent?,
    val sunset: HorizonEvent?,
    val noon: Culmination?,
    val civilDawn: Instant?,
    val civilDusk: Instant?,
    val nauticalDawn: Instant?,
    val nauticalDusk: Instant?,
    val astronomicalDawn: Instant?,
    val astronomicalDusk: Instant?,
)

/**
 * «الليلة n» (DESIGN DECISIONS #6): night 1 is the first evening after the conjunction on which the moon sets after
 * the sun at the place; each night begins at sunset. [began] is this night's sunset, [monthBegan] night 1's.
 */
data class LunarNight(val number: Int, val began: Instant, val monthBegan: Instant, val conjunction: Instant)

/** Where a body stands in the sky from a place: compass direction (degrees from north, clockwise) and height. */
data class SkyPosition(val time: Instant, val azimuth: Double, val altitude: Double)

/** The sixteen compass points, for «من اتجاه ٦٨° (شرق الشمال الشرقي)»; the words come from the app's strings. */
enum class CompassPoint {
    N, NNE, NE, ENE, E, ESE, SE, SSE, S, SSW, SW, WSW, W, WNW, NW, NNW;

    companion object {
        private const val POINTS = 16
        private const val TURN = 360.0
        private const val HALF_POINT = 0.5

        /** The point an azimuth falls in; each point covers 22.5°, centred on its direction. */
        fun of(azimuth: Double): CompassPoint {
            val normalised = ((azimuth % TURN) + TURN) % TURN
            return entries[((normalised / (TURN / POINTS)) + HALF_POINT).toInt() % POINTS]
        }
    }
}

/**
 * The moon's passage across the sky («مسار القمر الليلة»): the one it is on now, or the next if it is below the
 * horizon. [points] run from rise to set at a fixed step, rise and set included. [riseAngle] is the angle between the
 * path and the horizon at rise, in degrees. Missing pieces where the moon does not rise or set (high latitudes).
 */
data class MoonPath(
    val rise: HorizonEvent?,
    val set: HorizonEvent?,
    val highest: Culmination?,
    val riseAngle: Double?,
    val points: List<SkyPosition>,
)

/** One night of a lunar month: its number, the sunset it begins at, and the moon then. */
data class MonthNight(val number: Int, val began: Instant, val litFraction: Double, val phase: MoonPhaseName)

/** The lunar month a moment falls in, by «الليلة n»: every night from night 1 to the night before next month's 1. */
data class LunarMonth(val conjunction: Instant, val nextConjunction: Instant, val nights: List<MonthNight>)

/** A moonrise and how much later it comes than the one before (minutes beyond a day): the nightly delay bars. */
data class RiseDelay(val rise: HorizonEvent, val delayMinutes: Double)

/** The bright planets for «اقتران القمر بكوكب». */
enum class Planet { Mercury, Venus, Mars, Jupiter, Saturn }

enum class SolarEclipseKind { Partial, Annular, Total }

/** «لحظات مميزة» (docs/specs/screens.md §2). [at] is when the moment is shown in time order. */
sealed interface NotableMoment {
    val at: Instant

    /** ليلة المحاق: the conjunction. */
    data class NewMoon(override val at: Instant) : NotableMoment

    /** ليلة الهلال: night 1 of the month at the place; [at] is its sunset. */
    data class Crescent(override val at: Instant, val conjunction: Instant) : NotableMoment

    /** بدر الشتاء: the full moon nearest the winter solstice of the place's hemisphere. */
    data class WinterFullMoon(override val at: Instant) : NotableMoment

    /** بدر الحصاد: the full moon nearest the autumn equinox of the place's hemisphere. */
    data class HarvestFullMoon(override val at: Instant) : NotableMoment

    /** أقرب بدر / أبعد بدر of a calendar year. */
    data class FullMoonDistance(override val at: Instant, val distanceKm: Double, val closest: Boolean) : NotableMoment

    /** خسوف القمر, partial or total, with the moon above the horizon at the place during it. [at] is the peak. */
    data class LunarEclipse(
        override val at: Instant,
        val total: Boolean,
        val partialBegins: Instant,
        val partialEnds: Instant,
        val totalBegins: Instant?,
        val totalEnds: Instant?,
    ) : NotableMoment

    /** كسوف الشمس seen from the place, with the sun above the horizon during it. [at] is the peak there. */
    data class SolarEclipse(
        override val at: Instant,
        val kind: SolarEclipseKind,
        val obscuration: Double,
        val begins: Instant,
        val ends: Instant,
        val centralBegins: Instant?,
        val centralEnds: Instant?,
    ) : NotableMoment

    /** اقتران القمر بكوكب: within 3°, both up in a dark sky at the place; [at] is the closest visible moment. */
    data class MoonNearPlanet(override val at: Instant, val planet: Planet, val separation: Double) : NotableMoment
}

/** A country of the city list: its Arabic name (always present) and its Latin one. */
data class Country(val code: String, val name: String, val latinName: String)

/**
 * A place from the offline city list (GeoNames, 15,000 people or more; owner, 2026-12-02). [name] is the Arabic name
 * where GeoNames has one, otherwise the usual Latin name ([hasArabicName] says which); [region] is the province or
 * state in the same way. [timeZone] is an IANA id.
 */
data class City(
    val id: Long,
    val name: String,
    val latinName: String,
    val hasArabicName: Boolean,
    val country: Country,
    val region: String?,
    val place: Place,
    val timeZone: String,
)
