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

/**
 * «تلاوة اليوم» (ADR 0062; docs/specs/screens/daily-reading.md): the page before the beginning and in the middle of
 * a hizb, with each line it may have to say, its two sheets, the failure, and the alarm's page for each place of
 * the sun. Light and dark at 100, 130 and 200 %; the default states also at 320 dp, on a phone on its side and on a
 * tablet. The hizb is the Mushaf's third, by its real pages; the times are Amman's on a winter day.
 */
internal val dailySnapshots = listOf(
    SnapshotCase("daily_new", fullMatrix = true, screen = SnapshotScreen.Page) { Daily(day(begun = false)) },
    SnapshotCase("daily", fullMatrix = true, screen = SnapshotScreen.Page) { Daily(day(read = 3, ticked = 1)) },
    // No city: three fixed times, and the line that opens the moon's page.
    SnapshotCase("daily_noCity", fullMatrix = true) { Daily(day(begun = false, city = false)) },
    // Notifications closed, and an alarm the phone may ring late: both lines, each with its press.
    SnapshotCase("daily_notAllowed", fullMatrix = true) {
        Daily(day(read = 3, alarm = true), leaves = DailyLeaves(notifications = false, exact = false))
    },
    // Six times, the most there are: «أضف وقتًا» is gone, one is off, one is the person's own.
    SnapshotCase("daily_six") { Daily(day(read = 9, more = 3)) },
    SnapshotCase("daily_failed") { DailyScreen(DailyUiState(loading = false, failed = true), {}, still = true) },
    SnapshotCase("daily_loading") { DailyScreen(DailyUiState(), {}, still = true) },
    // A recitation's sheet: by the sun; the person's own time with the way back; one the person added.
    SnapshotCase("daily_time", fullMatrix = true) { Daily(day(read = 3), time = DailyRules.DAWN) },
    SnapshotCase("daily_timeOwn", fullMatrix = true) {
        Daily(day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN)
    },
    SnapshotCase("daily_timeAdded") { Daily(day(read = 3, more = 1), time = "own1") },
    // A phone with no alarm of the app's offers two calls.
    SnapshotCase("daily_timeNoAlarm") {
        Daily(day(read = 3), time = DailyRules.EVENING, leaves = DailyLeaves(alarms = false))
    },
    SnapshotCase("daily_startFrom", fullMatrix = true) { Daily(day(read = 3), startFrom = third.copy(number = 7)) },
    // The alarm's page, whole: the sun under the horizon, over it, on it, and none for a time of one's own.
    SnapshotCase("daily_alarmDawn", fullMatrix = true, screen = SnapshotScreen.Page) {
        Alarm("Dawn", "تلاوة الفجر")
    },
    SnapshotCase("daily_alarmMorning") { Alarm("Morning", "تلاوة الصباح", "٧:٥٦ ص") },
    SnapshotCase("daily_alarmEvening") { Alarm("Evening", "تلاوة المساء", "٥:٥٠ م") },
    SnapshotCase("daily_alarmOwn") { Alarm("Own", "تلاوة أخرى", "٩:٠٠ م") },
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

private const val BETWEEN_OWN = 45

private val sun = SunMinutes(dawn = 6 * 60 + 10, morning = 7 * 60 + 56, evening = 17 * 60 + 50)

/**
 * A day of the reading: [read] pages of the third hizb turned, the first [ticked] recitations read today, [more]
 * times of the person's own after the three (the second of them off), الفجر at [dawnAt] where the person set it,
 * and with [alarm] المساء rings.
 */
internal fun day(
    begun: Boolean = true,
    read: Int = 0,
    ticked: Int = 0,
    city: Boolean = true,
    more: Int = 0,
    dawnAt: Int? = null,
    alarm: Boolean = false,
): DailyDay {
    val given = sun.takeIf { city }
    val evening = if (alarm) DailyCall.Alarm else DailyCall.Notice
    val times = listOf(
        DailyTime(DailyRules.DAWN, DailyKind.Dawn, own = dawnAt),
        DailyTime(DailyRules.MORNING, DailyKind.Morning),
        DailyTime(DailyRules.EVENING, DailyKind.Evening, call = evening),
    ) + (1..more).map { n ->
        val minute = DailyRules.OFFERED + (n - 1) * BETWEEN_OWN
        DailyTime("own$n", DailyKind.Own, on = n != 2, call = DailyCall.None, own = minute)
    }
    val sittings = times.map { time ->
        val minute = DailyRules.minute(time, given)
        DailySitting(time, minute, DailyRules.bySun(time, given), dailyAt(minute / 60, minute % 60))
    }.sortedBy { it.minute }
    return DailyDay(
        begun = begun,
        hizb = third,
        read = read,
        page = third.firstPage + read,
        sittings = sittings.mapIndexed { index, sitting -> sitting.copy(read = index < ticked) },
        sun = given,
    )
}

@Composable
private fun Daily(
    day: DailyDay,
    leaves: DailyLeaves = DailyLeaves(),
    time: String? = null,
    startFrom: HizbSpan? = null,
) = DailyScreen(
    DailyUiState(loading = false, day = day, time = time, startFrom = startFrom),
    {},
    leaves = leaves,
    still = true,
)

@Composable
private fun Alarm(look: String, title: String, time: String = "٦:١٠ ص") = DailyAlarmPage(
    AlarmCall("a", dailyAt(6, 10), title, "الحزب ٣ ، البقرة ، من الصفحة ٢٥", time, look),
    onRead = {},
    onLater = {},
    onNotNow = {},
)
