package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * The ذِكر page (design v10 W2c, with W2b's card while the radio is stopped) and the radio's own page (R1), each in
 * every state it has. Light and dark at 100, 130 and 200 %; the default states also at 320 dp, on a phone on its
 * side, where a page scrolls under its top bar, and on a tablet, in the column (Z6). Whatever turns or pulses is
 * held still, so a picture is the same every time. The surahs are named by the names the other pictures use.
 */
internal val dhikrSnapshots = listOf(
    SnapshotCase("dhikr", fullMatrix = true, screen = SnapshotScreen.Page) { Dhikr(RadioAir.Stopped) },
    SnapshotCase("dhikr_onAir", fullMatrix = true, screen = SnapshotScreen.Page) { Dhikr(onAir) },
    SnapshotCase("dhikr_loading") { Dhikr(RadioAir.Loading) },
    SnapshotCase("dhikr_noConnection") { Dhikr(RadioAir.NoConnection) },
    SnapshotCase("dhikr_failed") { Dhikr(RadioAir.Failed) },
    SnapshotCase("radio", fullMatrix = true) { Radio(RadioAir.Stopped) },
    SnapshotCase("radio_onAir", fullMatrix = true, screen = SnapshotScreen.Page) { Radio(onAir) },
    SnapshotCase("radio_loading") { Radio(RadioAir.Loading) },
    SnapshotCase("radio_noConnection", fullMatrix = true) { Radio(RadioAir.NoConnection) },
    SnapshotCase("radio_failed") { Radio(RadioAir.Failed) },
    // The surah's name cannot be read: the line says only that the radio is on air.
    SnapshotCase("radio_onAirUnnamed") { Radio(RadioAir.Playing(surah = null, next = null)) },
    // A timer that counts, and one that is chosen while the radio is off.
    SnapshotCase("radio_timerCounting") { Radio(onAir, SleepTimer.Thirty, minutesLeft = 12) },
    SnapshotCase("radio_timerChosen") { Radio(RadioAir.Stopped, SleepTimer.Sixty) },
    SnapshotCase("radio_timerChoices", fullMatrix = true) { Radio(onAir, SleepTimer.Fifteen, choosing = true) },
)

private val onAir = RadioAir.Playing(surah = "البقرة", next = "آل عمران")

@Composable
private fun Dhikr(radio: RadioAir) = DhikrScreen(DhikrUiState(radio), {}, still = true)

@Composable
private fun Radio(
    air: RadioAir,
    timer: SleepTimer = SleepTimer.Off,
    minutesLeft: Int? = null,
    choosing: Boolean = false,
) = RadioScreen(RadioUiState(air, timer, minutesLeft, choosing), {}, still = true)
