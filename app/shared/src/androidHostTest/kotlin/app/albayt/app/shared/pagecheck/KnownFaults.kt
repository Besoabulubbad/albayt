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
        // One kind is left, and it is a question for the design, not a mend: at large text the bars above and below
        // the page grow, the page has less height, and on a screen where the page is fitted to its height the letters
        // become smaller than they are at 100 %. The page still never follows the text size by itself. The choices are
        // in docs/design-requests.md.
        //
        // Gone since 24 December 2026, on every page, screen, font and text size: a line wider than its page (a word
        // squeezed or cut), and the page's letters following the text size. The lines are now measured at the size
        // they are drawn in (`PageMeasure.fitting`), and the page's base size no longer takes the text size.
        //
        // Listed again on 25 December 2026, from a whole run with the player bar of ADR 0051, which is taller on a
        // phone: more pages with the player open, and the pages' own fonts at 130 % on the owner's phone class.
        known(
            """
            ShrinksWithBars Column Fallback 130: 1-604
            ShrinksWithBars Column Fallback 200: 1-604
            ShrinksWithBars Column Fallback 130 playing: 1-604
            ShrinksWithBars Column Fallback 200 playing: 1-604
            ShrinksWithBars Column Printed 130: 1-604
            ShrinksWithBars Column Printed 200: 1-604
            ShrinksWithBars Column Printed 130 playing: 1-604
            ShrinksWithBars Column Printed 200 playing: 1-604
            ShrinksWithBars Narrow Fallback 130: 1, 3-604
            ShrinksWithBars Narrow Fallback 200: 1-604
            ShrinksWithBars Narrow Fallback 130 playing: 1-604
            ShrinksWithBars Narrow Fallback 200 playing: 1-604
            ShrinksWithBars Narrow Printed 130: 3-604
            ShrinksWithBars Narrow Printed 200: 3-604
            ShrinksWithBars Narrow Printed 130 playing: 1-604
            ShrinksWithBars Narrow Printed 200 playing: 1-604
            ShrinksWithBars Design Fallback 130: 3, 5, 9-18, 21-26, 28, 31-32, 34, 39-41, 43-49, 53, 55-57,
                59-61, 63-64, 66-69, 72, 74-76, 79-85, 88-89, 91, 93, 95-99, 101, 105, 108-115, 119-122, 126,
                133-134, 136-138, 141-142, 144-149, 151, 158-164, 166-168, 170-171, 173, 175-185, 187-188,
                190-198, 201-202, 204-207, 209-210, 216, 220, 222, 225-226, 229, 231-235, 237-238, 240, 243-244,
                246, 248, 250, 255, 257-262, 264-265, 268-271, 275-279, 281, 284, 292, 294-296, 305-306, 311,
                315, 318-320, 322, 324-325, 329-332, 335, 337-339, 341-342, 348, 353, 358, 360-361, 363,
                365-366, 381-382, 386, 388-390, 393-402, 404, 406-407, 410, 414, 417-418, 421-422, 424-426,
                428-431, 436, 438, 441-442, 445, 450-451, 462, 465-467, 469-476, 478, 480, 482, 484-485, 488,
                490, 493-494, 498, 509, 531, 540-541, 547-548, 555, 557, 561, 600, 602-604
            ShrinksWithBars Design Fallback 200: 3-5, 7-18, 20-26, 28-29, 31-35, 38-49, 51-76, 78-86, 88-89,
                91-93, 95-102, 104-106, 108-115, 119-122, 124-126, 128, 132-134, 136-149, 151, 153-154, 157-171,
                173, 175-188, 190-198, 200-210, 212, 215-218, 220, 222-229, 231-238, 240-248, 250, 253-262,
                264-265, 267-272, 275-282, 284, 287-288, 291-292, 294-296, 298-299, 301-302, 305-307, 310-315,
                317-320, 322, 324-325, 327-332, 334-339, 341-342, 346-349, 353, 358-366, 370, 372-373, 376,
                378-379, 381-382, 385-386, 388-408, 410-411, 414-433, 436-438, 440-445, 448-451, 459, 461-478,
                480, 482-485, 488-494, 496-498, 500, 505-506, 509-510, 512-515, 517, 531, 538, 540-542, 545-548,
                551, 554-555, 557-558, 561, 564, 571, 573, 580, 598, 600-604
            ShrinksWithBars Design Fallback 130 playing: 3-155, 157-551, 553-564, 567-569, 571-575, 580-584,
                586-590, 592-596, 598-604
            ShrinksWithBars Design Fallback 200 playing: 3-604
            ShrinksWithBars Design Printed 200 playing: 3-604
            ShrinksWithBars Owner Fallback 130: 3, 5, 9-18, 21-26, 28, 31-32, 34, 39-41, 43-49, 53, 55-57,
                59-61, 63-64, 66-69, 72, 74-76, 79-85, 88-89, 91, 93, 95-99, 101, 105, 108-115, 119-122, 126,
                133-134, 136-138, 141-142, 144-149, 151, 159-164, 166-168, 170-171, 173, 175-185, 187-188,
                190-198, 201-202, 204-207, 209-210, 216, 220, 222, 225-226, 229, 231-235, 237-238, 240, 243-244,
                246, 248, 255, 257-262, 264-265, 268-271, 275-279, 281, 284, 288, 292, 294-296, 305-306, 311,
                315, 318-320, 322, 324-325, 329-332, 335, 337-339, 341-342, 348, 353, 358-361, 363, 365-366,
                381-382, 386, 388-390, 393-402, 404, 406-408, 410, 414, 417-418, 421-422, 424-426, 428-431, 436,
                438, 441-442, 445, 450-451, 462, 465-467, 469-476, 478, 480, 482, 484-485, 488, 490, 493-494,
                498, 509, 531, 540-541, 547-548, 555, 557, 561, 600, 602-604
            ShrinksWithBars Owner Fallback 200: 3-5, 7-18, 20-26, 28-29, 31-35, 38-49, 51-76, 78-86, 88-89,
                91-93, 95-102, 104-106, 108-115, 119-122, 124-126, 128, 132-134, 136-149, 151, 153-154, 157-171,
                173, 175-188, 190-198, 200-212, 215-218, 220, 222-229, 231-238, 240-248, 250, 253-262, 264-273,
                275-282, 284, 287-288, 291-292, 294-296, 298-302, 305-307, 310-315, 317-320, 322, 324-325,
                327-332, 334-343, 346-349, 352-353, 358-366, 370, 372-373, 376, 378-379, 381-382, 385-386,
                388-411, 414-433, 436-438, 440-445, 448-451, 459, 461-478, 480, 482-485, 488-494, 496-498, 500,
                505-506, 509-510, 512-515, 517, 531, 538, 540-542, 545-548, 551, 553-555, 557-558, 561, 564,
                571, 573, 580, 598, 600-604
            ShrinksWithBars Owner Fallback 130 playing: 3-155, 157-564, 567-569, 571-575, 578, 580-584, 586-590,
                592-596, 598-604
            ShrinksWithBars Owner Fallback 200 playing: 1, 3-604
            ShrinksWithBars Owner Printed 130 playing: 3-604
            ShrinksWithBars Owner Printed 200 playing: 3-604
            """,
        )
    }
}
