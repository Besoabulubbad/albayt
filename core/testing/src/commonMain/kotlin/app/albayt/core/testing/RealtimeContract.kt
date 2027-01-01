package app.albayt.core.testing

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.AnnouncementRules
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.Notice
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.SubjectRules
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.live.Way
import app.albayt.core.live.announcementRefusal
import app.albayt.core.live.changeRole
import app.albayt.core.live.houseRefusal
import app.albayt.core.live.names
import app.albayt.core.live.subjectsRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.refusalOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The people a house must hold for the seam's contract to be asked of it. */
enum class Who {
    TopOwner,
    Owner,
    SeniorModerator,
    Moderator,
    Reciter,

    /** Three members, who hold no role and have no request to recite. The first has a full name and an email. */
    Member,
    OtherMember,
    ThirdMember,

    /** Nobody is signed in on this phone, and whoever signs in on it has no account yet. */
    Newcomer,

    /** Nobody is signed in on this phone, and nobody can: the provider's sheet is closed. */
    Visitor,
}

/**
 * The areas of the seam (docs/specs/realtime.md, "The areas"). A service is built an area at a time: a house says
 * which it has something real behind ([ContractWorld.areas]), and is held to every promise that speaks of those
 * alone.
 */
enum class Area { Session, Account, House, Schedule, Requests, Lives, Voice }

/**
 * A house to ask the contract of: one behind any implementation of the seam (docs/specs/realtime.md, "The
 * contract"). The stand-in gives one, and so does each real side of the seam, over its own test house.
 */
interface ContractWorld {
    /**
     * The areas this house has something real behind: all of them, unless it says otherwise. The others are
     * answered as a build with no service answers them, and no promise that needs one of them is asked of it.
     */
    val areas: Set<Area> get() = Area.entries.toSet()

    /** The causes this house's service can be made to fail with ([failWith]): all nine, unless it says otherwise. */
    val causes: Set<Cause> get() = Cause.entries.toSet()

    /**
     * Whether a phone nobody is signed in on is told anything by this house's service: it is, unless the house says
     * otherwise. A side of the seam that asks the service nothing for a person who has not signed in (ADR 0057)
     * says no, and such a phone is then held to being told of nothing, where the contract would have it told what
     * is open for everyone.
     */
    val tellsVisitors: Boolean get() = true

    /**
     * A phone nothing else uses, with [who] signed in on it; signed out for a newcomer and a visitor. The house's
     * reciters live on the world's own clock: the day and the minute of a plan they set are read there.
     */
    suspend fun phone(who: Who): Realtime

    /** Time passes in the house. */
    suspend fun pass(time: Duration)

    /** The service cannot be asked, for [cause]; null mends it. */
    suspend fun failWith(cause: Cause?)
}

/**
 * One promise of the seam, and the check that holds an implementation to it. [needs] are the areas it cannot be
 * checked without; what it says of any other area it says only where the house has that area ([ContractCheck.has]).
 */
class Promise(val name: String, val needs: Set<Area> = emptySet(), val check: suspend ContractCheck.() -> Unit)

private fun List<Promise>.needing(areas: Set<Area>): List<Promise> =
    map { Promise(it.name, it.needs + areas, it.check) }

private val OWN = setOf(Area.Session, Area.Account)

/** A live is set in the schedule and begun by its reciter. */
private val ON_AIR = OWN + Area.Schedule + Area.Lives

/** A promise being checked: a house of its own, and the test it runs in. */
class ContractCheck(private val world: ContractWorld, private val test: TestScope) : ContractWorld by world {

    /** Whether the house has something real behind [area]. */
    fun has(area: Area): Boolean = area in world.areas

    /** Every value [flow] gives from now on, as it gives it. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> watch(flow: Flow<T>): List<T> {
        val seen = ArrayList<T>()
        test.backgroundScope.launch(UnconfinedTestDispatcher(test.testScheduler)) { flow.collect { seen += it } }
        return seen
    }
}

/**
 * The contract of the seam everything that talks to a server goes through: what every implementation of
 * [Realtime] must do, as one suite. It speaks only the seam's own interfaces and the rules of `:core:live`, which
 * are its oracle wherever a refusal is the rules' to give.
 *
 * It is a list of named promises and not a class of tests, so that the module of any implementation can run it:
 * `RealtimeContract.failures(...)` in one test of its own.
 */
object RealtimeContract {

    val promises: List<Promise> =
        sessionPromises.needing(OWN) +
            accountPromises.needing(OWN) +
            housePromises.needing(OWN + Area.House) +
            schedulePromises.needing(OWN + Area.Schedule) +
            onAirPromises.needing(ON_AIR) +
            unreachablePromises.needing(OWN) +
            requestPromises.needing(OWN + Area.Requests) +
            livePromises.needing(ON_AIR)

    /** The promises a house with [areas] is held to: those that need nothing it does not have. */
    fun askedOf(areas: Set<Area>): List<Promise> = promises.filter { areas.containsAll(it.needs) }

    /**
     * Checks every promise the house is held to ([askedOf]), each over a house of its own, and names the ones that
     * do not hold with why.
     */
    suspend fun failures(test: TestScope, world: () -> ContractWorld): List<String> = promises.mapNotNull { promise ->
        try {
            val house = world()
            if (house.areas.containsAll(promise.needs)) promise.check(ContractCheck(house, test))
            null
        } catch (broken: AssertionError) {
            "${promise.name}: ${broken.message}"
        } catch (broken: IllegalStateException) {
            "${promise.name}: ${broken.message}"
        }
    }
}

// What the checks share.

private fun Realtime.me(): Account = assertNotNull(account.state.value.account, "nobody is signed in on this phone")

private fun Realtime.seen(): SeenLive = when (val link = lives.state.value) {
    is LiveLink.In -> link.seen
    else -> fail("the phone is not in a live: $link")
}

private fun <T> Answer<T, *>.done(): T = when (this) {
    is Answer.Done -> value
    is Answer.Refused -> fail("refused: $why")
    is Answer.Failed -> fail("failed: $cause")
}

private fun Realtime.known(): ScheduleState.Known = assertIs<ScheduleState.Known>(schedule.state.value)

/**
 * Whoever listens from the card with no account, where this house tells such a phone anything. Where it does not
 * ([ContractWorld.tellsVisitors]), someone signed in listens in their place, since a phone nobody is signed in on is
 * in no live there.
 */
private suspend fun ContractCheck.listenerOfTheCard(): Realtime =
    phone(if (tellsVisitors) Who.Visitor else Who.ThirdMember)

/** A live set by [reciter] to begin now, and begun. */
private suspend fun begun(reciter: Realtime): LiveId {
    val live = reciter.schedule.set(PLAN, at = null).done()
    reciter.lives.ask(live, StateAsk.Begin).done()
    return live
}

private val PLAN = Plan("تلاوة", Portion.Hizb(1), LocalDay(0), minute = 0)

private const val MINUTE_MS = 60_000L
private const val DAY_MS = 24 * 60 * MINUTE_MS

/** This moment's own minute: a live's hour is a minute of a day. */
private fun Moment.onTheMinute(): Moment = Moment(ms - ms % MINUTE_MS)

/**
 * [plan] for [at]: its day and minute are that moment's on the world's own clock, which is where the reciters of
 * every house the contract is asked of live ([ContractWorld]). A service that works the hour out itself, from the
 * plan and its reciter's time zone, then arrives at [at].
 */
private fun planFor(at: Moment, plan: Plan = PLAN): Plan =
    plan.copy(day = LocalDay((at.ms / DAY_MS).toInt()), minute = ((at.ms % DAY_MS) / MINUTE_MS).toInt())
private val AYAH = Ayah(1, 1)
private val FORM = RequestForm(
    wouldRecite = "جزء كل أسبوع",
    lookingFor = "أن أقرأ لمن يستمع",
    recitedBefore = "في المسجد",
    suitableTimes = "مساء الجمعة",
    timeZone = "Asia/Amman",
)
private val SIGNED_IN = Who.entries - Who.Newcomer - Who.Visitor

private val sessionPromises = listOf(
    Promise("a phone starts signed out, with the ways in its build has, and nothing of an account") {
        val phone = phone(Who.Visitor)
        val state = assertIs<SessionState.SignedOut>(phone.session.state.value)
        assertTrue(state.offered.isNotEmpty(), "a house with a service offers a way in")
        assertNull(phone.account.state.value.account)
        assertNull(phone.requests.state.value.mine)
        assertNull(phone.house.state.value.record)
    },
    Promise("a first sign-in goes through signing in to a new account with no name yet") {
        val phone = phone(Who.Newcomer)
        val states = watch(phone.session.state)
        val with = assertIs<SessionState.SignedOut>(phone.session.state.value).offered.first()
        val account = phone.session.signIn(with).done()
        assertEquals(
            listOf("SignedOut", "SigningIn", "SignedIn"),
            states.map { it::class.simpleName },
            "the states a sign-in goes through",
        )
        assertEquals(SessionState.SigningIn(with), states[1])
        assertNull(account.name, "the name is chosen by the person, after")
        assertNull(account.picture)
        assertEquals(Role.Member, account.role)
        assertTrue(account.number.wellFormed, "eight digits, not beginning with zero: ${account.number}")
        assertEquals(account, assertIs<SessionState.SignedIn>(phone.session.state.value).account)
        assertEquals(account, phone.account.state.value.account)
    },
    Promise("a sheet that was closed signs nobody in, and says so as its own answer") {
        val phone = phone(Who.Visitor)
        val with = assertIs<SessionState.SignedOut>(phone.session.state.value).offered.first()
        assertEquals(SessionRefusal.Cancelled, phone.session.signIn(with).refusalOrNull())
        assertIs<SessionState.SignedOut>(phone.session.state.value)
    },
    Promise("signing in twice and signing out twice are refused, each with its reason") {
        val phone = phone(Who.Member)
        assertEquals(
            SessionRefusal.AlreadySignedIn,
            phone.session.signIn(SignInProvider.Google).refusalOrNull(),
        )
        phone.session.signOut().done()
        assertEquals(SessionRefusal.NotSignedIn, phone.session.signOut().refusalOrNull())
    },
    Promise("signing out leaves nothing of the account on the phone") {
        val phone = phone(Who.Owner)
        if (has(Area.House)) assertNotNull(phone.house.state.value.record, "an owner reads the record")
        phone.session.signOut().done()
        assertIs<SessionState.SignedOut>(phone.session.state.value)
        assertNull(phone.account.state.value.account)
        assertNull(phone.house.state.value.record)
        assertFalse(phone.house.state.value.browses)
        assertNull(phone.requests.state.value.toAnswer)
    },
    Promise("an owner's account is not deleted from the app, and a visitor has none to delete") {
        for (who in listOf(Who.Owner, Who.TopOwner)) {
            val phone = phone(who)
            assertEquals(AccountRefusal.AnOwnerStays, phone.session.deleteAccount().refusalOrNull(), "$who")
            assertIs<SessionState.SignedIn>(phone.session.state.value)
        }
        assertEquals(AccountRefusal.NeedsAccount, phone(Who.Visitor).session.deleteAccount().refusalOrNull())
    },
    Promise("a deleted account is gone at once: signed out, found by nobody, its request gone") {
        val member = phone(Who.Member)
        val owner = if (has(Area.House)) phone(Who.Owner) else null
        val number = member.me().number
        if (has(Area.Requests)) {
            member.requests.begin().done()
            member.requests.send().done()
        }
        if (owner != null) assertEquals(1, owner.house.find(number.digits).done().size)
        member.session.deleteAccount().done()
        assertIs<SessionState.SignedOut>(member.session.state.value)
        assertNull(member.account.state.value.account)
        // Nothing is left to ask as: the phone is a visitor's.
        assertEquals(SessionRefusal.NotSignedIn, member.session.signOut().refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, member.account.setName("سلمى").refusalOrNull())
        if (owner != null) {
            assertTrue(owner.house.find(number.digits).done().isEmpty())
            assertTrue(owner.requests.state.value.toAnswer.orEmpty().isEmpty())
        }
    },
)

private val accountPromises = listOf(
    Promise("a name is kept as the rules keep it, and one they refuse changes nothing") {
        val phone = phone(Who.Member)
        val before = phone.me()
        assertEquals("سلمى", phone.account.setName("  سلمى  ").done().name)
        assertEquals("سلمى", phone.me().name)
        assertEquals("سلمى", assertIs<SessionState.SignedIn>(phone.session.state.value).account.name)
        assertEquals(AccountRefusal.NameTooShort, phone.account.setName(" س ").refusalOrNull())
        assertEquals(AccountRefusal.NameTooLong, phone.account.setName("س".repeat(31)).refusalOrNull())
        assertEquals(before.copy(name = "سلمى"), phone.me(), "nothing but the name changed")
    },
    Promise("a picture is one of the thirty-six or none, and the account number never changes") {
        val phone = phone(Who.Member)
        val number = phone.me().number
        assertEquals(36, phone.account.setPicture(36).done().picture)
        assertEquals(AccountRefusal.NoSuchPicture, phone.account.setPicture(37).refusalOrNull())
        assertEquals(AccountRefusal.NoSuchPicture, phone.account.setPicture(0).refusalOrNull())
        assertEquals(36, phone.me().picture)
        assertNull(phone.account.setPicture(null).done().picture)
        assertEquals(number, phone.me().number)
    },
    Promise("signed out, everything asked of an account needs one") {
        val phone = phone(Who.Visitor)
        assertEquals(AccountRefusal.NeedsAccount, phone.account.setName("سلمى").refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, phone.account.setPicture(1).refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, phone.account.unblock(PersonId("nobody")).refusalOrNull())
    },
)

private val housePromises = listOf(
    Promise("the list, the finding, the record and the parts are given to the roles the rules name") {
        for (who in Who.entries - Who.Newcomer) {
            val phone = phone(who)
            val role = phone.account.state.value.account?.role ?: Role.Visitor
            assertEquals(houseRefusal(role, HouseAsk.Browse), phone.house.everyone().refusalOrNull(), "$who browses")
            assertEquals(houseRefusal(role, HouseAsk.Find), phone.house.find("x").refusalOrNull(), "$who finds")
            val state = phone.house.state.value
            assertEquals(houseRefusal(role, HouseAsk.Browse) == null, state.browses, "$who is shown the list")
            assertEquals(houseRefusal(role, HouseAsk.Find) == null, state.finds, "$who is shown the search")
            assertEquals(houseRefusal(role, HouseAsk.ReadRecord) == null, state.record != null, "$who and the record")
            assertEquals(houseRefusal(role, HouseAsk.ReadParts) == null, state.parts != null, "$who and the parts")
            assertEquals(houseRefusal(role, HouseAsk.ReadRecord) == null, state.opened != null, "$who, a part's lines")
            assertEquals(houseRefusal(role, HouseAsk.ReadSubjects) == null, state.subjects != null, "$who, subjects")
            assertEquals(
                houseRefusal(role, HouseAsk.ReadAnnouncement) == null,
                state.announcement != null,
                "$who and the announcement as it is kept",
            )
            // Asking again is anyone's who is signed in: it gives nobody anything their role does not hold.
            assertEquals(
                HouseRefusal.NeedsAccount.takeIf { !role.signedIn },
                phone.house.refresh().refusalOrNull(),
                "$who asks again",
            )
        }
    },
    Promise("a person is found by name and by account number, and shown as the finder's role may see them") {
        val member = phone(Who.Member).me()
        val owner = phone(Who.Owner)
        val senior = phone(Who.SeniorModerator)
        val byNumber = owner.house.find(member.number.digits).done().single()
        assertEquals(member.face, byNumber.face)
        assertEquals(member.since, byNumber.since)
        assertNotNull(byNumber.email, "an owner sees the email")
        assertNotNull(byNumber.fullName)
        assertTrue(owner.house.find(assertNotNull(member.name)).done().any { it.face.id == member.id })
        // The whole email finds; a part of it does not.
        val email = assertNotNull(byNumber.email)
        assertEquals(member.id, owner.house.find(email).done().single().face.id)
        assertTrue(owner.house.find(email.substringBefore('@') + "@").done().isEmpty())
        val asSenior = senior.house.find(member.number.digits).done().single()
        assertNotNull(asSenior.fullName, "a «مشرف أول» sees the full name")
        assertNull(asSenior.email, "and never the email")
        assertTrue(owner.house.everyone().done().any { it.face.id == member.id })
        assertTrue(owner.house.find("   ").done().isEmpty())
    },
    Promise("the roles a person can be given are the ones the rules would give, for every pair of people") {
        val people = SIGNED_IN.associateWith { phone(it) }
        for ((who, phone) in people) {
            val by = phone.me().let { Holder(it.id, it.role) }
            if (houseRefusal(by.role, HouseAsk.Find) != null) continue
            for (other in people.values) {
                val of = other.me()
                val row = phone.house.find(of.number.digits).done().single()
                val expected = Role.entries.filter {
                    changeRole(by, Holder(of.id, of.role), it, at = Moment(0)) is RoleOutcome.Given
                }.toSet()
                assertEquals(expected, row.canBe, "$who, of a ${of.role}")
            }
        }
    },
    Promise("every change of role the rules refuse is refused with their reason, and changes nothing") {
        val people = SIGNED_IN.associateWith { phone(it) }
        val before = people.mapValues { it.value.me() }
        for ((who, phone) in people + (Who.Visitor to phone(Who.Visitor))) {
            val mine = phone.account.state.value.account
            val by = Holder(mine?.id ?: PersonId("nobody"), mine?.role ?: Role.Visitor)
            for (of in before.values) {
                for (to in Role.entries) {
                    val ruled = changeRole(by, Holder(of.id, of.role), to, at = Moment(0))
                    val refusal = (ruled as? RoleOutcome.Refused)?.why ?: continue
                    assertEquals(
                        refusal,
                        phone.house.setRole(of.id, to).refusalOrNull(),
                        "$who asks a ${of.role} be $to",
                    )
                }
            }
        }
        assertEquals(before, people.mapValues { it.value.me() })
        assertEquals(
            RoleRefusal.NeedsAccount,
            people.getValue(Who.Owner).house.setRole(PersonId("nobody"), Role.Reciter).refusalOrNull(),
        )
    },
    Promise("a role given is the person's at once, and is the first line of the record") {
        val owner = phone(Who.Owner)
        val member = phone(Who.Member)
        val change = owner.house.setRole(member.me().id, Role.Moderator).done()
        assertEquals(Role.Member, change.from)
        assertEquals(Role.Moderator, change.to)
        assertEquals(owner.me().id, change.by)
        assertEquals(Role.Moderator, member.me().role)
        assertEquals(Role.Moderator, assertIs<SessionState.SignedIn>(member.session.state.value).account.role)
        val line = assertNotNull(owner.house.state.value.record).first()
        assertEquals(change, line.change)
        assertEquals(owner.me().face, line.by)
        assertEquals(member.me().face, line.of)
        // Taking it away is making the person a member, and is written too.
        val taken = owner.house.setRole(member.me().id, Role.Member).done()
        assertEquals(Role.Member, member.me().role)
        assertEquals(listOf(taken, change), assertNotNull(owner.house.state.value.record).take(2).map { it.change })
    },
    Promise("a part is open for nobody, for the people named, or for everyone, as an owner sets it") {
        val owner = phone(Who.Owner)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val visitor = phone(Who.Visitor)
        val part = assertNotNull(owner.house.state.value.parts, "an owner reads the parts").first().id
        owner.house.setPart(part, PartAccess.Chosen(setOf(member.me().id))).done()
        assertTrue(part in member.house.state.value.open.orEmpty())
        assertFalse(part in other.house.state.value.open.orEmpty())
        assertFalse(part in visitor.house.state.value.open.orEmpty(), "open for chosen people needs their account")
        owner.house.setPart(part, PartAccess.Everyone).done()
        assertTrue(listOf(member, other).all { part in it.house.state.value.open.orEmpty() })
        // "Everyone, signed in or not": a phone nobody is signed in on has it too, where its side of the seam asks
        // the service anything for such a phone; where it asks nothing, it is told of nothing.
        assertEquals(tellsVisitors, part in visitor.house.state.value.open.orEmpty(), "a visitor's phone")
        owner.house.setPart(part, PartAccess.Closed).done()
        assertTrue(listOf(owner, member, other, visitor).none { part in it.house.state.value.open.orEmpty() })
        assertEquals(PartAccess.Closed, assertNotNull(owner.house.state.value.parts).first { it.id == part }.access)
        // Refused, each with its reason.
        val everyone = PartAccess.Everyone
        assertEquals(HouseRefusal.NotForYourRole, member.house.setPart(part, everyone).refusalOrNull())
        assertEquals(
            HouseRefusal.NotForYourRole,
            phone(Who.SeniorModerator).house.setPart(part, everyone).refusalOrNull(),
        )
        assertEquals(HouseRefusal.NeedsAccount, visitor.house.setPart(part, everyone).refusalOrNull())
        assertEquals(HouseRefusal.NoSuchPart, owner.house.setPart(PartId("no-such-part"), everyone).refusalOrNull())
        val nobody = PartAccess.Chosen(setOf(PersonId("nobody")))
        assertEquals(HouseRefusal.NoSuchPerson, owner.house.setPart(part, nobody).refusalOrNull())
    },
    Promise("one person's switch opens a part for them and for no other, and each change is a line of the record") {
        val owner = phone(Who.Owner)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val part = assertNotNull(owner.house.state.value.parts).first().id
        fun access() = assertNotNull(owner.house.state.value.parts).first { it.id == part }.access
        fun steps() = assertNotNull(owner.house.state.value.opened).map { it.change.step }
        // From a closed part, whatever the house began with.
        owner.house.setPart(part, PartAccess.Closed).done()
        val before = steps().size
        // Open for everyone, there is nothing to choose for one person.
        owner.house.setPart(part, PartAccess.Everyone).done()
        assertEquals(
            HouseRefusal.OpenForEveryone,
            owner.house.setPartFor(part, member.me().id, open = true).refusalOrNull(),
        )
        owner.house.setPart(part, PartAccess.Closed).done()
        // On a closed part the switch opens it for that person alone.
        owner.house.setPartFor(part, member.me().id, open = true).done()
        assertEquals(PartAccess.Chosen(setOf(member.me().id)), access())
        assertTrue(part in member.house.state.value.open.orEmpty())
        assertFalse(part in other.house.state.value.open.orEmpty())
        owner.house.setPartFor(part, other.me().id, open = true).done()
        assertTrue(listOf(member, other).all { part in it.house.state.value.open.orEmpty() })
        assertEquals(
            setOf(member.me().face, other.me().face),
            owner.house.chosen(part).done().map { it.face }.toSet(),
        )
        // The newest line is the first, and says who did what for whom.
        val line = assertNotNull(owner.house.state.value.opened).first()
        assertEquals(PartStep.OpenedForOne, line.change.step)
        assertEquals(part, line.change.part)
        assertEquals(owner.me().face, line.by)
        assertEquals(other.me().face, line.of)
        // What is so already is done, and writes nothing.
        val written = steps().size
        owner.house.setPartFor(part, other.me().id, open = true).done()
        owner.house.setPart(part, access()).done()
        // "For people", with nobody named, keeps those another owner's page has named meanwhile.
        owner.house.setPart(part, PartAccess.Chosen(emptySet())).done()
        assertEquals(PartAccess.Chosen(setOf(member.me().id, other.me().id)), access())
        assertEquals(written, steps().size)
        // One switch off leaves the other person as they were; the last one off leaves a part for nobody named.
        owner.house.setPartFor(part, member.me().id, open = false).done()
        assertFalse(part in member.house.state.value.open.orEmpty())
        assertTrue(part in other.house.state.value.open.orEmpty())
        owner.house.setPartFor(part, other.me().id, open = false).done()
        assertEquals(PartAccess.Chosen(emptySet()), access())
        assertTrue(owner.house.chosen(part).done().isEmpty())
        assertEquals(
            listOf(
                PartStep.ClosedForOne,
                PartStep.ClosedForOne,
                PartStep.OpenedForOne,
                PartStep.OpenedForOne,
                PartStep.Closed,
                PartStep.ForEveryone,
            ),
            steps().dropLast(before),
        )
        // Refused, each with its reason, and nothing of anyone is given to a person who may not read it.
        val nobody = PersonId("nobody")
        assertEquals(HouseRefusal.NoSuchPerson, owner.house.setPartFor(part, nobody, open = true).refusalOrNull())
        assertEquals(
            HouseRefusal.NoSuchPart,
            owner.house.setPartFor(PartId("no-such-part"), member.me().id, open = true).refusalOrNull(),
        )
        assertEquals(HouseRefusal.NoSuchPart, owner.house.chosen(PartId("no-such-part")).refusalOrNull())
        for (who in listOf(Who.Member, Who.Moderator, Who.Reciter, Who.SeniorModerator, Who.Visitor)) {
            val phone = phone(who)
            val expected = if (who == Who.Visitor) HouseRefusal.NeedsAccount else HouseRefusal.NotForYourRole
            assertEquals(expected, phone.house.setPartFor(part, other.me().id, true).refusalOrNull(), "$who")
            assertEquals(expected, phone.house.chosen(part).refusalOrNull(), "$who reads who is chosen")
        }
        assertEquals(PartAccess.Chosen(emptySet()), access())
    },
    Promise("the question subjects are an owner's to set, two to six, and nothing is written over another's change") {
        val owner = phone(Who.Owner)
        val top = phone(Who.TopOwner)
        val read = assertNotNull(owner.house.state.value.subjects)
        assertTrue(read.size in SubjectRules.FEWEST..SubjectRules.MOST, "a house begins with subjects")
        val drafts = read.map { SubjectDraft(it.id, it.name, it.about) }
        // Added: kept as the rules keep it, at the place asked, with an id of the service's own.
        val added = owner.house.setSubjects(read, drafts + SubjectDraft(null, "  موضوع جديد ", " في  المعنى ")).done()
        assertEquals(read, added.dropLast(1))
        assertEquals("موضوع جديد" to "في المعنى", added.last().let { it.name to it.about })
        assertFalse(added.last().id in read.map { it.id })
        assertEquals(added, owner.house.state.value.subjects)
        assertEquals(added, top.house.state.value.subjects, "every owner reads them")
        // Renamed and reordered, a subject keeps its id.
        val moved = added.reversed().map { SubjectDraft(it.id, it.name, it.about) }
        val renamed = listOf(moved.first().copy(name = "موضوع آخر")) + moved.drop(1)
        val now = top.house.setSubjects(added, renamed).done()
        assertEquals(added.reversed().map { it.id }, now.map { it.id })
        assertEquals("موضوع آخر", now.first().name)
        // The first owner's page still shows the list before: nothing of the other's change is written over.
        assertEquals(
            SubjectsRefusal.ChangedElsewhere,
            owner.house.setSubjects(added, drafts).refusalOrNull(),
        )
        assertEquals(now, top.house.state.value.subjects)
        // Every list the rules refuse is refused with their reason, and changes nothing.
        val kept = now.map { SubjectDraft(it.id, it.name, it.about) }
        val refused = listOf(
            kept.take(1),
            kept + (1..SubjectRules.MOST).map { SubjectDraft(null, "موضوع $it", "") },
            kept + SubjectDraft(null, " ", ""),
            kept + SubjectDraft(null, "س".repeat(SubjectRules.LONGEST_NAME + 1), ""),
            kept + SubjectDraft(null, "جديد", "س".repeat(SubjectRules.LONGEST_ABOUT + 1)),
            kept + SubjectDraft(null, kept.first().name, ""),
            kept + kept.first(),
            kept + SubjectDraft(SubjectId("no-such-subject"), "غريب", ""),
        )
        for (to in refused) {
            val ruled = assertNotNull(subjectsRefusal(Role.Owner, now, now, to), "$to")
            assertEquals(ruled, top.house.setSubjects(now, to).refusalOrNull(), "$to")
        }
        assertEquals(now, top.house.state.value.subjects)
        // Removed, down to two and no further.
        val two = top.house.setSubjects(now, kept.take(2)).done()
        assertEquals(now.take(2), two)
        for (who in listOf(Who.Member, Who.Moderator, Who.Reciter, Who.SeniorModerator, Who.Visitor)) {
            val phone = phone(who)
            val expected = if (who == Who.Visitor) SubjectsRefusal.NeedsAccount else SubjectsRefusal.NotForYourRole
            assertEquals(expected, phone.house.setSubjects(two, kept).refusalOrNull(), "$who")
            assertNull(phone.house.state.value.subjects, "$who is not shown what the owner sets")
        }
        assertEquals(two, top.house.state.value.subjects)
    },
    Promise("the announcement line is an owner's to write, and others are shown it only while it is on") {
        val owner = phone(Who.Owner)
        val member = phone(Who.Member)
        assertNull(member.house.state.value.line, "nothing is announced until an owner says so")
        assertNull(member.house.state.value.announcement)
        val written = owner.house.setAnnouncement("  بث جديد غدا\nبعد الفجر ", shown = true).done()
        assertEquals(Announcement("بث جديد غدا بعد الفجر", shown = true), written)
        assertEquals(written, owner.house.state.value.announcement)
        assertEquals("بث جديد غدا بعد الفجر", owner.house.state.value.line)
        assertEquals("بث جديد غدا بعد الفجر", member.house.state.value.line)
        assertNull(member.house.state.value.announcement, "how it is kept is the owners' to read")
        // Hidden, it keeps its words for the owner, and nobody is shown it.
        assertEquals(written.copy(shown = false), owner.house.setAnnouncement(written.text, shown = false).done())
        assertNull(member.house.state.value.line)
        assertNull(owner.house.state.value.line)
        assertEquals(written.copy(shown = false), owner.house.state.value.announcement)
        // Every line the rules refuse is refused with their reason, and changes nothing.
        val refused = listOf(
            "س".repeat(AnnouncementRules.LONGEST + 1) to false,
            "انظر https://example.com" to false,
            "example.com" to true,
            "   " to true,
        )
        for ((text, shown) in refused) {
            val ruled = assertNotNull(announcementRefusal(Role.Owner, text, shown), text)
            assertEquals(ruled, owner.house.setAnnouncement(text, shown).refusalOrNull(), text)
        }
        assertEquals(written.copy(shown = false), owner.house.state.value.announcement)
        for (who in listOf(Who.Member, Who.Moderator, Who.Reciter, Who.SeniorModerator, Who.Visitor)) {
            val expected =
                if (who == Who.Visitor) AnnouncementRefusal.NeedsAccount else AnnouncementRefusal.NotForYourRole
            assertEquals(expected, phone(who).house.setAnnouncement("سطر", shown = true).refusalOrNull(), "$who")
        }
        assertNull(member.house.state.value.line)
    },
    Promise("the line is sent to the phones by an owner's own press, once for the same words and one a day") {
        val owner = phone(Who.Owner)
        val line = owner.house.setAnnouncement("بث جديد غدا", shown = true).done()
        assertFalse(line.told, "writing a line tells nobody")
        for (who in listOf(Who.Member, Who.Moderator, Who.Reciter, Who.SeniorModerator, Who.Visitor)) {
            val expected = if (who == Who.Visitor) TellingRefusal.NeedsAccount else TellingRefusal.NotForYourRole
            assertEquals(expected, phone(who).house.tellLine(line.text).refusalOrNull(), "$who")
        }
        assertEquals(TellingRefusal.ChangedElsewhere, owner.house.tellLine("غيره").refusalOrNull())
        val sent = owner.house.tellLine(line.text).done()
        val at = assertNotNull(sent.lastSent, "when it was sent is said")
        assertEquals(line.copy(told = true, lastSent = at), sent)
        assertEquals(sent, owner.house.state.value.announcement)
        assertEquals(TellingRefusal.ToldAlready, owner.house.tellLine(line.text).refusalOrNull())
        // Another line is not the one that was sent, and waits its day; the same words again are.
        val other = owner.house.setAnnouncement("بث جديد الليلة", shown = true).done()
        assertFalse(other.told)
        assertEquals(at, other.lastSent, "its day is counted from the one that was sent")
        assertEquals(TellingRefusal.TooSoon, owner.house.tellLine(other.text).refusalOrNull())
        val hidden = owner.house.setAnnouncement(line.text, shown = false).done()
        assertEquals(sent.copy(shown = false), hidden)
        assertEquals(TellingRefusal.NotShown, owner.house.tellLine(line.text).refusalOrNull())
    },
)

private val schedulePromises = listOf(
    Promise("a live a reciter sets is on the schedule of everyone who is told of it, and a reminder is its person's") {
        val reciter = phone(Who.Reciter)
        val visitor = phone(Who.Visitor)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val at = (reciter.known().asOf + 3.hours).onTheMinute()
        val live = reciter.schedule.set(planFor(at), at).done()
        val card = member.known().lives.first { it.id == live }
        assertEquals(PLAN.title, card.title)
        assertEquals(PLAN.portion, card.portion)
        assertEquals(PLAN.repeat, card.repeat)
        assertEquals(reciter.me().face, card.reciter)
        assertEquals(at, card.at)
        assertEquals(Phase.Scheduled, card.phase)
        assertFalse(card.reminded)
        // A reminder is its person's, kept with their account: on each of their phones, and on nobody else's.
        member.schedule.remind(live, on = true).done()
        assertTrue(member.known().lives.first { it.id == live }.reminded)
        assertFalse(other.known().lives.first { it.id == live }.reminded)
        assertFalse(reciter.known().lives.first { it.id == live }.reminded)
        member.schedule.remind(live, on = true).done()
        member.schedule.remind(live, on = false).done()
        assertFalse(member.known().lives.first { it.id == live }.reminded)
        assertFalse(member.known().everyLive)
        member.schedule.tellOfEveryLive(true).done()
        assertTrue(member.known().everyLive)
        assertFalse(other.known().everyLive)
        member.schedule.tellOfEveryLive(false).done()
        assertFalse(member.known().everyLive)
        assertEquals(ScheduleRefusal.NoSuchLive, member.schedule.remind(LiveId("no-such-live"), true).refusalOrNull())
        // A visitor is refused a reminder, whether or not their phone is told the schedule: a reminder is sent to a
        // phone, and a phone's address is kept only with an account.
        assertEquals(ScheduleRefusal.NeedsAccount, visitor.schedule.remind(live, on = true).refusalOrNull())
        assertEquals(ScheduleRefusal.NeedsAccount, visitor.schedule.tellOfEveryLive(true).refusalOrNull())
        if (tellsVisitors) {
            assertFalse(visitor.known().lives.first { it.id == live }.reminded)
        } else {
            assertEquals(
                ScheduleState.NotHere,
                visitor.schedule.state.value,
                "a phone that asks nothing has no schedule",
            )
        }
    },
    Promise("a live is set by a reciter or an owner, who is then its reciter, and by nobody else") {
        assertEquals(Refusal.NeedsAccount, phone(Who.Visitor).schedule.set(PLAN, null).refusalOrNull())
        for (who in SIGNED_IN) {
            val phone = phone(who)
            val answer = phone.schedule.set(PLAN, null)
            if (phone.me().role.recites) {
                val live = answer.done()
                assertEquals(phone.me().face, phone.known().lives.first { it.id == live }.reciter, "$who")
                if (has(Area.Lives)) {
                    phone.lives.ask(live, StateAsk.Begin).done()
                    assertTrue(phone.seen().view.me.isReciter, "$who is the reciter of the live they set")
                    assertEquals(phone.me().role, phone.seen().view.me.role, "$who keeps the role they hold")
                }
            } else {
                assertEquals(Refusal.NotAReciter, answer.refusalOrNull(), "$who")
            }
        }
        // An hour that has passed is no hour to announce.
        val reciter = phone(Who.Reciter)
        val passed = (reciter.known().asOf - 1.hours).onTheMinute()
        assertEquals(Refusal.HourPassed, reciter.schedule.set(planFor(passed), passed).refusalOrNull())
    },
    Promise("a live that has not begun is changed and cancelled by whoever set it or an owner, and by nobody else") {
        val reciter = phone(Who.Reciter)
        val at = (reciter.known().asOf + 3.hours).onTheMinute()
        val live = reciter.schedule.set(planFor(at), at).done()
        val next = planFor(at + 1.hours, PLAN.copy(title = "تلاوة الليل", portion = Portion.Juz(2)))
        for (who in SIGNED_IN - Who.Reciter) {
            val phone = phone(who)
            if (phone.me().role.isOwner) continue
            assertEquals(Refusal.NotTheReciter, phone.schedule.change(live, next, at + 1.hours).refusalOrNull(), "$who")
            assertEquals(Refusal.NotTheReciter, phone.schedule.cancel(live).refusalOrNull(), "$who")
        }
        val visitor = phone(Who.Visitor)
        assertEquals(Refusal.NeedsAccount, visitor.schedule.change(live, next, at + 1.hours).refusalOrNull())
        assertEquals(Refusal.NeedsAccount, visitor.schedule.cancel(live).refusalOrNull())
        val member = phone(Who.Member)
        member.schedule.remind(live, on = true).done()
        // Its setter changes it: every phone has its new plan and hour, it is still his, and a reminder stays on it.
        reciter.schedule.change(live, next, at + 1.hours).done()
        val changed = member.known().lives.first { it.id == live }
        assertEquals(next.title, changed.title)
        assertEquals(next.portion, changed.portion)
        assertEquals(at + 1.hours, changed.at)
        assertEquals(reciter.me().face, changed.reciter)
        assertTrue(changed.reminded)
        val passed = (reciter.known().asOf - 1.hours).onTheMinute()
        assertEquals(Refusal.HourPassed, reciter.schedule.change(live, planFor(passed), passed).refusalOrNull())
        // An owner changes another person's live, and takes it off the schedule: then it is on nobody's.
        val owner = phone(Who.Owner)
        owner.schedule.change(live, planFor(at + 2.hours), at + 2.hours).done()
        assertEquals(at + 2.hours, reciter.known().lives.first { it.id == live }.at)
        owner.schedule.cancel(live).done()
        assertTrue(member.known().lives.none { it.id == live })
        assertTrue(reciter.known().lives.none { it.id == live })
        assertEquals(Refusal.LiveEnded, reciter.schedule.cancel(live).refusalOrNull())
        assertEquals(Refusal.LiveEnded, reciter.schedule.change(live, next, at + 1.hours).refusalOrNull())
        assertEquals(ScheduleRefusal.NoSuchLive, member.schedule.remind(live, on = true).refusalOrNull())
        // A live nobody began is over an hour after its hour, and is then on no schedule.
        val hour = (reciter.known().asOf + 1.hours + 5.minutes).onTheMinute()
        val left = reciter.schedule.set(planFor(hour), hour).done()
        pass(1.hours + 55.minutes)
        assertEquals(Phase.AboutToBegin, member.known().lives.first { it.id == left }.phase)
        pass(15.minutes)
        assertTrue(member.known().lives.none { it.id == left })
    },
)

/** What the schedule promises of a live that is on air, which needs a live to be begun. */
private val onAirPromises = listOf(
    Promise("the lives on air come first, and a live that began has nothing left to be reminded of") {
        val reciter = phone(Who.Reciter)
        val hour = (reciter.known().asOf + 3.hours).onTheMinute()
        val later = reciter.schedule.set(planFor(hour), hour).done()
        val live = begun(reciter)
        val lives = reciter.known().lives
        assertEquals(live, lives.first().id)
        assertEquals(Phase.Reciting, lives.first().phase)
        assertTrue(lives.indexOfFirst { it.id == later } > 0)
        assertEquals(ScheduleRefusal.AlreadyBegun, phone(Who.Member).schedule.remind(live, true).refusalOrNull())
        // Begun, it is ended and not changed or cancelled.
        assertEquals(Refusal.AlreadyBegun, reciter.schedule.cancel(live).refusalOrNull())
        // The schedule's hours are in their order.
        val hours = lives.filter { it.phase == Phase.Scheduled }.mapNotNull { it.at }
        assertEquals(hours.sorted(), hours)
        // Ended, it is on no card.
        reciter.lives.ask(live, StateAsk.End()).done()
        assertTrue(reciter.known().lives.none { it.id == live })
    },
)

private val unreachablePromises = listOf(
    Promise("a service that cannot be asked is said with its cause, by the schedule and by every request") {
        // Someone the provider's sheet would let in: what stops the sign-in is the service alone.
        val phone = phone(Who.Newcomer)
        val member = phone(Who.Member)
        // A live to ask about, set before the service is cut.
        if (has(Area.Schedule)) {
            val reciter = phone(Who.Reciter)
            val hour = (reciter.known().asOf + 3.hours).onTheMinute()
            reciter.schedule.set(planFor(hour), hour).done()
        }
        val known = if (has(Area.Schedule) && tellsVisitors) phone.known() else null
        val with = assertIs<SessionState.SignedOut>(phone.session.state.value).offered.first()
        assertTrue(causes.isNotEmpty(), "a house that can fail with no cause proves nothing here")
        for (cause in causes) {
            failWith(cause)
            if (known != null) {
                assertEquals(ScheduleState.Unknown(cause, known), phone.schedule.state.value, "$cause")
                assertEquals(Answer.Failed(cause), phone.schedule.refresh(), "$cause")
            }
            if (has(Area.Schedule)) {
                // Asked again, the schedule says it cannot be known and why, beside what it last knew.
                assertEquals(Answer.Failed(cause), member.schedule.refresh(), "$cause")
                val unknown = assertIs<ScheduleState.Unknown>(member.schedule.state.value, "$cause")
                assertEquals(cause, unknown.cause, "$cause")
                val live = assertNotNull(unknown.last, "what was last known stays beside the cause").lives.first().id
                assertEquals(Answer.Failed(cause), member.schedule.remind(live, true), "$cause")
                assertEquals(Answer.Failed(cause), member.schedule.cancel(live), "$cause")
            }
            assertEquals(Answer.Failed(cause), phone.session.signIn(with), "$cause")
            assertIs<SessionState.SignedOut>(
                phone.session.state.value,
                "a sign-in that failed leaves the phone signed out",
            )
            assertEquals(Answer.Failed(cause), member.account.setName("سلمى"), "$cause")
            if (has(Area.House)) assertEquals(Answer.Failed(cause), member.house.find("x"), "$cause")
            if (has(Area.Requests)) assertEquals(Answer.Failed(cause), member.requests.begin(), "$cause")
            if (known != null && has(Area.Lives)) {
                val live = known.lives.first().id
                assertEquals(Answer.Failed(cause), member.lives.ask(live, PresenceAsk.Enter()), "$cause")
                assertEquals(LiveLink.Out, member.lives.state.value, "an entering that failed leaves the phone out")
                assertEquals(Answer.Failed(cause), member.voice.ask(VoiceRoom.OfLive(live)), "$cause")
            }
            // The person who was signed in still is: a failure signs nobody out.
            assertIs<SessionState.SignedIn>(member.session.state.value)
        }
        failWith(null)
        // Mended, the same requests are granted: nothing a failure left behind stands in their way.
        assertEquals("سلمى", member.account.setName("سلمى").done().name)
        assertNull(phone.session.signIn(with).done().name)
        if (known != null) {
            phone.schedule.refresh().done()
            assertEquals(known, phone.schedule.state.value)
        }
    },
)

private val requestPromises = listOf(
    Promise("a request is written, sent and talked over, and only its person and those who answer read it") {
        val member = phone(Who.Member)
        val senior = phone(Who.SeniorModerator)
        val moderator = phone(Who.Moderator)
        val other = phone(Who.OtherMember)
        val me = member.me().id
        assertEquals(RequestState.BeingWritten, member.requests.begin().done().request.state)
        assertEquals(RequestRefusal.OneAtATime, member.requests.begin().refusalOrNull())
        assertEquals(FORM, member.requests.write(FORM).done().form)
        // Still being written, it is its person's alone.
        assertTrue(assertNotNull(senior.requests.state.value.toAnswer).isEmpty())
        assertEquals(RequestRefusal.NotSent, senior.requests.say(me, "السلام عليكم").refusalOrNull())
        assertEquals(RequestState.Sent, member.requests.send().done().request.state)
        assertEquals(
            RequestRefusal.AlreadySo,
            member.requests.write(FORM.copy(wouldRecite = "سورة الكهف")).refusalOrNull(),
        )
        val asked = assertNotNull(senior.requests.state.value.toAnswer).single()
        assertEquals(member.me().face, asked.person)
        assertEquals(member.me().since, asked.memberSince)
        assertEquals(FORM, asked.form)
        // A moderator answers nothing, and another member reads nothing of it.
        assertNull(moderator.requests.state.value.toAnswer)
        assertNull(other.requests.state.value.toAnswer)
        assertNull(other.requests.state.value.mine)
        assertEquals(RequestRefusal.NotYours, other.requests.say(me, "سلام").refusalOrNull())
        assertEquals(RequestRefusal.NotYours, moderator.requests.accept(me).refusalOrNull())
        // The conversation, both ways.
        assertEquals(RequestState.InConversation, senior.requests.say(me, "  متى يناسبك؟ ").done().request.state)
        member.requests.say(me, "مساء الجمعة").done()
        val conversation = assertNotNull(member.requests.state.value.mine).conversation
        assertEquals(listOf("متى يناسبك؟", "مساء الجمعة"), conversation.map { it.text })
        // A line says which side wrote it, and never who.
        assertEquals(listOf(false, true), conversation.map { it.byThePerson })
        // Asking again changes nothing that is so, for either side.
        assertEquals(Answer.Done(Unit), member.requests.refresh())
        assertEquals(Answer.Done(Unit), senior.requests.refresh())
        assertEquals(conversation, assertNotNull(member.requests.state.value.mine).conversation)
        assertTrue(member.requests.state.value.served && senior.requests.state.value.served)
        assertEquals(conversation, assertNotNull(senior.requests.state.value.toAnswer).single().conversation)
        // Words with nothing in them are a fault of the app, not a reason of the rules.
        assertEquals(Answer.Failed(Cause.Unexpected), member.requests.say(me, "   "))
        // Nobody answers their own request.
        assertEquals(RequestRefusal.OnlyThoseWhoAnswer, member.requests.accept(me).refusalOrNull())
    },
    Promise("accepting a request gives the reciter's role through the record of changes") {
        val member = phone(Who.Member)
        val owner = phone(Who.Owner)
        val me = member.me().id
        member.requests.begin().done()
        member.requests.send().done()
        assertEquals(RequestState.Accepted, owner.requests.accept(me).done().request.state)
        assertEquals(Role.Reciter, member.me().role)
        if (has(Area.House)) {
            val line = assertNotNull(owner.house.state.value.record).first().change
            assertEquals(
                listOf(owner.me().id, me, Role.Member, Role.Reciter),
                listOf(line.by, line.of, line.from, line.to),
            )
        }
        assertEquals(RequestState.Accepted, assertNotNull(member.requests.state.value.mine).request.state)
        assertEquals(RequestRefusal.Over, owner.requests.decline(me).refusalOrNull())
        // He holds a role now, and a person holds one.
        assertEquals(RequestRefusal.HoldsARole, member.requests.begin().refusalOrNull())
    },
    Promise("a decline carries its sentence, and asking again waits a week") {
        val member = phone(Who.Member)
        val senior = phone(Who.SeniorModerator)
        val me = member.me().id
        member.requests.begin().done()
        member.requests.write(FORM).done()
        member.requests.send().done()
        assertEquals("نلتقي بعد رمضان", senior.requests.decline(me, " نلتقي بعد رمضان ").done().declinedWith)
        val mine = assertNotNull(member.requests.state.value.mine)
        assertEquals(RequestState.Declined, mine.request.state)
        assertEquals("نلتقي بعد رمضان", mine.declinedWith)
        assertEquals(Role.Member, member.me().role)
        assertEquals(RequestRefusal.NotYet, member.requests.begin().refusalOrNull())
        pass(LiveNumbers().askToReciteAgainAfter)
        val again = member.requests.begin().done()
        assertEquals(RequestState.BeingWritten, again.request.state)
        assertEquals(RequestForm(), again.form, "a new request begins with nothing of the last")
        assertTrue(again.conversation.isEmpty())
    },
    Promise("a request that was answered is kept thirty days, and then nothing of it is") {
        val member = phone(Who.Member)
        val senior = phone(Who.SeniorModerator)
        member.requests.begin().done()
        member.requests.send().done()
        senior.requests.decline(member.me().id, "ليس الآن").done()
        pass(29.days)
        assertNotNull(member.requests.state.value.mine, "kept so that its person can read why")
        pass(1.days)
        assertNull(member.requests.state.value.mine)
        assertTrue(assertNotNull(senior.requests.state.value.toAnswer).isEmpty())
    },
    Promise("a request taken back is deleted at once, with its conversation") {
        val member = phone(Who.Member)
        val senior = phone(Who.SeniorModerator)
        val me = member.me().id
        member.requests.begin().done()
        member.requests.send().done()
        senior.requests.say(me, "مرحبا").done()
        member.requests.takeBack().done()
        assertNull(member.requests.state.value.mine)
        assertTrue(assertNotNull(senior.requests.state.value.toAnswer).isEmpty())
        assertEquals(RequestRefusal.NoRequest, senior.requests.say(me, "مرحبا").refusalOrNull())
        assertEquals(RequestRefusal.NoRequest, member.requests.takeBack().refusalOrNull())
        // At once after taking one back, another may begin.
        assertTrue(member.requests.begin().done().conversation.isEmpty())
    },
    Promise("the room is opened by those who answer, and entered by them and the person alone", setOf(Area.Voice)) {
        val member = phone(Who.Member)
        val senior = phone(Who.SeniorModerator)
        val moderator = phone(Who.Moderator)
        val me = member.me().id
        val room = VoiceRoom.OfRequest(me)
        member.requests.begin().done()
        member.requests.send().done()
        assertEquals(RequestRefusal.RoomClosed, member.requests.enterRoom(me).refusalOrNull())
        assertEquals(PassRefusal.OfRequest(RequestRefusal.RoomClosed), member.voice.ask(room).refusalOrNull())
        assertEquals(
            PassState.Refused(room, PassRefusal.OfRequest(RequestRefusal.RoomClosed)),
            member.voice.state.value,
        )
        assertEquals(RequestRefusal.OnlyThoseWhoAnswer, member.requests.openRoom(me, true).refusalOrNull())
        assertTrue(senior.requests.openRoom(me, true).done().request.roomOpen)
        assertTrue(assertNotNull(member.requests.state.value.mine).request.roomOpen)
        member.requests.enterRoom(me).done()
        senior.requests.enterRoom(me).done()
        val pass = member.voice.ask(room).done()
        assertEquals(room, pass.room)
        assertEquals(PassState.Given(pass), member.voice.state.value)
        assertFalse(pass.word in pass.toString(), "a pass never prints the word it carries")
        senior.voice.ask(room).done()
        assertEquals(RequestRefusal.NotYours, moderator.requests.enterRoom(me).refusalOrNull())
        assertEquals(PassRefusal.OfRequest(RequestRefusal.NotYours), moderator.voice.ask(room).refusalOrNull())
        assertEquals(
            PassRefusal.OfRequest(RequestRefusal.NeedsAccount),
            phone(Who.Visitor).voice.ask(room).refusalOrNull(),
        )
        // Closed, the pass is taken back.
        assertFalse(senior.requests.openRoom(me, false).done().request.roomOpen)
        assertEquals(PassState.None, member.voice.state.value)
        assertEquals(RequestRefusal.RoomClosed, member.requests.enterRoom(me).refusalOrNull())
    },
    Promise("only a member asks to become a reciter") {
        assertEquals(RequestRefusal.NeedsAccount, phone(Who.Visitor).requests.begin().refusalOrNull())
        for (who in SIGNED_IN - Who.Member - Who.OtherMember - Who.ThirdMember) {
            assertEquals(RequestRefusal.HoldsARole, phone(who).requests.begin().refusalOrNull(), "$who")
        }
        assertEquals(RequestRefusal.NoRequest, phone(Who.Member).requests.send().refusalOrNull())
    },
)

private val livePromises = listOf(
    Promise("a live is entered, followed as it changes, and left; a refusal is the rules' own") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val card = listenerOfTheCard()
        val live = reciter.schedule.set(PLAN, at = null).done()
        assertEquals(Refusal.NotBegun, member.lives.ask(live, PresenceAsk.Enter()).refusalOrNull())
        assertEquals(LiveLink.Out, member.lives.state.value)
        assertEquals(Refusal.NotTheReciter, member.lives.ask(live, StateAsk.Begin).refusalOrNull())
        reciter.lives.ask(live, StateAsk.Begin).done()
        val links = watch(member.lives.state)
        member.lives.ask(live, PresenceAsk.Enter()).done()
        assertEquals(listOf("Out", "Joining", "In"), links.map { it::class.simpleName })
        card.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        val view = member.seen().view
        assertEquals(live, view.id)
        assertEquals(Phase.Reciting, view.phase)
        assertEquals(2, view.listeners, "everyone in it but its reciter")
        assertEquals(Way.Inside, view.me.way)
        assertEquals(Way.Card, card.seen().view.me.way)
        assertEquals(reciter.me().face, member.seen().faces[view.reciter])
        assertEquals(2, reciter.known().lives.first { it.id == live }.listeners)
        // The rules' refusals, as they are.
        val visitor = if (tellsVisitors) card else phone(Who.Visitor)
        assertEquals(Refusal.NeedsAccount, visitor.lives.ask(live, StageAsk.RaiseHand).refusalOrNull())
        assertEquals(tellsVisitors, visitor.lives.state.value is LiveLink.In)
        assertEquals(Refusal.NotTheReciter, member.lives.ask(live, StateAsk.StartBreak).refusalOrNull())
        assertEquals(Refusal.ChatClosed, member.lives.ask(live, ChatAsk.Write(MessageId("m1"), "سلام")).refusalOrNull())
        assertEquals(Refusal.AlreadySo, member.lives.ask(live, PresenceAsk.Enter()).refusalOrNull())
        assertEquals(Refusal.LiveEnded, member.lives.ask(LiveId("no-such-live"), StageAsk.RaiseHand).refusalOrNull())
        // The reciter stops for a break, and every phone in it is in the break.
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        assertEquals(Phase.Break, member.seen().view.phase)
        assertEquals(Phase.Break, card.seen().view.phase)
        member.lives.ask(live, PresenceAsk.Leave).done()
        assertEquals(LiveLink.Out, member.lives.state.value)
        assertEquals(1, card.seen().view.listeners)
    },
    Promise("a live has the question subjects as they are when it begins, and keeps them whatever the owner sets") {
        val owner = phone(Who.Owner)
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        // Set before the owner's change, and begun after it: "a change shows from the next live".
        val live = reciter.schedule.set(PLAN, at = null).done()
        val read = assertNotNull(owner.house.state.value.subjects)
        val drafts = read.map { SubjectDraft(it.id, it.name, it.about) }
        val now = owner.house.setSubjects(read, drafts + SubjectDraft(null, "موضوع جديد", "")).done()
        reciter.lives.ask(live, StateAsk.Begin).done()
        member.lives.ask(live, PresenceAsk.Enter()).done()
        fun shown() = member.seen().subjects.map { it.id to it.name }
        assertEquals(now.map { it.id to it.name }, shown())
        assertEquals(now.map { it.id }.toSet(), member.seen().view.subjects)
        // A live that is running keeps its subjects, by the names it began with.
        val renamed = now.map { SubjectDraft(it.id, it.name, it.about) }.dropLast(1)
            .mapIndexed { index, draft -> if (index == 0) draft.copy(name = "موضوع آخر") else draft }
        owner.house.setSubjects(now, renamed).done()
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        assertEquals(now.map { it.id to it.name }, shown())
    },
    Promise("what one person does in a live, every phone in it is shown, each as the rules cut it") {
        val reciter = phone(Who.Reciter)
        val moderator = phone(Who.Moderator)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val card = phone(Who.ThirdMember)
        val live = begun(reciter)
        listOf(moderator, member, other).forEach { it.lives.ask(live, PresenceAsk.Enter()).done() }
        card.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        reciter.lives.ask(live, ChatAsk.OpenChat).done()
        member.lives.ask(live, ChatAsk.Write(MessageId("m1"), "السلام عليكم")).done()
        for (phone in listOf(reciter, moderator, member, other)) {
            val message = phone.seen().view.messages.single()
            assertEquals("السلام عليكم", message.text)
            assertEquals(member.me().face, phone.seen().faces[message.by])
        }
        assertTrue(card.seen().view.messages.isEmpty(), "a phone that listens from the card is sent no chat")
        // A hand: those who run the live are sent it, and nobody else.
        other.lives.ask(live, StageAsk.RaiseHand).done()
        assertEquals(listOf(other.me().id), assertNotNull(moderator.seen().view.running).hands.map { it.person })
        assertEquals(listOf(other.me().id), assertNotNull(reciter.seen().view.running).hands.map { it.person })
        assertNull(member.seen().view.running)
        assertNull(card.seen().view.running)
        assertTrue(other.seen().view.me.handUp)
        // Accepted, the seat is on every phone's stage, and the microphone opens only for its person.
        moderator.lives.ask(live, StageAsk.Accept(other.me().id)).done()
        other.lives.ask(live, StageAsk.OpenMic).done()
        for (phone in listOf(reciter, moderator, member, other, card)) {
            val stage = phone.seen().view.stage
            assertEquals(listOf(reciter.me().id, other.me().id), stage.map { it.person })
            // The reciter's own starts closed at a break, until he opens it.
            assertEquals(listOf(other.me().id), stage.filter { it.micOpen }.map { it.person })
        }
        reciter.lives.ask(live, StageAsk.OpenMic).done()
        for (phone in listOf(reciter, moderator, member, other, card)) {
            assertTrue(phone.seen().view.stage.all { it.micOpen })
        }
        assertEquals(Refusal.NotOnTheStage, member.lives.ask(live, StageAsk.OpenMic).refusalOrNull())
        // Play: the chat closes and every microphone but the reciter's closes, on every phone.
        reciter.lives.ask(live, StateAsk.Resume).done()
        for (phone in listOf(reciter, moderator, member, other, card)) {
            val view = phone.seen().view
            assertEquals(Phase.Reciting, view.phase)
            assertFalse(view.chatOpen)
            assertEquals(listOf(reciter.me().id), view.stage.filter { it.micOpen }.map { it.person })
        }
        assertEquals(Refusal.OnlyTheReciterIsHeard, other.lives.ask(live, StageAsk.OpenMic).refusalOrNull())
        // While he recites he closes his own and opens it, and every phone is shown it.
        reciter.lives.ask(live, StageAsk.CloseMic).done()
        for (phone in listOf(reciter, member, card)) {
            assertEquals(Phase.Reciting, phone.seen().view.phase)
            assertTrue(phone.seen().view.stage.none { it.micOpen })
        }
        reciter.lives.ask(live, StageAsk.OpenMic).done()
        assertEquals(listOf(reciter.me().id), member.seen().view.stage.filter { it.micOpen }.map { it.person })
    },
    Promise("what is told reaches the people it is for, and nobody else") {
        val reciter = phone(Who.Reciter)
        val moderator = phone(Who.Moderator)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val live = begun(reciter)
        listOf(moderator, member, other).forEach { it.lives.ask(live, PresenceAsk.Enter()).done() }
        val toMember = watch(member.lives.told)
        val toOther = watch(other.lives.told)
        val toModerator = watch(moderator.lives.told)
        val toReciter = watch(reciter.lives.told)
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        assertTrue(listOf(toMember, toOther, toModerator, toReciter).all { Notice.PhaseIs(Phase.Break) in it })
        member.lives.ask(live, StageAsk.RaiseHand).done()
        val raised = Notice.HandRaised(member.me().id, stageFull = false)
        assertTrue(raised in toModerator && raised in toReciter, "those who run the live are told of a hand")
        assertFalse(raised in toOther || raised in toMember)
        moderator.lives.ask(live, StageAsk.Accept(member.me().id)).done()
        assertTrue(Notice.Accepted in toMember)
        assertFalse(Notice.Accepted in toOther || Notice.Accepted in toModerator)
        // A nudge is the reciter's alone, and he is told whose it is.
        reciter.lives.ask(live, StateAsk.Resume).done()
        reciter.lives.ask(live, PlaceAsk.MovePlace(AYAH)).done()
        moderator.lives.ask(live, PlaceAsk.Nudge(AYAH)).done()
        moderator.lives.ask(live, PlaceAsk.TakeBackNudge).done()
        val whose = moderator.me().id
        assertTrue(toReciter.containsAll(listOf(Notice.Nudged(AYAH, null, whose), Notice.NudgeTakenBack(whose))))
        assertTrue(listOf(toMember, toOther, toModerator).none { told -> told.any { it.names != null } })
        assertNotNull(reciter.seen().faces[whose], "and the name stays with the live for his page to read")
        // Removed: the person is told, and the live says so on their phone.
        moderator.lives.ask(live, StageAsk.Remove(other.me().id)).done()
        assertTrue(Notice.RemovedFromTheLive in toOther)
        assertTrue(other.seen().view.me.removed)
        assertNull(other.seen().view.me.way)
        assertEquals(Refusal.Removed, other.lives.ask(live, PresenceAsk.Enter()).refusalOrNull())
    },
    Promise("listeners are shown a place only once the reciter or a moderator set one") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val card = listenerOfTheCard()
        val live = begun(reciter)
        member.lives.ask(live, PresenceAsk.Enter()).done()
        card.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        assertNull(member.seen().view.place)
        assertNull(card.seen().view.place)
        assertEquals(Refusal.NotAModerator, member.lives.ask(live, PlaceAsk.MovePlace(AYAH)).refusalOrNull())
        assertNull(member.seen().view.place)
        reciter.lives.ask(live, PlaceAsk.MovePlace(AYAH)).done()
        assertEquals(AYAH, member.seen().view.place)
        assertEquals(AYAH, card.seen().view.place, "the card needs the ayah without the wheel")
    },
    Promise("a role taken in the middle of a live takes its tools at once", setOf(Area.House)) {
        val reciter = phone(Who.Reciter)
        val moderator = phone(Who.Moderator)
        val owner = phone(Who.Owner)
        val listeners = listOf(phone(Who.Member), phone(Who.OtherMember), phone(Who.ThirdMember))
        val live = begun(reciter)
        (listeners + moderator).forEach { it.lives.ask(live, PresenceAsk.Enter()).done() }
        assertTrue(moderator.seen().view.me.moderates)
        assertNotNull(moderator.seen().view.running)
        owner.house.setRole(moderator.me().id, Role.Member).done()
        assertFalse(moderator.seen().view.me.moderates)
        assertNull(moderator.seen().view.running)
        assertEquals(Role.Member, moderator.seen().view.me.role)
        assertEquals(Refusal.NotAModerator, moderator.lives.ask(live, PlaceAsk.MovePlace(AYAH)).refusalOrNull())
        // And a reciter whose role is taken is a reciter who is away, from that moment.
        owner.house.setRole(reciter.me().id, Role.Member).done()
        assertEquals(Phase.ReciterAway, moderator.seen().view.phase)
        assertFalse(reciter.seen().view.me.isReciter)
    },
    Promise("the pass into a live's voice is given to a phone the live holds, and to no other", setOf(Area.Voice)) {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val outsider = phone(Who.OtherMember)
        val live = reciter.schedule.set(PLAN, at = null).done()
        val room = VoiceRoom.OfLive(live)
        assertEquals(PassRefusal.OfLive(Refusal.NotBegun), member.voice.ask(room).refusalOrNull())
        reciter.lives.ask(live, StateAsk.Begin).done()
        member.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        val pass = member.voice.ask(room).done()
        assertEquals(PassState.Given(pass), member.voice.state.value)
        assertTrue(pass.until > member.known().asOf)
        assertEquals(PassRefusal.OfLive(Refusal.NotInTheLive), outsider.voice.ask(room).refusalOrNull())
        assertEquals(
            PassRefusal.OfLive(Refusal.LiveEnded),
            member.voice.ask(VoiceRoom.OfLive(LiveId("none"))).refusalOrNull(),
        )
        // Listening from the card and being inside are one connection: the pass holds across the change.
        val again = member.voice.ask(room).done()
        member.lives.ask(live, PresenceAsk.Enter(Way.Inside)).done()
        assertEquals(PassState.Given(again), member.voice.state.value)
        // Out of the live, the pass is taken back; and handed back, it is forgotten.
        member.lives.ask(live, PresenceAsk.Leave).done()
        assertEquals(PassState.None, member.voice.state.value)
        reciter.voice.ask(room).done()
        reciter.voice.handBack()
        assertEquals(PassState.None, reciter.voice.state.value)
    },
    Promise("signing out in a live goes on as a visitor's listening, and a phone follows one live at a time") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val live = begun(reciter)
        member.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        member.session.signOut().done()
        // Where a phone nobody is signed in on is told of nothing, whoever signs out has left the live.
        if (tellsVisitors) {
            val view = member.seen().view
            assertEquals(Way.Card, view.me.way)
            assertEquals(Role.Visitor, view.me.role)
            assertEquals(1, view.listeners)
        } else {
            assertEquals(LiveLink.Out, member.lives.state.value)
            reciter.lives.ask(live, PlaceAsk.MovePlace(AYAH)).done()
            assertEquals(0, reciter.seen().view.listeners)
        }
        // Entering another live leaves the first.
        val other = if (tellsVisitors) member else phone(Who.OtherMember)
        if (!tellsVisitors) other.lives.ask(live, PresenceAsk.Enter(Way.Card)).done()
        val second = begun(reciter)
        assertEquals(second, reciter.seen().view.id)
        other.lives.ask(second, PresenceAsk.Enter(Way.Card)).done()
        assertEquals(second, other.seen().view.id)
        // Left by its reciter too, the first may be over by the time the schedule is asked again.
        assertEquals(0, reciter.known().lives.firstOrNull { it.id == live }?.listeners ?: 0)
    },
    Promise("when a live ends its chat is on no phone, and the phones that followed it are shown that it ended") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val live = begun(reciter)
        member.lives.ask(live, PresenceAsk.Enter()).done()
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        reciter.lives.ask(live, ChatAsk.OpenChat).done()
        member.lives.ask(live, ChatAsk.Write(MessageId("m1"), "سلام")).done()
        val told = watch(member.lives.told)
        reciter.lives.ask(live, StateAsk.End()).done()
        val view = member.seen().view
        assertEquals(Phase.Ended, view.phase)
        assertTrue(view.messages.isEmpty())
        assertTrue(view.stage.isEmpty())
        assertNull(view.place)
        assertTrue(told.any { it is Notice.Ended }, "everyone who was in it is told it ended")
        assertEquals(Refusal.LiveEnded, member.lives.ask(live, ChatAsk.Write(MessageId("m2"), "سلام")).refusalOrNull())
        // Leaving ends the following, whatever the rules answer.
        assertEquals(Refusal.LiveEnded, member.lives.ask(live, PresenceAsk.Leave).refusalOrNull())
        assertEquals(LiveLink.Out, member.lives.state.value)
    },
    Promise("one who floods the chat is told to slow down, and nobody else is") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val live = begun(reciter)
        listOf(member, other).forEach { it.lives.ask(live, PresenceAsk.Enter()).done() }
        reciter.lives.ask(live, ChatAsk.OpenChat).done()
        repeat(10) { member.lives.ask(live, ChatAsk.Write(MessageId("m$it"), "سلام")).done() }
        assertEquals(Refusal.TooSoon, member.lives.ask(live, ChatAsk.Write(MessageId("more"), "سلام")).refusalOrNull())
        // One of the ten that is sent again is there already: a phone that sends again is no flood.
        assertEquals(Refusal.AlreadySo, member.lives.ask(live, ChatAsk.Write(MessageId("m3"), "سلام")).refusalOrNull())
        // Deleting is no way round it.
        member.lives.ask(live, ChatAsk.DeleteMessage(MessageId("m9"))).done()
        assertEquals(Refusal.TooSoon, member.lives.ask(live, ChatAsk.Write(MessageId("more"), "سلام")).refusalOrNull())
        other.lives.ask(live, ChatAsk.Write(MessageId("theirs"), "سلام")).done()
        assertEquals(10, reciter.seen().view.messages.size)
    },
    Promise("a blocked person's messages are kept from the one who blocked, and the list is the account's") {
        val reciter = phone(Who.Reciter)
        val member = phone(Who.Member)
        val other = phone(Who.OtherMember)
        val third = phone(Who.ThirdMember)
        val live = begun(reciter)
        listOf(member, other, third).forEach { it.lives.ask(live, PresenceAsk.Enter()).done() }
        reciter.lives.ask(live, StateAsk.StartBreak).done()
        reciter.lives.ask(live, ChatAsk.OpenChat).done()
        other.lives.ask(live, ChatAsk.Write(MessageId("m1"), "سلام")).done()
        member.lives.ask(live, ChatAsk.Block(other.me().id)).done()
        assertTrue(member.seen().view.messages.isEmpty())
        assertEquals(1, third.seen().view.messages.size)
        assertEquals(1, other.seen().view.messages.size, "nobody is shown that they were blocked")
        assertEquals(listOf(other.me().face), member.account.state.value.blocked)
        assertTrue(other.account.state.value.blocked.isEmpty())
        member.account.unblock(other.me().id).done()
        assertEquals(1, member.seen().view.messages.size)
        assertEquals(AccountRefusal.AlreadySo, member.account.unblock(other.me().id).refusalOrNull())
    },
)
