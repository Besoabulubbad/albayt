package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.StationNow
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlin.time.Instant

/**
 * The ذِكر page (design v10 W2c, with W2b's card while the radio is stopped), the radio's own page (R1) and the
 * sheet of its settings (R3), each in every state it has. Light and dark at 100, 130 and 200 %; the default states
 * also at 320 dp, on a phone on its side, where a page scrolls under its top bar, and on a tablet, in the column
 * (Z6). Whatever turns or pulses is held still, so a picture is the same every time. The surahs are named by the
 * names the other pictures use.
 */
internal val dhikrSnapshots = listOf(
    SnapshotCase("dhikr", fullMatrix = true, screen = SnapshotScreen.Page) { Dhikr(RadioAir.Stopped) },
    SnapshotCase("dhikr_onAir", fullMatrix = true, screen = SnapshotScreen.Page) { Dhikr(onAir) },
    // The line an owner shows everyone (O8), of the eighty letters it may have.
    SnapshotCase("dhikr_announcement", fullMatrix = true, screen = SnapshotScreen.Page) {
        Dhikr(DhikrUiState(announcement = LONGEST_LINE), day(read = 3))
    },
    // The card of the daily reading (W2c) before the beginning; with a hizb not opened yet; after the day's last
    // recitation, where what comes next is tomorrow's; with every recitation off; and before the day is read.
    SnapshotCase("dhikr_dailyNew", fullMatrix = true) { Dhikr(DhikrUiState(), day(begun = false)) },
    SnapshotCase("dhikr_dailyNotOpened") { Dhikr(DhikrUiState(), day(read = 0)) },
    SnapshotCase("dhikr_dailyTomorrow", fullMatrix = true) { Dhikr(DhikrUiState(), day(read = 3), dailyAt(19)) },
    SnapshotCase("dhikr_dailyOff") { DhikrScreen(DhikrUiState(), {}, still = true, daily = day(read = 3)) },
    SnapshotCase("dhikr_dailyUnread") { DhikrScreen(DhikrUiState(), {}, still = true) },
    SnapshotCase("dhikr_loading") { Dhikr(RadioAir.Loading) },
    SnapshotCase("dhikr_noConnection") { Dhikr(RadioAir.NoConnection) },
    SnapshotCase("dhikr_failed") { Dhikr(RadioAir.Failed) },
    SnapshotCase("radio", fullMatrix = true) { Radio(RadioAir.Stopped) },
    SnapshotCase("radio_onAir", fullMatrix = true, screen = SnapshotScreen.Page) { Radio(onAir) },
    SnapshotCase("radio_loading") { Radio(RadioAir.Loading) },
    SnapshotCase("radio_noConnection", fullMatrix = true) { Radio(RadioAir.NoConnection) },
    SnapshotCase("radio_failed") { Radio(RadioAir.Failed) },
    // «المحطات» (R2): while one is heard, and with another chosen while nothing plays.
    SnapshotCase("radio_stations", fullMatrix = true) { Stations(onAir) },
    SnapshotCase("radio_stationsChosen") { Stations(RadioAir.Stopped, Reciter.MuhammadAyyub) },
    // The surah's name cannot be read: the line says only that the radio is on air.
    SnapshotCase("radio_onAirUnnamed") { Radio(RadioAir.Playing(surah = null, next = null)) },
    // A timer that counts, and one that is chosen while the radio is off.
    SnapshotCase("radio_timerCounting") { Radio(onAir, SleepTimer.Thirty, minutesLeft = 12) },
    SnapshotCase("radio_timerChosen") { Radio(RadioAir.Stopped, SleepTimer.Sixty) },
    // «إعدادات الإذاعة» (R3) as it opens the first time, and with a timer that counts and the switch on.
    SnapshotCase("radio_settings", fullMatrix = true) { Radio(onAir, settings = true) },
    SnapshotCase("radio_settingsCounting", fullMatrix = true) {
        Radio(onAir, SleepTimer.Thirty, minutesLeft = 12, autoplay = true, settings = true)
    },
    // The ayah on air is heard out; and the longest of the words for the time left, also at 320 dp.
    SnapshotCase("radio_settingsEnding") { Radio(onAir, SleepTimer.Fifteen, minutesLeft = 0, settings = true) },
    SnapshotCase("radio_settingsOneMinute", fullMatrix = true) {
        Radio(onAir, SleepTimer.Sixty, minutesLeft = 1, settings = true)
    },
)

private const val LONGEST_LINE = "بث جديد يوم الجمعة بعد صلاة الفجر ، نقرأ فيه الحزب الأول معًا ، ونسمع منكم بعده"

private val onAir = RadioAir.Playing(surah = "البقرة", next = "آل عمران")

@Composable
private fun Dhikr(radio: RadioAir) = Dhikr(DhikrUiState(radio), day(read = 3))

/** ذِكر with the daily reading's card as the day at [at] gives it: noon, unless said. */
@Composable
private fun Dhikr(state: DhikrUiState, daily: DailyDay, at: Instant = dailyAt(12)) =
    DhikrScreen(state, {}, still = true, daily = daily, nextDaily = daily.upcoming(at))

private val ON_AIR = listOf("البقرة", "آل عمران", "يس", "الكهف")

@Composable
private fun Stations(air: RadioAir, station: Reciter = Reciter.AliJaber) = RadioScreen(
    RadioUiState(
        air,
        station = station,
        stations = Reciter.entries.zip(ON_AIR) { who, surah -> StationNow(who, surah) },
        stationsOpen = true,
    ),
    {},
    still = true,
)

@Composable
private fun Radio(
    air: RadioAir,
    timer: SleepTimer = SleepTimer.Off,
    minutesLeft: Int? = null,
    autoplay: Boolean = false,
    settings: Boolean = false,
) = RadioScreen(RadioUiState(air, timer, minutesLeft, autoplay, settings), {}, still = true)
