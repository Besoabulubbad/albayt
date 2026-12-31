package app.albayt.core.realtime.standin

import app.albayt.core.live.AccountNumber
import app.albayt.core.live.AccountRules
import app.albayt.core.live.Announcement
import app.albayt.core.live.Asker
import app.albayt.core.live.Audience
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.Holder
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.NextTime
import app.albayt.core.live.Notice
import app.albayt.core.live.Opening
import app.albayt.core.live.Outcome
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartChange
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.PlanAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.Refusal
import app.albayt.core.live.Replanned
import app.albayt.core.live.RequestNotice
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Tell
import app.albayt.core.live.ToldLine
import app.albayt.core.live.decide
import app.albayt.core.live.offering
import app.albayt.core.live.openLive
import app.albayt.core.live.replan
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.Subject
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/** What reaches a phone from outside the app, as the service sends it: a notification's content, and no verse. */
sealed interface Push {
    /** «ذكّرني»: a little before the hour, to each phone of whoever asked: the reciter, and what was announced. */
    data class LiveSoon(val live: LiveId, val title: String, val reciter: String?) : Push

    /** The live really began: to those who asked for it, and to those who asked for every live. */
    data class LiveBegan(val live: LiveId, val title: String, val reciter: String?) : Push

    /**
     * To a phone that was told a live is near: it is not so any more (cancelled, moved away, never begun). Quiet:
     * the phone shows nothing, and takes down what it showed.
     */
    data class LiveOff(val live: LiveId) : Push

    /** A role was given. A role lost is quiet. */
    data class RoleGiven(val role: Role) : Push

    /** Something of a request to recite: a new message is told as "there is one", and nothing of it. */
    data class RequestNews(val of: PersonId, val what: RequestNotice) : Push
}

data class Pushed(val to: DeviceId, val what: Push)

/** An account with what only the service holds of it: what the provider gave. */
internal data class Person(val account: Account, val fullName: String?, val email: String?)

internal data class KeptRequest(
    val request: ReciterRequest,
    val form: RequestForm = RequestForm(),
    val conversation: List<Said> = emptyList(),
    val declinedWith: String? = null,
)

/** Something told inside a live, with the live before and after it, so that whoever was in either hears it. */
internal class Heard(val before: LiveState, val after: LiveState, val tell: Tell)

/**
 * The service's memory, and the one way anything reaches a live. It decides nothing: every answer is the rules'
 * own (`:core:live`), and what is here is the keeping around them (who exists, what was written, who asked to be
 * reminded), which the rules leave to the service.
 */
internal class Ledger(var now: Moment, val numbers: LiveNumbers, seed: Int) {
    private val random = Random(seed)
    private val drawn = HashSet<String>()
    private var accountsMade = 0
    private var livesOpened = 0

    /** Whether a live says what its stage's people are called in its voice room, as the service does. */
    var namesVoices = true

    val people = LinkedHashMap<PersonId, Person>()
    val identities = HashMap<String, PersonId>()

    /** Who is signed in on which phone: the service knows a phone to tell it of something. */
    val devices = HashMap<DeviceId, PersonId>()
    val record = ArrayList<RoleChange>()
    val parts = LinkedHashMap<PartId, PartAccess>()
    val lives = LinkedHashMap<LiveId, LiveState>()

    /** Who asked to be reminded of which live, and who asked to be told of every live: a person's, not a phone's. */
    val reminded = HashMap<LiveId, Set<PersonId>>()
    val everyLive = HashSet<PersonId>()
    val blocked = HashMap<PersonId, Set<PersonId>>()
    val requests = HashMap<PersonId, KeptRequest>()

    /** The record's lines about a part of the app, oldest first, as [record] holds a role's. */
    val opened = ArrayList<PartChange>()

    /**
     * The question subjects as the owner sets them (O7), two to begin with. A live has them as they are when it
     * begins, and keeps them: "a change shows from the next live".
     */
    var asked: List<QuestionSubject> = listOf(
        QuestionSubject(SubjectId("word"), "معنى كلمة", "معنى كلمة في الآية"),
        QuestionSubject(SubjectId("recitation"), "في التلاوة", "نطق أو وقف"),
    )
    private var subjectsMade = 0

    /** The subjects by the names a live shows them under. */
    val subjects: List<Subject> get() = asked.map { Subject(it.id, it.name, it.about.ifBlank { null }) }

    /** The subjects each live began with, by the names they had then: a live keeps its subjects. */
    val subjectsOf = HashMap<LiveId, List<Subject>>()

    /** The announcement line (O8): none written, and not shown, until an owner writes one. */
    var announcement = Announcement(text = "", shown = false)

    /** The line as it was last sent to the phones, or null: none was. */
    var toldLine: ToldLine? = null
    val heard = ArrayList<Heard>()
    val pushed = ArrayList<Pushed>()

    /**
     * The phones the service tells nothing of an account, whoever signs in on them: their person turned the
     * account's notices off, or the phone does not let the app notify. The service keeps no address for them.
     */
    val silent = HashSet<DeviceId>()

    val today: LocalDay get() = LocalDay((now.ms / DAY_MS).toInt())

    fun holder(id: PersonId): Holder = Holder(id, people[id]?.account?.role ?: Role.Visitor)

    /** A new subject's id: the service's own, never one that was a subject's before. */
    fun newSubject(): SubjectId = SubjectId("subject-${++subjectsMade}")

    fun face(id: PersonId): Face? = people[id]?.account?.face

    /** PROPOSED (the map of stage 5, point 6): drawn at random, never reused, never beginning with zero. */
    private fun drawNumber(): AccountNumber {
        while (true) {
            val digits = random.nextInt(LOWEST_NUMBER, LOWEST_NUMBER * TEN).toString()
            if (drawn.add(digits)) return AccountNumber(digits).also { check(it.wellFormed) }
        }
    }

    fun seat(member: CastMember) {
        val account = Account(
            id = member.id,
            number = drawNumber(),
            name = member.name,
            picture = member.picture,
            role = member.role,
            since = today + -member.memberForDays,
        )
        people[member.id] = Person(account, member.identity.fullName, member.identity.email)
        identities[member.identity.key] = member.id
    }

    /** The account of whoever the provider says this is, made now if it is their first sign-in. */
    fun accountOf(identity: Identity): PersonId = identities.getOrPut(identity.key) {
        accountsMade += 1
        val id = PersonId("account-$accountsMade")
        val account = Account(id, drawNumber(), name = null, picture = null, role = Role.Member, since = today)
        people[id] = Person(account, identity.fullName, identity.email)
        id
    }

    // The one way into a live.

    /** Hands [event] to the rules, keeps what they answer, and does what they say must be told. */
    fun raise(live: LiveId, event: Event): Outcome? {
        val kept = lives[live] ?: return null
        // Until it begins a live follows the owner's subjects, by their names as they are; then it keeps them (O7).
        if (kept.beganAt == null) subjectsOf[live] = subjects
        val before = kept.offering(subjects.map { it.id }.toSet())
        val outcome = before.decide(event)
        lives[live] = outcome.state
        val by = (event as? Event.Asked)?.by
        outcome.tell.forEach { told(before, outcome.state, it, by) }
        return outcome
    }

    private fun told(before: LiveState, after: LiveState, tell: Tell, by: Asker?) {
        when (tell.to) {
            Audience.Reminded -> remind(after, tell.what)
            Audience.TheService -> when (val what = tell.what) {
                is Notice.NextTimeIs -> again(after, what.next)
                is Notice.Blocked -> if (by != null) blocked[by.id] = blocked[by.id].orEmpty() + what.person
                else -> Unit
            }
            else -> heard += Heard(before, after, tell)
        }
    }

    /**
     * What the people who asked are told from outside the app: on each of their phones that is told of their
     * account. Of a live that begins, its reciter is not told: he began it.
     */
    private fun remind(live: LiveState, what: Notice) {
        val reciter = face(live.reciter)?.name
        val asked = reminded[live.id].orEmpty()
        when (what) {
            Notice.AboutToBegin -> push(asked, Push.LiveSoon(live.id, live.plan.title, reciter))
            Notice.Began -> push(asked + everyLive - live.reciter, Push.LiveBegan(live.id, live.plan.title, reciter))
            Notice.CalledOff -> push(asked, Push.LiveOff(live.id))
            else -> Unit
        }
        // A live that is over holds nobody's reminder.
        if (live.phase == Phase.Ended) reminded.remove(live.id)
    }

    /** A live that has not begun is changed, or taken off the schedule, as the rules decide. */
    fun replanned(id: LiveId, by: Asker, ask: PlanAsk): Answer<Unit, Refusal> {
        val live = lives[id] ?: return Answer.Refused(Refusal.LiveEnded)
        return when (val answer = live.replan(Holder(by.id, by.role), ask, now)) {
            is Replanned.Refused -> Answer.Refused(answer.why)
            is Replanned.Changed -> {
                lives[id] = answer.state
                answer.tell.forEach { told(live, answer.state, it, by) }
                Answer.Done(Unit)
            }
            is Replanned.Cancelled -> {
                answer.tell.forEach { told(live, live, it, by) }
                lives.remove(id)
                reminded.remove(id)
                Answer.Done(Unit)
            }
        }
    }

    /** A live that repeats has its next time. A portion the rules could not name stays the one it was. */
    private fun again(ended: LiveState, next: NextTime) {
        val plan = ended.plan.copy(portion = next.portion ?: ended.plan.portion, day = next.day, minute = next.minute)
        open(Asker(ended.reciter, holder(ended.reciter).role, SERVICE), plan, momentOf(plan))
    }

    fun open(by: Asker, plan: Plan, at: Moment?): Opening {
        val id = LiveId("live-${livesOpened + 1}")
        val opening = openLive(id, by, plan, at, now, subjects.map { it.id }.toSet(), numbers)
        if (opening is Opening.Opened) {
            livesOpened += 1
            lives[id] = opening.state
            subjectsOf[id] = subjects
        }
        return opening
    }

    /** Time passed: every live is told, and what was kept only for a while is let go. */
    fun pass(time: Duration) {
        now += time
        lives.keys.toList().forEach { raise(it, Event.TimePassed(now)) }
        // "Kept while it is open and for thirty days after its answer ... then both are deleted" (ADR 0054).
        requests.values.removeAll { it.request.state.over && now >= it.request.since + KEPT_AFTER_ANSWER }
    }

    /** A role was given or taken: kept, written in the record, and told to every live at once (ADR 0040). */
    fun given(change: RoleChange, quiet: Boolean) {
        val person = people[change.of] ?: return
        people[change.of] = person.copy(account = person.account.copy(role = change.to))
        record += change
        lives.keys.toList().forEach { raise(it, Event.RoleChanged(change.of, change.to, now)) }
        if (!quiet) push(setOf(change.of), Push.RoleGiven(change.to))
    }

    fun push(to: Set<PersonId>, what: Push) {
        devices.filterValues { it in to }.keys.filter { it !in silent }.sortedBy { it.value }
            .forEach { pushed += Pushed(it, what) }
    }

    /**
     * «احذف حسابي»: "the record, its questions, its device addresses and the sign-in itself ... at once"
     * (ADR 0054). PROPOSED (the map of stage 5, point 7): everything kept under the account goes, and the record of
     * changes keeps its lines without the name.
     */
    fun delete(id: PersonId) {
        for ((live, state) in lives.toList()) {
            val role = holder(id).role
            state.people[id]?.links?.keys.orEmpty().forEach { device ->
                raise(live, Event.Asked(Asker(id, role, device), PresenceAsk.Leave, now))
            }
            // A live he set and never began is kept under his account, and goes with it.
            if (state.reciter == id && (state.phase == Phase.Scheduled || state.phase == Phase.AboutToBegin)) {
                lives.remove(live)
                reminded.remove(live)
            }
        }
        reminded.keys.toList().forEach { reminded[it] = reminded.getValue(it) - id }
        everyLive -= id
        people.remove(id)
        identities.entries.removeAll { it.value == id }
        devices.entries.removeAll { it.value == id }
        requests.remove(id)
        blocked.remove(id)
        blocked.keys.toList().forEach { blocked[it] = blocked.getValue(it) - id }
        parts.keys.toList().forEach { part ->
            val access = parts[part]
            if (access is PartAccess.Chosen) parts[part] = PartAccess.Chosen(access.people - id)
        }
    }

    companion object {
        const val DAY_MS = 86_400_000L
        const val MINUTE_MS = 60_000L
        private const val LOWEST_NUMBER = 10_000_000
        private const val TEN = 10
        private val SERVICE = DeviceId("service")

        /** The service's own number (ADR 0054). */
        val KEPT_AFTER_ANSWER = 30.days

        init {
            check(LOWEST_NUMBER.toString().length == AccountRules.NUMBER_DIGITS)
        }

        /** The stand-in's reciters all live where the day begins at midnight of the service's clock. */
        fun momentOf(plan: Plan): Moment = Moment(plan.day.epochDay * DAY_MS + plan.minute * MINUTE_MS)
    }
}
