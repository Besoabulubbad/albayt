package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CardPair
import app.albayt.core.designsystem.component.DialLabels
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.SoonCard
import app.albayt.core.designsystem.component.StationCard
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.dhikr_daily
import app.albayt.feature.dhikr.resources.dhikr_dial_loading
import app.albayt.feature.dhikr.resources.dhikr_dial_off
import app.albayt.feature.dhikr.resources.dhikr_dial_play
import app.albayt.feature.dhikr.resources.dhikr_dial_stop
import app.albayt.feature.dhikr.resources.dhikr_radio
import app.albayt.feature.dhikr.resources.dhikr_radio_failed
import app.albayt.feature.dhikr.resources.dhikr_radio_loading
import app.albayt.feature.dhikr.resources.dhikr_radio_needs_connection
import app.albayt.feature.dhikr.resources.dhikr_radio_now
import app.albayt.feature.dhikr.resources.dhikr_radio_on_air
import app.albayt.feature.dhikr.resources.dhikr_radio_press
import app.albayt.feature.dhikr.resources.dhikr_soon
import app.albayt.feature.dhikr.resources.dhikr_station
import app.albayt.feature.dhikr.resources.dhikr_title
import org.jetbrains.compose.resources.stringResource

/**
 * The ذِكر page, stateless (design v10 W2c's top; W2b's card while the radio is stopped): the top bar with «الذكر»,
 * then the two cards side by side, «تلاوة اليوم» at the start and the radio at the end. From large text they stand
 * one over the other, and whatever does not fit scrolls under the top bar; the design system's `CardPair` lays them
 * out.
 *
 * - **«تلاوة اليوم»** keeps its place and says «قريبًا». A tap does nothing, so it is not a button (W2c's caption).
 * - **The radio's card plays in place.** Its dial's button starts the radio and stops it; the rest of the card
 *   opens the radio's own page (R1). What the card shows:
 *
 *   | The radio | The dial | The line | Dot and outline |
 *   |---|---|---|---|
 *   | stopped | the play | «اضغط للاستماع» | none |
 *   | its sound on its way | the two bars, a ring turning | «يُحمَّل الصوت» | none |
 *   | on air | the two bars | «الآن: سورة الكهف» | both |
 *   | no connection | the play | «تحتاج اتصالًا» | none |
 *   | failed | the play | «تعذّر تشغيل الإذاعة» | none |
 *
 *   After a failure the dial stays the play, and a press tries again: the page learns that a connection is missing
 *   only from a try that failed, so it never knows that the next one will.
 * - **Nothing stands under the cards.** The live's part comes with the live (stage 5).
 *
 * With [still], whatever turns or pulses is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
fun DhikrScreen(
    state: DhikrUiState,
    onIntent: (DhikrIntent) -> Unit,
    modifier: Modifier = Modifier,
    still: Boolean = false,
) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(
            title = stringResource(Res.string.dhikr_title),
            back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DhikrIntent.Back) },
        )
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            CardPair(
                first = {
                    SoonCard(
                        stringResource(Res.string.dhikr_daily),
                        stringResource(Res.string.dhikr_soon),
                        AppIcon.DailyReading,
                    )
                },
                second = {
                    StationCard(
                        title = stringResource(Res.string.dhikr_radio),
                        station = stringResource(Res.string.dhikr_station),
                        line = cardLine(state.radio),
                        state = state.radio.cardDial(),
                        labels = dialLabels(),
                        onDial = { onIntent(DhikrIntent.PlayRadio) },
                        onOpen = { onIntent(DhikrIntent.OpenRadio) },
                        still = still,
                    )
                },
            )
        }
    }
}

/** The card's one line under the station's name. */
@Composable
private fun cardLine(radio: RadioAir): String = when (radio) {
    RadioAir.Stopped -> stringResource(Res.string.dhikr_radio_press)
    RadioAir.Loading -> stringResource(Res.string.dhikr_radio_loading)
    is RadioAir.Playing -> radio.surah?.let { stringResource(Res.string.dhikr_radio_now, it) }
        ?: stringResource(Res.string.dhikr_radio_on_air)
    RadioAir.NoConnection -> stringResource(Res.string.dhikr_radio_needs_connection)
    RadioAir.Failed -> stringResource(Res.string.dhikr_radio_failed)
}

/** The card's dial: after a failure it is the play again, so that a press tries again. */
private fun RadioAir.cardDial(): DialState = when (this) {
    RadioAir.Loading -> DialState.Loading
    is RadioAir.Playing -> DialState.Playing
    RadioAir.Stopped, RadioAir.NoConnection, RadioAir.Failed -> DialState.Stopped
}

/** What the dial's button says aloud, on the card and on the radio's own page. */
@Composable
internal fun dialLabels() = DialLabels(
    play = stringResource(Res.string.dhikr_dial_play),
    stop = stringResource(Res.string.dhikr_dial_stop),
    loading = stringResource(Res.string.dhikr_dial_loading),
    off = stringResource(Res.string.dhikr_dial_off),
)
