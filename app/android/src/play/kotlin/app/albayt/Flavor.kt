package app.albayt

import android.app.Application
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * The store's build (ADR 0010): the store updates it, so it has no updater of its own. It has no sign-in either, while
 * the sign-in is being tried: the way in is for people who chose «النسخ المبكرة», a switch this build does not have,
 * so nothing of the sign-in's libraries is in it (ADR 0056).
 */
internal object Flavor {
    @Suppress("UnusedParameter") // the same shape as the build that updates itself
    fun modules(context: Application): List<Module> = emptyList()

    @Suppress("UnusedParameter")
    fun started(context: Application, koin: Koin) = Unit
}
