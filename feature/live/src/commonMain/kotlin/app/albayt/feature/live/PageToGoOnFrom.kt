package app.albayt.feature.live

/**
 * The page a reciter goes on from after a break: the one he stopped at. The live's own place cannot say it, since that
 * is the last ayah he pressed, and he may have read pages past it.
 *
 * What he shows the listeners of another page does not keep him there: the play turns back. A page he only turned to,
 * with nothing shown of it, is where he means to go on, and stays.
 */
internal class PageToGoOnFrom {
    /** The page before him; and in a break the one he stopped at, and those an ayah was shown of. */
    private var open: Int? = null
    private var stoppedAt: Int? = null
    private val shownOf = mutableSetOf<Int>()
    private var recites = false

    /** The page before him: where his Mushaf opens again when it had to leave the screen. Null before the first. */
    val at: Int? get() = open

    /** This is a break of a recitation that was seen here. One who came in during a break has no page of his own. */
    val isKnown: Boolean get() = stoppedAt != null

    /** [page] is before him, whoever turned to it. */
    fun isAt(page: Int) {
        open = page
    }

    /** The live is in a break; the first word of it says where he stopped. */
    fun rests() {
        if (!recites) return
        recites = false
        stoppedAt = open
        shownOf.clear()
    }

    /** The listeners are shown an ayah of [page] in this break. */
    fun shows(page: Int) {
        shownOf += page
    }

    /** He recites. After a break, the page to turn back to: null where he is at it, or means to go on elsewhere. */
    fun recites(): Int? {
        val back = stoppedAt.takeIf { open in shownOf && open != stoppedAt }
        recites = true
        stoppedAt = null
        return back
    }
}
