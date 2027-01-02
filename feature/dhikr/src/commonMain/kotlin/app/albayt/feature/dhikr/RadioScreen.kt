package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RadioHead
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetLabel
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.Plural
import app.albayt.core.ui.StationChoices
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.said
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.dhikr_radio_failed
import app.albayt.feature.dhikr.resources.dhikr_radio_loading
import app.albayt.feature.dhikr.resources.dhikr_radio_now
import app.albayt.feature.dhikr.resources.dhikr_radio_on_air
import app.albayt.feature.dhikr.resources.dhikr_radio_press
import app.albayt.feature.dhikr.resources.radio_about
import app.albayt.feature.dhikr.resources.radio_autoplay
import app.albayt.feature.dhikr.resources.radio_autoplay_about
import app.albayt.feature.dhikr.resources.radio_choice_change
import app.albayt.feature.dhikr.resources.radio_needs_connection
import app.albayt.feature.dhikr.resources.radio_next
import app.albayt.feature.dhikr.resources.radio_on_air_now
import app.albayt.feature.dhikr.resources.radio_open_surah
import app.albayt.feature.dhikr.resources.radio_open_surah_about
import app.albayt.feature.dhikr.resources.radio_retry
import app.albayt.feature.dhikr.resources.radio_settings
import app.albayt.feature.dhikr.resources.radio_sleep
import app.albayt.feature.dhikr.resources.radio_sleep_ending
import app.albayt.feature.dhikr.resources.radio_sleep_hour
import app.albayt.feature.dhikr.resources.radio_sleep_left_few
import app.albayt.feature.dhikr.resources.radio_sleep_left_many
import app.albayt.feature.dhikr.resources.radio_sleep_left_one
import app.albayt.feature.dhikr.resources.radio_sleep_left_two
import app.albayt.feature.dhikr.resources.radio_sleep_minutes
import app.albayt.feature.dhikr.resources.radio_sleep_minutes_said
import app.albayt.feature.dhikr.resources.radio_sleep_off
import app.albayt.feature.dhikr.resources.radio_station
import app.albayt.feature.dhikr.resources.radio_stations
import app.albayt.feature.dhikr.resources.radio_stations_about
import app.albayt.feature.dhikr.resources.radio_switch_off
import app.albayt.feature.dhikr.resources.radio_switch_on
import app.albayt.feature.dhikr.resources.radio_title
import org.jetbrains.compose.resources.stringResource

/**
 * «إذاعة القرآن», stateless (design v10 R1): the top bar, the head with the dial, the page's three rows and the
 * line that says what a station is. Whatever does not fit scrolls under the top bar.
 *
 * **The head, state by state** (the design system's `RadioHead` draws it):
 *
 * | The radio | The dial | The line | Under it |
 * |---|---|---|---|
 * | stopped | the play | «اضغط للاستماع» | nothing |
 * | its sound on its way | the two bars, a ring turning | «يُحمَّل الصوت» | nothing |
 * | on air | the two bars | the on-air dot, «على الهواء ، الآن: سورة الكهف» | «بعدها: سورة مريم» |
 * | no connection | off: faded, not pressable | «الإذاعة تحتاج اتصالًا» | «أعد المحاولة» |
 * | failed | the play | «تعذّر تشغيل الإذاعة» | «أعد المحاولة» |
 *
 * A radio has no pause: the two bars stop it, and a screen reader hears «أوقف الإذاعة».
 *
 * **The rows** are the same in every state:
 * - «المحطة» says the station by its reciter's name and nothing else: the app names no riwayah (the owner, 26 December
 *   2026). A press opens the stations (R2, [Stations]).
 * - «مؤقت النوم» says what is chosen, in the radio's own words («مطفأ», «١٥ د», «٣٠ د», «ساعة»), or the time left
 *   while a timer counts («بقيت ١٢ دقيقة»). A press opens the radio's settings, where it is chosen. It is not drawn
 *   until the choice is read.
 * - «افتح السورة التي تُتلى» opens the Mushaf at the ayah on air.
 *
 * **The gear** of the top bar opens «إعدادات الإذاعة» (R3) in a sheet over the page ([RadioSettings]).
 *
 * With [still], whatever turns or pulses is held still, and the sheet comes without moving: so do the theme's
 * reduced motion and the pictures.
 */
@Composable
fun RadioScreen(
    state: RadioUiState,
    onIntent: (RadioIntent) -> Unit,
    modifier: Modifier = Modifier,
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column {
            TopBar(
                title = stringResource(Res.string.radio_title),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(RadioIntent.Back) },
                actions = listOf(
                    TopBarAction(
                        icon = AppIcon.Settings,
                        label = stringResource(Res.string.radio_settings),
                        onClick = { onIntent(RadioIntent.Settings(open = true)) },
                    ),
                ),
            )
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                Head(state.air, state.station.said(), format, onIntent, still)
                Rows(state, format, onIntent)
                BasicText(
                    stringResource(Res.string.radio_about),
                    style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s4),
                )
            }
        }
        val timer = state.sleepTimer
        val autoplay = state.autoplay
        ModalSheet(
            // Not before the kept choices are read: a sheet that showed «مطفأ» first would say what is not so.
            visible = state.settingsOpen && timer != null && autoplay != null,
            onDismiss = { onIntent(RadioIntent.Settings(open = false)) },
            reducedMotion = still || LocalReducedMotion.current,
        ) {
            RadioSettings(timer ?: SleepTimer.Off, state.sleepMinutesLeft, autoplay == true, format, onIntent)
        }
        ModalSheet(
            visible = state.stationsOpen,
            onDismiss = { onIntent(RadioIntent.Stations(open = false)) },
            reducedMotion = still || LocalReducedMotion.current,
        ) {
            Stations(state, format, onIntent)
        }
    }
}

@Composable
private fun Head(
    air: RadioAir,
    station: String,
    format: AppFormatter,
    onIntent: (RadioIntent) -> Unit,
    still: Boolean,
) {
    val failed = air == RadioAir.NoConnection || air == RadioAir.Failed
    RadioHead(
        station = station,
        state = air.pageDial(),
        labels = dialLabels(),
        onDial = { onIntent(RadioIntent.Dial) },
        line = headLine(air, format),
        next = (air as? RadioAir.Playing)?.next?.let { stringResource(Res.string.radio_next, format.surah(it)) },
        action = if (failed) stringResource(Res.string.radio_retry) else null,
        onAction = if (failed) ({ onIntent(RadioIntent.Retry) }) else null,
        still = still,
    )
}

/** The head's one line under the station's name. */
@Composable
private fun headLine(air: RadioAir, format: AppFormatter): String = when (air) {
    RadioAir.Stopped -> stringResource(Res.string.dhikr_radio_press)
    RadioAir.Loading -> stringResource(Res.string.dhikr_radio_loading)
    is RadioAir.Playing -> air.surah?.let { stringResource(Res.string.radio_on_air_now, format.surah(it)) }
        ?: stringResource(Res.string.dhikr_radio_on_air)
    RadioAir.NoConnection -> stringResource(Res.string.radio_needs_connection)
    RadioAir.Failed -> stringResource(Res.string.dhikr_radio_failed)
}

/** The page's dial: off with no connection, as the answers ask; «أعد المحاولة» stands under it. */
private fun RadioAir.pageDial(): DialState = when (this) {
    RadioAir.Loading -> DialState.Loading
    is RadioAir.Playing -> DialState.Playing
    RadioAir.NoConnection -> DialState.Off
    RadioAir.Stopped, RadioAir.Failed -> DialState.Stopped
}

@Composable
private fun Rows(state: RadioUiState, format: AppFormatter, onIntent: (RadioIntent) -> Unit) {
    val change = stringResource(Res.string.radio_choice_change)
    RowList {
        ListRow(
            stringResource(Res.string.radio_station),
            modifier = Modifier.semantics { onClick(label = change, action = null) },
            subtitle = state.station.said(),
            icon = AppIcon.OnAir,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(RadioIntent.Stations(open = true)) },
        )
        Divider()
        val timer = state.sleepTimer
        if (timer != null) {
            val left = state.sleepMinutesLeft
            ListRow(
                stringResource(Res.string.radio_sleep),
                modifier = Modifier.semantics { onClick(label = change, action = null) },
                subtitle = left?.let { pluralString(SleepLeft, it, format.digits(it)) } ?: timer.words(format),
                icon = AppIcon.SleepTimer,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(RadioIntent.Settings(open = true)) },
            )
            Divider()
        }
        ListRow(
            stringResource(Res.string.radio_open_surah),
            subtitle = stringResource(Res.string.radio_open_surah_about),
            icon = AppIcon.Quran,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(RadioIntent.OpenSurah) },
        )
    }
}

/**
 * «المحطات» (design v10 R2), the sheet the row «المحطة» opens: a station for each reciter, each with the surah it is on
 * now, and under them what changing the station does. The four bars stand at the end of the one that is heard.
 */
@Composable
private fun Stations(state: RadioUiState, format: AppFormatter, onIntent: (RadioIntent) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        BasicText(
            stringResource(Res.string.radio_stations),
            style = AppTheme.text.title.copy(color = AppTheme.colors.text),
            modifier = Modifier.padding(bottom = Space.s10).semantics { heading() },
        )
        StationChoices(
            chosen = state.station,
            onChoose = { onIntent(RadioIntent.ChooseStation(it)) },
            heard = state.station.takeIf { state.air is RadioAir.Playing },
        ) { reciter ->
            val surah = state.stations.firstOrNull { it.reciter == reciter }?.surah
            surah?.let { stringResource(Res.string.dhikr_radio_now, format.surah(it)) }
        }
        BasicText(
            stringResource(Res.string.radio_stations_about),
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(top = Space.s12),
        )
    }
}

/**
 * «إعدادات الإذاعة» (design v10 R3), the sheet the gear opens: its title, «مؤقت النوم» as four segments, and the
 * switches that do something today.
 *
 * - **«مؤقت النوم»** is chosen here and nowhere else. A press on a segment chooses it and the sheet stays; a press
 *   on the one that holds starts the time of a timer that counts over. While a timer counts, the time left stands
 *   at the end of the label's line, and under the label where the two no longer share a line ([SheetLabel]), in
 *   the words the page's own row says it with ([left]); «١٥ د» is heard as «١٥ دقيقة».
 * - **«شغّلها عند فتح ذِكر»,** with «تكمل آخر محطة», is a switch whose whole row is pressed.
 * - **Not drawn,** because each would do nothing today (docs/specs/screens/dhikr.md, "The radio's settings (R3)"):
 *   «أوقفها عند بدء البث», «توفير البيانات» and «أظهرها على شاشة القفل».
 */
@Composable
private fun RadioSettings(
    timer: SleepTimer,
    left: Int?,
    autoplay: Boolean,
    format: AppFormatter,
    onIntent: (RadioIntent) -> Unit,
) {
    // The board's own gaps, where a sheet's parts are 12 apart: 10 under the title, 6 under a label.
    Column(Modifier.fillMaxWidth()) {
        BasicText(
            stringResource(Res.string.radio_settings),
            style = AppTheme.text.title.copy(color = AppTheme.colors.text),
            modifier = Modifier.padding(bottom = Space.s10).semantics { heading() },
        )
        SheetLabel(
            stringResource(Res.string.radio_sleep),
            Modifier.padding(start = Space.s2, end = Space.s2, bottom = Space.s6),
            note = left?.let { pluralString(SleepLeft, it, format.digits(it)) },
        )
        val timers = SleepTimer.entries
        SegmentedControl(
            options = timers.map { it.words(format) },
            selected = timers.indexOf(timer),
            onSelect = { onIntent(RadioIntent.ChooseTimer(timers[it])) },
            modifier = Modifier.fillMaxWidth(),
            said = timers.map { it.said(format) },
        )
        RowList(Modifier.padding(top = Space.s12), inSheet = true) {
            ListRow(
                stringResource(Res.string.radio_autoplay),
                subtitle = stringResource(Res.string.radio_autoplay_about),
                trailing = RowTrailing.Toggle(
                    checked = autoplay,
                    onCheckedChange = { onIntent(RadioIntent.Autoplay(it)) },
                    onLabel = stringResource(Res.string.radio_switch_on),
                    offLabel = stringResource(Res.string.radio_switch_off),
                ),
            )
        }
    }
}

/** «مطفأ», «١٥ د», «٣٠ د», «ساعة»: the radio's own words for its timer (R1, R3). */
@Composable
private fun SleepTimer.words(format: AppFormatter): String = when (this) {
    SleepTimer.Off -> stringResource(Res.string.radio_sleep_off)
    SleepTimer.Sixty -> stringResource(Res.string.radio_sleep_hour)
    SleepTimer.Fifteen, SleepTimer.Thirty -> stringResource(Res.string.radio_sleep_minutes, format.digits(minutes))
}

/** The same choices as a screen reader hears them: «١٥ دقيقة» for «١٥ د». */
@Composable
private fun SleepTimer.said(format: AppFormatter): String = when (this) {
    SleepTimer.Off -> stringResource(Res.string.radio_sleep_off)
    SleepTimer.Sixty -> stringResource(Res.string.radio_sleep_hour)
    SleepTimer.Fifteen, SleepTimer.Thirty ->
        stringResource(Res.string.radio_sleep_minutes_said, format.digits(minutes))
}

/**
 * The time left on a timer that counts: «بقيت دقيقة واحدة»، «بقيت دقيقتان»، «بقيت ٥ دقائق»، «بقيت ١٢ دقيقة». With
 * none left the ayah on air is heard to its end: «حتى نهاية الآية».
 */
private val SleepLeft = Plural(
    zero = Res.string.radio_sleep_ending,
    one = Res.string.radio_sleep_left_one,
    two = Res.string.radio_sleep_left_two,
    few = Res.string.radio_sleep_left_few,
    many = Res.string.radio_sleep_left_many,
    other = Res.string.radio_sleep_left_many,
)
