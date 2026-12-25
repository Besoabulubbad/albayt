package app.albayt.core.analytics

import app.albayt.core.common.KeptApart
import app.albayt.core.common.LoggedProblems
import app.albayt.core.common.ProblemReport

/**
 * Where a problem met behind the pages waits until the app is next opened (tracking plan, "When a problem is
 * counted"): the codes of each different report, and the places whose unexpected error was already reported. Codes
 * and numbers only. It is asked only while counting is on, and emptied when the switch is turned off.
 */
interface WaitingProblems {
    /** The reports that wait, each as its codes. */
    fun all(): Set<String>

    /** Keeps one more report. False when it could not be kept: it is then dropped, never tried again. */
    fun add(code: String): Boolean

    /** The places already reported from behind the pages since the app was last opened. */
    fun places(): Set<String>

    /** Keeps one more place. False when it could not be kept. */
    fun addPlace(place: String): Boolean

    /** Nothing waits any more. */
    fun clear()
}

/** Keeps nothing: a problem from behind the pages is dropped. Used in tests, and where nothing is counted. */
object NoWaitingProblems : WaitingProblems {
    override fun all(): Set<String> = emptySet()
    override fun add(code: String): Boolean = false
    override fun places(): Set<String> = emptySet()
    override fun addPlace(place: String): Boolean = false
    override fun clear() = Unit
}

/**
 * What waits, kept [apart] from the person's database and outside the phone's backup: a full phone cannot write to
 * the database, and that is one of the problems to be said. A place that cannot be read holds nothing, and what
 * cannot be written is dropped.
 */
class KeptWaitingProblems(private val apart: KeptApart) : WaitingProblems {

    override fun all(): Set<String> = read(REPORTS)

    override fun add(code: String): Boolean = keep(REPORTS, code)

    override fun places(): Set<String> = read(PLACES)

    override fun addPlace(place: String): Boolean = keep(PLACES, place)

    override fun clear() {
        apart.put(REPORTS, null)
        apart.put(PLACES, null)
    }

    private fun read(key: String): Set<String> = try {
        apart.get(key).orEmpty().split(BETWEEN).filter { it.isNotEmpty() }.toSet()
    } catch (@Suppress("SwallowedException") unreadable: Exception) {
        // Nothing can be read, so nothing waits: a report is never made of what could not be kept.
        emptySet()
    }

    private fun keep(key: String, one: String): Boolean {
        val before = read(key)
        return when {
            one in before -> true
            before.size >= MOST -> false
            else -> apart.put(key, (before + one).joinToString(BETWEEN))
        }
    }

    private companion object {
        const val REPORTS = "problems"
        const val PLACES = "problem.places"
        const val BETWEEN = ";"

        /** More than every different report there can be; a file that grew past it is not added to. */
        const val MOST = 400
    }
}

/**
 * The one place a failure the code did not foresee is handed to (`Problems` in `core:common`), in the running app:
 * a line in the phone's log with the kind of error and nothing else, and, in a build that counts, the report without
 * words ([Analytics.unexpected]). [analytics] is asked for only when the first failure comes, so that the net can be
 * spread before anything of the app has been made.
 */
class ReportedProblems(
    private val log: ProblemReport = LoggedProblems(),
    private val analytics: () -> Analytics,
) : ProblemReport {
    override fun unexpected(cause: Throwable) {
        log.unexpected(cause)
        try {
            analytics().unexpected(cause)
        } catch (@Suppress("SwallowedException") unreported: Exception) {
            // The net must hold whatever happens under it: a report that cannot be made is not made.
        }
    }
}
