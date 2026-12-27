package app.albayt.core.domain

import app.albayt.core.live.Role
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeKeptApart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The line that says a role was given or taken (design v10 H1e): when it is due, until when, and to whom. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoleNewsTest {

    private val house = StandInHouse()
    private val apart = FakeKeptApart()

    /** One run of the app: what the phone kept is all it has of the runs before. */
    private fun TestScope.start(session: Session): RoleNews = RoleNews(session, apart).also { news ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { news.follow() }
    }

    private suspend fun owner() = house.phone("owner").apply { signInAs(Cast.owner) }

    @Test
    fun `an account seen for the first time is told nothing whatever it holds`() = runTest {
        for (member in Cast.everyone) {
            apart.kept.clear()
            assertNull(
                start(house.phone(member.id.value).apply { signInAs(member) }.session).line.value,
                "${member.role}",
            )
        }
    }

    @Test
    fun `a role given is said until it is read also after the app was closed and never again`() = runTest {
        val phone = house.phone("sara").apply { signInAs(Cast.sara) }
        val first = start(phone.session)
        owner().house.setRole(Cast.sara.id, Role.Moderator)
        assertEquals(RoleChanged(was = Role.Member, now = Role.Moderator), first.line.value, "while the app is open")
        // Closed and opened, twice, and not read: it is there each time.
        repeat(2) { assertEquals(RoleChanged(Role.Member, Role.Moderator), start(phone.session).line.value) }
        val read = start(phone.session)
        read.read()
        assertNull(read.line.value)
        assertNull(start(phone.session).line.value, "at the next start")
    }

    @Test
    fun `a role taken is said and one that came and went unread is not`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        val owner = owner()
        val news = start(phone.session)
        owner.house.setRole(Cast.moderator.id, Role.Member)
        assertEquals(RoleChanged(was = Role.Moderator, now = Role.Member), news.line.value)
        // Given back before it was read: nothing changed for its person.
        owner.house.setRole(Cast.moderator.id, Role.Moderator)
        assertNull(news.line.value)
        // One role in the place of another is one line, from the role last told.
        owner.house.setRole(Cast.moderator.id, Role.Reciter)
        owner.house.setRole(Cast.moderator.id, Role.SeniorModerator)
        assertEquals(RoleChanged(Role.Moderator, Role.SeniorModerator), news.line.value)
    }

    @Test
    fun `what one person was told is not another's and a sign-out forgets it`() = runTest {
        val phone = house.phone("shared").apply { signInAs(Cast.moderator) }
        val news = start(phone.session)
        assertTrue(apart.kept.isNotEmpty())
        phone.session.signOut()
        assertTrue(apart.kept.isEmpty(), "nothing of an account stays")
        assertNull(news.line.value)
        phone.signInAs(Cast.sara)
        assertNull(news.line.value, "she holds no role, and lost none")
        // A word left by another person, which no sign-out took away: not hers either.
        apart.kept["role.told"] = "Reciter ${Cast.reciter.id.value}"
        assertNull(start(phone.session).line.value)
    }

    @Test
    fun `which owner is the first is no news and what cannot be read says nothing`() = runTest {
        val phone = house.phone("abdullah").apply { signInAs(Cast.topOwner) }
        apart.kept["role.told"] = "Owner ${Cast.topOwner.id.value}"
        assertNull(start(phone.session).line.value)
        for (said in listOf("Moderator", "", "Nobody ${Cast.topOwner.id.value}")) {
            apart.kept["role.told"] = said
            assertNull(start(phone.session).line.value, "«$said»")
        }
        apart.unreadable = true
        assertNull(start(phone.session).line.value)
    }

    @Test
    fun `a build with no service says nothing and keeps nothing`() = runTest {
        apart.kept["role.told"] = "Moderator someone"
        assertNull(start(NoService.session).line.value)
        assertTrue(apart.kept.isEmpty())
    }
}
