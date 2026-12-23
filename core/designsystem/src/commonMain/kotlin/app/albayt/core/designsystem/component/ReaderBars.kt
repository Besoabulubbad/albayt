package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes

/**
 * The reader's top bar, on the page's paper and in its ink, so the page reaches the top of the screen (the board's
 * `.rtop`): back, the surah name with a chevron (opens the surah list), the place
 * («الجزء n ، الحزب n ، الربع n», `meta`) updating as pages turn, then search, the reading settings (when
 * [onSettings] is given) and the index.
 */
@Composable
fun ReaderTopBar(
    surah: String,
    place: String,
    labels: ReaderTopBarLabels,
    onBack: () -> Unit,
    onSurahs: () -> Unit,
    onSearch: () -> Unit,
    onIndex: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val page = AppTheme.page
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.topBar)
            .background(page.paper)
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(AppIcon.Back, labels.back, onBack, tint = page.ink)
        Column(
            modifier = Modifier
                .weight(1f)
                .tappable(RoundedCornerShape(Radius.inner), Role.Button, onSurahs, ink = page.ink)
                .semantics { stateDescription = labels.surahs }
                .padding(horizontal = Space.s4),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                BasicText(
                    surah,
                    style = AppTheme.text.title.copy(color = page.ink),
                    modifier = Modifier.semantics { heading() },
                )
                Icon(AppIcon.Expand, null, colors.textMuted, Size.iconSmall)
            }
            BasicText(place, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        IconButton(AppIcon.Search, labels.search, onSearch, tint = page.ink)
        if (onSettings != null && labels.settings != null) {
            IconButton(AppIcon.Settings, labels.settings, onSettings, tint = page.ink)
        }
        IconButton(AppIcon.Index, labels.index, onIndex, tint = page.ink)
    }
}

/** The reader's labels, from the caller's strings. */
data class ReaderTopBarLabels(
    val back: String,
    val surahs: String,
    val search: String,
    val index: String,
    val settings: String? = null,
)

/** The page bar at the bottom of the reader, on the page: «الصفحة n» in the page's ink and «من ٦٠٤», in `meta`. */
@Composable
fun PageBar(page: String, of: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally),
    ) {
        BasicText(page, style = AppTheme.text.meta.copy(color = AppTheme.page.ink))
        BasicText(of, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/**
 * The band at the start of a surah: hairlines above and below, the [name] in `title`, the [details]
 * («مكية ، ٣٠ آية ، ترتيبها في المصحف ٦٧») in `meta`, then the [basmala] on its own line in the Quran font, not
 * numbered (none for at-Tawba; al-Fatiha numbers it as its first ayah, so the caller passes none). The basmala's words
 * come from the bundled text.
 */
@Composable
fun SurahBand(name: String, details: String, modifier: Modifier = Modifier, basmala: List<String>? = null) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Divider()
        BasicText(
            name,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        Divider()
        if (basmala != null) {
            QuranText(
                AnnotatedString(basmala.joinToString(" ")),
                AppTheme.verse(VerseSizes.searchResult).copy(color = colors.text, textAlign = TextAlign.Center),
            )
        }
    }
}
