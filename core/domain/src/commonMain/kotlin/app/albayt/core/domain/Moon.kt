package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.CityHow
import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.StarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.Culmination
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.SkyStar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * The city the moon's times are computed for (design v10 H4b). It is kept on this device, as its number in the app's
 * own city list, and is never sent anywhere. The person's position is not kept at all: «استخدم موقعي التقريبي» only
 * finds the nearest city of the list.
 */
class CityChoice(
    private val preferences: PreferencesRepository,
    private val cities: CityRepository,
    private val clock: AppClock,
    private val analytics: Analytics? = null,
) {
    /** The chosen city; null until one is chosen, or if the list no longer has it. */
    val city: Flow<City?> = preferences.observe(CITY).map { kept -> kept?.toLongOrNull()?.let { cities.byId(it) } }

    /** Whether the person chose a city that an update of the list no longer has. It is so until they choose another. */
    val gone: Flow<Boolean> = preferences.observe(CITY)
        .map { kept -> kept != null && kept.toLongOrNull()?.let { cities.byId(it) } == null }

    /**
     * Keeps [city]. What is counted is only how it was chosen, from the list or by the phone's approximate place
     * ([byPlace]); never which city (tracking plan, rule 4).
     */
    suspend fun choose(city: City, byPlace: Boolean = false) {
        preferences.put(CITY, city.id.toString())
        analytics?.log(AnalyticsEvent.MoonCity(if (byPlace) CityHow.Approximate else CityHow.List))
    }

    /**
     * What is offered before anything is typed: the largest cities of the phone's own time zone, which says roughly
     * where the person is without asking for anything; the largest of the whole list where it has none there.
     */
    suspend fun offered(): List<City> = cities.largest(clock.timeZone.id, OFFERED)

    /** Cities whose Arabic or Latin name matches [query], best first; the whole list is searched. */
    suspend fun search(query: String): List<City> = cities.search(query, FOUND)

    /** The city of the list nearest an approximate position. */
    suspend fun nearest(latitude: Double, longitude: Double): City = cities.nearest(latitude, longitude)

    private companion object {
        const val CITY = "moon.city"
        const val OFFERED = 12
        const val FOUND = 30
    }
}

/**
 * Tonight's moon for the Moon page (design v10 H4). The phase, the lit part and the distance are the same everywhere;
 * [stand] is how it leans for whoever looks at it, and [sky] is everything else that depends on the place, null until
 * a city is chosen.
 */
data class MoonTonight(
    val phase: MoonPhaseName,
    val litFraction: Double,
    val waxing: Boolean,
    val distanceKm: Double,
    val stand: MoonStand,
    val sky: MoonOverCity? = null,
)

/**
 * The moon over [city] at this moment.
 *
 * - [night] is «الليلة n» with its month, or null where the rule cannot place it (the sun does not set there).
 * - [up] says whether the moon is above the horizon, by the same rise and set the times come from.
 * - [now] is where it stands: its direction and its height.
 * - [rise], [highest] and [set] are those of the passage it is on, or of the next one while it is down. Near the
 *   poles any of them can be missing; where the moon does not come up within two days all three are.
 * - Times are shown in [zone], the city's own time.
 */
data class MoonOverCity(
    val city: City,
    val zone: TimeZone,
    val night: LunarNight?,
    val up: Boolean,
    val now: SkyPosition,
    val rise: HorizonEvent?,
    val highest: Culmination?,
    val set: HorizonEvent?,
) {
    /** South of the equator a moon that is drawn upright, as on the widget, is turned round. */
    val southernSky: Boolean get() = city.place.latitude < 0
}

/** The stars around the moon now, seen from the chosen city or from none ([StarsRepository]). */
class GetStarsAroundMoon(private val stars: StarsRepository, private val clock: AppClock) {
    suspend operator fun invoke(city: City?): List<SkyStar> = stars.aroundMoon(city?.place, clock.now())
}

/** Computes [MoonTonight] on the device, for the chosen city or for none. */
class GetMoonTonight(private val sky: SkyRepository, private val clock: AppClock) {

    operator fun invoke(city: City?): MoonTonight {
        val now = clock.now()
        val moon = sky.moon(now)
        return MoonTonight(
            phase = moon.phase,
            litFraction = moon.litFraction,
            waxing = moon.phaseAngle < HALF_TURN,
            distanceKm = moon.distanceKm,
            stand = sky.moonStand(city?.place, now),
            sky = city?.let { over(it, now) },
        )
    }

    private fun over(city: City, now: Instant): MoonOverCity {
        val path = sky.moonPath(city.place, now)
        return MoonOverCity(
            city = city,
            zone = city.zone(clock),
            night = sky.lunarNight(city.place, now),
            // Up when the passage has begun: the path is the next one while the moon is down.
            up = path.points.isNotEmpty() && path.rise.let { it == null || it.time <= now },
            now = sky.moonPosition(city.place, now),
            rise = path.rise,
            highest = path.highest,
            set = path.set,
        )
    }

    private companion object {
        const val HALF_TURN = 180.0
    }
}

/** The city's own time zone; the phone's where the phone does not know the city's. */
internal fun City.zone(clock: AppClock): TimeZone = try {
    TimeZone.of(timeZone)
} catch (_: IllegalTimeZoneException) {
    clock.timeZone
}
