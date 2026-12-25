package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CardPair
import app.albayt.core.designsystem.component.DialLabels
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.SoonCard
import app.albayt.core.designsystem.component.StationCard
import app.albayt.core.designsystem.component.Toast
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
import app.albayt.feature.dhikr.resources.dhikr_soon
import app.albayt.feature.dhikr.resources.dhikr_station
import app.albayt.feature.dhikr.resources.dhikr_title
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * The ذِكر page, stateless (design v10 W2c's top, with the radio's card as W2b draws it stopped): the top bar with
 * «الذكر», then the two cards side by side, «تلاوة اليوم» at the start and the radio at the end. From large text
 * they stand one over the other, and whatever does not fit scrolls under the top bar; the design system's `CardPair`
 * lays them out.
 *
 * - **«تلاوة اليوم»** keeps its place and says «قريبًا». A tap does nothing, so it is not a button (W2c's caption).
 * - **The radio's card is stopped,** always: the radio cannot play yet. It shows the dial with the play, the
 *   station's name and «قريبًا» under it. It never says what is on air, since the app does not know; and it does
 *   not say «اضغط للاستماع», since a press cannot play yet.
 * - **A press on the card or on its dial** says «قريبًا» in a line of confirmation for four seconds, as a closed
 *   place of the main page does, and goes nowhere.
 * - **Nothing stands under the cards.** The live's part comes with the live (stage 5).
 */
@Composable
fun DhikrScreen(state: DhikrUiState, onIntent: (DhikrIntent) -> Unit, modifier: Modifier = Modifier) {
    val soon = stringResource(Res.string.dhikr_soon)
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column {
            TopBar(
                title = stringResource(Res.string.dhikr_title),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DhikrIntent.Back) },
            )
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                CardPair(
                    first = { SoonCard(stringResource(Res.string.dhikr_daily), soon, AppIcon.DailyReading) },
                    second = {
                        StationCard(
                            title = stringResource(Res.string.dhikr_radio),
                            station = stringResource(Res.string.dhikr_station),
                            line = soon,
                            state = DialState.Stopped,
                            labels = dialLabels(),
                            onDial = { onIntent(DhikrIntent.PlayRadio) },
                            onOpen = { onIntent(DhikrIntent.OpenRadio) },
                        )
                    },
                )
            }
        }
        if (state.soon) {
            LaunchedEffect(Unit) {
                delay(SOON_MS)
                onIntent(DhikrIntent.SoonShown)
            }
            // A page that is left while the line shows takes it down, or the line would be there again on return.
            DisposableEffect(Unit) { onDispose { onIntent(DhikrIntent.SoonShown) } }
            Toast(
                text = soon,
                icon = AppIcon.Locked,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Space.screenGutter)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** What the dial's button says aloud. Only the first is heard for now: the dial is stopped. */
@Composable
private fun dialLabels() = DialLabels(
    play = stringResource(Res.string.dhikr_dial_play),
    stop = stringResource(Res.string.dhikr_dial_stop),
    loading = stringResource(Res.string.dhikr_dial_loading),
    off = stringResource(Res.string.dhikr_dial_off),
)

/** How long the line «قريبًا» stays: as long as on the main page. */
private const val SOON_MS = 4_000L
