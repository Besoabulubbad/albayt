package app.albayt

import android.app.Application
import app.albayt.core.accounts.emulatorAccountsModule
import org.koin.core.module.Module

/**
 * A developer's build of the handed-out app over the real functions of the Firebase emulator suite on this Mac
 * (docs/specs/realtime.md, "The real functions in a developer's build"): given `-Palbayt.emulators=<a made-up person's
 * name>` with a plain address of a voice server on the same Mac. It takes the place of the project's own service, so
 * such a build reaches nothing of Google's for an account or a live. Off, like the stand-in, unless it is asked for.
 */
internal object DeveloperService {
    fun modules(context: Application): List<Module> {
        val person = context.getString(R.string.emulators_person)
        val mac = context.getString(R.string.emulators_mac)
        if (person.isBlank() || mac.isBlank()) return emptyList()
        return listOf(emulatorAccountsModule(context, mac, person))
    }
}
