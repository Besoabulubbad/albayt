package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.Ask
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.Notice
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/**
 * A build with no service behind it, which is every published build until the service exists. "The app says only
 * what is true of its build" (ADR 0048; the map of stage 5, point 29): there is no session at all, so nobody is
 * signed in and no way to sign in is offered; there is no schedule to show, not even an empty one; no part of the
 * app is said to be open or closed.
 *
 * Nothing in such a build offers a control that asks the service, so nothing here is ever asked. A request that
 * arrives all the same is a fault of the app, and is answered as one: the cause "unexpected". Sign-in is the one
 * request with a reason of its own, "not offered".
 */
object NoService : Realtime {

    private val notHere: Answer<Nothing, Nothing> = Answer.Failed(Cause.Unexpected)

    override val session: Session = object : Session {
        override val state: StateFlow<SessionState> = MutableStateFlow(SessionState.SignedOut(offered = emptySet()))
        override suspend fun signIn(with: SignInProvider) = Answer.Refused(SessionRefusal.NotOffered)
        override suspend fun signOut() = Answer.Refused(SessionRefusal.NotSignedIn)
        override suspend fun deleteAccount() = Answer.Refused(AccountRefusal.NeedsAccount)
    }

    override val account: OwnAccount = object : OwnAccount {
        override val state: StateFlow<OwnAccountState> = MutableStateFlow(OwnAccountState(account = null))
        override suspend fun setName(name: String) = Answer.Refused(AccountRefusal.NeedsAccount)
        override suspend fun setPicture(picture: Int?) = Answer.Refused(AccountRefusal.NeedsAccount)
        override suspend fun unblock(person: PersonId) = Answer.Refused(AccountRefusal.NeedsAccount)
    }

    override val house: House = object : House {
        override val state: StateFlow<HouseState> = MutableStateFlow(HouseState())
        override suspend fun everyone() = Answer.Refused(HouseRefusal.NeedsAccount)
        override suspend fun find(words: String) = Answer.Refused(HouseRefusal.NeedsAccount)
        override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> =
            Answer.Refused(RoleRefusal.GivesNothing)

        override suspend fun setPart(part: PartId, access: PartAccess) = Answer.Refused(HouseRefusal.NeedsAccount)
        override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean) =
            Answer.Refused(HouseRefusal.NeedsAccount)

        override suspend fun chosen(part: PartId) = Answer.Refused(HouseRefusal.NeedsAccount)
        override suspend fun setSubjects(read: List<QuestionSubject>, to: List<SubjectDraft>) =
            Answer.Refused(SubjectsRefusal.NeedsAccount)

        override suspend fun setAnnouncement(text: String, shown: Boolean) =
            Answer.Refused(AnnouncementRefusal.NeedsAccount)

        override suspend fun tellLine(read: String) = Answer.Refused(TellingRefusal.NeedsAccount)

        override suspend fun refresh() = Answer.Refused(HouseRefusal.NeedsAccount)
    }

    override val schedule: Schedule = object : Schedule {
        override val state: StateFlow<ScheduleState> = MutableStateFlow(ScheduleState.NotHere)
        override suspend fun refresh() = notHere
        override suspend fun remind(live: LiveId, on: Boolean) = notHere
        override suspend fun tellOfEveryLive(on: Boolean) = notHere
        override suspend fun set(plan: Plan, at: Moment?) = Answer.Refused(Refusal.NeedsAccount)
        override suspend fun change(live: LiveId, plan: Plan, at: Moment) = Answer.Refused(Refusal.NeedsAccount)
        override suspend fun cancel(live: LiveId) = Answer.Refused(Refusal.NeedsAccount)
    }

    override val requests: RecitingRequests = object : RecitingRequests {
        private val needsAccount = Answer.Refused(RequestRefusal.NeedsAccount)
        override val state: StateFlow<RequestsState> = MutableStateFlow(RequestsState())
        override suspend fun refresh() = needsAccount
        override suspend fun begin() = needsAccount
        override suspend fun write(form: RequestForm) = needsAccount
        override suspend fun send() = needsAccount
        override suspend fun takeBack() = needsAccount
        override suspend fun say(of: PersonId, text: String) = needsAccount
        override suspend fun accept(of: PersonId) = needsAccount
        override suspend fun decline(of: PersonId, with: String?) = needsAccount
        override suspend fun openRoom(of: PersonId, open: Boolean) = needsAccount
        override suspend fun enterRoom(of: PersonId) = needsAccount
    }

    override val lives: Lives = object : Lives {
        override val state: StateFlow<LiveLink> = MutableStateFlow(LiveLink.Out)
        override val told: Flow<Notice> = emptyFlow()
        override suspend fun ask(live: LiveId, ask: Ask) = notHere
    }

    override val voice: VoiceDoor = object : VoiceDoor {
        override val state: StateFlow<PassState> = MutableStateFlow(PassState.None)
        override suspend fun ask(room: VoiceRoom) = notHere
        override fun handBack() = Unit
    }

    /** Nothing tells such a phone of anything, so nothing of a notice is offered or promised by it. */
    override val notices: Notices = object : Notices {
        override val state: StateFlow<NoticesState> = MutableStateFlow(NoticesState.NotHere)
        override suspend fun want(on: Boolean) = notHere
        override suspend fun leaveAnswered() = Unit
    }
}
