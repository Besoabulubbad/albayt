package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Corner
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes

/*
 * The tab bar is not in design v10: the app opens on the main page and has no tabs. It stays, in the new colours,
 * until the main page replaces it (plan, stage 1), and leaves with its measures below.
 */
private val TabBarHeight = 64.dp
private val TabIndicatorWidth = 56.dp
private val TabIndicatorHeight = 28.dp

/** One tab: its icon and its name. */
data class TabItem(val icon: AppIcon, val label: String)

/**
 * The tab bar: on `bg` with a `lineSoft` hairline on top. Each tab is its icon over its name (`caption`). The active
 * one has a pill of `accentTint` behind the icon; the others are `textMuted`.
 */
@Composable
fun TabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth().background(colors.bg)) {
        Box(Modifier.fillMaxWidth().height(Border.hairline).background(colors.lineSoft))
        Row(Modifier.fillMaxWidth().heightIn(min = TabBarHeight).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = TabBarHeight)
                        .semantics { this.selected = active }
                        .tappable(RoundedCornerShape(Corner.c12), Role.Tab, { onSelect(index) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .size(TabIndicatorWidth, TabIndicatorHeight)
                            .background(
                                if (active) colors.accentTint else Color.Transparent,
                                RoundedCornerShape(Radius.pill),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, null, if (active) colors.onAccentTint else colors.textMuted, Size.icon)
                    }
                    BasicText(
                        item.label,
                        style = AppTheme.text.caption.copy(
                            color = if (active) colors.text else colors.textMuted,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** The player's repeat cycle: off → the ayah → the surah. */
enum class RepeatMode { Off, Ayah, Surah }

/** What the player says aloud, from the caller's strings. */
data class MiniPlayerLabels(
    val play: String,
    val pause: String,
    val previous: String,
    val next: String,
    val repeat: String,
    val repeatOff: String,
    val repeatAyah: String,
    val repeatSurah: String,
    val speed: String,
    val options: String,
)

/** What the mini player shows and does. [speed] is the formatted speed («١×»); [title] «surah n». */
data class MiniPlayerState(
    val title: String,
    val playing: Boolean,
    val repeat: RepeatMode,
    val speed: String,
)

/** The mini player's actions. [onOptions] opens play scope and the sleep timer (owner, ADR 0018). */
data class MiniPlayerActions(
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onRepeat: () -> Unit,
    val onSpeed: () -> Unit,
    val onOptions: () -> Unit,
)

/**
 * The player bar (the board's Q4 and `.mp`): at least 56 high, on `bg` with a `line` outline, radius 16, and the
 * second shadow since it floats. One row: the title on the start side, then repeat, previous, play or pause (a 36
 * circle of `accent`, the one thing happening now), next and speed. Media icons never mirror. A long press (or the
 * screen reader's custom action) opens play scope and the sleep timer.
 *
 * Repeat is `textMuted` when off and `text` when on; the ayah and the surah differ by their icon, and the state is
 * spoken, so it never rests on colour.
 */
@Composable
fun MiniPlayer(
    state: MiniPlayerState,
    actions: MiniPlayerActions,
    labels: MiniPlayerLabels,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val (repeatIcon, repeatTint, repeatState) = when (state.repeat) {
        RepeatMode.Off -> Triple(AppIcon.Repeat, colors.textMuted, labels.repeatOff)
        RepeatMode.Ayah -> Triple(AppIcon.RepeatOne, colors.text, labels.repeatAyah)
        RepeatMode.Surah -> Triple(AppIcon.Repeat, colors.text, labels.repeatSurah)
    }
    val title: @Composable (Modifier) -> Unit = { titleModifier ->
        BasicText(
            state.title,
            style = AppTheme.text.label.copy(color = colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = titleModifier,
        )
    }
    val controls: @Composable () -> Unit = {
        IconButton(
            repeatIcon,
            labels.repeat,
            actions.onRepeat,
            tint = repeatTint,
            modifier = Modifier.semantics { stateDescription = repeatState },
        )
        IconButton(AppIcon.Previous, labels.previous, actions.onPrevious)
        TouchTarget(Modifier.tappable(CircleShape, Role.Button, actions.onPlayPause)) {
            Box(Modifier.size(Measure.dockButton).background(colors.accent, CircleShape), Alignment.Center) {
                val icon = if (state.playing) AppIcon.Pause else AppIcon.Play
                Icon(icon, if (state.playing) labels.pause else labels.play, colors.onAccent, Measure.iconMedium)
            }
        }
        IconButton(AppIcon.Next, labels.next, actions.onNext)
        TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, actions.onSpeed)) {
            BasicText(
                state.speed,
                style = AppTheme.text.label.copy(color = colors.text),
                maxLines = 1,
                modifier = Modifier.semantics { stateDescription = labels.speed },
            )
        }
    }
    val shape = RoundedCornerShape(Corner.c16)
    val body = modifier
        .padding(start = Space.s10, end = Space.s10, top = Space.s8, bottom = Space.s10)
        .fillMaxWidth()
        .heightIn(min = Measure.dock)
        .elevated(Elevations.level2, shape)
        .background(colors.bg, shape)
        .border(Border.hairline, colors.line, shape)
        .pointerInput(actions) { detectTapGestures(onLongPress = { actions.onOptions() }) }
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(labels.options) {
                    actions.onOptions()
                    true
                },
            )
        }
        .padding(horizontal = Space.s12)
    // One row when the whole title fits beside the controls; otherwise (large text, narrow phone) the title takes its
    // own line above them rather than shrink to «البق…».
    val measurer = rememberTextMeasurer()
    val style = AppTheme.text.label
    BoxWithConstraints(body) {
        val (titleWidth, speedWidth) = with(LocalDensity.current) {
            measurer.measure(state.title, style, maxLines = 1).size.width.toDp() to
                measurer.measure(state.speed, style, maxLines = 1).size.width.toDp()
        }
        val controlsWidth = Size.tapTarget * PLAYER_ICON_TARGETS + maxOf(Size.tapTarget, speedWidth)
        if (titleWidth + controlsWidth > maxWidth) {
            Column(Modifier.padding(top = Space.s8)) {
                title(Modifier.fillMaxWidth())
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) { controls() }
            }
        } else {
            Row(Modifier.heightIn(min = Measure.dock), verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f))
                controls()
            }
        }
    }
}

/** Repeat, previous, play and next: the mini player's four icon targets beside the speed. */
private const val PLAYER_ICON_TARGETS = 4

/** The reader's labels, from the caller's strings. */
data class ReaderTopBarLabels(
    val back: String,
    val surahs: String,
    val search: String,
    val index: String,
    val settings: String? = null,
)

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
                .tappable(RoundedCornerShape(Corner.c12), Role.Button, onSurahs)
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
                Icon(AppIcon.Expand, null, colors.textMuted, Measure.iconSmall)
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

/** The hizb progress line under the reader's top bar: 3 high, a `lineSoft` track and an `accent` fill. */
@Composable
fun HizbProgress(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(Measure.progress).background(AppTheme.colors.lineSoft)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(Measure.progress)
                .background(AppTheme.colors.accent),
        )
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
