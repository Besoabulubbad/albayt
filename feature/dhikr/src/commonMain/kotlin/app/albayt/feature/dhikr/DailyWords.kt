package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.HizbSpan
import app.albayt.core.domain.SunMinutes
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_begin
import app.albayt.feature.dhikr.resources.daily_by_sun
import app.albayt.feature.dhikr.resources.daily_call_alarm
import app.albayt.feature.dhikr.resources.daily_call_none
import app.albayt.feature.dhikr.resources.daily_call_notice
import app.albayt.feature.dhikr.resources.daily_continue
import app.albayt.feature.dhikr.resources.daily_dawn
import app.albayt.feature.dhikr.resources.daily_dawn_title
import app.albayt.feature.dhikr.resources.daily_evening
import app.albayt.feature.dhikr.resources.daily_evening_title
import app.albayt.feature.dhikr.resources.daily_morning
import app.albayt.feature.dhikr.resources.daily_morning_title
import app.albayt.feature.dhikr.resources.daily_off
import app.albayt.feature.dhikr.resources.daily_own
import app.albayt.feature.dhikr.resources.daily_progress
import app.albayt.feature.dhikr.resources.daily_read_hizb
import app.albayt.feature.dhikr.resources.daily_read_today
import app.albayt.feature.dhikr.resources.daily_where
import app.albayt.feature.dhikr.resources.daily_where_two
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A recitation's name on its row: «الفجر», «الصباح», «المساء», «تلاوة أخرى». */
internal fun DailyKind.word(): StringResource = when (this) {
    DailyKind.Dawn -> Res.string.daily_dawn
    DailyKind.Morning -> Res.string.daily_morning
    DailyKind.Evening -> Res.string.daily_evening
    DailyKind.Own -> Res.string.daily_own
}

/** A recitation as its sheet, its notification and its alarm name it: «تلاوة الفجر». */
internal fun DailyKind.title(): StringResource = when (this) {
    DailyKind.Dawn -> Res.string.daily_dawn_title
    DailyKind.Morning -> Res.string.daily_morning_title
    DailyKind.Evening -> Res.string.daily_evening_title
    DailyKind.Own -> Res.string.daily_own
}

internal fun DailyCall.word(): StringResource = when (this) {
    DailyCall.None -> Res.string.daily_call_none
    DailyCall.Notice -> Res.string.daily_call_notice
    DailyCall.Alarm -> Res.string.daily_call_alarm
}

/** What the sun gives a recitation of this kind today; null for a time the person added. */
internal fun SunMinutes.of(kind: DailyKind): Int? = when (kind) {
    DailyKind.Dawn -> dawn
    DailyKind.Morning -> morning
    DailyKind.Evening -> evening
    DailyKind.Own -> null
}

internal fun AppFormatter.clockAt(minute: Int): String =
    clock(minute / DailyRules.MINUTES_IN_AN_HOUR, minute % DailyRules.MINUTES_IN_AN_HOUR)

/** «الصفحة ٤ من ١٠»: the page the person is on, counted from the hizb's first. */
@Composable
internal fun DailyDay.progress(format: AppFormatter): String =
    stringResource(Res.string.daily_progress, format.digits(read + 1), format.digits(hizb.pages))

/** «البقرة ، من الصفحة ٢٢ إلى ٣١», or «من البقرة إلى آل عمران ، …» for a hizb that ends in another surah. */
@Composable
internal fun HizbSpan.where(format: AppFormatter): String = if (surahName == lastSurahName) {
    stringResource(Res.string.daily_where, surahName, format.digits(firstPage), format.digits(lastPage))
} else {
    stringResource(
        Res.string.daily_where_two,
        surahName,
        lastSurahName,
        format.digits(firstPage),
        format.digits(lastPage),
    )
}

/** The page's one filled button: «ابدأ» before the beginning, then «تابع من الصفحة …» or «اقرأ الحزب …». */
@Composable
internal fun DailyDay.action(format: AppFormatter): String = when {
    !begun -> stringResource(Res.string.daily_begin)
    read > 0 -> stringResource(Res.string.daily_continue, format.digits(page))
    else -> stringResource(Res.string.daily_read_hizb, format.digits(hizb.number))
}

/** A recitation's line on its row: «٥:١٢ ص ، مع الشمس ، منبّه», with «قُرئت اليوم» after a hizb ticked it. */
@Composable
internal fun DailySitting.line(format: AppFormatter, alarms: Boolean): String {
    if (!time.on) return stringResource(Res.string.daily_off)
    // A phone with no alarm of the app's shows an alarm as what it will be there: a notification.
    val call = if (time.call == DailyCall.Alarm && !alarms) DailyCall.Notice else time.call
    return format.parts(
        listOfNotNull(
            format.clockAt(minute),
            stringResource(Res.string.daily_by_sun).takeIf { bySun },
            stringResource(call.word()),
            stringResource(Res.string.daily_read_today).takeIf { read },
        ),
    )
}
