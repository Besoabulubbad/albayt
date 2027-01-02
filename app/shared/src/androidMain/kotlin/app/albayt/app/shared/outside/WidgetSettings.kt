package app.albayt.app.shared.outside

import android.content.Context
import android.os.Build
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import app.albayt.app.shared.InTheAppsLook
import app.albayt.app.shared.WidgetDoor
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.outside_look_clear
import app.albayt.app.shared.resources.outside_look_colour
import app.albayt.app.shared.resources.outside_look_daily
import app.albayt.app.shared.resources.outside_look_dark
import app.albayt.app.shared.resources.outside_look_done
import app.albayt.app.shared.resources.outside_look_hidden
import app.albayt.app.shared.resources.outside_look_lamp
import app.albayt.app.shared.resources.outside_look_light
import app.albayt.app.shared.resources.outside_look_line
import app.albayt.app.shared.resources.outside_look_paper
import app.albayt.app.shared.resources.outside_look_percent
import app.albayt.app.shared.resources.outside_look_phone
import app.albayt.app.shared.resources.outside_look_reciter
import app.albayt.app.shared.resources.outside_look_shown
import app.albayt.app.shared.resources.outside_look_stars
import app.albayt.app.shared.resources.outside_look_text
import app.albayt.app.shared.resources.outside_look_text_large
import app.albayt.app.shared.resources.outside_look_text_largest
import app.albayt.app.shared.resources.outside_look_wallpaper
import app.albayt.app.shared.resources.outside_look_wallpapers
import app.albayt.app.shared.resources.outside_look_wallpapers_line
import app.albayt.app.shared.resources.outside_moon
import app.albayt.app.shared.resources.outside_quran
import app.albayt.app.shared.resources.outside_radio
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetPart
import app.albayt.core.designsystem.component.SheetSwitch
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.StepSlider
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.widget.WidgetColour
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetRoom
import app.albayt.core.designsystem.widget.WidgetText
import app.albayt.core.designsystem.widget.disc
import app.albayt.core.domain.Radio
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.StationChoices
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Shows the settings of the widget [id] in this window (ADR 0066): the widget itself over the person's own wallpaper,
 * and its choices under it. [onDone] is called once they pressed «تم»; until then nothing of the widget changes.
 */
fun ComponentActivity.showWidgetSettings(widget: HomeWidget, id: Int, onDone: () -> Unit) = setContent {
    InTheAppsLook(Modifier, onReady = {}) {
        BarsOverWallpaper()
        // What was chosen and not done yet outlives the window's turning.
        var written by rememberSaveable { mutableStateOf<String?>(null) }
        LaunchedEffect(id) { if (written == null) written = HomeWidgets.chosen(id).written() }
        val choice = written?.let(WidgetChoice::read) ?: return@InTheAppsLook
        WidgetSettings(
            widget = widget,
            id = id,
            choice = choice,
            onChoose = { written = it.written() },
            onDone = {
                HomeWidgets.choose(this, widget, id, choice)
                onDone()
            },
            // Who looks for a wallpaper for this colour has settled on the colour: it is kept as «تم» keeps it.
            onWallpapers = {
                HomeWidgets.choose(this, widget, id, choice)
                HomeWidgets.open(this, WidgetDoor.Wallpapers(widget.wallpapersFor(choice.look.colour, this)))
                onDone()
            },
        )
    }
}

@Composable
internal fun WidgetSettings(
    widget: HomeWidget,
    id: Int,
    choice: WidgetChoice,
    onChoose: (WidgetChoice) -> Unit,
    onDone: () -> Unit,
    onWallpapers: () -> Unit,
) = Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
    AsItLooks(widget, id, choice, Modifier.weight(1f).statusBarsPadding().padding(Space.screenGutter))
    Column(
        Modifier
            .weight(CHOICES, fill = false)
            .background(AppTheme.colors.bg, RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet))
            .navigationBarsPadding()
            .padding(Space.screenGutter),
        verticalArrangement = Arrangement.spacedBy(Space.s16),
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Space.s16),
        ) {
            Column {
                SheetTitle(stringResource(widget.title()))
                BasicText(
                    stringResource(Res.string.outside_look_line),
                    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                )
            }
            Choices(widget, choice, onChoose)
            RowList(inSheet = true) {
                ListRow(
                    stringResource(Res.string.outside_look_wallpapers),
                    subtitle = stringResource(Res.string.outside_look_wallpapers_line),
                    icon = AppIcon.Wallpaper,
                    trailing = RowTrailing.Chevron,
                    onClick = onWallpapers,
                )
            }
        }
        Button(stringResource(Res.string.outside_look_done), onDone, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColumnScope.Choices(widget: HomeWidget, choice: WidgetChoice, onChoose: (WidgetChoice) -> Unit) {
    val look = choice.look
    fun chosen(look: WidgetLook) = onChoose(choice.copy(look = look))
    if (widget == HomeWidget.Radio) {
        // The station is the radio's own, the same one in the app and on every widget: it changes at once.
        val radio = koinInject<Radio>()
        val station by radio.station.collectAsState(null)
        val scope = rememberCoroutineScope()
        SheetPart(stringResource(Res.string.outside_look_reciter)) {
            station?.let { chosen ->
                StationChoices(chosen, { scope.launch { radio.setStation(it, RadioFrom.Widget) } })
            }
        }
    }
    // The moon's sky is always dark, as on its page.
    if (widget != HomeWidget.Moon) Colours(look.colour) { chosen(look.copy(colour = it)) }
    val format = AppFormatter(LocalAppLanguage.current)
    val clear = stringResource(Res.string.outside_look_percent, format.digits(look.clear))
    SheetPart(stringResource(Res.string.outside_look_clear), value = clear) {
        StepSlider(
            steps = CLEAR_STEPS,
            selected = look.clear / CLEAR_STEP,
            onSelect = { chosen(look.copy(clear = it * CLEAR_STEP)) },
            label = stringResource(Res.string.outside_look_clear),
            valueText = clear,
            stops = true,
        )
    }
    SheetPart(stringResource(Res.string.outside_look_text)) {
        SegmentedControl(
            options = WidgetText.entries.map { stringResource(it.title()) },
            selected = look.text.ordinal,
            onSelect = { chosen(look.copy(text = WidgetText.entries[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val extra = when (widget) {
        HomeWidget.Quran -> Res.string.outside_look_daily
        HomeWidget.Moon -> Res.string.outside_look_stars
        HomeWidget.Radio -> null
    }
    if (extra != null) {
        SheetSwitch(
            stringResource(extra),
            RowTrailing.Toggle(
                checked = choice.extra,
                onCheckedChange = { onChoose(choice.copy(extra = it)) },
                onLabel = stringResource(Res.string.outside_look_shown),
                offLabel = stringResource(Res.string.outside_look_hidden),
            ),
        )
    }
}

@Composable
private fun Colours(chosen: WidgetColour, onChoose: (WidgetColour) -> Unit) =
    SheetPart(stringResource(Res.string.outside_look_colour)) {
        val context = LocalContext.current
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            WidgetColour.entries.filter { it.offered }.forEach { colour ->
                Chip(
                    stringResource(colour.title()),
                    selected = colour == chosen,
                    onClick = { onChoose(colour) },
                    disc = colour.disc(context),
                )
            }
        }
    }

/** The widget as [choice] makes it, in its own room, or smaller where the page has less. It takes no press. */
@Composable
private fun AsItLooks(widget: HomeWidget, id: Int, choice: WidgetChoice, modifier: Modifier) {
    val context = LocalContext.current
    val room = remember(id) { HomeWidgets.roomOf(context, widget, id) }
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val smaller = minOf(1f, maxWidth / room.width.dp, maxHeight / room.height.dp)
        Box(Modifier.requiredSize(room.width.dp, room.height.dp).scale(smaller).clearAndSetSemantics {}) {
            WidgetDrawnFor(widget, id, choice, room)
        }
    }
}

/**
 * The widget itself, as the home screen would draw it in [room]: over the phone's own wallpaper, or over one that is
 * [bright] or is not. It is to be looked at, and takes no press.
 */
@Composable
internal fun WidgetDrawnFor(
    widget: HomeWidget,
    id: Int,
    choice: WidgetChoice,
    room: WidgetRoom,
    bright: Boolean? = null,
) {
    val context = LocalContext.current
    var drawn by remember { mutableStateOf<DrawnWidget?>(null) }
    LaunchedEffect(widget, bright) { drawn = HomeWidgets.shown(context, widget, bright) }
    var views by remember { mutableStateOf<RemoteViews?>(null) }
    LaunchedEffect(drawn, choice, room) { views = drawn?.views?.invoke(id, choice, room) }
    val shown = views
    if (shown != null) {
        AndroidView(::Untouched, Modifier.fillMaxSize().clearAndSetSemantics {}, update = { it.show(shown) })
    }
}

/** How the person has the first [widget] on their home screen, or how one is at first. */
@Composable
internal fun rememberChoiceOfFirst(widget: HomeWidget): WidgetChoice? {
    val context = LocalContext.current
    var choice by remember { mutableStateOf<WidgetChoice?>(null) }
    LaunchedEffect(widget) {
        choice = HomeWidgets.standing(context, widget).firstOrNull()?.let { HomeWidgets.chosen(it) } ?: WidgetChoice()
    }
    return choice
}

/** Holds a widget to be looked at: a press on one of its parts would leave the page. */
private class Untouched(context: Context) : FrameLayout(context) {
    private var shown: RemoteViews? = null

    fun show(views: RemoteViews) {
        if (views === shown) return
        shown = views
        removeAllViews()
        addView(views.apply(context, this))
    }

    override fun onInterceptTouchEvent(event: MotionEvent) = true
}

/** The phone's bars: over the wallpaper as its colours ask, and over the choices as the app's look does. */
@Composable
private fun ComponentActivity.BarsOverWallpaper() {
    val dark = AppTheme.dark
    SideEffect {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = brightWallpaper()
            isAppearanceLightNavigationBars = !dark
        }
    }
}

private val WidgetColour.offered: Boolean
    get() = this != WidgetColour.Wallpaper || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private fun HomeWidget.title(): StringResource = when (this) {
    HomeWidget.Quran -> Res.string.outside_quran
    HomeWidget.Radio -> Res.string.outside_radio
    HomeWidget.Moon -> Res.string.outside_moon
}

private fun WidgetColour.title(): StringResource = when (this) {
    WidgetColour.Phone -> Res.string.outside_look_phone
    WidgetColour.Light -> Res.string.outside_look_light
    WidgetColour.Dark -> Res.string.outside_look_dark
    WidgetColour.Paper -> Res.string.outside_look_paper
    WidgetColour.Lamp -> Res.string.outside_look_lamp
    WidgetColour.Wallpaper -> Res.string.outside_look_wallpaper
}

private fun WidgetText.title(): StringResource = when (this) {
    WidgetText.AsPhone -> Res.string.outside_look_phone
    WidgetText.Large -> Res.string.outside_look_text_large
    WidgetText.Largest -> Res.string.outside_look_text_largest
}

/** How much of the page's height the choices may take, against the widget's one. */
private const val CHOICES = 1.9f

/** A ground is clear in steps of twenty, from none to all. */
private const val CLEAR_STEP = 20
private const val CLEAR_STEPS = 6
