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
     * The page is one of the always-dark ones, and the strip behind the status bar over it is dark with it. While
     * such a page fades in over another, that strip fades in with it, so that what the page under it draws there
     * (the Moon page's moon) goes out evenly with the rest.
     */
    const val NIGHT = "albayt.night"

    /** The metadata of a page that reaches the top. */
    val reachesTop: Map<String, Any> = mapOf(REACHES_TOP to true)

    /** The metadata of an always-dark page that ends under the status bar. */
    val night: Map<String, Any> = mapOf(NIGHT to true)
}
