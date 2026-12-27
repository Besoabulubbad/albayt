package app.albayt.core.realtime.standin

import app.albayt.core.live.Asker
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.LiveState
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.Role
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.browsesAccounts
import app.albayt.core.live.changeRole
import app.albayt.core.live.decideRequest
import app.albayt.core.live.findsAPerson
import app.albayt.core.live.houseRefusal
import app.albayt.core.live.named
import app.albayt.core.live.names
import app.albayt.core.live.seenBy
import app.albayt.core.live.seesEmails
import app.albayt.core.live.seesFullNames
import app.albayt.core.live.voiceRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.PartLine
import app.albayt.core.realtime.PartRow
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.RecordLine
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.VoiceRoom

// What a phone is shown of the service's memory. Each is read from the ledger as it stands, and what a person may
// see of it is asked of the rules.

internal fun Ledger.ownAccount(person: Person?): OwnAccountState = OwnAccountState(
    account = person?.account,
    blocked = person?.let { blocked[it.account.id] }.orEmpty().mapNotNull { face(it) },
)

internal fun Ledger.houseState(account: Account?): HouseState {
    val role = account?.role ?: Role.Visitor
    fun reads(ask: HouseAsk): Boolean = houseRefusal(role, ask) == null
    return HouseState(
        open = parts.filterValues { it.opensFor(account?.id) }.keys,
        finds = role.findsAPerson,
        browses = role.browsesAccounts,
        record = if (houseRefusal(role, HouseAsk.ReadRecord) == null) {
            record.reversed().map { RecordLine(it, face(it.by), face(it.of)) }
        } else {
            null
        },
        parts = if (reads(HouseAsk.ReadParts)) parts.map { PartRow(it.key, it.value) } else null,
        // A part's lines are read with the record they belong to.
        opened = if (reads(HouseAsk.ReadRecord)) {
            opened.reversed().map { PartLine(it, face(it.by), it.of?.let(::face)) }
        } else {
            null
        },
        subjects = asked.takeIf { reads(HouseAsk.ReadSubjects) },
        announcement = announcement.takeIf { reads(HouseAsk.ReadAnnouncement) },
        // "When on, everyone sees it": whoever the phone is told of the house for.
        line = announcement.line,
    )
}

/** A person as [by] may see them, with the roles [by] may give them now. */
internal fun Ledger.row(by: Holder, person: Person): PersonRow {
    val of = Holder(person.account.id, person.account.role)
    return PersonRow(
        face = person.account.face,
        number = person.account.number,
        role = person.account.role,
        since = person.account.since,
        fullName = person.fullName.takeIf { by.role.seesFullNames },
        email = person.email.takeIf { by.role.seesEmails },
        canBe = Role.entries.filter { changeRole(by, of, it, now) is RoleOutcome.Given }.toSet(),
    )
}

internal fun Ledger.page(kept: KeptRequest): RequestPage? {
    val person = people[kept.request.person] ?: return null
    return RequestPage(
        request = kept.request,
        person = person.account.face,
        memberSince = person.account.since,
        form = kept.form,
        conversation = kept.conversation,
        declinedWith = kept.declinedWith,
    )
}

internal fun Ledger.requestsState(account: Account?): RequestsState {
    if (account == null) return RequestsState()
    val me = Holder(account.id, account.role)
    fun reads(kept: KeptRequest): Boolean =
        decideRequest(
            kept.request,
            holder(kept.request.person),
            me,
            RequestAsk.Read,
            now,
            numbers,
        ) is RequestOutcome.Done
    return RequestsState(
        mine = requests[account.id]?.takeIf { reads(it) }?.let { page(it) },
        toAnswer = if (account.role.givesTheRecitersRole) {
            requests.values.filter { it.request.person != account.id && reads(it) }
                .sortedWith(compareByDescending<KeptRequest> { it.request.since }.thenBy { it.request.person.value })
                .mapNotNull { page(it) }
        } else {
            null
        },
        served = true,
    )
}

/** The lives on air first, then those to come by their hour; one that is over is on no card. */
internal fun Ledger.schedule(person: PersonId?): ScheduleState.Known = ScheduleState.Known(
    lives = lives.values.filter { it.phase != Phase.Ended }
        .sortedWith(compareBy<LiveState> { !it.phase.running }.thenBy { it.at ?: it.openedAt }.thenBy { it.id.value })
        .map { live ->
            LiveCard(
                id = live.id,
                title = live.plan.title,
                portion = live.plan.portion,
                reciter = face(live.reciter) ?: Face(live.reciter, name = null, picture = null),
                at = live.at,
                repeat = live.plan.repeat,
                phase = live.phase,
                listeners = live.listeners,
                reminded = person != null && person in reminded[live.id].orEmpty(),
            )
        },
    everyLive = person != null && person in everyLive,
    asOf = now,
)

/** The live as the rules cut it for [viewer], with the faces of the people that cut names, and of those [told] does. */
internal fun Ledger.seen(live: LiveState, viewer: Asker, told: List<Notice> = emptyList()): SeenLive {
    val view = live.seenBy(viewer, blocked[viewer.id].orEmpty())
    return SeenLive(
        view = view,
        faces = (view.named + told.mapNotNull { it.names }).mapNotNull { id -> face(id)?.let { id to it } }.toMap(),
        subjects = subjectsOf[live.id].orEmpty().filter { it.id in view.subjects },
        voices = if (!namesVoices) {
            emptyMap()
        } else {
            view.stage.associate { seat -> seat.person to StandInHouse.voiceOf(seat.person, live.id) }
        },
    )
}

/** A pass is good until its time, and while the rules would still give it. */
internal fun Ledger.stillGood(state: PassState, asker: Asker): PassState {
    val pass = (state as? PassState.Given)?.pass ?: return state
    val refused = when (val room = pass.room) {
        is VoiceRoom.OfLive -> lives[room.live]?.voiceRefusal(asker) != null || room.live !in lives
        is VoiceRoom.OfRequest ->
            decideRequest(
                requests[room.person]?.request,
                holder(room.person),
                Holder(asker.id, asker.role),
                RequestAsk.EnterRoom,
                now,
                numbers,
            ) !is RequestOutcome.Done
    }
    return if (refused || now >= pass.until) PassState.None else state
}
