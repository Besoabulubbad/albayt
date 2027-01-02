package app.albayt.feature.mushaf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.LockedRow
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_bars_after
import app.albayt.feature.mushaf.resources.reader_downloads
import app.albayt.feature.mushaf.resources.reader_hide_bars
import app.albayt.feature.mushaf.resources.reader_keep_screen_on
import app.albayt.feature.mushaf.resources.reader_margins
import app.albayt.feature.mushaf.resources.reader_margins_narrow
import app.albayt.feature.mushaf.resources.reader_margins_normal
import app.albayt.feature.mushaf.resources.reader_pages_coming
import app.albayt.feature.mushaf.resources.reader_pages_here
import app.albayt.feature.mushaf.resources.reader_pages_waiting_connection
import app.albayt.feature.mushaf.resources.reader_pages_waiting_wifi
import app.albayt.feature.mushaf.resources.reader_settings
import app.albayt.feature.mushaf.resources.reader_switch_off
import app.albayt.feature.mushaf.resources.reader_switch_on
import app.albayt.feature.mushaf.resources.reader_tap_opens
import app.albayt.feature.mushaf.resources.reader_tap_study
import app.albayt.feature.mushaf.resources.reader_tap_tools
import app.albayt.feature.mushaf.resources.reader_theme
import app.albayt.feature.mushaf.resources.reader_theme_dark
import app.albayt.feature.mushaf.resources.reader_theme_light
import app.albayt.feature.mushaf.resources.reader_theme_system
import org.jetbrains.compose.resources.stringResource

/**
 * «إعدادات القراءة» (design v10 Q5), the sheet the reader's ⋮ opens. In the board's order: «الضغط على آية
 * يفتح», its tools or its study, where this build has the study ([study], ADR 0069); «لون الصفحة»; then
 * «الهوامش» with it, as the page's other look (the board does not draw it; it stays since it is built), then one list:
 * «استمع حتى» and «مؤقت النوم», each opening its choices ([ListeningRowsOfSettings]), «أبقِ الشاشة مضيئة», «أخفِ
 * الأشرطة وحدها» and «التنزيلات» with where the Mushaf's pages are. Every change applies at once and is kept on the
 * device.
 */
@Composable
internal fun ReadingSettingsSheet(
    look: ReadingLook,
    rows: SettingsRows,
    study: Boolean,
    locked: Boolean,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
) {
    // The board's own gaps, where a sheet's parts are 12 apart: 8 under the title, 6 under a label, 10 between parts.
    Column(Modifier.fillMaxWidth()) {
        BasicText(
            stringResource(Res.string.reader_settings),
            style = AppTheme.text.title.copy(color = AppTheme.colors.text),
            modifier = Modifier.padding(bottom = Space.s8).semantics { heading() },
        )
        if (study && locked) {
            TapOpensLocked()
        } else if (study) {
            Choice(
                label = stringResource(Res.string.reader_tap_opens),
                options = listOf(
                    stringResource(Res.string.reader_tap_tools),
                    stringResource(Res.string.reader_tap_study),
                ),
                selected = if (look.tapOpensStudy) 1 else 0,
                onSelect = { onIntent(MushafIntent.Choose(ReadingChoice.TapOpens(study = it == 1))) },
                modifier = Modifier.padding(bottom = Space.s10),
            )
        }
        val themes = PageTheme.entries
        Choice(
            label = stringResource(Res.string.reader_theme),
            options = listOf(
                stringResource(Res.string.reader_theme_system),
                stringResource(Res.string.reader_theme_light),
                stringResource(Res.string.reader_theme_dark),
            ),
            selected = themes.indexOf(look.theme),
            onSelect = { onIntent(MushafIntent.Choose(ReadingChoice.Theme(themes[it]))) },
        )
        val margins = PageMargins.entries
        Choice(
            label = stringResource(Res.string.reader_margins),
            options = listOf(
                stringResource(Res.string.reader_margins_narrow),
                stringResource(Res.string.reader_margins_normal),
            ),
            selected = margins.indexOf(look.margins),
            onSelect = { onIntent(MushafIntent.Choose(ReadingChoice.Margins(margins[it]))) },
            modifier = Modifier.padding(top = Space.s10),
        )
        Rows(look, rows, format, onIntent)
    }
}

/** «الضغط على آية يفتح» while the house has closed «دراسة» for this person (Q8L): a press opens the tools. */
@Composable
private fun TapOpensLocked() = Column(Modifier.padding(bottom = Space.s10)) {
    BasicText(
        stringResource(Res.string.reader_tap_opens),
        style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        modifier = Modifier.padding(start = Space.s2, end = Space.s2, bottom = Space.s6).semantics { heading() },
    )
    RowList(inSheet = true) { LockedRow(stringResource(Res.string.reader_tap_study), AppIcon.Study) }
}

/** A choice among a few (the board's `t-label` over a `.seg`): what is chosen, then the choices side by side. */
@Composable
private fun Choice(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        BasicText(
            label,
            style = AppTheme.text.label.copy(color = AppTheme.colors.text),
            modifier = Modifier.padding(start = Space.s2, end = Space.s2, bottom = Space.s6).semantics { heading() },
        )
        SegmentedControl(options, selected, onSelect, Modifier.fillMaxWidth())
    }
}

/**
 * The sheet's list: the three listening rows, the two switches, each a whole row to press, and the way to
 * «التنزيلات».
 */
@Composable
private fun Rows(look: ReadingLook, rows: SettingsRows, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val on = stringResource(Res.string.reader_switch_on)
    val off = stringResource(Res.string.reader_switch_off)
    val onChoose = { choice: ReadingChoice -> onIntent(MushafIntent.Choose(choice)) }
    RowList(Modifier.padding(top = Space.s10), inSheet = true) {
        ListeningRowsOfSettings(rows.listening, format) { onIntent(MushafIntent.ListeningChoices(it)) }
        ListRow(
            stringResource(Res.string.reader_keep_screen_on),
            trailing = RowTrailing.Toggle(look.keepScreenOn, { onChoose(ReadingChoice.KeepScreenOn(it)) }, on, off),
        )
        Divider()
        ListRow(
            stringResource(Res.string.reader_hide_bars),
            subtitle = stringResource(Res.string.reader_bars_after),
            trailing = RowTrailing.Toggle(look.hideBars, { onChoose(ReadingChoice.HideBars(it)) }, on, off),
        )
        Divider()
        ListRow(
            stringResource(Res.string.reader_downloads),
            subtitle = rows.pages.words(format),
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(MushafIntent.OpenDownloads) },
        )
    }
}

/**
 * Where the Mushaf's pages are, in the words of their row in «التنزيلات»: «الصفحات كلها على جهازك», «يُنزَّل ، ١٢٠
 * من ٦٠٤», or what the rest waits for. Nothing until the phone has said how many pages it holds.
 */
@Composable
private fun PagesStatus.words(format: AppFormatter): String? {
    val progress = progress ?: return null
    val present = format.digits(progress.present)
    val total = format.digits(progress.total)
    return when {
        progress.complete -> stringResource(Res.string.reader_pages_here)
        progress.running -> stringResource(Res.string.reader_pages_coming, present, total)
        mobileData == MobileData.Allowed -> stringResource(Res.string.reader_pages_waiting_connection, present, total)
        else -> stringResource(Res.string.reader_pages_waiting_wifi, present, total)
    }
}

internal const val BYTES_PER_MEGABYTE = 1024L * 1024
