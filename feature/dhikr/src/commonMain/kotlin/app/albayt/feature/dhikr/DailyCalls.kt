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
import app.albayt.core.domain.DailyReading
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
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
import app.albayt.feature.dhikr.resources.daily_call_line
import app.albayt.feature.dhikr.resources.daily_channel
import app.albayt.feature.dhikr.resources.daily_channel_about
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
        combine(reading.kept, reading.chosenCity) { kept, city -> kept to city }.collectLatest {
            val (ring, say) = reading.calls().partition { it.time.call == DailyCall.Alarm && alarms.supported }
            val zone = clock.timeZone
            if (reminders.supported) reminders.replace(words.channel(), say.map { words.reminder(it) })
            if (alarms.supported) {
                alarms.replace(
                    words.alarm(),
                    ring.map { call ->
                        val at = call.at.toLocalDateTime(zone)
                        words.alarm(call, at.hour, at.minute)
                    },
                )
            }
        }
    }

    /**
     * The Mushaf page an alarm's «اقرأ الآن» opens: where the person is in the hizb in hand. Null while the
     * Mushaf's parts cannot be read; the reading's own page then says so.
     */
    suspend fun pageToRead(): Int? = (reading.day.first() as? AppResult.Success)?.value?.page

    companion object {
        /** The kind a quiet call is on, and what a press on one says it came from. */
        const val DAILY = "daily"
    }
}

/** What a call says. It names the recitation, the hizb and where it goes on from; it never holds a verse. */
internal class DailyCallWords {
    private val format = AppFormatter(AppLanguage.Arabic)

    suspend fun channel(): ReminderChannel = ReminderChannel(
        id = DailyCallSync.DAILY,
        name = getString(Res.string.daily_channel),
        about = getString(Res.string.daily_channel_about),
        heard = true,
    )

    suspend fun alarm(): AlarmWords = AlarmWords(
        name = getString(Res.string.daily_alarm_channel),
        about = getString(Res.string.daily_alarm_channel_about),
        read = getString(Res.string.daily_alarm_read),
        later = getString(Res.string.daily_alarm_later),
        notNow = getString(Res.string.daily_alarm_not_now),
        quiet = channel(),
    )

    suspend fun reminder(call: DailyCallAt): Reminder = Reminder(id(call), call.at, title(call), line(call))

    suspend fun alarm(call: DailyCallAt, hour: Int, minute: Int): AlarmCall = AlarmCall(
        id = id(call),
        at = call.at,
        title = title(call),
        text = line(call),
        time = format.clock(hour, minute),
        look = call.time.kind.name,
    )

    private fun id(call: DailyCallAt): String = "${call.time.id}-${call.at.epochSeconds}"

    private suspend fun title(call: DailyCallAt): String = getString(call.time.kind.title())

    /** «الحزب ٣ ، البقرة ، من الصفحة ٢٢» */
    private suspend fun line(call: DailyCallAt): String = getString(
        Res.string.daily_call_line,
        format.digits(call.hizb.number),
        call.hizb.surahName,
        format.digits(call.page),
    )
}

/**
 * The page of a daily reading's alarm that rings (ADR 0062): [call] as it was set, with the sun where its recitation
 * has it (under the horizon for «الفجر», over it for «الصباح», on it for «المساء», none for a time of the person's
 * own), and the three answers in the reading's words. The caller owns the window, the ringing and what each answer
 * does.
 */
@Composable
fun DailyAlarmPage(
    call: AlarmCall,
    onRead: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlarmPage(
        words = AlarmPageWords(
            title = call.title,
            time = call.time,
            line = call.text,
            read = stringResource(Res.string.daily_alarm_read),
            later = stringResource(Res.string.daily_alarm_later),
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
