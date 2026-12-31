package app.albayt.feature.dhikr

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SunTimesRepository
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.DailyHizbs
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyReadingStore
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Place
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.SunDay
import app.albayt.core.model.Surah
import app.albayt.core.platform.AlarmCall
import app.albayt.core.platform.AlarmWords
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Instant

/**
 * The daily reading as the app wires it, over a Mushaf of sixty hizbs that each have ten pages (hizb n is pages
 * 10n − 9 to 10n, the first five in البقرة and the rest in آل عمران), in Amman on 10 January 2027: the dawn's first
 * light at 06:10, sunrise at 07:36, sunset at 17:50. Nothing here touches a phone.
 */
internal class DailyKit(
    dispatchers: TestDispatcherProvider,
    now: Instant = dailyAt(4),
    city: Boolean = true,
    private val readable: Boolean = true,
) {
    val prefs = MutableStateFlow(if (city) mapOf("moon.city" to AMMAN.id.toString()) else emptyMap())
    val phone = Phone(now)

    private val preferences = object : PreferencesRepository {
        override fun observe(key: String): Flow<String?> = prefs.map { it[key] }
        override suspend fun put(key: String, value: String) {
            prefs.value += key to value
        }
        override suspend fun remove(key: String) {
            prefs.value -= key
        }
    }

    private val cities = object : CityRepository {
        override suspend fun search(query: String, limit: Int): List<City> = emptyList()
        override suspend fun largest(timeZone: String?, limit: Int): List<City> = emptyList()
        override suspend fun nearest(latitude: Double, longitude: Double): City = AMMAN
        override suspend fun byId(id: Long): City? = AMMAN.takeIf { it.id == id }
    }

    private val sun = SunTimesRepository { _, date, _ ->
        SunDay(
            date = date,
            sunrise = HorizonEvent(dailyAt(7, 36, date), 0.0),
            sunset = HorizonEvent(dailyAt(17, 50, date), 0.0),
            noon = null,
            civilDawn = null,
            civilDusk = null,
            nauticalDawn = null,
            nauticalDusk = null,
            astronomicalDawn = dailyAt(6, 10, date),
            astronomicalDusk = null,
        )
    }

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey): AppResult<Ayah> = error("unused")
        override suspend fun surahs() = AppResult.Success(
            listOf(
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
                Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
            ),
        )

        // A hizb's first ayah is (hizb * 2 - 1) and its last (hizb * 2).
        override suspend fun position(key: AyahKey): AppResult<AyahPosition> {
            val hizb = (key.ayah + 1) / 2
            val page = if (key.ayah % 2 == 1) hizb * PAGES - (PAGES - 1) else hizb * PAGES
            return AppResult.Success(AyahPosition(key, page, 1, hizb, 1, false))
        }
    }

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
        override suspend fun hizbs(): AppResult<List<Hizb>> = if (!readable) {
            AppResult.Failure(AppError.Unexpected())
        } else {
            AppResult.Success(
                (1..HIZBS).map { n ->
                    val surah = if (n <= IN_THE_FIRST_SURAH) 2 else 3
                    val start = AyahKey(surah, n * 2 - 1)
                    Hizb(n, (n + 1) / 2, start, AyahKey(surah, n * 2), listOf(start))
                },
            )
        }
    }

    val store = DailyReadingStore(preferences)
    val reading = DailyReading(
        store,
        DailyHizbs(quran, content),
        sun,
        CityChoice(preferences, cities, phone),
        phone,
        dispatchers,
    )

    class Phone(var now: Instant) : AppClock {
        override val timeZone: TimeZone = ZONE
        override fun now(): Instant = now
    }

    private companion object {
        const val HIZBS = 60
        const val PAGES = 10
        const val IN_THE_FIRST_SURAH = 5
    }
}

internal val ZONE = TimeZone.of("Asia/Amman")
internal val DAILY_DAY = LocalDate(2027, 1, 10)
internal val AMMAN = City(
    250441,
    "عمّان",
    "Amman",
    true,
    Country("JO", "الأردن", "Jordan"),
    null,
    Place(31.955, 35.945),
    "Asia/Amman",
)

/** A moment of [date] in Amman. */
internal fun dailyAt(hour: Int, minute: Int = 0, date: LocalDate = DAILY_DAY): Instant =
    LocalDateTime(date.year, date.month, date.day, hour, minute).toInstant(ZONE)

/** Reminders that only keep what they were given, by kind. */
internal class KeptReminders(override val supported: Boolean = true) : Reminders {
    val kept = mutableMapOf<String, List<Reminder>>()
    var channel: ReminderChannel? = null
    val dismissed = mutableListOf<String>()
    override fun replace(channel: ReminderChannel, reminders: List<Reminder>) {
        this.channel = channel
        kept[channel.id] = reminders
    }
    override fun dismiss(channel: String) {
        dismissed += channel
    }
}

/** Alarms that only keep what they were given. */
internal class KeptAlarms(override val supported: Boolean = true) : Alarms {
    var words: AlarmWords? = null
    var calls: List<AlarmCall> = emptyList()
    var stopped = 0
    override val ringing: StateFlow<AlarmCall?> = MutableStateFlow(null)
    override fun exact(): Boolean = true
    override fun replace(words: AlarmWords, calls: List<AlarmCall>) {
        this.words = words
        this.calls = calls
    }
    var soundAsked = 0
    override fun later() = Unit
    override fun stop() {
        stopped++
    }
    override fun chooseSound() {
        soundAsked++
    }
}
