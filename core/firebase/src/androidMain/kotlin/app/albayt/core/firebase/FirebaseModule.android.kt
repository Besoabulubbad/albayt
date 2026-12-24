package app.albayt.core.firebase

import android.content.Context
import android.content.pm.ApplicationInfo
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.NoAnalyticsSink
import app.albayt.core.common.DispatcherProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.installations.FirebaseInstallations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Firebase on Android (ADR 0048). Two builds count nothing and report no crash: one that was not given the app's
 * Firebase settings (Firebase then never starts), and a developer's build. In both, Firebase's own collection stays
 * off as the manifest leaves it.
 */
actual val firebaseModule: Module = module {
    single<AnalyticsSink> {
        val context = androidContext()
        if (!context.countsUsage()) {
            NoAnalyticsSink
        } else {
            FirebaseSink(
                counting = FirebaseCounting(
                    FirebaseAnalytics.getInstance(context),
                    FirebaseCrashlytics.getInstance(),
                    FirebaseInstallations.getInstance(),
                ),
                waiting = KeptInstalls(context),
                forget = InstallForgetter(get())::invoke,
                scope = CoroutineScope(SupervisorJob() + get<DispatcherProvider>().io),
            )
        }
    }
}

/** Whether this build counts anything: it was given the app's Firebase settings and is not a developer's build. */
internal fun Context.countsUsage(): Boolean =
    FirebaseApp.getApps(this).isNotEmpty() && applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0
