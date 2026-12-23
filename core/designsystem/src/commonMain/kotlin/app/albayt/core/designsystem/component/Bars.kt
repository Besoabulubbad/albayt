package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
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
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** One tab: its icon and its name. */
data class TabItem(val icon: AppIcon, val label: String)

/**
 * The tab bar (design v8 §6): `tabBar` high, `surface`, a `line` hairline on top, the items from the start
 * side (الذكر، المجتمع، القرآن، الإعدادات). Each is its icon (`iconM`) over its name (`caption`). The active one
 * is `accent`, with a `tabIndicatorW × tabIndicatorH` pill of `accentTint` behind the icon; the others are
 * `iconQuiet` and `textMuted`.
 */
@Composable
fun TabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        Box(Modifier.fillMaxWidth().height(Border.hairline).background(colors.line))
        Row(Modifier.fillMaxWidth().heightIn(min = Size.tabBar).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Size.tabBar)
                        .semantics { this.selected = active }
                        .tappable(RoundedCornerShape(Radius.m), Role.Tab, { onSelect(index) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .size(Size.tabIndicatorW, Size.tabIndicatorH)
                            .background(
                                if (active) colors.accentTint else colors.surface,
                                RoundedCornerShape(Radius.pill),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, null, if (active) colors.accent else colors.iconQuiet, Size.iconM)
                    }
                    BasicText(
                        item.label,
                        style = AppTheme.text.caption.copy(
                            color = if (active) colors.accent else colors.textMuted,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** The mini player's repeat cycle (design v8 §6): off → the ayah → the surah. */
enum class RepeatMode { Off, Ayah, Surah }

/** What the mini player says aloud, from the caller's strings (design v8 §9). */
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
 * The mini player (design v8 §6): `miniPlayer` high, `inverse`, radius `l`, a margin of 8. One row: the title on the
 * start side, then repeat, previous, play/pause (a `miniPlayButton` circle of `onInverse`), next and speed. Media icons
 * never mirror. A long press (or the screen reader's custom action) opens play scope and the sleep timer, which the
 * owner kept (ADR 0018).
 *
 * The design shows the surah repeat state as `repeat` in `accent`; on `inverse` that is 1.9:1 (light) and 1.7:1
 * (dark), under the 3:1 icons need, so it is `accentSoft` (8.1 and 7.0), decided by the owner
 * (docs/design-requests.md §9).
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
        RepeatMode.Off -> Triple(AppIcon.Repeat, colors.onInverseMuted, labels.repeatOff)
        RepeatMode.Ayah -> Triple(AppIcon.RepeatOne, colors.onInverse, labels.repeatAyah)
        RepeatMode.Surah -> Triple(AppIcon.Repeat, colors.accentSoft, labels.repeatSurah)
    }
    val title: @Composable (Modifier) -> Unit = { titleModifier ->
        BasicText(
            state.title,
            style = AppTheme.text.label.copy(color = colors.onInverse),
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
        IconButton(AppIcon.Previous, labels.previous, actions.onPrevious, tint = colors.onInverse)
        TouchTarget(Modifier.tappable(CircleShape, Role.Button, actions.onPlayPause)) {
            Box(Modifier.size(Size.miniPlayButton).background(colors.onInverse, CircleShape), Alignment.Center) {
                val icon = if (state.playing) AppIcon.Pause else AppIcon.Play
                Icon(icon, if (state.playing) labels.pause else labels.play, colors.inverse, Size.iconS)
            }
        }
        IconButton(AppIcon.Next, labels.next, actions.onNext, tint = colors.onInverse)
        TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, actions.onSpeed)) {
            BasicText(
                state.speed,
                style = AppTheme.text.label.copy(color = colors.onInverse),
                maxLines = 1,
                modifier = Modifier.semantics { stateDescription = labels.speed },
            )
        }
    }
    val body = modifier
        .padding(Space.s8)
        .fillMaxWidth()
        .heightIn(min = Size.miniPlayer)
        .background(colors.inverse, RoundedCornerShape(Radius.l))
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
        val controlsWidth = Size.touchMin * PLAYER_ICON_TARGETS + maxOf(Size.touchMin, speedWidth)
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
            Row(Modifier.heightIn(min = Size.miniPlayer), verticalAlignment = Alignment.CenterVertically) {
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
 * The reader's top bar (design v8 §6): back, the surah name with a chevron (opens the surah list), the place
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.topBar)
            .background(colors.bg)
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(AppIcon.Back, labels.back, onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .tappable(RoundedCornerShape(Radius.m), Role.Button, onSurahs)
                .semantics { stateDescription = labels.surahs }
                .padding(horizontal = Space.s4),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                BasicText(
                    surah,
                    style = AppTheme.text.title.copy(color = colors.text),
                    modifier = Modifier.semantics { heading() },
                )
                Icon(AppIcon.Expand, null, colors.iconQuiet, Size.iconS)
            }
            BasicText(place, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        IconButton(AppIcon.Search, labels.search, onSearch)
        if (onSettings != null && labels.settings != null) IconButton(AppIcon.Settings, labels.settings, onSettings)
        IconButton(AppIcon.Index, labels.index, onIndex)
    }
}

/** The page bar at the bottom of the reader (design v8 §6): «الصفحة n» and «من ٦٠٤», in `meta`. */
@Composable
fun PageBar(page: String, of: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally),
    ) {
        BasicText(page, style = AppTheme.text.meta.copy(color = AppTheme.colors.text))
        BasicText(of, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/** The hizb progress line under the reader's top bar (design v8 §6): `progress` high, `line` track, `accent` fill. */
@Composable
fun HizbProgress(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(Size.progress).background(AppTheme.colors.line)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(Size.progress)
                .background(AppTheme.colors.accent),
        )
    }
}

/**
 * The band at the start of a surah (design v8 §6): hairlines above and below, the [name] in `title`, the [details]
 * («مكية ، ٣٠ آية ، ترتيبها في المصحف ٦٧») in `meta`, then the [basmala] on its own line in the Quran font, not
 * numbered (none for at-Tawba; al-Fatiha numbers it as its first ayah, so the caller passes none). The basmala's words
 * come from the bundled text.
 */
@Composable
fun SurahBand(name: String, details: String, modifier: Modifier = Modifier, basmala: List<String>? = null) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Layout.screenPadding),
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
                AppTheme.text.quranCard.copy(color = colors.text, textAlign = TextAlign.Center),
            )
        }
    }
}
