package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MonthCountStore
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MonthCount
import app.albayt.core.model.NotableMoment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

// ---- What the person asked to be reminded of (design v10 H4c, and the bells of H10)

/** The moon's three reminders, each off until turned on. */
enum class MoonReminderKind {
    /** «ليلة الهلال»: the first night of each month, at its sunset. */
    Crescent,

    /** «البدر»: the night the moon is full, at its sunset. */
    FullMoon,

    /** «الخسوف والكسوف»: an eclipse that can be seen from the city, an hour before it begins. */
    Eclipses,
}

/**
 * One notable moment whose bell is on (H10): [key] says which moment, [at] when to say it, and [title] and [text]
 * are what is said, as its row read when the bell was pressed.
 */
data class ChosenMoment(val key: String, val at: Instant, val title: String, val text: String)

/** Everything the person asked the moon to remind them of. Nothing, until they turn something on. */
data class MoonReminderChoices(
    val kinds: Set<MoonReminderKind> = emptySet(),
    val moments: List<ChosenMoment> = emptyList(),
)

/** Keeps [MoonReminderChoices] on this device. Nothing of it is sent anywhere. */
class MoonReminderSettings(private val preferences: PreferencesRepository) {

    val choices: Flow<MoonReminderChoices> =
        combine(preferences.observe(KINDS), preferences.observe(MOMENTS)) { kinds, moments ->
            MoonReminderChoices(kindsOf(kinds), momentsOf(moments))
        }

    suspend fun set(kind: MoonReminderKind, on: Boolean) {
        val kinds = kindsOf(preferences.get(KINDS))
        preferences.put(KINDS, (if (on) kinds + kind else kinds - kind).joinToString(SEPARATOR) { it.name })
    }

    /** Turns the bell of a moment on; pressed again for the same moment, the newer words stand. */
    suspend fun choose(moment: ChosenMoment) = keep(choices.first().moments.filterNot { it.key == moment.key } + moment)

    /** Turns the bell of the moment [key] off. */
    suspend fun drop(key: String) = keep(choices.first().moments.filterNot { it.key == key })

    /**
     * Turns every moment's bell off. Their times and words were worked out for one city; when another is chosen
     * they are no longer true, and the page of the moments offers its bells anew.
     */
    suspend fun forgetMoments() {
        if (choices.first().moments.isNotEmpty()) keep(emptyList())
    }

    /** Forgets the moments whose reminder is behind [now]. */
    suspend fun prune(now: Instant) {
        val moments = choices.first().moments
        val ahead = moments.filter { it.at > now }
        if (ahead.size != moments.size) keep(ahead)
    }

    /** With no moment left, nothing is kept of them at all. */
    private suspend fun keep(moments: List<ChosenMoment>) {
        if (moments.isEmpty()) return preferences.remove(MOMENTS)
        val lines = moments.sortedBy { it.at }.joinToString(LINE) { moment ->
            listOf(moment.key, moment.at.toEpochMilliseconds().toString(), moment.title, moment.text).joinToString(PART)
        }
        preferences.put(MOMENTS, lines)
    }

    private fun kindsOf(kept: String?): Set<MoonReminderKind> = kept.orEmpty().split(SEPARATOR)
        .mapNotNull { name -> MoonReminderKind.entries.firstOrNull { it.name == name } }
        .toSet()

    private fun momentsOf(kept: String?): List<ChosenMoment> = kept.orEmpty().split(LINE).mapNotNull { line ->
        val parts = line.split(PART)
        val at = parts.getOrNull(1)?.toLongOrNull()
        if (parts.size == PARTS && at != null) {
            ChosenMoment(parts[0], Instant.fromEpochMilliseconds(at), parts[2], parts[PARTS - 1])
        } else {
            null
        }
    }

    private companion object {
        const val KINDS = "moon.remind.kinds"
        const val MOMENTS = "moon.remind.moments"
        const val SEPARATOR = ","

        // Characters no title or line holds: they part a moment's fields, and one moment from the next.
        const val PART = "\u001F"
        const val LINE = "\u001E"
        const val PARTS = 4
    }
}

/**
 * The person's choice of how the month is counted (owner, 24 December 2026), for الإعدادات: the app's own, from the
 * crescent, or from the full moon. Every page that counts nights follows it; nothing the sky itself gives (rise,
 * set, how much is lit, eclipses) changes with it.
 */
class MonthCountChoice(private val store: MonthCountStore) {
    val count: Flow<MonthCount> = store.count

    suspend fun choose(count: MonthCount) = store.choose(count)
}

/**
 * Everything the moon's reminders are worked out from, as one stream: what the person asked for and the city, told
 * again whenever either changes or the way the month is counted does, since the first night of a month moves with
 * the count.
 */
class MoonRemindersAsked(
    private val settings: MoonReminderSettings,
    choice: CityChoice,
    count: MonthCountChoice,
) {
    val changes: Flow<Pair<MoonReminderChoices, City?>> =
        combine(settings.choices, choice.city, count.count) { choices, city, _ -> choices to city }

    suspend fun prune(now: Instant) = settings.prune(now)
}

// ---- What is to be said, and when

/** A reminder of one of the three kinds, with what its words need. [at] is when it is said. */
sealed interface MoonReminder {
    val at: Instant

    /** The first night of [month], at its sunset: [evening] is that evening, with when the moon sets. */
    data class CrescentNight(override val at: Instant, val month: HijriMonth, val evening: CrescentEvening) :
        MoonReminder

    /** The night the moon is full, at its sunset. [rise] is that night's moonrise, if it has one. */
    data class FullMoonNight(override val at: Instant, val fullMoon: Instant, val rise: HorizonEvent?) : MoonReminder

    /** An eclipse seen from the city, an hour before it begins. */
    data class Eclipse(override val at: Instant, val eclipse: NotableMoment) : MoonReminder
}

/** The reminders to come for [city], nearest first, as of [asOf]. Times are told in [zone], the city's own. */
data class MoonReminderPlan(
    val city: City,
    val zone: TimeZone,
    val asOf: Instant,
    val reminders: List<MoonReminder>,
    val count: MonthCount = MonthCount.Crescent,
)

/**
 * Works out, on the device, the reminders of the kinds turned on for the coming year. A year is as far as they are
 * set; the plan is made again each time the app opens, so the year moves on with the person.
 */
class PlanMoonReminders(
    private val calendar: MoonCalendarRepository,
    private val stars: SunAndStarsRepository,
    private val clock: AppClock,
) {
    operator fun invoke(city: City, kinds: Set<MoonReminderKind>): MoonReminderPlan {
        val now = clock.now()
        val zone = city.zone(clock)
        val reminders = buildList {
            if (MoonReminderKind.Crescent in kinds) addAll(crescents(city, now))
            if (MoonReminderKind.FullMoon in kinds) addAll(fullMoons(city, now))
            if (MoonReminderKind.Eclipses in kinds) addAll(eclipses(city, now, zone))
        }
        return MoonReminderPlan(city, zone, now, reminders.sortedBy { it.at }, calendar.monthCount())
    }

    private fun crescents(city: City, now: Instant): List<MoonReminder> = buildList {
        var after = now
        repeat(MONTHS) {
            val next = calendar.nextCrescent(city.place, after) ?: return@buildList
            val sunset = next.first.sunset.time
            // The same evening twice would mean the calendar did not move on: stop rather than repeat it.
            if (isNotEmpty() && sunset <= last().at) return@buildList
            if (sunset > now) add(MoonReminder.CrescentNight(sunset, next.month, next.first))
            after = sunset + BEYOND
        }
    }

    private fun fullMoons(city: City, now: Instant): List<MoonReminder> = buildList {
        var at = now
        repeat(MONTHS + 1) {
            val month = calendar.lunarMonth(city.place, at) ?: return@buildList
            // The night its moment falls in, as the month's page names «البدر».
            val night = month.nightAt(month.fullMoon)
            if (night != null && night.began > now) {
                val rises = stars.nightRises(city.place, night.began + 1.minutes)
                val rise = rises.firstOrNull { it.night.number == night.number && it.night.began.near(night.began) }
                add(MoonReminder.FullMoonNight(night.began, month.fullMoon, rise?.rise))
            }
            at = month.ends + HALF_DAY
        }
    }

    private fun eclipses(city: City, now: Instant, zone: TimeZone): List<MoonReminder> {
        val next = calendar.nextEclipses(city.place, now)
        val listed = calendar.moments(city.place, now, now + YEAR, zone)
        return (listed + listOfNotNull(next.lunar, next.solar))
            .filter { it is NotableMoment.LunarEclipse || it is NotableMoment.SolarEclipse }
            .distinctBy { it.at }
            .map { MoonReminder.Eclipse(eclipseReminderTime(it), it) }
            .filter { it.at > now }
    }

    private fun Instant.near(other: Instant): Boolean = (this - other).absoluteValue < 1.hours

    private companion object {
        const val MONTHS = 12
        val YEAR = 365.days
        val HALF_DAY = 12.hours

        /** Past a crescent's evening by this much, the next crescent asked for is the next month's. */
        val BEYOND = 2.days
    }
}

/** An eclipse is said an hour before it begins (the designer's rule). */
private fun eclipseReminderTime(eclipse: NotableMoment): Instant = when (eclipse) {
    is NotableMoment.LunarEclipse -> eclipse.partialBegins
    is NotableMoment.SolarEclipse -> eclipse.begins
    else -> eclipse.at
} - 1.hours

/**
 * When a notable moment is said, for its bell on H10: an eclipse an hour before it begins, as the eclipses'
 * reminder does; anything else at the sunset that begins its night, as the full moon's reminder does. Where nights
 * cannot be counted, an hour before the moment.
 */
class MomentReminderTime(private val sky: SkyRepository) {
    operator fun invoke(city: City, moment: NotableMoment): Instant = when (moment) {
        is NotableMoment.LunarEclipse, is NotableMoment.SolarEclipse -> eclipseReminderTime(moment)
        else -> sky.lunarNight(city.place, moment.at)?.began ?: (moment.at - 1.hours)
    }
}
