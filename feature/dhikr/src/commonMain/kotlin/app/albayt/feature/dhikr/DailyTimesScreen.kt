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
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyRules
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_add
import app.albayt.feature.dhikr.resources.daily_alarm_group
import app.albayt.feature.dhikr.resources.daily_alarm_sound
import app.albayt.feature.dhikr.resources.daily_alarm_sound_line
import app.albayt.feature.dhikr.resources.daily_city
import app.albayt.feature.dhikr.resources.daily_city_line
import app.albayt.feature.dhikr.resources.daily_of_all
import app.albayt.feature.dhikr.resources.daily_place
import app.albayt.feature.dhikr.resources.daily_place_at
import app.albayt.feature.dhikr.resources.daily_recitations
import app.albayt.feature.dhikr.resources.daily_snooze
import app.albayt.feature.dhikr.resources.daily_snooze_line
import app.albayt.feature.dhikr.resources.daily_start_from
import app.albayt.feature.dhikr.resources.daily_times
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.radio_switch_off
import app.albayt.feature.dhikr.resources.radio_switch_on
import org.jetbrains.compose.resources.stringResource

/**
 * «أوقات التلاوة» (the board's T4, and T7's note): everything about the daily reading that a person sets, on one
 * page, one press from «تلاوة اليوم» and from the row «تلاوة اليوم» of الإعدادات.
 *
 * - **«التلاوات»:** a row for each recitation in the order of the day, with its time, whether that is the sun's,
 *   and how it calls; its switch turns it off and on, and a press on the row opens its sheet. «أضف تلاوة» while
 *   there is room.
 * - **«المنبّه»**, on a phone that has the app's alarm: its sound, which the phone keeps and shows, and whether
 *   the alarm's page offers «بعد عشر دقائق».
 * - **«الموضع»:** the hizb in hand and the page, and «ابدأ من حزب آخر».
 * - **«المدينة»:** the city the sun's times are for.
 *
 * Where an alarm is set and the phone does not let it ring at its exact minute, a note at the top says so with the
 * way to the phone's settings. **States** are the daily page's: its bar alone while the day is read, the failure
 * with «أعد المحاولة», and content.
 */
@Composable
fun DailyTimesScreen(
    state: DailyUiState,
    onIntent: (DailyIntent) -> Unit,
    modifier: Modifier = Modifier,
    leaves: DailyLeaves = DailyLeaves(),
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val day = state.day
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column {
            TopBar(
                title = stringResource(Res.string.daily_times),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DailyIntent.Back) },
            )
            when {
                state.failed -> DailyFailed(onIntent)
                day != null -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24),
                ) {
                    Times(state, day, format, leaves, onIntent)
                }
            }
        }
        DailySheets(state, format, leaves, still, onIntent)
    }
}

@Composable
private fun Times(
    state: DailyUiState,
    day: DailyDay,
    format: AppFormatter,
    leaves: DailyLeaves,
    onIntent: (DailyIntent) -> Unit,
) {
    val on = stringResource(Res.string.radio_switch_on)
    val off = stringResource(Res.string.radio_switch_off)
    val rings = day.sittings.any { it.time.on && it.time.call == DailyCall.Alarm }
    if (leaves.alarms && rings && !leaves.exact) {
        ExactNote(leaves, Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.s8))
    }
    SectionHeader(stringResource(Res.string.daily_recitations), Modifier.padding(top = Space.s12))
    RowList {
        day.sittings.forEach { sitting ->
            ListRow(
                title = sitting.name(format),
                subtitle = sitting.line(format, leaves),
                icon = sitting.time.kind.mark(),
                trailing = RowTrailing.Toggle(
                    checked = sitting.time.on,
                    onCheckedChange = { onIntent(DailyIntent.Switch(sitting.time.id, it)) },
                    onLabel = on,
                    offLabel = off,
                ),
                onClick = { onIntent(DailyIntent.OpenTime(sitting.time.id)) },
            )
        }
        if (day.mayAdd) {
            ListRow(
                title = stringResource(Res.string.daily_add),
                icon = AppIcon.Add,
                onClick = { onIntent(DailyIntent.Add) },
            )
        }
    }
    if (leaves.alarms) {
        SectionHeader(stringResource(Res.string.daily_alarm_group), Modifier.padding(top = Space.s16))
        RowList {
            ListRow(
                title = stringResource(Res.string.daily_alarm_sound),
                subtitle = stringResource(Res.string.daily_alarm_sound_line),
                icon = AppIcon.AlarmSound,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(DailyIntent.Sound) },
            )
            ListRow(
                title = stringResource(Res.string.daily_snooze),
                subtitle = stringResource(Res.string.daily_snooze_line),
                icon = AppIcon.Alarm,
                trailing = RowTrailing.Toggle(
                    checked = day.snooze,
                    onCheckedChange = { onIntent(DailyIntent.Snooze(it)) },
                    onLabel = on,
                    offLabel = off,
                ),
            )
        }
    }
    SectionHeader(stringResource(Res.string.daily_place), Modifier.padding(top = Space.s16))
    RowList {
        ListRow(
            title = stringResource(
                Res.string.daily_of_all,
                format.digits(day.hizb.number),
                format.digits(DailyRules.HIZBS),
            ),
            subtitle = stringResource(
                Res.string.daily_place_at,
                format.surah(day.hizb.surahName),
                format.digits(day.page),
            ),
            icon = AppIcon.Quran,
        )
        ListRow(
            title = stringResource(Res.string.daily_start_from),
            icon = AppIcon.Index,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(DailyIntent.OpenHizbs) },
        )
    }
    SectionHeader(stringResource(Res.string.daily_city), Modifier.padding(top = Space.s16))
    RowList {
        CityRow(state.city, day, format, stringResource(Res.string.daily_city_line), onIntent)
    }
}
