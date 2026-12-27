package app.albayt.app.shared.pagecheck

import app.albayt.core.designsystem.preview.PreviewVariant

/**
 * The screens the page check lays pages out on, in dp (docs/testing/quran.md): the reader's on five of them. Each is a
 * whole screen, so the page gets the room its own screen really leaves it: the screen less the bars and the margins.
 */
internal enum class Screen(val width: Int, val height: Int) {
    /** The narrowest screen the app is built for (the screenshots' 320 dp), as tall as a 16:9 phone of that width. */
    Narrow(width = 320, height = 568),

    /** The owner's phone class: a 1080 by 2340 px screen at 3 pixels a dp. */
    Owner(width = 360, height = 780),

    /** The design's phone (390 by 844), which the screenshots and the journeys run on. */
    Design(width = 390, height = 844),

    /** The design's widest column (560 dp) as a screen, in the shape of the designer's tablet (800 by 1140). */
    Column(width = 560, height = 800),

    /**
     * The owner's own phone as he has it (27 December 2026): 1080 by 2340 at 450 to the inch, Samsung's zoom of the
     * screen, less its two bars. The reciter's page is checked on it, since it was there that it was seen squeezed.
     */
    Zoomed(width = 384, height = 780),

    /** A phone on its side, as `LandscapeTest` has it: the page fills the width and is scrolled. */
    OnItsSide(width = 844, height = 390),
    ;

    /** On a screen wider than tall the reader scrolls the page instead of fitting it to the height. */
    val scrolled: Boolean get() = width > height

    companion object {
        // Robolectric's names for them, at the density of the screenshots (3 pixels a dp), but for the zoomed one.
        const val NARROW = "w320dp-h568dp-port-xxhdpi"
        const val OWNER = "w360dp-h780dp-port-xxhdpi"
        const val DESIGN = "w390dp-h844dp-port-xxhdpi"
        const val ZOOMED = "w384dp-h780dp-port-450dpi"
        const val COLUMN = "w560dp-h800dp-port-xxhdpi"
        const val ON_ITS_SIDE = "w844dp-h390dp-land-xxhdpi"
    }
}

/** The three text sizes of the screenshots (docs/guides/quality-bar.md): 100, 130 and 200 %. */
internal val TextScales: List<Float> =
    listOf(1f, PreviewVariant.FONT_SCALE_LARGE, PreviewVariant.FONT_SCALE_LARGEST)

/** What draws the page: its own font of the 1405H print, or Digital Khatt until that font is on the device. */
internal enum class Letters(val named: String) { Printed("printed font"), Fallback("fallback font") }

/**
 * A way a page is looked at: the screen, the letters, the text size, and whether a recitation is under way, whose
 * player bar takes height from the page. [live]: it is the page a live's reciter reads from, not the reader's.
 */
internal data class Look(
    val screen: Screen,
    val letters: Letters,
    val textScale: Float,
    val playing: Boolean = false,
    val live: Boolean = false,
) {
    val percent: Int get() = (textScale * PERCENT).toInt()

    /** The page is scrolled where it is taller than its room: the reader's on its side, a live's always. */
    val scrolled: Boolean get() = screen.scrolled || live

    override fun toString(): String = "${screen.width} by ${screen.height} dp, text $percent %, ${letters.named}" +
        (if (playing) ", playing" else "") + if (live) ", a live's reciter" else ""

    private companion object {
        const val PERCENT = 100
    }
}

/** One page laid out once. */
internal data class Case(val page: Int, val look: Look) {
    override fun toString(): String = "page $page, $look"
}
