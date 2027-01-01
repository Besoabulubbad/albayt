package app.albayt.feature.account

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.causeOf
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.designsystem.wallpaper.WallpaperPainter
import app.albayt.core.domain.ChosenWallpaper
import app.albayt.core.domain.PutWallpaper
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.platform.PhonePicture
import app.albayt.core.platform.PhoneWallpaper
import app.albayt.core.platform.WallpaperPlace
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/** «الخلفيات» (design v10 P1; docs/specs/screens/account.md): the shelf, opened at [ground] where it names one. */
class WallpapersViewModel(
    ground: String?,
    chosen: ChosenWallpaper,
    phone: PhoneWallpaper,
    widgets: WidgetsOutside?,
) : ScreenViewModel<WallpapersUiState, WallpapersIntent, WallpapersEffect>(
    WallpapersUiState(
        ground = WallpaperGround.entries.firstOrNull { it.name == ground },
        widgets = widgets != null,
    ),
) {
    init {
        launch {
            chosen.last.collect { put ->
                val place = WallpaperPlace.entries.firstOrNull { it.name == put?.place }
                val current = put?.takeIf { place != null && phone.isStill(it.number, place) }
                setState { copy(current = current?.let { Wallpaper.of(it.id) }) }
            }
        }
    }

    override fun handle(intent: WallpapersIntent) = when (intent) {
        WallpapersIntent.Back -> sendEffect(WallpapersEffect.Back)
        is WallpapersIntent.Show -> setState { copy(ground = intent.ground) }
        is WallpapersIntent.Open -> sendEffect(WallpapersEffect.Open(intent.wallpaper.key()))
    }
}

internal fun Wallpaper.key() = WallpaperKey(id, dark = ground == WallpaperGround.Dark)

/**
 * One wallpaper (design v10 P2, P3): seen whole, and put up at the person's press, never otherwise.
 *
 * - **What was asked is done to its end,** though the page closes: a changed wallpaper has Android make the app's
 *   window again, and the widgets are coloured after it.
 * - **The widgets follow only a wallpaper that is up.** Where it could not be put up they stay as they were.
 */
class WallpaperViewModel(
    private val wallpaper: Wallpaper,
    private val chosen: ChosenWallpaper,
    private val phone: PhoneWallpaper,
    private val widgets: WidgetsOutside?,
) : ScreenViewModel<WallpaperUiState, WallpaperIntent, WallpapersEffect>(
    WallpaperUiState(wallpaper, sets = phone.sets, widgets = widgets != null),
) {
    private var failures = 0

    override fun handle(intent: WallpaperIntent) {
        when (intent) {
            WallpaperIntent.Back -> sendEffect(WallpapersEffect.Back)
            WallpaperIntent.PressPicture -> setState { copy(bare = !bare) }
            WallpaperIntent.Begin -> if (currentState.sets) ask() else put()
            WallpaperIntent.CloseAsking -> setState { copy(asking = false) }
            is WallpaperIntent.Choose -> setState { copy(place = intent.place) }
            is WallpaperIntent.Match -> setState { copy(match = intent.on) }
            WallpaperIntent.Set, WallpaperIntent.Retry -> put()
        }
    }

    /** The question opens with «لوّن ودجات البيت مثلها» on, where there is a widget to colour. */
    private fun ask() {
        setState { copy(asking = true, said = null) }
        launch(twiceIsSafe = true) {
            val any = widgets?.anyToColour() == true
            setState { copy(match = if (any) match ?: true else null) }
        }
    }

    private fun put() {
        if (currentState.working) return
        setState { copy(working = true, asking = false, said = null) }
        write(onFailed = ::failed) {
            val (width, height) = phone.screen()
            val painter = WallpaperPainter(wallpaper, width, height)
            val picture = PhonePicture(width, height, painter::row)
            if (currentState.sets) setIt(picture) else saveIt(picture)
        }
    }

    private suspend fun setIt(picture: PhonePicture) {
        val place = currentState.place
        val match = currentState.matchOffered == true
        when (val set = phone.set(picture, place)) {
            is AppResult.Success -> {
                chosen.keep(PutWallpaper(wallpaper.id, place.name, set.value))
                val matched = match && widgets?.match(wallpaper) == true
                done(WallpaperSaid.Up(matched))
            }
            is AppResult.Failure -> failed(set.error)
        }
    }

    private suspend fun saveIt(picture: PhonePicture) = when (val saved = phone.save(picture)) {
        is AppResult.Success -> done(WallpaperSaid.Saved)
        is AppResult.Failure -> failed(saved.error)
    }

    private fun done(said: WallpaperSaid) {
        failures = 0
        setState { copy(working = false, said = said) }
        launch {
            delay(SAID_FOR)
            setState { if (this.said === said) copy(said = null) else this }
        }
    }

    private fun failed(error: AppError) = failed(causeOf(error))

    override fun failed(cause: Cause) {
        val problem = Problem.of(cause, again = failures > 0)
        failures++
        setState { copy(working = false, said = WallpaperSaid.Failed(problem)) }
    }

    private companion object {
        /** A line with nothing to press goes by itself. */
        val SAID_FOR = 6.seconds
    }
}
