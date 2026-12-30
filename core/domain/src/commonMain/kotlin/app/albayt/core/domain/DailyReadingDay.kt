package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.SunTimesRepository
import app.albayt.core.model.City
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * One of today's recitations: its [time] as kept, the [minute] of the day it is at today and whether that is the
 * sun's ([bySun]), the moment itself ([at]), and whether a hizb read today ticks it ([read]).
 */
data class DailySitting(
    val time: DailyTime,
    val minute: Int,
    val bySun: Boolean,
    val at: Instant,
    val read: Boolean = false,
)

/**
 * The daily reading as its page shows it today: the [hizb] in hand with how many of its pages were turned ([read])
 * and the [page] to go on from; today's recitations in the order of the day; and what the sun gives today, for
 * «عُد إلى وقت الشمس» (null with no city).
 */
data class DailyDay(
    val begun: Boolean,
    val hizb: HizbSpan,
    val read: Int,
    val page: Int,
    val sittings: List<DailySitting>,
    val sun: SunMinutes?,
) {
    val hasCity: Boolean get() = sun != null

    /** Whether one more time may be added. */
    val mayAdd: Boolean get() = sittings.size < DailyRules.MOST_TIMES

    /** Pages of the hizb still to turn after the one the person is on. */
    val left: Int get() = hizb.pages - read - 1

    /** The next recitation of today that is on and not read, from [now]; null when the day has no more. */
    fun next(now: Instant): DailySitting? = sittings.firstOrNull { it.time.on && !it.read && it.at > now }
}

/** A call to come: which recitation, when, and the hizb and page its words name. */
data class DailyCallAt(val time: DailyTime, val at: Instant, val hizb: HizbSpan, val page: Int)

/** The 60 hizbs with their pages, read once from the Mushaf's own data. */
class DailyHizbs(private val quran: QuranReader, private val content: ContentReader) {

    private var known: List<HizbSpan>? = null

    suspend operator fun invoke(): AppResult<List<HizbSpan>> =
        known?.let { AppResult.Success(it) } ?: build().also { known = (it as? AppResult.Success)?.value }

    @Suppress("ReturnCount") // one early failure exit per data source
    private suspend fun build(): AppResult<List<HizbSpan>> {
        val surahs = when (val read = quran.surahs()) {
            is AppResult.Success -> read.value.associate { it.number to it.name }
            is AppResult.Failure -> return read
        }
        val hizbs = when (val read = content.hizbs()) {
            is AppResult.Success -> read.value
            is AppResult.Failure -> return read
        }
        return AppResult.Success(
            hizbs.sortedBy { it.number }.map { hizb ->
                val first = when (val read = quran.position(hizb.start)) {
                    is AppResult.Success -> read.value.page
                    is AppResult.Failure -> return read
                }
                val last = when (val read = quran.position(hizb.end)) {
                    is AppResult.Success -> read.value.page
                    is AppResult.Failure -> return read
                }
                HizbSpan(
                    number = hizb.number,
                    firstPage = first,
                    lastPage = last,
                    surahName = surahs.getValue(hizb.start.surah),
                    from = hizb.start,
                    to = hizb.end,
                    lastSurahName = surahs.getValue(hizb.end.surah),
                )
            },
        )
    }
}

/**
 * «تلاوة اليوم» as the app uses it (ADR 0062): the day as its page shows it, what the reader tells it of the pages
 * turned, the person's changes to their times, and the calls to come. Everything it keeps is on this device.
 */
class DailyReading(
    private val store: DailyReadingStore,
    private val hizbs: DailyHizbs,
    private val sunTimes: SunTimesRepository,
    private val city: CityChoice,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) {
    /** What is kept, as it changes: for what must follow every change (the calls). */
    val kept: Flow<DailyKept> = store.kept

    /** The city the sun's times are worked out for, as it changes. */
    val chosenCity: Flow<City?> = city.city

    /** Today, as it changes with what is kept and with the city. Whoever shows it reads it again at a new day. */
    val day: Flow<AppResult<DailyDay>> = combine(store.kept, city.city) { kept, city -> today(kept, city) }
        .flowOn(dispatchers.default)

    private suspend fun today(kept: DailyKept, city: City?): AppResult<DailyDay> {
        val spans = when (val read = hizbs()) {
            is AppResult.Success -> read.value
            is AppResult.Failure -> return read
        }
        val span = spans.first { it.number == kept.place.hizb }
        val today = clock.today()
        val sun = city?.let { sun(it, today) }
        val sittings = sittings(kept.times, sun, today)
        val doneToday = kept.done.filter { it.at.toLocalDateTime(clock.timeZone).date == today }.map { it.at }
        val ticked = DailyRules.ticked(sittings.map { it.at }, doneToday)
        return AppResult.Success(
            DailyDay(
                begun = kept.begun,
                hizb = span,
                read = DailyRules.read(kept.place, span),
                page = kept.place.page?.coerceIn(span.firstPage, span.lastPage) ?: span.firstPage,
                sittings = sittings.mapIndexed { index, sitting -> sitting.copy(read = index in ticked) },
                sun = sun,
            ),
        )
    }

    private fun sun(city: City, date: LocalDate): SunMinutes =
        DailyRules.sunMinutes(sunTimes.sunDay(city.place, date, clock.timeZone), date, clock.timeZone)

    /** The recitations of [date], in the order of the day. */
    private fun sittings(times: List<DailyTime>, sun: SunMinutes?, date: LocalDate): List<DailySitting> =
        times.map { time ->
            val minute = DailyRules.minute(time, sun)
            val at = LocalDateTime(date, LocalTime(minute / HOUR, minute % HOUR)).toInstant(clock.timeZone)
            DailySitting(time, minute, DailyRules.bySun(time, sun), at)
        }.sortedBy { it.minute }

    /** The hizb of [number] with its pages, for «ابدأ من حزب آخر»; null while the Mushaf's parts cannot be read. */
    suspend fun span(number: Int): HizbSpan? =
        (hizbs() as? AppResult.Success)?.value?.firstOrNull { it.number == number }

    /** The person's first «ابدأ»: from now the recitations call. */
    suspend fun begin() {
        store.update { it.copy(begun = true) }
    }

    /**
     * [page] was shown in the reading's own mode. Returns the hizb this finished, if it finished one. A page shown
     * before the beginning begins the reading: opening the Mushaf from the page is the beginning.
     */
    suspend fun shown(page: Int): Int? {
        val spans = (hizbs() as? AppResult.Success)?.value ?: return null
        var finished: Int? = null
        store.update { kept ->
            val move = DailyRules.reached(kept.place, spans, page)
            finished = move.finished
            kept.copy(begun = true, place = move.place, done = kept.done.with(move.finished))
        }
        return finished
    }

    /** «أتممت الحزب»: the hizb in hand is finished, and the next is in hand. Returns the hizb that was finished. */
    suspend fun finish(): Int {
        var finished = 0
        store.update { kept ->
            finished = kept.place.hizb
            kept.copy(begun = true, place = DailyRules.finished(kept.place), done = kept.done.with(finished))
        }
        return finished
    }

    /** Today's finished hizbs with [hizb], where there is one; those of a day before today are dropped. */
    private fun List<DailyDone>.with(hizb: Int?): List<DailyDone> {
        if (hizb == null) return this
        val today = clock.today()
        return filter { it.at.toLocalDateTime(clock.timeZone).date == today } + DailyDone(hizb, clock.now())
    }

    /** «ابدأ من حزب آخر»: [hizb] is in hand, at its first page. */
    suspend fun startFrom(hizb: Int) {
        store.update { it.copy(place = DailyPlace(hizb)) }
    }

    /** Puts [time] in the place of the one kept under its id. */
    suspend fun change(time: DailyTime) {
        store.update { kept -> kept.copy(times = kept.times.map { if (it.id == time.id) time else it }) }
    }

    /**
     * Changes the time kept under [id] by [change], which is given the time as it is kept at that moment: two
     * presses that follow each other at once each build on the other, and neither is lost.
     */
    suspend fun change(id: String, change: (DailyTime) -> DailyTime) {
        store.update { kept -> kept.copy(times = kept.times.map { if (it.id == id) change(it) else it }) }
    }

    /** Adds a time of the person's own at [minute], where there is room for one more. */
    suspend fun add(minute: Int = DailyRules.OFFERED): DailyTime? {
        var added: DailyTime? = null
        store.update { kept ->
            if (kept.times.size >= DailyRules.MOST_TIMES) return@update kept
            val number = (1..DailyRules.MOST_TIMES).first { n -> kept.times.none { it.id == OWN + n } }
            val time = DailyTime(OWN + number, DailyKind.Own, own = minute)
            added = time
            kept.copy(times = kept.times + time)
        }
        return added
    }

    /** Deletes a time the person added. The three that stand from the start are not deleted. */
    suspend fun remove(id: String) {
        store.update { kept ->
            kept.copy(times = kept.times.filterNot { it.id == id && it.kind == DailyKind.Own })
        }
    }

    /**
     * Every call of the [DAYS_AHEAD] days to come, nearest first: for each recitation that is on and calls, at its
     * time of each day, the sun's worked out day by day. None before the beginning; none today for a recitation
     * that was read. Each names the hizb in hand, since the calls are worked out again whenever it changes.
     */
    suspend fun calls(): List<DailyCallAt> = withContext(dispatchers.default) {
        val kept = store.kept.first()
        val spans = (hizbs() as? AppResult.Success)?.value
        if (!kept.begun || spans == null) return@withContext emptyList()
        val city = city.city.first()
        val span = spans.first { it.number == kept.place.hizb }
        val page = kept.place.page?.coerceIn(span.firstPage, span.lastPage) ?: span.firstPage
        val now = clock.now()
        val today = clock.today()
        val readToday = (today(kept, city) as? AppResult.Success)?.value?.sittings.orEmpty()
            .filter { it.read }.map { it.time.id }.toSet()
        (0 until DAYS_AHEAD).flatMap { ahead ->
            val date = today.plus(DatePeriod(days = ahead))
            sittings(kept.times, city?.let { sun(it, date) }, date)
                .filter { it.time.on && it.time.call != DailyCall.None && it.at > now }
                .filterNot { ahead == 0 && it.time.id in readToday }
                .map { DailyCallAt(it.time, it.at, span, page) }
        }.sortedBy { it.at }
    }

    companion object {
        /** A month of calls is set at a time: a person who has not opened the app for a month is called no more. */
        const val DAYS_AHEAD = 30
        private const val OWN = "own"
        private const val HOUR = 60
    }
}
