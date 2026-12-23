package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.Passage
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.RecitationDownloads
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_recitation_coming
import app.albayt.feature.mushaf.resources.reader_recitation_get
import app.albayt.feature.mushaf.resources.reader_recitation_get_many
import app.albayt.feature.mushaf.resources.reader_recitation_here
import app.albayt.feature.mushaf.resources.reader_recitation_see
import app.albayt.feature.mushaf.resources.reader_recitation_size
import org.jetbrains.compose.resources.stringResource

/**
 * The recitation of the selected ayahs' surahs, in «المزيد»: «نزّل تلاوة آل عمران» with its size; or, when it is here
 * or on its way, the way to «التنزيلات». A surah is one file, so its ayahs come together (ADR 0007).
 */
@Composable
internal fun RecitationRow(
    passage: Passage,
    recitation: RecitationDownloads,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
) {
    val surahs = (passage.from.surah..passage.to.surah).toList()
    val absent = surahs.filter { it !in recitation.present && it !in recitation.queue }
    val onClick = { onIntent(MushafIntent.DownloadRecitation) }
    if (absent.isEmpty()) {
        val here = surahs.all { it in recitation.present }
        ListRow(
            stringResource(if (here) Res.string.reader_recitation_here else Res.string.reader_recitation_coming),
            subtitle = stringResource(Res.string.reader_recitation_see),
            icon = if (here) AppIcon.Done else AppIcon.Download,
            trailing = RowTrailing.Chevron,
            onClick = onClick,
        )
    } else {
        val megabytes = (absent.sumOf(Downloads::bytes) / BYTES_PER_MEGABYTE).coerceAtLeast(1)
        ListRow(
            absent.singleOrNull()
                ?.let { stringResource(Res.string.reader_recitation_get, passage.names.getValue(it)) }
                ?: stringResource(Res.string.reader_recitation_get_many),
            subtitle = stringResource(Res.string.reader_recitation_size, format.digits(megabytes)),
            icon = AppIcon.Download,
            onClick = onClick,
        )
    }
}
