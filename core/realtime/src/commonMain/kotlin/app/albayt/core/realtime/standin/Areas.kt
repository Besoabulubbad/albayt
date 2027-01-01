package app.albayt.core.realtime.standin

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartAsk
import app.albayt.core.live.PartId
import app.albayt.core.live.PartOutcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.PlanAsk
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestAudience
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.live.ToldLine
import app.albayt.core.live.announcementAsKept
import app.albayt.core.live.announcementRefusal
import app.albayt.core.live.changePart
import app.albayt.core.live.changeRole
import app.albayt.core.live.decideRequest
import app.albayt.core.live.houseRefusal
import app.albayt.core.live.nameAsKept
import app.albayt.core.live.nameRefusal
import app.albayt.core.live.pictureRefusal
import app.albayt.core.live.reminderRefusal
import app.albayt.core.live.subjectsMade
import app.albayt.core.live.subjectsRefusal
import app.albayt.core.live.tellingRefusal
import app.albayt.core.live.voiceRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The signed-in person's own account. What a name and a picture may be is the rules'. */
internal class StandInAccount(
    private val service: StandInHouse,
    private val phone: StandInPhone,
    override val state: StateFlow<OwnAccountState>,
) : OwnAccount {

    private fun Ledger.change(refusal: AccountRefusal?, make: (Account) -> Account): Answer<Account, AccountRefusal> {
        val person = devices[phone.device]?.let { people[it] }
        return when {
            person == null -> Answer.Refused(AccountRefusal.NeedsAccount)
            refusal != null -> Answer.Refused(refusal)
            else -> {
                val changed = make(person.account)
                people[changed.id] = person.copy(account = changed)
                Answer.Done(changed)
            }
        }
    }

    override suspend fun setName(name: String): Answer<Account, AccountRefusal> = service.asked(phone) {
        change(nameRefusal(name)) { it.copy(name = nameAsKept(name)) }
    }

    override suspend fun setPicture(picture: Int?): Answer<Account, AccountRefusal> = service.asked(phone) {
        change(pictureRefusal(picture)) { it.copy(picture = picture) }
    }

    override suspend fun unblock(person: PersonId): Answer<Unit, AccountRefusal> = service.asked(phone) {
        val me = devices[phone.device]
        val list = blocked[me].orEmpty()
        when {
            me == null -> Answer.Refused(AccountRefusal.NeedsAccount)
            person !in list -> Answer.Refused(AccountRefusal.AlreadySo)
            else -> {
                blocked[me] = list - person
                Answer.Done(Unit)
            }
        }
    }
}

/** «إدارة البيت». Who may ask what is [houseRefusal]'s; who may give which role is [changeRole]'s. */
internal class StandInOwnersPage(
    private val service: StandInHouse,
    private val phone: StandInPhone,
    override val state: StateFlow<HouseState>,
) : House {

    private fun Ledger.me(): Holder = phone.asker(this).let { Holder(it.id, it.role) }

    override suspend fun everyone(): Answer<List<PersonRow>, HouseRefusal> = service.asked(phone) {
        val me = me()
        houseRefusal(me.role, HouseAsk.Browse)?.let { Answer.Refused(it) }
            ?: Answer.Done(people.values.map { row(me, it) })
    }

    override suspend fun find(words: String): Answer<List<PersonRow>, HouseRefusal> = service.asked(phone) {
        val me = me()
        val sought = words.trim()
        houseRefusal(me.role, HouseAsk.Find)?.let { Answer.Refused(it) }
            ?: Answer.Done(people.values.filter { sought.isNotEmpty() && it.matches(sought) }.map { row(me, it) })
    }

    /** By the name people see, the full name, the account number or the whole email (ADR 0041). */
    private fun Person.matches(sought: String): Boolean =
        account.name?.contains(sought, ignoreCase = true) == true ||
            fullName?.contains(sought, ignoreCase = true) == true ||
            account.number.digits == sought ||
            email.equals(sought, ignoreCase = true)

    override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> = service.asked(phone) {
        when (val outcome = changeRole(me(), holder(of), to, now)) {
            is RoleOutcome.Refused -> Answer.Refused(outcome.why)
            is RoleOutcome.Given -> {
                given(outcome.change, outcome.quiet)
                Answer.Done(outcome.change)
            }
        }
    }

    override suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal> =
        service.asked(phone) { part(part, PartAsk.To(access)) }

    override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean): Answer<Unit, HouseRefusal> =
        service.asked(phone) { part(part, PartAsk.ForOne(person, open)) }

    /** A part is changed as the rules decide; a change is kept, and written in the record. */
    private fun Ledger.part(part: PartId, ask: PartAsk): Answer<Unit, HouseRefusal> =
        when (val outcome = changePart(me(), part, parts[part], ask, now) { it in people }) {
            is PartOutcome.Refused -> Answer.Refused(outcome.why)
            PartOutcome.AsItWas -> Answer.Done(Unit)
            is PartOutcome.Changed -> {
                parts[part] = outcome.access
                opened += outcome.change
                Answer.Done(Unit)
            }
        }

    override suspend fun chosen(part: PartId): Answer<List<PersonRow>, HouseRefusal> = service.asked(phone) {
        val me = me()
        val access = parts[part]
        val refusal = houseRefusal(me.role, HouseAsk.ReadParts) ?: HouseRefusal.NoSuchPart.takeIf { access == null }
        refusal?.let { Answer.Refused(it) } ?: Answer.Done(
            (access as? PartAccess.Chosen)?.people.orEmpty().mapNotNull { people[it] }.map { row(me, it) },
        )
    }

    override suspend fun setSubjects(
        read: List<QuestionSubject>,
        to: List<SubjectDraft>,
    ): Answer<List<QuestionSubject>, SubjectsRefusal> = service.asked(phone) {
        subjectsRefusal(me().role, asked, read, to)?.let { Answer.Refused(it) } ?: run {
            asked = subjectsMade(to, ::newSubject)
            Answer.Done(asked)
        }
    }

    override suspend fun setAnnouncement(text: String, shown: Boolean): Answer<Announcement, AnnouncementRefusal> =
        service.asked(phone) {
            announcementRefusal(me().role, text, shown)?.let { Answer.Refused(it) } ?: run {
                val kept = announcementAsKept(text)
                announcement = Announcement(kept, shown, told = toldLine?.text == kept, lastSent = toldLine?.at)
                Answer.Done(announcement)
            }
        }

    override suspend fun tellLine(read: String): Answer<Announcement, TellingRefusal> = service.asked(phone) {
        tellingRefusal(me().role, announcement, read, toldLine, now)?.let { Answer.Refused(it) } ?: run {
            toldLine = ToldLine(announcement.text, now)
            announcement = announcement.copy(told = true, lastSent = now)
            Answer.Done(announcement)
        }
    }

    /** The stand-in's state follows the house by itself: there is nothing to ask again. */
    override suspend fun refresh(): Answer<Unit, HouseRefusal> = service.asked(phone) {
        if (me().role.signedIn) Answer.Done(Unit) else Answer.Refused(HouseRefusal.NeedsAccount)
    }
}

/**
 * The schedule, and the reminders of whoever is signed in on this phone. Setting a live is the rules' `openLive`,
 * changing and cancelling one their `replan`, and who may be reminded their `reminderRefusal`.
 */
internal class StandInSchedule(
    private val service: StandInHouse,
    private val phone: StandInPhone,
    override val state: StateFlow<ScheduleState>,
) : Schedule {

    override suspend fun refresh(): Answer<Unit, Nothing> = service.asked(phone) { Answer.Done(Unit) }

    override suspend fun remind(live: LiveId, on: Boolean): Answer<Unit, ScheduleRefusal> = service.asked(phone) {
        val by = phone.asker(this)
        val refusal = reminderRefusal(by.role, lives[live]?.phase, on)
        if (refusal != null) {
            Answer.Refused(refusal)
        } else {
            val asked = reminded[live].orEmpty()
            reminded[live] = if (on) asked + by.id else asked - by.id
            Answer.Done(Unit)
        }
    }

    override suspend fun tellOfEveryLive(on: Boolean): Answer<Unit, ScheduleRefusal> = service.asked(phone) {
        val by = phone.asker(this)
        val refusal = reminderRefusal(by.role, Phase.Scheduled, on)
        if (refusal != null) {
            Answer.Refused(refusal)
        } else {
            if (on) everyLive += by.id else everyLive -= by.id
            Answer.Done(Unit)
        }
    }

    override suspend fun set(plan: Plan, at: Moment?): Answer<LiveId, Refusal> = service.asked(phone) {
        when (val opening = open(phone.asker(this), plan, at)) {
            is Opening.Refused -> Answer.Refused(opening.why)
            is Opening.Opened -> Answer.Done(opening.state.id)
        }
    }

    override suspend fun change(live: LiveId, plan: Plan, at: Moment): Answer<Unit, Refusal> =
        service.asked(phone) { replanned(live, phone.asker(this), PlanAsk.Change(plan, at)) }

    override suspend fun cancel(live: LiveId): Answer<Unit, Refusal> =
        service.asked(phone) { replanned(live, phone.asker(this), PlanAsk.Cancel) }
}

/**
 * The request to become a reciter. Every step is asked of `decideRequest`; what is kept here is what the rules
 * leave to the service: the words of the request and of its conversation.
 */
internal class StandInRequests(
    private val service: StandInHouse,
    private val phone: StandInPhone,
    override val state: StateFlow<RequestsState>,
) : RecitingRequests {

    private fun Ledger.me(): Holder = phone.asker(this).let { Holder(it.id, it.role) }

    private fun Ledger.decide(of: PersonId, ask: RequestAsk): RequestOutcome =
        decideRequest(requests[of]?.request, holder(of), me(), ask, now, numbers)

    /**
     * Asks [ask] of the request of [of]. When the rules grant it, the request is kept as they left it, with what
     * [also] adds of the service's own; whoever the rules say must be told is told, and a role they gave is given.
     */
    private fun Ledger.step(
        of: PersonId,
        ask: RequestAsk,
        also: (KeptRequest) -> KeptRequest = { it },
    ): Answer<RequestPage, RequestRefusal> = when (val outcome = decide(of, ask)) {
        is RequestOutcome.Refused -> Answer.Refused(outcome.why)
        is RequestOutcome.Done -> {
            val kept = also((requests[of] ?: KeptRequest(outcome.request)).copy(request = outcome.request))
            requests[of] = kept
            outcome.tell.forEach { tell ->
                val to = when (tell.to) {
                    RequestAudience.ThePerson -> setOf(of)
                    RequestAudience.ThoseWhoAnswer -> people.values.map { it.account }
                        .filter { it.role.givesTheRecitersRole }.map { it.id }.toSet()
                }
                push(to, Push.RequestNews(of, tell.what))
            }
            outcome.role?.let { given(it, quiet = false) }
            page(kept)?.let { Answer.Done(it) } ?: Answer.Refused(RequestRefusal.NoRequest)
        }
    }

    /** The stand-in shows every phone the house as it is: there is nothing to fetch, only somebody to be. */
    override suspend fun refresh(): Answer<Unit, RequestRefusal> = service.asked(phone) {
        if (me().role.signedIn) Answer.Done(Unit) else Answer.Refused(RequestRefusal.NeedsAccount)
    }

    override suspend fun begin(): Answer<RequestPage, RequestRefusal> = service.asked(phone) {
        val me = me().id
        // A request that was answered is over; a new one begins with nothing of it.
        if (decide(me, RequestAsk.Start) is RequestOutcome.Done) requests.remove(me)
        step(me, RequestAsk.Start)
    }

    override suspend fun write(form: RequestForm): Answer<RequestPage, RequestRefusal> = service.asked(phone) {
        val me = me().id
        // What may still be sent may still be written: the rules are asked whether it could be sent, and it is not.
        when (val couldSend = decide(me, RequestAsk.Send)) {
            is RequestOutcome.Refused -> Answer.Refused(couldSend.why)
            is RequestOutcome.Done -> {
                val kept = requests.getValue(me).copy(form = form)
                requests[me] = kept
                page(kept)?.let { Answer.Done(it) } ?: Answer.Refused(RequestRefusal.NoRequest)
            }
        }
    }

    override suspend fun send(): Answer<RequestPage, RequestRefusal> =
        service.asked(phone) { step(me().id, RequestAsk.Send) }

    override suspend fun takeBack(): Answer<Unit, RequestRefusal> = service.asked(phone) {
        val me = me().id
        when (val answer = step(me, RequestAsk.TakeBack)) {
            is Answer.Refused -> answer
            is Answer.Failed -> answer
            is Answer.Done -> {
                // "Taking a request back deletes [it and its conversation] at once" (ADR 0054).
                requests.remove(me)
                Answer.Done(Unit)
            }
        }
    }

    override suspend fun say(of: PersonId, text: String): Answer<RequestPage, RequestRefusal> = service.asked(phone) {
        val words = text.trim()
        if (words.isEmpty()) {
            Answer.Failed(Cause.Unexpected)
        } else {
            step(of, RequestAsk.Write) { it.copy(conversation = it.conversation + Said(me().id == of, words, now)) }
        }
    }

    override suspend fun accept(of: PersonId): Answer<RequestPage, RequestRefusal> =
        service.asked(phone) { step(of, RequestAsk.Accept) }

    override suspend fun decline(of: PersonId, with: String?): Answer<RequestPage, RequestRefusal> =
        service.asked(phone) {
            step(of, RequestAsk.Decline) { it.copy(declinedWith = with?.trim()?.takeIf(String::isNotEmpty)) }
        }

    override suspend fun openRoom(of: PersonId, open: Boolean): Answer<RequestPage, RequestRefusal> =
        service.asked(phone) { step(of, if (open) RequestAsk.OpenRoom else RequestAsk.CloseRoom) }

    override suspend fun enterRoom(of: PersonId): Answer<Unit, RequestRefusal> = service.asked(phone) {
        when (val outcome = decide(of, RequestAsk.EnterRoom)) {
            is RequestOutcome.Refused -> Answer.Refused(outcome.why)
            is RequestOutcome.Done -> Answer.Done(Unit)
        }
    }
}

/** The pass into the voice: who is given one is the rules'. The word it carries opens nothing. */
internal class StandInVoice(
    private val service: StandInHouse,
    private val phone: StandInPhone,
    private val passes: MutableStateFlow<PassState>,
) : VoiceDoor {
    override val state: StateFlow<PassState> = passes
    private var made = 0

    override suspend fun ask(room: VoiceRoom): Answer<VoicePass, PassRefusal> {
        passes.value = PassState.Asking(room)
        val answer = service.asked(phone) {
            val asker = phone.asker(this)
            val refusal = when (room) {
                is VoiceRoom.OfLive -> {
                    // A live nobody has heard of is one that is over.
                    val live = lives[room.live]
                    (if (live == null) Refusal.LiveEnded else live.voiceRefusal(asker))?.let { PassRefusal.OfLive(it) }
                }
                is VoiceRoom.OfRequest ->
                    (
                        decideRequest(
                            requests[room.person]?.request,
                            holder(room.person),
                            Holder(asker.id, asker.role),
                            RequestAsk.EnterRoom,
                            now,
                            numbers,
                        ) as? RequestOutcome.Refused
                        )?.let { PassRefusal.OfRequest(it.why) }
            }
            if (refusal != null) {
                Answer.Refused(refusal)
            } else {
                made += 1
                Answer.Done(VoicePass(room, "stand-in:${phone.device.value}:$made", now + StandInHouse.PASS_LASTS))
            }
        }
        passes.value = when (answer) {
            is Answer.Done -> PassState.Given(answer.value)
            is Answer.Refused -> PassState.Refused(room, answer.why)
            is Answer.Failed -> PassState.Failed(room, answer.cause)
        }
        return answer
    }

    override fun handBack() {
        passes.value = PassState.None
    }
}
