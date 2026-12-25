package app.albayt.core.realtime

import app.albayt.core.realtime.standin.StandInHouse
import org.koin.core.module.Module
import org.koin.dsl.module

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
 * The stand-in in place of the service, for a test and for a developer's build, and for nothing that is handed
 * out: [phone] is this phone in [house]. It is given after [realtimeModule], whose binding it takes the place of.
 */
fun standInModule(house: StandInHouse = StandInHouse(), phone: String = "this-phone"): Module = module {
    single { house }
    single<Realtime> { house.phone(phone) }
    areas()
}

private fun Module.areas() {
    single<Session> { get<Realtime>().session }
    single<OwnAccount> { get<Realtime>().account }
    single<House> { get<Realtime>().house }
    single<Schedule> { get<Realtime>().schedule }
    single<RecitingRequests> { get<Realtime>().requests }
    single<Lives> { get<Realtime>().lives }
    single<VoiceDoor> { get<Realtime>().voice }
}
