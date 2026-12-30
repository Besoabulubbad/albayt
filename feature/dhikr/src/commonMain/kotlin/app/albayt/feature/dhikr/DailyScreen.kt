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
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.HizbInHand
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.NoticeCard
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
import app.albayt.feature.dhikr.resources.daily_city_action
import app.albayt.feature.dhikr.resources.daily_city_line
import app.albayt.feature.dhikr.resources.daily_city_title
import app.albayt.feature.dhikr.resources.daily_exact_action
import app.albayt.feature.dhikr.resources.daily_exact_line
import app.albayt.feature.dhikr.resources.daily_exact_title
import app.albayt.feature.dhikr.resources.daily_failed_title
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_khatma
import app.albayt.feature.dhikr.resources.daily_no_count
import app.albayt.feature.dhikr.resources.daily_notify_action
import app.albayt.feature.dhikr.resources.daily_notify_line
import app.albayt.feature.dhikr.resources.daily_notify_title
import app.albayt.feature.dhikr.resources.daily_of_all
import app.albayt.feature.dhikr.resources.daily_recommend
import app.albayt.feature.dhikr.resources.daily_start_from
import app.albayt.feature.dhikr.resources.daily_times
import app.albayt.feature.dhikr.resources.daily_title
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.live_retry
import org.jetbrains.compose.resources.stringResource

/**
 * «تلاوة اليوم» (ADR 0062, docs/specs/screens/daily-reading.md). The board's T1 to T4 are an older idea of it; until
 * the designer's round 5 every piece here is one of the board's own.
 *
 * From the top: the hizb in hand with its pages as marks and the page's one filled button; the lines that have
 * something to say (no city, notifications closed, an alarm that may be late), each with its one press; «أوقات
 * التلاوة», a row for each recitation in the order of the day, and «أضف وقتًا» while there is room; the
 * recommendation, said once; and «الختمة» with «ابدأ من حزب آخر».
 *
 * **States:** while the day is read the page is its bar alone; where the Mushaf's parts cannot be read it says so
 * with «أعد المحاولة»; everything else is content. It needs no network, no account and no place.
 *
 * With [still] the sheets come without moving, as with reduced motion.
 */
@Composable
fun DailyScreen(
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
                title = stringResource(Res.string.daily_title),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DailyIntent.Back) },
            )
            when {
                state.failed -> NoticeCard(
                    title = stringResource(Res.string.daily_failed_title),
                    text = "",
                    modifier = Modifier.padding(horizontal = Space.screenGutter, vertical = Space.s12),
                    action = stringResource(Res.string.live_retry),
                    onAction = { onIntent(DailyIntent.Retry) },
                )
                day != null -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24),
                ) {
                    Page(day, format, leaves, onIntent)
                }
            }
        }
        DailySheets(state, format, leaves.alarms, still, onIntent)
    }
}

@Composable
private fun Page(day: DailyDay, format: AppFormatter, leaves: DailyLeaves, onIntent: (DailyIntent) -> Unit) {
    HizbInHand(
        name = stringResource(Res.string.daily_hizb, format.digits(day.hizb.number)),
        progress = day.progress(format),
        where = day.hizb.where(format),
        read = day.read,
        pages = day.hizb.pages,
        action = day.action(format),
        onAction = { onIntent(DailyIntent.Read) },
        modifier = Modifier.padding(top = Space.s8),
    )
    Lines(day, leaves, onIntent)
    SectionHeader(stringResource(Res.string.daily_times), Modifier.padding(top = Space.s12))
    RowList {
        day.sittings.forEach { sitting ->
            ListRow(
                title = stringResource(sitting.time.kind.word()),
                subtitle = sitting.line(format, leaves.alarms),
                trailing = if (sitting.read) RowTrailing.Check else RowTrailing.Chevron,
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
    Column(Modifier.padding(horizontal = Space.s20, vertical = Space.s10)) {
        val quiet = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted)
        BasicText(stringResource(Res.string.daily_recommend), style = quiet)
        BasicText(stringResource(Res.string.daily_no_count), style = quiet)
    }
    SectionHeader(
        stringResource(Res.string.daily_khatma),
        value = stringResource(
            Res.string.daily_of_all,
            format.digits(day.hizb.number),
            format.digits(DailyRules.HIZBS),
        ),
    )
    RowList {
        ListRow(
            title = stringResource(Res.string.daily_start_from),
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(DailyIntent.Hizb.Open) },
        )
    }
}

/** The lines that appear only when they have something to say, each with its one press. */
@Composable
private fun Lines(day: DailyDay, leaves: DailyLeaves, onIntent: (DailyIntent) -> Unit) {
    val calling = day.sittings.filter { it.time.on && it.time.call != DailyCall.None }
    val place = Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s10)
    if (!day.hasCity) {
        NoticeCard(
            title = stringResource(Res.string.daily_city_title),
            text = stringResource(Res.string.daily_city_line),
            modifier = place,
            action = stringResource(Res.string.daily_city_action),
            onAction = { onIntent(DailyIntent.OpenCity) },
        )
    }
    // Before the beginning nothing calls, and the first «ابدأ» is where the phone asks.
    if (day.begun && calling.isNotEmpty() && !leaves.notifications) {
        NoticeCard(
            title = stringResource(Res.string.daily_notify_title),
            text = stringResource(Res.string.daily_notify_line),
            modifier = place,
            action = stringResource(Res.string.daily_notify_action),
            onAction = leaves.allowNotifications,
        )
    }
    if (leaves.alarms && !leaves.exact && calling.any { it.time.call == DailyCall.Alarm }) {
        NoticeCard(
            title = stringResource(Res.string.daily_exact_title),
            text = stringResource(Res.string.daily_exact_line),
            modifier = place,
            action = stringResource(Res.string.daily_exact_action),
            onAction = leaves.allowExact,
        )
    }
}
