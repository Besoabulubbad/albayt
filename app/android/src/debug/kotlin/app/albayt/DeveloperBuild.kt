package app.albayt

import android.content.Context
import app.albayt.core.realtime.developerStandInModule
import org.koin.core.module.Module

/**
 * What only a developer's build may hold. This file is the debug build's; the builds that are handed out or measured
 * have the other one (`src/published`), which holds nothing.
 *
 * **The stand-in for the service** (docs/specs/realtime.md, "The stand-in in a developer's build"): a house of
 * people kept in memory, in place of a service that does not exist yet, so that the screens of an account can be
 * walked on a phone. It is off unless the build is given `-Palbayt.standIn=true`, or the name of one of the house's
 * people for «تابع بحساب Apple» to sign in. No release build can be given it: the setting is read only here, and
 * only the debug build has it.
 */
internal object DeveloperBuild {
    fun modules(context: Context): List<Module> {
        val asked = context.getString(R.string.stand_in)
        return if (asked.isBlank()) emptyList() else listOf(developerStandInModule(asked))
    }
}
