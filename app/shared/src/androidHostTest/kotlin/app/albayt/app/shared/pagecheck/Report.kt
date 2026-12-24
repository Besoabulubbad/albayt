package app.albayt.app.shared.pagecheck

/** What a run found, in words: printed with every run, so the test report holds the measurements. */
internal object Report {

    /**
     * Each kind of fault at each look: on how many pages and lines, and its worst case. Then every line that is wider
     * than its page, word by word; then, look by look, how far the text of a line is taller than its slot ([over]),
     * which is a measurement and no fault. When the run covered the [whole] Mushaf, the lines of [KnownFaults] as they
     * would be written from this run follow.
     */
    fun of(found: List<Problem>, over: Map<Look, List<Pair<Int, OverSlot>>>, whole: Boolean): String = buildString {
        val byFault = found.filter { Fault.of(it.rule) != null }.groupBy { Fault.of(it.rule)!! to it.case.look }
            .toSortedMap(compareBy({ it.first }, { it.second.playing }, { it.second.textScale }))
        if (byFault.isEmpty()) appendLine("  no fault found")
        byFault.forEach { (at, problems) ->
            val pages = problems.map { it.case.page }.distinct()
            val worst = problems.maxBy { it.measured - it.allowed }
            appendLine("  ${at.first} at ${at.second}: ${pages.size} pages, ${problems.size} faults; the worst: $worst")
        }
        val wide = found.filter { Fault.of(it.rule) == Fault.TooWide }
        if (wide.isNotEmpty()) appendLine("  every line wider than its page:")
        wide.forEach { appendLine("    $it") }
        appendLine("  text taller than its slot (a measurement, not a fault):")
        over.forEach { (look, pages) ->
            val taller = pages.filter { it.second.over > PIXEL }
            val worst = taller.maxByOrNull { it.second.over }
            val most = worst?.let { (page, line) ->
                "; the most: page $page, line ${line.line}, ${line.text} px of text in a slot of ${line.slot}"
            }.orEmpty()
            appendLine("    $look: ${taller.size} of ${pages.size} pages$most")
        }
        if (whole) {
            appendLine("  KnownFaults, as this run would write it:")
            byFault.forEach { (at, problems) ->
                val line = KnownFaults.line(at.first, at.second, problems.map { it.case.page }.distinct())
                appendLine(line.prependIndent("    "))
            }
        }
    }

    /** A share of a height may round a pixel up or down. */
    private const val PIXEL = 1f
}
