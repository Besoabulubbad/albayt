package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.domain.GetMoonDoors
import app.albayt.core.domain.GetMoonMonth
import app.albayt.core.domain.GetMoonWithSun
import app.albayt.core.domain.GetNextCrescent
import app.albayt.core.domain.GetNotableMoments
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.model.City
import app.albayt.core.model.LunarMonth
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.NextEclipses
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.Road
import app.albayt.core.model.SkyPath
import app.albayt.core.model.UpSpan
import app.albayt.core.platform.Compass
import app.albayt.core.platform.GeoPoint
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The city list in the order given, which stands for largest first. */
internal class FakeCities(private vararg val all: City) : CityRepository {
    override suspend fun search(query: String, limit: Int): List<City> = all.filter { query in it.name }.take(limit)

    override suspend fun largest(timeZone: String?, limit: Int): List<City> =
        all.filter { it.timeZone == timeZone }.ifEmpty { all.toList() }.take(limit)

    override suspend fun nearest(latitude: Double, longitude: Double): City = all.minBy {
        val north = it.place.latitude - latitude
        val east = it.place.longitude - longitude
        north * north + east * east
    }

    override suspend fun byId(id: Long): City? = all.firstOrNull { it.id == id }
}

/** What is kept on the device, in memory. */
internal class FakePrefs : PreferencesRepository {
    private val values = MutableStateFlow(emptyMap<String, String>())
    fun kept(): Map<String, String> = values.value
    override fun observe(key: String): Flow<String?> = values.map { it[key] }
    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
    override suspend fun remove(key: String) {
        values.value -= key
    }
}

/**
 * The moon's calendar of the board's evening: رجب's thirty nights (and the same thirty nights a month earlier and a
 * month later, for the arrows), the crescent of شعبان, and the board's moments. [countable] says where a month can
 * be counted, for the places where it cannot.
 */
internal class BoardCalendar(private val countable: (Instant) -> Boolean = { true }) : MoonCalendarRepository {
    private val first = BoardMonth.nights.first().night.began
    private val ends = Instant.parse("2027-01-08T14:48:12Z")

    override fun lunarMonth(place: Place, at: Instant): LunarMonth? {
        if (!countable(at)) return null
        val months = when {
            at < first -> -1
            at >= ends -> 1
            else -> 0
        }
        val shift = (months * MONTH_DAYS).days
        return LunarMonth(
            conjunction = BoardEvening.night.conjunction + shift,
            nextConjunction = Instant.parse("2027-01-07T20:25:05Z") + shift,
            nights = BoardMonth.nights.map { it.night.copy(began = it.night.began + shift) },
            ends = ends + shift,
            firstQuarter = Instant.parse("2026-12-17T05:42:00Z") + shift,
            fullMoon = Instant.parse("2026-12-24T01:28:45Z") + shift,
            lastQuarter = Instant.parse("2026-12-30T18:59:00Z") + shift,
        )
    }

    override fun nightMoon(place: Place, began: Instant): NightMoon =
        // The samples keep whole seconds; a night is found by its sunset to the minute.
        BoardMonth.nights.firstOrNull { (it.night.began - began).absoluteValue < 1.minutes }?.moon
            ?: NightMoon(began, began + 13.hours, rise = null, set = null, seen = false)

    override fun nextCrescent(place: Place, after: Instant): NextCrescent? = if (countable(after)) {
        val shaban = BoardMonth.shaban
        NextCrescent(Instant.parse("2027-01-07T20:25:05Z"), shaban.before, shaban.first, shaban.after)
    } else {
        null
    }

    override fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> =
        BoardMonth.moments.moments.filter { it.at in from..to }

    override fun nextEclipses(place: Place, after: Instant): NextEclipses = NextEclipses(
        lunar = BoardMonth.moments.moments.filterIsInstance<NotableMoment.LunarEclipse>().firstOrNull(),
        solar = BoardMonth.moments.moments.filterIsInstance<NotableMoment.SolarEclipse>().firstOrNull(),
    )

    private companion object {
        const val MONTH_DAYS = 30
    }
}

/** The sun and the stars of the board's evening; [countable] false where nights cannot be counted. */
internal class BoardStars(private val countable: Boolean = true) : SunAndStarsRepository {
    override fun sunPath(place: Place, at: Instant): SkyPath = BoardSky.sunPath

    override fun summerSunPath(place: Place, at: Instant): SkyPath = BoardSky.summerSunPath

    override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> = BoardSky.withSun.day.sunUp

    override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> = BoardSky.withSun.day.moonUp

    /** This week around the board's evening; the autumn week for any moment of the autumn after. */
    override fun nightRises(place: Place, at: Instant): List<NightRise> = when {
        !countable -> emptyList()
        at > AUTUMN -> BoardSky.autumnWeek
        else -> BoardSky.week
    }

    override fun nextHarvestFullMoon(place: Place, after: Instant): Instant = BoardSky.withSun.autumnFullMoon

    override fun road(place: Place, at: Instant): Road = BoardSky.road.road

    private companion object {
        val AUTUMN: Instant = Instant.parse("2027-09-01T00:00:00Z")
    }
}

/** The doors' use case over [calendar], [sky] and the board's sun and stars. */
internal fun doorsOver(
    calendar: MoonCalendarRepository,
    sky: SkyRepository,
    clock: AppClock,
    stars: SunAndStarsRepository = BoardStars(),
) = GetMoonDoors(
    GetMoonMonth(calendar, clock),
    GetNextCrescent(calendar, sky, clock),
    GetNotableMoments(calendar, sky, clock),
    GetMoonWithSun(stars, sky, calendar, clock),
)

/** A compass turned by hand; [available] false is a phone that has none. */
internal class FakeCompass(override val available: Boolean = true) : Compass {
    private val readings = MutableSharedFlow<Float>(extraBufferCapacity = 8)

    /** How many times the compass was followed, and for which part of the earth. */
    var followed = 0
    var near: GeoPoint? = null

    override fun headings(near: GeoPoint?): Flow<Float> {
        followed++
        this.near = near
        return readings
    }

    fun turn(heading: Float) {
        check(readings.tryEmit(heading))
    }
}

/** Reminders that only remember what they were last asked to set; [supported] false is a build that cannot. */
internal class FakeReminders(override val supported: Boolean = true) : Reminders {
    var channel: ReminderChannel? = null
    var set: List<Reminder> = emptyList()
    var replaced = 0

    override fun replace(channel: ReminderChannel, reminders: List<Reminder>) {
        this.channel = channel
        set = reminders
        replaced++
    }
}

/** The moon's reminders over [prefs], as the pages use them. */
internal fun remindingOver(prefs: PreferencesRepository, reminders: Reminders = FakeReminders()) =
    MoonReminding(MoonReminderSettings(prefs), reminders)
