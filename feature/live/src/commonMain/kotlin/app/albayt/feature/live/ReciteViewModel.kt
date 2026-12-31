package app.albayt.feature.live

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveLeaving
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.MicrophoneOpening
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LiveView
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Way
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.ReaderPage
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.Subject
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource

/**
 * A live as its reciter holds it (design v10 S2, S3, S3b, S4, S7; docs/specs/screens/live.md, "The reciter's page"):
 * the check, beginning, reciting from his Mushaf page, breaks, and the end, over the seam's [Lives] and the rules
 * behind it.
 *
 * - **Everything he does is asked of the service,** and the page shows what the service answered, never what was
 *   pressed: the pill, the lit ayah, the break. A refusal and a failure are each said, and the same press can be
 *   made again.
 * - **The microphone opens as he begins to recite, and is his from there** (the owner, 27 December 2026). He closes it
 *   and opens it while he recites, with no break and nothing ended; every break finds it closed, and he may open it
 *   there; and going on after a break opens it. The live is told, so that whoever listens is not left to wonder.
 *   Closed by anything else (a call takes it), it is not opened again behind his back: the page says that he is not
 *   heard, and he opens it. [Heard] is worked out from what the sound says of itself and from nothing else.
 * - **He is never unheard without knowing it,** and knows when he begins to be heard ([BeingHeard]).
 * - **The place is one press** ([GoingTo]): the ayah he presses is where he is. A live begins with a place, the first
 *   ayah of what he announced, which his check names before he begins.
 * - **Leaving the page is not ending the live.** On air, Back asks (S7). A page that goes all the same (the app's
 *   history dropped it) leaves the live as a phone that dropped: the live waits for him, by the rules.
 * - **Opened for a live that already runs,** the page goes back into it, which is how he returns after the app was
 *   closed: the rules hold it in a break until he presses play.
 * - **The Mushaf** opens at the first page of what is recited, or at the place already set. It turns by itself when
 *   the place moves to another page, and by his finger at any time; it does not move his own place of reading.
 *
 * Nothing is counted here: whoever holds a role never is (tracking plan, rule 6).
 */
// The live it is, the areas of the seam it asks, the Quran's pages, leaving after the page, the sound and the clock.
@Suppress("LongParameterList", "TooManyFunctions", "LargeClass") // one small step for each thing he does or is told
class ReciteViewModel(
    private val live: LiveId,
    private val lives: Lives,
    private val schedule: Schedule,
    private val session: Session,
    private val reader: ReadMushaf,
    private val portions: LivePortions,
    private val fonts: MushafFonts,
    private val leaving: LiveLeaving,
    private val sound: LiveSound,
    memory: ChatMemory,
    private val clock: AppClock,
    /** A beat each second, for the clock of the live, unless a test holds it. */
    beats: Flow<Unit> = everySecond(),
    /** What a double tap is told by. */
    time: TimeSource = TimeSource.Monotonic,
) : ScreenViewModel<ReciteUiState, ReciteIntent, ReciteEffect>(ReciteUiState()) {

    /** How loud his own voice is as it is sent, from 0 to 1, for his microphone to fill with: drawn, never kept. */
    val loudness: Flow<Float> = sound.levels.map { aboveTheRoom(it.own) }.distinctUntilChanged()
        .onEach { silence.sounds(it > 0f) }
        .onCompletion { silence.sounds(null) }

    /**
     * How loud his microphone is in the check, before anything is sent; null where it cannot be drawn. The phone's
     * microphone is open while this is collected: the page does so while the check is in front of him.
     */
    val microphoneBefore: Flow<Float?> =
        sound.microphoneBefore.map { level -> level?.let(::aboveTheRoom) }.distinctUntilChanged()

    /** What the phone was last told of whose a voice is, with what the rules say of who is heard. */
    private val room = MutableStateFlow(VoicesOfRoom())

    /** Who is heard now and how loud, for the room's circles: drawn where it is read, and no part of the state. */
    internal val heard: Flow<VoicesHeard> = combine(sound.levels, room) { levels, now -> now.heard(levels.voices) }
        .distinctUntilChanged().asHeard()

    private var numbers = LiveNumbers()
    private var entering: Job? = null
    private var asking: Job? = null
    private val once = OnePress(time)
    private var saying: Job? = null
    private val isInFront = MutableStateFlow(true)
    private var failures = 0

    /** The live as it was last sent, and whether the phone was then trying to return to it. */
    private var view: LiveView? = null

    /** Whether the Mac hears him and moves the place, or his own presses do. */
    private var head = PlaceHead.ByHand

    /** Runs for as long as a nudge stands whatever the place does, and whether he read on from it meanwhile. */
    private var nudgeIsFresh: Job? = null
    private var readOn = false
    private var returning = false

    /** When this live went on air by the phone's own clock, as near as the service's word lets it be told. */
    private var onAirSince: Instant? = null

    /** What the addresses the service sent are in the Mushaf. */
    private val places = HashMap<Ayah, PlaceInMushaf?>()
    private val reading = HashSet<Ayah>()
    private var followed: Ayah? = null
    private var restsWith: Ayah? = null
    private var asides = 0
    private val goesOnFrom = PageToGoOnFrom()
    private val fontsFollowed = HashMap<Int, Job>()

    /** Whether this page asked for the microphone and has not closed it since, and what the last asking came to. */
    private var microphoneAsked = false

    /** What he chose for his microphone himself: closed while he recites, or open in this break. */
    private var closedByHim = false
    private var openedInBreak = false

    /** What the live was last told of his microphone, and when a telling that failed may be tried again. */
    private var told: Boolean? = null
    private var tellAgainAt: Instant? = null
    private var telling: Job? = null
    private val beingHeard = BeingHeard({ launch(work = it) }, ::redraw, ::sendEffect)
    private val silence = Silence({ launch(work = it) }, ::redraw)
    private var someoneCame = false

    /** The people the live names, and when it was last sent anew, by the phone's own clock. */
    private var faces: Map<PersonId, Face> = emptyMap()
    private var subjects: List<Subject> = emptyList()
    private var seenAt: Instant = clock.now()
    private val going = GoingTo(live, lives, { launch(work = it) }, ::redraw) { say(ReciteSaid.NotDone(it)) }
    private val chat = LiveChat(live, lives, memory, InHisPage(), clock)
    private var opening: MicrophoneOpening? = null
    private var microphone: Job? = null
    private var microphoneBusy = 0

    /** The sound asked for again by itself, and how often it was since he was last able to speak. */
    private var soundAgain: Job? = null
    private var soundTries = 0

    init {
        if (sound.state.value == SoundState.NotBuilt) {
            setState { copy(page = RecitePage.NoVoice) }
        } else {
            setState { copy(onThisNetwork = sound.onThisNetwork) }
            launch { open() }
            launch { lives.state.collect(::linked) }
            launch { lives.told.collect(::told) }
            launch { sound.state.collect { heard() } }
            launch {
                fonts.surahNames().collect { names -> setState { copy(mushaf = mushaf.copy(surahNames = names)) } }
            }
            launch { beats.collect { redraw() } }
        }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page asks: the list is the point
    override fun handle(intent: ReciteIntent) {
        when (intent) {
            ReciteIntent.Back -> when {
                currentState.live == null -> sendEffect(ReciteEffect.Back)
                // The card's own way back: to the questions the page was opened from.
                currentState.answering != null -> goTo(BreakPlace.Questions)
                // From the questions to the page he recites from, and from the room to the one he was looking at.
                currentState.place == BreakPlace.Questions -> atHisPage()
                currentState.place != BreakPlace.Page -> goTo(BreakPlace.Page)
                else -> askEnd()
            }
            ReciteIntent.Begin -> begin()
            ReciteIntent.Return -> enter()
            ReciteIntent.StartBreak -> ask(StateAsk.StartBreak)
            ReciteIntent.Resume -> ask(StateAsk.Resume)
            ReciteIntent.InFront -> {
                isInFront.value = true
                mend()
            }
            ReciteIntent.Hidden -> isInFront.value = false
            is ReciteIntent.Shown -> shownPage(intent.page)
            ReciteIntent.Turned -> setState { copy(mushaf = mushaf.copy(turnTo = null)) }
            is ReciteIntent.RetryPage -> load(intent.page, again = true)
            is ReciteIntent.TapWord -> tapped(ayahAt(intent.page, intent.line, intent.word), intent.page)
            is ReciteIntent.HoldWord -> held(ayahAt(intent.page, intent.line, intent.word))
            ReciteIntent.LetGo -> press(null)
            ReciteIntent.HereIAm -> pressed()?.let(::isAt)
            ReciteIntent.ShowIt -> pressed()?.let { ayah -> ask(PlaceAsk.ShowAyah(ayah)) { willShow(ayah) } }
            is ReciteIntent.GoTo -> goTo(intent.place)
            is ReciteIntent.Under -> setState { copy(subject = intent.subject) }
            ReciteIntent.NudgeSeen -> nudgeGoes()
            ReciteIntent.OpenChat -> openChat()
            ReciteIntent.CloseChat -> setState { copy(chatSheet = false) }
            is ReciteIntent.InChat -> chat.does(intent.does)
            is ReciteIntent.Answer -> answer(intent.ayah)
            is ReciteIntent.Accept -> answers(StageAsk.Accept(intent.person))
            is ReciteIntent.Decline -> answers(StageAsk.Decline(intent.person))
            is ReciteIntent.OpenPerson -> open(intent.person)
            ReciteIntent.ClosePerson -> setState { copy(about = null) }
            ReciteIntent.Mute -> about { StageAsk.Mute(it) }
            ReciteIntent.TakeDown -> about { StageAsk.TakeDown(it) }
            ReciteIntent.AskRemove -> setState { copy(about = about?.copy(removing = true)) }
            ReciteIntent.Remove -> about { StageAsk.Remove(it) }
            ReciteIntent.Microphone -> turnTheMicrophone()
            ReciteIntent.TryToBeHeard -> tryToBeHeard()
            ReciteIntent.AskEnd -> askEnd()
            ReciteIntent.End -> end()
            ReciteIntent.Stay -> setState { copy(sheet = null) }
            ReciteIntent.SaidRead -> setState { copy(said = null) }
        }
    }

    /** The page is gone, whichever way: the sound is left, and the service hears that this phone went. */
    override fun onCleared() {
        sound.leave(live)
        leaving.leave(live)
        super.onCleared()
    }

    // The way in: the check, beginning, and going back into a live that runs.

    /** The live as the schedule has it: one that runs is returned to, one that is to come is checked for (S2). */
    private suspend fun open() {
        val state = schedule.state.first { it !is ScheduleState.Loading }
        val known = state as? ScheduleState.Known ?: (state as? ScheduleState.Unknown)?.last
        val card = known?.lives?.firstOrNull { it.id == live }
        if (card != null) {
            setState { copy(title = card.title) }
            portion(card.portion)
        }
        val mine = (session.state.value as? SessionState.SignedIn)?.account?.id
        when {
            // The service cannot be asked now, or never was: beginning asks it, and says why it cannot.
            state !is ScheduleState.Known -> check()
            card == null -> setState { copy(page = RecitePage.Ended(null)) }
            card.reciter.id != mine -> setState { copy(page = RecitePage.Refused(Refusal.NotTheReciter)) }
            card.phase.running -> enter()
            else -> check()
        }
    }

    private fun check(failed: Tried? = null) = setState { copy(page = RecitePage.Check(failed = failed)) }

    /** «ابدأ البث». A press that arrived though its answer did not is answered "already so", and is a way in. */
    private fun begin() {
        if (currentState.page !is RecitePage.Check || entering?.isActive == true) return
        setState { copy(page = RecitePage.Check(beginning = true)) }
        asksToBeIn(StateAsk.Begin) { check(it) }
    }

    private fun enter() {
        if (entering?.isActive == true) return
        // One he was in before he lost it: his Mushaf left the screen, and opens again at the page he was at.
        val opening = goesOnFrom.at ?: currentState.mushaf.opening
        setState { copy(page = RecitePage.Loading, said = null, mushaf = mushaf.copy(opening = opening)) }
        asksToBeIn(PresenceAsk.Enter(Way.Inside)) { setState { copy(page = RecitePage.Lost(it)) } }
    }

    private fun asksToBeIn(ask: Ask, notDone: (Tried) -> Unit) {
        entering = launch {
            when (val answer = withTimeoutOrNull(numbers.joiningGivesUpAfter) { lives.ask(live, ask) }) {
                null -> notDone(Tried(null))
                is Answer.Done -> {
                    isIn()
                    if (ask == StateAsk.Begin) beginsAt()
                }
                is Answer.Failed -> notDone(Tried(Problem.of(answer.cause, again = failures++ > 0)))
                is Answer.Refused -> when (answer.why) {
                    // Begun already, by a press whose answer was lost or from another phone: the way in is entering.
                    Refusal.AlreadySo -> if (ask == StateAsk.Begin) goIn() else isIn()
                    Refusal.NotBegun -> check()
                    Refusal.LiveEnded -> setState { copy(page = RecitePage.Ended(null)) }
                    Refusal.VoiceNotThere -> notDone(Tried(null, voiceAway = true))
                    else -> setState { copy(page = RecitePage.Refused(answer.why)) }
                }
            }
        }
    }

    private suspend fun goIn() {
        val answer = lives.ask(live, PresenceAsk.Enter(Way.Inside))
        when {
            answer is Answer.Done || answer is Answer.Refused && answer.why == Refusal.AlreadySo -> {
                isIn()
                beginsAt()
            }
            answer is Answer.Failed -> check(Tried(Problem.of(answer.cause)))
            else -> check(Tried(null))
        }
    }

    /**
     * The live begins with a place: the first ayah of what he announced, which the check named beside «ابدأ البث». It
     * is his own act and no guess: he said what he recites, was shown where that begins, and pressed. A live that has
     * a place already keeps it.
     */
    private fun beginsAt() {
        val first = currentState.portion?.from?.key ?: return
        if (view?.phase == Phase.Reciting && view?.place == null) isAt(Ayah(first.surah, first.ayah))
    }

    /** The phone is in the live: what it is sent is in the seam's state, and its sound is joined. */
    private fun isIn() {
        failures = 0
        linked(lives.state.value)
        joinTheSound()
    }

    // What the seam says.

    private fun linked(link: LiveLink) {
        when (link) {
            LiveLink.Out, is LiveLink.Joining -> Unit
            is LiveLink.In -> if (link.seen.view.id == live) seen(link.seen, returning = false)
            is LiveLink.Returning -> if (link.seen.view.id == live) seen(link.seen, returning = true)
            is LiveLink.Lost -> if (link.live == live) lost(link.cause)
        }
    }

    /** The phone stopped trying. A live nobody has heard of is one that is over. */
    private fun lost(cause: Cause) {
        out()
        chat.gone(over = cause == Cause.Gone)
        val page = if (cause == Cause.Gone) RecitePage.Ended(null) else RecitePage.Lost(Tried(Problem.of(cause)))
        setState { copy(page = page, sheet = null, said = null) }
    }

    private fun seen(seen: SeenLive, returning: Boolean) {
        val view = seen.view
        val was = currentState.live
        faces = seen.faces
        subjects = seen.subjects
        if (this.view?.revision != view.revision) seenAt = clock.now()
        nudgeStandsIn(view)
        room.value = VoicesOfRoom(seen.voices, view.phase, view.reciter)
        numbers = view.numbers
        val before = this.view
        this.view = view
        this.head = seen.head
        this.returning = returning
        setState { copy(title = view.title) }
        when {
            view.phase == Phase.Ended || view.phase == Phase.AfterChat -> ended(view)
            !view.phase.running -> Unit
            !view.me.isReciter -> {
                out()
                chat.gone(over = false)
                setState { copy(page = RecitePage.RoleGone, sheet = null, said = null) }
            }
            else -> {
                chat.seen(seen, returning)
                runs(view, was)
                val isBack = was?.returning == true && !returning
                asTheRulesHaveIt(before, view, isBack)
                if (isBack) mend()
                heard()
                if (isBack) say(ReciteSaid.Returned(view.phase != Phase.Reciting))
            }
        }
    }

    /** The live runs, and he recites it: what the page follows of it, which [was] as it is shown. */
    private fun runs(view: LiveView, was: RecitedLive?) {
        hourOf(view)
        if (was?.phase != view.phase) ownMicrophoneIn(view, entered = was == null)
        if (currentState.portion == null) launch { portion(view.portion) }
        if (view.phase == Phase.Reciting) goesOn(view.place) else rests(view.place)
        view.place?.let(::readPlace)
        view.running?.questions.orEmpty().keys.forEach(::readPlace)
        // Whoever left the stage, or a recitation that goes on, leaves nothing to be done about them.
        if (view.phase == Phase.Reciting || view.stage.none { it.person == currentState.about?.person }) {
            setState { copy(about = null) }
        }
    }

    /**
     * He recites, on the page. After a break it is the one he stopped at, and the live's own place does not turn it:
     * that is the last ayah he pressed. Only a place that moves from now on does.
     */
    private fun goesOn(place: Ayah?) {
        if (goesOnFrom.isKnown) followed = place
        atHisPage()
        // The next break begins with everything that was asked, also under a subject he did not look at in this one.
        setState { copy(subject = null) }
        goesOnFrom.recites()?.let(::turnThePage)
    }

    /** A break. [with]: the ayah it began with, or was at when he came in: the page turns to it, and to no other. */
    private fun rests(with: Ayah?) {
        if (currentState.live?.reciting != false) restsWith = with
        goesOnFrom.rests()
        press(null)
        // In a break the chat has its place in the room.
        if (currentState.chatSheet) setState { copy(chatSheet = false) }
    }

    /** The page he recites from is before him, as he left it: one that a question opened is closed. */
    private fun atHisPage() =
        setState { copy(place = BreakPlace.Page, mushaf = mushaf.copy(aside = null)) }

    private fun ended(view: LiveView) {
        out()
        chat.gone(over = true)
        val began = view.beganAt
        val over = view.endedAt
        val lasted = if (began != null && over != null) over - began else null
        setState { copy(page = RecitePage.Ended(view.endReason, lasted), sheet = null, said = null, busy = false) }
    }

    /** The phone is in the live no more: nothing of its sound is kept, and no microphone. */
    private fun out() {
        view = null
        microphoneAsked = false
        going.over()
        beingHeard.now(Heard.InBreak, reciting = false)
        silence.recites(false)
        room.value = VoicesOfRoom()
        sound.leave(live)
    }

    /**
     * When the live went on air, on the phone's own clock. The service's last word on it can be older than now, so
     * of two readings the earlier start is the true one: the clock on the page never goes back.
     */
    private fun hourOf(view: LiveView) {
        val began = view.beganAt ?: return
        val since = clock.now() - (view.asOf - began)
        onAirSince = onAirSince?.let { minOf(it, since) } ?: since
    }

    // The page, from all of it.

    /** The live's own state is on the page as it is now: made from what was sent, the sound and the clock. */
    private fun redraw() {
        val view = view ?: return
        val since = onAirSince ?: return
        val reciting = view.phase == Phase.Reciting
        val heard = heardNow(view)
        beingHeard.now(heard, reciting)
        silence.recites(reciting && heard == Heard.Yes)
        someoneCame = someoneCame || view.listeners > 0
        going.isAt(view.place)
        val on = RecitedLive(
            phase = view.phase,
            listeners = view.listeners,
            onAirFor = (clock.now() - since).coerceAtLeast(Duration.ZERO),
            heard = heard,
            place = places[view.place].takeIf { reciting },
            shown = places[view.place].takeIf { !reciting },
            going = going.ayah?.takeIf { reciting }?.let { AyahKey(it.surah, it.ayah) },
            unheard = beingHeard.unheard,
            heardNow = beingHeard.heardNow,
            silent = silence.noticed,
            someoneCame = someoneCame,
            stage = view.onStage(faces),
            seats = view.numbers.stageSeats,
            requests = view.asking(faces, clock.now() - seenAt),
            questions = view.asked(subjects, places),
            returning = returning,
        )
        setState { copy(page = RecitePage.OnAir(on)) }
        tellTheLive(view, heard)
    }

    /**
     * The live is told whether his microphone is open, so that whoever listens is shown it and does not wonder at the
     * silence: what he chose, and what something else did to it. While it is not known, on its way or cut off, nothing
     * is told; and what could not be told is told again, not more often than each [TELL_AGAIN_AFTER].
     */
    private fun tellTheLive(view: LiveView, heard: Heard) {
        val open = when (heard) {
            // One that is being closed, as a break begins, is told once it is closed.
            Heard.Yes -> if (wantsToBeHeard(view)) true else return
            Heard.ClosedByHim, Heard.InBreak, Heard.MicrophoneClosed -> false
            else -> return
        }
        val isKnown = view.me.seat?.micOpen == open
        if (isKnown) told = null
        val onItsWay = told == open || telling?.isActive == true
        if (isKnown || onItsWay || tellAgainAt?.let { clock.now() < it } == true) return
        telling = launch {
            when (lives.ask(live, if (open) StageAsk.OpenMic else StageAsk.CloseMic)) {
                is Answer.Failed -> tellAgainAt = clock.now() + TELL_AGAIN_AFTER
                is Answer.Done, is Answer.Refused -> {
                    told = open
                    tellAgainAt = null
                }
            }
        }
    }

    // Being heard.

    /** The live or its sound changed: the microphone is opened or closed as both now ask, and the page says it. */
    private fun heard() {
        val view = view ?: return
        val on = sound.state.value as? SoundState.On
        val wanted = wantsToBeHeard(view)
        when {
            !wanted -> if (microphoneAsked || on?.microphoneOpen == true) closeMicrophone()
            // A sound that is not on, or that lost its connection, is opened into anew once it is back.
            on == null || on.returning || !on.maySpeak -> microphoneAsked = false
            !microphoneAsked -> openMicrophone()
        }
        askForTheSoundAgain()
        redraw()
    }

    private fun joinTheSound() {
        launch {
            sound.join(live)
            askForTheSoundAgain()
        }
    }

    /**
     * A sound that failed, or that holds no leave for the live's own reciter, is asked for again by itself, a few
     * times and two seconds apart. His leave comes with his pass and with nothing else (docs/specs/realtime.md, "The
     * service's orders to the voice server"): once it was taken from him while he was away, only a new pass brings it
     * back, and for about two seconds after the taking the voice server refuses that pass too. After that it is his
     * to ask, by the button of the line that says he is not heard.
     */
    private fun askForTheSoundAgain() {
        if ((sound.state.value as? SoundState.On)?.maySpeak == true) soundTries = 0
        if (soundAgain?.isActive == true) return
        soundAgain = launch {
            while (lacksHisSound() && soundTries < SOUND_TRIES) {
                delay(SOUND_AGAIN_AFTER)
                if (!lacksHisSound()) break
                soundTries++
                sound.join(live)
            }
        }
    }

    /** In the live, and without the sound a reciter has: it failed, or was never given, or gives him no leave. */
    private fun lacksHisSound(): Boolean = view != null && !returning && when (val state = sound.state.value) {
        is SoundState.Failed, SoundState.Off -> true
        is SoundState.On -> !state.maySpeak && !state.returning
        else -> false
    }

    /**
     * He recites, and this phone is in the live: only then is there a microphone to open. Which of his phones is
     * heard is not asked of the live's seat, which stays on the phone it was taken from: an app that was closed and
     * opened again before the service missed it is another phone to the rules. It is the voice server's to say, by
     * the leave it gives: one person has one connection there, and entering from this phone takes the other's.
     */
    private fun wantsToBeHeard(view: LiveView): Boolean = !returning && view.me.isReciter && when (view.phase) {
        Phase.Reciting -> !closedByHim
        Phase.Break -> openedInBreak
        else -> false
    }

    /**
     * His microphone as a state of the live finds it: open where he begins to recite, closed where a break begins. A
     * live that is entered while he recites, from another phone of his, is taken as it stands.
     */
    private fun ownMicrophoneIn(view: LiveView, entered: Boolean) {
        closedByHim = entered && view.phase == Phase.Reciting && view.me.seat?.micOpen == false
        openedInBreak = false
    }

    /**
     * A microphone he opened in a break, after a cut: "back within ten seconds of a cut he finds it as he left it.
     * Later the live is in a break, and it is closed" (docs/specs/live-rules.md, "Ruled", 2). The page was away, or
     * never learned that it was, and cannot tell the one from the other. The live says it: nothing closes his
     * microphone there but these ten seconds, and he himself, whose press the live is told of a moment later.
     */
    private fun asTheRulesHaveIt(before: LiveView?, now: LiveView, isBack: Boolean) {
        if (now.me.seat?.micOpen == true) return
        val isHis = told != null || telling?.isActive == true
        val wasOpen = before?.me?.seat?.micOpen == true
        if (isBack || wasOpen && !isHis) openedInBreak = false
    }

    /** One press on his own microphone: what is open is closed at once, and what is closed is opened. */
    private fun turnTheMicrophone() {
        when (view?.phase.takeIf { !returning }) {
            Phase.Reciting -> closedByHim = !closedByHim
            Phase.Break -> openedInBreak = !openedInBreak
            else -> return
        }
        heard()
    }

    private fun openMicrophone() {
        microphoneAsked = true
        inTurn { opening = sound.openMicrophone() }
    }

    /** What is opening is ended by it: he does not wait to be silent until he has been heard. */
    private fun closeMicrophone() {
        microphoneAsked = false
        microphone?.cancel()
        inTurn { sound.closeMicrophone() }
    }

    /** One thing at a time is asked of the microphone, in the order it was asked. */
    private fun inTurn(work: suspend () -> Unit) {
        val before = microphone
        microphoneBusy++
        microphone = launch {
            try {
                before?.join()
                work()
            } finally {
                microphoneBusy--
            }
            redraw()
        }
    }

    /**
     * Whether he is heard now. **What leaves his phone comes before everything else that is so:** while his microphone
     * is open the page says that it is, also in the moment in which it is being closed for him; and it says so of no
     * microphone that is not (docs/specs/screens/live.md, "Never unheard without knowing it").
     */
    @Suppress("CyclomaticComplexMethod") // one line for each thing the sound can say: the list is the point
    private fun heardNow(view: LiveView): Heard {
        if ((sound.state.value as? SoundState.On)?.isSent == true) return Heard.Yes
        if (returning) return Heard.Cut
        return when (val state = sound.state.value) {
            SoundState.NotBuilt, SoundState.Joining, SoundState.Off -> Heard.Joining
            SoundState.NeedsLocalNetwork -> Heard.NeedsLocalNetwork
            is SoundState.Stopped -> if (state.why == SoundStop.OtherPhone) Heard.OtherPhone else Heard.Stopped
            is SoundState.Failed -> Heard.Failed(Problem.of(state.cause))
            is SoundState.On -> when {
                state.returning -> Heard.Cut
                view.phase == Phase.Reciting && closedByHim -> Heard.ClosedByHim
                view.phase != Phase.Reciting && !openedInBreak -> Heard.InBreak
                !state.maySpeak -> Heard.NoLeave
                microphoneBusy > 0 -> Heard.Joining
                else -> notOpened()
            }
        }
    }

    /** The sound is on, he may speak, and the microphone is not open: what the last asking came to says why. */
    private fun notOpened(): Heard = when (val last = opening) {
        MicrophoneOpening.NotAllowedByPhone -> Heard.PhoneRefuses
        is MicrophoneOpening.Failed -> Heard.Failed(Problem.of(last.cause))
        MicrophoneOpening.NoLeave -> Heard.NoLeave
        MicrophoneOpening.Open, null -> Heard.MicrophoneClosed
    }

    /** The sound is on: the microphone is opened again. It is not: it is joined again, and the rest follows. */
    private fun tryToBeHeard() {
        val view = view ?: return
        soundTries = 0
        // Without leave to speak it is his pass that is missing, and it comes with joining anew.
        if ((sound.state.value as? SoundState.On)?.maySpeak == true) {
            if (wantsToBeHeard(view)) openMicrophone()
        } else {
            joinTheSound()
        }
        redraw()
    }

    /**
     * What can be mended without him is: his connection is back, or the page is in front again. A sound that failed,
     * or that was left while the phone was away, is joined again; a microphone the phone did not allow is asked for
     * again, since its leave may have been given in the phone's settings meanwhile. A sound that stopped because
     * another began, or another phone of his took it, is his to bring back. One whose connection dropped comes back by
     * itself ([LiveSound]), and his microphone is opened once it has.
     */
    private fun mend() {
        val view = view ?: return
        soundTries = 0
        when (val state = sound.state.value) {
            is SoundState.Failed, SoundState.Off -> joinTheSound()
            is SoundState.Stopped -> if (state.why == SoundStop.RoomClosed) joinTheSound()
            is SoundState.On -> if (opening == MicrophoneOpening.NotAllowedByPhone && wantsToBeHeard(view)) {
                openMicrophone()
            }
            SoundState.NotBuilt, SoundState.Joining, SoundState.NeedsLocalNetwork -> Unit
        }
    }

    // What he asks of the live.

    // The room of a break.

    private fun goTo(place: BreakPlace) {
        if (currentState.live?.reciting == false) setState { copy(place = place) }
    }

    /**
     * An ayah of the questions (S6b): the listeners are shown it, and its page opens at it, also when it was shown
     * already. It opens beside the page he recites from, which stays at the line where he stopped.
     */
    private fun answer(ayah: Ayah) {
        val at = places[ayah] ?: return
        if (currentState.live?.reciting != false) return
        ask(PlaceAsk.ShowAyah(ayah)) {
            loadAround(at.page)
            val opened = Aside(at.key, at.page, nth = ++asides)
            setState { copy(place = BreakPlace.Page, mushaf = mushaf.copy(aside = opened)) }
        }
    }

    // A nudge.

    /**
     * A moderator nudged him, or took it back. The newest stands, with a line that says whose it is; one that is taken
     * back goes only where it is the one that stands.
     */
    private fun told(notice: Notice) {
        val on = currentState.live
        when (notice) {
            is Notice.Nudged -> if (on?.reciting == true) {
                val faces = (lives.state.value as? LiveLink.In)?.seen?.faces.orEmpty()
                val at = AyahKey(notice.ayah.surah, notice.ayah.ayah)
                nudgeGoes()
                setState { copy(nudge = HisNudge(at, notice.word, notice.by, faces[notice.by]?.name)) }
                nudgeIsFresh = launch {
                    delay(NUDGE_STANDS)
                    if (readOn) nudgeGoes()
                }
                sendEffect(ReciteEffect.Nudged)
            }
            is Notice.NudgeTakenBack -> if (currentState.nudge?.by == notice.by) nudgeGoes()
            else -> Unit
        }
    }

    /**
     * "Simply reading on clears it" (S3c); and in a break there is nothing to go back over. The place moves by itself
     * where the Mac hears him, and may do so in the second the nudge came: it stands for [NUDGE_STANDS] at least,
     * unless he presses another ayah himself ([isAt]). To come back to the ayah he was nudged at is not reading on.
     */
    private fun nudgeStandsIn(now: LiveView) {
        val nudge = currentState.nudge ?: return
        when {
            now.phase != Phase.Reciting -> nudgeGoes()
            view?.place == now.place -> Unit
            now.place?.let { AyahKey(it.surah, it.ayah) } == nudge.ayah -> readOn = false
            nudgeIsFresh?.isActive == true -> readOn = true
            else -> nudgeGoes()
        }
    }

    private fun nudgeGoes() {
        nudgeIsFresh?.cancel()
        readOn = false
        if (currentState.nudge != null) setState { copy(nudge = null) }
    }

    // The chat.

    private fun openChat() {
        if (currentState.live?.reciting == true) setState { copy(chatSheet = true) } else goTo(BreakPlace.Room)
    }

    /** This page, as his chat needs it. */
    private inner class InHisPage : LiveChat.Page {
        override fun launch(work: suspend () -> Unit): Job = this@ReciteViewModel.launch(work = work)
        override fun changed() = setState { copy(chat = this@ReciteViewModel.chat.chat) }

        // He recites: he is signed in.
        override fun signIn() = Unit

        override fun say(said: ChatSaid) = when (said) {
            is ChatSaid.NotDone -> say(ReciteSaid.NotDone(said.problem))
            is ChatSaid.Done -> say(ReciteSaid.DoneInChat(said.act, said.writer.name))
            // Whoever runs the live is offered what those who report are not.
            is ChatSaid.ReportSent, ChatSaid.Disliked -> Unit
        }
    }

    private fun open(person: PersonId) {
        val on = currentState.live ?: return
        if (!on.reciting && on.stage.any { it.id == person && !it.isReciter }) {
            setState { copy(about = AboutPerson(person), said = null) }
        }
    }

    /**
     * One of the three acts about the person whose sheet is open, which closes once it was done. One who left the
     * stage at that moment is muted and down already: nothing is said.
     */
    private fun about(act: (PersonId) -> Ask) {
        val person = currentState.about?.person ?: return
        ask(act(person), soAlready = Refusal.NoSuchPerson) { setState { copy(about = null) } }
    }

    /**
     * Somebody who asks to join is answered, once for a double tap ([OnePress]). One who took their hand back, or was
     * answered by another, has no request left: nothing is said.
     */
    private fun answers(ask: StageAsk) {
        if (once.isAnother()) ask(ask, soAlready = Refusal.NoSuchRequest)
    }

    /**
     * Asks [ask] of the live, one at a time; [done] is what follows when it was granted, or when the rules refuse it
     * because it is so already: [soAlready] is what they call that here.
     */
    private fun ask(ask: Ask, soAlready: Refusal = Refusal.AlreadySo, done: () -> Unit = {}) {
        if (currentState.live == null || asking?.isActive == true) return
        setState { copy(busy = true, said = null) }
        asking = launch {
            val answer = lives.ask(live, ask)
            setState { copy(busy = false) }
            when (answer) {
                is Answer.Done -> done()
                // Asked for what is so already: the press arrived twice, or someone else did it first.
                is Answer.Refused -> if (answer.why == Refusal.AlreadySo || answer.why == soAlready) {
                    done()
                } else {
                    say(ReciteSaid.NotDone(null))
                }
                is Answer.Failed -> say(ReciteSaid.NotDone(Problem.of(answer.cause)))
            }
        }
    }

    /** S7, or with no connection the plain question whether to go out. */
    private fun askEnd() {
        val on = currentState.live ?: return
        setState { copy(sheet = if (on.returning) LeavingSheet.LeaveCut else LeavingSheet.End, said = null) }
    }

    private fun end() {
        when (currentState.sheet) {
            null -> Unit
            // The page goes, and with it this phone: the live waits for him, or ends by itself.
            LeavingSheet.LeaveCut -> {
                setState { copy(sheet = null) }
                sendEffect(ReciteEffect.Back)
            }
            // The chat after a live comes with the chat: no choice of it is drawn, and none is kept.
            LeavingSheet.End -> ask(StateAsk.End(keepChat = false)) { setState { copy(sheet = null) } }
        }
    }

    // The Mushaf page.

    private suspend fun portion(portion: Portion) {
        val found = (portions.of(portion) as? AppResult.Success)?.value
        setState { copy(portion = found) }
        openAt(found?.from?.page ?: 1)
    }

    private fun openAt(page: Int) {
        if (currentState.mushaf.opening != null) return
        setState { copy(mushaf = mushaf.copy(opening = page)) }
        shownPage(page)
    }

    /** The page on screen and the two beside it, so that a turn never shows an empty page. */
    private fun shownPage(page: Int) {
        if (currentState.mushaf.aside == null) goesOnFrom.isAt(page)
        setState { copy(mushaf = mushaf.copy(inFront = page)) }
        press(null)
        loadAround(page)
    }

    private fun loadAround(page: Int) {
        for (near in page - 1..page + 1) if (near in 1..MushafPage.COUNT) load(near)
        follow(BASMALA_PAGE)
    }

    private fun load(page: Int, again: Boolean = false) {
        val known = currentState.mushaf.pages[page]
        if (!again && (known is ScreenState.Content || known is ScreenState.Loading)) return
        setPage(page, ScreenState.Loading)
        launch(twiceIsSafe = true) {
            val read = when (val got = reader.page(page)) {
                is AppResult.Success -> ScreenState.Content(got.value)
                is AppResult.Failure -> ScreenState.fromError(got.error)
            }
            follow(page)
            setPage(page, read)
        }
    }

    private fun setPage(page: Int, read: ScreenState<ReaderPage>) =
        setState { copy(mushaf = mushaf.copy(pages = mushaf.pages + (page to read))) }

    /** Each page's font is followed once: the fallback, then its own the moment it is on the phone. */
    private fun follow(page: Int) {
        if (page in fontsFollowed) return
        fontsFollowed[page] = launch {
            fonts.font(page).collect { font ->
                setState { copy(mushaf = mushaf.copy(fonts = mushaf.fonts + (page to font))) }
            }
        }
    }

    /** Where [ayah] is in the Mushaf, read once; and while he recites, the page turns to a place that moved. */
    private fun readPlace(ayah: Ayah) {
        if (ayah in places) return turnTo(ayah)
        if (!reading.add(ayah)) return
        launch(twiceIsSafe = true) {
            val got = portions.placeOf(ayah)
            reading.remove(ayah)
            // An address that names no ayah lights nothing: never one that was guessed.
            if (got is AppResult.Success) places[ayah] = got.value
            turnTo(ayah)
            redraw()
        }
    }

    private fun turnTo(ayah: Ayah) {
        // While a press of his is on its way the live still says where he was: the page does not go back there.
        if (view?.place != ayah || followed == ayah || going.ayah != null) return
        // In a break what he shows is shown from where he is looking: only what it began with turns the page.
        val moves = view?.phase == Phase.Reciting || ayah == restsWith
        val page = places[ayah]?.page?.takeIf { moves } ?: return
        followed = ayah
        if (currentState.mushaf.opening == null) return openAt(page)
        goesOnFrom.shows(page)
        turnThePage(page)
    }

    private fun turnThePage(page: Int) {
        load(page)
        setState { copy(mushaf = mushaf.copy(turnTo = page)) }
    }

    /**
     * While he recites the ayah he presses is where he is: the place is moved by hand in this version, once for each
     * ayah, so it is one press (it departs from S3b until the tracking moves it; docs/design-requests.md). In a break,
     * "a tap on another ayah shows that one" (the brief, 7.8). While nobody hears him a press moves nothing: the page
     * says so first.
     */
    private fun tapped(ayah: Ayah?, page: Int) {
        val on = currentState.live
        when {
            on == null || ayah == null || !on.takesPresses -> Unit
            on.reciting -> isAt(ayah)
            else -> ask(PlaceAsk.ShowAyah(ayah)) { if (currentState.mushaf.aside == null) goesOnFrom.shows(page) }
        }
    }

    /** A finger held on an ayah while he recites: its two acts beside it (S3b). */
    private fun held(ayah: Ayah?) {
        val on = currentState.live ?: return
        if (ayah != null && on.reciting && on.takesPresses) press(AyahKey(ayah.surah, ayah.ayah))
    }

    /** He is at [ayah], on the page he is looking at: the place moves there, and the page does not. */
    private fun isAt(ayah: Ayah) {
        press(null)
        if (currentState.nudge?.ayah != AyahKey(ayah.surah, ayah.ayah)) nudgeGoes()
        followed = ayah
        going.to(ayah, from = view?.place, followed = head != PlaceHead.ByHand)
    }

    private fun ayahAt(page: Int, line: Int, word: Int): Ayah? {
        val read = (currentState.mushaf.pages[page] as? ScreenState.Content)?.data
        val words = read?.page?.lines?.getOrNull(line) as? MushafLine.Words
        return words?.words?.getOrNull(word)?.ayah?.let { Ayah(it.surah, it.ayah) }
    }

    private fun press(ayah: AyahKey?) = setState { copy(mushaf = mushaf.copy(pressed = ayah)) }

    private fun pressed(): Ayah? = currentState.mushaf.pressed?.let { Ayah(it.surah, it.ayah) }

    private fun willShow(ayah: Ayah) {
        press(null)
        launch(twiceIsSafe = true) {
            val place = (portions.placeOf(ayah) as? AppResult.Success)?.value ?: return@launch
            say(ReciteSaid.WillShow(place))
        }
    }

    // One line over the page.

    /** For a moment; and one that comes while he does not see the page waits until he does. */
    private fun say(said: ReciteSaid) {
        setState { copy(said = said) }
        saying?.cancel()
        saying = launch {
            isInFront.first { it }
            delay(SAID_FOR)
            setState { if (this.said == said) copy(said = null) else this }
        }
    }

    /** Work of this page that failed and that nothing caught: what it was for did not come through. */
    override fun failed(cause: Cause) {
        val problem = Problem.of(cause, again = failures++ > 0)
        when (currentState.page) {
            RecitePage.Loading -> setState { copy(page = RecitePage.Lost(Tried(problem))) }
            is RecitePage.Check -> check(Tried(problem))
            is RecitePage.OnAir -> {
                setState { copy(busy = false) }
                say(ReciteSaid.NotDone(problem))
            }
            else -> super.failed(cause)
        }
    }

    companion object {
        /** The page whose font draws 1:1, the basmala every surah's start shows. */
        const val BASMALA_PAGE = 1

        /** As long as the listener's lines stand. */
        private val SAID_FOR = 4.seconds

        /** The voice server refuses a pass for about two seconds after it took someone's leave (ADR 0058). */
        private val SOUND_AGAIN_AFTER = 2.seconds
        private const val SOUND_TRIES = 3

        /** A nudge stands for this long at least, wherever the place goes by itself meanwhile. */
        private val NUDGE_STANDS = 10.seconds

        /** What the live could not be told of his microphone is told again after this. */
        private val TELL_AGAIN_AFTER = 5.seconds

        /** A beat a second, for as long as it is listened to. */
        private fun everySecond(): Flow<Unit> = flow {
            while (true) {
                delay(1_000.milliseconds)
                emit(Unit)
            }
        }
    }
}
