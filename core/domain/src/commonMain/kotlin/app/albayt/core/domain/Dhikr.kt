package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.DoorEntry
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.Place
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The moon for the main page's head (design v10 H1): the phase, the lit part, the moon's age and the nights to المحاق
 * are the same everywhere. «الليلة n» and the month's name need a place, since a night starts at sunset: [lunarNight]
 * and [lunarMonth] are null without one, and where the sun does not set. [southernSky] says the place is south of the
 * equator, where the moon is seen turned round.
 */
data class MoonToday(
    val phase: MoonPhaseName,
    val litPercent: Int,
    val waxing: Boolean,
    val litFraction: Double,
    val ageDays: Int,
    val nightsToNewMoon: Int,
    val lunarNight: Int?,
    val lunarMonth: HijriMonth? = null,
    val southernSky: Boolean = false,
)

/** Computes [MoonToday] on the device. */
class GetMoonToday(private val sky: SkyRepository, private val clock: AppClock) {

    operator fun invoke(place: Place?): MoonToday {
        val now = clock.now()
        val moon = sky.moon(now)
        val previous = previousNewMoon(now)
        val next = sky.nextNewMoon(now)
        val night = place?.let { sky.lunarNight(it, now) }
        return MoonToday(
            phase = moon.phase,
            litPercent = (moon.litFraction * PERCENT).roundToInt(),
            waxing = moon.phaseAngle < HALF_TURN,
            litFraction = moon.litFraction,
            ageDays = ((now - previous) / 1.days).toInt(),
            nightsToNewMoon = ceil((next - now) / 1.days).toInt(),
            lunarNight = night?.number,
            lunarMonth = night?.month,
            southernSky = place != null && place.latitude < 0,
        )
    }

    /** The last conjunction at or before [now]: step forward from a month back. */
    private fun previousNewMoon(now: Instant): Instant {
        var conjunction = sky.nextNewMoon(now - MONTH_BACK)
        while (true) {
            val following = sky.nextNewMoon(conjunction + 1.hours)
            if (following > now) return conjunction
            conjunction = following
        }
    }

    private companion object {
        const val PERCENT = 100
        const val HALF_TURN = 180.0
        val MONTH_BACK = 31.days
    }
}

/** The value, or a non-local return of the failure: `val x = result.orReturn { return it }`. */
internal inline fun <T> AppResult<T>.orReturn(onFailure: (AppResult.Failure) -> Nothing): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> onFailure(this)
}

/** «تذكرة» (design v8 A1): a door entry's full verses and the name of their surah, nothing else. */
data class Tadhkira(val entryId: String, val surahName: String, val verses: List<Ayah>)

/**
 * Picks «تذكرة» (docs/specs/screens.md §1, owner 2026-11-26): a new verse for each visit, from the 266 entries marked
 * for home, through a per-device shuffle bag so none repeats until all have been shown. A visit starts at launch or on
 * returning after [VISIT_GAP] or more away: call [invoke] when الذكر comes to the foreground and [leave] when it goes.
 * Within a visit the same verse stays.
 */
class PickTadhkira(
    private val content: ContentReader,
    private val quran: QuranReader,
    private val preferences: PreferencesRepository,
    private val clock: AppClock,
    private val random: Random = Random.Default,
) {
    suspend operator fun invoke(): AppResult<Tadhkira> {
        val pool = content.doors().orReturn { return it }
            .flatMap { it.entries }.filter { it.forHome }.distinctBy { it.id }
        val now = clock.now()
        val current = preferences.get(CURRENT)?.takeIf { id -> pool.any { it.id == id } }
        val lastSeen = preferences.get(SEEN)?.toLongOrNull()?.let(Instant::fromEpochMilliseconds)
        val sameVisit = current != null && lastSeen != null && now - lastSeen < VISIT_GAP
        val id = if (sameVisit) current else nextFromBag(pool)
        preferences.put(CURRENT, id)
        preferences.put(SEEN, now.toEpochMilliseconds().toString())
        return versesOf(pool.first { it.id == id })
    }

    /** الذكر left the foreground: the visit's clock runs from now. */
    suspend fun leave() {
        preferences.put(SEEN, clock.now().toEpochMilliseconds().toString())
    }

    private suspend fun nextFromBag(pool: List<DoorEntry>): String {
        val ids = pool.map { it.id }.toSet()
        val bag = preferences.get(BAG)?.split(SEPARATOR)?.filter { it in ids }.orEmpty()
            .ifEmpty { ids.shuffled(random) }
        preferences.put(BAG, bag.drop(1).joinToString(SEPARATOR))
        return bag.first()
    }

    private suspend fun versesOf(entry: DoorEntry): AppResult<Tadhkira> {
        val verses = entry.verses.map { key -> quran.ayah(key).orReturn { return it } }
        val surah = entry.verses.first().surah
        val name = quran.surahs().orReturn { return it }.first { it.number == surah }.name
        return AppResult.Success(Tadhkira(entry.id, name, verses))
    }

    companion object {
        /** How long away starts a new visit. */
        val VISIT_GAP = 30.minutes
        private const val CURRENT = "tadhkira.current"
        private const val SEEN = "tadhkira.seen"
        private const val BAG = "tadhkira.bag"
        private const val SEPARATOR = ","
    }
}
