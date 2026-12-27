package app.albayt.feature.live

import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveLeaving
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.VersesAround
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Notice
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Way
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The listener's page of one live (design v10 L3a with L3c, L3d, L3h, L5, L6, L6a, L6b, L6d; docs/specs/screens/
 * live.md, "The listener's page"), over the seam's [Lives] (docs/specs/realtime.md, "A live").
 *
 * - **Opening the page is entering the live,** as a listener inside it. The page shows «جارٍ الدخول» at once; when
 *   no answer has come after the rules' ten seconds it says «تعذّر الدخول»; a failure is said with its cause; and
 *   what the rules refuse is said in that reason's own words: a live that has not begun, one that is over, a person
 *   who was removed.
 * - **It shows what the phone is sent, and never more.** The live's state, its stage and its count are the
 *   service's. A verse is shown only at a place the service sent, which a person set (the rules have no other);
 *   with none, or with an address the Quran does not have, the wheel shows no verse and says that the place is not
 *   known. The verses themselves are read from the verse data on the phone.
 * - **The wheel follows the recitation** until the person moves it ([LiveIntent.Move]). It then holds the ayah they
 *   stopped on, and returns by a press or by itself after the rules' twenty seconds without a touch. A break has no
 *   wheel: the fixed ayah is the service's.
 * - **A lost connection** is the seam's to say: while the phone tries again the live is held as it was last seen,
 *   and nothing on it can be moved; when it stops trying the page offers to enter again or to leave.
 * - **A live that has not begun is entered when it begins,** as the schedule says it: the page asks the schedule
 *   again with each minute's beat while it waits.
 * - **Closing the page leaves the live,** whichever way it is closed ([LiveLeaving]).
 * - **The sound is not this page's** ([LiveSound]): it is told when the phone is in the live and when it has left,
 *   whether the person left it, it ended, they were removed, or the phone stopped trying. A sound that failed is
 *   asked for again by itself when the phone's connection to the live returns and when the page comes back on
 *   screen, and by a press at any time. Where the phone needs its person's leave to reach the voice server, a sheet
 *   says why before the phone's own question.
 *
 * Nothing is counted here yet: the live's events wait for the tracking plan to say when each is sent.
 */
// The live it is, the three areas of the seam it shows, the verses, leaving after the page, and the sound.
@Suppress("LongParameterList", "TooManyFunctions") // one small step for each thing the seam can say
class LiveViewModel(
    private val live: LiveId,
    private val lives: Lives,
    private val schedule: Schedule,
    session: Session,
    private val verses: LiveVerses,
    private val leaving: LiveLeaving,
    private val sound: LiveSound,
    /** A beat each time a live that has not begun should be asked about again: each minute, unless a test holds it. */
    beats: Flow<Unit> = everyMinute(),
) : ScreenViewModel<LiveUiState, LiveIntent, LiveEffect>(
    LiveUiState(
        title = cardOf(schedule.state.value, live)?.title,
        page = LivePage.Entering(cardOf(schedule.state.value, live)?.phase?.takeIf { it.running }),
        signedIn = session.state.value is SessionState.SignedIn,
        sound = sound.state.value,
    ),
) {

    /** What the phone read of the Quran for the address the service sent. */
    private sealed interface Read {
        data object NoPlace : Read
        data object Reading : Read
        data class Failed(val problem: Problem) : Read
        data class Got(val around: VersesAround) : Read
    }

    private var numbers = LiveNumbers()
    private var entering: Job? = null
    private var failures = 0
    private var soundFailures = 0

    /** The address the service last sent, and what was read for it. */
    private var address: Ayah? = null
    private var read: Read = Read.NoPlace
    private var reading: Job? = null

    /** The last place shown while the reciter recited: what a break's fixed ayah is told apart by. */
    private var lastRecited: Ayah? = null

    /** The ayah the person moved the wheel to, with those around it; null while the wheel follows. */
    private var browsed: VersesAround? = null
    private var moving: Job? = null
    private var returning: Job? = null
    private var saying: Job? = null
    private val fontsFollowed = HashSet<Int>()

    init {
        enter()
        launch { lives.state.collect(::linked) }
        launch { lives.told.collect { if (it == Notice.ReciterIsBack) say(LiveSaid.ReciterIsBack) } }
        launch { schedule.state.collect(::scheduled) }
        launch { session.state.collect { now -> setState { copy(signedIn = now is SessionState.SignedIn) } } }
        launch { sound.state.collect(::heard) }
        // A service that sends nothing by itself is asked again while the page waits for a live to begin.
        launch { beats.collect { if (currentState.page is LivePage.NotBegun) schedule.refresh() } }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page asks: the list is the point
    override fun handle(intent: LiveIntent) {
        when (intent) {
            LiveIntent.Back -> sendEffect(LiveEffect.Back)
            LiveIntent.Retry -> enter()
            LiveIntent.OpenPeople -> if (currentState.page is LivePage.OnAir) setState { copy(people = true) }
            LiveIntent.ClosePeople -> setState { copy(people = false) }
            is LiveIntent.Move -> move(intent.by)
            LiveIntent.ReturnToReciter -> follow()
            LiveIntent.OpenSchedule -> sendEffect(LiveEffect.OpenSchedule)
            LiveIntent.SaidRead -> setState { copy(said = null) }
            LiveIntent.Shown -> if (currentState.sound is SoundState.Failed) hear()
            LiveIntent.HearAgain -> hear()
            is LiveIntent.AllowNetwork -> allowNetwork(intent.orSettings)
            LiveIntent.NotNow -> setState { copy(askingNetwork = false) }
            is LiveIntent.NetworkAnswered -> if (intent.allowed) hear()
        }
    }

    /** The page is closed, by its arrow, the phone's Back or any other way: the live is left all the same. */
    override fun onCleared() {
        sound.leave()
        leaving.leave(live)
        super.onCleared()
    }

    // Entering.

    private fun enter() {
        if (entering?.isActive == true) return
        val known = cardOf(schedule.state.value, live)?.phase?.takeIf { it.running }
        setState { copy(page = LivePage.Entering(known), people = false, said = null) }
        entering = launch {
            val answer = withTimeoutOrNull(numbers.joiningGivesUpAfter) {
                lives.ask(live, PresenceAsk.Enter(Way.Inside))
            }
            when (answer) {
                null -> notEntered(null)
                is Answer.Done -> entered()
                is Answer.Refused -> refused(answer.why)
                is Answer.Failed -> notEntered(Problem.of(answer.cause, again = failures++ > 0))
            }
        }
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
    }

    /**
     * The sound goes with the live. The page [was] another a moment ago: a phone that came into the live joins its
     * sound, and one that is no longer in it, whatever its page goes on to say, leaves it. A sound that was lost for
     * good while the live returned is joined once more.
     */
    private fun soundFollows(was: LivePage) {
        val now = currentState.page
        when {
            now !is LivePage.OnAir -> if (was is LivePage.OnAir) sound.leave()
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
        if (currentState.page is LivePage.Entering) setState { copy(page = LivePage.NotEntered(problem)) }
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
        setState { copy(page = LivePage.NotEntered(Problem.of(cause, again = failures++ > 0))) }
    }

    // What the seam says.

    private fun linked(link: LiveLink) {
        when (link) {
            // Out of every live, or on the way into one: the page's own request says what follows.
            LiveLink.Out, is LiveLink.Joining -> Unit
            is LiveLink.In -> if (link.seen.view.id == live) seen(link.seen, returning = false)
            is LiveLink.Returning -> if (link.seen.view.id == live) seen(link.seen, returning = true)
            is LiveLink.Lost -> if (link.live == live) lost(link.cause)
        }
    }

    /** The phone stopped trying. A live nobody has heard of is one that is over. */
    private fun lost(cause: Cause) {
        follow()
        val was = currentState.page
        val page = if (cause == Cause.Gone) LivePage.Ended(null) else LivePage.ConnectionLost(cause)
        setState { copy(page = page, people = false, said = null) }
        soundFollows(was)
    }

    private fun seen(seen: SeenLive, returning: Boolean) {
        val view = seen.view
        numbers = view.numbers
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
                )
                setState { copy(title = view.title, page = LivePage.OnAir(live, returning)) }
                if (was is LivePage.OnAir && was.returning && !returning) say(LiveSaid.Returned)
            }
        }
        soundFollows(was)
    }

    /** Who is on the stage, the reciter first, each with the face the service sent. */
    private fun stageOf(seen: SeenLive): List<OnStage> {
        val view = seen.view
        return view.stage
            .map { seat ->
                val face = seen.faces[seat.person]
                val reciter = seat.person == view.reciter
                // What a person holds in the house is not sent with a seat: the stage says who recites, and no more.
                OnStage(seat.person, face?.name, face?.picture, seat.micOpen, reciter)
            }
            .sortedByDescending { it.isReciter }
    }

    // The place, and its verses.

    /** The service sent [place]: where it is another address than before, its verses are read. */
    private fun placed(place: Ayah?) {
        if (place == address) return
        address = place
        reading?.cancel()
        if (place == null) {
            read = Read.NoPlace
            return
        }
        read = Read.Reading
        reading = launch(twiceIsSafe = true) {
            val got = verses.around(place.surah, place.ayah)
            if (address != place) return@launch
            read = when (got) {
                // An address that names no ayah shows no verse: never one that was guessed.
                is AppResult.Success -> got.value?.let { Read.Got(it) } ?: Read.NoPlace
                is AppResult.Failure -> Read.Failed(Problem.of(got.error))
            }
            (read as? Read.Got)?.let { fontsOf(it.around) }
            redraw()
        }
    }

    /** What the page shows of the Quran now, from what was read and where the person moved the wheel. */
    private fun shown(phase: Phase): PlaceShown = when (val read = read) {
        Read.NoPlace -> PlaceShown.None
        Read.Reading -> PlaceShown.Reading
        is Read.Failed -> PlaceShown.Unreadable(read.problem)
        is Read.Got -> if (phase == Phase.Reciting) wheelOn(read.around) else fixedOn(read.around)
    }

    /** The wheel: on the ayah the person moved it to, or with the reciter. */
    private fun wheelOn(reciter: VersesAround): PlaceShown.At =
        PlaceShown.At(browsed?.takeIf { it.at.key != reciter.at.key } ?: reciter, reciter.at)

    /** A break's one ayah, with why it is that ayah where this phone can tell. */
    private fun fixedOn(shown: VersesAround): PlaceShown.At {
        val why = lastRecited?.let { if (it == address) FixedWhy.LastRecited else FixedWhy.Chosen }
        return PlaceShown.At(shown, shown.at, why)
    }

    private fun redraw() = setState {
        val page = page as? LivePage.OnAir ?: return@setState this
        copy(page = page.copy(live = page.live.copy(place = shown(page.live.phase))))
    }

    /** Each page a shown verse is printed on has its font followed, once: the fallback first, then its own. */
    private fun fontsOf(around: VersesAround) {
        (listOfNotNull(around.before, around.at) + around.after).map { it.ayah.page }.distinct().forEach { page ->
            if (fontsFollowed.add(page)) {
                launch { verses.font(page).collect { font -> setState { copy(fonts = fonts + (page to font)) } } }
            }
        }
    }

    // The wheel in the person's hand.

    private fun move(by: Int) {
        val page = currentState.page as? LivePage.OnAir ?: return
        val at = page.live.place as? PlaceShown.At ?: return
        // The wheel is the recitation's: a break has none, and a phone that lost its connection holds it still.
        if (page.returning || page.live.phase != Phase.Reciting || by == 0) return
        val from = at.band.at.key
        moving?.cancel()
        moving = launch(twiceIsSafe = true) {
            val to = (verses.step(from.surah, from.ayah, by) as? AppResult.Success)?.value ?: return@launch
            val around = (verses.around(to.surah, to.ayah) as? AppResult.Success)?.value ?: return@launch
            fontsOf(around)
            browsed = around
            redraw()
            returnLater()
        }
    }

    /** Back with the reciter after the rules' twenty seconds without a touch. */
    private fun returnLater() {
        returning?.cancel()
        returning = launch {
            delay(numbers.wheelReturnsAfter)
            browsed = null
            redraw()
        }
    }

    /** The wheel follows the recitation again. */
    private fun follow() {
        moving?.cancel()
        returning?.cancel()
        if (browsed == null) return
        browsed = null
        redraw()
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

    /** One line over the page, for three seconds. */
    private fun say(said: LiveSaid) {
        setState { copy(said = said) }
        saying?.cancel()
        saying = launch {
            delay(SAID_FOR)
            setState { if (this.said == said) copy(said = null) else this }
        }
    }

    private companion object {
        /** «عدت إلى البث» "for three seconds" (the answers, point 13). */
        val SAID_FOR = 3.seconds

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
