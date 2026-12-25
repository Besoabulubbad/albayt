package app.albayt.core.analytics

import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.causeOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The state of the «ساعدنا بتحسين البيت» switch (design v10, A9). It starts on (owner, 2026-12-23; ADR 0039):
 * [Unknown] is a person who never touched it, and counts as on. Only [Denied] stops collection.
 */
enum class AnalyticsConsent { Unknown, Granted, Denied }

/** Where events go: Firebase Analytics once it is set up (plan, stage 1b); nothing before. */
interface AnalyticsSink {
    /** False where this build counts nothing at all: then the app does not say that it counts. */
    val counts: Boolean get() = true

    fun log(name: String, params: Map<String, Any>)
    fun setUserProperty(name: String, value: String)
    fun setCollectionEnabled(enabled: Boolean)

    /** The person turned the switch off: drop what is waiting and ask for this phone's earlier data to be deleted. */
    fun forgetThisPhone()

    /**
     * A report that is not a crash (ADR 0048, as amended): an error the app caught and did not expect. Whoever
     * makes the report takes the error's words out first, at every depth (tracking plan, rule 12). Only
     * [Analytics.unexpected] calls it, under the switch and its own limits.
     */
    fun report(error: Throwable) = Unit
}

/** Sends nothing. Used until Firebase is set up, and in tests. */
object NoAnalyticsSink : AnalyticsSink {
    override val counts: Boolean get() = false
    override fun log(name: String, params: Map<String, Any>) = Unit
    override fun setUserProperty(name: String, value: String) = Unit
    override fun setCollectionEnabled(enabled: Boolean) = Unit
    override fun forgetThisPhone() = Unit
}

/**
 * Where [AnalyticsEvent.unlinked] events go (tracking plan, "Searches that find nothing"): a create-only record with no
 * user or install link, never Firebase Analytics. Nothing before it is set up.
 */
fun interface UnlinkedSink {
    fun record(name: String, params: Map<String, Any>)
}

/** Records nothing. Used until the backend is set up, and in tests. */
object NoUnlinkedSink : UnlinkedSink {
    override fun record(name: String, params: Map<String, Any>) = Unit
}

/** The user properties the plan allows, with coded values: no identity, no role, no place. */
sealed class UserProperty(val key: String, val value: String) {
    class Theme(mode: ThemeCode) : UserProperty(THEME, mode.code)
    class TextScale(scale: TextScaleCode) : UserProperty(TEXT_SCALE, scale.code)

    /**
     * The form of Quran text outside the page that the person has now (ADR 0050). The event of its change says when
     * it was changed; this says what it is, also for a person who never changed it.
     */
    class TextForm(form: TextFormCode) : UserProperty(TEXT_FORM, form.code)
    class SignedIn(signedIn: Boolean) : UserProperty(SIGNED_IN, yesNo(signedIn))

    /** Whether a part that can be closed is open on this phone (ADR 0040): its use is read among those who have it. */
    class Open(place: LockedPlace, open: Boolean) : UserProperty(OPEN + place.code, yesNo(open))

    companion object {
        private const val THEME = "theme"
        private const val TEXT_SCALE = "text_scale"
        private const val TEXT_FORM = "text_form"
        private const val SIGNED_IN = "signed_in"
        private const val OPEN = "open_"

        /** Every property's name, for the test that reads the plan. */
        val keys: List<String> =
            listOf(THEME, TEXT_SCALE, TEXT_FORM, SIGNED_IN) + LockedPlace.entries.map { OPEN + it.code }
    }
}

/**
 * The only way the app sends analytics (ADR 0008, ADR 0039). Collection is on until the person turns the switch off
 * ([AnalyticsConsent.Denied]); turning it off stops the SDK on the device and forgets this phone. Events are typed,
 * so only the tracking plan can be sent; unlinked ones go only to the [UnlinkedSink]. Nothing is sent for a person who
 * holds a role.
 *
 * Problems are said through [problem] and [unexpected], which hold them to the plan's limits ("When a problem is
 * counted"). [waiting] is where a problem met behind the pages waits, as its codes, until the app is next opened.
 * [switchReadApart] says that the switch was read as on from a place other than the person's database: only then
 * may a problem with that database itself be said.
 */
class Analytics(
    private val sink: AnalyticsSink,
    initialConsent: AnalyticsConsent = AnalyticsConsent.Unknown,
    private val waiting: WaitingProblems = NoWaitingProblems,
    private val switchReadApart: Boolean = false,
    /** The person held a role when the app last knew: nothing is counted from the first moment (rule 6). */
    heldRole: Boolean = false,
    private val unlinkedSink: UnlinkedSink = NoUnlinkedSink,
) {

    private val consentState = MutableStateFlow(initialConsent)
    private val holdsRole = MutableStateFlow(heldRole)

    /** The reports said in this run of the app: each different one is said once. Remembered here only. */
    private val said = MutableStateFlow(emptySet<ProblemCode>())

    /** The places in the code whose unexpected error was reported in this run. Remembered here only. */
    private val reported = MutableStateFlow(emptySet<String>())

    /** Whether this build counts anything: not a developer's build, nor one without a place to send to. */
    val counts: Boolean get() = sink.counts

    /** The switch's state, for «ما نحفظه عنك». */
    val consent: StateFlow<AnalyticsConsent> = consentState.asStateFlow()

    init {
        sink.setCollectionEnabled(collecting())
        // Nothing waits while nothing is counted: what an earlier run kept goes with a switch found off.
        if (!collecting) waiting.clear()
    }

    /** Records the switch being turned on or off. Turning it off also forgets what this phone sent before. */
    fun setConsent(consent: AnalyticsConsent) {
        val wasOn = consentState.value != AnalyticsConsent.Denied
        consentState.value = consent
        sink.setCollectionEnabled(collecting())
        if (!collecting) waiting.clear()
        if (wasOn && consent == AnalyticsConsent.Denied) sink.forgetThisPhone()
    }

    /**
     * A person who holds a role (an owner, a moderator, a reciter) is never counted, whatever the switch says: they
     * are few and known, so their events would point at a person (tracking plan, rule 6).
     */
    fun setHoldsRole(holds: Boolean) {
        holdsRole.value = holds
        sink.setCollectionEnabled(collecting())
        if (!collecting) waiting.clear()
    }

    fun log(event: AnalyticsEvent) {
        if (!collecting()) return
        // An unlinked event must never reach the analytics SDK, which ties every event to the app instance.
        if (event.unlinked) unlinkedSink.record(event.name, event.params) else sink.log(event.name, event.params)
    }

    fun setUserProperty(property: UserProperty) {
        if (collecting()) sink.setUserProperty(property.key, property.value)
    }

    /**
     * A piece of the app's work failed and the app did not put it right by itself (tracking plan, "When a problem
     * is counted"). Called when the person is shown a cause's line, wherever it is shown; and, for work nobody is in
     * front of, when the app gives up on it after its own tries. Never for what the app tried again and managed,
     * for a wait, or for work that was cancelled.
     *
     * - [kind] is the cause the person is told, [part] whose work failed. [status] goes only with [Cause.Service],
     *   and only when the service answered.
     * - **Once for each different report in a run of the app.** The same [kind], [part] and [status] again send
     *   nothing. There is no other limit.
     * - Work that fails while the app is not [inFront] sends nothing at the moment. Its codes wait on the phone, one
     *   of each different report at most, and are said by [opened]. A report that cannot be kept is dropped.
     * - A problem with the person's own database ([Cause.Kept]) is said only when the switch was read as on from a
     *   place other than that database.
     * - Nothing is sent, and nothing kept to be sent, while the switch is off or for a person who holds a role.
     */
    fun problem(kind: Cause, part: ProblemPart, status: ProblemStatus? = null, inFront: Boolean = true) {
        if (!collecting) return
        if (kind == Cause.Kept && !switchReadApart) return
        val code = ProblemCode(kind, part, status.takeIf { kind == Cause.Service })
        when {
            !inFront -> waiting.add(code.kept)
            firstTime(said, code) -> AnalyticsEvent.Problem(code.kind, code.part, code.status).let { event ->
                sink.log(event.name, event.params)
            }
        }
    }

    /** [problem] for a failure the code typed: its cause, and how the service answered when it was the service. */
    fun problem(error: AppError, part: ProblemPart, inFront: Boolean = true) {
        val status = (error as? AppError.Remote)?.let { ProblemStatus.of(it.code) }
        problem(causeOf(error), part, status, inFront)
    }

    /**
     * An error the app caught and did not expect: a report without words goes to the place crash reports go (ADR
     * 0048, as amended; tracking plan, rule 12). It is the kind of error and its place in the code, and the sink
     * that makes it takes every word out.
     *
     * - One for each different place in a run, and [REPORTS_IN_A_RUN] in a run at most. A place is the error's kind
     *   and the first line of code it names.
     * - From work that is not [inFront] (a worker's run is a run of its own, and may come every quarter of an hour):
     *   one for each different place until the app is next opened ([opened]). The places wait as numbers that say
     *   nothing; one that cannot be kept is not reported.
     * - Never for work that was cancelled, and nothing while the switch is off or for a person who holds a role.
     */
    fun unexpected(error: Throwable, inFront: Boolean = true) {
        if (!collecting || error is CancellationException) return
        val place = placeOf(error)
        if (place in reported.value || reported.value.size >= REPORTS_IN_A_RUN) return
        if (!inFront && (place in waiting.places() || !waiting.addPlace(place))) return
        if (firstTime(reported, place)) sink.report(error)
    }

    /**
     * The app was opened, with a person in front of it: what waited from behind the pages is said now, once, and no
     * longer waits. So a report's time says nothing of the person's day, and a job that failed every quarter of an
     * hour is said once. What waits and is not one of the plan's codes is dropped unsaid.
     */
    fun opened() {
        val kept = waiting.all()
        waiting.clear()
        kept.mapNotNull(ProblemCode::read).forEach { problem(it.kind, it.part, it.status) }
    }

    /**
     * Whether anything is being counted now: the build counts, the switch is on, and the person holds no role. What
     * is only kept in order to count something later (an asked download, to say how it ended) is kept only while
     * this is true.
     */
    val collecting: Boolean get() = sink.counts && collecting()

    private fun collecting() = consentState.value != AnalyticsConsent.Denied && !holdsRole.value

    /** Adds [one] to [seen] and answers whether it was new, whichever thread asks. */
    private fun <T> firstTime(seen: MutableStateFlow<Set<T>>, one: T): Boolean {
        while (true) {
            val before = seen.value
            if (one in before) return false
            if (seen.compareAndSet(before, before + one)) return true
        }
    }

    companion object {
        /**
         * The most reports of unexpected errors in one run of the app. Crashlytics keeps only the last eight caught
         * errors of a run and sends them at the next start, so more would push out the first.
         */
        const val REPORTS_IN_A_RUN = 5
    }
}

/** One different report: the three codes together. [kept] is how it waits on the phone, and [read] reads it back. */
internal data class ProblemCode(val kind: Cause, val part: ProblemPart, val status: ProblemStatus?) {
    val kept: String get() = listOfNotNull(kind.code, part.code, status?.code).joinToString(BETWEEN)

    companion object {
        private const val BETWEEN = "/"
        private const val WITH_STATUS = 3

        /** The report [kept] stands for, or null when it is not codes of the plan, whole and in their places. */
        fun read(kept: String): ProblemCode? {
            val codes = kept.split(BETWEEN)
            val kind = Cause.entries.firstOrNull { it.code == codes.getOrNull(0) }
            val part = ProblemPart.entries.firstOrNull { it.code == codes.getOrNull(1) }
            val status = ProblemStatus.entries.firstOrNull { it.code == codes.getOrNull(2) }
            val whole = codes.size == 2 || (codes.size == WITH_STATUS && status != null && kind == Cause.Service)
            return if (kind != null && part != null && whole) ProblemCode(kind, part, status) else null
        }
    }
}

/**
 * The place in the code an error names, as a number that says nothing of it: its kind and the first line of code in
 * its trace, never its words.
 */
internal fun placeOf(error: Throwable): String {
    val kind = error::class.qualifiedName ?: error::class.simpleName.orEmpty()
    return (kind + AT + firstFrame(error).orEmpty()).hashCode().toString()
}

private const val AT = "@"

/** The first line of code in [error]'s trace, as the platform names it; null when it has none. */
internal expect fun firstFrame(error: Throwable): String?
