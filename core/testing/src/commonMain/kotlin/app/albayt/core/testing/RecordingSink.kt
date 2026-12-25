package app.albayt.core.testing

import app.albayt.core.analytics.AnalyticsSink

/** Keeps what the app would have sent, so a test can read it. [counts] false is a build that counts nothing. */
class RecordingSink(override val counts: Boolean = true) : AnalyticsSink {

    /** Each event as its name and parameters: `locked_tap{place=diyaa}`. */
    val events = mutableListOf<String>()
    val properties = mutableMapOf<String, String>()
    var enabled: Boolean? = null
        private set
    var forgotten = 0
        private set

    /** The errors handed over to be reported without their words, as the app handed them. */
    val reports = mutableListOf<Throwable>()

    override fun log(name: String, params: Map<String, Any>) {
        events += "$name$params"
    }

    override fun setUserProperty(name: String, value: String) {
        properties[name] = value
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun forgetThisPhone() {
        forgotten++
    }

    override fun report(error: Throwable) {
        reports += error
    }
}
