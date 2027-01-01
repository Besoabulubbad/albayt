package app.albayt.core.navigation

/** What a page says of itself to the app's shell, in its entry's metadata. */
object PageMeta {
    /**
     * The page reaches the top of the screen, behind the phone's status bar, and keeps clear of that bar itself.
     * The Moon page does: its moon rides over its top bar and out of the screen, and a page that ended under the
     * status bar would cut it there whenever the page fades in or out.
     */
    const val REACHES_TOP = "albayt.reachesTop"

    /**
     * The page is one of the always-dark ones. The strip behind the status bar over it is dark with it, and so are
     * the empty sides of its column on a wide screen. While such a page fades in over another, they fade in with it,
     * so that what the page under it draws there (the Moon page's moon) goes out evenly with the rest.
     */
    const val NIGHT = "albayt.night"

    /**
     * The page fills the width of the screen. Every other page keeps the phone layout, in a column in the middle of
     * a wide screen; the reader is the one exception (design answers, "Sizes").
     */
    const val FILLS_WIDTH = "albayt.fillsWidth"

    /** The metadata of a page that reaches the top. */
    val reachesTop: Map<String, Any> = mapOf(REACHES_TOP to true)

    /** The metadata of an always-dark page that reaches the top. */
    val nightReachingTop: Map<String, Any> = mapOf(REACHES_TOP to true, NIGHT to true)

    /** The metadata of a page that is a picture of the whole screen: as wide as it, and up to its top. */
    val wholeScreen: Map<String, Any> = mapOf(REACHES_TOP to true, FILLS_WIDTH to true)

    /** The metadata of a page that fills the width. */
    val fillsWidth: Map<String, Any> = mapOf(FILLS_WIDTH to true)

    /** The metadata of an always-dark page that ends under the status bar. */
    val night: Map<String, Any> = mapOf(NIGHT to true)
}
