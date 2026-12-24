package app.albayt.core.firebase

import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.NoAnalyticsSink
import org.koin.core.module.Module
import org.koin.dsl.module

/** Nothing is counted on the iPhone until Firebase is added to its app (STATUS, owed). */
actual val firebaseModule: Module = module {
    single<AnalyticsSink> { NoAnalyticsSink }
}
