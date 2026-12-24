package app.albayt.app.shared.pagecheck

/**
 * The faults the page check found on real pages when it was first run (2026-12-24), and that the layout still has.
 * They are listed so that the check passes while they are open and nothing joins them unseen: a run fails on any
 * fault that is not here, and on any page here whose fault is gone, so the list never says more than the pages do.
 * A whole run prints the list as it would be written from what it found (`Report`).
 *
 * Every number below was measured by the check on the host's text engine, in pixels at 3 pixels a dp. None of it has
 * been looked at on a phone yet. Each cause given is what reading `PrintedPage` suggests: none is proven by a mend.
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
        // A line wider than its page, in the printed fonts. On the design screen at 100 %, 147 lines of 21 pages need
        // up to 13 px more than the page's 1,122 (page 336, line 2): the line's last word has less room than it takes,
        // and where that word is two glyphs only the first is laid out on its line (9 words: pages 17, 189, 216, 224,
        // 520, 526). On the owner's phone, 4 pages at 100 % and 25 at 130 %. On its side, 12 pages, by up to 5 px.
        // None on the two screens where the page is fitted to the height, which leaves room at the sides. Likely
        // cause: the letters are sized from the page's widest line, measured at one size and drawn at another, and
        // the text engine draws letters in whole pixels, so the two sizes do not agree; a page whose widest line is at
        // or over the printed 14.7 ems has no room to spare.
        known(
            """
            TooWide Owner Printed 100: 209, 369, 567, 601
            TooWide Owner Printed 130: 17, 164, 189, 198, 209-210, 216, 224, 273, 291, 323, 345, 369, 423, 446,
                455, 457, 520-521, 526-527, 567, 585, 597, 601
            TooWide Owner Printed 200: 164, 198, 209, 323, 345, 369, 455, 457, 521, 527, 567, 601
            TooWide Owner Printed 100 playing: 209, 369, 567, 601
            TooWide Owner Printed 130 playing: 17, 164, 189, 198, 209-210, 216, 224, 273, 291, 323, 345, 369,
                423, 446, 455, 457, 520-521, 526-527, 567, 585, 597, 601
            TooWide Design Printed 100: 17, 164, 189, 198, 209, 216, 224, 273, 291, 323, 336, 345, 369, 423,
                446, 520-521, 526, 577, 585, 597
            TooWide Design Printed 130: 17, 164, 198, 209, 273, 323, 345, 369, 423, 520-521, 577, 585, 597
            TooWide Design Printed 200: 17, 164, 198, 209, 224, 273, 291, 323, 345, 369, 423, 446, 520-521, 577,
                585, 597
            TooWide Design Printed 100 playing: 17, 164, 189, 198, 209, 216, 224, 273, 291, 323, 336, 345, 369,
                423, 446, 520-521, 526, 577, 585, 597
            TooWide Design Printed 130 playing: 17, 164, 198, 209, 273, 323, 345, 369, 423, 520-521, 577, 585,
                597
            TooWide OnItsSide Printed 100: 6, 140, 189, 193, 216, 520, 526, 535, 575, 586, 597, 601
            TooWide OnItsSide Printed 130: 6, 140, 189, 193, 216, 520, 526, 535, 575, 586, 597, 601
            TooWide OnItsSide Printed 200: 6, 140, 216, 586
            TooWide OnItsSide Printed 100 playing: 6, 140, 189, 193, 216, 520, 526, 535, 575, 586, 597, 601
            TooWide OnItsSide Printed 130 playing: 6, 140, 189, 193, 216, 520, 526, 535, 575, 586, 597, 601
            TooWide OnItsSide Printed 200 playing: 6, 140, 216, 586
            """,
        )

        // A line wider than its page, in the fallback font. Pages 1 and 2 at every text size: the last word of their
        // widest line is cut (page 2, line 4, word 7, on the design screen at 100 %: it needs 105 px and has 98, and 9
        // of its 11 characters are laid out). At 130 and 200 % more pages join them (page 123, line 1, at 200 %: 1,180
        // px in 1,122). Likely causes: the lines of pages 1 and 2 are centred with a fixed space between words, which
        // the fit counts as if it shrank with the letters; and the fit multiplies a size in sp, which Android does not
        // scale in proportion at large text sizes, so the letters come out larger than was fitted.
        known(
            """
            TooWide Narrow Fallback 100: 1-2
            TooWide Narrow Fallback 130: 2
            TooWide Narrow Fallback 200: 2
            TooWide Narrow Fallback 100 playing: 2
            TooWide Narrow Fallback 130 playing: 2
            TooWide Narrow Fallback 200 playing: 2
            TooWide Owner Fallback 100: 1-2
            TooWide Owner Fallback 130: 1-2, 6-7, 19, 27, 30, 37, 77, 87, 94, 103, 106-107, 117-118, 123, 127,
                132, 135, 152, 155-156, 189, 211, 221, 239, 251-252, 285, 287, 302-304, 309-310, 350, 352, 355,
                357, 369, 377, 380, 435, 446, 452-456, 479, 486-487, 499, 501-504, 507-508, 511, 518-519,
                521-522, 527, 529-530, 532-534, 536-537, 539, 543-544, 550, 552-553, 559-560, 565-567, 569-570,
                575-577, 583-585, 588, 590, 594-595
            TooWide Owner Fallback 200: 1-2
            TooWide Owner Fallback 100 playing: 1-2
            TooWide Owner Fallback 130 playing: 1-2, 6, 19, 30, 87, 107, 123, 156, 304, 380, 455, 530, 552,
                565-566, 569-570, 575-577, 585
            TooWide Owner Fallback 200 playing: 2
            TooWide Design Fallback 100: 1-2
            TooWide Design Fallback 130: 1-2, 30, 123, 156, 304, 380, 507, 530, 543, 552, 565-566, 570, 576-577,
                579, 591, 594
            TooWide Design Fallback 200: 1-2, 6, 19, 30, 87, 107, 118, 123, 127, 135, 156, 189, 251-252, 304,
                350, 355, 357, 377, 380, 446, 452-453, 455-456, 487, 499, 501-502, 504, 507, 511, 519, 530, 532,
                536, 539, 543-544, 550, 552, 565-567, 569-570, 575-579, 584-585, 588, 591, 594-595
            TooWide Design Fallback 100 playing: 1-2
            TooWide Design Fallback 130 playing: 1-2, 30, 123, 156, 304, 380, 507, 530, 552, 565-566, 570,
                576-577, 579, 591, 594
            TooWide Design Fallback 200 playing: 1-2
            TooWide Column Fallback 130: 2
            TooWide Column Fallback 200: 1-2
            TooWide Column Fallback 130 playing: 2
            TooWide Column Fallback 200 playing: 1-2
            TooWide OnItsSide Fallback 100: 2
            TooWide OnItsSide Fallback 130: 2
            TooWide OnItsSide Fallback 200: 2
            TooWide OnItsSide Fallback 100 playing: 2
            TooWide OnItsSide Fallback 130 playing: 2
            TooWide OnItsSide Fallback 200 playing: 2
            """,
        )

        // Letters that change with the text size in the same room, in the printed fonts: the basmala's line on the 96
        // pages that have one (up to 16 % smaller at 130 %), and a few of the widest pages by up to a pixel.
        // Likely cause: the basmala's size, and the size the widest line is measured at, are in sp.
        known(
            """
            FollowsTextSize Narrow Printed 130: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255, 262,
                267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418, 428,
                434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523, 526,
                528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Narrow Printed 200: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255, 262,
                267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418, 428,
                434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523, 526,
                528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Narrow Printed 130 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Narrow Printed 200 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Owner Printed 130: 2, 6, 17, 50, 77, 106, 128, 140, 151, 164, 177, 189, 198,
                208-210, 216, 221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322-323, 332,
                336, 342, 345, 350, 359, 367, 369, 377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440, 446,
                453-455, 457-458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520-521, 523, 526-528,
                531, 534-535, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566-568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Owner Printed 200: 2, 6, 17, 50, 77, 106, 128, 140, 151, 164, 177, 189, 198,
                208-210, 216, 221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322-323, 332,
                336, 342, 345, 350, 359, 367, 369, 377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440, 446,
                453-455, 457-458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520-521, 523, 526-528,
                531, 534-535, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566-568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Owner Printed 130 playing: 2, 6, 17, 50, 77, 106, 128, 140, 151, 164, 177, 189, 198,
                208-210, 216, 221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322-323, 332,
                336, 342, 345, 350, 359, 367, 369, 377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440, 446,
                453-455, 457-458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520-521, 523, 526-528,
                531, 534-535, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566-568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Owner Printed 200 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Design Printed 130: 2, 17, 50, 77, 106, 128, 151, 177, 189, 208, 210, 216, 221, 224,
                235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322, 332, 336, 342, 345, 350, 359, 367,
                377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496,
                499, 502, 507, 511, 515, 518, 520, 523, 526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554,
                556, 558, 560, 562, 564, 566, 568, 570, 572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Design Printed 200: 2, 17, 50, 77, 106, 128, 151, 177, 189, 208, 210, 216, 221, 224,
                235, 249, 255, 262, 267, 282, 291, 293, 305, 312, 322, 332, 336, 342, 350, 359, 367, 377, 385,
                396, 404, 411, 415, 418, 428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507,
                511, 515, 518, 520, 523, 526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560,
                562, 564, 566, 568, 570, 572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Design Printed 130 playing: 2, 17, 50, 77, 106, 128, 151, 177, 189, 208, 210, 216,
                221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322, 332, 336, 342, 345, 350,
                359, 367, 377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440, 446, 453, 458, 467, 477, 483,
                489, 496, 499, 502, 507, 511, 515, 518, 520, 523, 526, 528, 531, 534, 537, 542, 545, 549, 551,
                553-554, 556, 558, 560, 562, 564, 566, 568, 570, 572, 574-575, 577-578, 580, 582-583, 585-587,
                589-604
            FollowsTextSize Design Printed 200 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Column Printed 130: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255, 262,
                267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418, 428,
                434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523, 526,
                528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Column Printed 200: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255, 262,
                267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418, 428,
                434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523, 526,
                528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570, 572,
                574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Column Printed 130 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize Column Printed 200 playing: 2, 50, 77, 106, 128, 151, 177, 208, 221, 235, 249, 255,
                262, 267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418,
                428, 434, 440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
                526, 528, 531, 534, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566, 568, 570,
                572, 574-575, 577-578, 580, 582-583, 585-587, 589-604
            FollowsTextSize OnItsSide Printed 200: 2, 6, 17, 50, 77, 106-107, 128, 140, 151, 164, 177, 189, 193,
                198, 208-210, 216, 221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312, 322-323,
                332, 336, 342, 345, 350, 359, 367, 369, 377, 385, 396, 404, 411, 415, 418, 423, 428, 434, 440,
                446, 453-455, 457-458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520-521, 523,
                526-528, 531, 534-535, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566-568, 570,
                572, 574-575, 577-578, 580, 582-587, 589-604
            FollowsTextSize OnItsSide Printed 200 playing: 2, 6, 17, 50, 77, 106-107, 128, 140, 151, 164, 177,
                189, 193, 198, 208-210, 216, 221, 224, 235, 249, 255, 262, 267, 273, 282, 291, 293, 305, 312,
                322-323, 332, 336, 342, 345, 350, 359, 367, 369, 377, 385, 396, 404, 411, 415, 418, 423, 428,
                434, 440, 446, 453-455, 457-458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520-521,
                523, 526-528, 531, 534-535, 537, 542, 545, 549, 551, 553-554, 556, 558, 560, 562, 564, 566-568,
                570, 572, 574-575, 577-578, 580, 582-587, 589-604
            """,
        )

        // Letters that change with the text size in the same room, in the fallback font: every page, by up to 15 %
        // (on a phone on its side, at 200 % only). Likely cause: the fit multiplies a size in sp.
        known(
            """
            FollowsTextSize Narrow Fallback 130: 1-604
            FollowsTextSize Narrow Fallback 200: 1-604
            FollowsTextSize Narrow Fallback 130 playing: 1-604
            FollowsTextSize Narrow Fallback 200 playing: 1-604
            FollowsTextSize Owner Fallback 130: 1-604
            FollowsTextSize Owner Fallback 200: 1-604
            FollowsTextSize Owner Fallback 130 playing: 1-604
            FollowsTextSize Owner Fallback 200 playing: 1-604
            FollowsTextSize Design Fallback 130: 1-604
            FollowsTextSize Design Fallback 200: 1-604
            FollowsTextSize Design Fallback 130 playing: 1-604
            FollowsTextSize Design Fallback 200 playing: 1-604
            FollowsTextSize Column Fallback 130: 1-604
            FollowsTextSize Column Fallback 200: 1-604
            FollowsTextSize Column Fallback 130 playing: 1-604
            FollowsTextSize Column Fallback 200 playing: 1-604
            FollowsTextSize OnItsSide Fallback 200: 1-604
            FollowsTextSize OnItsSide Fallback 200 playing: 1-604
            """,
        )

        // Letters made smaller by the bars, in the printed fonts: where the page is fitted to the height, the bars grow
        // with the text and leave it less (page 3 on the narrow screen: 59.6 px at 100 %, 44.0 at 200 %). At 100 % in
        // the same room the letters are as small, so this is the room's doing, not the page's. Whether the page should
        // keep its letters there is a question for the design.
        known(
            """
            ShrinksWithBars Narrow Printed 130: 3-604
            ShrinksWithBars Narrow Printed 200: 1-604
            ShrinksWithBars Narrow Printed 130 playing: 1-604
            ShrinksWithBars Narrow Printed 200 playing: 1-604
            ShrinksWithBars Owner Printed 200 playing: 3-604
            ShrinksWithBars Design Printed 200 playing: 3-604
            ShrinksWithBars Column Printed 130: 1-604
            ShrinksWithBars Column Printed 200: 1-604
            ShrinksWithBars Column Printed 130 playing: 1-604
            ShrinksWithBars Column Printed 200 playing: 1-604
            """,
        )
    }
}
