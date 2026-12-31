package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.designsystem.component.AlarmPage
import app.albayt.core.designsystem.component.AlarmPageWords
import app.albayt.core.designsystem.component.SunAt
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyCallAt
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyPlace
import app.albayt.core.domain.DailyReading
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.spokenLanguage
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.platform.AlarmCall
import app.albayt.core.platform.AlarmWords
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_alarm_channel
import app.albayt.feature.dhikr.resources.daily_alarm_channel_about
import app.albayt.feature.dhikr.resources.daily_alarm_later
import app.albayt.feature.dhikr.resources.daily_alarm_not_now
import app.albayt.feature.dhikr.resources.daily_alarm_read
import app.albayt.feature.dhikr.resources.daily_alarm_said
import app.albayt.feature.dhikr.resources.daily_alarm_title
import app.albayt.feature.dhikr.resources.daily_call_line
import app.albayt.feature.dhikr.resources.daily_call_title
import app.albayt.feature.dhikr.resources.daily_call_where
import app.albayt.feature.dhikr.resources.daily_channel
import app.albayt.feature.dhikr.resources.daily_channel_about
import app.albayt.feature.dhikr.resources.daily_dawn
import app.albayt.feature.dhikr.resources.daily_evening
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_morning
import app.albayt.feature.dhikr.resources.daily_own_at
import app.albayt.feature.dhikr.resources.daily_title
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Keeps the phone's notifications and alarms in step with the daily reading (ADR 0062). For as long as the app is
 * on screen, every change of what is kept (a time, a call, the place, a hizb finished) and of the city works the
 * coming month's calls out again and sets them in the place of the old ones; and since it also does so each time
 * the app opens, the month ahead moves with the person.
 *
 * A recitation that asks for a notification is a reminder on the reading's own kind ([DAILY]); one that asks for an
 * alarm is an alarm where the phone has the app's alarm, and a notification where it has not.
 */
class DailyCallSync(
    private val reading: DailyReading,
    private val reminders: Reminders,
    private val alarms: Alarms,
    private val clock: AppClock,
) {
    private val words = DailyCallWords()

    suspend fun keep() {
        if (!reminders.supported && !alarms.supported) return
        var place: DailyPlace? = null
        combine(reading.kept, reading.chosenCity) { kept, city -> kept to city }.collectLatest { (kept, _) ->
            // The person read on: the line that called to this hizb has done its work.
            if (place != null && place != kept.place) reminders.dismiss(DAILY)
            place = kept.place
            val (ring, say) = reading.calls().partition { it.time.call == DailyCall.Alarm && alarms.supported }
            val zone = clock.timeZone
            if (reminders.supported) {
                reminders.replace(words.channel(), say.map { words.reminder(it, it.at.toLocalDateTime(zone)) })
            }
            if (alarms.supported) {
                alarms.replace(words.alarm(), ring.map { words.alarm(it, it.at.toLocalDateTime(zone), kept.snooze) })
            }
        }
    }

    /**
     * The Mushaf page an alarm's «اقرأ الآن» opens: where the person is in the hizb in hand. Null while the
     * Mushaf's parts cannot be read; the reading's own page then says so.
     */
    private suspend fun pageToRead(): Int? = (reading.day.first() as? AppResult.Success)?.value?.page

    /**
     * The pages a call's press opens over the page that is on [top], in order: the reading's page, unless it is
     * there already, then the Mushaf at the place in the reading's mode, unless it is the one on top or the
     * Mushaf's parts cannot be read. The quiet line that called has done its work and leaves the phone.
     */
    suspend fun read(top: AppNavKey?): List<AppNavKey> {
        reminders.dismiss(DAILY)
        if (top is MushafKey && top.daily) return emptyList()
        val page = pageToRead()
        return listOfNotNull(
            DailyReadingKey.takeIf { top != DailyReadingKey },
            page?.let { MushafKey(page = it, daily = true) },
        )
    }

    companion object {
        /** The kind a quiet call is on, and what a press on one says it came from. */
        const val DAILY = "daily"
    }
}

/**
 * What a call says (the board's T6). It names the recitation, the hizb and where it goes on from; it never holds a
 * verse. The quiet kind shows one line at a time, with «اقرأ الآن» under it.
 */
internal class DailyCallWords {
    private val format get() = AppFormatter(spokenLanguage())

    suspend fun channel(): ReminderChannel = ReminderChannel(
        id = DailyCallSync.DAILY,
        name = getString(Res.string.daily_channel),
        about = getString(Res.string.daily_channel_about),
        heard = true,
        action = getString(Res.string.daily_alarm_read),
        oneAtATime = true,
    )

    suspend fun alarm(): AlarmWords = AlarmWords(
        name = getString(Res.string.daily_alarm_channel),
        about = getString(Res.string.daily_alarm_channel_about),
        read = getString(Res.string.daily_alarm_read),
        later = getString(Res.string.daily_alarm_later),
        notNow = getString(Res.string.daily_alarm_not_now),
        quiet = channel(),
    )

    /** «تلاوة اليوم ، المساء» over «الحزب ٣ ، البقرة ، من الصفحة ٢٥». */
    suspend fun reminder(call: DailyCallAt, at: LocalDateTime): Reminder = Reminder(
        id = id(call),
        at = call.at,
        title = getString(Res.string.daily_call_title, name(call, at)),
        text = line(call),
        // It goes at the next recitation's time (T6).
        until = call.until,
    )

    /** «تلاوة اليوم ، الفجر ، ٦:٠٨ ص» over the same line, with the page's own words apart. */
    suspend fun alarm(call: DailyCallAt, at: LocalDateTime, canWait: Boolean): AlarmCall {
        val time = format.clock(at.hour, at.minute)
        return AlarmCall(
            id = id(call),
            at = call.at,
            title = if (call.time.kind == DailyKind.Own) {
                getString(Res.string.daily_call_title, time)
            } else {
                getString(Res.string.daily_alarm_title, name(call, at), time)
            },
            text = line(call),
            time = time,
            look = call.time.kind.name,
            name = name(call, at),
            what = getString(Res.string.daily_hizb, format.digits(call.hizb.number)),
            where = getString(Res.string.daily_call_where, format.surah(call.hizb.surahName), format.digits(call.page)),
            canWait = canWait,
        )
    }

    private fun id(call: DailyCallAt): String = "${call.time.id}-${call.at.epochSeconds}"

    /** «الفجر», «الصباح», «المساء»; one the person added is named by its time. */
    private suspend fun name(call: DailyCallAt, at: LocalDateTime): String = when (call.time.kind) {
        DailyKind.Dawn -> getString(Res.string.daily_dawn)
        DailyKind.Morning -> getString(Res.string.daily_morning)
        DailyKind.Evening -> getString(Res.string.daily_evening)
        DailyKind.Own -> getString(Res.string.daily_own_at, format.clock(at.hour, at.minute))
    }

    /** «الحزب ٣ ، البقرة ، من الصفحة ٢٢» */
    private suspend fun line(call: DailyCallAt): String = getString(
        Res.string.daily_call_line,
        format.digits(call.hizb.number),
        format.surah(call.hizb.surahName),
        format.digits(call.page),
    )
}

/**
 * The page of a daily reading's alarm that rings (ADR 0062; the board's T5): [call] as it was set, with the sun
 * where its recitation has it (under the horizon for «الفجر», over it for «الصباح», on it for «المساء», the line
 * alone for a time of the person's own), and its answers in the reading's words: three, or two where the person
 * turned «بعد عشر دقائق» off. The caller owns the window, the dark look, the ringing and what each answer does.
 *
 * An alarm that was set by a version before the page had its own words shows the notification's two lines.
 */
@Composable
fun DailyAlarmPage(
    call: AlarmCall,
    onRead: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = call.name.ifEmpty { call.title }
    val what = call.what.ifEmpty { call.text }
    AlarmPage(
        words = AlarmPageWords(
            over = stringResource(Res.string.daily_title),
            name = name,
            clock = call.time.substringBeforeLast(' '),
            half = call.time.substringAfterLast(' ', ""),
            hizb = what,
            where = call.where,
            said = stringResource(Res.string.daily_alarm_said, name, call.time, what, call.where),
            read = stringResource(Res.string.daily_alarm_read),
            later = stringResource(Res.string.daily_alarm_later).takeIf { call.canWait },
            notNow = stringResource(Res.string.daily_alarm_not_now),
        ),
        sun = when (call.look) {
            DailyKind.Dawn.name -> SunAt.Under
            DailyKind.Morning.name -> SunAt.Over
            DailyKind.Evening.name -> SunAt.On
            else -> null
        },
        onRead = onRead,
        onLater = onLater,
        onNotNow = onNotNow,
        modifier = modifier,
    )
}

/**
 * Keeps the daily reading's calls in step for as long as the app is on screen ([DailyCallSync]). The app's shell
 * holds it, so the calls are worked out again each time the app opens, whether or not the reading's page is.
 */
@Composable
fun DailyCallKeeper() {
    val sync = koinInject<DailyCallSync>()
    LaunchedEffect(sync) { sync.keep() }
}
