package app.albayt.core.domain

import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.RadioStations
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.KeptSearches
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.Reciter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What the widgets of the phone's home screen say, and until when it holds (docs/specs/screens/outside.md). */

/** One of the last searches: its words, and how many days ago it was, today being 0, on the day [on]. */
data class LastSearch(val text: String, val daysAgo: Int, val on: LocalDate)

/** «آخر ما بحثت عنه»: the last few searches with their day, newest first, on this phone only. */
class LastSearches(private val kept: KeptSearches, private val clock: AppClock) {

    operator fun invoke(count: Int): Flow<List<LastSearch>> = kept.kept().map { searches ->
        val today = clock.now().toLocalDateTime(clock.timeZone).date
        searches
            .map { search ->
                val day = search.at.toLocalDateTime(clock.timeZone).date
                // A phone whose clock was set back has searches of tomorrow: they are today's.
                LastSearch(search.query.read(), day.daysUntil(today).coerceAtLeast(0), day)
            }
            .filter { it.text.isNotBlank() }
            .distinctBy { it.text }
            .take(count)
    }

    /** When «اليوم» is no longer today. */
    fun changesAt(): Instant = nextMidnight(clock)
}

/** The surah on air by its name, and the one after it, until [changesAt]. */
data class OnAirNow(val surah: String, val next: String, val changesAt: Instant)

/** What a reciter's station is on at this moment, worked out on the phone with no connection (ADR 0052). */
class GetOnAirNow(
    private val stations: RadioStations,
    private val names: SurahNames,
    private val clock: AppClock,
) {
    /** Null if the station or a name cannot be read. */
    suspend operator fun invoke(reciter: Reciter): OnAirNow? {
        val station = (stations.station(reciter.code) as? AppResult.Success)?.value ?: return null
        val moment = station.onAirAt(clock.now().toEpochMilliseconds())
        val surah = names.of(moment.onAir.surah)
        val next = names.of(moment.onAir.next)
        if (surah == null || next == null) return null
        return OnAirNow(surah, next, Instant.fromEpochMilliseconds(moment.changesAtMs))
    }
}

/**
 * When what is said of tonight's moon next changes: the moon rises or sets, or the sun sets and another night begins.
 * With no city none of these is known, and the phase alone, which moves slowly, is looked at again at midnight.
 */
class GetMoonChange(
    private val sky: SkyRepository,
    private val stars: SunAndStarsRepository,
    private val clock: AppClock,
) {
    operator fun invoke(city: City?): Instant {
        val now = clock.now()
        if (city == null) return nextMidnight(clock)
        val moon = sky.moonPath(city.place, now)
        val events = listOfNotNull(moon.rise?.time, moon.set?.time, stars.sunPath(city.place, now).set?.time)
        // A minute after the event, so that what is worked out then is on its other side.
        return (events.filter { it > now }.minOrNull() ?: (now + 1.days)) + AFTER
    }

    private companion object {
        val AFTER = 1.minutes
    }
}

private fun nextMidnight(clock: AppClock): Instant =
    clock.now().toLocalDateTime(clock.timeZone).date.plus(1, DateTimeUnit.DAY)
        .atStartOfDayIn(clock.timeZone)
