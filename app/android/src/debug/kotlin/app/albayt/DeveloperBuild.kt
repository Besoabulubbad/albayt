package app.albayt

import android.content.Context
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import org.koin.core.module.Module
import kotlin.time.Duration.Companion.milliseconds

/**
 * What only a developer's build may hold. This file is the debug build's; the builds that are handed out or measured
 * have the other one (`src/published`), which holds nothing.
 *
 * **The stand-in for the service** (docs/specs/realtime.md, "What is bound"): a house of people kept in memory, in
 * place of a service that does not exist yet, so that the screens of an account can be walked on a phone. It is off
 * unless the build is given `-Palbayt.standIn=true`, and no release build can be given it: the setting is read only
 * here.
 *
 * - «تابع بحساب Google» signs in a person who has no account yet: a first sign-in, which asks for a name (A4b).
 * - «تابع بحساب Apple» signs in one of the house's people, who has a name, a picture and a role: the moderator,
 *   or the person the setting names by their name in the stand-in's cast (`-Palbayt.standIn=fatima` for an owner,
 *   `sara` for a member with no role).
 * - Every request waits a moment, so that what a screen shows while it is asked can be seen.
 * - Nothing is kept: closing the app's process empties the house, and the phone is signed out again.
 */
internal object DeveloperBuild {
    fun modules(context: Context): List<Module> {
        val asked = context.getString(R.string.stand_in)
        if (asked.isBlank()) return emptyList()
        val house = StandInHouse()
        house.slow = SLOW
        val one = Cast.everyone.firstOrNull { it.identity.key == "id:$asked" } ?: Cast.moderator
        house.phone(PHONE).holds(Cast.newcomer, SignInProvider.Google).holds(one.identity, SignInProvider.Apple)
        return listOf(standInModule(house, PHONE))
    }

    private const val PHONE = "this-phone"
    private val SLOW = 600.milliseconds
}
