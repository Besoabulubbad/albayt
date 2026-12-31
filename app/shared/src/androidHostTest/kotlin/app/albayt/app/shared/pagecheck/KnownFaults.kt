package app.albayt.app.shared.pagecheck

/**
 * What the page check finds on real pages that is known and not yet settled (first run 2026-12-24).
 * They are listed so that the check passes while they are open and nothing joins them unseen: a run fails on any
 * fault that is not here, and on any page here whose fault is gone, so the list never says more than the pages do.
 * A whole run prints the list as it would be written from what it found (`Report`).
 *
 * Everything below was measured by the check on the host's text engine, at 3 pixels a dp, and has not been looked at
 * on a phone.
 */
internal object KnownFaults {

    /** The pages known to have [fault] at [look]. */
    fun pages(fault: Fault, look: Look): Set<Int> = table[fault to look].orEmpty()

    /** A line of the list, as it is written below. */
    fun line(fault: Fault, look: Look, pages: Iterable<Int>): String {
        val runs = ranges(pages).split(", ")
        val playing = if (look.playing) " $PLAYING" else ""
        val lines = mutableListOf("$fault ${look.screen} ${look.letters} ${look.percent}$playing:")
        for (run in runs) {
            val longer = "${lines.last()} $run,"
            if (longer.length > WIDTH) lines += "    $run," else lines[lines.lastIndex] = longer
        }
        return lines.joinToString("\n").removeSuffix(",")
    }

    /**
     * Reads lines as [line] writes them: `TooWide Design Printed 100: 17, 164`, the pages going on underneath, and
     * `playing` after the text size where a recitation is under way.
     */
    fun read(lines: String): Map<Pair<Fault, Look>, Set<Int>> = ENTRY.findAll(lines.trim()).associate { entry ->
        val said = entry.groupValues
        val look = Look(
            screen = Screen.valueOf(said[SCREEN]),
            letters = Letters.valueOf(said[LETTERS]),
            textScale = said[TEXT].toFloat() / PERCENT,
            playing = said[PLAYS].isNotEmpty(),
        )
        (Fault.valueOf(said[FAULT]) to look) to pagesOf(said[PAGES])
    }

    private fun MutableMap<Pair<Fault, Look>, Set<Int>>.known(lines: String) {
        read(lines).forEach { (at, pages) -> check(put(at, pages) == null) { "$at is listed twice" } }
    }

    /** A fault, a screen, the letters, the text size and whether it plays; then everything up to the next such head. */
    private val ENTRY = Regex("""(\w+) (\w+) (\w+) (\d+)( playing)?:([^:]*?)(?=\s+\w+ \w+ \w+ \d+( playing)?:|\s*$)""")
    private const val FAULT = 1
    private const val SCREEN = 2
    private const val LETTERS = 3
    private const val TEXT = 4
    private const val PLAYS = 5
    private const val PAGES = 6
    private const val PLAYING = "playing"
    private const val WIDTH = 100
    private const val PERCENT = 100f

    private val table: Map<Pair<Fault, Look>, Set<Int>> = buildMap {
        // Nothing is listed since 31 December 2026: a whole run finds no fault on any page, screen, font or text
        // size, with a recitation under way and without one.
        //
        // The last kind went that day. At large text the bars above and below the page grew, the page had less
        // height, and on a screen where the page is fitted to its height the letters became smaller than they are
        // at 100 %. The design answered (round 4, point 9): the bars give way, not the page. Around a fitted page
        // each bar is as tall as at 100 % (`BarsOfAFittedPage`), and the rule that found the fault stays, so the
        // bars cannot take of the page again unseen.
        //
        // Gone since 24 December 2026, on every page, screen, font and text size: a line wider than its page (a word
        // squeezed or cut), and the page's letters following the text size. The lines are now measured at the size
        // they are drawn in (`PageMeasure.fitting`), and the page's base size no longer takes the text size.
        //
        // A fault that comes back is written here as a whole run prints it, between the quotes.
        known("")
    }
}
