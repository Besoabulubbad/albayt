package app.albayt.core.model

import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.days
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
 * How the nights of a month are counted. Each night begins at sunset either way; what differs is which evening is
 * night 1.
 */
enum class MonthCount {
    /** The app's own: night 1 is the first evening after the conjunction on which the moon sets after the sun. */
    Crescent,

    /** The person's choice: night 1 begins at the first sunset after the moment the moon is fullest. */
    FullMoon,
}

/**
 * «الليلة n» (ADR 0046). By the app's own count night 1 is the first evening after the conjunction on
 * which the moon sets after the sun at the place; by the count from the full moon ([MonthCount.FullMoon]) it is the
 * first night after the moon is fullest. Each night begins at sunset. [began] is this night's sunset, [monthBegan]
 * night 1's. [conjunction] is the one this month follows, or, counted from the full moon, the one before that full
 * moon.
 *
 * **The month's name is by its order in the year** (owner, 24 December 2026: «ذو الحجة ترتيبه ١٢» as December): the
 * twelve names are tied to the twelve months of the common calendar, محرم to January and ذو الحجة to December, and a
 * month takes the name of the calendar month its middle falls in ([named], which the engine gives). This is not
 * the Islamic calendar, whose months move through the seasons: by that calendar the night the board draws, 23
 * December 2026, is in رجب, and here it is in ذو الحجة. The pages say so in one line.
 */
data class LunarNight(
    val number: Int,
    val began: Instant,
    val monthBegan: Instant,
    val conjunction: Instant,
    val named: HijriMonth? = null,
) {
    /** The name the month goes by ([named]); where none was given, the Islamic calendar's month of [conjunction]. */
    val month: HijriMonth get() = named ?: HijriMonth.of(conjunction)
}

/**
 * The twelve months of the lunar year by their known names, with no year (design v10, H4 and H5); the words come from
 * the app's strings. In the app a month is named by its order in the common year ([byOrder]); [of] is the Islamic
 * calendar's own month for a conjunction, which the app no longer shows (owner, 24 December 2026).
 */
enum class HijriMonth {
    Muharram, Safar, RabiAlAwwal, RabiAlThani, JumadaAlUla, JumadaAlAkhira,
    Rajab, Shaban, Ramadan, Shawwal, DhuAlQadah, DhuAlHijjah;

    companion object {
        // The conjunction of 6 January 2000, 18:14 UTC (US Naval Observatory); the month after it was Shawwal.
        private val KNOWN_CONJUNCTION = Instant.fromEpochSeconds(947_182_440)
        private val KNOWN_MONTH = Shawwal

        // The mean length of a lunation. A true conjunction is never more than about 15 hours from the mean one, so
        // rounding to whole lunations is safe for thousands of years either side.
        private val LUNATION = 29.530588861.days

        /** The name tied to the month of the common calendar numbered [commonMonth], 1 for January: محرم … ذو الحجة. */
        fun byOrder(commonMonth: Int): HijriMonth = entries[(commonMonth - 1).mod(entries.size)]

        /** The month that follows the conjunction at [conjunction], counted in whole lunations from a known one. */
        fun of(conjunction: Instant): HijriMonth {
            val lunations = ((conjunction - KNOWN_CONJUNCTION) / LUNATION).roundToLong()
            return entries[(KNOWN_MONTH.ordinal + lunations).mod(entries.size)]
        }
    }
}

/** Where a body stands in the sky from a place: compass direction (degrees from north, clockwise) and height. */
data class SkyPosition(val time: Instant, val azimuth: Double, val altitude: Double)

/**
 * The sixteen compass points; the words come from the app's strings. Design v10 says a direction in the eight plain
 * ones, with its degrees ([ofEight]).
 */
enum class CompassPoint {
    N, NNE, NE, ENE, E, ESE, SE, SSE, S, SSW, SW, WSW, W, WNW, NW, NNW;

    companion object {
        private const val POINTS = 16
        private const val PLAIN_POINTS = 8
        private const val TURN = 360.0
        private const val HALF_POINT = 0.5

        /** The point an azimuth falls in; each point covers 22.5°, centred on its direction. */
        fun of(azimuth: Double): CompassPoint {
            val normalised = ((azimuth % TURN) + TURN) % TURN
            return entries[((normalised / (TURN / POINTS)) + HALF_POINT).toInt() % POINTS]
        }

        /**
         * The one of the eight plain points (N, NE, E, SE, S, SW, W, NW) an azimuth falls in, each covering 45°
         * centred on its direction: design v10 says a direction in eight names, «الشمال الشرقي ، ٥٧°».
         */
        fun ofEight(azimuth: Double): CompassPoint {
            val normalised = ((azimuth % TURN) + TURN) % TURN
            val plain = ((normalised / (TURN / PLAIN_POINTS)) + HALF_POINT).toInt() % PLAIN_POINTS
            return entries[plain * (POINTS / PLAIN_POINTS)]
        }
    }
}

/**
 * A body's passage across the sky from rise to set («مسار القمر الليلة», and the sun's beside it on H8): the one it is
 * on now, or the next if it is below the horizon. [points] run from rise to set at a fixed step, rise and set
 * included. [riseAngle] is the angle between the path and the horizon at rise, in degrees.
 *
 * At high latitudes a body can stay up or down for days. Where it is up with no rise in the two days before, [rise] is
 * null and [points] begin at the moment asked; with no set in the two days after, [set] is null and they run on for a
 * day past that moment. Where it does not come up within two days, [points] are empty and everything else is null.
 */
data class SkyPath(
    val rise: HorizonEvent?,
    val set: HorizonEvent?,
    val highest: Culmination?,
    val riseAngle: Double?,
    val points: List<SkyPosition>,
)

/**
 * A stretch of a window of time through which a body is above the horizon, for the line of a day on H8 («متى يظهر
 * كلٌّ منهما»). [rise] is null when the body was already up as the window opened, [set] when it is still up as the
 * window closes; [from] and [until] never leave the window.
 */
data class UpSpan(val from: Instant, val until: Instant, val rise: HorizonEvent?, val set: HorizonEvent?)

/**
 * One night of a lunar month: its number, the sunset it begins at, and the moon then. [phaseAngle] is the moon's
 * elongation from the sun at that sunset (under 180 the moon is growing), which with [litFraction] draws its shape.
 */
data class MonthNight(
    val number: Int,
    val began: Instant,
    val litFraction: Double,
    val phase: MoonPhaseName,
    val phaseAngle: Double,
)

/**
 * The lunar month a moment falls in, by «الليلة n»: every night from night 1 to the night before next month's 1, and
 * the moments its moon is half lit, full, and half lit again. [ends] is the sunset that begins the next month's
 * night 1, the evening of the next crescent; [nextConjunction] falls in the last night or the one before it.
 *
 * Counted from the full moon ([MonthCount.FullMoon]) the month runs from the night after one full moon to the night
 * of the next: [fullMoon] is that next one, in the last night; [lastQuarter], [nextConjunction] and [firstQuarter]
 * follow each other inside the month; and [ends] is the first sunset after [fullMoon].
 *
 * [crescent] is the sunset that begins the night of the crescent: night 1 by the app's own count (and then it may
 * be left null), a night in the middle of the month counted from the full moon.
 */
data class LunarMonth(
    val conjunction: Instant,
    val nextConjunction: Instant,
    val nights: List<MonthNight>,
    val ends: Instant,
    val firstQuarter: Instant,
    val fullMoon: Instant,
    val lastQuarter: Instant,
    val crescent: Instant? = null,
    val named: HijriMonth? = null,
) {
    /** The name the month goes by, as [LunarNight.month]. */
    val month: HijriMonth get() = named ?: HijriMonth.of(conjunction)

    /** The night [instant] falls in (a night runs from its sunset to the next), or null outside this month. */
    fun nightAt(instant: Instant): MonthNight? =
        if (instant >= ends) null else nights.lastOrNull { it.began <= instant }
}

/** A moonrise and how much later it comes than the one before (minutes beyond a day): the nightly delay bars. */
data class RiseDelay(val rise: HorizonEvent, val delayMinutes: Double)

/**
 * The moon in one night's dark hours, from the night's sunset ([began]) to the sunrise after it ([darkEnds]): the rise
 * and the set of the passage seen in them, as H5's card shows a night. [seen] is false on a night the moon is never up
 * in the dark, and then both are null. Either can also be null at high latitudes, where the moon stays up for days.
 */
data class NightMoon(
    val began: Instant,
    val darkEnds: Instant,
    val rise: HorizonEvent?,
    val set: HorizonEvent?,
    val seen: Boolean,
)

/**
 * One night's moonrise for the nightly-delay bars of H8: the rise of the moon seen in that [night]'s dark hours,
 * how many minutes later it came than the moonrise before it ([delayMinutes], beyond a day), and how long after the
 * night's sunset ([afterSunsetMinutes], negative when the moon rose first). All three are null on a night the moon is
 * not seen, or has no rise.
 */
data class NightRise(
    val night: LunarNight,
    val rise: HorizonEvent?,
    val delayMinutes: Double?,
    val afterSunsetMinutes: Double?,
)

/**
 * The western horizon at one sunset, for the crescent's page (H6). [altitude] is the moon's height as seen at that
 * moment; [azimuthFromSunset] is how far the moon stands from the point the sun sets at, in degrees along the
 * horizon, negative to its left for a person facing it. [lagMinutes] is how long the moon stays after the sun,
 * negative when it sets first; it and [moonset] are null where the moon does not set within six hours of the sun.
 * [litFraction] is as [MoonState.litFraction]. [ageHours] is the time since the conjunction, negative before it.
 * [tilt] is the way the lit edge faces, in degrees clockwise from straight up as the person sees it: 90 is to the
 * right, 180 straight down.
 */
data class CrescentEvening(
    val sunset: HorizonEvent,
    val moonset: HorizonEvent?,
    val lagMinutes: Double?,
    val altitude: Double,
    val azimuthFromSunset: Double,
    val litFraction: Double,
    val ageHours: Double,
    val tilt: Double,
)

/**
 * The next first night («الهلال القادم»): the [conjunction] it follows, the evening that is night 1 by the rule
 * ([first]: the first evening after the conjunction on which the moon sets after the sun), and the evenings
 * [before] and [after] it, so the page can show why the one is not night 1 and what the other promises.
 */
data class NextCrescent(
    val conjunction: Instant,
    val before: CrescentEvening,
    val first: CrescentEvening,
    val after: CrescentEvening,
    val named: HijriMonth? = null,
) {
    /** The name of the month this crescent begins, as [LunarNight.month] names months. */
    val month: HijriMonth get() = named ?: HijriMonth.of(conjunction)
}

/**
 * The thirteen star groups the sun's road passes through, by the sky's agreed borders (design v10, H9), in the order
 * the sun and the moon travel them; the words come from the app's strings.
 */
enum class StarGroup {
    Aries, Taurus, Gemini, Cancer, Leo, Virgo, Libra, Scorpius, Ophiuchus, Sagittarius, Capricornus, Aquarius, Pisces,
}

/** The nine bright stars near the road that H9 draws as dots, in the order the moon passes them. */
enum class RoadStar { Alcyone, Aldebaran, Elnath, Alhena, Castor, Pollux, Regulus, Spica, Antares }

/**
 * The part of the road inside one star group: the sun enters it at [from] and leaves it at [to], in degrees along the
 * road. The stretch that passes 360° has a [to] smaller than its [from].
 */
data class RoadStretch(val group: StarGroup, val from: Double, val to: Double)

/**
 * Where a body stands along the road. [longitude] is measured along the road in degrees (0 to 360, eastward, from
 * the March equinox of the day) and [latitude] is how far off the road it is, north positive. [stretch] is the part
 * of the road it stands over, which is where H9's strip draws it. [group] is the star group whose borders hold the
 * body itself, or null when that is none of the thirteen.
 *
 * For the sun the two are always the same. The moon strays up to 5° off the road, and the borders are not square to
 * it: about one night in fifteen it is inside a neighbouring group of the thirteen, and one in twenty-five inside a
 * group that is not on the road at all (Cetus, Sextans, Orion or Auriga).
 */
data class RoadPosition(val longitude: Double, val latitude: Double, val stretch: StarGroup, val group: StarGroup?)

/** A bright star's place along the road, as [RoadPosition]'s. */
data class StarOnRoad(val star: RoadStar, val longitude: Double, val latitude: Double)

/** The bright star nearest the moon and the angle between them, in degrees. */
data class NearStar(val star: RoadStar, val separation: Double)

/**
 * «طريقه بين النجوم» (H9): the thirteen stretches of the road, the nine bright stars near it, where the sun and the
 * moon are on it, and the bright star nearest the moon. The moon's elongation from the sun along the road is
 * [MoonState.phaseAngle].
 */
data class Road(
    val stretches: List<RoadStretch>,
    val stars: List<StarOnRoad>,
    val sun: RoadPosition,
    val moon: RoadPosition,
    val nearestStar: NearStar,
)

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

    /**
     * خسوف القمر, partial or total, with the moon above the horizon at the place during it. [at] is the peak.
     * [moonAtBegin], [moonAtPeak] and [moonAtEnd] are the moon's height at the place, in degrees as seen, when the
     * partial phase begins, at the peak and when it ends: below zero it is not up, and a falling height near zero is
     * a moon that sets as the eclipse goes on («والقمر يغرب»).
     */
    data class LunarEclipse(
        override val at: Instant,
        val total: Boolean,
        val partialBegins: Instant,
        val partialEnds: Instant,
        val totalBegins: Instant?,
        val totalEnds: Instant?,
        val moonAtBegin: Double,
        val moonAtPeak: Double,
        val moonAtEnd: Double,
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

/**
 * The next eclipse of the moon and the next of the sun that can be seen from a place, however far ahead: H10 always
 * lists them, also when they fall after its twelve months.
 */
data class NextEclipses(val lunar: NotableMoment.LunarEclipse?, val solar: NotableMoment.SolarEclipse?)

/** A country of the city list: its Arabic name (always present) and its Latin one. */
data class Country(val code: String, val name: String, val latinName: String)

/**
 * A place from the offline city list (GeoNames, 15,000 people or more; owner, 2026-12-02). [name] is the Arabic name
 * where GeoNames has one, otherwise the usual Latin name ([hasArabicName] says which); [region] is the province or
 * state in the same way, and [latinRegion] its Latin name. [timeZone] is an IANA id.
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
    val latinRegion: String? = null,
)
