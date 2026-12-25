package app.albayt.core.live

import app.albayt.core.live.Role.Member
import app.albayt.core.live.Role.Moderator
import app.albayt.core.live.Role.Owner
import app.albayt.core.live.Role.Reciter
import app.albayt.core.live.Role.SeniorModerator
import app.albayt.core.live.Role.TopOwner
import app.albayt.core.live.Role.Visitor
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Who may give and take which role (ADR 0040's table and its list of refusals, with the five levels of ADR 0041),
 * for every giver, every person and every role, written here apart from the rule.
 */
class RolesTest {

    private val someone = PersonId("someone")
    private val other = PersonId("other")

    /** What the documents answer when a [by] asks that another person, who holds [of], hold [to]. Null: given. */
    private fun expected(by: Role, of: Role, to: Role): RoleRefusal? = when (by) {
        // "A moderator, a reciter, a member, a visitor: nothing."
        Visitor, Member, Reciter, Moderator -> RoleRefusal.GivesNothing
        SeniorModerator, Owner, TopOwner -> when {
            of == Visitor -> RoleRefusal.NeedsAccount
            to == Visitor -> RoleRefusal.NotARole
            else -> expectedOfOneWhoGives(by, of, to)
        }
    }

    private fun expectedOfOneWhoGives(by: Role, of: Role, to: Role): RoleRefusal? = when {
        // "Nobody can remove the top owner."
        of == TopOwner -> RoleRefusal.TopOwnerStays
        // "Who can make an owner: the server only, never the app."
        to == Owner || to == TopOwner -> RoleRefusal.OnlyTheServer
        // "Removing an owner is in the app, and only the top owner can do it. The removed owner becomes a member."
        of == Owner && by != TopOwner -> RoleRefusal.OnlyTheTopOwner
        of == Owner && to != Member -> RoleRefusal.AnOwnerBecomesAMember
        of == Owner -> null
        // "The right to choose people is given by an owner only, never by a moderator who holds it."
        by == SeniorModerator && SeniorModerator in setOf(of, to) -> RoleRefusal.OnlyAnOwner
        of == to -> RoleRefusal.AlreadySo
        else -> null
    }

    @Test
    fun `every giver every person and every role is answered as the documents say`() {
        val all = Role.entries.flatMap { by -> Role.entries.flatMap { of -> Role.entries.map { Triple(by, of, it) } } }
        assertEquals(Role.entries.size * Role.entries.size * Role.entries.size, all.size)
        for ((by, of, to) in all) {
            val outcome = changeRole(Holder(someone, by), Holder(other, of), to, START)
            assertEquals(expected(by, of, to), (outcome as? RoleOutcome.Refused)?.why, "$by asks that a $of be $to")
            // The record's line: who, to whom, what, when. Losing a role is quiet; a role given is not.
            val given = outcome as? RoleOutcome.Given ?: continue
            assertEquals(RoleChange(someone, other, of, to, START), given.change)
            assertEquals(to == Member, given.quiet)
        }
    }

    @Test
    fun `nobody changes their own role`() {
        for (by in Role.entries) for (to in Role.entries) {
            val outcome = changeRole(Holder(someone, by), Holder(someone, by), to, START)
            assertEquals(RoleOutcome.Refused(RoleRefusal.NotYourOwn), outcome, "$by to $to")
        }
    }

    @Test
    fun `what each giver can give is the table of the decision`() {
        fun gives(by: Role) = Role.entries.filter { to ->
            changeRole(Holder(someone, by), Holder(other, Member), to, START) is RoleOutcome.Given
        }.toSet()
        assertEquals(setOf(Reciter, Moderator, SeniorModerator), gives(Owner))
        assertEquals(setOf(Reciter, Moderator, SeniorModerator), gives(TopOwner))
        assertEquals(setOf(Reciter, Moderator), gives(SeniorModerator))
        for (by in listOf(Visitor, Member, Reciter, Moderator)) assertTrue(gives(by).isEmpty(), "$by")
    }

    @Test
    fun `no sequence of requests gives a role that was not granted from above`() {
        val random = Random(SEED)
        repeat(SEQUENCES) {
            val start = Role.entries.filter { it != Visitor }.flatMap { role -> List(2) { role } }
                .mapIndexed { index, role -> PersonId("p$index") to role }.toMap() - PersonId("p11")
            val house = start.toMutableMap()
            repeat(LENGTH) {
                val by = house.keys.random(random)
                val of = house.keys.random(random)
                val to = Role.entries.random(random)
                val before = house.toMap()
                val outcome = changeRole(Holder(by, before.getValue(by)), Holder(of, before.getValue(of)), to, START)
                if (outcome is RoleOutcome.Given) {
                    house[of] = outcome.change.to
                    assertTrue(by != of, "$by changed their own role")
                    assertTrue(before.getValue(by).givesTheRecitersRole, "a ${before.getValue(by)} gave a role")
                    // Only an owner makes or unmakes a «مشرف أول»; only the top owner removes an owner.
                    if (SeniorModerator in setOf(before.getValue(of), to)) assertTrue(before.getValue(by).isOwner)
                    if (before.getValue(of) == Owner) assertEquals(TopOwner, before.getValue(by))
                }
                // The app never makes an owner, and the top owner is who he was.
                assertTrue(house.filterValues { it.isOwner }.keys.all { start.getValue(it).isOwner })
                assertEquals(start.filterValues { it == TopOwner }, house.filterValues { it == TopOwner })
            }
        }
    }

    @Test
    fun `the list of everyone is the owners' and an email is seen by them alone`() {
        assertEquals(setOf(Owner, TopOwner), Role.entries.filter { it.browsesAccounts }.toSet())
        assertEquals(setOf(Owner, TopOwner), Role.entries.filter { it.seesEmails }.toSet())
        // A «مشرف أول» has no list: he finds one person at a time, and sees the full name.
        assertEquals(setOf(SeniorModerator, Owner, TopOwner), Role.entries.filter { it.findsAPerson }.toSet())
        assertEquals(setOf(SeniorModerator, Owner, TopOwner), Role.entries.filter { it.seesFullNames }.toSet())
        assertEquals(setOf(Moderator, SeniorModerator, Owner, TopOwner), Role.entries.filter { it.moderates }.toSet())
    }

    private companion object {
        const val SEED = 54
        const val SEQUENCES = 200
        const val LENGTH = 300
    }
}
