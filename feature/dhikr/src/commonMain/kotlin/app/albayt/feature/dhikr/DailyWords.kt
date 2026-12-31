package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.DailyUpcoming
import app.albayt.core.domain.HizbSpan
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_ayahs
import app.albayt.feature.dhikr.resources.daily_ayahs_two
import app.albayt.feature.dhikr.resources.daily_begin_hizb
import app.albayt.feature.dhikr.resources.daily_by_sun
import app.albayt.feature.dhikr.resources.daily_call_alarm
import app.albayt.feature.dhikr.resources.daily_call_alarm_line
import app.albayt.feature.dhikr.resources.daily_call_none
import app.albayt.feature.dhikr.resources.daily_call_none_line
import app.albayt.feature.dhikr.resources.daily_call_notice
import app.albayt.feature.dhikr.resources.daily_call_notice_line
import app.albayt.feature.dhikr.resources.daily_continue
import app.albayt.feature.dhikr.resources.daily_dawn
import app.albayt.feature.dhikr.resources.daily_dawn_follows
import app.albayt.feature.dhikr.resources.daily_dawn_title
import app.albayt.feature.dhikr.resources.daily_evening
import app.albayt.feature.dhikr.resources.daily_evening_follows
import app.albayt.feature.dhikr.resources.daily_evening_title
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_morning
import app.albayt.feature.dhikr.resources.daily_morning_follows
import app.albayt.feature.dhikr.resources.daily_morning_title
import app.albayt.feature.dhikr.resources.daily_next
import app.albayt.feature.dhikr.resources.daily_next_tomorrow
import app.albayt.feature.dhikr.resources.daily_no_leave
import app.albayt.feature.dhikr.resources.daily_off
import app.albayt.feature.dhikr.resources.daily_own_at
import app.albayt.feature.dhikr.resources.daily_pages_few
import app.albayt.feature.dhikr.resources.daily_pages_many
import app.albayt.feature.dhikr.resources.daily_pages_of_few
import app.albayt.feature.dhikr.resources.daily_pages_of_many
import app.albayt.feature.dhikr.resources.daily_where
import app.albayt.feature.dhikr.resources.daily_where_two
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The mark before a recitation's name: the sun where it is at that time; a clock for a time the person added. */
internal fun DailyKind.mark(): AppIcon = when (this) {
    DailyKind.Dawn -> AppIcon.SunDawn
    DailyKind.Morning -> AppIcon.SunMorning
    DailyKind.Evening -> AppIcon.SunEvening
    DailyKind.Own -> AppIcon.Alarm
}

/** What each of the three follows, said after its time («مع أول الضوء»); a time the person added follows nothing. */
internal fun DailyKind.follows(): StringResource? = when (this) {
    DailyKind.Dawn -> Res.string.daily_dawn_follows
    DailyKind.Morning -> Res.string.daily_morning_follows
    DailyKind.Evening -> Res.string.daily_evening_follows
    DailyKind.Own -> null
}

internal fun DailyCall.word(): StringResource = when (this) {
    DailyCall.None -> Res.string.daily_call_none
    DailyCall.Notice -> Res.string.daily_call_notice
    DailyCall.Alarm -> Res.string.daily_call_alarm
}

/** What a way of calling does, under its name in a recitation's sheet. */
internal fun DailyCall.line(): StringResource = when (this) {
    DailyCall.None -> Res.string.daily_call_none_line
    DailyCall.Notice -> Res.string.daily_call_notice_line
    DailyCall.Alarm -> Res.string.daily_call_alarm_line
}

internal fun AppFormatter.clockAt(minute: Int): String =
    clock(minute / DailyRules.MINUTES_IN_AN_HOUR, minute % DailyRules.MINUTES_IN_AN_HOUR)

/** A recitation's name on its row: «الفجر», «الصباح», «المساء»; one the person added is named by its time. */
@Composable
internal fun DailySitting.name(format: AppFormatter): String = when (time.kind) {
    DailyKind.Dawn -> stringResource(Res.string.daily_dawn)
    DailyKind.Morning -> stringResource(Res.string.daily_morning)
    DailyKind.Evening -> stringResource(Res.string.daily_evening)
    DailyKind.Own -> stringResource(Res.string.daily_own_at, format.clockAt(minute))
}

/** A recitation as its sheet and the Mushaf's bar name it: «تلاوة الفجر», «تلاوة ١٠:٠٠ م». */
@Composable
internal fun DailySitting.title(format: AppFormatter): String = when (time.kind) {
    DailyKind.Dawn -> stringResource(Res.string.daily_dawn_title)
    DailyKind.Morning -> stringResource(Res.string.daily_morning_title)
    DailyKind.Evening -> stringResource(Res.string.daily_evening_title)
    DailyKind.Own -> stringResource(Res.string.daily_own_at, format.clockAt(minute))
}

/** How a recitation calls on this phone: an alarm is a notification where the phone has no alarm of the app's. */
internal fun DailySitting.call(alarms: Boolean): DailyCall =
    if (time.call == DailyCall.Alarm && !alarms) DailyCall.Notice else time.call

/** «الحزب ٣». */
@Composable
internal fun HizbSpan.name(format: AppFormatter): String = stringResource(Res.string.daily_hizb, format.digits(number))

/**
 * «٣ من ١٠ صفحات» once the hizb is opened, and «١٠ صفحات» before. The noun follows the count before it: «صفحات» to
 * ten, «صفحة» above.
 */
@Composable
internal fun DailyDay.progress(format: AppFormatter, whole: Boolean = false): String {
    val few = hizb.pages <= FEW
    val pages = format.digits(hizb.pages)
    return when {
        whole -> stringResource(
            if (few) Res.string.daily_pages_of_few else Res.string.daily_pages_of_many,
            pages,
            pages,
        )
        opened -> stringResource(
            if (few) Res.string.daily_pages_of_few else Res.string.daily_pages_of_many,
            format.digits(read),
            pages,
        )
        else -> stringResource(if (few) Res.string.daily_pages_few else Res.string.daily_pages_many, pages)
    }
}

/** «١٠ من ١٠ صفحات»: a hizb that is finished. */
@Composable
internal fun HizbSpan.whole(format: AppFormatter): String = stringResource(
    if (pages <= FEW) Res.string.daily_pages_of_few else Res.string.daily_pages_of_many,
    format.digits(pages),
    format.digits(pages),
)

/** «البقرة ، من الصفحة ٢٢ إلى ٣١», or «من البقرة إلى آل عمران ، …» for a hizb that ends in another surah. */
@Composable
internal fun HizbSpan.where(format: AppFormatter): String = if (surahName == lastSurahName) {
    stringResource(Res.string.daily_where, format.surah(surahName), format.digits(firstPage), format.digits(lastPage))
} else {
    stringResource(
        Res.string.daily_where_two,
        format.surah(surahName),
        format.surah(lastSurahName),
        format.digits(firstPage),
        format.digits(lastPage),
    )
}

/** «البقرة ١٤٢ إلى ٢٠٢», or «البقرة ٢٥٣ إلى آل عمران ١٤»: a finished hizb by its first and last ayah. */
@Composable
internal fun HizbSpan.ayahs(format: AppFormatter): String = if (surahName == lastSurahName) {
    stringResource(Res.string.daily_ayahs, format.surah(surahName), format.digits(from.ayah), format.digits(to.ayah))
} else {
    stringResource(
        Res.string.daily_ayahs_two,
        format.surah(surahName),
        format.digits(from.ayah),
        format.surah(lastSurahName),
        format.digits(to.ayah),
    )
}

/** The day's one filled button: «تابع من الصفحة ٢٥» in a hizb that is opened, «ابدأ الحزب ٣» in one that is not. */
@Composable
internal fun DailyDay.action(format: AppFormatter): String = if (opened) {
    stringResource(Res.string.daily_continue, format.digits(page))
} else {
    stringResource(Res.string.daily_begin_hizb, format.digits(hizb.number))
}

/** «المساء ، ٥:٣٧ م», and for tomorrow's «الفجر ، غدًا ٦:٠٨ ص». */
@Composable
internal fun DailyUpcoming.words(format: AppFormatter): String = stringResource(
    if (tomorrow) Res.string.daily_next_tomorrow else Res.string.daily_next,
    sitting.name(format),
    format.clockAt(sitting.minute),
)

/**
 * A recitation's line on «أوقات التلاوة»: «٦:٠٨ ص ، مع الشمس ، منبّه». One the person added is named by its time
 * already, so its line is how it calls. Where the phone does not let the app notify, a recitation that would call
 * says so in the place of how; one that is off says «متوقفة».
 */
@Composable
internal fun DailySitting.line(format: AppFormatter, leaves: DailyLeaves): String {
    val call = call(leaves.alarms)
    val how = when {
        !time.on -> stringResource(Res.string.daily_off)
        call != DailyCall.None && !leaves.notifications -> stringResource(Res.string.daily_no_leave)
        else -> stringResource(call.word())
    }
    return format.parts(
        listOfNotNull(
            format.clockAt(minute).takeIf { time.kind != DailyKind.Own },
            stringResource(Res.string.daily_by_sun).takeIf { bySun },
            how,
        ),
    )
}

/** To ten the noun is «صفحات». */
private const val FEW = 10
