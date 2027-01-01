package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.WallpaperFoot
import app.albayt.core.designsystem.component.WallpaperPage
import app.albayt.core.designsystem.component.WallpaperShelf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperDesign
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.platform.WallpaperPlace
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import app.albayt.feature.account.resources.wallpaper_alone
import app.albayt.feature.account.resources.wallpaper_arcade
import app.albayt.feature.account.resources.wallpaper_both
import app.albayt.feature.account.resources.wallpaper_dawn
import app.albayt.feature.account.resources.wallpaper_done
import app.albayt.feature.account.resources.wallpaper_done_matched
import app.albayt.feature.account.resources.wallpaper_door
import app.albayt.feature.account.resources.wallpaper_evening
import app.albayt.feature.account.resources.wallpaper_failed
import app.albayt.feature.account.resources.wallpaper_goes_dark
import app.albayt.feature.account.resources.wallpaper_goes_lamp
import app.albayt.feature.account.resources.wallpaper_goes_light
import app.albayt.feature.account.resources.wallpaper_goes_paper
import app.albayt.feature.account.resources.wallpaper_home
import app.albayt.feature.account.resources.wallpaper_home_line
import app.albayt.feature.account.resources.wallpaper_horizon
import app.albayt.feature.account.resources.wallpaper_lock
import app.albayt.feature.account.resources.wallpaper_match
import app.albayt.feature.account.resources.wallpaper_match_clear
import app.albayt.feature.account.resources.wallpaper_match_solid
import app.albayt.feature.account.resources.wallpaper_morning
import app.albayt.feature.account.resources.wallpaper_on
import app.albayt.feature.account.resources.wallpaper_plain
import app.albayt.feature.account.resources.wallpaper_save
import app.albayt.feature.account.resources.wallpaper_save_failed
import app.albayt.feature.account.resources.wallpaper_save_refused
import app.albayt.feature.account.resources.wallpaper_saved
import app.albayt.feature.account.resources.wallpaper_set
import app.albayt.feature.account.resources.wallpaper_stars
import app.albayt.feature.account.resources.wallpaper_where
import app.albayt.feature.account.resources.wallpaper_with
import app.albayt.feature.account.resources.wallpapers_all
import app.albayt.feature.account.resources.wallpapers_dark
import app.albayt.feature.account.resources.wallpapers_lamp
import app.albayt.feature.account.resources.wallpapers_light
import app.albayt.feature.account.resources.wallpapers_line
import app.albayt.feature.account.resources.wallpapers_paper
import app.albayt.feature.account.resources.wallpapers_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** «الخلفيات», stateless (design v10 P1): the grounds as chips, and the wallpapers on the chosen one. */
@Composable
fun WallpapersScreen(state: WallpapersUiState, onIntent: (WallpapersIntent) -> Unit, modifier: Modifier = Modifier) {
    Page(stringResource(Res.string.wallpapers_title), { onIntent(WallpapersIntent.Back) }, modifier) {
        Column {
            if (state.widgets) {
                BasicText(
                    stringResource(Res.string.wallpapers_line),
                    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(bottom = Space.s10),
                )
            }
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup().padding(horizontal = Space.screenGutter),
                horizontalArrangement = Arrangement.spacedBy(Space.s6),
            ) {
                (listOf(null) + WallpaperGround.entries).forEach { ground ->
                    Chip(
                        stringResource(ground?.words() ?: Res.string.wallpapers_all),
                        selected = ground == state.ground,
                        onClick = { onIntent(WallpapersIntent.Show(ground)) },
                    )
                }
            }
            WallpaperShelf(
                wallpapers = Wallpaper.on(state.ground),
                chosen = state.current,
                name = { it.name() },
                onOpen = { onIntent(WallpapersIntent.Open(it)) },
            )
        }
    }
}

/** One wallpaper, stateless (design v10 P2, P3): whole, with [onIt] the app's widgets on it, and where it goes. */
@Composable
fun WallpaperScreen(
    state: WallpaperUiState,
    onIntent: (WallpaperIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    onIt: @Composable (Modifier) -> Unit = { Box(it) },
) = Box(modifier.fillMaxSize()) {
    WallpaperPage(
        wallpaper = state.wallpaper,
        bare = state.bare,
        onPress = { onIntent(WallpaperIntent.PressPicture) },
        pressSays = stringResource(if (state.bare) Res.string.wallpaper_with else Res.string.wallpaper_alone),
        back = TopBarBack(stringResource(Res.string.account_back)) { onIntent(WallpaperIntent.Back) },
        foot = WallpaperFoot(
            name = state.wallpaper.name(),
            line = stringResource(state.wallpaper.ground.goesWith()).takeIf { state.widgets },
            button = stringResource(if (state.sets) Res.string.wallpaper_set else Res.string.wallpaper_save),
            enabled = !state.working,
            onPress = { onIntent(WallpaperIntent.Begin) },
        ),
        covered = state.asking,
        said = state.said?.let { said -> { Said(said, state.sets, onIntent) } },
        widgets = onIt,
    )
    // The sheet's shadow ends with the page: under it is the phone's own bar, in the sheet's ground.
    Box(Modifier.fillMaxSize().clipToBounds()) { Where(state, onIntent, reducedMotion) }
}

/** What came of the press, over the page's foot. What failed stays until it is tried again or the page closes. */
@Composable
private fun Said(said: WallpaperSaid, sets: Boolean, onIntent: (WallpaperIntent) -> Unit) {
    val failed = (said as? WallpaperSaid.Failed)?.problem
    val words = failed?.words()
    val line = when (said) {
        is WallpaperSaid.Up ->
            stringResource(if (said.matched) Res.string.wallpaper_done_matched else Res.string.wallpaper_done)
        WallpaperSaid.Saved -> stringResource(Res.string.wallpaper_saved)
        is WallpaperSaid.Failed -> {
            val what = stringResource(if (sets) Res.string.wallpaper_failed else Res.string.wallpaper_save_failed)
            val refused = !sets && said.problem.cause == Cause.Permission
            val why = if (refused) stringResource(Res.string.wallpaper_save_refused) else words?.body.orEmpty()
            "$what $why"
        }
    }
    val retry = words?.action(ProblemButton.Retry)
    Toast(
        line,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        icon = if (failed != null) AppIcon.Warning else AppIcon.Done,
        action = retry,
        onAction = if (retry != null) ({ onIntent(WallpaperIntent.Retry) }) else null,
    )
}

/** «أين تكون؟» (P3). The phone's wallpaper is changed by its button alone, after this question. */
@Composable
private fun Where(state: WallpaperUiState, onIntent: (WallpaperIntent) -> Unit, reducedMotion: Boolean) = ModalSheet(
    visible = state.asking,
    onDismiss = { onIntent(WallpaperIntent.CloseAsking) },
    reducedMotion = reducedMotion,
    actions = {
        Button(
            stringResource(Res.string.wallpaper_set),
            { onIntent(WallpaperIntent.Set) },
            Modifier.fillMaxWidth().padding(top = Space.s4),
        )
    },
) {
    SheetTitle(stringResource(Res.string.wallpaper_where), Modifier.padding(bottom = Space.s10))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        WallpaperPlace.entries.forEach { place ->
            OptionBox(
                title = stringResource(place.words()),
                selected = place == state.place,
                onSelect = { onIntent(WallpaperIntent.Choose(place)) },
                subtitle = stringResource(Res.string.wallpaper_home_line).takeIf { place == WallpaperPlace.Home },
            )
        }
    }
    val match = state.matchOffered
    if (match != null) {
        RowList(Modifier.padding(top = Space.s8), inSheet = true) {
            ListRow(
                title = stringResource(Res.string.wallpaper_match),
                subtitle = state.wallpaper.widgetsLook(),
                trailing = RowTrailing.Toggle(
                    checked = match,
                    onCheckedChange = { onIntent(WallpaperIntent.Match(it)) },
                    onLabel = stringResource(Res.string.settings_on),
                    offLabel = stringResource(Res.string.settings_off),
                ),
            )
        }
    }
}

/** «داكن ، بلا شفافية»: how the widgets will be. */
@Composable
private fun Wallpaper.widgetsLook(): String {
    val colour = stringResource(ground.words())
    return if (clear == 0) {
        stringResource(Res.string.wallpaper_match_solid, colour)
    } else {
        stringResource(Res.string.wallpaper_match_clear, colour, formatter().digits(clear))
    }
}

/** «الباب ، داكن»; a wallpaper there is one of has its name alone. */
@Composable
private fun Wallpaper.name(): String {
    val name = stringResource(design.words())
    val onEach = Wallpaper.all.count { it.design == design } > 1
    return if (onEach) stringResource(Res.string.wallpaper_on, name, stringResource(ground.words())) else name
}

private fun WallpaperDesign.words(): StringResource = when (this) {
    WallpaperDesign.Plain -> Res.string.wallpaper_plain
    WallpaperDesign.Horizon -> Res.string.wallpaper_horizon
    WallpaperDesign.Door -> Res.string.wallpaper_door
    WallpaperDesign.Arcade -> Res.string.wallpaper_arcade
    WallpaperDesign.Stars -> Res.string.wallpaper_stars
    WallpaperDesign.Dawn -> Res.string.wallpaper_dawn
    WallpaperDesign.Morning -> Res.string.wallpaper_morning
    WallpaperDesign.Evening -> Res.string.wallpaper_evening
}

private fun WallpaperGround.words(): StringResource = when (this) {
    WallpaperGround.Dark -> Res.string.wallpapers_dark
    WallpaperGround.Light -> Res.string.wallpapers_light
    WallpaperGround.Paper -> Res.string.wallpapers_paper
    WallpaperGround.Lamp -> Res.string.wallpapers_lamp
}

private fun WallpaperGround.goesWith(): StringResource = when (this) {
    WallpaperGround.Dark -> Res.string.wallpaper_goes_dark
    WallpaperGround.Light -> Res.string.wallpaper_goes_light
    WallpaperGround.Paper -> Res.string.wallpaper_goes_paper
    WallpaperGround.Lamp -> Res.string.wallpaper_goes_lamp
}

private fun WallpaperPlace.words(): StringResource = when (this) {
    WallpaperPlace.Home -> Res.string.wallpaper_home
    WallpaperPlace.Lock -> Res.string.wallpaper_lock
    WallpaperPlace.Both -> Res.string.wallpaper_both
}
