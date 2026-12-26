package app.albayt.core.realtime

import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module
import kotlin.time.Duration.Companion.milliseconds

/**
 * Koin module: the seam, bound to nothing. This is what every build has unless it says otherwise, so a published
 * build has no session, no schedule and no live (docs/specs/realtime.md, "What is bound").
 *
 * A screen asks for the area it needs ([Session], [Schedule], ...), never for [Realtime] and never for what is
 * behind it.
 */
val realtimeModule: Module = module {
    single<Realtime> { NoService }
    areas()
}

/**
 * A real service in place of [NoService]: [service] is everything of the seam as a build that has one answers it.
 * It is given after [realtimeModule], whose binding it takes the place of, from the module that owns the service's
 * library (docs/specs/realtime.md, "What is bound").
 */
fun serviceModule(service: Scope.() -> Realtime): Module = module {
    single<Realtime> { service() }
    areas()
}

/**
 * The stand-in in place of the service, for a test and for a developer's build, and for nothing that is handed
 * out: [phone] is this phone in [house]. It is given after [realtimeModule], whose binding it takes the place of.
 */
fun standInModule(house: StandInHouse = StandInHouse(), phone: String = "this-phone"): Module = module {
    single { house }
    single<Realtime> { house.phone(phone) }
    areas()
}

/**
 * The stand-in as a developer's build binds it (docs/specs/realtime.md, "The stand-in in a developer's build"), so
 * that the screens of an account can be walked on a phone before any service exists. It is called from the debug
 * build's own source and from nowhere else: no build that is handed out holds a line that calls it.
 *
 * - Google signs in a person who has no account yet: a first sign-in, which asks for a name (A4b).
 * - Apple signs in one of the house's people, who has a name, a picture and a role: the one [asked] for by their
 *   name in the cast ("fatima" for an owner, "sara" for a member with no role), or the moderator.
 * - Every request waits a moment, so that what a screen shows while it is asked can be seen.
 * - Nothing is kept: the house is in memory, and ends with the app's process.
 */
fun developerStandInModule(asked: String): Module {
    val house = StandInHouse()
    house.slow = DEVELOPER_SLOW
    val one = Cast.everyone.firstOrNull { it.id.value == asked } ?: Cast.moderator
    house.phone(DEVELOPER_PHONE)
        .holds(Cast.newcomer, SignInProvider.Google)
        .holds(one.identity, SignInProvider.Apple)
    return standInModule(house, DEVELOPER_PHONE)
}

private const val DEVELOPER_PHONE = "this-phone"
private val DEVELOPER_SLOW = 600.milliseconds

private fun Module.areas() {
    single<Session> { get<Realtime>().session }
    single<OwnAccount> { get<Realtime>().account }
    single<House> { get<Realtime>().house }
    single<Schedule> { get<Realtime>().schedule }
    single<RecitingRequests> { get<Realtime>().requests }
    single<Lives> { get<Realtime>().lives }
    single<VoiceDoor> { get<Realtime>().voice }
}
