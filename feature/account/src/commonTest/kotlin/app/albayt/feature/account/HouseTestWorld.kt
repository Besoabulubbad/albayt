package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.TimeZone
import kotlin.test.assertNotNull
import kotlin.time.Instant

// What the tests of «إدارة البيت» share: the stand-in's house seen from several phones, a clock that keeps the
// service's time, and a few services that are wrong on purpose, to hold the pages to what they must do then.

/** The phone's clock, set to the service's: the stand-in's house begins on 1 January 2027 at six in the evening. */
internal class HouseClock(private val house: StandInHouse) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
}

/** A phone of [house] with [member] signed in on it. */
internal suspend fun StandInHouse.phoneOf(member: CastMember, name: String = member.id.value): StandInPhone =
    phone(name).also { it.signInAs(member) }

/** The number of [member]'s account, as the service drew it. */
internal fun StandInHouse.numberOf(member: CastMember): String =
    assertNotNull(accountOf(member), "${member.id.value} has an account").number.digits

/**
 * A phone that still believes what [believed] says its person's role holds, and is answered as [answered] is: a
 * role taken that the phone has not heard of yet. The service's answer is the one that counts.
 */
internal class Believing(believed: House, private val answered: House) : House by answered {
    override val state: StateFlow<HouseState> = believed.state
}

/** [house], with a list of what was asked of it, in order. */
internal class Asked(private val house: House) : House by house {
    val asks = ArrayList<String>()

    override suspend fun everyone(): Answer<List<PersonRow>, HouseRefusal> {
        asks += "everyone"
        return house.everyone()
    }

    override suspend fun find(words: String): Answer<List<PersonRow>, HouseRefusal> {
        asks += "find:$words"
        return house.find(words)
    }

    override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> {
        asks += "role:${of.value}:$to"
        return house.setRole(of, to)
    }
}

/** A service that refuses every change of a role with [why], whatever the rules would say. */
internal class Refusing(house: House, private val why: RoleRefusal) : House by house {
    override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> = Answer.Refused(why)
}

/** A service at fault: it sends a sign-in email with every person, to anyone who asks. No page may show it. */
internal class Leaking(private val house: House) : House by house {
    override suspend fun find(words: String): Answer<List<PersonRow>, HouseRefusal> =
        when (val answer = house.find(words)) {
            is Answer.Done -> Answer.Done(answer.value.map { it.copy(email = "${it.face.id.value}@example.org") })
            else -> answer
        }
}
