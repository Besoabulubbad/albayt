package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.DeviceId
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LiveView
import app.albayt.core.live.Moment
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way
import app.albayt.core.live.crossing.asTree
import app.albayt.core.live.crossing.ayahFrom
import app.albayt.core.live.crossing.liveViewFrom
import app.albayt.core.live.crossing.noticeFrom
import app.albayt.core.live.ended
import app.albayt.core.live.names
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Subject
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlin.concurrent.Volatile
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** What [LivesOnFirebase] tells the rest of this side of the seam. */
internal interface LivesNews {
    /** The live as the service now has it: the schedule's card of it says the same. */
    suspend fun seen(view: LiveView)

    /** This person blocked [face] («احجب»): the list is the account's. */
    fun blocked(face: Face)

    /** How this phone is in a live has changed: what hangs on it (the pass into its sound) is looked at again. */
    fun moved()
}

/**
 * A live on Firebase (docs/specs/realtime.md, "A live, on Firebase"; ADR 0054, ADR 0059): the seam's [Lives] over
 * the function `house`, asked as the schedule is.
 *
 * - **The service decides, every time.** A request leaves as the rules name it, and comes back with their refusal or
 *   with this person's own cut of the live. Nothing is judged here and nothing is guessed.
 * - **There is no listener on a database.** The phone learns that something changed from the voice room's word, the
 *   number of the live's state ([voice]): a higher one than it holds, and it asks for its cut. In no room it asks at
 *   an interval the service states, and in one too, more rarely, which is how the service knows it is still there.
 * - **Order of arrival means nothing.** A state is taken only when its number is higher than the one held, and of
 *   two with one number the one that was asked for later.
 * - **The chat comes a part at a time** ([HeldChat]) from a service that keeps it apart from the live: this phone says
 *   how far it has read. At the room's word it asks for the chat alone, and the service answers with the live where
 *   more than the chat moved. From an older service the chat stands in each cut, whole, as before.
 * - **The ayah that was heard is not the service's to send.** The Mac says it in the live's room ([voice]), to every
 *   phone at once, and it stands before the service's place until a person puts another ([HeardPlace]). A phone in no
 *   room is given it with the service's answer that nothing is newer.
 * - **A connection that is lost** is found at the next asking, or at once where the phone itself says that it has none
 *   ([lookNow]). It is tried again at once, and is then [LiveLink.Returning] with the live as it was
 *   last seen, until the rules' thirty seconds have passed: [LiveLink.Lost]. A service that let the phone go
 *   meanwhile is entered again, the way the phone was in.
 * - **A phone nobody is signed in on asks nobody** (ADR 0057): it is in no live, and every request is answered that
 *   it needs an account. Who signs out in a live has left it.
 * - **The service sends nothing of a live that is over but how it ended,** so the phone says of the live it held what
 *   the rules say of one that ended.
 *
 * [me] is who is signed in, or null; [ask] is one request to `house` as that person; [ended] is told when the
 * service no longer knows them; [blocked] is whom they blocked; [phone] is this phone as a live knows it, the one the
 * pass into the sound is asked with; [voice] is the sound this phone is in.
 */
@Suppress("TooManyFunctions", "LongParameterList") // the asks, the watch, and what is read of each answer
internal class LivesOnFirebase(
    private val me: () -> Account?,
    private val ask: suspend (JsonObject) -> Asked,
    private val ended: suspend () -> Unit,
    private val phone: DeviceId,
    private val scope: CoroutineScope,
    private val voice: StateFlow<VoiceState>,
    private val news: LivesNews,
    private val blocked: () -> Set<PersonId> = { emptySet() },
    private val clock: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) : Lives {

    /** The live this phone is in, as it was last sent it. */
    private class Following(
        val live: LiveId,
        var held: SeenLive,
        var asked: Long,
        clock: TimeSource.WithComparableMarks,
        blocked: () -> Set<PersonId>,
    ) {
        private val now = clock.markNow()

        /** Where the Mac heard the reciter, if it hears him. [held] is the service's own word and does not have it. */
        val place = HeardPlace(clock)

        /** The live as it is shown: as it is held, at the place this phone was told last. */
        fun shown(): SeenLive = place.into(held)

        val number: Long get() = held.view.revision

        /** Its chat, where the service sends it apart from the live; null for a service that does not. */
        var chat: HeldChat? = null
        private val ownChat = HeldChat(blocked)

        /** The number the room's word named, when that alone is what the live is asked about for. */
        var word: Long? = null

        /**
         * The word this phone asks for the chat alone at, once: of a service that keeps the chat apart, which answers
         * with the live where more than the chat moved. Null when it is to ask for the live.
         */
        fun wordOfTheChat(): Long? = word.takeIf { chat != null && missed == 0 }.also { word = null }

        /** [got]'s chat is taken, and whether the service sends it apart. */
        fun readsOf(got: OfTheChat) {
            chat = ownChat.takeIf { got != OfTheChat.InTheCut }
            if (got is OfTheChat.Part) ownChat.take(got)
        }

        /** The last number whose notices were said. */
        var told = held.view.revision
        var way: Way = held.view.me.way ?: Way.Inside

        /** How often the service wants to hear of this phone: in the live's voice room, and out of it. */
        var every: Duration = APART
        var apartEvery: Duration = APART

        /** When the service was last asked about this live, and what [stirred] was then. */
        var lookedAt: ComparableTimeMark = now

        /** When it last heard that this phone is there, which an asking for the chat alone does not say. */
        var heardAt: ComparableTimeMark = now
        var stirs = 0

        /** When the connection was first missed, how often it was since, and how often since the last word to look. */
        var missedAt: ComparableTimeMark? = null
        var missed = 0
        var missedLately = 0
        var watching: Job? = null
        var placing: Job? = null

        /**
         * The faces of whomever a notice named to this phone in this live. One answer brings each, it may be one that
         * is not held (it arrived late), and the page reads the notice after it: so they stay.
         */
        private var named: Map<PersonId, Face> = emptyMap()

        /** [held] from here on, with what [got] says of whom its notices name. */
        fun meets(got: Got.Cut) {
            named = named + got.told.mapNotNull { (_, notice) -> notice.names }
                .mapNotNull { id -> got.seen.faces[id]?.let { id to it } }
            held = held.copy(faces = named + held.faces)
        }
    }

    /** An answer to one of the two asks. */
    private sealed interface Got {
        val number: Long

        class Cut(
            val seen: SeenLive,
            val told: List<Pair<Long, Notice>>,
            val every: Duration,
            val apart: Duration,
            val chat: OfTheChat,
        ) : Got {
            override val number: Long get() = seen.view.revision
        }

        /** The chat alone: what came into it, and what the people it names are called and are. */
        class Chat(
            override val number: Long,
            val part: OfTheChat.Part,
            val faces: Map<PersonId, Face>,
            val moderators: Set<PersonId>,
        ) : Got

        /** Nothing is newer than this phone holds. The place moves without a number, and comes with it: [place]. */
        class Same(override val number: Long, val place: Put?) : Got
        class Over(override val number: Long, val reason: EndReason, val at: Moment) : Got
    }

    /** The place as the service has it: an ayah, on so many places put by a person. */
    private data class Put(val ayah: Ayah, val count: Int)

    private val gate = Mutex()

    @Volatile
    private var following: Following? = null
    private var asks = 0L
    private var whose: PersonId? = null

    /** Grows when the watch should look now: a refusal showed that what this phone holds is out of date. */
    private val stirred = MutableStateFlow(0)

    private val shown = MutableStateFlow<LiveLink>(LiveLink.Out)
    override val state: StateFlow<LiveLink> = shown

    private val toldHere =
        MutableSharedFlow<Notice>(extraBufferCapacity = TOLD_KEPT, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val told: Flow<Notice> = toldHere

    /** Who is signed in changed: the live one person was in is not the next one's. */
    fun follow(account: Account?) {
        if (account?.id == whose) return
        whose = account?.id
        stop(LiveLink.Out)
    }

    /** Whether the rules would still give this phone the pass into [live]'s sound, as the live was last sent. */
    fun holds(live: LiveId): Boolean =
        following?.takeIf { it.live == live }?.held?.view.let { it != null && it.phase.running && it.me.way != null }

    /** Signing out: the live is left while the service still knows who asks. It does not wait long, or fail. */
    suspend fun leaving() {
        val live = following?.live ?: return
        within(LEAVING) { send(live, PresenceAsk.Leave) }
        stop(LiveLink.Out)
    }

    /** [work], or null when it took longer than [time] by the clock of this side's own work, whoever waits for it. */
    private suspend fun <T> within(time: Duration, work: suspend () -> T): T? =
        withContext(scope.coroutineContext.minusKey(Job)) { withTimeoutOrNull(time) { work() } }

    /**
     * Asks for the live again now: at a return to the app, and when the account's own list changed ([whole]: also
     * what this phone holds already is sent again).
     */
    suspend fun again(whole: Boolean = false) {
        following?.let { look(it, whole) }
    }

    /**
     * Something says that this phone may be cut off: its live is asked about at once, and not when it was next due. So
     * a person who hears nothing any more is told why within a second or two, whatever the moment of the cut.
     */
    fun lookNow() {
        stirred.value += 1
    }

    // A request.

    override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> {
        if (me() == null) return Answer.Refused(Refusal.NeedsAccount)
        val coming = ask is PresenceAsk.Enter || ask == StateAsk.Begin
        if (coming) leaveTheOther(live)
        if (ask is PresenceAsk.Enter && following == null) shown.value = LiveLink.Joining(live)
        try {
            return asked(live, ask, again = true)
        } finally {
            withContext(NonCancellable) {
                // Leaving ends the following whatever was answered. A phone that left without the service hearing of
                // it is, to the service, a phone it hears from no more.
                if (ask == PresenceAsk.Leave && following?.live == live) stop(LiveLink.Out)
                // Joining ended with this phone in no live.
                if (following == null) shown.compareAndSet(LiveLink.Joining(live), LiveLink.Out)
            }
        }
    }

    /** A phone follows one live at a time: entering another, or beginning one, leaves the first. */
    private suspend fun leaveTheOther(live: LiveId) {
        val other = following?.live?.takeIf { it != live } ?: return
        stop(LiveLink.Out)
        send(other, PresenceAsk.Leave)
    }

    private suspend fun send(live: LiveId, what: Ask): Asked = ask(
        buildJsonObject {
            put("ask", "live")
            put("live", live.value)
            put("phone", phone.value)
            put("what", what.asTree().asJson())
            val mine = following?.takeIf { it.live == live }
            mine?.let { put("newer", it.number) }
            reading(mine)
        },
    )

    /** How far this phone has read the live's chat, and whether its person blocked anybody. */
    private fun JsonObjectBuilder.reading(mine: Following?) {
        put("chat", mine?.chat?.upTo)
        put("blocked", if (blocked().isEmpty()) 0 else 1)
    }

    /** One request and what comes of it. [again]: it may be asked once more, after what stood in its way is mended. */
    private suspend fun asked(live: LiveId, what: Ask, again: Boolean): Answer<Unit, Refusal> {
        val order = nextAsk()
        return when (val said = send(live, what)) {
            is Asked.Done -> granted(live, what, said.given, order)
            is Asked.Refused -> {
                val why = Refusal.entries.firstOrNull { it.name == said.why }
                if (why == null) Answer.Failed(Cause.Unexpected) else refused(live, what, why, again)
            }
            is Asked.Unknown -> Answer.Refused(Refusal.NeedsAccount).also { ended() }
            is Asked.Failed -> Answer.Failed(said.cause)
        }
    }

    private suspend fun granted(live: LiveId, what: Ask, given: JsonObject, order: Long): Answer<Unit, Refusal> {
        val got = read(given) ?: return Answer.Failed(Cause.Unexpected)
        if (what is ChatAsk.Block) noteBlocked(what.person)
        // A live that was left is followed no more: only its card is told what it became.
        if (what == PresenceAsk.Leave) (got as? Got.Cut)?.let { news.seen(it.seen.view) } else take(live, got, order)
        return Answer.Done(Unit)
    }

    /** What the rules refused, once what a phone can mend by itself is mended; the state then says it first. */
    private suspend fun refused(live: LiveId, what: Ask, why: Refusal, again: Boolean): Answer<Unit, Refusal> {
        val mine = following?.takeIf { it.live == live }
        val coming = what is PresenceAsk.Enter || what == StateAsk.Begin
        return when {
            what == PresenceAsk.Leave -> null
            // It was granted before and its answer was lost on the way: the phone is in the live, and is shown it.
            why == Refusal.AlreadySo && coming && mine == null -> Answer.Done(Unit).takeIf { lookIn(live) }
            why == Refusal.NotInTheLive && mine != null && again -> backIn(mine, what)
            else -> {
                if (why == Refusal.LiveEnded || why == Refusal.Removed) mine?.let { look(it) } else stirred.value += 1
                null
            }
        } ?: Answer.Refused(why)
    }

    /** The service let this phone go while it was not heard from: it enters as it was, and [what] is asked again. */
    private suspend fun backIn(mine: Following, what: Ask): Answer<Unit, Refusal>? =
        when (asked(mine.live, PresenceAsk.Enter(mine.way), again = false)) {
            is Answer.Done -> asked(mine.live, what, again = false)
            else -> null
        }

    private fun noteBlocked(person: PersonId) {
        news.blocked(following?.held?.faces?.get(person) ?: Face(person, name = null, picture = null))
    }

    // The live as it is sent.

    private suspend fun nextAsk(): Long = gate.withLock { ++asks }

    /**
     * What the service answered to the ask numbered [order] takes its place, if it is newer than what is held. An
     * answer that finds this phone in the live, and following none, is where the following begins.
     */
    private suspend fun take(live: LiveId, got: Got, order: Long) {
        val view = gate.withLock {
            val mine = following?.takeIf { it.live == live }
            when {
                mine != null -> took(mine, got, order)
                following == null && me() != null && got is Got.Cut && got.seen.view.me.way != null ->
                    began(live, got, order)
                else -> (got as? Got.Cut)?.seen?.view
            }
        }
        news.moved()
        if (view != null) news.seen(view)
    }

    private fun began(live: LiveId, got: Got.Cut, order: Long): LiveView {
        val mine = Following(live, got.seen, order, clock, blocked)
        mine.readsOf(got.chat)
        mine.held = withTheChat(mine, got.seen, got.seen)
        mine.every = got.every
        mine.apartEvery = got.apart
        mine.meets(got)
        following = mine
        shown.value = LiveLink.In(mine.shown())
        got.told.forEach { (_, notice) -> toldHere.tryEmit(notice) }
        mine.watching = scope.launch { watch(mine) }
        mine.placing = scope.launch { followThePlace(mine) }
        return mine.held.view
    }

    /** [live] with the chat this phone holds, where the service sends it apart; [had] is what was shown until now. */
    private fun withTheChat(mine: Following, live: SeenLive, had: SeenLive): SeenLive {
        val chat = mine.chat ?: return live
        val view = chat.into(live.view)
        return live.copy(view = view, faces = facesFor(view, had.faces, live.faces))
    }

    /** What is held gives way to [got], and what was told with it is said once. */
    private fun took(mine: Following, got: Got, order: Long): LiveView? {
        mine.missedAt = null
        mine.missed = 0
        mine.missedLately = 0
        mine.lookedAt = clock.markNow()
        if (got !is Got.Chat) mine.heardAt = mine.lookedAt
        val before = mine.held.view
        val newer = got.number > mine.number || got.number == mine.number && order > mine.asked
        if (newer && got !is Got.Same) mine.asked = order
        mine.held = heldAfter(mine, got, newer)
        if (got is Got.Cut) {
            paced(mine, got)
            mine.meets(got)
        }
        val now = mine.held.view
        shown.value = LiveLink.In(mine.shown())
        // After the live it came with, which has the face of whomever a notice names.
        if (got is Got.Cut) told(mine, got)
        // That it is over is all the service says of a live that is over: the notice of it is said here.
        if (before.phase.running && now.phase == Phase.Ended) {
            toldHere.tryEmit(Notice.Ended(now.endReason ?: EndReason.ReciterAway, chatKept = false))
        }
        return now.takeIf { newer }
    }

    /**
     * What this phone holds once it has [got]. The live gives way only to a [newer] one; the chat says by itself how
     * far it was read, whatever the answer's place among the others.
     */
    private fun heldAfter(mine: Following, got: Got, newer: Boolean): SeenLive {
        val had = mine.held
        return when (got) {
            is Got.Cut -> {
                mine.readsOf(got.chat)
                withTheChat(mine, if (newer) ran(got, had) else had.with(got.seen.faces), had)
            }
            is Got.Chat -> {
                mine.readsOf(got.part)
                withTheChat(mine, had.inTheChat(got), had)
            }
            is Got.Over -> if (newer) had.copy(view = had.view.ended(got.reason, got.at, got.number)) else had
            is Got.Same -> got.place?.takeIf { got.number == mine.number }?.let { had.at(it) } ?: had
        }
    }

    /** The live at [put], which moved since without a number. An older count is a person's word before the last. */
    private fun SeenLive.at(put: Put): SeenLive =
        if (put.count < view.placeCount) this else copy(view = view.copy(place = put.ayah, placeCount = put.count))

    /** The live as it is held, when an answer that is not newer had messages all the same: their writers' [faces]. */
    private fun SeenLive.with(faces: Map<PersonId, Face>): SeenLive = copy(faces = faces + this.faces)

    /**
     * The live as [got] has it. After a press that says nothing of the chat, those who run the live and wrote in it are
     * who they were, until this phone has asked once more, which such an answer has it do.
     */
    private fun ran(got: Got.Cut, had: SeenLive): SeenLive {
        if (got.chat != OfTheChat.NotSaid) return got.seen
        val writers = had.view.messages.mapTo(HashSet()) { it.by }
        val runs = got.seen.view.moderators + had.view.moderators.filter { it in writers }
        return got.seen.copy(view = got.seen.view.copy(moderators = runs))
    }

    /** What the chat's own answer says of the live: who its writers are, and the number it stands at. */
    private fun SeenLive.inTheChat(got: Got.Chat): SeenLive = copy(
        view = view.copy(revision = maxOf(view.revision, got.number), moderators = got.moderators),
        faces = faces + got.faces,
    )

    /** How often the service wants to be asked, and how this phone is in the live by its word. */
    private fun paced(mine: Following, got: Got.Cut) {
        mine.every = got.every
        mine.apartEvery = got.apart
        got.seen.view.me.way?.let { mine.way = it }
    }

    /** What was told with a cut, each notice once. */
    private fun told(mine: Following, got: Got.Cut) {
        got.told.filter { (number, _) -> number > mine.told }.forEach { (_, notice) -> toldHere.tryEmit(notice) }
        mine.told = maxOf(mine.told, got.told.maxOfOrNull { it.first } ?: 0)
    }

    /** This phone follows nothing any more, and says [link]. */
    private fun stop(link: LiveLink) {
        val mine = following
        following = null
        shown.value = link
        mine?.watching?.cancel()
        mine?.placing?.cancel()
        news.moved()
    }

    // The place that is heard: it moves in the live's room, with nothing asked of the service.

    /**
     * The live is shown again at each ayah the Mac says; and once more when it has said nothing for as long as the
     * rules wait, counted from his play when that came later.
     */
    private suspend fun followThePlace(mine: Following) {
        val recites = shown.map { it.seen?.view?.phase == Phase.Reciting }.distinctUntilChanged()
        val heard = voice.map { it.roomOf(mine.live)?.now?.heard }.distinctUntilChanged()
        combine(heard, recites) { said, _ -> said }.collectLatest { said ->
            said?.let { placed(mine) { place.told(it) } }
            mine.place.silentIn()?.let { left ->
                delay(left)
                placed(mine)
            }
        }
    }

    private suspend fun placed(mine: Following, first: Following.() -> Unit = {}) = gate.withLock {
        mine.first()
        if (following !== mine) return@withLock
        when (shown.value) {
            is LiveLink.In -> shown.value = LiveLink.In(mine.shown())
            is LiveLink.Returning -> shown.value = LiveLink.Returning(mine.shown())
            else -> Unit
        }
    }

    private val LiveLink.seen: SeenLive?
        get() = when (this) {
            is LiveLink.In -> seen
            is LiveLink.Returning -> seen
            LiveLink.Out, is LiveLink.Joining, is LiveLink.Lost -> null
        }

    // The watch: when to ask again though nobody asked.

    private suspend fun watch(mine: Following) {
        while (following === mine && !mine.held.view.done) {
            untilDue(mine)
            if (following === mine) look(mine)
        }
    }

    /** Nothing more is asked of a live that is over, or that this person was removed from. */
    private val LiveView.done: Boolean get() = phase == Phase.Ended || me.removed

    /** Waits until the room's word says there is something newer, or this phone is due to be heard from. */
    private suspend fun untilDue(mine: Following) {
        var due = false
        mine.word = null
        while (!due) {
            val inRoom = voice.value.roomOf(mine.live) != null
            // A miss is counted from the last asking, and when this phone is due from when it was last heard.
            val since = if (mine.missed > 0) mine.lookedAt else mine.heardAt
            val left = periodOf(mine, inRoom) - since.elapsedNow()
            due = when {
                left <= Duration.ZERO -> true
                // While the service is not reached, the room's word cannot be asked about any sooner. The phone's word
                // that it has a network again can.
                mine.missed > 0 -> true.also { withTimeoutOrNull(left) { stirred.first { it != mine.stirs } } }
                else -> withTimeoutOrNull(left) { changeOf(mine, inRoom) } ?: true
            }
        }
        // One asking for each change, and two a second at most when they come faster.
        delay((BETWEEN - mine.lookedAt.elapsedNow()).coerceAtLeast(Duration.ZERO))
    }

    private fun periodOf(mine: Following, inRoom: Boolean): Duration = when {
        mine.missedLately == 1 -> AT_ONCE
        mine.missed > 0 -> RETRY
        else -> if (inRoom) mine.every else mine.apartEvery
    }

    /**
     * True once there is something newer to ask for: a higher number, or the room let this phone go, which it does to
     * everyone when the live is over. False when this phone entered the live's room or left it by itself.
     */
    private suspend fun changeOf(mine: Following, inRoom: Boolean): Boolean =
        combine(voice, stirred) { state, stirs ->
            val room = state.roomOf(mine.live)
            val sentOut = inRoom && state is VoiceState.Out && state.room == VoiceRoom.OfLive(mine.live)
            val word = room?.now?.number ?: 0
            when {
                stirs != mine.stirs || sentOut -> true
                word > mine.number -> true.also { mine.word = word }
                (room != null) != inRoom -> false
                else -> null
            }
        }.filterNotNull().first()

    private fun VoiceState.roomOf(live: LiveId): VoiceState.In? =
        (this as? VoiceState.In)?.takeIf { it.room == VoiceRoom.OfLive(live) }

    /** "What is this live for me, newer than what I hold": and with it, that this phone is still there. */
    private suspend fun look(mine: Following, whole: Boolean = false) {
        val order = nextAsk()
        mine.lookedAt = clock.markNow()
        if (mine.stirs != stirred.value) mine.missedLately = 0
        mine.stirs = stirred.value
        val word = mine.wordOfTheChat().takeIf { !whole }
        if (word == null) mine.heardAt = mine.lookedAt
        val said = within(PATIENCE) { ask(looking(mine, whole, word)) }
        if (following !== mine) return
        when (said) {
            null -> missed(mine, Cause.Lost)
            is Asked.Failed -> missed(mine, said.cause)
            // Apart from the watch, which ends with the sign-in.
            is Asked.Unknown -> scope.launch { ended() }
            is Asked.Done -> read(said.given)?.let { take(mine.live, it, order) }
                ?: missed(mine, Cause.Unexpected)
            is Asked.Refused -> notIn(mine, said.why)
        }
    }

    /** The service says that this phone is not in [mine], and [why]. */
    private suspend fun notIn(mine: Following, why: String) {
        // Let go while it was not heard from: it enters again, the way it was in.
        if (why == Refusal.NotInTheLive.name) {
            val back = asked(mine.live, PresenceAsk.Enter(mine.way), again = false)
            if (back is Answer.Failed) missed(mine, back.cause)
            // The reciter's phone, when nobody would hear him: the voice server is gone. He enters again
            // once it is back, and until then the live waits for him, or ends, by the rules.
            if (back == Answer.Refused(Refusal.VoiceNotThere) && following === mine) {
                stop(LiveLink.Lost(mine.live, Cause.Service))
            }
        } else if (following === mine) {
            // A live the service has nothing of is one that is over.
            stop(LiveLink.Lost(mine.live, Cause.Gone))
        }
    }

    /** This phone is in the live already, by what the service says: it is shown it. */
    private suspend fun lookIn(live: LiveId): Boolean {
        val order = nextAsk()
        val said = ask(looking(live)) as? Asked.Done ?: return false
        val got = read(said.given) as? Got.Cut ?: return false
        take(live, got, order)
        return following?.live == live
    }

    private fun looking(mine: Following, whole: Boolean, word: Long?): JsonObject = buildJsonObject {
        put("ask", if (word == null) "seeLive" else "seeChat")
        put("live", mine.live.value)
        put("phone", phone.value)
        if (word != null) put("word", word)
        if (!whole) put("newer", mine.number)
        reading(mine.takeIf { !whole })
    }

    private fun looking(live: LiveId): JsonObject = buildJsonObject {
        put("ask", "seeLive")
        put("live", live.value)
        put("phone", phone.value)
        reading(null)
    }

    /**
     * The service was not reached. The first time is tried again at once and nothing is said; then the phone says
     * that it is returning, with the live as it was last seen, until the rules' time for it has passed.
     */
    private suspend fun missed(mine: Following, cause: Cause) = gate.withLock {
        if (following !== mine) return@withLock
        val since = mine.missedAt ?: clock.markNow().also { mine.missedAt = it }
        mine.missed += 1
        mine.missedLately += 1
        when {
            since.elapsedNow() >= GIVES_UP -> stop(LiveLink.Lost(mine.live, cause))
            mine.missed > 1 -> shown.value = LiveLink.Returning(mine.shown())
        }
    }

    // What is read of an answer. An answer that is not what it must be is no answer: nothing is guessed from it.

    private fun read(given: JsonObject): Got? {
        val number = given.long("number") ?: return null
        val over = given["over"] as? JsonObject
        return when {
            over != null -> over(number, over)
            (given["same"] as? JsonPrimitive)?.booleanOrNull == true -> Got.Same(number, put(given))
            "view" !in given -> chat(number, given)
            else -> cut(given)
        }
    }

    /** The place that came with "nothing is newer". A service older than the app sends none. */
    private fun put(given: JsonObject): Put? {
        val ayah = (given["place"] as? JsonObject)?.let { ayahFrom(it.asTree()) }
        val count = given.whole("placeCount")
        return if (ayah == null || count == null) null else Put(ayah, count)
    }

    private fun chat(number: Long, given: JsonObject): Got.Chat? {
        val part = ofTheChat(given) as? OfTheChat.Part
        val faces = faces(given)
        val runs = (given["moderators"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        return if (part == null || faces == null || runs == null) {
            null
        } else {
            Got.Chat(number, part, faces, runs.mapTo(LinkedHashSet(), ::PersonId))
        }
    }

    private fun faces(given: JsonObject): Map<PersonId, Face>? =
        (given["faces"] as? JsonObject)?.mapNotNull { (id, face) ->
            (face as? JsonObject)?.let { PersonId(id) to Face(PersonId(id), it.word("name"), it.whole("picture")) }
        }?.toMap()

    private fun over(number: Long, said: JsonObject): Got.Over? {
        val reason = EndReason.entries.firstOrNull { it.name == said.word("reason") }
        val at = said.long("at")
        return if (reason == null || at == null) null else Got.Over(number, reason, Moment(at))
    }

    @Suppress("ReturnCount") // each thing a cut must have, or the answer is not one
    private fun cut(given: JsonObject): Got.Cut? {
        val view = (given["view"] as? JsonObject)?.let { liveViewFrom(it.asTree()) } ?: return null
        val faces = faces(given) ?: return null
        val chat = ofTheChat(given) ?: return null
        val subjects = (given["subjects"] as? JsonArray)?.map { each ->
            val subject = each as? JsonObject
            Subject(
                id = SubjectId(subject?.word("id") ?: return null),
                name = subject.word("name") ?: return null,
                // Its line («معنى كلمة في الآية»), once the service sends it with the name.
                about = subject.word("about"),
            )
        } ?: return null
        // A notice this app does not know is left out: the state is whole without it.
        val told = (given["told"] as? JsonArray)?.mapNotNull { each ->
            val said = each as? JsonObject
            val number = said?.long("n")
            val notice = said?.let { noticeFrom(it.asTree()) }
            if (number == null || notice == null) null else number to notice
        } ?: return null
        return Got.Cut(
            seen = SeenLive(view, faces, subjects, voices(given)),
            told = told,
            every = given.long("every")?.milliseconds ?: APART,
            apart = given.long("apartEvery")?.milliseconds ?: APART,
            chat = chat,
        )
    }

    /** What the stage's people are called in the voice room. A service older than the app does not say it. */
    private fun voices(given: JsonObject): Map<PersonId, VoiceName> =
        (given["voices"] as? JsonObject).orEmpty().mapNotNull { (id, name) ->
            (name as? JsonPrimitive)?.contentOrNull?.let { PersonId(id) to VoiceName(it) }
        }.toMap()

    companion object {
        /** How long one asking of the watch is waited for: the reciter's phone must be heard from in ten seconds. */
        val PATIENCE = 5.seconds

        /** After a miss: once more at once, and then this often. */
        val AT_ONCE = 500.milliseconds
        val RETRY = 2.seconds

        /** Changes that come faster than this are asked for together. */
        val BETWEEN = 500.milliseconds

        /** The rules' own: "gives up after 30 seconds" (the answers, point 13). */
        val GIVES_UP = LiveNumbers().connectionGivesUpAfter

        /** How long a sign-out waits for the live to be left. */
        val LEAVING = 2.seconds

        /** How often a phone asks where the service did not say. */
        val APART = 10.seconds

        private const val TOLD_KEPT = 64
    }
}
