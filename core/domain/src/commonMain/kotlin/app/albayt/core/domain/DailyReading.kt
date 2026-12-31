package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.AyahKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Instant

// ---- «تلاوة اليوم» (ADR 0062; docs/specs/screens/daily-reading.md): what a person set, and where they are

/** Which recitation of the day a time is: one of the three that stand from the start, or one the person added. */
enum class DailyKind { Dawn, Morning, Evening, Own }

/** How a recitation calls at its time: not at all, with a quiet notification, or with an alarm like the clock's. */
enum class DailyCall { None, Notice, Alarm }

/**
 * One recitation of the day. [own] is the minute of the day the person set for it; with none, the time is the
 * sun's, worked out for each day. A time the person added ([DailyKind.Own]) always has its own minute.
 */
data class DailyTime(
    val id: String,
    val kind: DailyKind,
    val on: Boolean = true,
    val call: DailyCall = DailyCall.Notice,
    val own: Int? = null,
) {
    init {
        require(own == null || own in 0 until DailyRules.MINUTES_IN_A_DAY) { "Minute $own is not of a day" }
        require(kind != DailyKind.Own || own != null) { "A time the person added has its own minute" }
    }
}

/**
 * Where the person is in the reading: the [hizb] in hand, and the furthest [page] of it that was reached in the
 * reading's own mode (null until its first page was shown).
 */
data class DailyPlace(val hizb: Int = 1, val page: Int? = null) {
    init {
        require(hizb in 1..DailyRules.HIZBS) { "Hizb $hizb is not 1..60" }
    }
}

/** A hizb that was finished, and when: kept for the day it was finished in, to tick that day's recitations. */
data class DailyDone(val hizb: Int, val at: Instant)

/**
 * Everything the daily reading keeps. [begun] is false until the person's first «ابدأ»: until then nothing calls.
 * [snooze] is whether an alarm offers «بعد عشر دقائق» (T4's switch); it does until the person turns it off.
 */
data class DailyKept(
    val begun: Boolean = false,
    val times: List<DailyTime> = DailyRules.standing,
    val place: DailyPlace = DailyPlace(),
    val done: List<DailyDone> = emptyList(),
    val snooze: Boolean = true,
)

/**
 * One of the 60 hizbs as the reading needs it: the pages it runs over ([firstPage] to [lastPage], a page two hizbs
 * meet on belonging to both), the surah it begins in, and its first and last ayah.
 */
data class HizbSpan(
    val number: Int,
    val firstPage: Int,
    val lastPage: Int,
    val surahName: String,
    val from: AyahKey,
    val to: AyahKey,
    val lastSurahName: String = surahName,
) {
    val pages: Int get() = lastPage - firstPage + 1
}

/**
 * Keeps [DailyKept] on this device, with the person's other small values. Nothing of it is sent anywhere, and
 * nothing of it is counted.
 */
class DailyReadingStore(private val preferences: PreferencesRepository) {

    private val writing = Mutex()

    val kept: Flow<DailyKept> = combine(
        preferences.observe(BEGUN),
        preferences.observe(TIMES),
        preferences.observe(PLACE),
        preferences.observe(DONE),
        preferences.observe(SNOOZE),
    ) { begun, times, place, done, snooze ->
        DailyKept(begun == YES, timesOf(times), placeOf(place), doneOf(done), snooze != NO)
    }

    /** The recitations alone, for a page that says no more of the reading than them: one value read, not five. */
    val times: Flow<List<DailyTime>> = preferences.observe(TIMES).map(::timesOf)

    /** Changes what is kept, one change at a time, and returns what stands after it. */
    suspend fun update(change: (DailyKept) -> DailyKept): DailyKept = writing.withLock {
        val was = kept.first()
        val now = change(was)
        if (now.begun != was.begun) if (now.begun) preferences.put(BEGUN, YES) else preferences.remove(BEGUN)
        if (now.times != was.times) preferences.put(TIMES, now.times.joinToString(LINE) { it.written() })
        if (now.place != was.place) {
            preferences.put(PLACE, listOf(now.place.hizb, now.place.page ?: NONE).joinToString(PART))
        }
        if (now.done != was.done) {
            if (now.done.isEmpty()) {
                preferences.remove(DONE)
            } else {
                preferences.put(DONE, now.done.joinToString(LINE) { "${it.hizb}$PART${it.at.toEpochMilliseconds()}" })
            }
        }
        if (now.snooze != was.snooze) if (now.snooze) preferences.remove(SNOOZE) else preferences.put(SNOOZE, NO)
        now
    }

    private fun DailyTime.written(): String =
        listOf(id, kind.name, if (on) YES else NO, call.name, own ?: NONE).joinToString(PART)

    /** What was written, or the three that stand from the start where nothing readable was. */
    private fun timesOf(kept: String?): List<DailyTime> {
        val read = kept.orEmpty().split(LINE).mapNotNull { line ->
            val parts = line.split(PART)
            val kind = DailyKind.entries.firstOrNull { it.name == parts.getOrNull(1) }
            val call = DailyCall.entries.firstOrNull { it.name == parts.getOrNull(CALL_AT) }
            val own = parts.getOrNull(OWN_AT)?.toIntOrNull()?.takeIf { it in 0 until DailyRules.MINUTES_IN_A_DAY }
            when {
                parts.size != TIME_PARTS || kind == null || call == null || parts[0].isEmpty() -> null
                kind == DailyKind.Own && own == null -> null
                else -> DailyTime(parts[0], kind, parts[2] == YES, call, own)
            }
        }
        // The three are never lost: one that is missing from what was written stands as at the start.
        val three = DailyRules.standing.map { standing -> read.firstOrNull { it.id == standing.id } ?: standing }
        val added = read.filter { it.kind == DailyKind.Own }.distinctBy { it.id }
        return (three + added).take(DailyRules.MOST_TIMES)
    }

    private fun placeOf(kept: String?): DailyPlace {
        val parts = kept.orEmpty().split(PART)
        val hizb = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 1..DailyRules.HIZBS } ?: return DailyPlace()
        return DailyPlace(hizb, parts.getOrNull(1)?.toIntOrNull())
    }

    private fun doneOf(kept: String?): List<DailyDone> = kept.orEmpty().split(LINE).mapNotNull { line ->
        val parts = line.split(PART)
        val hizb = parts.getOrNull(0)?.toIntOrNull()
        val at = parts.getOrNull(1)?.toLongOrNull()
        if (hizb != null && at != null) DailyDone(hizb, Instant.fromEpochMilliseconds(at)) else null
    }

    private companion object {
        const val BEGUN = "daily.begun"
        const val TIMES = "daily.times"
        const val PLACE = "daily.place"
        const val DONE = "daily.done"
        const val SNOOZE = "daily.snooze"
        const val YES = "1"
        const val NO = "0"
        const val NONE = "-"
        const val PART = ","
        const val LINE = ";"
        const val TIME_PARTS = 5
        const val CALL_AT = 3
        const val OWN_AT = 4
    }
}
