package app.albayt.app.shared.pagecheck

/**
 * A kind of fault the page check has found on real pages and that the layout still has ([KnownFaults]). Each is one
 * thing wrong with a page at one look, whatever the number of lines it shows on.
 */
internal enum class Fault(val rules: Set<Rule>, val says: String) {
    TooWide(setOf(Rule.Squeezed, Rule.Cut, Rule.WiderThanPage), "a line wider than the page: words squeezed or cut"),
    FollowsTextSize(setOf(Rule.FollowsTextSize), "letters that change with the text size, in the same room"),
    ShrinksWithBars(setOf(Rule.ShrinksWithBars), "letters made smaller by the bars growing with the text"),
    ;

    companion object {
        fun of(rule: Rule): Fault? = entries.firstOrNull { rule in it.rules }
    }
}

/**
 * What a run found, held against what is known: the build passes only when the two are the same over the pages the
 * run checked. A fault that is not in the list fails it, and so does a listed fault that is no longer there: its
 * line is then taken out of the list, so the list never says more than the pages do.
 */
internal class Verdict(
    /** Faults of a kind no page is known to have, each one a failure. */
    val unknown: List<Problem>,
    /** Pages with a known kind of fault at a look where the list does not have them, with what was found. */
    val added: Map<Pair<Fault, Look>, List<Problem>>,
    /** Pages the list has at a look where the fault was not found. */
    val gone: Map<Pair<Fault, Look>, Set<Int>>,
    /** The known faults found again, as the list has them. */
    val still: Map<Pair<Fault, Look>, Set<Int>>,
) {
    val sound: Boolean get() = unknown.isEmpty() && added.isEmpty() && gone.isEmpty()

    override fun toString(): String = buildString {
        if (unknown.isNotEmpty()) {
            appendLine("${unknown.size} faults of a kind no page is known to have:")
            unknown.take(SHOWN).forEach { appendLine("  $it") }
        }
        added.forEach { (at, problems) ->
            val pages = problems.map { it.case.page }.distinct()
            appendLine("${at.first} on ${pages.size} pages not in KnownFaults at ${at.second}: ${ranges(pages)}")
            problems.take(SHOWN).forEach { appendLine("  $it") }
        }
        gone.forEach { (at, pages) ->
            appendLine("${at.first} is no longer found at ${at.second}, take out of KnownFaults: ${ranges(pages)}")
        }
    }

    companion object {
        private const val SHOWN = 12

        /** [problems] found over [pages] at [looks], against [known]. */
        fun of(
            problems: List<Problem>,
            pages: Iterable<Int>,
            looks: Iterable<Look>,
            known: (Fault, Look) -> Set<Int> = KnownFaults::pages,
        ): Verdict {
            val checked = pages.toSet()
            val found = problems.filter { Fault.of(it.rule) != null }.groupBy { Fault.of(it.rule)!! to it.case.look }
            val added = LinkedHashMap<Pair<Fault, Look>, List<Problem>>()
            val gone = LinkedHashMap<Pair<Fault, Look>, Set<Int>>()
            val still = LinkedHashMap<Pair<Fault, Look>, Set<Int>>()
            for (fault in Fault.entries) {
                for (look in looks) {
                    val at = fault to look
                    val listed = known(fault, look).intersect(checked)
                    val here = found[at].orEmpty()
                    val pagesHere = here.mapTo(HashSet()) { it.case.page }
                    here.filter { it.case.page !in listed }.takeIf { it.isNotEmpty() }?.let { added[at] = it }
                    (listed - pagesHere).takeIf { it.isNotEmpty() }?.let { gone[at] = it }
                    listed.intersect(pagesHere).takeIf { it.isNotEmpty() }?.let { still[at] = it }
                }
            }
            return Verdict(problems.filter { Fault.of(it.rule) == null }, added, gone, still)
        }
    }
}

/** Pages as `1-2, 17, 30-32`. */
internal fun ranges(pages: Iterable<Int>): String {
    val sorted = pages.sorted()
    val runs = mutableListOf<IntRange>()
    for (page in sorted) {
        val last = runs.lastOrNull()
        if (last != null && page == last.last + 1) runs[runs.lastIndex] = last.first..page else runs += page..page
    }
    return runs.joinToString(", ") { if (it.first == it.last) "${it.first}" else "${it.first}-${it.last}" }
}

/** The pages `1-2, 17, 30-32` names. */
internal fun pagesOf(ranges: String): Set<Int> = ranges.split(',').map(String::trim).filter(String::isNotEmpty)
    .flatMapTo(HashSet()) { run ->
        val ends = run.split('-').map(String::toInt)
        ends.first()..ends.last()
    }
