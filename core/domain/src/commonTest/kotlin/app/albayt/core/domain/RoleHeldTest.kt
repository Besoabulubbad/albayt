package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.IndexTabCode
import app.albayt.core.common.Cause
import app.albayt.core.common.KeptApart
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.UsageStore
import app.albayt.core.live.Role
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A person who holds a role is never counted (tracking plan, rule 6; ADR 0039), also with no connection and after
 * the app was closed; and a role lost starts the counting again only with the person's own switch on (the map of
 * stage 5, version 4's guards).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoleHeldTest {

    private class Prefs : PreferencesRepository {
        val kept = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = kept.map { it[key] }

        override suspend fun put(key: String, value: String) {
            kept.value += key to value
        }

        override suspend fun remove(key: String) {
            kept.value -= key
        }
    }

    private val prefs = Prefs()
    private val apart = FakeKeptApart()
    private val house = StandInHouse()
    private val event = AnalyticsEvent.IndexTab(IndexTabCode.Surah)

    /** One run of the app, as its own wiring starts it: the switch and the last answer are read first. */
    private class Run(val sent: RecordingSink, val analytics: Analytics, val store: UsageStore)

    private fun TestScope.start(session: Session, apart: KeptApart = this@RoleHeldTest.apart): Run {
        val store = UsageStore(prefs, apart)
        val sent = RecordingSink()
        val consent = if (store.turnedOff()) AnalyticsConsent.Denied else AnalyticsConsent.Unknown
        val analytics = Analytics(sent, consent, heldRole = store.heldRole())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { RoleHeld(session, analytics, store).follow() }
        return Run(sent, analytics, store)
    }

    /** Whether something done now would be counted. */
    private fun Run.counts(): Boolean {
        val before = sent.events.size
        analytics.log(event)
        return sent.events.size > before
    }

    private suspend fun owner(): StandInPhone = house.phone("owner").apply { signInAs(Cast.owner) }

    @Test
    fun `a member is counted, and from the moment a role is given is not`() = runTest {
        val phone = house.phone("sara").apply { signInAs(Cast.sara) }
        val run = start(phone.session)
        assertTrue(run.counts())
        owner().house.setRole(Cast.sara.id, Role.Moderator)
        assertFalse(run.counts())
        assertEquals(false, run.sent.enabled)
        assertTrue(run.store.heldRole())
    }

    @Test
    fun `every role is one that is never counted, and no other signed-in person is left out`() = runTest {
        for (member in Cast.everyone) {
            val run = start(house.phone(member.id.value).apply { signInAs(member) }.session, FakeKeptApart())
            assertEquals(member.role == Role.Member, run.counts(), "${member.role}")
        }
    }

    @Test
    fun `with no connection the person who holds a role is still not counted`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        val run = start(phone.session)
        assertFalse(run.counts())
        phone.dropConnection()
        assertFalse(run.counts())
        for (cause in Cause.entries) {
            house.failWith(cause)
            assertFalse(run.counts(), "$cause")
        }
    }

    @Test
    fun `after the app was closed it starts not counting, before any session has answered`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        start(phone.session)
        // The next run of the app: the same phone's kept words, and a session that has said nothing yet.
        val store = UsageStore(prefs, apart)
        assertTrue(store.heldRole())
        val sent = RecordingSink()
        val analytics = Analytics(sent, AnalyticsConsent.Unknown, heldRole = store.heldRole())
        assertEquals(false, sent.enabled)
        analytics.log(event)
        assertTrue(sent.events.isEmpty())
    }

    @Test
    fun `a role lost starts the counting again, and only with the switch on`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        val owner = owner()
        val run = start(phone.session)
        assertFalse(run.counts())
        owner.house.setRole(Cast.moderator.id, Role.Member)
        assertTrue(run.counts())
        assertFalse(run.store.heldRole())
        // The same, for a person who turned counting off: losing the role turns nothing on.
        owner.house.setRole(Cast.moderator.id, Role.Moderator)
        run.analytics.setConsent(AnalyticsConsent.Denied)
        owner.house.setRole(Cast.moderator.id, Role.Member)
        assertFalse(run.counts())
        assertEquals(false, run.sent.enabled)
    }

    @Test
    fun `signing out ends it, and a sign-in under way changes nothing`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        val run = start(phone.session)
        assertFalse(run.counts())
        phone.session.signOut()
        assertTrue(run.counts())
        assertFalse(run.store.heldRole())
    }

    @Test
    fun `a phone that cannot keep that the role is gone goes on not counting`() = runTest {
        val phone = house.phone("khalid").apply { signInAs(Cast.moderator) }
        val full = FakeKeptApart()
        val run = start(phone.session, full)
        assertFalse(run.counts())
        full.full = true
        owner().house.setRole(Cast.moderator.id, Role.Member)
        // Counting again while the phone still says "held" would count them, and stop again at the next start.
        assertFalse(run.counts())
        assertTrue(run.store.heldRole())
    }

    @Test
    fun `a build with no service counts as its switch says, and forgets a role an earlier build knew`() = runTest {
        apart.put("role", "held")
        val run = start(NoService.session)
        assertTrue(run.counts())
        assertFalse(run.store.heldRole())
    }
}
