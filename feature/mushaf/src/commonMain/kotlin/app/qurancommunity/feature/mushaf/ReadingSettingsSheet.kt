package app.qurancommunity.feature.mushaf

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.component.Divider
import app.qurancommunity.core.designsystem.component.ListRow
import app.qurancommunity.core.designsystem.component.RowTrailing
import app.qurancommunity.core.designsystem.component.SegmentedControl
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.MushafFonts
import app.qurancommunity.core.domain.PageMargins
import app.qurancommunity.core.domain.PageTheme
import app.qurancommunity.core.localization.AppFormatter
import app.qurancommunity.feature.mushaf.resources.Res
import app.qurancommunity.feature.mushaf.resources.reader_downloads
import app.qurancommunity.feature.mushaf.resources.reader_downloads_details
import app.qurancommunity.feature.mushaf.resources.reader_fonts_any_network
import app.qurancommunity.feature.mushaf.resources.reader_fonts_complete
import app.qurancommunity.feature.mushaf.resources.reader_fonts_label
import app.qurancommunity.feature.mushaf.resources.reader_fonts_running
import app.qurancommunity.feature.mushaf.resources.reader_fonts_size
import app.qurancommunity.feature.mushaf.resources.reader_fonts_waiting
import app.qurancommunity.feature.mushaf.resources.reader_fonts_waiting_wifi
import app.qurancommunity.feature.mushaf.resources.reader_fonts_wifi_only
import app.qurancommunity.feature.mushaf.resources.reader_margins
import app.qurancommunity.feature.mushaf.resources.reader_margins_narrow
import app.qurancommunity.feature.mushaf.resources.reader_margins_normal
import app.qurancommunity.feature.mushaf.resources.reader_settings
import app.qurancommunity.feature.mushaf.resources.reader_theme
import app.qurancommunity.feature.mushaf.resources.reader_theme_dark
import app.qurancommunity.feature.mushaf.resources.reader_theme_light
import app.qurancommunity.feature.mushaf.resources.reader_theme_system
import org.jetbrains.compose.resources.stringResource

/**
 * «إعدادات القراءة» (ADR 0023, 0033): where the page fonts' download is and on which networks it runs, the margins, and
 * the page's theme. Every change applies at once.
 */
@Composable
internal fun ReadingSettingsSheet(
    look: ReadingLook,
    download: FontDownload,
    format: AppFormatter,
    onChoose: (ReadingChoice) -> Unit,
    onNetwork: (allowMobileData: Boolean) -> Unit,
    onDownloads: () -> Unit,
) {
    val colors = AppTheme.colors
    BasicText(
        stringResource(Res.string.reader_settings),
        style = AppTheme.text.title.copy(color = colors.text),
        modifier = Modifier.semantics { heading() },
    )

    Download(download, format, onNetwork)

    Label(stringResource(Res.string.reader_margins))
    val margins = PageMargins.entries
    SegmentedControl(
        options = listOf(
            stringResource(Res.string.reader_margins_narrow),
            stringResource(Res.string.reader_margins_normal),
        ),
        selected = margins.indexOf(look.margins),
        onSelect = { onChoose(ReadingChoice.Margins(margins[it])) },
        modifier = Modifier.fillMaxWidth(),
    )

    Label(stringResource(Res.string.reader_theme))
    val themes = PageTheme.entries
    SegmentedControl(
        options = listOf(
            stringResource(Res.string.reader_theme_system),
            stringResource(Res.string.reader_theme_light),
            stringResource(Res.string.reader_theme_dark),
        ),
        selected = themes.indexOf(look.theme),
        onSelect = { onChoose(ReadingChoice.Theme(themes[it])) },
        modifier = Modifier.fillMaxWidth(),
    )

    Divider()
    ListRow(
        stringResource(Res.string.reader_downloads),
        subtitle = stringResource(Res.string.reader_downloads_details),
        icon = AppIcon.Download,
        trailing = RowTrailing.Chevron,
        onClick = onDownloads,
    )
}

/**
 * «تنزيل الخط»: how many pages are on the device and whether the rest is coming now or waits for Wi-Fi, and the choice
 * of networks, which can be changed at any time (a dismissed question is never the only way in).
 */
@Composable
private fun Download(download: FontDownload, format: AppFormatter, onNetwork: (Boolean) -> Unit) {
    val progress = download.progress ?: return
    Label(stringResource(Res.string.reader_fonts_label))
    val present = format.digits(progress.present)
    val total = format.digits(progress.total)
    val status = when {
        progress.complete -> stringResource(Res.string.reader_fonts_complete)
        progress.running -> stringResource(Res.string.reader_fonts_running, present, total)
        download.mobileData == MobileData.Allowed -> stringResource(Res.string.reader_fonts_waiting, present, total)
        else -> stringResource(Res.string.reader_fonts_waiting_wifi, present, total)
    }
    val quiet = AppTheme.text.bodyS.copy(color = AppTheme.colors.textMuted)
    BasicText(status, style = quiet)
    if (progress.complete) return
    val megabytes = format.digits(MushafFonts.TOTAL_BYTES / BYTES_PER_MEGABYTE)
    BasicText(stringResource(Res.string.reader_fonts_size, megabytes), style = quiet)
    SegmentedControl(
        options = listOf(
            stringResource(Res.string.reader_fonts_wifi_only),
            stringResource(Res.string.reader_fonts_any_network),
        ),
        selected = if (download.mobileData == MobileData.Allowed) 1 else 0,
        onSelect = { onNetwork(it == 1) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Label(text: String) {
    BasicText(
        text,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

internal const val BYTES_PER_MEGABYTE = 1024L * 1024
