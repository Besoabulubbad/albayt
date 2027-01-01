package app.albayt.feature.moon

import app.albayt.core.domain.MoonOverCity
import app.albayt.core.domain.MoonTonight
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.Culmination
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPosition
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * The board's own evening (design v10 H4): Amman, Wednesday 23 December 2026, at 9:40 in the evening. Every number
 * here is what `core:astronomy` gives for that moment, so the pictures can be read against the board's.
 */
internal object BoardEvening {
    val jordan = Country("JO", "الأردن", "Jordan")
    val amman = city(250441, "عمّان", jordan, Place(31.955, 35.945), "Asia/Amman")
    val zone = TimeZone.of("Asia/Amman")

    val at: Instant = Instant.parse("2026-12-23T18:40:00Z")
    val rise = HorizonEvent(Instant.parse("2026-12-23T13:49:06.796Z"), azimuth = 57.007)
    val highest = Culmination(Instant.parse("2026-12-23T21:24:53.280Z"), altitude = 85.442)
    val set = HorizonEvent(Instant.parse("2026-12-24T04:58:50.311Z"), azimuth = 302.366)
    val night = LunarNight(
        number = 15,
        began = Instant.parse("2026-12-23T14:37:03.291Z"),
        monthBegan = Instant.parse("2026-12-09T14:33:00Z"),
        conjunction = Instant.parse("2026-12-09T00:52:31.284Z"),
    )

    val overAmman = MoonOverCity(
        city = amman,
        zone = zone,
        night = night,
        up = true,
        now = SkyPosition(at, azimuth = 87.0, altitude = 55.2),
        rise = rise,
        highest = highest,
        set = set,
    )

    /** The full moon of that evening: the winter one, and the closest of the year. */
    val moon = MoonTonight(
        phase = MoonPhaseName.Full,
        litFraction = 0.9974,
        waxing = true,
        distanceKm = 356_980.0,
        stand = MoonStand(north = 288.979, light = 329.635),
    )

    val tonight = moon.copy(sky = overAmman)
}

/** A city of the list with an Arabic name, as most of the list's are. */
internal fun city(
    id: Long,
    name: String,
    country: Country,
    place: Place,
    zone: String,
    latinName: String = LATIN_NAMES[name] ?: name,
) =
    City(id, name, latinName = latinName, hasArabicName = true, country, region = null, place, zone)

private val LATIN_NAMES = mapOf(
    "عمّان" to "Amman",
    "زرقاء" to "Zarqa",
    "إربد" to "Irbid",
    "سيدني" to "Sydney",
    "ترومسو" to "Tromsø",
)
