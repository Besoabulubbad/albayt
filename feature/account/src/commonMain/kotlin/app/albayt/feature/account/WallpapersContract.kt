package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.platform.WallpaperPlace
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «الخلفيات» (P1): those on [ground], or all where it is null. [current] is the one that is the phone's own now, if
 * the app put it there; [widgets] says that this phone has the app's widgets.
 */
data class WallpapersUiState(
    val ground: WallpaperGround? = null,
    val current: Wallpaper? = null,
    val widgets: Boolean = true,
) : UiState

sealed interface WallpapersIntent : UiIntent {
    data object Back : WallpapersIntent

    /** Show those on [ground]; all of them where it is null. */
    data class Show(val ground: WallpaperGround?) : WallpapersIntent
    data class Open(val wallpaper: Wallpaper) : WallpapersIntent
}

/**
 * One wallpaper whole (P2), and where it goes (P3).
 *
 * @property sets Whether this phone lets an app put its wallpaper up; where not, it is saved to the pictures.
 * @property bare The wallpaper alone is seen.
 * @property asking The question of where it goes is open, at [place].
 * @property match «لوّن ودجات البيت مثلها», or null where there is no widget to colour. It is not offered for the
 *   lock screen, which has none.
 * @property working The press is being done.
 */
data class WallpaperUiState(
    val wallpaper: Wallpaper,
    val sets: Boolean = true,
    val widgets: Boolean = true,
    val bare: Boolean = false,
    val asking: Boolean = false,
    val place: WallpaperPlace = WallpaperPlace.Home,
    val match: Boolean? = null,
    val working: Boolean = false,
    val said: WallpaperSaid? = null,
) : UiState {
    val matchOffered: Boolean? get() = match.takeIf { place != WallpaperPlace.Lock }
}

/** What came of the press. */
sealed interface WallpaperSaid {
    /** It is up; [matched] is whether widgets took its colour with it. */
    data class Up(val matched: Boolean) : WallpaperSaid
    data object Saved : WallpaperSaid
    data class Failed(val problem: Problem) : WallpaperSaid
}

sealed interface WallpaperIntent : UiIntent {
    data object Back : WallpaperIntent

    /** The picture was pressed. */
    data object PressPicture : WallpaperIntent

    /** «اجعلها خلفية» at the foot, or «احفظها في الصور». */
    data object Begin : WallpaperIntent
    data object CloseAsking : WallpaperIntent
    data class Choose(val place: WallpaperPlace) : WallpaperIntent
    data class Match(val on: Boolean) : WallpaperIntent

    /** «اجعلها خلفية» in the sheet. */
    data object Set : WallpaperIntent
    data object Retry : WallpaperIntent
}

sealed interface WallpapersEffect : UiEffect {
    data object Back : WallpapersEffect
    data class Open(val key: AppNavKey) : WallpapersEffect
}
