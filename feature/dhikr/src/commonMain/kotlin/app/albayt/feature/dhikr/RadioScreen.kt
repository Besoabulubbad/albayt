package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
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
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.dhikr_radio_failed
import app.albayt.feature.dhikr.resources.dhikr_radio_loading
import app.albayt.feature.dhikr.resources.dhikr_radio_on_air
import app.albayt.feature.dhikr.resources.dhikr_radio_press
import app.albayt.feature.dhikr.resources.dhikr_station
import app.albayt.feature.dhikr.resources.radio_about
import app.albayt.feature.dhikr.resources.radio_choice_change
import app.albayt.feature.dhikr.resources.radio_needs_connection
import app.albayt.feature.dhikr.resources.radio_next
import app.albayt.feature.dhikr.resources.radio_on_air_now
import app.albayt.feature.dhikr.resources.radio_open_surah
import app.albayt.feature.dhikr.resources.radio_open_surah_about
import app.albayt.feature.dhikr.resources.radio_retry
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
import app.albayt.feature.dhikr.resources.radio_station_about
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
 * - «المحطة» says the one station there is, «علي جابر ، حفص عن عاصم». It opens nothing, so it has no arrow and is
 *   not a button: the list of stations (R2) comes when there is a second one.
 * - «مؤقت النوم» says what is chosen, in the radio's own words («مطفأ», «١٥ د», «٣٠ د», «ساعة»), or the time left
 *   while a timer counts («بقيت ١٢ دقيقة»). A press opens its choices in a sheet, the one the reading settings use
 *   for theirs: a head, one list, and a check on the choice that holds. It is not drawn until the choice is read.
 * - «افتح السورة التي تُتلى» opens the Mushaf at the ayah on air.
 *
 * The gear of the board's top bar is not drawn: the radio's settings (R3) are not built, and a control whose place
 * does not exist is not drawn.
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
            )
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                Head(state.air, onIntent, still)
                Rows(state, format, onIntent)
                BasicText(
                    stringResource(Res.string.radio_about),
                    style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s4),
                )
            }
        }
        ModalSheet(
            visible = state.choosingTimer && state.sleepTimer != null,
            onDismiss = { onIntent(RadioIntent.TimerChoices(open = false)) },
            reducedMotion = still || LocalReducedMotion.current,
        ) {
            TimerChoices(state.sleepTimer ?: SleepTimer.Off, format, onIntent)
        }
    }
}

@Composable
private fun Head(air: RadioAir, onIntent: (RadioIntent) -> Unit, still: Boolean) {
    val failed = air == RadioAir.NoConnection || air == RadioAir.Failed
    RadioHead(
        station = stringResource(Res.string.dhikr_station),
        state = air.pageDial(),
        labels = dialLabels(),
        onDial = { onIntent(RadioIntent.Dial) },
        line = headLine(air),
        next = (air as? RadioAir.Playing)?.next?.let { stringResource(Res.string.radio_next, it) },
        action = if (failed) stringResource(Res.string.radio_retry) else null,
        onAction = if (failed) ({ onIntent(RadioIntent.Retry) }) else null,
        still = still,
    )
}

/** The head's one line under the station's name. */
@Composable
private fun headLine(air: RadioAir): String = when (air) {
    RadioAir.Stopped -> stringResource(Res.string.dhikr_radio_press)
    RadioAir.Loading -> stringResource(Res.string.dhikr_radio_loading)
    is RadioAir.Playing -> air.surah?.let { stringResource(Res.string.radio_on_air_now, it) }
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
    RowList {
        // One station: the row says which, and opens nothing. A screen reader hears its two lines as one.
        ListRow(
            stringResource(Res.string.radio_station),
            modifier = Modifier.semantics(mergeDescendants = true) {},
            subtitle = stringResource(Res.string.radio_station_about),
            icon = AppIcon.OnAir,
        )
        Divider()
        val timer = state.sleepTimer
        if (timer != null) {
            val change = stringResource(Res.string.radio_choice_change)
            val left = state.sleepMinutesLeft
            ListRow(
                stringResource(Res.string.radio_sleep),
                modifier = Modifier.semantics { onClick(label = change, action = null) },
                subtitle = left?.let { pluralString(SleepLeft, it, format.digits(it)) } ?: timer.words(format),
                icon = AppIcon.SleepTimer,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(RadioIntent.TimerChoices(open = true)) },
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
 * The timer's choices, in the sheet the reading settings use for theirs (not drawn on the board:
 * docs/design-requests.md, "Decided, not asked"): the row's name as its head, one list, and a still check on the
 * choice that holds, which a screen reader hears as selected. A press chooses and closes the sheet; the choice
 * that holds closes it too, and starts the time of a timer that counts over.
 */
@Composable
private fun TimerChoices(held: SleepTimer, format: AppFormatter, onIntent: (RadioIntent) -> Unit) {
    // The board keeps 8 between a sheet's head and its list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        BasicText(
            stringResource(Res.string.radio_sleep),
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
        RowList(inSheet = true) {
            SleepTimer.entries.forEachIndexed { index, timer ->
                if (index > 0) Divider()
                val said = timer.said(format)
                ListRow(
                    title = timer.words(format),
                    // The phone's own word says which choice holds; «١٥ د» is heard as «١٥ دقيقة».
                    modifier = Modifier.semantics {
                        selected = timer == held
                        contentDescription = said
                    },
                    trailing = if (timer == held) RowTrailing.Check else RowTrailing.None,
                    onClick = { onIntent(RadioIntent.ChooseTimer(timer)) },
                )
            }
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
