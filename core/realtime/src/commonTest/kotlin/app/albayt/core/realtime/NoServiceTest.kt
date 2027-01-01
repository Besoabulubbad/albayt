package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LiveId
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * What a build is bound to unless it says otherwise (docs/specs/realtime.md, "What is bound"): no service, so no
 * session at all. "The app says only what is true of its build" (ADR 0048).
 */
class NoServiceTest {

    private val someone = PersonId("someone")
    private val live = LiveId("live")

    @Test
    fun `the default binding has nobody signed in and offers no way in`() {
        val bound = koinApplication { modules(realtimeModule) }.koin
        assertSame<Realtime>(NoService, bound.get<Realtime>())
        val session = bound.get<Session>()
        assertEquals(SessionState.SignedOut(offered = emptySet()), session.state.value)
        // Every area a screen is handed is the one of that same binding.
        assertSame(NoService.account, bound.get<OwnAccount>())
        assertSame(NoService.house, bound.get<House>())
        assertSame(NoService.schedule, bound.get<Schedule>())
        assertSame(NoService.requests, bound.get<RecitingRequests>())
        assertSame(NoService.lives, bound.get<Lives>())
        assertSame(NoService.voice, bound.get<VoiceDoor>())
        assertSame(NoService.notices, bound.get<Notices>())
    }

    @Test
    fun `with no service nothing is shown of an account a schedule or a live`() {
        assertEquals(OwnAccountState(account = null), NoService.account.state.value)
        // Not an empty schedule, which would say that no live is coming: no schedule.
        assertEquals(ScheduleState.NotHere, NoService.schedule.state.value)
        assertEquals(HouseState(), NoService.house.state.value)
        assertNull(NoService.house.state.value.open)
        assertEquals(RequestsState(), NoService.requests.state.value)
        assertTrue(!NoService.requests.state.value.served, "nothing of a request is offered")
        assertEquals(LiveLink.Out, NoService.lives.state.value)
        assertEquals(PassState.None, NoService.voice.state.value)
        // Nothing tells such a phone of anything, so no page promises a notice.
        assertEquals(NoticesState.NotHere, NoService.notices.state.value)
    }

    @Test
    fun `with no service every request has its typed answer and changes nothing`() = runTest {
        val unexpected = Answer.Failed(Cause.Unexpected)
        for (provider in SignInProvider.entries) {
            assertEquals(Answer.Refused(SessionRefusal.NotOffered), NoService.session.signIn(provider))
        }
        assertEquals(Answer.Refused(SessionRefusal.NotSignedIn), NoService.session.signOut())
        assertEquals(Answer.Refused(AccountRefusal.NeedsAccount), NoService.session.deleteAccount())
        assertEquals(Answer.Refused(AccountRefusal.NeedsAccount), NoService.account.setName("سارة"))
        assertEquals(Answer.Refused(AccountRefusal.NeedsAccount), NoService.account.setPicture(1))
        assertEquals(Answer.Refused(AccountRefusal.NeedsAccount), NoService.account.unblock(someone))
        assertEquals(Answer.Refused(HouseRefusal.NeedsAccount), NoService.house.everyone())
        assertEquals(Answer.Refused(HouseRefusal.NeedsAccount), NoService.house.find("سارة"))
        assertEquals(Answer.Refused(RoleRefusal.GivesNothing), NoService.house.setRole(someone, Role.Reciter))
        assertEquals(
            Answer.Refused(HouseRefusal.NeedsAccount),
            NoService.house.setPart(PartId("study"), PartAccess.Everyone),
        )
        assertEquals(
            Answer.Refused(HouseRefusal.NeedsAccount),
            NoService.house.setPartFor(PartId("study"), someone, open = true),
        )
        assertEquals(Answer.Refused(HouseRefusal.NeedsAccount), NoService.house.chosen(PartId("study")))
        assertEquals(
            Answer.Refused(SubjectsRefusal.NeedsAccount),
            NoService.house.setSubjects(emptyList(), emptyList()),
        )
        assertEquals(Answer.Refused(AnnouncementRefusal.NeedsAccount), NoService.house.setAnnouncement("سطر", true))
        assertEquals(Answer.Refused(HouseRefusal.NeedsAccount), NoService.house.refresh())
        assertEquals(unexpected, NoService.schedule.refresh())
        assertEquals(unexpected, NoService.schedule.remind(live, true))
        assertEquals(unexpected, NoService.schedule.tellOfEveryLive(true))
        val plan = Plan("تلاوة", Portion.Hizb(1), LocalDay(0), 0)
        assertEquals(Answer.Refused(Refusal.NeedsAccount), NoService.schedule.set(plan, null))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), NoService.schedule.change(live, plan, Moment(1)))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), NoService.schedule.cancel(live))
        val needsAccount = Answer.Refused(RequestRefusal.NeedsAccount)
        assertEquals(needsAccount, NoService.requests.refresh())
        assertEquals(needsAccount, NoService.requests.begin())
        assertEquals(needsAccount, NoService.requests.write(RequestForm()))
        assertEquals(needsAccount, NoService.requests.send())
        assertEquals(needsAccount, NoService.requests.takeBack())
        assertEquals(needsAccount, NoService.requests.say(someone, "سلام"))
        assertEquals(needsAccount, NoService.requests.accept(someone))
        assertEquals(needsAccount, NoService.requests.decline(someone))
        assertEquals(needsAccount, NoService.requests.openRoom(someone, true))
        assertEquals(needsAccount, NoService.requests.enterRoom(someone))
        assertEquals(unexpected, NoService.lives.ask(live, PresenceAsk.Enter()))
        assertEquals(unexpected, NoService.voice.ask(VoiceRoom.OfLive(live)))
        NoService.voice.handBack()
        assertEquals(unexpected, NoService.notices.want(true))
        assertEquals(unexpected, NoService.notices.want(false))
        NoService.notices.leaveAnswered()
        assertEquals(NoticesState.NotHere, NoService.notices.state.value)
        assertTrue(NoService.lives.told.toList().isEmpty())
        // Asked all of that, it is as it was.
        assertEquals(SessionState.SignedOut(offered = emptySet()), NoService.session.state.value)
        assertEquals(ScheduleState.NotHere, NoService.schedule.state.value)
        assertEquals(LiveLink.Out, NoService.lives.state.value)
        assertEquals(PassState.None, NoService.voice.state.value)
    }

    @Test
    fun `the stand-in is bound only by the build that asks for it in place of nothing`() = runTest {
        val house = StandInHouse()
        val bound = koinApplication { modules(realtimeModule, standInModule(house, phone = "a-phone")) }.koin
        val phone = house.phone("a-phone")
        assertSame<Realtime>(phone, bound.get<Realtime>())
        assertSame(phone.session, bound.get<Session>())
        assertSame(phone.schedule, bound.get<Schedule>())
        assertSame(phone.lives, bound.get<Lives>())
        // It offers a way in, and someone signs in through the area a screen would be handed.
        val offered = assertIs<SessionState.SignedOut>(bound.get<Session>().state.value).offered
        assertEquals(SignInProvider.entries.toSet(), offered)
        phone.holds(Cast.sara.identity)
        assertEquals(Cast.sara.id, bound.get<Session>().signIn(SignInProvider.Google).valueOrNull()?.id)
        assertEquals(Cast.sara.name, bound.get<OwnAccount>().state.value.account?.name)
    }

    @Test
    fun `with no service there is no line to send`() = runTest {
        assertEquals(Answer.Refused(TellingRefusal.NeedsAccount), NoService.house.tellLine("سطر"))
    }
}
