package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.MicrophoneOpening
import app.albayt.core.domain.SoundState
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Notice
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Lives
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * This person's own part in a live somebody else recites (design v10 L3g, L4c, X2; docs/specs/screens/live.md, "The
 * hand, and speaking"): their hand, their seat, and their microphone while they have one.
 *
 * The live decides who is on the stage and who may speak ([Lives.ask]), and the voice server lets nobody else be heard.
 * What is this phone's own is its microphone, and three things hold of it whatever happens around it:
 *
 * - **It opens by itself at two moments and at no other** ([Moment]): when they are accepted, once the phone allows it,
 *   and when the recitation pauses (the owner, 27 December 2026: "When the reciter pause the mic for them open"). At a
 *   pause it comes back as its person left it ([comesOpen]). They are told before anybody hears them. A moment that
 *   finds the app not in front, the phone in a call, or no connection passes: nothing opens later because a call is
 *   over, a connection is back or the app is in front again. One that is sent and not [wanted] is closed at once.
 * - **It is closed the moment it may not be open** ([whyClosed]): the recitation goes on, the seat is gone, the app is
 *   left, the phone is called, the connection or the sound is lost.
 * - **It is shown closed at once.** What the page shows is [wanted] together with the sound's own word, so a closing is
 *   seen before the sound has stopped and never after it. The live is told of it then, and again until it has heard.
 */
@Suppress("TooManyFunctions") // one small step for each thing the person does or the live says
internal class OwnSeat(
    private val live: LiveId,
    private val lives: Lives,
    private val sound: LiveSound,
    private val taken: Flow<Taken?>,
    private val page: Page,
) {
    /** What this needs of the page it is part of. */
    interface Page {
        fun launch(work: suspend () -> Unit): Job

        /** The live as the seam now has it is read, so that an answer is followed by what it changed. */
        fun look()

        /** Where the person stands may have changed. */
        fun changed()
        fun say(said: LiveSaid)

        /** «أُرسل طلب الانضمام.» goes with the request it speaks of. */
        fun theHandIsDown()

        /** A line that says that the microphone is closed goes as it opens, and one that says "open" as it closes. */
        fun theMicrophoneOpens()
        fun theMicrophoneCloses()

        /** Opens the phone's own question about the microphone; with [orSettings] its settings after it. */
        fun askThePhone(orSettings: Boolean)
        fun signIn()
    }

    /** What the person had when this phone lost the live, to be compared with what is left on its return. */
    private class Had(val hand: Boolean, val seat: Boolean, val open: Boolean)

    /** What opens the microphone with no press on it, with what is said as it opens, and of one that cannot. */
    private enum class Moment(val open: LiveSaid, val closed: LiveSaid) {
        Accepted(LiveSaid.AcceptedOpen, LiveSaid.Accepted),
        Pause(LiveSaid.NowOpen, LiveSaid.MayOpen),
    }

    /** The phone was asked for its leave by a person who wants to speak. [left]: its question took the page's place. */
    private class Asked(val moment: Moment, var left: Boolean = false)

    private var view: LiveView? = null
    private var returning = false
    private var had: Had? = null
    private var inFront = true
    private var leave = MicrophoneLeave.NotAsked
    private var asking = false
    private var goingDown = false

    /** The microphone is to be open: from their press, or a [Moment], until they, or anything else, close it. */
    private var wanted = false

    /**
     * Whether it opens at the next pause: as its person left it. Closed by their own press, or by whoever runs the
     * live, it stays closed until their own press; nothing else that closes one is their wish. What was done to a seat
     * this page did not see being given is not known, and it is as one they closed.
     */
    private var comesOpen = false

    /** The live was recited since its last break: the next one is a pause. */
    private var recited = false

    /** The sound as it last was; and this phone put out of the room in a break, while it is not known what for. */
    private var soundWas: SoundState = sound.state.value
    private var putOut: Job? = null

    /** What this phone asks of its microphone is asked one thing after another, and arrives in that order. */
    private val microphoneAsks = Mutex()

    /** The moment has come, and the sound of the live is not there yet: it is put out of the room by every play. */
    private var coming: Moment? = null
    private var comingJob: Job? = null
    private var asked: Asked? = null

    /** What brought the sheet of the microphone. */
    private var sheetIs = Moment.Accepted

    /** It is asked of the live and of the voice, and not answered yet. */
    private var opening = false
    private var openingJob: Job? = null

    /** The live is being told that it is closed; and it is still given the time to say why it closed it. */
    private var telling: Job? = null
    private var givesTime = false

    /** It was open, and something closed it that has not said yet what it was: the live says so a moment later. */
    private var closedUnsaid = false

    /** A cut closed it, and it has not opened since: said again on the return, as the live's line covered the first. */
    private var closedByCut = false
    private var watching = false
    private var watchingJob: Job? = null
    private var takenNow: Taken? = null

    var sheet: SeatSheet? = null
        private set

    private val on: SoundState.On? get() = sound.state.value as? SoundState.On

    /** On the stage of somebody else's live, from whichever of their phones; and from this one. */
    private val isSeated: Boolean get() = view?.me.let { it?.seat != null && !it.isReciter }
    private val sits: Boolean get() = isSeated && view?.me?.seatIsHere == true

    /** What the foot of the page has for this person now. */
    val standing: Standing
        get() {
            val me = view?.me
            return when {
                me == null || me.isReciter || sound.state.value == SoundState.NotBuilt -> Standing.None
                me.seat != null -> Standing.Seated(microphone(), goingDown)
                asking -> Standing.Listens(HandIs.OnItsWay)
                else -> Standing.Listens(if (me.handUp) HandIs.Up else HandIs.Down)
            }
        }

    private fun microphone(): OwnMicrophoneIs {
        val on = on?.takeIf { !it.returning && !returning }
        return when {
            !sits -> OwnMicrophoneIs.OnAnotherPhone
            view?.phase == Phase.Reciting -> OwnMicrophoneIs.HeldClosed
            wanted -> if (on?.microphoneOpen == true) OwnMicrophoneIs.Open else OwnMicrophoneIs.Opening
            on == null || goingDown -> OwnMicrophoneIs.NoSound
            leave == MicrophoneLeave.RefusedOnce -> OwnMicrophoneIs.RefusedOnce
            leave == MicrophoneLeave.RefusedForGood -> OwnMicrophoneIs.RefusedForGood
            else -> OwnMicrophoneIs.Closed
        }
    }

    // What the live and the sound say.

    /** The live as it now is for this person; with [returning] as it was last seen, by a phone that lost it. */
    fun seen(now: LiveView, returning: Boolean) {
        if (returning && !this.returning) cut()
        val was = view
        // What happened while this phone was away is told on its return, and opens nothing any more.
        val missed = was == null || this.returning
        view = now
        this.returning = returning
        if (!returning) {
            if (was != null && sits && was.me.seat == null) accepted(missed)
            if (was != null && now.phase == Phase.Reciting && was.phase != Phase.Reciting) recitationGoesOn()
            pauses(missed)
        }
        settle()
    }

    /** The live is over for this phone, it is in another, or it stopped trying to return to this one ([lost]). */
    fun gone(lost: Boolean = false) {
        if (lost) cut() else had = null
        // A cut is nobody's wish: the seat may still be theirs when they enter again.
        if (!lost) comesOpen = false
        knowsWhatFor()
        asked = null
        view = null
        returning = false
        settle()
    }

    /** What is to be said of the seat or the hand now that the phone is back in the live; null for nothing. */
    fun returned(): LiveSaid? {
        val had = had.also { this.had = null }
        val me = view?.me
        return when {
            had == null || me == null -> null
            had.seat && me.seat == null -> LiveSaid.SeatGone
            had.hand && !me.handUp && me.seat == null -> LiveSaid.HandGone
            had.open -> LiveSaid.ReturnedClosed
            else -> null
        }
    }

    private fun cut() {
        val me = view?.me
        if (me == null || had != null) return
        had = Had(hand = me.handUp, seat = sits, open = wanted || closedUnsaid || closedByCut)
        closedUnsaid = false
        closedByCut = false
    }

    /** What this person alone is told. That a hand was accepted, or declined, the live's own state says. */
    fun told(notice: Notice) {
        val said = when (notice) {
            Notice.MutedByAModerator -> LiveSaid.Muted.takeIf { sits }
            Notice.TakenDown -> LiveSaid.TakenDown
            else -> null
        } ?: return
        comesOpen = false
        stop()
        page.say(said)
        settle()
    }

    /** The sound of the live says something else of itself. */
    fun heard() {
        val was = soundWas
        val now = sound.state.value
        soundWas = now
        when (now) {
            SoundState.Joining -> if (was is SoundState.On && !was.returning) isPutOut()
            is SoundState.On -> Unit
            else -> knowsWhatFor()
        }
        settle()
    }

    /**
     * Put out of the room in a break: it is a play, since the service puts nobody with a seat out for anything else,
     * and its word is on its way. This phone is back in the room before that word, and opens nothing for being back.
     * With no word in its time it was a recitation too short for this phone to have been told of; or the connection was
     * dead and was made anew, before anything of theirs was heard over it. Either way the pause is now.
     */
    private fun isPutOut() {
        knowsWhatFor()
        if (!sits || view?.phase != Phase.Break) return
        putOut = page.launch {
            delay(SAYS_WHY_WITHIN)
            sound.state.first { it is SoundState.On && !it.returning }
            putOut = null
            recited = recited || view?.phase == Phase.Break
            pauses(missed = returning)
            settle()
        }
    }

    private fun knowsWhatFor() {
        putOut?.cancel()
        putOut = null
    }

    /** Accepted onto the stage: the phone's own question comes now, if it must, and never before (X2). */
    private fun accepted(missed: Boolean) {
        comesOpen = true
        when (leave) {
            MicrophoneLeave.Allowed -> if (missed) page.say(LiveSaid.Accepted) else comes(Moment.Accepted)
            MicrophoneLeave.NotAsked -> askFor(Moment.Accepted)
            MicrophoneLeave.RefusedOnce, MicrophoneLeave.RefusedForGood -> Unit
        }
    }

    /** A break after a recitation: whose microphone was not closed by a wish of theirs, or for them, has it open. */
    private fun pauses(missed: Boolean) {
        val phase = view?.phase
        val now = recited && phase == Phase.Break
        recited = phase == Phase.Reciting || recited && !now
        val opens = now && !missed && sits && comesOpen && leave == MicrophoneLeave.Allowed
        if (opens && !wanted && coming == null) comes(Moment.Pause)
    }

    private fun recitationGoesOn() {
        closedByCut = false
        knowsWhatFor()
        val wasOpen = wanted || closedUnsaid
        asked = null
        stop()
        if (sheet == SeatSheet.AskMicrophone) sheet = null
        if (wasOpen) page.say(LiveSaid.ClosedForRecitation)
    }

    // What the person does.

    /** The page is in front, or no longer is. */
    fun inFront(now: Boolean) {
        inFront = now
        // The phone's own question takes the page's place once. Whoever leaves the app after it has left.
        if (!now) asked?.let { if (it.left) asked = null else it.left = true }
        settle()
    }

    /** Whether the phone lets the app use its microphone, as it stands or as it was just answered. */
    fun microphoneIs(now: MicrophoneLeave) {
        val was = leave
        leave = now
        if (now == MicrophoneLeave.Allowed && sheet == SeatSheet.AskMicrophone) sheet = null
        if (now != MicrophoneLeave.Allowed && now != was) asked = null
        // Allowed in the phone's settings, which the app was left for: it is theirs to open.
        val mayNow = now == MicrophoneLeave.Allowed && was != MicrophoneLeave.Allowed && asked == null
        if (mayNow && sits && view?.phase != Phase.Reciting) page.say(LiveSaid.MayOpen)
        settle()
    }

    /** A press on the hand: it is raised, or taken back. */
    fun hand() {
        // While the phone is cut off, or a press is on its way, the hand takes none.
        val me = view?.me?.takeIf { it.seat == null && !returning && !asking } ?: return
        if (!me.role.signedIn) return page.signIn()
        val raises = !me.handUp
        asking = true
        page.launch {
            val answer = lives.ask(live, if (raises) StageAsk.RaiseHand else StageAsk.TakeBackHand)
            asking = false
            page.look()
            answered(raises, answer)
            settle()
        }
        settle()
    }

    private fun answered(raises: Boolean, answer: Answer<Unit, Refusal>) {
        val pressed = if (raises) Pressed.RaiseHand else Pressed.TakeBackHand
        when (answer) {
            is Answer.Failed -> page.say(LiveSaid.NotDone(pressed, Problem.of(answer.cause)))
            is Answer.Done -> if (raises) sent()
            is Answer.Refused -> when (answer.why) {
                // The press arrived twice, or another phone of theirs raised it.
                Refusal.AlreadySo -> if (raises) sent()
                // It was answered meanwhile: the page shows what came of it.
                Refusal.AlreadyOnTheStage, Refusal.NoSuchRequest -> Unit
                Refusal.NeedsAccount -> page.signIn()
                Refusal.LiveEnded, Refusal.Removed -> Unit
                else -> page.say(LiveSaid.NotDone(pressed, Problem.of(Cause.Unexpected)))
            }
        }
    }

    private fun sent() {
        val now = view ?: return
        if (now.me.handUp) page.say(LiveSaid.HandSent(stageFull = now.stage.size >= now.numbers.stageSeats))
    }

    /** A press on their microphone's line. */
    fun microphonePressed() {
        when (microphone()) {
            OwnMicrophoneIs.Open, OwnMicrophoneIs.Opening -> {
                comesOpen = false
                stop()
            }
            OwnMicrophoneIs.Closed -> {
                comesOpen = true
                if (leave == MicrophoneLeave.Allowed) open() else askFor(Moment.Pause)
            }
            // A second "no" is an answer, and opens nothing more: the settings are for a phone that asks no more.
            OwnMicrophoneIs.RefusedOnce -> {
                comesOpen = true
                asked = Asked(Moment.Pause)
                page.askThePhone(orSettings = false)
            }
            OwnMicrophoneIs.RefusedForGood -> {
                comesOpen = true
                page.askThePhone(orSettings = true)
            }
            OwnMicrophoneIs.HeldClosed, OwnMicrophoneIs.NoSound, OwnMicrophoneIs.OnAnotherPhone -> Unit
        }
        settle()
    }

    private fun askFor(moment: Moment) {
        sheetIs = moment
        sheet = SeatSheet.AskMicrophone
    }

    /** «اسمح», on a sheet that says «افتح الميكروفون لتتكلم»: once the phone allows it, it opens. */
    fun allow() {
        sheet = null
        asked = Asked(sheetIs)
        page.askThePhone(orSettings = false)
        settle()
    }

    /** «ليس الآن» "returns them to the listeners and frees the seat" (X2). */
    fun notNow() = comeDown()

    fun askLeave() {
        if (isSeated && !goingDown && !returning) sheet = SeatSheet.LeaveStage
        page.changed()
    }

    fun closeSheet() {
        sheet = null
        page.changed()
    }

    /** They come down: the microphone closes at once, whatever the live answers. */
    fun comeDown() {
        sheet = null
        comesOpen = false
        asked = null
        stop()
        if (!isSeated || goingDown) return page.changed()
        goingDown = true
        page.launch {
            val answer = lives.ask(live, StageAsk.ComeDown)
            goingDown = false
            page.look()
            when {
                answer is Answer.Failed -> page.say(LiveSaid.NotDone(Pressed.LeaveStage, Problem.of(answer.cause)))
                answer is Answer.Done -> page.say(LiveSaid.CameDown)
            }
            settle()
        }
        settle()
    }

    // The microphone.

    /** Nothing stands in the way of a microphone that would open by itself, but perhaps the sound and a call. */
    private val mayCome: Boolean
        get() = sits && comesOpen && inFront && !wanted && !returning && !goingDown &&
            leave == MicrophoneLeave.Allowed && view?.phase != Phase.Reciting

    /**
     * It opens by itself, now. The room may still be on its way back from the recitation, whose play puts everyone who
     * might speak out of it, and is waited for; a call is not. The live is asked for nothing before all is ready.
     */
    private fun comes(moment: Moment) {
        coming = moment
        if (!mayCome) return passes()
        comingJob = page.launch {
            val there = withTimeoutOrNull(SOUND_IS_BACK_WITHIN) {
                sound.state.first { it is SoundState.On && !it.returning }
            }
            val taken = taken.first()
            coming = null
            when {
                // The sound has its own line.
                there == null -> Unit
                taken != null -> page.say(moment.closed)
                else -> open(moment.open)
            }
            settle()
        }
        // As with what is opening: work begins at once, before it is held here.
        if (coming == null) comingJob?.cancel()
    }

    /** A person who wanted to speak and has now allowed the microphone has it open; and what waited in vain is over. */
    private fun momentsPass() {
        val allowed = asked?.takeIf { leave == MicrophoneLeave.Allowed && inFront }
        if (allowed != null) {
            asked = null
            comes(allowed.moment)
        }
        if (coming != null && !mayCome) passes()
    }

    /** The moment is over before it opened. Who was not there to see it is told, once they are, that it is closed. */
    private fun passes() {
        val moment = coming ?: return
        coming = null
        comingJob?.cancel()
        if (inFront || !comesOpen) return
        if (sits && view?.phase != Phase.Reciting) page.say(moment.closed)
    }

    /** With [said], of one that opens by itself: before the first sound of it is sent. */
    private fun open(said: LiveSaid? = null) {
        wanted = true
        opening = true
        closedUnsaid = false
        closedByCut = false
        page.theMicrophoneOpens()
        // Whatever the phone would close it for is known before the live is asked.
        watchThePhone()
        if (!wanted) return
        openingJob = page.launch {
            val problem = opened(said)
            opening = false
            if (problem != null) {
                stop()
                page.say(LiveSaid.NotDone(Pressed.OpenMicrophone, problem))
            }
            settle()
        }
        // Work begins at once, before it is held here: what closed the microphone meanwhile ends it now.
        if (!opening) openingJob?.cancel()
    }

    /** Asks the live for it, waits for the voice server's leave, and opens it. Answers what stood in the way. */
    private suspend fun opened(said: LiveSaid?): Problem? {
        val answer = microphoneAsks.withLock {
            val asked = lives.ask(live, StageAsk.OpenMic)
            if (asked == Answer.Refused(Refusal.AlreadySo) && on?.maySpeak != true) {
                // The live has it open from before a cut, and this phone's leave went with its place in the room: leave
                // is given only to a microphone that opens.
                lives.ask(live, StageAsk.CloseMic)
                lives.ask(live, StageAsk.OpenMic)
            } else {
                asked
            }
        }
        return when (answer) {
            is Answer.Failed -> Problem.of(answer.cause)
            is Answer.Done -> sentNow(said)
            // The recitation went on, the seat is gone or on another phone: the page shows it, and has said it.
            is Answer.Refused -> if (answer.why == Refusal.AlreadySo) sentNow(said) else null.also { stop() }
        }
    }

    private suspend fun sentNow(said: LiveSaid?): Problem? {
        withTimeoutOrNull(LEAVE_ARRIVES_WITHIN) {
            sound.state.first { it !is SoundState.On || it.maySpeak }
        }
        if (said != null && on?.maySpeak == true) page.say(said)
        return when (val opened = sound.openMicrophone()) {
            MicrophoneOpening.Open -> null
            MicrophoneOpening.NoLeave -> Problem.of(Cause.Service)
            is MicrophoneOpening.Failed -> Problem.of(opened.cause)
            MicrophoneOpening.NotAllowedByPhone -> {
                // The person took the leave back in the phone's settings.
                stop()
                leave = MicrophoneLeave.NotAsked
                askFor(Moment.Pause)
                null
            }
        }
    }

    /** It is no longer wanted open. What is sent stops with [settle], and the live is told there. */
    private fun stop() {
        wanted = false
        opening = false
        closedUnsaid = false
        openingJob?.cancel()
        page.theMicrophoneCloses()
    }

    /** Why a microphone that is wanted may not be open, as what is said of it; null while it may. */
    private fun whyClosed(): Closing? {
        val on = on
        return when {
            !sits || view?.phase == Phase.Reciting -> Closing.SaidElsewhere
            // Said with the return.
            returning -> Closing.SaidElsewhere
            !inFront -> Closing.Said(LiveSaid.ClosedAway)
            takenNow == Taken.ByACall -> Closing.Said(LiveSaid.ClosedByCall)
            takenNow == Taken.ByNoConnection || on?.returning == true -> Closing.Said(LiveSaid.ClosedByCut)
            // The room let this phone go: what for, the live says a moment later.
            sound.state.value == SoundState.Joining || sound.state.value == SoundState.Off -> Closing.NotSaidYet
            // Another sound began, or it failed: the sound has its own line.
            on == null -> Closing.SaidElsewhere
            !opening && !on.microphoneOpen -> Closing.NotSaidYet
            else -> null
        }
    }

    private sealed interface Closing {
        class Said(val said: LiveSaid) : Closing
        data object SaidElsewhere : Closing
        data object NotSaidYet : Closing
    }

    /** After anything changed: the microphone is as it may be, the live knows it, and so does the page. */
    private fun settle() {
        momentsPass()
        val why = if (wanted) whyClosed() else null
        if (why != null) {
            stop()
            closedUnsaid = why == Closing.NotSaidYet
            if (why is Closing.Said) {
                closedByCut = why.said == LiveSaid.ClosedByCut
                page.say(why.said)
            }
        }
        // Of this live alone: the app has one sound, and in another live it may be the reciter's own that is open.
        if (!wanted && on?.microphoneOpen == true && view?.me?.isReciter == false) {
            page.launch { sound.closeMicrophone() }
        }
        sheet = sheet?.takeIf { if (it == SeatSheet.AskMicrophone) sits else isSeated && !returning }
        if (view?.me?.handUp != true && !asking) page.theHandIsDown()
        watchThePhone()
        tellTheLive()
        page.changed()
    }

    /** The phone's own interruptions are listened to only while the microphone is open or opening. */
    private fun watchThePhone() {
        if (wanted && !watching) {
            watching = true
            watchingJob = page.launch {
                taken.collect {
                    takenNow = it
                    settle()
                }
            }
            if (!watching) watchingJob?.cancel()
        } else if (!wanted && watching) {
            watching = false
            takenNow = null
            watchingJob?.cancel()
        }
    }

    private val isSaidOpen: Boolean
        get() = !wanted && !returning && sits && view?.me?.seat?.micOpen == true

    /**
     * The live still shows their microphone open, and it is closed: it is told, until it has heard. One that was closed
     * from outside is mostly the live's own doing (the reciter goes on, or mutes them), whose word is on its way: it is
     * given the time to say so first, so that the two do not meet at the service.
     */
    private fun tellTheLive() {
        if (!isSaidOpen || goingDown) return
        // Said since, or closed now by something else that is known: there is nothing more to give time for.
        val isKnown = givesTime && !closedUnsaid
        if (telling != null && !isKnown) return
        telling?.cancel()
        givesTime = closedUnsaid
        val tells = page.launch {
            if (givesTime) delay(SAYS_WHY_WITHIN)
            givesTime = false
            while (microphoneAsks.withLock { isSaidOpen && lives.ask(live, StageAsk.CloseMic) is Answer.Failed }) {
                delay(TELL_AGAIN_AFTER)
            }
        }
        telling = tells
        tells.invokeOnCompletion { if (telling == tells) telling = null }
    }

    private companion object {
        /**
         * The live has said that the microphone may open, and the voice server's leave is on its way to this phone: the
         * service answers only once the leave was given, and waits five seconds for that itself (`VoiceNumbers`).
         */
        val LEAVE_ARRIVES_WITHIN = 5.seconds

        /** A phone that was put out of the room by a play is back in it at once, or after a pass or two more. */
        val SOUND_IS_BACK_WITHIN = 5.seconds
        val TELL_AGAIN_AFTER = 5.seconds

        /** What the voice server did for the live is said by the live a moment after it, and is given this long. */
        val SAYS_WHY_WITHIN = 2.seconds
    }
}
