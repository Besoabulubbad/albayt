package app.albayt

import android.content.Context
import org.koin.core.Koin
import org.koin.core.module.Module

/** The store's build (ADR 0010): the store updates it, so it has no updater of its own. */
internal object Flavor {
    @Suppress("UnusedParameter") // the same shape as the build that updates itself
    fun modules(context: Context): List<Module> = emptyList()

    @Suppress("UnusedParameter")
    fun started(context: Context, koin: Koin) = Unit
}
