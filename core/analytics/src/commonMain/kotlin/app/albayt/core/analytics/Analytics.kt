package app.albayt.core.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The state of the «ساعدنا بتحسين البيت» switch (design v10, A9; ADR 0039). Unknown counts as off. */
enum class AnalyticsConsent { Unknown, Granted, Denied }

/** Where events go: Firebase Analytics once it is set up (plan, stage 1b); nothing before. */
interface AnalyticsSink {
    fun log(name: String, params: Map<String, Any>)
    fun setUserProperty(name: String, value: String)
    fun setCollectionEnabled(enabled: Boolean)
}

/** Sends nothing. Used until Firebase is set up, and in tests. */
object NoAnalyticsSink : AnalyticsSink {
    override fun log(name: String, params: Map<String, Any>) = Unit
    override fun setUserProperty(name: String, value: String) = Unit
    override fun setCollectionEnabled(enabled: Boolean) = Unit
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

/** The user properties the plan allows: no identity, never which staff role, never a place. */
enum class UserProperty(val key: String) {
    Theme("theme"),
    TextScale("text_scale"),
    SignedIn("signed_in"),
    Staff("staff"),
}

/**
 * The only way the app sends analytics (ADR 0008, ADR 0039). Nothing leaves until the switch is on
 * ([AnalyticsConsent.Granted]); turning it off also asks the SDK to stop collecting on the device. Events are typed,
 * so only the tracking plan can be sent; unlinked ones go only to the [UnlinkedSink].
 */
class Analytics(
    private val sink: AnalyticsSink,
    initialConsent: AnalyticsConsent = AnalyticsConsent.Unknown,
    private val unlinkedSink: UnlinkedSink = NoUnlinkedSink,
) {

    private val consentState = MutableStateFlow(initialConsent)

    /** The switch's state, for «ما نحفظه عنك». */
    val consent: StateFlow<AnalyticsConsent> = consentState.asStateFlow()

    init {
        sink.setCollectionEnabled(initialConsent == AnalyticsConsent.Granted)
    }

    /** Records the switch being turned on or off. */
    fun setConsent(consent: AnalyticsConsent) {
        consentState.value = consent
        sink.setCollectionEnabled(consent == AnalyticsConsent.Granted)
    }

    fun log(event: AnalyticsEvent) {
        if (consentState.value != AnalyticsConsent.Granted) return
        // An unlinked event must never reach the analytics SDK, which ties every event to the app instance.
        if (event.unlinked) unlinkedSink.record(event.name, event.params) else sink.log(event.name, event.params)
    }

    fun setUserProperty(property: UserProperty, value: String) {
        if (consentState.value == AnalyticsConsent.Granted) sink.setUserProperty(property.key, value)
    }
}
