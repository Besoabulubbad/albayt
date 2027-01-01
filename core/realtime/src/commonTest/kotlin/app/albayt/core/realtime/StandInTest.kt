package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.Notice
import app.albayt.core.live.PartAccess
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.Way
import app.albayt.core.live.names
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.Push
import app.albayt.core.realtime.standin.Pushed
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The stand-in's own: its people, its schedule, its scripted live, its clock, and being made slow or cut off. */
@OptIn(ExperimentalCoroutinesApi::class)
class StandInTest {

    private fun StandInPhone.view() = assertIs<LiveLink.In>(lives.state.value).seen.view

    private fun StandInPhone.known() = assertIs<ScheduleState.Known>(schedule.state.value)

    private fun StandInPhone.faces() = assertIs<LiveLink.In>(lives.state.value).seen.faces

    @Test
    fun a_live_says_what_its_stage_is_called_in_the_voice_room_unless_its_voice_is_another_servers() = runTest {
        val house = StandInHouse()
        house.script.stepTo(LiveScript.HANDS)
        val phone = house.phone("listener")
        phone.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        assertEquals(seen.view.stage.map { it.person }.toSet(), seen.voices.keys, "the stage's people, and nobody else")
        assertEquals(seen.voices.size, seen.voices.values.toSet().size, "each by a name of their own")

        house.namesVoices = false
        phone.lives.ask(house.scriptedLive, StageAsk.RaiseHand)
        house.script.step()
        assertEquals(emptyMap(), assertIs<LiveLink.In>(phone.lives.state.value).seen.voices)
    }

    @Test
    fun `the house starts with a few people of each role each with a number of their own`() = runTest {
        val house = StandInHouse()
        val everyone = house.phone("owner").apply { signInAs(Cast.owner) }.house.everyone().valueOrNull()
        val rows = assertNotNull(everyone)
        assertEquals(Cast.everyone.map { it.id }, rows.map { it.face.id })
        val byRole = rows.groupingBy { it.role }.eachCount()
        assertEquals(1, byRole[Role.TopOwner], "there is one top owner")
        assertEquals(
            setOf(Role.TopOwner, Role.Owner, Role.SeniorModerator, Role.Moderator, Role.Reciter, Role.Member),
            byRole.keys,
        )
        for (role in listOf(Role.SeniorModerator, Role.Moderator, Role.Reciter, Role.Member)) {
            assertTrue(byRole.getValue(role) >= 2, "a few of each: $role")
        }
        assertTrue(rows.all { it.number.wellFormed })
        assertEquals(rows.size, rows.map { it.number }.toSet().size)
        // One whose provider hid the email, as O3 draws.
        assertNull(rows.single { it.face.id == Cast.layla.id }.email)
    }

    @Test
    fun `the same seed gives the same house and another seed other numbers`() = runTest {
        suspend fun numbers(seed: Int) = StandInHouse(seed = seed).phone("owner").apply { signInAs(Cast.owner) }
            .house.everyone().valueOrNull().orEmpty().map { it.number }
        assertEquals(numbers(1), numbers(1))
        assertNotEquals(numbers(1), numbers(2))
    }

    @Test
    fun `an account number is never given twice also after its account is deleted`() = runTest {
        val house = StandInHouse()
        val seen = HashSet<String>()
        repeat(50) { round ->
            val phone = house.phone("phone-$round").holds(Cast.newcomer.copy(key = "id:new-$round"))
            val account = assertNotNull(phone.session.signIn(SignInProvider.Google).valueOrNull())
            assertTrue(account.number.wellFormed)
            assertTrue(seen.add(account.number.digits), "the number ${account.number} was given before")
            if (round % 2 == 0) phone.session.deleteAccount()
        }
    }

    @Test
    fun `a first sign-in offers the provider's first name until a name is chosen and may be given none`() = runTest {
        val house = StandInHouse()
        val phone = house.phone("new").holds(Cast.newcomer)
        phone.session.signIn(SignInProvider.Google)
        assertEquals(Cast.newcomer.firstName, assertIs<SessionState.SignedIn>(phone.session.state.value).firstName)
        phone.account.setName("ريم")
        assertNull(assertIs<SessionState.SignedIn>(phone.session.state.value).firstName)
        // Signing in again on another phone is the same account: that is how an account is had back.
        val other = house.phone("other").holds(Cast.newcomer, SignInProvider.Apple)
        assertEquals(phone.account.state.value.account, other.session.signIn(SignInProvider.Apple).valueOrNull())
        val nameless = house.phone("nameless").holds(Cast.nameless)
        nameless.session.signIn(SignInProvider.Google)
        val signedIn = assertIs<SessionState.SignedIn>(nameless.session.state.value)
        assertNull(signedIn.firstName)
        assertNull(signedIn.account.name)
    }

    @Test
    fun `a build that offers one way in is refused the other`() = runTest {
        val phone = StandInHouse().phone("android", offered = setOf(SignInProvider.Google)).holds(Cast.sara.identity)
        assertEquals(SessionState.SignedOut(setOf(SignInProvider.Google)), phone.session.state.value)
        assertEquals(Answer.Refused(SessionRefusal.NotOffered), phone.session.signIn(SignInProvider.Apple))
        assertNotNull(phone.session.signIn(SignInProvider.Google).valueOrNull())
    }

    @Test
    fun `the schedule starts with the scripted live and two that repeat`() = runTest {
        val house = StandInHouse()
        val lives = house.phone("a").known().lives
        assertEquals(3, lives.size)
        assertEquals(house.scriptedLive, lives.first().id)
        assertEquals(house.now + 20.minutes, lives.first().at)
        assertEquals(Cast.reciter.name, lives.first().reciter.name)
        assertTrue(lives.all { it.phase == Phase.Scheduled && it.listeners == 0 })
        assertEquals(lives.map { it.at }, lives.map { it.at }.sortedBy { it?.ms })
        // One of them is an owner's, who recites with no other role.
        assertEquals(listOf(Cast.reciter.id, Cast.otherReciter.id, Cast.owner.id), lives.map { it.reciter.id })
    }

    @Test
    fun `an owner begins the live she set and is its reciter and an owner still`() = runTest {
        val house = StandInHouse()
        val owner = house.phone("owner").apply { signInAs(Cast.owner) }
        val listener = house.phone("sara").apply { signInAs(Cast.sara) }
        val friday = owner.known().lives.single { it.reciter.id == Cast.owner.id }
        assertEquals(Answer.Done(Unit), owner.lives.ask(friday.id, StateAsk.Begin))
        listener.lives.ask(friday.id, PresenceAsk.Enter())
        val view = owner.view()
        assertEquals(Phase.Reciting, view.phase)
        assertTrue(view.me.isReciter)
        assertTrue(view.me.moderates, "she loses nothing an owner may do")
        assertEquals(Role.Owner, view.me.role)
        assertEquals(listOf(Cast.owner.id), view.stage.filter { it.micOpen }.map { it.person })
        assertEquals(Cast.owner.name, listener.faces().getValue(listener.view().reciter).name)
        assertEquals(Answer.Done(Unit), owner.lives.ask(friday.id, StateAsk.StartBreak))
        assertEquals(Phase.Break, listener.view().phase)
        // The owner's page is hers all the while, and a «قارئ» has no hand in her live.
        assertNotNull(owner.house.everyone().valueOrNull())
        val reciter = house.phone("ahmad").apply { signInAs(Cast.reciter) }
        assertEquals(Answer.Refused(Refusal.NotInTheLive), reciter.lives.ask(friday.id, StateAsk.Resume))
        // Another owner sets one of his own; a «مشرف أول», a moderator and a member cannot.
        val plan = Plan("تلاوة", Portion.Hizb(2), LocalDay(0), minute = 0)
        assertNotNull(house.phone("top").apply { signInAs(Cast.topOwner) }.schedule.set(plan, null).valueOrNull())
        for (member in listOf(Cast.seniorModerator, Cast.moderator, Cast.sara)) {
            val phone = house.phone(member.id.value + "-2").apply { signInAs(member) }
            assertEquals(Answer.Refused(Refusal.NotAReciter), phone.schedule.set(plan, null), "${member.role}")
        }
    }

    @Test
    fun `in a developers build the scripted live plays by itself after a hold and stops before the kept chat closes`() =
        runTest {
            val house = StandInHouse()
            val watcher = house.phone("watcher")
            fun phase() = watcher.known().lives.firstOrNull { it.id == house.scriptedLive }?.phase
            val playing = launch { house.play(hold = 60.seconds, every = 20.seconds) }

            advanceTimeBy(59.seconds)
            assertEquals(Phase.Scheduled, phase(), "through the hold it is still to come")
            assertEquals(0, house.script.taken)

            advanceTimeBy(2.seconds)
            assertEquals(Phase.AboutToBegin, phase())
            advanceTimeBy(20.seconds)
            assertEquals(Phase.Reciting, phase(), "the next step, twenty seconds on: on air")

            // To its end: every step but the last, which would carry the house two hours on.
            advanceTimeBy(20.seconds * house.script.names.size)
            playing.join()
            assertEquals(LiveScript.CHAT_CLOSES, house.script.next)
            assertEquals(Phase.AfterChat, phase())
        }

    @Test
    fun `the scripted live walks from its announcement to the end of its kept chat with nothing refused`() = runTest {
        val house = StandInHouse()
        val script = house.script
        val watcher = house.phone("watcher")
        fun phase() = watcher.known().lives.firstOrNull { it.id == script.live }?.phase
        val phases = ArrayList<Phase?>()
        assertEquals(LiveScript.ABOUT_TO_BEGIN, script.next)
        while (true) {
            val stepped = script.step() ?: break
            assertEquals(emptyList(), stepped.refused, stepped.name)
            phases += phase()
        }
        assertEquals(script.names.size, script.taken)
        assertNull(script.next)
        assertNull(script.step())
        assertEquals(
            listOf(
                Phase.AboutToBegin, // about to begin
                Phase.Reciting, // the reciter begins
                Phase.Reciting, // people enter
                Phase.Reciting, // the reciter says where he is
                Phase.Reciting, // a moderator moves the place
                Phase.Reciting, // the reciter chooses an ayah to show
                Phase.Break, // a break, and the chat opens
                Phase.Break, // two hands, and one is accepted
                Phase.Break, // the chat, and a question
                Phase.Reciting, // the reciter presses play
                Phase.ReciterAway, // the reciter's connection drops
                Phase.Break, // the reciter returns
                Phase.AfterChat, // the reciter ends it and keeps the chat
                null, // the kept chat closes: it is on no card
            ),
            phases,
        )
    }

    @Test
    fun `a phone in the scripted live is shown each step as it is taken`() = runTest {
        val house = StandInHouse()
        val phone = house.phone("listener").apply { signInAs(Cast.otherModerator) }
        house.script.stepTo(LiveScript.BEGINS)
        phone.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        assertNull(phone.view().place, "no place until one is set")
        house.script.stepTo(LiveScript.PEOPLE_ENTER)
        assertEquals(7, phone.view().listeners)
        house.script.stepTo(LiveScript.PLACE_MOVES)
        assertEquals(2 to 143, phone.view().place?.let { it.surah to it.ayah })
        house.script.stepTo(LiveScript.CHAT)
        val view = phone.view()
        assertEquals(Phase.Break, view.phase)
        assertEquals(listOf(Cast.reciter.id, Cast.sara.id), view.stage.map { it.person })
        assertEquals(listOf("السلام عليكم", "الصوت واضح"), view.messages.map { it.text })
        val running = assertNotNull(view.running, "a moderator is sent what running the live needs")
        assertEquals(listOf(Cast.nour.id), running.hands.map { it.person })
        assertEquals(1, running.questions.values.single().values.single())
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        assertEquals(Cast.sara.name, seen.faces.getValue(Cast.sara.id).name)
        assertEquals(view.subjects, seen.subjects.map { it.id }.toSet())
        house.script.stepTo(LiveScript.ENDS)
        assertEquals(Phase.AfterChat, phone.view().phase)
        assertEquals(EndReason.ByTheReciter, phone.view().endReason)
        assertEquals(2, phone.view().messages.size, "the chat is kept, with the moderators")
        house.script.stepTo(LiveScript.CHAT_CLOSES)
        assertEquals(Phase.Ended, phone.view().phase)
        assertTrue(phone.view().messages.isEmpty())
    }

    @Test
    fun `a nudge reaches the reciter with the face of the moderator who only listens and nobody else`() = runTest {
        val house = StandInHouse()
        val reciter = house.phone("his-phone").apply { signInAs(Cast.reciter) }
        reciter.lives.ask(house.scriptedLive, StateAsk.Begin)
        val moderator = house.phone("her-phone").apply { signInAs(Cast.moderator) }
        val listener = house.phone("a-listener").apply { signInAs(Cast.sara) }
        for (phone in listOf(moderator, listener)) phone.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        val said = mutableListOf<Pair<Notice, String?>>()
        val elsewhere = mutableListOf<Notice>()
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        scope.launch { reciter.lives.told.collect { said += it to reciter.faces()[it.names ?: return@collect]?.name } }
        for (phone in listOf(moderator, listener)) scope.launch { phone.lives.told.collect { elsewhere += it } }
        assertNull(reciter.faces()[Cast.moderator.id], "one who only listens is not given away")

        moderator.lives.ask(house.scriptedLive, PlaceAsk.Nudge(Ayah(2, 143), word = 1))
        moderator.lives.ask(house.scriptedLive, PlaceAsk.TakeBackNudge)
        val name = Cast.moderator.name
        assertEquals(
            listOf<Pair<Notice, String?>>(
                Notice.Nudged(Ayah(2, 143), 1, Cast.moderator.id) to name,
                Notice.NudgeTakenBack(Cast.moderator.id) to name,
            ),
            said,
        )
        assertEquals(emptyList(), elsewhere)
        assertTrue(listOf(moderator, listener).none { it.view().moderators.contains(Cast.moderator.id) })
        // The face stays for as long as he is in the live, and the page may read the notice after the next state.
        listener.lives.ask(house.scriptedLive, StageAsk.RaiseHand)
        assertEquals(name, reciter.faces()[Cast.moderator.id]?.name)
        reciter.lives.ask(house.scriptedLive, PresenceAsk.Leave)
        reciter.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        assertNull(reciter.faces()[Cast.moderator.id], "in the live again, it begins anew")
        scope.cancel()
    }

    @Test
    fun `a step the rules refuse is named and not forced and the script goes on`() = runTest {
        val house = StandInHouse()
        val owner = house.phone("owner").apply { signInAs(Cast.owner) }
        // The scripted reciter loses his role before his live: the rules refuse him the beginning.
        owner.house.setRole(Cast.reciter.id, Role.Member)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        assertEquals(listOf(Refusal.NotAReciter), house.script.step()?.refused)
        assertEquals(LiveScript.PEOPLE_ENTER, house.script.next)
    }

    @Test
    fun `a reminder is a person's and is pushed to each of their phones before the hour and at the beginning`() =
        runTest {
            val house = StandInHouse()
            val asked = house.phone("asked").also { it.signInAs(Cast.sara) }
            val tablet = house.phone("asked-tablet").also { it.signInAs(Cast.sara) }
            val everyLive = house.phone("every-live").also { it.signInAs(Cast.nour) }
            house.phone("neither").signInAs(Cast.layla)
            val reciter = house.phone("the-reciter").also { it.signInAs(Cast.reciter) }
            asked.schedule.remind(house.scriptedLive, on = true)
            // The choice is the person's: their other phone shows it, and nobody else's does.
            assertTrue(tablet.known().lives.first { it.id == house.scriptedLive }.reminded)
            assertFalse(everyLive.known().lives.first { it.id == house.scriptedLive }.reminded)
            everyLive.schedule.tellOfEveryLive(true)
            assertTrue(everyLive.known().everyLive)
            assertFalse(asked.known().everyLive)
            // Its reciter asks for every live too: he is not told that the live he began has begun.
            reciter.schedule.tellOfEveryLive(true)
            house.pass(9.minutes)
            assertTrue(house.pushed.isEmpty(), "ten minutes before, and not sooner")
            house.script.stepTo(LiveScript.BEGINS)
            val title = "تلاوة المساء"
            assertEquals(
                listOf(
                    Pushed(asked.device, Push.LiveSoon(house.scriptedLive, title, Cast.reciter.name)),
                    Pushed(tablet.device, Push.LiveSoon(house.scriptedLive, title, Cast.reciter.name)),
                    Pushed(asked.device, Push.LiveBegan(house.scriptedLive, title, Cast.reciter.name)),
                    Pushed(tablet.device, Push.LiveBegan(house.scriptedLive, title, Cast.reciter.name)),
                    Pushed(everyLive.device, Push.LiveBegan(house.scriptedLive, title, Cast.reciter.name)),
                ),
                house.pushed,
            )
            // To the end of the live nothing more is pushed about it: a push never follows the recitation.
            house.script.stepTo(LiveScript.CHAT_CLOSES)
            assertEquals(5, house.pushed.size)
        }

    @Test
    fun `a visitor is refused a reminder and a phone that is not told of its account is sent none`() = runTest {
        val house = StandInHouse()
        val visitor = house.phone("visitor")
        val refused = Answer.Refused(ScheduleRefusal.NeedsAccount)
        assertEquals(refused, visitor.schedule.remind(house.scriptedLive, on = true))
        assertEquals(refused, visitor.schedule.remind(house.scriptedLive, on = false))
        assertEquals(refused, visitor.schedule.tellOfEveryLive(true))
        assertFalse(visitor.known().lives.first().reminded)
        // Signed in, with the account's notices turned off on this phone: the reminder is kept, and nothing is sent.
        val quiet = house.phone("quiet").also { it.signInAs(Cast.sara) }
        quiet.notices.want(false)
        assertEquals(Answer.Done(Unit), quiet.schedule.remind(house.scriptedLive, on = true))
        house.pass(10.minutes)
        assertTrue(house.pushed.isEmpty())
        assertTrue(quiet.known().lives.first { it.id == house.scriptedLive }.reminded)
    }

    @Test
    fun `a live is changed and cancelled by whoever set it or an owner and those told it is near are told it is off`() =
        runTest {
            val house = StandInHouse()
            val reciter = house.phone("reciter").also { it.signInAs(Cast.reciter) }
            val owner = house.phone("owner").also { it.signInAs(Cast.owner) }
            val member = house.phone("member").also { it.signInAs(Cast.sara) }
            val live = house.scriptedLive
            val card = reciter.known().lives.first { it.id == live }
            val plan = Plan("تلاوة الليل", Portion.Hizb(5), LocalDay(0), minute = 0)
            val later = house.now + 5.hours
            assertEquals(Answer.Refused(Refusal.NotTheReciter), member.schedule.change(live, plan, later))
            assertEquals(Answer.Refused(Refusal.NotTheReciter), member.schedule.cancel(live))
            assertEquals(Answer.Refused(Refusal.LiveEnded), reciter.schedule.cancel(LiveId("no-such-live")))
            assertEquals(Answer.Refused(Refusal.HourPassed), reciter.schedule.change(live, plan, house.now))
            member.schedule.remind(live, on = true)
            // Told it is near, then moved five hours on: what the phone showed is taken down.
            house.pass(10.minutes)
            assertEquals(Answer.Done(Unit), reciter.schedule.change(live, plan, later))
            val moved = member.known().lives.first { it.id == live }
            assertEquals(
                listOf("تلاوة الليل", later, Phase.Scheduled, card.reciter),
                moved.run { listOf(title, at, phase, this.reciter) },
            )
            assertTrue(moved.reminded, "a reminder stays with a live that was moved")
            assertEquals(
                listOf<Push>(Push.LiveSoon(live, "تلاوة المساء", Cast.reciter.name), Push.LiveOff(live)),
                house.pushed.map { it.what },
            )
            // An owner takes it off the schedule: it is on no phone's, and nobody is told at what was its hour.
            assertEquals(Answer.Done(Unit), owner.schedule.cancel(live))
            assertTrue(member.known().lives.none { it.id == live })
            house.pass(6.hours)
            assertEquals(2, house.pushed.size)
        }

    @Test
    fun `a phone is told of its person's account only while they want it and the phone allows it`() = runTest {
        val house = StandInHouse()
        val owner = house.phone("owner").apply { signInAs(Cast.owner) }
        val sara = house.phone("sara")
        assertEquals(NoticesState.NotHere, sara.notices.state.value, "nobody is signed in: nothing is told")
        sara.signInAs(Cast.sara)
        assertEquals(NoticesState.Here(wanted = true, allowed = true), sara.notices.state.value)
        val tablet = house.phone("sara-tablet").apply { signInAs(Cast.sara) }

        // Turned off on one phone: that phone is told nothing more, and the other still is.
        assertEquals(Answer.Done(Unit), sara.notices.want(false))
        assertEquals(NoticesState.Here(wanted = false, allowed = true), sara.notices.state.value)
        owner.house.setRole(Cast.sara.id, Role.Moderator)
        assertEquals(listOf(Pushed(tablet.device, Push.RoleGiven(Role.Moderator))), house.pushed)

        // Turned on again, and then the phone itself no longer lets the app notify.
        sara.notices.want(true)
        sara.allowsNotices = false
        assertTrue(assertIs<NoticesState.Here>(sara.notices.state.value).allowed, "not known until it is looked at")
        sara.notices.leaveAnswered()
        assertEquals(NoticesState.Here(wanted = true, allowed = false), sara.notices.state.value)
        assertFalse(assertIs<NoticesState.Here>(sara.notices.state.value).arrive)
        owner.house.setRole(Cast.sara.id, Role.Reciter)
        assertEquals(listOf(tablet.device, tablet.device), house.pushed.map { it.to })
        sara.allowsNotices = true
        sara.notices.leaveAnswered()
        owner.house.setRole(Cast.sara.id, Role.Moderator)
        assertEquals(setOf(sara.device, tablet.device), house.pushed.drop(2).map { it.to }.toSet())

        // A choice that could not be asked stays as it was, and says why.
        house.failWith(Cause.Offline)
        assertEquals(Answer.Failed(Cause.Offline), sara.notices.want(false))
        assertEquals(NoticesState.Here(wanted = true, allowed = true), sara.notices.state.value)
        house.failWith(null)

        // Signed out, the phone is nobody's: it is told nothing, and says nothing of notices.
        val before = house.pushed.size
        sara.session.signOut()
        assertEquals(NoticesState.NotHere, sara.notices.state.value)
        owner.house.setRole(Cast.sara.id, Role.Reciter)
        assertEquals(listOf(tablet.device), house.pushed.drop(before).map { it.to })
    }

    @Test
    fun `a role given is pushed to its person's phones a role taken is quiet and a request's news is only that`() =
        runTest {
            val house = StandInHouse()
            val owner = house.phone("owner").apply { signInAs(Cast.owner) }
            val sara = house.phone("sara").apply { signInAs(Cast.sara) }
            val tablet = house.phone("sara-tablet").apply { signInAs(Cast.sara) }
            owner.house.setRole(Cast.sara.id, Role.Moderator)
            assertEquals(
                listOf(
                    Pushed(sara.device, Push.RoleGiven(Role.Moderator)),
                    Pushed(tablet.device, Push.RoleGiven(Role.Moderator)),
                ),
                house.pushed,
            )
            owner.house.setRole(Cast.sara.id, Role.Member)
            assertEquals(2, house.pushed.size, "losing a role is one quiet line and no notification")
            sara.requests.begin()
            sara.requests.send()
            owner.requests.say(Cast.sara.id, "متى يناسبك أن نسمعك؟")
            val news = house.pushed.drop(2).map { it.what }
            assertTrue(news.all { it is Push.RequestNews })
            assertFalse(news.joinToString().contains("نسمعك"), "a push carries nothing of a message")
            assertTrue(house.pushed.drop(2).any { it.to == sara.device })
        }

    @Test
    fun `a live that repeats is on the schedule again when it ends with the hizb after the one recited`() = runTest {
        val house = StandInHouse()
        val reciter = house.phone("reciter").apply { signInAs(Cast.otherReciter) }
        val daily = reciter.known().lives.single { it.reciter.id == Cast.otherReciter.id }
        assertEquals(Portion.Hizb(1), daily.portion)
        val hour = assertNotNull(daily.at)
        house.pass(hour - house.now)
        reciter.lives.ask(daily.id, StateAsk.Begin)
        reciter.lives.ask(daily.id, StateAsk.End())
        val next = reciter.known().lives.single { it.reciter.id == Cast.otherReciter.id }
        assertNotEquals(daily.id, next.id)
        assertEquals(hour + 1.days, next.at)
        assertEquals(Portion.Hizb(2), next.portion)
        assertEquals(Phase.Scheduled, next.phase)
    }

    @Test
    fun `a slow service keeps a request waiting and what is under way is shown while it waits`() = runTest {
        val house = StandInHouse()
        val phone = house.phone("phone").holds(Cast.sara.identity)
        house.slow = 3.seconds
        val began = currentTime
        val signingIn = async { phone.session.signIn(SignInProvider.Google) }
        advanceTimeBy(2.seconds)
        assertEquals(SessionState.SigningIn(SignInProvider.Google), phone.session.state.value)
        assertNotNull(signingIn.await().valueOrNull())
        assertEquals(3.seconds.inWholeMilliseconds, currentTime - began)
        assertIs<SessionState.SignedIn>(phone.session.state.value)

        house.script.stepTo(LiveScript.BEGINS)
        val entering = async { phone.lives.ask(house.scriptedLive, PresenceAsk.Enter()) }
        advanceTimeBy(1.seconds)
        assertEquals(LiveLink.Joining(house.scriptedLive), phone.lives.state.value)
        val asking = async { phone.voice.ask(VoiceRoom.OfLive(house.scriptedLive)) }
        runCurrent()
        assertEquals(PassState.Asking(VoiceRoom.OfLive(house.scriptedLive)), phone.voice.state.value)
        entering.await()
        assertIs<LiveLink.In>(phone.lives.state.value)
        assertNotNull(asking.await().valueOrNull())

        // A request given up half-way leaves the phone as it was.
        phone.lives.ask(house.scriptedLive, PresenceAsk.Leave)
        val givenUp = launch { phone.lives.ask(house.scriptedLive, PresenceAsk.Enter()) }
        advanceTimeBy(1.seconds)
        givenUp.cancel()
        runCurrent()
        assertEquals(LiveLink.Out, phone.lives.state.value)
    }

    @Test
    fun `a phone that loses its connection is shown returning then lost and enters again`() = runTest {
        val house = StandInHouse()
        val numbers = LiveNumbers()
        // Two people the script has no part for, so each is in the live from this one phone.
        val phone = house.phone("huda").apply { signInAs(Cast.otherModerator) }
        val other = house.phone("anas").apply { signInAs(Cast.otherReciter) }
        house.script.stepTo(LiveScript.PEOPLE_ENTER)
        listOf(phone, other).forEach { it.lives.ask(house.scriptedLive, PresenceAsk.Enter(Way.Card)) }
        val everyone = other.view().listeners
        val toldToPhone = ArrayList<Notice>()
        val toldToOther = ArrayList<Notice>()
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(unconfined) { phone.lives.told.collect { toldToPhone += it } }
        backgroundScope.launch(unconfined) { other.lives.told.collect { toldToOther += it } }
        phone.dropConnection()
        val last = assertIs<LiveLink.Returning>(phone.lives.state.value).seen
        assertEquals(everyone, last.view.listeners)
        // What is told while it is away reaches the others and not this phone, and is not said to it again.
        house.script.stepTo(LiveScript.PLACE_SET)
        assertTrue(toldToOther.any { it is Notice.PlaceIs })
        assertTrue(toldToPhone.isEmpty())
        assertNull(assertIs<LiveLink.Returning>(phone.lives.state.value).seen.view.place, "the live as last seen")
        // While it tries, its person is still counted, every request of the phone fails as "no connection", and its
        // schedule says so with what it last knew.
        assertEquals(everyone, other.view().listeners)
        assertEquals(Answer.Failed(Cause.Offline), phone.lives.ask(house.scriptedLive, StageAsk.RaiseHand))
        assertEquals(Cause.Offline, assertIs<ScheduleState.Unknown>(phone.schedule.state.value).cause)
        assertNotNull(assertIs<ScheduleState.Unknown>(phone.schedule.state.value).last)
        house.pass(numbers.connectionGivesUpAfter - 1.seconds)
        phone.comeBack()
        assertIs<LiveLink.In>(phone.lives.state.value)
        assertFalse(phone.view().me.returning)
        assertTrue(toldToPhone.isEmpty())
        assertNotNull(phone.view().place, "the state it returns to is whole")
        assertIs<ScheduleState.Known>(phone.schedule.state.value)
        // Gone for longer than the phone tries: lost, and out of the count; entering again is the way back.
        phone.dropConnection()
        house.pass(numbers.connectionGivesUpAfter)
        assertEquals(LiveLink.Lost(house.scriptedLive, Cause.Lost), phone.lives.state.value)
        assertEquals(everyone - 1, other.view().listeners)
        phone.comeBack()
        assertEquals(LiveLink.Lost(house.scriptedLive, Cause.Lost), phone.lives.state.value)
        assertEquals(Answer.Done(Unit), phone.lives.ask(house.scriptedLive, PresenceAsk.Enter(Way.Card)))
        assertEquals(everyone, phone.view().listeners)
    }

    @Test
    fun `a phone that leaves while the service cannot be asked is a phone that dropped and enters again`() = runTest {
        val house = StandInHouse()
        val phone = house.phone("sara").apply { signInAs(Cast.sara) }
        house.script.stepTo(LiveScript.BEGINS)
        phone.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        house.failWith(Cause.Service)
        assertEquals(Answer.Failed(Cause.Service), phone.lives.ask(house.scriptedLive, PresenceAsk.Leave))
        assertEquals(LiveLink.Out, phone.lives.state.value)
        house.failWith(null)
        assertEquals(Answer.Done(Unit), phone.lives.ask(house.scriptedLive, PresenceAsk.Enter()))
    }

    @Test
    fun `deleting an account in the middle of a live takes its person out of it and the name from what they wrote`() =
        runTest {
            val house = StandInHouse()
            val sara = house.phone("sara").apply { signInAs(Cast.sara) }
            val nour = house.phone("nour").apply { signInAs(Cast.nour) }
            val owner = house.phone("owner").apply { signInAs(Cast.owner) }
            owner.house.setRole(Cast.sara.id, Role.Moderator)
            house.script.stepTo(LiveScript.BREAK)
            listOf(sara, nour).forEach { it.lives.ask(house.scriptedLive, PresenceAsk.Enter()) }
            sara.lives.ask(house.scriptedLive, ChatAsk.Write(MessageId("m1"), "سلام"))
            val before = nour.view().listeners
            assertEquals(Answer.Done(Unit), sara.session.deleteAccount())
            // Her phone listens on, as a visitor's does: one person left and one visitor came.
            assertEquals(before, nour.view().listeners)
            assertEquals(Role.Visitor, sara.view().me.role)
            val seen = assertIs<LiveLink.In>(nour.lives.state.value).seen
            assertEquals(Cast.sara.id, seen.view.messages.single().by)
            assertNull(seen.faces[Cast.sara.id], "a person whose account is gone has no face")
            // The record keeps its line, without the name.
            val line = assertNotNull(owner.house.state.value.record).first()
            assertEquals(Cast.sara.id, line.change.of)
            assertNull(line.of)
            assertNotNull(line.by)
            assertNull(house.accountOf(Cast.sara))
        }

    @Test
    fun `time kept by itself passes a tick at a time until it is stopped`() = runTest {
        val house = StandInHouse()
        val start = house.now
        val keeping = launch { house.keepTime(tick = 1.seconds) }
        advanceTimeBy(1.hours)
        runCurrent()
        keeping.cancel()
        assertEquals(start + 1.hours, house.now)
        // The scripted live was announced for twenty minutes on and nobody began it: an hour after its hour it is
        // over, so at this moment it is still about to begin.
        assertEquals(Phase.AboutToBegin, house.phone("a").known().lives.first { it.id == house.scriptedLive }.phase)
    }

    @Test
    fun `a house can start with a request already sent which those who answer find and its person reads`() =
        runTest {
            val form = RequestForm(wouldRecite = "جزء عمّ", lookingFor = "أن أتلو لمن يستمع")
            val house = StandInHouse()
                .withRequest(Cast.nour, form, listOf("السلام عليكم", "وعليكم السلام", "متى؟"))
                .withRequest(Cast.layla, form)
                // The rules refuse a person who holds a role: nothing is forced.
                .withRequest(Cast.reciter, form)
            val owner = house.phone("owner").also { it.signInAs(Cast.owner) }
            val asked = assertNotNull(owner.requests.state.value.toAnswer)
            assertEquals(setOf(Cast.nour.id, Cast.layla.id), asked.map { it.person.id }.toSet())
            val nour = house.phone("nour").also { it.signInAs(Cast.nour) }
            val mine = assertNotNull(nour.requests.state.value.mine)
            assertEquals(RequestState.InConversation, mine.request.state)
            assertEquals(form, mine.form)
            assertEquals(listOf(true, false, true), mine.conversation.map { it.byThePerson })
            val layla = house.phone("layla").also { it.signInAs(Cast.layla) }
            assertEquals(RequestState.Sent, layla.requests.state.value.mine?.request?.state)
            // It is a request like any other: its person takes it back, and it is gone.
            assertEquals(Answer.Done(Unit), layla.requests.takeBack())
            assertEquals(listOf(Cast.nour.id), owner.requests.state.value.toAnswer?.map { it.person.id })
        }

    @Test
    fun `a live keeps the subjects it was opened with whatever the owner sets afterwards`() = runTest {
        val house = StandInHouse()
        val owner = house.phone("owner").also { it.signInAs(Cast.owner) }
        val listener = house.phone("listener").also { it.signInAs(Cast.sara) }
        house.script.stepTo(LiveScript.PEOPLE_ENTER)
        listener.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        val before = assertIs<LiveLink.In>(listener.lives.state.value).seen.subjects
        assertEquals(listOf("معنى كلمة", "في التلاوة"), before.map { it.name })
        // The owner renames one, removes none, and adds one: "a change shows from the next live".
        val read = assertNotNull(owner.house.state.value.subjects)
        val drafts = read.map { SubjectDraft(it.id, it.name, it.about) }
        val to = listOf(drafts.first().copy(name = "شرح كلمات")) + drafts.drop(1) + SubjectDraft(null, "آيات متصلة", "")
        assertIs<Answer.Done<*>>(owner.house.setSubjects(read, to))
        assertEquals(before, assertIs<LiveLink.In>(listener.lives.state.value).seen.subjects)
        // The next live an owner sets is opened with the subjects as they are now.
        val at = house.now + 3.hours
        val plan =
            Plan("تلاوة", Portion.Hizb(1), LocalDay((at.ms / 86_400_000).toInt()), ((at.ms / 60_000) % 1440).toInt())
        val live = assertIs<Answer.Done<LiveId>>(owner.schedule.set(plan, at)).value
        assertEquals(3, house.ledger.lives.getValue(live).subjects.size)
    }

    @Test
    fun `an account that is deleted is named by no part and its lines of the record stay without its name`() = runTest {
        val house = StandInHouse()
        val owner = house.phone("owner").also { it.signInAs(Cast.owner) }
        val sara = house.phone("sara").also { it.signInAs(Cast.sara) }
        val part = assertNotNull(owner.house.state.value.parts).first().id
        assertIs<Answer.Done<*>>(owner.house.setPart(part, PartAccess.Closed))
        assertIs<Answer.Done<*>>(owner.house.setPartFor(part, Cast.sara.id, open = true))
        assertTrue(part in sara.house.state.value.open.orEmpty())
        assertIs<Answer.Done<*>>(sara.session.deleteAccount())
        assertEquals(PartAccess.Chosen(emptySet()), assertNotNull(owner.house.state.value.parts).first().access)
        val line = assertNotNull(owner.house.state.value.opened).first()
        assertEquals(Cast.sara.id, line.change.of)
        assertNull(line.of, "the line stays, and the name does not")
        assertEquals(Cast.owner.id, line.by?.id)
    }
}
