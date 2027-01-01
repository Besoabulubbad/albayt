package app.albayt.feature.moon

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.RiseWeek
import app.albayt.core.model.Country
import app.albayt.core.model.Culmination
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.NearStar
import app.albayt.core.model.Place
import app.albayt.core.model.RoadPosition
import app.albayt.core.model.RoadStar
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.StarGroup
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * The Moon page, tonight (design v10 H4), and its city sheet (H4b), in their states. The page is always dark, so
 * the light and the dark pictures are the same page. At 100, 130 and 200 %, also at 320 dp.
 *
 * `moon` is the board's own evening, to be read against the board: Amman, 23 December 2026.
 *
 * Each page in its default state, and tonight's two sheets, are also drawn on a phone on its side and on a tablet
 * (design answers, "Sizes"): the page in its column with dark sides, a sheet no taller than nine tenths of the screen.
 */
internal val moonSnapshots = listOf(
    SnapshotCase("moon", fullMatrix = true, screen = SnapshotScreen.NightPage) { MoonScreen(boardPage, {}) },
    // A waning moon in the morning: it leans, lit from the sun's side, and a bright star stands over it.
    SnapshotCase("moon_waning", fullMatrix = true, screen = SnapshotScreen.NightPage) { MoonScreen(waning, {}) },
    // The page pushed up: the moon passes whole over the bar; the cards still end at the bar.
    // At the larger text sizes the page is long enough to be pushed that far.
    SnapshotCase("moon_pushedUp", fullMatrix = true) {
        MoonScreen(
            boardPage,
            {},
            scroll = rememberScrollState(initial = PUSHED_UP),
        )
    },
    // The sheet «نبّهني» (H4c), as the board draws it: the first reminder on.
    SnapshotCase("moon_reminders", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonScreen(reminders(MoonReminderKind.Crescent), {})
    },
    // Something is on and the phone does not let the app notify: the sheet says so and offers its settings.
    SnapshotCase("moon_reminders_blocked") {
        MoonScreen(
            reminders(MoonReminderKind.Crescent, MoonReminderKind.Eclipses),
            {},
            leave = NotifyLeave(blocked = true),
        )
    },
    SnapshotCase("moon_reminders_noCity") {
        MoonScreen(MoonUiState(BoardEvening.moon, reminding = RemindingState(open = true)), {})
    },
    // The doors are still on their way, or the city has nothing for any of them.
    SnapshotCase("moon_noDoors") { MoonScreen(MoonUiState(BoardEvening.tonight), {}) },
    SnapshotCase("moon_noCity") { MoonScreen(MoonUiState(BoardEvening.moon), {}) },
    SnapshotCase("moon_cityGone") { MoonScreen(MoonUiState(BoardEvening.moon, cityGone = true), {}) },
    SnapshotCase("moon_down") { MoonScreen(MoonUiState(morning), {}) },
    SnapshotCase("moon_crescentInTheSouth") { MoonScreen(MoonUiState(crescentOverSydney), {}) },
    SnapshotCase("moon_neverSets") { MoonScreen(MoonUiState(neverSets), {}) },
    SnapshotCase("moon_doesNotRise") { MoonScreen(MoonUiState(doesNotRise), {}) },
    SnapshotCase("moon_beforeTheMoon") { MoonScreen(MoonUiState(), {}) },
    SnapshotCase("moon_cities", fullMatrix = true, screen = SnapshotScreen.NightPage) {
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
    // The month (H5): tonight ringed and chosen; another night chosen; the night the moon is not seen; another month.
    SnapshotCase("moonMonth", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonMonthScreen(MoonMonthUiState(BoardMonth.rajab, selected = 14), {})
    },
    SnapshotCase("moonMonth_anotherNight") { MoonMonthScreen(MoonMonthUiState(BoardMonth.rajab, selected = 19), {}) },
    SnapshotCase("moonMonth_notSeen") { MoonMonthScreen(MoonMonthUiState(BoardMonth.rajab, selected = 29), {}) },
    SnapshotCase("moonMonth_another") { MoonMonthScreen(MoonMonthUiState(anotherMonth, selected = 0), {}) },
    SnapshotCase("moonMonth_unavailable") { MoonMonthScreen(MoonMonthUiState(unavailable = true), {}) },
    // Where the sun does not set these days no night is counted: the three pages that need one say so.
    SnapshotCase("moonMonth_noNights") {
        MoonMonthScreen(MoonMonthUiState(unavailable = true, noNights = true), {})
    },
    SnapshotCase("moonSun_noNights") { MoonSunScreen(MoonSunUiState(unavailable = true, noNights = true), {}) },
    SnapshotCase("moonCrescent_noNights") {
        MoonCrescentScreen(MoonCrescentUiState(unavailable = true, noNights = true), {})
    },
    // Counted from the full moon: the line under the card says so.
    SnapshotCase("moonMonth_fromFullMoon") {
        MoonMonthScreen(MoonMonthUiState(BoardMonth.rajab.copy(count = MonthCount.FullMoon), selected = 14), {})
    },
    // The next crescent (H6): the board's, low and thin; one that is plain to see; one seen from the south.
    SnapshotCase("moonCrescent", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonCrescentScreen(MoonCrescentUiState(BoardMonth.shaban, remind = true), {})
    },
    // Counted from the full moon, the crescent's evening is not night 1, and the last line says what the crescent is.
    SnapshotCase("moonCrescent_fromFullMoon") {
        MoonCrescentScreen(MoonCrescentUiState(BoardMonth.shaban.copy(count = MonthCount.FullMoon), remind = false), {})
    },
    SnapshotCase("moonCrescent_remindOff") {
        MoonCrescentScreen(MoonCrescentUiState(BoardMonth.shaban, remind = false), {})
    },
    SnapshotCase("moonCrescent_plain") { MoonCrescentScreen(MoonCrescentUiState(plainCrescent), {}) },
    SnapshotCase("moonCrescent_south") { MoonCrescentScreen(MoonCrescentUiState(southernCrescent), {}) },
    // The moon with the sun (H8) and why it changes (H9): the board's evening.
    SnapshotCase("moonSun", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonSunScreen(MoonSunUiState(BoardSky.withSun), {})
    },
    SnapshotCase("moonSun_otherNight") { MoonSunScreen(MoonSunUiState(crescentNight), {}) },
    SnapshotCase("moonWhy", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonWhyScreen(MoonWhyUiState(BoardSky.road), {})
    },
    SnapshotCase("moonWhy_crescent") { MoonWhyScreen(MoonWhyUiState(crescentRoad), {}) },
    // Where it is now (H7): the board's frame, the phone facing north.
    SnapshotCase("moonNow", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonNowScreen(nowOver(heading = 0f), {})
    },
    // The phone turned to the north-east: the ring has turned against it, and the arrow leans to the right.
    SnapshotCase("moonNow_turned") { MoonNowScreen(nowOver(heading = 40f), {}) },
    SnapshotCase("moonNow_ahead") { MoonNowScreen(nowOver(heading = 85f), {}) },
    // A phone with no compass: the direction in words only.
    SnapshotCase("moonNow_noCompass") { MoonNowScreen(nowOver(heading = null), {}) },
    SnapshotCase("moonNow_low") { MoonNowScreen(nowOver(heading = 0f, altitude = 6.0), {}) },
    SnapshotCase("moonNow_overhead") { MoonNowScreen(nowOver(heading = 0f, altitude = 84.0), {}) },
    // Below the horizon the compass stays, and points to where the moon will rise.
    SnapshotCase("moonNow_below") { MoonNowScreen(nowOver(heading = 0f, up = false), {}) },
    SnapshotCase("moonNow_below_noCompass") { MoonNowScreen(nowOver(heading = null, up = false), {}) },
    // Notable moments (H10).
    // Every row but tonight's can still be reminded of; the bell of the first meeting with Jupiter is on.
    SnapshotCase("moonMoments", fullMatrix = true, screen = SnapshotScreen.NightPage) {
        MoonMomentsScreen(momentsWithBells, {})
    },
    // A build that cannot remind draws no bell.
    SnapshotCase("moonMoments_noBells") { MoonMomentsScreen(MoonMomentsUiState(BoardMonth.moments), {}) },
    SnapshotCase("moon_cities_noLocation") { OverTonight(citiesWith(LocationTrouble.NoPlace)) },
    SnapshotCase("moon_cities_locationOff") { OverTonight(citiesWith(LocationTrouble.TurnedOff)) },
    SnapshotCase("moon_cities_locationBlocked") { OverTonight(citiesWith(LocationTrouble.NotAllowed)) },
    SnapshotCase("moon_cities_unread") { OverTonight(CitySheet(searching = false, unread = true)) },
)

/** The morning of the same day: the moon has set, and the page tells its next rise. */
private val boardPage = MoonUiState(
    moon = BoardEvening.tonight,
    doors = BoardMonth.doors,
    reminding = RemindingState(),
    stars = BoardSkies.fullMoon,
)

private val waning = boardPage.copy(
    moon = BoardEvening.tonight.copy(
        phase = MoonPhaseName.LastQuarter,
        litFraction = 0.3522,
        waxing = false,
        distanceKm = 392_800.0,
        stand = BoardSkies.waningStand,
    ),
    stars = BoardSkies.waningMoon,
)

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

/** The month after, reached by its arrow: no night of it is tonight, and none comes after it that can be counted. */
private val anotherMonth = BoardMonth.rajab.copy(
    name = HijriMonth.Shaban,
    nights = BoardMonth.nights.take(29).map {
        it.copy(
            night = it.night.copy(began = it.night.began + 30.days),
            moon = it.moon.copy(began = it.moon.began + 30.days),
        )
    },
    tonight = null,
    later = null,
)

/** A crescent high and long after the sun: nothing is said about missing it. */
private val plainCrescent = BoardMonth.shaban.copy(
    month = HijriMonth.Ramadan,
    nightsAway = 2,
    first = BoardMonth.shaban.first.copy(
        lagMinutes = 68.0,
        altitude = 12.6,
        azimuthFromSunset = -8.4,
        litFraction = 0.021,
    ),
    before = BoardMonth.shaban.before.copy(lagMinutes = 14.0, ageHours = -3.0),
)

/** Seen from the south, the crescent stands to the right of the sunset point and leans the other way. */
private val southernCrescent = BoardMonth.shaban.copy(
    city = sydney,
    zone = TimeZone.of("Australia/Sydney"),
    first = BoardMonth.shaban.first.copy(azimuthFromSunset = 6.3, altitude = 7.2, lagMinutes = 44.0, tilt = 226.0),
)

/**
 * A night that is not the winter full moon's: the moon rises after sunset and does not stay all night, the general
 * sentence is said under the sky, and tonight is not among the week's bars drawn in the accent.
 */
private val crescentNight = BoardSky.withSun.copy(
    winterFullMoon = false,
    allNight = false,
    tonight = BoardSky.week[4],
    tomorrow = BoardSky.week[5],
    week = RiseWeek(BoardSky.week, tonight = 17),
)

/** A young moon near the sun: the orbit's moon stands by the sunward side, and the bracket on the road is short. */
private val crescentRoad = BoardSky.road.copy(
    phase = MoonPhaseName.WaxingCrescent,
    phaseAngle = 38.0,
    road = BoardSky.road.road.copy(
        moon = RoadPosition(309.9, -3.2, StarGroup.Capricornus, StarGroup.Capricornus),
        nearestStar = NearStar(RoadStar.Antares, 58.2),
    ),
    delayMinutes = 52.0,
)

/** The board's evening on the page of where the moon is now: in the east at 87°, 55° up. */
private fun nowOver(heading: Float?, altitude: Double = 55.2, up: Boolean = true) = MoonNowUiState(
    sky = BoardEvening.overAmman.copy(up = up, now = SkyPosition(BoardEvening.at, azimuth = 87.0, altitude = altitude)),
    asOf = Instant.parse("2026-12-23T18:41:00Z"),
    compass = heading != null,
    heading = heading,
)

/** Tonight's page with the sheet of its reminders open, and [on] turned on. */
private fun reminders(vararg on: MoonReminderKind) = MoonUiState(
    BoardEvening.tonight,
    doors = BoardMonth.doors,
    reminding = RemindingState(on.toSet(), open = true),
)

private val momentsWithBells = momentRows(BoardMonth.moments.moments).let { rows ->
    MoonMomentsUiState(
        BoardMonth.moments,
        bells = rows.drop(1).associate { it.key to it.at },
        rung = setOf(rows[1].key),
    )
}

/** How far the page is pushed up in its picture, in pixels: the moon is half behind the bar. */
private const val PUSHED_UP = 420

/** The cities offered, with why the phone's place could not be used. */
private fun citiesWith(trouble: LocationTrouble) = CitySheet(cities = offered, searching = false, trouble = trouble)

@Composable
private fun OverTonight(cities: CitySheet) = MoonScreen(MoonUiState(BoardEvening.moon, cities), {})
