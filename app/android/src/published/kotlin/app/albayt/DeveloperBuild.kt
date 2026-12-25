package app.albayt

import android.content.Context
import org.koin.core.module.Module

/**
 * What only a developer's build may hold: here, nothing. This file is the one of every build that is handed out or
 * measured (`release`, `benchmark`); the debug build has the other one (`src/debug`), which can bind the stand-in
 * for the service. So no published build holds a line that names the stand-in (docs/specs/realtime.md, "What is
 * bound").
 */
internal object DeveloperBuild {
    @Suppress("UnusedParameter") // the same shape as the developer's build
    fun modules(context: Context): List<Module> = emptyList()
}
