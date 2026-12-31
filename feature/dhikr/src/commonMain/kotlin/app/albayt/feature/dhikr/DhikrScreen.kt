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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CardPair
import app.albayt.core.designsystem.component.DailyCard
import app.albayt.core.designsystem.component.DailyCardFirst
import app.albayt.core.designsystem.component.DailyCardNext
import app.albayt.core.designsystem.component.DialLabels
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.StationCard
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyUpcoming
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.ui.NetworkLeaveSheet
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_begin
import app.albayt.feature.dhikr.resources.daily_card_first
import app.albayt.feature.dhikr.resources.daily_card_said
import app.albayt.feature.dhikr.resources.daily_card_said_alone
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
import app.albayt.feature.dhikr.resources.dhikr_station
import app.albayt.feature.dhikr.resources.dhikr_title
import org.jetbrains.compose.resources.stringResource

/**
 * The ذِكر page, stateless (design v10 W2c, W2 and W2b; W2b's card while the radio is stopped): the top bar with
 * «الذكر», then the two cards side by side, «تلاوة اليوم» at the start and the radio at the end. From large text they
 * stand one over the other, and whatever does not fit scrolls under the top bar; the design system's `CardPair` lays
 * them out.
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
 * - **Under the top bar stands the announcement line** while an owner shows one (O8: "everyone sees it at the top of
 *   ذِكر"), as the board's quiet line (`.sysl`): words only, nothing to press, and gone when it is turned off.
 * - **Under the cards stands the live's part** ([live]; W2, W2b, E3), in a build that has the service: a live on
 *   air, the lives to come with «ذكّرني», or why the schedule is not known ([LiveSection]). In a build with no
 *   service nothing stands there, and the page is as it has been since it was built. [mayNotify] is whether the
 *   phone lets the app notify: where it does not, «ذكّرني» asks first, in a sheet over the page (X1). «استمع» asks in
 *   the same manner where the phone keeps the devices of its network from the app (W2d).
 *
 * - **The card «تلاوة اليوم»** shows the hizb in hand, how far the person is in it and the recitation that comes
 *   next ([daily], the daily reading's own day, and [nextDaily]; ADR 0062); before the beginning, what the reading
 *   is and «ابدأ». A press opens the reading's page.
 *   Until the day is read the card has its title alone.
 *
 * With [still], whatever turns or pulses is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
fun DhikrScreen(
    state: DhikrUiState,
    onIntent: (DhikrIntent) -> Unit,
    modifier: Modifier = Modifier,
    still: Boolean = false,
    live: ScheduleUiState = ScheduleUiState(),
    onLive: (ScheduleIntent) -> Unit = {},
    mayNotify: Boolean = true,
    daily: DailyDay? = null,
    nextDaily: DailyUpcoming? = null,
) {
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        DhikrPage(state, onIntent, still, live, onLive, mayNotify, daily, nextDaily)
        SaidLine(live.said, onLive)
        LeaveSheet(live, onLive, still)
        NetworkLeaveSheet(
            visible = live.askingNetwork,
            onAllow = { onLive(ScheduleIntent.AllowNetwork(orSettings = false)) },
            onLater = { onLive(ScheduleIntent.NetworkLater) },
            reducedMotion = still,
        )
    }
}

@Composable
private fun DhikrPage(
    state: DhikrUiState,
    onIntent: (DhikrIntent) -> Unit,
    still: Boolean,
    live: ScheduleUiState,
    onLive: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    daily: DailyDay?,
    nextDaily: DailyUpcoming?,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(Res.string.dhikr_title),
            back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DhikrIntent.Back) },
        )
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            if (state.announcement != null) {
                SystemLine(
                    AppFormatter(LocalAppLanguage.current).written(state.announcement),
                )
            }
            CardPair(
                first = {
                    DailyCardOf(daily, nextDaily) { onIntent(DhikrIntent.OpenDaily) }
                },
                second = {
                    StationCard(
                        title = stringResource(Res.string.dhikr_radio),
                        station = stringResource(Res.string.dhikr_station),
                        line = cardLine(state.radio, AppFormatter(LocalAppLanguage.current)),
                        state = state.radio.cardDial(),
                        labels = dialLabels(),
                        onDial = { onIntent(DhikrIntent.PlayRadio) },
                        onOpen = { onIntent(DhikrIntent.OpenRadio) },
                        still = still,
                    )
                },
            )
            LiveSection(live, onLive, mayNotify, still)
        }
    }
}

/** The card's one line under the station's name. */
@Composable
private fun cardLine(radio: RadioAir, format: AppFormatter): String = when (radio) {
    RadioAir.Stopped -> stringResource(Res.string.dhikr_radio_press)
    RadioAir.Loading -> stringResource(Res.string.dhikr_radio_loading)
    is RadioAir.Playing -> radio.surah?.let { stringResource(Res.string.dhikr_radio_now, format.surah(it)) }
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

/**
 * The card «تلاوة اليوم» (W2c): the hizb in hand, how far in it, and the recitation that comes [next] with its time;
 * before the beginning, what the reading is and «ابدأ». Until the day is read it has its title alone.
 */
@Composable
private fun DailyCardOf(day: DailyDay?, next: DailyUpcoming?, onOpen: () -> Unit) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val title = stringResource(Res.string.dhikr_daily)
    val hizb = day?.hizb?.name(format).orEmpty()
    val progress = day?.progress(format).orEmpty()
    val upcoming = next?.words(format)
    DailyCard(
        title = title,
        hizb = hizb,
        progress = progress,
        read = day?.read ?: 0,
        pages = day?.hizb?.pages ?: 0,
        onOpen = onOpen,
        next = next?.let { DailyCardNext(it.sitting.time.kind.mark(), upcoming.orEmpty()) },
        first = DailyCardFirst(
            line = stringResource(Res.string.daily_card_first),
            begin = stringResource(Res.string.daily_begin),
        ).takeIf { day != null && !day.begun },
        said = when {
            day == null || !day.begun -> null
            upcoming != null -> stringResource(Res.string.daily_card_said, hizb, progress, upcoming)
            else -> stringResource(Res.string.daily_card_said_alone, hizb, progress)
        },
    )
}
