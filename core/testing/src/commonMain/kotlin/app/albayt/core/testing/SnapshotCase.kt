package app.albayt.core.testing

import androidx.compose.runtime.Composable

/**
 * One visual state to screenshot, written once in a module's `commonTest` and rendered by both platform runners:
 * [ScreenshotSuite] on Android (Robolectric) and `verifySnapshots` on iOS (simulator).
 *
 * Images are `<name>_<variant>.png` under `<module>/screenshots/<androidHostTest|iosSimulatorArm64>/`. Every case runs
 * in `PreviewVariants.Standard`; [fullMatrix] adds the 320 dp width on Android for a default state.
 *
 * [screen] says the case is a whole page whose layout answers to the shape of the screen: on Android it is also
 * drawn as a phone on its side and as a tablet upright (`PreviewVariants.Screens`), in its column as the app's shell
 * draws it (design answers, "Sizes").
 */
class SnapshotCase(
    val name: String,
    val fullMatrix: Boolean = false,
    val screen: SnapshotScreen? = null,
    val content: @Composable () -> Unit,
) {
    override fun toString(): String = name
}

/** A whole page, by the ground it stands on. */
enum class SnapshotScreen {
    /** The app's own ground, in the look of the variant. */
    Page,

    /** A page that the shell gives the whole width, and that stands in two halves where there is room. */
    WidePage,

    /** One of the always-dark pages (the moon's): the sides of its column are dark with it. */
    NightPage,
}
