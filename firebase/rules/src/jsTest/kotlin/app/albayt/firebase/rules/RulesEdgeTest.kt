package app.albayt.firebase.rules

import app.albayt.core.live.Holder
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleOutcome
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.albayt.core.live.changeRole as ruleOfRoles

/** The edge says what the rules say, for every pair of roles and every role asked for, and nothing of its own. */
class RulesEdgeTest {

    @Test
    fun `a change of role is said as the rules decide it for every asker person and role`() {
        val asked = Role.entries.flatMap { by ->
            Role.entries.flatMap { of -> Role.entries.flatMap { to -> listOf("a", "b").map { Asked(by, of, to, it) } } }
        }
        assertEquals(Role.entries.size * Role.entries.size * Role.entries.size * 2, asked.size)
        asked.forEach { it.isSaidAsTheRuleDecides() }
    }

    private data class Asked(val by: Role, val of: Role, val to: Role, val ofId: String)

    private fun Asked.isSaidAsTheRuleDecides() {
        val said = read(changeRole("a", by.name, ofId, of.name, to.name, AT))
        when (val rule = ruleOfRoles(Holder(PersonId("a"), by), Holder(PersonId(ofId), of), to, Moment(AT.toLong()))) {
            is RoleOutcome.Refused -> assertEquals(rule.why.name, said.refused.unsafeCast<String?>(), toString())
            is RoleOutcome.Given -> {
                assertNull(said.refused.unsafeCast<String?>(), toString())
                assertEquals(rule.quiet, said.quiet.unsafeCast<Boolean>())
                assertEquals(of.name, said.given.from.unsafeCast<String>())
                assertEquals(to.name, said.given.to.unsafeCast<String>())
                assertEquals(AT, said.given.at.unsafeCast<Double>())
            }
        }
    }

    @Test
    fun `a moment crosses whole`() {
        val said = read(changeRole("a", "Owner", "b", "Member", "Reciter", LATE))
        assertEquals(LATE, said.given.at.unsafeCast<Double>())
    }

    @Test
    fun `a role that is not one is never read as another`() {
        assertFailsWith<IllegalArgumentException> { changeRole("a", "owner", "b", "Member", "Reciter", AT) }
        assertFailsWith<IllegalArgumentException> { houseRefusal("Admin", "Browse") }
        assertFailsWith<IllegalArgumentException> { deleteRefusal("") }
    }

    @Test
    fun `the roles a person can be given are the ones the rule gives`() {
        assertContentEquals(arrayOf("Reciter", "Moderator", "SeniorModerator"), canBe("a", "Owner", "b", "Member"))
        assertContentEquals(arrayOf("Member"), canBe("a", "TopOwner", "b", "Owner"))
        assertContentEquals(emptyArray(), canBe("a", "Moderator", "b", "Member"))
    }

    @Test
    fun `a request to recite is decided by its rule`() {
        val begun = read(decideRequest(null, "p", "Member", "p", "Member", "Start", AT))
        assertEquals("BeingWritten", begun.done.state.unsafeCast<String>())
        val sent = """{"state":"Sent","since":$AT,"roomOpen":false}"""
        val accepted = read(decideRequest(sent, "p", "Member", "o", "Owner", "Accept", LATE))
        assertEquals("Accepted", accepted.done.state.unsafeCast<String>())
        assertEquals("Reciter", accepted.role.to.unsafeCast<String>())
        val other = read(decideRequest(sent, "p", "Member", "m", "Moderator", "Read", LATE))
        assertEquals("NotYours", other.refused.unsafeCast<String>())
    }

    @Test
    fun `the pass into the voice is for a phone a running live holds`() {
        fun live(phase: String, removed: String = "") = """{"id":"l","phase":"$phase","reciter":"r",
            "removed":[$removed],"people":{"p":{"role":"Member","phones":{"d":{"way":"Inside","lost":false}}}}}"""
        assertNull(voiceRefusal(live("Reciting"), "p", "Member", "d"))
        assertEquals("NotInTheLive", voiceRefusal(live("Reciting"), "p", "Member", "other"))
        assertEquals("Removed", voiceRefusal(live("Break", "\"p\""), "p", "Member", "d"))
        assertEquals("NotBegun", voiceRefusal(live("Scheduled"), "p", "Member", "d"))
        assertEquals("LiveEnded", voiceRefusal(live("AfterChat"), "p", "Member", "d"))
        // One that does not say that its reciter holds his role lets nobody speak.
        assertFalse(isReciter(live("Reciting"), "r", "Reciter"))
        val his = live("Reciting").replaceFirst("{", "{\"reciterHolds\":true,")
        assertTrue(isReciter(his, "r", "Reciter"))
        // Nor does one that was not told that his account may recite no more.
        assertFalse(isReciter(his, "r", "Member"))
    }

    private companion object {
        const val AT = 1_798_000_000_000.0
        const val LATE = 1_798_000_600_001.0
    }
}
