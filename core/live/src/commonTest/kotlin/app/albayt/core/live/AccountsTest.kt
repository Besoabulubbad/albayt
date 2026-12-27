package app.albayt.core.live

import app.albayt.core.live.Role.Member
import app.albayt.core.live.Role.Moderator
import app.albayt.core.live.Role.Owner
import app.albayt.core.live.Role.Reciter
import app.albayt.core.live.Role.SeniorModerator
import app.albayt.core.live.Role.TopOwner
import app.albayt.core.live.Role.Visitor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What an account may be made of, who may delete one, and who may ask what of the owner's page. */
class AccountsTest {

    @Test
    fun `a name is two to thirty characters once the spaces around it are gone`() {
        assertEquals(AccountRefusal.NameTooShort, nameRefusal(""))
        assertEquals(AccountRefusal.NameTooShort, nameRefusal("  س  "))
        assertNull(nameRefusal("سا"))
        assertNull(nameRefusal("  سارة  "))
        assertNull(nameRefusal("س".repeat(30)))
        assertEquals(AccountRefusal.NameTooLong, nameRefusal("س".repeat(31)))
        // Spaces inside a name are kept as one, so they cannot make a short name long enough or a long one fit.
        assertEquals("أم يوسف", nameAsKept("  أم \n  يوسف "))
        assertEquals(AccountRefusal.NameTooShort, nameRefusal(" \t "))
    }

    @Test
    fun `a picture is none or one of the thirty-six`() {
        assertNull(pictureRefusal(null))
        assertNull(pictureRefusal(1))
        assertNull(pictureRefusal(36))
        assertEquals(AccountRefusal.NoSuchPicture, pictureRefusal(0))
        assertEquals(AccountRefusal.NoSuchPicture, pictureRefusal(37))
        assertEquals(AccountRefusal.NoSuchPicture, pictureRefusal(-1))
    }

    @Test
    fun `an account number is eight digits and does not begin with a zero`() {
        assertTrue(AccountNumber("12345678").wellFormed)
        assertFalse(AccountNumber("02345678").wellFormed)
        assertFalse(AccountNumber("1234567").wellFormed)
        assertFalse(AccountNumber("123456789").wellFormed)
        assertFalse(AccountNumber("1234567٨").wellFormed)
        assertFalse(AccountNumber("").wellFormed)
    }

    @Test
    fun `everyone but an owner deletes their own account`() {
        val expected = mapOf(
            Visitor to AccountRefusal.NeedsAccount,
            Member to null,
            Reciter to null,
            Moderator to null,
            SeniorModerator to null,
            Owner to AccountRefusal.AnOwnerStays,
            TopOwner to AccountRefusal.AnOwnerStays,
        )
        assertEquals(Role.entries.toSet(), expected.keys)
        for ((role, refusal) in expected) assertEquals(refusal, deleteRefusal(role), "$role")
    }

    @Test
    fun `only a signed-in person above a member holds a role`() {
        assertEquals(
            setOf(Reciter, Moderator, SeniorModerator, Owner, TopOwner),
            Role.entries.filter { it.holdsARole }.toSet(),
        )
    }

    /** ADR 0040 and ADR 0041, written here apart from the rule: every role against every ask. */
    @Test
    fun `the owner's page answers each role as the documents say`() {
        val owners = setOf(Owner, TopOwner)
        val allowed = mapOf(
            HouseAsk.Browse to owners,
            HouseAsk.Find to owners + SeniorModerator,
            HouseAsk.ReadRecord to owners,
            HouseAsk.ReadParts to owners,
            HouseAsk.SetPart to owners,
            HouseAsk.ReadSubjects to owners,
            HouseAsk.SetSubjects to owners,
            HouseAsk.ReadAnnouncement to owners,
            HouseAsk.SetAnnouncement to owners,
        )
        assertEquals(HouseAsk.entries.toSet(), allowed.keys)
        for (ask in HouseAsk.entries) {
            for (role in Role.entries) {
                val expected = when {
                    role in allowed.getValue(ask) -> null
                    role == Visitor -> HouseRefusal.NeedsAccount
                    else -> HouseRefusal.NotForYourRole
                }
                assertEquals(expected, houseRefusal(role, ask), "$role asks $ask")
            }
        }
    }

    @Test
    fun `a part is closed open for the people named or open for everyone`() {
        val sara = PersonId("sara")
        val nour = PersonId("nour")
        assertFalse(PartAccess.Closed.opensFor(sara))
        assertFalse(PartAccess.Closed.opensFor(null))
        assertTrue(PartAccess.Chosen(setOf(sara)).opensFor(sara))
        assertFalse(PartAccess.Chosen(setOf(sara)).opensFor(nour))
        // "They must be signed in."
        assertFalse(PartAccess.Chosen(setOf(sara)).opensFor(null))
        assertTrue(PartAccess.Everyone.opensFor(nour))
        assertTrue(PartAccess.Everyone.opensFor(null))
    }
}
