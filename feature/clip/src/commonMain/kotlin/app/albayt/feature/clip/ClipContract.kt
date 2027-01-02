package app.albayt.feature.clip

import app.albayt.core.common.Problem
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.designsystem.clip.ClipStage
import app.albayt.core.domain.ClipContent
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipShape
import app.albayt.core.model.MadeClip
import app.albayt.core.model.PageFont
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import app.albayt.core.ui.dataOrNull

/**
 * «مقطع فيديو» (design v10 V2 to V6): the clip of [run] as it is set up, then as it is [making], then its [film]. A
 * choice is kept through all three.
 *
 * @property content What the clip holds. While [run] has just been changed it is still the one before.
 * @property fonts What each page of it is drawn with, as it is told.
 */
data class ClipUiState(
    val run: ClipRun,
    val choice: ClipChoice = ClipChoice(),
    val content: ScreenState<ClipContent> = ScreenState.Loading,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val playback: Playback = Playback.Still(),
    val sheet: ClipSheet? = null,
    val making: Making? = null,
    val film: Film? = null,
    /** Whether this phone saves a clip among its own videos. */
    val saves: Boolean = true,
) : UiState {
    /** The content of the run as it is now, or null while it is read. */
    val settled: ClipContent? get() = content.dataOrNull?.takeIf { it.run == run }

    /** From the first picture to the last, or null while it is not known. */
    val lengthMs: Long? get() = settled?.let { it.lengthMs + ClipStage.closingMs(choice.named) }

    val tooLong: Boolean get() = lengthMs?.let { it > ClipRun.MOST_MS } == true
}

/** How the clip that is being set up is heard. */
sealed interface Playback {
    /** It stands: [atMs] into it, or on its first picture's words where that is null. */
    data class Still(val atMs: Long? = null) : Playback
    data object Playing : Playback

    /** Its sound has ended, and its last two seconds are shown. */
    data object Closing : Playback
}

/** A clip being made: how much of it is done, and that it waits for the app to be in front; or why it could not be. */
data class Making(val percent: Int = 0, val waits: Boolean = false, val problem: Problem? = null)

/** A clip that is made. [said] is what came of a press on «احفظ في هاتفك». */
data class Film(
    val clip: MadeClip,
    val playing: Boolean = false,
    val saving: Boolean = false,
    val said: Saved? = null,
)

sealed interface Saved {
    data object Done : Saved
    data class Failed(val problem: Problem) : Saved
}

sealed interface ClipSheet {
    data object Ayahs : ClipSheet
    data object Shape : ClipSheet
    data object Follow : ClipSheet

    /**
     * The recitation is not on the phone (V6): it needs [bytes]. [percent] is how much of it has come, null until it is
     * asked for; [problem] is why it did not come.
     */
    data class Fetch(val bytes: Long, val percent: Int? = null, val problem: Problem? = null) : ClipSheet

    /** The phone is on mobile data and the person keeps downloads to Wi-Fi (Q10b). */
    data class Network(val bytes: Long) : ClipSheet
}

sealed interface ClipIntent : UiIntent {
    data object Back : ClipIntent
    data object Retry : ClipIntent

    /** The app came to the front, or left it. */
    data class Front(val here: Boolean) : ClipIntent

    /** The picture was pressed: play, or stop. */
    data object PressPicture : ClipIntent

    /** A choice on the page (V2). */
    sealed interface Choose : ClipIntent
    data class Design(val design: ClipDesign) : Choose
    data class Shape(val shape: ClipShape) : Choose
    data class Follow(val follow: ClipFollow) : Choose
    data class Named(val on: Boolean) : Choose
    data class Run(val from: Int, val to: Int) : Choose

    data class Open(val sheet: ClipSheet) : ClipIntent
    data object CloseSheet : ClipIntent

    /** «نزّل», and «نزّل الآن» of the question about mobile data. */
    data object Fetch : ClipIntent
    data object FetchAnyway : ClipIntent

    /** «اصنع المقطع», and «أعد المحاولة»: [pictures] sets the clip's own pictures, which takes a moment. */
    class Make(val pictures: () -> ClipFrames) : ClipIntent
    data object Stop : ClipIntent

    /** About a film that is made (V5). */
    sealed interface OfFilm : ClipIntent

    /** It came to its end, or could not play. */
    data object FilmEnded : OfFilm
    data object Share : OfFilm
    data object Save : OfFilm
}

sealed interface ClipEffect : UiEffect {
    data object Back : ClipEffect
}
