package app.albayt

import android.app.Application
import org.koin.core.module.Module

/** The store's build holds nothing of an account's libraries, in a developer's build either (`src/directDebug`). */
internal object DeveloperService {
    @Suppress("UnusedParameter") // the same shape as the other flavour's
    fun modules(context: Application): List<Module> = emptyList()
}
