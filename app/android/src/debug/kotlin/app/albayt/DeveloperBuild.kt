package app.albayt

import android.app.Application
import app.albayt.core.realtime.developerStandInModule
import org.koin.core.module.Module

/**
 * What only a developer's build may hold. This file is the debug build's; the builds that are handed out or measured
 * have the other one (`src/published`), which holds nothing.
 *
 * **The stand-in for the service** (docs/specs/realtime.md, "The stand-in in a developer's build"): a house of
 * people kept in memory, in place of a service that does not exist yet, so that the screens of an account can be
 * walked on a phone. Its time passes by itself, and its one scripted live plays from its announcement to its end
 * in the app's first five minutes, so that ذِكر's live part can be seen in each state. It is off unless the build
 * is given `-Palbayt.standIn=true`, or the name of one of the house's people for «تابع بحساب Apple» to sign in. No
 * release build can be given it: the setting is read only here, and only the debug build has it.
 *
 * **The real functions** instead, in the Firebase emulator suite of this Mac, when it is given `-Palbayt.emulators`
 * ([DeveloperService], which only the handed-out app's developer build has something in).
 *
 * **Its live is heard** when the build was also given a voice server on the house's Wi-Fi (`-Palbayt.voiceServer`):
 * the pass then comes from the program beside that server ([developerDoorModule]).
 */
internal object DeveloperBuild {
    fun modules(context: Application): List<Module> {
        val service = DeveloperService.modules(context)
        if (service.isNotEmpty()) return service
        val asked = context.getString(R.string.stand_in)
        // The house's first moment is the phone's own: a live's day and hour then read as they would for real.
        val now = System.currentTimeMillis()
        if (asked.isBlank()) return emptyList()
        val passes = context.getString(R.string.stand_in_passes)
        return listOfNotNull(developerStandInModule(asked, now), passes.ifBlank { null }?.let(::developerDoorModule))
    }
}
