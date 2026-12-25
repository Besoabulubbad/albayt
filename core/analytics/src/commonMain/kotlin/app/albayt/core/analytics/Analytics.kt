package app.albayt.core.analytics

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
 */
class Analytics(
    private val sink: AnalyticsSink,
    initialConsent: AnalyticsConsent = AnalyticsConsent.Unknown,
    private val unlinkedSink: UnlinkedSink = NoUnlinkedSink,
) {

    private val consentState = MutableStateFlow(initialConsent)
    private val holdsRole = MutableStateFlow(false)

    /** Whether this build counts anything: not a developer's build, nor one without a place to send to. */
    val counts: Boolean get() = sink.counts

    /** The switch's state, for «ما نحفظه عنك». */
    val consent: StateFlow<AnalyticsConsent> = consentState.asStateFlow()

    init {
        sink.setCollectionEnabled(collecting())
    }

    /** Records the switch being turned on or off. Turning it off also forgets what this phone sent before. */
    fun setConsent(consent: AnalyticsConsent) {
        val wasOn = consentState.value != AnalyticsConsent.Denied
        consentState.value = consent
        sink.setCollectionEnabled(collecting())
        if (wasOn && consent == AnalyticsConsent.Denied) sink.forgetThisPhone()
    }

    /**
     * A person who holds a role (an owner, a moderator, a reciter) is never counted, whatever the switch says: they
     * are few and known, so their events would point at a person (tracking plan, rule 6).
     */
    fun setHoldsRole(holds: Boolean) {
        holdsRole.value = holds
        sink.setCollectionEnabled(collecting())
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
     * Whether anything is being counted now: the build counts, the switch is on, and the person holds no role. What
     * is only kept in order to count something later (an asked download, to say how it ended) is kept only while
     * this is true.
     */
    val collecting: Boolean get() = sink.counts && collecting()

    private fun collecting() = consentState.value != AnalyticsConsent.Denied && !holdsRole.value
}
