package app.albayt.feature.moon

import app.albayt.core.model.Country
import app.albayt.core.model.Culmination
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPosition
import app.albayt.core.testing.SnapshotCase
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * The Moon page, tonight (design v10 H4), and its city sheet (H4b), in their states. The page is always dark, so
 * the light and the dark pictures are the same page. At 100, 130 and 200 %, also at 320 dp.
 *
 * `moon` is the board's own evening, to be read against the board: Amman, 23 December 2026.
 */
internal val moonSnapshots = listOf(
    SnapshotCase("moon", fullMatrix = true) { MoonScreen(MoonUiState(BoardEvening.tonight), {}) },
    SnapshotCase("moon_noCity") { MoonScreen(MoonUiState(BoardEvening.moon), {}) },
    SnapshotCase("moon_down") { MoonScreen(MoonUiState(morning), {}) },
    SnapshotCase("moon_crescentInTheSouth") { MoonScreen(MoonUiState(crescentOverSydney), {}) },
    SnapshotCase("moon_neverSets") { MoonScreen(MoonUiState(neverSets), {}) },
    SnapshotCase("moon_doesNotRise") { MoonScreen(MoonUiState(doesNotRise), {}) },
    SnapshotCase("moon_beforeTheMoon") { MoonScreen(MoonUiState(), {}) },
    SnapshotCase("moon_cities", fullMatrix = true) {
        MoonScreen(MoonUiState(BoardEvening.moon, CitySheet(cities = offered, searching = false)), {})
    },
    SnapshotCase("moon_cities_search") {
        MoonScreen(MoonUiState(BoardEvening.tonight, CitySheet("الزرقاء", found, searching = false)), {})
    },
    SnapshotCase("moon_cities_none") {
        MoonScreen(MoonUiState(BoardEvening.tonight, CitySheet("قققق", searching = false)), {})
    },
    SnapshotCase("moon_cities_locating") {
        val sheet = CitySheet(cities = offered, searching = false, locating = true)
        MoonScreen(MoonUiState(BoardEvening.moon, sheet), {}, reducedMotion = true)
    },
    SnapshotCase("moon_cities_noLocation") {
        MoonScreen(
            MoonUiState(BoardEvening.moon, CitySheet(cities = offered, searching = false, noLocation = true)),
            {},
        )
    },
)

/** The morning of the same day: the moon has set, and the page tells its next rise. */
private val morning = BoardEvening.moon.copy(
    litFraction = 0.9903,
    distanceKm = 357_696.0,
    sky = BoardEvening.overAmman.copy(
        night = BoardEvening.night.copy(number = 14),
        up = false,
        now = SkyPosition(Instant.parse("2026-12-23T08:00:00Z"), azimuth = 347.6, altitude = -29.8),
    ),
)

private val australia = Country("AU", "أستراليا", "Australia")
private val sydney = city(2147714, "سيدني", australia, Place(-33.868, 151.207), "Australia/Sydney")

/** A young crescent seen south of the equator: lit on the left, and its times in Sydney's own time. */
private val crescentOverSydney = BoardEvening.moon.copy(
    phase = MoonPhaseName.WaxingCrescent,
    litFraction = 0.118,
    distanceKm = 401_240.0,
    sky = BoardEvening.overAmman.copy(
        city = sydney,
        zone = TimeZone.of("Australia/Sydney"),
        night = BoardEvening.night.copy(number = 4),
        now = SkyPosition(BoardEvening.at, azimuth = 291.0, altitude = 12.4),
        rise = HorizonEvent(Instant.parse("2026-12-12T20:31:00Z"), azimuth = 118.2),
        highest = Culmination(Instant.parse("2026-12-13T03:42:00Z"), altitude = 78.9),
        set = HorizonEvent(Instant.parse("2026-12-13T10:52:00Z"), azimuth = 241.6),
    ),
)

private val norway = Country("NO", "النرويج", "Norway")
private val tromso = city(3133895, "ترومسو", norway, Place(69.649, 18.955), "Europe/Oslo")

/** Far in the north in winter: the moon stays up for days, and the sun does not set, so no night is counted. */
private val neverSets = BoardEvening.moon.copy(
    sky = BoardEvening.overAmman.copy(
        city = tromso,
        zone = TimeZone.of("Europe/Oslo"),
        night = null,
        now = SkyPosition(BoardEvening.at, azimuth = 143.0, altitude = 31.0),
        rise = null,
        highest = Culmination(Instant.parse("2026-12-23T23:12:00Z"), altitude = 44.6),
        set = null,
    ),
)

/** The same place two weeks on: the moon does not come up at all. */
private val doesNotRise = BoardEvening.moon.copy(
    phase = MoonPhaseName.New,
    litFraction = 0.004,
    waxing = false,
    distanceKm = 405_910.0,
    sky = BoardEvening.overAmman.copy(
        city = tromso,
        zone = TimeZone.of("Europe/Oslo"),
        night = null,
        up = false,
        now = SkyPosition(BoardEvening.at, azimuth = 201.0, altitude = -8.3),
        rise = null,
        highest = null,
        set = null,
    ),
)

/** What a phone in Jordan is offered before typing: the largest cities of its own time zone. */
private val offered = listOf(
    BoardEvening.amman,
    city(250090, "زرقاء", BoardEvening.jordan, Place(32.073, 36.088), "Asia/Amman"),
    city(248946, "إربد", BoardEvening.jordan, Place(32.556, 35.850), "Asia/Amman"),
    city(7838895, "الرصيفة", BoardEvening.jordan, Place(32.018, 36.046), "Asia/Amman"),
    city(250336, "الرمثا", BoardEvening.jordan, Place(32.559, 36.008), "Asia/Amman"),
    city(248923, "جرش", BoardEvening.jordan, Place(32.281, 35.899), "Asia/Amman"),
)

private val egypt = Country("EG", "مصر", "Egypt")
private val syria = Country("SY", "سوريا", "Syria")
private val unitedStates = Country("US", "الولايات المتحدة الأمريكية", "United States")

/** A search: three cities share a name and are told apart by their region; one city has no Arabic name. */
private val found = listOf(
    city(250090, "الزرقاء", BoardEvening.jordan, Place(32.073, 36.088), "Asia/Amman").copy(region = "محافظة الزرقاء"),
    city(101, "الزرقاء", egypt, Place(31.21, 31.64), "Africa/Cairo").copy(region = "دمياط"),
    city(102, "الزرقاء", syria, Place(35.1, 36.7), "Asia/Damascus").copy(region = "حماة"),
    city(103, "Zarqa Springs", unitedStates, Place(40.0, -90.0), "America/Chicago").copy(hasArabicName = false),
)
