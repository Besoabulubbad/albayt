package app.albayt.feature.live

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.FailedTry
import app.albayt.core.common.Problem
import app.albayt.core.common.tryAgain
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.SoundState
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.live.Reaction
import app.albayt.core.live.Refusal
import app.albayt.core.live.Reported
import app.albayt.core.live.Way
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/**
 * The listener's page of one live (design v10 L3a with L3c, L3d, L3g, L3h, L4c, L5, L6, L6a, L6b, L6d, X2;
 * docs/specs/screens/live.md, "The listener's page"), over the seam's [Lives] (docs/specs/realtime.md, "A live").
 *
 * - **Opening the page is entering the live,** as a listener inside it. The page shows «جارٍ الدخول» at once; when
 *   no answer has come after the rules' ten seconds it says «تعذّر الدخول»; a failure is said with its cause; and
 *   what the rules refuse is said in that reason's own words: a live that has not begun, one that is over, a person
 *   who was removed.
 * - **It shows what the phone is sent, and never more.** The live's state, its stage and its count are the
 *   service's. A verse is shown only at a place the service sent, which a person set (the rules have no other);
 *   with none, or with an address the Quran does not have, the wheel shows no verse and says that the place is not
 *   known. The verses themselves are read from the verse data on the phone.
 * - **The wheel follows the recitation** until the person moves it ([LiveIntent.Browse]). It then holds the ayah
 *   they stopped on, and returns by a press or by itself after the rules' twenty seconds without a touch. A break
 *   has no wheel: the fixed ayah is the service's. The ayahs a wheel may roll through are read ahead of it, with
 *   their pages' fonts ([VersesAhead]).
 * - **A lost connection** is the seam's to say: while the phone tries again the live is held as it was last seen,
 *   and nothing on it can be moved; when it stops trying the page offers to enter again or to leave.
 * - **A live that has not begun is entered when it begins,** as the schedule says it: the page asks the schedule
 *   again with each minute's beat while it waits.
 * - **Closing the page does not end a live that is heard:** it goes on beside the app ([LiveBeside]), whichever way
 *   the page is closed. One that is not heard is left. Back asks a person on the stage first, because beside the live
 *   nobody has a seat. Opened over a live that is heard beside, the page shows it at once, with no gap in its sound;
 *   its buttons are off until the service has the phone inside.
 * - **The sound is not this page's** ([LiveSound]): it is told when the phone is in the live and when it has left,
 *   whether it ended, they were removed, or the phone stopped trying. A sound that failed is asked for again by itself
 *   when the phone's connection to the live returns and when the page comes back on screen, and by a press at any
 *   time. Where the phone needs its person's leave to reach the voice server, a sheet says why before the phone's own
 *   question.
 * - **The hand, the seat and the microphone** are [OwnSeat]'s, whole: this page shows where the person stands and
 *   hands on what they press.
 *
 * Nothing is counted here yet: the live's events wait for the tracking plan to say when each is sent.
 */
// The live it is, the three areas of the seam it shows, the verses and the ayah somebody names, the live after the
// page, the sound, and the phone.
@Suppress("LongParameterList", "TooManyFunctions") // one small step for each thing the seam can say
class LiveViewModel(
    private val live: LiveId,
    private val lives: Lives,
    private val schedule: Schedule,
    session: Session,
    private val verses: LiveVerses,
    private val portions: LivePortions,
    ayahs: AyahByName,
    beside: LiveBeside,
    private val sound: LiveSound,
    taken: WhatTakesAMicrophone,
    network: NetworkInfo,
    memory: ChatMemory,
    clock: AppClock,
    /** A beat each time a live that has not begun should be asked about again: each minute, unless a test holds it. */
    beats: Flow<Unit> = everyMinute(),
    /** What a question's five seconds are counted by. */
    time: TimeSource = TimeSource.Monotonic,
) : ScreenViewModel<LiveUiState, LiveIntent, LiveEffect>(
    LiveUiState(
        title = cardOf(schedule.state.value, live)?.title,
        page = LivePage.Entering(cardOf(schedule.state.value, live)?.phase?.takeIf { it.running }),
        signedIn = session.state.value is SessionState.SignedIn,
        sound = sound.state.value,
    ),
) {

    /** What the phone knows of the address the service sent. */
    private sealed interface Read {
        data object NoPlace : Read
        data object Reading : Read
        data class Failed(val problem: Problem) : Read

        /** The reciter is at the ayah at [place] in the Mushaf's order, and the wheel can stand there. */
        data class Got(val place: Int) : Read
    }

    /** The live as this page has it, until the page is closed. */
    private val here = beside.page(live)
    private var numbers = LiveNumbers()
    private var entering: Job? = null
    private var failures = 0

    /** The phone's word on its connection. A phone that says nothing is taken as connected. */
    private var online = true

    /** The portion that was last looked up in the Mushaf: a live's portion is read once. */
    private var portionOf: Portion? = null
    private var soundFailures = 0

    /** The address the service last sent, and what was read for it. */
    private var address: Ayah? = null
    private var read: Read = Read.NoPlace
    private var reading: Job? = null

    /** The place of that address, while the ayahs around it are read. */
    private var reciter: Int? = null
    private val ahead = VersesAhead(verses, { work -> launch(work = work) }, ::moreOnHand)

    /** The last place shown while the reciter recited: what a break's fixed ayah is told apart by. */
    private var lastRecited: Ayah? = null

    /** The place of the ayah the person holds the wheel on; null while the wheel is the recitation's. */
    private var held: Int? = null
    private var returning: Job? = null
    private var saying: Job? = null
    private var inFront = true

    /** Back was pressed by a person on the stage: once they have said that they leave it, the page closes. */
    private var goesAfterwards = false

    /** The person's own part: their hand, their seat and their microphone. */
    private val seat: OwnSeat = OwnSeat(
        live,
        lives,
        sound,
        taken.now,
        object : OwnSeat.Page {
            override fun launch(work: suspend () -> Unit): Job = this@LiveViewModel.launch(work = work)
            override fun look() = linked(lives.state.value)
            override fun changed() = stands()
            override fun say(said: LiveSaid) = this@LiveViewModel.say(said)
            override fun theHandIsDown() = setState { if (this.said is LiveSaid.HandSent) copy(said = null) else this }
            override fun theMicrophoneOpens() =
                setState { if (this.said?.saysItIsClosed == true) copy(said = null) else this }
            override fun theMicrophoneCloses() =
                setState { if (this.said?.saysItIsOpen == true) copy(said = null) else this }
            override fun askThePhone(orSettings: Boolean) = sendEffect(LiveEffect.AskMicrophone(orSettings))
            override fun signIn() = sendEffect(LiveEffect.SignIn)
        },
    )

    /** The person's questions about an ayah. */
    private val question: OwnQuestion = OwnQuestion(
        live,
        lives,
        object : OwnQuestion.Page {
            override fun launch(work: suspend () -> Unit): Job = this@LiveViewModel.launch(work = work)
            override fun changed() = asks()
            override fun say(said: LiveSaid) = this@LiveViewModel.say(said)
            override fun theQuestionIsGone() =
                setState { if (this.said is LiveSaid.QuestionSent) copy(said = null) else this }
            override fun backToTheReciter() = follow()
            override fun signIn() = sendEffect(LiveEffect.SignIn)
        },
        time,
    )

    /** The live's chat as this person has it. */
    private val chat: LiveChat = LiveChat(live, lives, memory, InThisPage(), clock)

    /** What a visitor pressed about somebody else's words, done once they have signed in (L4e, A4). */
    private var awaitsAccount: (() -> Unit)? = null

    /** What this person does besides where they run the live. */
    private val tools: OwnTools = OwnTools(
        live,
        lives,
        verses,
        ayahs,
        object : OwnTools.Page {
            override val reciterAt: Int? get() = reciter
            override fun verse(place: Int): LiveVerse? = ahead[place]
            override fun launch(work: suspend () -> Unit): Job = this@LiveViewModel.launch(work = work)
            override fun changed() = toolsAre()
            override fun say(said: LiveSaid) = this@LiveViewModel.say(said)
            override val inTheBand: Ayah? get() = onTheWheel?.band?.key?.let { Ayah(it.surah, it.ayah) }
            override fun theNudgeIsGone() = setState { if (this.said is LiveSaid.Nudged) copy(said = null) else this }
            override fun backToTheReciter() = follow()
            override fun holdTheWheel() {
                onTheWheel?.band?.let { hold(it.place) }
                returnLater()
            }
        },
        time,
    )

    /** What the phone was last told of whose a voice is, with what the rules say of who is heard. */
    private val room = MutableStateFlow(VoicesOfRoom())

    /** This person, while they are on the stage of somebody else's live. */
    private val me = MutableStateFlow<PersonId?>(null)

    /**
     * What is heard of the live now, for the page to draw ([VoicesHeard]). It is no part of [state], which it would
     * change twenty-five times a second: the page reads it where it draws it. Nothing is measured while nobody
     * collects it, and a page collects it while it is on screen. Their own voice is measured by this phone, whatever
     * name the room has for them.
     */
    internal val heard: Flow<VoicesHeard> = combine(sound.levels, room, me) { levels, now, me ->
        val stage = now.heard(levels.voices)
        val own = me?.takeIf { stage.inBreak && levels.own > 0f }
        if (own == null) stage else stage.copy(levels = stage.levels + (own to levels.own))
    }.distinctUntilChanged().asHeard()

    init {
        enter()
        launch { lives.state.collect(::linked) }
        launch {
            lives.told.collect {
                if (it == Notice.ReciterIsBack) say(LiveSaid.ReciterIsBack)
                seat.told(it)
            }
        }
        launch { schedule.state.collect(::scheduled) }
        launch { here.isStopped.collect { closesIfStopped() } }
        launch { session.state.collect { now -> setState { copy(signedIn = now is SessionState.SignedIn) } } }
        launch { sound.state.collect(::heard) }
        launch { network.connected.collect(::connection) }
        // A service that sends nothing by itself is asked again while the page waits for a live to begin.
        launch { beats.collect { if (currentState.page is LivePage.NotBegun) schedule.refresh() } }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page asks: the list is the point
    override fun handle(intent: LiveIntent) {
        when (intent) {
            LiveIntent.Back -> back()
            LiveIntent.Retry -> enter()
            LiveIntent.OpenPeople -> openPeople()
            LiveIntent.ClosePeople -> setState { copy(people = false) }
            is LiveIntent.Browse -> browse(intent.place, intent.moving)
            LiveIntent.ReturnToReciter -> follow()
            LiveIntent.OpenSchedule -> sendEffect(LiveEffect.OpenSchedule)
            LiveIntent.SaidRead -> setState { copy(said = null) }
            LiveIntent.Shown -> {
                // While another page stood over this one, that one had the live, or what is beside the app did.
                if (!here.hasTheLive && !here.isStopped.value) enter() else entersAgain()
                if (currentState.sound is SoundState.Failed) hear()
                // Back from the way in with no account: what waited for one is let go.
                if (!currentState.signedIn) awaitsAccount = null
                front(true)
            }
            LiveIntent.Hidden -> front(false)
            LiveIntent.HearAgain -> hear()
            is LiveIntent.AllowNetwork -> allowNetwork(intent.orSettings)
            LiveIntent.NotNow -> setState { copy(askingNetwork = false) }
            is LiveIntent.NetworkAnswered -> if (intent.allowed) hear()
            is LiveIntent.InChat -> inChat(intent.does)
            LiveIntent.OpenChat -> if (currentState.hasChat) setState { copy(chatSheet = true, said = null) }
            LiveIntent.CloseChat -> setState { copy(chatSheet = false) }
            is LiveIntent.OpenPerson -> openPerson(intent.person)
            LiveIntent.ClosePerson -> setState { copy(person = null) }
            LiveIntent.Report -> about { chat.report(Reported.APerson(it.id)) }
            LiveIntent.Block -> about { chat.block(Writer(it.id, it.name, it.picture)) }
            LiveIntent.TakeBackReport -> takeBackReport()
            LiveIntent.Ask -> ask()
            is LiveIntent.ChooseSubject -> question.choose(intent.subject)
            LiveIntent.SendQuestion -> question.send()
            LiveIntent.CloseAsk -> closeAsk()
            LiveIntent.TakeBackQuestion -> question.takeBack()
            is LiveIntent.Tool -> tools.does(intent.does)
            LiveIntent.Hand -> seat.hand()
            LiveIntent.Microphone -> seat.microphonePressed()
            is LiveIntent.MicrophoneIs -> seat.microphoneIs(intent.leave)
            LiveIntent.AllowMicrophone -> seat.allow()
            LiveIntent.NotNowMicrophone -> seat.notNow()
            LiveIntent.AskLeaveStage -> {
                goesAfterwards = false
                seat.askLeave()
            }
            LiveIntent.LeaveStage -> leaveStage()
            LiveIntent.CloseSeatSheet -> {
                goesAfterwards = false
                seat.closeSheet()
            }
        }
    }

    /** Everyone in the live (L3c), to look at; for whoever runs it, with what they do about each of them (M5). */
    private fun openPeople() {
        if (currentState.page !is LivePage.OnAir) return
        if (tools.tools == null) setState { copy(people = true) } else tools.does(ToolIntent.OpenStage)
    }

    /** The page is closed, by its arrow, the phone's Back or any other way: a live that is heard goes on beside. */
    override fun onCleared() {
        here.closed()
        super.onCleared()
    }

    /** Back. A seat is one of nine, and is not lost to a press by mistake: whoever has one here is asked. */
    private fun back() {
        // It asks nobody whose phone is cut off from the live: nothing can be answered there.
        if (currentState.sitsHere) seat.askLeave()
        goesAfterwards = currentState.seatSheet == SeatSheet.LeaveStage
        if (!goesAfterwards) sendEffect(LiveEffect.Back)
    }

    private fun leaveStage() {
        seat.comeDown()
        if (goesAfterwards) sendEffect(LiveEffect.Back)
        goesAfterwards = false
    }

    /** The live was left from outside this page: it closes, or does as soon as it is in front. */
    private fun closesIfStopped() {
        if (inFront && here.isStopped.value) sendEffect(LiveEffect.Back)
    }

    // Entering.

    /**
     * Enters the live. [byItself] is the page entering again when the connection is back: a phone says that it is
     * connected a moment before a request gets through, so a try that fails for the connection is made again, a few
     * times and quietly, before the page says that it did not enter.
     */
    private fun enter(byItself: Boolean = false) {
        if (entering?.isActive == true) return
        val known = cardOf(schedule.state.value, live)?.phase?.takeIf { it.running }
        setState { copy(page = LivePage.Entering(known), people = false, said = null) }
        // Heard beside the app until now: the live is on this phone already, and is shown as it is.
        (lives.state.value as? LiveLink.In)?.let(::linked)
        entering = launch {
            val answer = if (byItself) tryAgain(failed = ::failedForTheConnection, work = ::asked) else asked()
            when (answer) {
                null -> notEntered(null)
                is Answer.Done -> entered()
                is Answer.Refused -> refused(answer.why)
                is Answer.Failed -> notEntered(Problem.of(answer.cause, again = failures++ > 0))
            }
        }
    }

    /** One asking to enter: null where no answer came in the rules' ten seconds. */
    private suspend fun asked(): Answer<Unit, Refusal>? =
        withTimeoutOrNull(numbers.joiningGivesUpAfter) { here.enter() }

    /** Only a connection that is not there yet is worth a second try here: every other answer is the page's to say. */
    private fun failedForTheConnection(answer: Answer<Unit, Refusal>?): FailedTry? =
        (answer as? Answer.Failed)?.cause?.takeIf { it.isOfTheConnection }?.let(::FailedTry)

    /**
     * The phone says whether it has a connection (docs/specs/errors.md, "Solve it first"). A page that could not
     * enter, or whose phone stopped trying, says while there is none that it goes on by itself, and enters again
     * when the connection is back: at once where it is on screen, and when it next is otherwise, so that no sound
     * begins in a pocket.
     */
    private fun connection(now: Boolean) {
        val back = now && !online
        online = now
        if (back && inFront && waitsForAConnection) return enter(byItself = true)
        setState {
            when (val page = page) {
                is LivePage.NotEntered -> copy(page = page.copy(waits = !now))
                is LivePage.ConnectionLost -> copy(page = page.copy(waits = !now))
                is LivePage.OnAir -> copy(page = page.copy(waits = !now))
                else -> this
            }
        }
    }

    /** The page stands where only entering again leads on, and nothing but the connection was in its way. */
    private val waitsForAConnection: Boolean
        get() = when (val page = currentState.page) {
            is LivePage.NotEntered -> page.problem == null || page.problem.cause.isOfTheConnection
            is LivePage.ConnectionLost -> true
            else -> false
        } && !here.isStopped.value

    private val Cause.isOfTheConnection: Boolean get() = this == Cause.Offline || this == Cause.Lost

    /** The page is back on screen: what waited for a connection that is there now enters again. */
    private fun entersAgain() {
        if (online && waitsForAConnection) enter(byItself = true)
    }

    /** The phone is in the live: what it is sent is in the seam's state. */
    private fun entered() {
        failures = 0
        (lives.state.value as? LiveLink.In)?.let(::linked)
    }

    // The sound.

    /** The sound of the live is joined, where the phone is in the live and its sound is not on or on its way. */
    private fun hear() {
        if (currentState.page !is LivePage.OnAir) return
        when (sound.state.value) {
            SoundState.Joining, is SoundState.On -> Unit
            else -> launch { sound.join(live) }
        }
    }

    /** What the sound says of itself. A leave the phone lacks is asked for at once, by the sheet that says why. */
    private fun heard(now: SoundState) {
        val again = now is SoundState.Failed && soundFailures++ > 0
        if (now is SoundState.On) soundFailures = 0
        setState { copy(sound = now, soundAgain = again, askingNetwork = now == SoundState.NeedsLocalNetwork) }
        seat.heard()
    }

    /** Where the person stands, their microphone among it, is on the page as it is now. */
    private fun stands() = setState { copy(standing = seat.standing, seatSheet = seat.sheet) }

    /** The page came in front, or is there no longer: a line that waited is now read, and is said for its time. */
    private fun front(now: Boolean) {
        val was = inFront
        inFront = now
        closesIfStopped()
        seat.inFront(now)
        val waits = currentState.said
        if (now && !was && waits != null) say(waits)
    }

    /**
     * The sound goes with the live. The page [was] another a moment ago: a phone that came into the live joins its
     * sound, and one that is no longer in it, whatever its page goes on to say, leaves it. A sound that was lost for
     * good while the live returned is joined once more.
     */
    private fun soundFollows(was: LivePage) {
        val now = currentState.page
        when {
            now !is LivePage.OnAir -> if (was is LivePage.OnAir) sound.leave(live)
            was !is LivePage.OnAir -> hear()
            was.returning && !now.returning && currentState.sound is SoundState.Failed -> hear()
        }
    }

    /** «اسمح»: the phone's own question is opened, over the page and not over its sheet. */
    private fun allowNetwork(orSettings: Boolean) {
        setState { copy(askingNetwork = false) }
        sendEffect(LiveEffect.AskNetwork(orSettings))
    }

    private fun notEntered(problem: Problem?) {
        // An answer that came after all (the phone got in while the page gave up waiting) is the one that stands.
        if (currentState.page is LivePage.Entering) setState { copy(page = LivePage.NotEntered(problem, !online)) }
    }

    /** What the rules said to entering, in that reason's own state. Only the first four can be said to a listener. */
    private fun refused(why: Refusal) {
        when (why) {
            // The phone is in it already: the request arrived twice.
            Refusal.AlreadySo -> entered()
            Refusal.NotBegun -> notBegun(cardOf(schedule.state.value, live)?.phase == Phase.AboutToBegin)
            Refusal.LiveEnded -> setState { copy(page = LivePage.Ended(null), people = false) }
            Refusal.Removed -> setState { copy(page = LivePage.Removed, people = false) }
            else -> setState { copy(page = LivePage.Refused(why), people = false) }
        }
    }

    /** The live is to come: the page waits for it, and enters it when the schedule says that it runs. */
    private fun notBegun(soon: Boolean) = setState { copy(page = LivePage.NotBegun(soon), people = false) }

    /** Work of this page that failed and that nothing caught, while it was entering: it did not enter. */
    override fun failed(cause: Cause) {
        if (currentState.page !is LivePage.Entering) return super.failed(cause)
        setState { copy(page = LivePage.NotEntered(Problem.of(cause, again = failures++ > 0), !online)) }
    }

    // What the seam says.

    private fun linked(link: LiveLink) {
        when (link) {
            // Out of every live, or on the way into one: the page's own request says what follows.
            LiveLink.Out, is LiveLink.Joining -> Unit
            // A phone is in one live at a time: one that went into another has left this one.
            is LiveLink.In -> if (link.seen.view.id == live) seen(link.seen, returning = false) else seat.gone()
            is LiveLink.Returning -> if (link.seen.view.id == live) seen(link.seen, returning = true) else seat.gone()
            is LiveLink.Lost -> if (link.live == live) lost(link.cause)
        }
    }

    /** The phone stopped trying. A live nobody has heard of is one that is over. */
    private fun lost(cause: Cause) {
        follow()
        val was = currentState.page
        val page = if (cause == Cause.Gone) LivePage.Ended(null) else LivePage.ConnectionLost(cause, !online)
        setState { copy(page = page, people = false, said = null) }
        seat.gone(lost = cause != Cause.Gone)
        chat.gone(over = cause == Cause.Gone)
        tools.gone()
        soundFollows(was)
    }

    private fun seen(seen: SeenLive, returning: Boolean) {
        val view = seen.view
        numbers = view.numbers
        recites(view.portion)
        room.value = VoicesOfRoom(seen.voices, view.phase, view.reciter)
        me.value = view.me.person.takeIf { view.me.seat != null && !view.me.isReciter }
        val was = currentState.page
        when {
            view.me.removed -> setState { copy(title = view.title, page = LivePage.Removed, people = false) }
            view.phase == Phase.Ended || view.phase == Phase.AfterChat ->
                setState { copy(title = view.title, page = LivePage.Ended(view.endReason), people = false) }
            !view.phase.running -> {
                setState { copy(title = view.title) }
                notBegun(view.phase == Phase.AboutToBegin)
            }
            else -> {
                onAir(seen, returning)
                if (was is LivePage.OnAir && was.returning && !returning) say(LiveSaid.Returned)
                seat.seen(view, returning)
                if (!returning) seat.returned()?.let(::say)
                question.seen(seen, returning)
                inTheChat(seen, returning)
                tools.seen(seen, returning)
            }
        }
        if (currentState.page !is LivePage.OnAir) left(over = currentState.page !is LivePage.ConnectionLost)
        soundFollows(was)
    }

    /**
     * What the live recites is found in the Mushaf, for «في البث» to say it: once for a portion, off the page's way.
     * One that cannot be read is not said, nothing else waits for it, and it is looked for again with what the live
     * says next.
     */
    private fun recites(portion: Portion) {
        if (portion == portionOf) return
        portionOf = portion
        launch {
            val read = portions.of(portion) as? AppResult.Success
            if (portionOf != portion) return@launch
            if (read == null) portionOf = null
            setState { copy(portion = read?.value) }
        }
    }

    /** The live while it runs, on the page as it is now. */
    private fun onAir(seen: SeenLive, returning: Boolean) {
        val view = seen.view
        if (view.phase == Phase.Reciting) lastRecited = view.place ?: lastRecited else follow()
        // A phone that is trying to return holds the wheel where the reciter was.
        if (returning) follow()
        placed(view.place)
        val live = OnAirLive(
            phase = view.phase,
            listeners = view.listeners,
            stage = stageOf(seen),
            seats = view.numbers.stageSeats,
            chatOpen = view.chatOpen,
            place = shown(view.phase),
            head = seen.head,
        )
        val page = LivePage.OnAir(live, returning, isInside = view.me.way == Way.Inside, waits = !online)
        setState { copy(title = view.title, page = page, fonts = ahead.fonts) }
    }

    /** Who is on the stage, the reciter first, each with the face the service sent. */
    private fun stageOf(seen: SeenLive): List<OnStage> {
        val view = seen.view
        return view.stage
            .map { seat ->
                val face = seen.faces[seat.person]
                val reciter = seat.person == view.reciter
                // What a person holds in the house is not sent with a seat: the stage says who recites, and no more.
                val isMe = seat.person == view.me.person && !reciter
                val runs = seat.person in view.moderators
                OnStage(seat.person, face?.name, face?.picture, seat.micOpen, reciter, isMe, runs)
            }
            .sortedByDescending { it.isReciter }
    }

    // The place, and its verses.

    /**
     * The service sent [place]: where it is another address than before, it is found in the Quran and the ayahs
     * around it are read. The wheel of the place before stays until they are on hand, which for a place near it
     * they are already: a recitation that moves on never empties the wheel.
     */
    private fun placed(place: Ayah?) {
        if (place == address) return
        address = place
        reading?.cancel()
        reciter = null
        if (place == null) return noPlace()
        if (read !is Read.Got) read = Read.Reading
        reading = launch(twiceIsSafe = true) {
            val found = verses.placeOf(place.surah, place.ayah)
            if (address != place) return@launch
            when (found) {
                // An address that names no ayah shows no verse: never one that was guessed.
                is AppResult.Success -> found.value?.let(::reciterIsAt) ?: noPlace()
                is AppResult.Failure -> read = Read.Failed(Problem.of(found.error))
            }
            redraw()
        }
    }

    private fun noPlace() {
        read = Read.NoPlace
        ahead.drop()
    }

    private fun reciterIsAt(place: Int) {
        reciter = place
        // The recitation came to the ayah the person left the wheel on: they are together again.
        if (held == place && returning?.isActive == true && !tools.marks) {
            returning?.cancel()
            held = null
        }
        ahead.keep(reciter = place, wheel = held ?: place)
        moreOnHand()
    }

    /** There is more on hand, or it could not be read: the wheel goes to the reciter once it can stand there. */
    private fun moreOnHand() {
        val place = reciter ?: return
        val failure = ahead.failure
        when {
            ahead.stands(place) -> read = Read.Got(place)
            failure != null -> read = Read.Failed(Problem.of(failure))
        }
        redraw()
    }

    /** What the page shows of the Quran now, from what was read and where the person holds the wheel. */
    private fun shown(phase: Phase): PlaceShown = when (val read = read) {
        Read.NoPlace -> PlaceShown.None
        Read.Reading -> PlaceShown.Reading
        is Read.Failed -> PlaceShown.Unreadable(read.problem)
        is Read.Got -> {
            val reciter = checkNotNull(ahead[read.place]) { "the reciter's ayah is always on hand" }
            if (phase == Phase.Reciting) {
                PlaceShown.At(held?.let { ahead[it] } ?: reciter, reciter, ahead.now, held = held != null)
            } else {
                PlaceShown.At(reciter, reciter, ahead.now, fixed = whyFixed(reciter))
            }
        }
    }

    /** Why the one ayah of a break is that ayah, where this phone can tell. */
    private fun whyFixed(shown: LiveVerse): FixedWhy? = lastRecited?.let {
        if (it == shown.address) FixedWhy.LastRecited else FixedWhy.Chosen
    }

    private fun redraw() {
        setState {
            val page = page as? LivePage.OnAir ?: return@setState this
            copy(page = page.copy(live = page.live.copy(place = shown(page.live.phase))), fonts = ahead.fonts)
        }
        tools.wheelIsAt(onTheWheel?.band?.key?.let { Ayah(it.surah, it.ayah) })
        // The ayah before and the one after may be on hand now.
        toolsAre()
    }

    private fun toolsAre() = setState { copy(tools = this@LiveViewModel.tools.tools) }

    // The wheel in the person's hand.

    /** The ayah in the band and the reciter's, while there is a wheel. */
    private val onTheWheel: PlaceShown.At?
        get() = (currentState.page as? LivePage.OnAir)?.live?.place as? PlaceShown.At

    /** The wheel is theirs, on the ayah at [place]. */
    private fun hold(place: Int) {
        val at = onTheWheel ?: return
        held = place
        ahead.keep(reciter = at.reciter.place, wheel = place)
        redraw()
    }

    /** The person holds the wheel on the ayah at [place], or is still rolling it there. */
    private fun browse(place: Int, moving: Boolean) {
        // The wheel is the recitation's: a break has none, and a phone that lost its connection holds it still.
        val live = (currentState.page as? LivePage.OnAir)?.takeIf { !it.returning }?.live
        val at = live?.takeIf { it.phase == Phase.Reciting }?.place as? PlaceShown.At
        if (at == null || ahead[place] == null) return
        returning?.cancel()
        if (!moving && place == at.reciter.place) {
            // Left on the reciter's own ayah, it goes with him again.
            follow()
        } else {
            hold(place)
            if (!moving) returnLater()
        }
    }

    /** Back with the reciter after the rules' twenty seconds without a touch. */
    private fun returnLater() {
        returning?.cancel()
        returning = launch {
            delay(numbers.wheelReturnsAfter)
            follow()
        }
    }

    /** The wheel follows the recitation again. */
    private fun follow() {
        returning?.cancel()
        if (held == null) return
        held = null
        (read as? Read.Got)?.let { ahead.keep(reciter = it.place, wheel = it.place) }
        redraw()
    }

    // The chat.

    /** This page, as its chat needs it. */
    private inner class InThisPage : LiveChat.Page {
        override fun launch(work: suspend () -> Unit): Job = this@LiveViewModel.launch(work = work)
        override fun changed() = setState {
            val now = this@LiveViewModel.chat.chat
            // Closed with nothing left in the field, its sheet has nothing to show.
            val holds = now.isOpen || now.writing == Writing.ClosedOnWords
            copy(chat = now, chatSheet = chatSheet && holds)
        }
        override fun say(said: ChatSaid) = this@LiveViewModel.say(LiveSaid.InChat(said))
        override fun signIn() = sendEffect(LiveEffect.SignIn)
    }

    private fun inTheChat(seen: SeenLive, returning: Boolean) {
        chat.seen(seen, returning)
        // In a break it stands on the page itself.
        if (seen.view.phase != Phase.Reciting) setState { copy(chatSheet = false) }
        val waited = awaitsAccount.takeIf { seen.view.me.role.signedIn && !returning } ?: return
        awaitsAccount = null
        waited()
    }

    private fun inChat(does: ChatIntent) {
        val message = currentState.chat.menu?.message
        if (does is ChatIntent.Do && message != null && !currentState.signedIn) {
            chat.does(ChatIntent.CloseMenu)
            when (does.act) {
                ChatAct.Report -> withAnAccount { chat.report(Reported.AMessage(message.id)) }
                ChatAct.Block -> withAnAccount { chat.block(message.by) }
                ChatAct.Dislike -> withAnAccount { chat.react(message.id, Reaction.Dislike) }
                ChatAct.Reply -> withAnAccount { chat.reply(message.id) }
                // A visitor is offered nothing else.
                else -> Unit
            }
        } else {
            chat.does(does)
        }
    }

    /** Does [act] now, or once a visitor has signed in. */
    private fun withAnAccount(act: () -> Unit) {
        if (currentState.signedIn) return act()
        awaitsAccount = act
        sendEffect(LiveEffect.SignIn)
    }

    /** «بلّغ» and «احجب» of a person: of nobody who runs the live is the second, and neither of oneself. */
    private fun openPerson(id: PersonId) {
        val stage = (currentState.page as? LivePage.OnAir)?.live?.stage.orEmpty()
        val person = stage.firstOrNull { it.id == id && !it.isMe } ?: return
        val acts = listOfNotNull(ChatAct.Report, ChatAct.Block.takeIf { !person.isReciter && !person.runs })
        setState { copy(people = false, person = PersonMenu(person, acts)) }
    }

    private fun about(act: (OnStage) -> Unit) {
        val person = currentState.person?.person ?: return
        setState { copy(person = null) }
        withAnAccount { act(person) }
    }

    private fun takeBackReport() {
        val sent = (currentState.said as? LiveSaid.InChat)?.what as? ChatSaid.ReportSent ?: return
        setState { copy(said = null) }
        chat.takeBack(sent.about)
    }

    /** This phone is in the live no more; [over], and is not on its way back: what was typed there goes with it. */
    private fun left(over: Boolean) {
        seat.gone()
        question.gone()
        tools.gone()
        chat.gone(over)
        setState { copy(chatSheet = false, person = null) }
    }

    // A question about the ayah in the band.

    private fun asks() = setState { copy(asks = question.subjects.isNotEmpty(), askSheet = question.sheet) }

    /** The wheel stays on the ayah it is about for as long as the sheet is open. */
    private fun ask() {
        val at = (currentState.page as? LivePage.OnAir)?.live?.place as? PlaceShown.At ?: return
        question.open(AskedAbout(at.band.address, at.band.surahName))
        if (question.sheet == null) return
        returning?.cancel()
        held = at.band.place
        redraw()
    }

    private fun closeAsk() {
        question.close()
        val at = (currentState.page as? LivePage.OnAir)?.live?.place as? PlaceShown.At
        if (at == null || at.band.key == at.reciter.key) follow() else returnLater()
    }

    // The schedule, for a live the phone is not in yet.

    private fun scheduled(state: ScheduleState) {
        val card = cardOf(state, live) ?: return
        setState { copy(title = title ?: card.title) }
        when (currentState.page) {
            is LivePage.Entering -> entering(card.phase.takeIf { it.running })
            is LivePage.NotBegun -> if (card.phase.running) {
                enter()
            } else {
                setState { copy(page = LivePage.NotBegun(soon = card.phase == Phase.AboutToBegin)) }
            }
            else -> Unit
        }
    }

    /** The pill of a page that is still entering says the live's state, where the schedule knows it. */
    private fun entering(phase: Phase?) = setState {
        if (page is LivePage.Entering) copy(page = LivePage.Entering(phase)) else this
    }

    /** One line over the page, for its time; one that comes while the page is not in front waits for its person. */
    private fun say(said: LiveSaid) {
        setState { copy(said = said) }
        saying?.cancel()
        if (!inFront) return
        saying = launch {
            delay(said.lasts)
            setState { if (this.said == said) copy(said = null) else this }
        }
    }

    private companion object {
        fun cardOf(state: ScheduleState, live: LiveId) =
            (state as? ScheduleState.Known)?.lives?.firstOrNull { it.id == live }

        /** A beat a minute, for as long as it is listened to. */
        fun everyMinute(): Flow<Unit> = flow {
            while (true) {
                delay(1.minutes)
                emit(Unit)
            }
        }
    }
}
