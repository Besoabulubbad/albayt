package app.albayt.core.firebase

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.installations.FirebaseInstallations

/**
 * Firebase Analytics and Crashlytics as the app uses them (ADR 0048). Both are off in the manifest and turned on
 * here, so nothing is collected before the app's own switch has been read. Everything that serves advertising is
 * refused for good: this app shows no advertising and shares nothing with any.
 */
internal class FirebaseCounting(
    private val analytics: FirebaseAnalytics,
    private val crashes: FirebaseCrashlytics,
    private val installations: FirebaseInstallations,
) : Counting {

    init {
        analytics.setConsent(
            mapOf(
                ConsentType.AD_STORAGE to ConsentStatus.DENIED,
                ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
                ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
            ),
        )
    }

    override fun log(name: String, params: Map<String, Any>) {
        val bundle = Bundle()
        params.forEach { (key, value) ->
            when (value) {
                is Long -> bundle.putLong(key, value)
                is Int -> bundle.putLong(key, value.toLong())
                is Double -> bundle.putDouble(key, value)
                else -> bundle.putString(key, value.toString())
            }
        }
        analytics.logEvent(name, bundle)
    }

    override fun setProperty(name: String, value: String) = analytics.setUserProperty(name, value)

    override val crashReportsOn: Boolean get() = crashes.isCrashlyticsCollectionEnabled

    override fun setEnabled(enabled: Boolean) {
        analytics.setAnalyticsCollectionEnabled(enabled)
        crashes.setCrashlyticsCollectionEnabled(enabled)
    }

    override fun dropCrashReports() = crashes.deleteUnsentReports()

    /**
     * Besides the counts, the install's own Firebase number is deleted: Firebase then removes what its services
     * hold under it, crash reports among them, and gives the install a new number.
     */
    override fun forget(taken: (install: String?) -> Unit, later: () -> Unit) {
        crashes.deleteUnsentReports()
        installations.delete()
        analytics.appInstanceId.addOnCompleteListener { asked ->
            if (asked.isSuccessful) {
                analytics.resetAnalyticsData()
                taken(asked.result)
            } else {
                // The number is kept, so that it can still be taken and its counts asked to be deleted.
                later()
            }
        }
    }

    /**
     * The one call in the app that hands Crashlytics an error that is not a crash. Its type is the guard: only an
     * error whose words were taken out can be passed. No key, no log line and no user id is ever set.
     */
    override fun record(error: Wordless) = crashes.recordException(error)
}

/** The installs still to be forgotten, in a small file of the app's own. Each is a random number and nothing else. */
internal class KeptInstalls(context: Context) : WaitingInstalls {

    private val file = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override var owed: Boolean
        get() = file.getBoolean(OWED, false)
        set(value) = if (value) file.edit().putBoolean(OWED, true).apply() else file.edit().remove(OWED).apply()

    override fun all(): Set<String> = file.getStringSet(KEY, emptySet()).orEmpty().toSet()

    override fun add(install: String) {
        file.edit().putStringSet(KEY, all() + install).apply()
        // Said without the number, so a trial can see that the forgetting was asked for.
        Log.i(TAG, "usage: an install waits to be forgotten")
    }

    override fun remove(install: String) {
        Log.i(TAG, "usage: an install was forgotten")
        val left = all() - install
        if (left.isEmpty()) file.edit().remove(KEY).apply() else file.edit().putStringSet(KEY, left).apply()
    }

    private companion object {
        const val FILE = "usage"
        const val KEY = "forget"
        const val OWED = "owed"
        const val TAG = "albayt"
    }
}
