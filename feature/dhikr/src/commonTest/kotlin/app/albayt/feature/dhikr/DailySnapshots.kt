package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.DailyTime
import app.albayt.core.domain.HizbSpan
import app.albayt.core.domain.SunMinutes
import app.albayt.core.model.AyahKey
import app.albayt.core.platform.AlarmCall
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * «تلاوة اليوم» (ADR 0062; docs/specs/screens/daily-reading.md; the board's T0 to T7): the first opening, the day,
 * «أتممت الحزب», «أوقات التلاوة» with its note, a recitation's sheet in each of its shapes, the sheet that asks for
 * the leave, the failure, and the alarm's page for each place of the sun. Light and dark at 100, 130 and 200 %; the
 * default states also at 320 dp, on a phone on its side and on a tablet. The hizb is the Mushaf's third, by its real
 * pages; the times are Amman's on a winter day, and the pictures are taken at noon.
 */
internal val dailySnapshots = listOf(
    // T0: the first opening, and with no city.
    SnapshotCase("daily_first", fullMatrix = true, screen = SnapshotScreen.Page) { Daily(day(begun = false)) },
    SnapshotCase("daily_firstNoCity", fullMatrix = true) { Daily(day(begun = false, city = false)) },
    // T1: a hizb under way with the dawn's read, and one not opened yet.
    SnapshotCase("daily", fullMatrix = true, screen = SnapshotScreen.Page) { Daily(day(read = 3, ticked = 1)) },
    SnapshotCase("daily_notOpened") { Daily(day(read = 0)) },
    // T7: the phone does not let the app notify; the evening rings, the morning does not call.
    SnapshotCase("daily_noLeave", fullMatrix = true) {
        Daily(day(read = 3, alarm = true, quietMorning = true), leaves = DailyLeaves(notifications = false))
    },
    // Six recitations, the most there are: one is off and is not among today's.
    SnapshotCase("daily_six") { Daily(day(read = 9, more = 3)) },
    // T3: after a hizb, with the evening to come; and after the day's last.
    SnapshotCase("daily_finished", fullMatrix = true, screen = SnapshotScreen.Page) {
        Daily(day(read = 0, ticked = 2, hizb = fourth), finished = third)
    },
    SnapshotCase("daily_finishedLast") {
        Daily(day(read = 0, ticked = 3, hizb = fourth), finished = third, at = dailyAt(19))
    },
    SnapshotCase("daily_failed") { DailyScreen(DailyUiState(loading = false, failed = true), {}, still = true) },
    SnapshotCase("daily_loading") { DailyScreen(DailyUiState(), {}, still = true) },
    // T4: «أوقات التلاوة»; with T7's note and rows; at six; on a phone with no alarm of the app's; with no city.
    SnapshotCase("daily_times", fullMatrix = true, screen = SnapshotScreen.Page) {
        Times(day(read = 3, alarm = true))
    },
    SnapshotCase("daily_timesNote", fullMatrix = true) {
        Times(day(read = 3, alarm = true), leaves = DailyLeaves(notifications = false, exact = false))
    },
    SnapshotCase("daily_timesSix") { Times(day(read = 3, more = 3)) },
    SnapshotCase("daily_timesNoAlarm") { Times(day(read = 3, alarm = true), leaves = DailyLeaves(alarms = false)) },
    SnapshotCase("daily_timesNoCity") { Times(day(read = 3, city = false)) },
    // T4b: by the sun; the person's own time with the way back; one the person added; where an alarm needs its
    // leave; on a phone with no alarm of the app's; and on one with no clock of its own.
    SnapshotCase("daily_time", fullMatrix = true) { Times(day(read = 3), time = DailyRules.DAWN) },
    SnapshotCase("daily_timeOwn", fullMatrix = true) {
        Times(day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN)
    },
    SnapshotCase("daily_timeAdded") { Times(day(read = 3, more = 1), time = "own1") },
    SnapshotCase("daily_timeExact", fullMatrix = true) {
        Times(day(read = 3, alarm = true), time = DailyRules.EVENING, leaves = DailyLeaves(exact = false))
    },
    SnapshotCase("daily_timeNoAlarm") {
        Times(day(read = 3), time = DailyRules.EVENING, leaves = DailyLeaves(alarms = false))
    },
    SnapshotCase("daily_timeNoClock") {
        Times(day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN, leaves = DailyLeaves(clock = false))
    },
    SnapshotCase("daily_leave", fullMatrix = true) { Daily(day(read = 0), asking = true) },
    // «ابدأ من حزب آخر»: the sixty by Q1b's rows, open at the hizb in hand's juz; and its one question.
    SnapshotCase("daily_hizbs", fullMatrix = true) { Hizbs(day(read = 3)) },
    SnapshotCase("daily_startFrom", fullMatrix = true) { Hizbs(day(read = 3), startFrom = hizbs[6]) },
    // T5, the alarm's page, whole: the sun under the horizon, over it, on it, and the line alone for a time of
    // one's own, which here cannot wait; and an alarm that a version before these words set.
    SnapshotCase("daily_alarmDawn", fullMatrix = true, screen = SnapshotScreen.Page) { Alarm("Dawn", "الفجر") },
    SnapshotCase("daily_alarmMorning") { Alarm("Morning", "الصباح", "٧:٥٦ ص") },
    SnapshotCase("daily_alarmEvening") { Alarm("Evening", "المساء", "٥:٥٠ م") },
    SnapshotCase("daily_alarmOwn") { Alarm("Own", "تلاوة ٩:٠٠ م", "٩:٠٠ م", canWait = false) },
    SnapshotCase("daily_alarmOlder") {
        DailyAlarmPage(
            AlarmCall("a", dailyAt(6, 10), "تلاوة الفجر", "الحزب ٣ ، البقرة ، من الصفحة ٢٥", "٦:١٠ ص", "Dawn"),
            onRead = {},
            onLater = {},
            onNotNow = {},
        )
    },
)

/** The Mushaf's third hizb: pages 22 to 31 of البقرة. */
internal val third = HizbSpan(
    number = 3,
    firstPage = 22,
    lastPage = 31,
    surahName = "البقرة",
    from = AyahKey(2, 142),
    to = AyahKey(2, 202),
    lastSurahName = "البقرة",
)

/** And its fourth: pages 32 to 41. */
internal val fourth = third.copy(
    number = 4,
    firstPage = 32,
    lastPage = 41,
    from = AyahKey(2, 203),
    to = AyahKey(2, 252),
)

/** The Mushaf's first ten hizbs, each at the ayah and the page it begins at. */
internal val hizbs: List<HizbSpan> = listOf(
    Triple("الفاتحة", AyahKey(1, 1), 1),
    Triple("البقرة", AyahKey(2, 75), 11),
    Triple("البقرة", AyahKey(2, 142), 22),
    Triple("البقرة", AyahKey(2, 203), 32),
    Triple("البقرة", AyahKey(2, 253), 42),
    Triple("آل عمران", AyahKey(3, 15), 51),
    Triple("آل عمران", AyahKey(3, 93), 62),
    Triple("آل عمران", AyahKey(3, 171), 72),
    Triple("النساء", AyahKey(4, 24), 82),
    Triple("النساء", AyahKey(4, 88), 92),
).mapIndexed { index, (surah, from, page) ->
    HizbSpan(index + 1, firstPage = page, lastPage = page + 9, surahName = surah, from = from, to = from)
}

private const val BETWEEN_OWN = 45

private val sun = SunMinutes(dawn = 6 * 60 + 10, morning = 7 * 60 + 56, evening = 17 * 60 + 50)

/**
 * A day of the reading: [read] pages of [hizb] turned, the first [ticked] recitations read today (each a hizb, the
 * ones before the one in hand), [more] times of the person's own after the three (the second of them off), الفجر at
 * [dawnAt] where the person set it; with [alarm] المساء rings, and with [quietMorning] الصباح does not call.
 */
@Suppress("LongParameterList") // one for each thing a day's picture may differ in
internal fun day(
    begun: Boolean = true,
    read: Int = 0,
    ticked: Int = 0,
    city: Boolean = true,
    more: Int = 0,
    dawnAt: Int? = null,
    alarm: Boolean = false,
    quietMorning: Boolean = false,
    hizb: HizbSpan = third,
): DailyDay {
    val given = sun.takeIf { city }
    val times = listOf(
        DailyTime(DailyRules.DAWN, DailyKind.Dawn, own = dawnAt),
        DailyTime(
            DailyRules.MORNING,
            DailyKind.Morning,
            call = if (quietMorning) DailyCall.None else DailyCall.Notice,
        ),
        DailyTime(DailyRules.EVENING, DailyKind.Evening, call = if (alarm) DailyCall.Alarm else DailyCall.Notice),
    ) + (1..more).map { n ->
        val minute = DailyRules.OFFERED + (n - 1) * BETWEEN_OWN
        DailyTime("own$n", DailyKind.Own, on = n != 2, call = DailyCall.None, own = minute)
    }
    fun sittings(date: LocalDate) = times.map { time ->
        val minute = DailyRules.minute(time, given)
        DailySitting(time, minute, DailyRules.bySun(time, given), dailyAt(minute / 60, minute % 60, date))
    }.sortedBy { it.minute }
    return DailyDay(
        begun = begun,
        hizb = hizb,
        read = read,
        page = hizb.firstPage + read,
        sittings = sittings(DAILY_DAY).mapIndexed { index, sitting ->
            sitting.copy(hizbRead = (hizb.number - ticked + index).takeIf { index < ticked })
        },
        sun = given,
        tomorrow = sittings(DAILY_DAY.plus(DatePeriod(days = 1))).firstOrNull { it.time.on },
    )
}

/** The pages' state for [day] at [at], noon unless said: what comes next is worked out as the page does it. */
internal fun dailyState(
    day: DailyDay,
    time: String? = null,
    startFrom: HizbSpan? = null,
    finished: HizbSpan? = null,
    asking: Boolean = false,
    at: Instant = dailyAt(12),
) = DailyUiState(
    loading = false,
    day = day,
    upcoming = day.upcoming(at),
    city = "عمّان".takeIf { day.hasCity },
    time = time,
    startFrom = startFrom,
    finished = finished,
    asking = asking,
)

@Composable
private fun Daily(
    day: DailyDay,
    leaves: DailyLeaves = DailyLeaves(),
    finished: HizbSpan? = null,
    asking: Boolean = false,
    at: Instant = dailyAt(12),
) = DailyScreen(dailyState(day, finished = finished, asking = asking, at = at), {}, leaves = leaves, still = true)

@Composable
private fun Times(
    day: DailyDay,
    leaves: DailyLeaves = DailyLeaves(),
    time: String? = null,
) = DailyTimesScreen(dailyState(day, time), {}, leaves = leaves, still = true)

@Composable
private fun Hizbs(day: DailyDay, startFrom: HizbSpan? = null) =
    DailyHizbsScreen(dailyState(day, startFrom = startFrom).copy(hizbs = hizbs), {}, still = true)

@Composable
private fun Alarm(look: String, name: String, time: String = "٦:١٠ ص", canWait: Boolean = true) = DailyAlarmPage(
    AlarmCall(
        id = "a",
        at = dailyAt(6, 10),
        title = "تلاوة اليوم ، $name ، $time",
        text = "الحزب ٣ ، البقرة ، من الصفحة ٢٥",
        time = time,
        look = look,
        name = name,
        what = "الحزب ٣",
        where = "البقرة ، من الصفحة ٢٥",
        canWait = canWait,
    ),
    onRead = {},
    onLater = {},
    onNotNow = {},
)
