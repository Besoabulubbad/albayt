package app.albayt.core.live

/**
 * What one phone is sent of a live. The service holds the whole [LiveState]; this is its cut for one person on one
 * phone, and the cut is a rule like any other: the same function makes it where it is believed, so that who asked a
 * question, who reported and who set a place never leave the service (docs/testing/live.md, the promises).
 *
 * None of these types has a field for them, so a phone cannot be sent what it must not hold.
 */
data class LiveView(
    val id: LiveId,
    val title: String,
    val portion: Portion,
    val reciter: PersonId,
    val phase: Phase,
    /** Grows with every change of the live, so that of two views the newer can be told. */
    val revision: Long,
    val asOf: Moment,
    /** The moment it was announced for, or null for a live set to begin at once. */
    val at: Moment?,
    val beganAt: Moment?,
    val endedAt: Moment?,
    val endReason: EndReason?,
    /** «يستمعون». */
    val listeners: Int,
    val stage: List<Seat>,
    val chatOpen: Boolean,
    /** The messages this person is shown; none for a phone that is not inside. */
    val messages: List<SeenMessage>,
    /**
     * The ayah listeners are shown: the place while reciting, the fixed ayah in a break, and otherwise nothing. It
     * was set by the reciter or a moderator, or was heard and taken by the tracking's rules, or it is null: listeners
     * never see a guessed verse.
     */
    val place: Ayah?,
    /** Every ayah that was shown in a break. */
    val shown: Set<Ayah>,
    val subjects: Set<SubjectId>,
    val numbers: LiveNumbers,
    val me: Self,
    /** What only the reciter and the moderators inside are sent, or null for anyone else. */
    val running: Running?,
    /**
     * Those of the people this cut names who run the live now, beside its reciter: everyone may know whose word it is.
     * It says that they do and nothing more of their role; and one who is named nowhere in it is not in this either, so
     * a moderator who only listens is not given away. It is empty where the service does not say (one older than the
     * app).
     */
    val moderators: Set<PersonId> = emptySet(),
    /** How many times a person has put the place ([LiveState.placeCount]). 0 from a service older than the app. */
    val placeCount: Int = 0,
    /**
     * The service knows «أعجبني» and «لم يعجبني» ([ChatAsk.React]). False from one older than the app, which a phone
     * then does not ask for them.
     */
    val reactions: Boolean = false,
    /**
     * The service knows a message that answers another and one that names people ([ChatAsk.Write]'s `replyTo` and
     * `mentions`). False from one older than the app, which would write such a message without them.
     */
    val replies: Boolean = false,
)

/** A message as a phone is sent it: without who reported it, and without who liked it or did not. */
data class SeenMessage(
    val id: MessageId,
    val by: PersonId,
    val text: String,
    val at: Moment,
    /** This person reported it: their own report is theirs to see, and to take back for five seconds. */
    val reportedByMe: Boolean,
    /** How many said «أعجبني»: everyone is sent it. */
    val likes: Int = 0,
    /** What this person said of it themselves. */
    val mine: Reaction? = null,
    /**
     * How many said «لم يعجبني»: sent to those who run the live and to nobody else, the writer neither. Nobody is
     * shown a count against them.
     */
    val dislikes: Int? = null,
    /** The message it answers. A phone quotes it where it holds it. */
    val replyTo: MessageId? = null,
    /** The people it names, each where the name stands in [text]: they are in the words for everybody to read. */
    val mentions: List<Mention> = emptyList(),
)

/** How the viewer is in the live. */
data class Self(
    val person: PersonId,
    val role: Role,
    /** How this phone is in the live, or null when it is not. */
    val way: Way?,
    /** This phone lost its connection and is trying to return. */
    val returning: Boolean,
    val isReciter: Boolean,
    /** Holds a moderator's tools here and now. */
    val moderates: Boolean,
    /** The person's seat on the stage, on whichever of their phones it is. */
    val seat: Seat?,
    /** The seat is on this phone: only here does the microphone open. */
    val seatIsHere: Boolean,
    val handUp: Boolean,
    val stoppedWriting: Boolean,
    /** Removed from this live: its card says so, and nothing can be asked of it until it ends. */
    val removed: Boolean,
    /** The questions this person asked, which are theirs to see. */
    val asked: Set<Asked>,
    /** The ayah the reciter chose to show in the next break («اعرضها»): his alone until then. */
    val chosen: Ayah?,
)

data class Asked(val ayah: Ayah, val subject: SubjectId)

/** A reported message for those who run the live: how many reported it, never who. */
data class ReportedMessage(
    val id: MessageId,
    val by: PersonId,
    val text: String,
    val at: Moment,
    val reports: Int,
    val hidden: Boolean,
)

/** What the reciter and the moderators inside are sent beyond what everyone is. */
data class Running(
    val hands: List<Hand>,
    /** Questions by ayah and subject: a count, never who asked. */
    val questions: Map<Ayah, Map<SubjectId, Int>>,
    val reportedMessages: List<ReportedMessage>,
    /** People reported with no message, and by how many. */
    val reportedPeople: Map<PersonId, Int>,
    val stoppedWriting: Set<PersonId>,
    val removed: Set<PersonId>,
)

/**
 * The live as [viewer] is sent it on the phone the view is for. [blocked] is the list the service keeps with the
 * viewer's account, across lives.
 */
fun LiveState.seenBy(viewer: Asker, blocked: Set<PersonId> = emptySet()): LiveView {
    val link = linkOf(viewer)
    val inside = link?.way == Way.Inside
    val runsIt = inside && link?.lostAt == null && (isReciter(viewer.id) || moderates(viewer.id))
    val seat = seatOf(viewer.id)
    val cut = LiveView(
        id = id,
        title = plan.title,
        portion = plan.portion,
        reciter = reciter,
        phase = phase,
        revision = revision,
        asOf = asOf,
        at = at,
        beganAt = beganAt,
        endedAt = endedAt,
        endReason = endReason,
        listeners = listeners,
        stage = stage,
        chatOpen = chat.open,
        messages = if (inside) chatFor(viewer.id, blocked).map { it.seenBy(viewer.id, runsIt) } else emptyList(),
        place = shownToListeners,
        placeCount = placeCount,
        shown = everShown,
        subjects = subjects,
        numbers = numbers,
        me = Self(
            person = viewer.id,
            role = viewer.role,
            way = link?.way,
            returning = link?.lostAt != null,
            isReciter = isReciter(viewer.id),
            moderates = runsIt && moderates(viewer.id),
            seat = seat,
            seatIsHere = seat?.device == viewer.device,
            handUp = handOf(viewer.id) != null,
            stoppedWriting = viewer.id in chat.stopped,
            removed = viewer.id in removed,
            asked = questions.filter { it.by == viewer.id }.map { Asked(it.ayah, it.subject) }.toSet(),
            chosen = chosen?.ayah.takeIf { isReciter(viewer.id) },
        ),
        running = if (runsIt) running() else null,
        reactions = true,
        replies = true,
    )
    return cut.copy(moderators = cut.named.filterTo(LinkedHashSet()) { !isReciter(it) && moderates(it) })
}

private fun Message.seenBy(viewer: PersonId, runsIt: Boolean) = SeenMessage(
    id = id,
    by = by,
    text = text,
    at = at,
    reportedByMe = viewer in reports,
    likes = likes.size,
    mine = reactionOf(viewer),
    dislikes = dislikes.size.takeIf { runsIt },
    replyTo = replyTo,
    mentions = mentions,
)

private fun LiveState.running() = Running(
    hands = hands,
    questions = questionCounts(),
    reportedMessages = reportedMessages.map {
        ReportedMessage(it.id, it.by, it.text, it.at, it.reports.size, isHidden(it))
    },
    reportedPeople = chat.reportedPeople.mapValues { it.value.size }.filterValues { it > 0 },
    stoppedWriting = chat.stopped,
    removed = removed,
)

/** Everyone this cut names: the people whose faces the phone is sent with it, and nobody besides. */
val LiveView.named: Set<PersonId>
    get() = buildSet {
        add(reciter)
        stage.forEach { add(it.person) }
        messages.forEach { add(it.by) }
        running?.let { running ->
            running.hands.forEach { add(it.person) }
            running.reportedMessages.forEach { add(it.by) }
            addAll(running.reportedPeople.keys)
            addAll(running.stoppedWriting)
            addAll(running.removed)
        }
    }

/**
 * The same cut once the live is over, for a phone that learns only that it ended, how and when: what [seenBy] gives
 * of an ended live to whoever held this cut. So a service that keeps nothing of a live that is over but its end can
 * still have every phone in it say so (docs/specs/realtime.md, "A live, on Firebase").
 */
fun LiveView.ended(reason: EndReason, at: Moment, revision: Long): LiveView = copy(
    phase = Phase.Ended,
    revision = revision,
    asOf = later(asOf, at),
    endedAt = at,
    endReason = reason,
    listeners = 0,
    stage = emptyList(),
    chatOpen = false,
    messages = emptyList(),
    place = null,
    me = me.copy(
        way = null,
        returning = false,
        moderates = false,
        seat = null,
        seatIsHere = false,
        handUp = false,
        stoppedWriting = false,
        chosen = null,
    ),
    running = null,
    moderators = emptySet(),
)

/**
 * Whether [person] is among those [audience] names, in this live as it stands. The people who asked to be reminded
 * and the service itself are told outside a live, by the service, so nobody in it hears those.
 */
fun LiveState.hears(audience: Audience, person: PersonId): Boolean = when (audience) {
    Audience.Everyone -> person in people
    Audience.ThoseWhoRun -> isReciter(person) && isInside(person) || moderates(person)
    Audience.TheReciter -> isReciter(person)
    is Audience.OnlyTo -> audience.person == person
    Audience.Reminded, Audience.TheService -> false
}

/**
 * Whether [by]'s phone may be given the pass into this live's voice, or why not. The voice is for a live that
 * runs, and for a phone that the live holds: a pass is never given ahead of entering, to a removed person, or
 * for the chat kept after a live, which has no sound.
 */
fun LiveState.voiceRefusal(by: Asker): Refusal? {
    val link = linkOf(by)
    return when {
        phase == Phase.Ended || phase == Phase.AfterChat -> Refusal.LiveEnded
        by.id in removed -> Refusal.Removed
        !phase.running -> Refusal.NotBegun
        link == null || link.lostAt != null -> Refusal.NotInTheLive
        else -> null
    }
}
