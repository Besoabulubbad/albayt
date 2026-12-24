package app.albayt.core.designsystem.preview

import androidx.compose.runtime.Immutable
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.localization.AppLanguage

/**
 * One cell of the screenshot and preview matrix (docs/guides/quality-bar.md): language × theme × font scale × width.
 * Arabic only today; English variants join when English is offered (ADR 0014).
 *
 * With a [heightDp] the cell is a whole screen of that size, drawn as the app's shell draws a page: in its column of
 * at most 560 dp, with the sides empty (design answers, "Sizes"). Without one it is as tall as what it shows.
 */
@Immutable
data class PreviewVariant(
    val language: AppLanguage,
    val theme: ThemeMode,
    val fontScale: Float = 1f,
    val widthDp: Int = WIDTH_DESIGN,
    val heightDp: Int? = null,
) {
    /** Stable file-name fragment, e.g. `ar_dark_f130_w320`, or `ar_light_f100_w800_h360` for a whole screen. */
    val id: String
        get() = buildString {
            append(language.tag)
            append(if (theme == ThemeMode.Dark) "_dark" else "_light")
            append("_f").append((fontScale * PERCENT).toInt())
            append("_w").append(widthDp)
            if (heightDp != null) append("_h").append(heightDp)
        }

    /** The [id], so parameterised test names read `tokenSheet[ar_light_f100_w390]`. */
    override fun toString(): String = id

    companion object {
        /** The design width (`size.screenWidth`). */
        const val WIDTH_DESIGN = 390
        const val WIDTH_NARROW = 320

        /** A phone on its side, as the board draws it (Z1 to Z5): 800 by 360. */
        const val WIDTH_ON_ITS_SIDE = 800
        const val HEIGHT_ON_ITS_SIDE = 360

        /** A tablet upright, as the board draws it (Z6): 800 by 1140. */
        const val WIDTH_TABLET = 800
        const val HEIGHT_TABLET = 1140

        /** A common enlarged setting. */
        const val FONT_SCALE_LARGE = 1.3f

        /** Design v8 §9: font scaling to 200 % without clipping. */
        const val FONT_SCALE_LARGEST = 2f
        private const val PERCENT = 100
    }
}

/** The named sets of variants that tests and previews iterate. */
object PreviewVariants {
    val Light = PreviewVariant(AppLanguage.Arabic, ThemeMode.Light)
    val Dark = PreviewVariant(AppLanguage.Arabic, ThemeMode.Dark)

    /** Every case: light and dark, at 100 %, 130 % and 200 % (design v8 §9), at the design width. */
    val Standard: List<PreviewVariant> = listOf(Light, Dark).flatMap { base ->
        listOf(
            base,
            base.copy(fontScale = PreviewVariant.FONT_SCALE_LARGE),
            base.copy(fontScale = PreviewVariant.FONT_SCALE_LARGEST),
        )
    }

    /** A component's or screen's default state also runs at 320 dp: 12 cells. */
    val Matrix: List<PreviewVariant> = Standard.flatMap { listOf(it, it.copy(widthDp = PreviewVariant.WIDTH_NARROW)) }

    /**
     * The other shapes of screen (design answers, "Sizes"), for the screens whose layout answers to them: a phone on
     * its side, which is short, at every text size, since the short forms change with it; and a tablet upright, which
     * shows the column, at 100 %. 8 cells.
     */
    val Screens: List<PreviewVariant> = Standard.map {
        it.copy(widthDp = PreviewVariant.WIDTH_ON_ITS_SIDE, heightDp = PreviewVariant.HEIGHT_ON_ITS_SIDE)
    } + listOf(Light, Dark).map {
        it.copy(widthDp = PreviewVariant.WIDTH_TABLET, heightDp = PreviewVariant.HEIGHT_TABLET)
    }
}
