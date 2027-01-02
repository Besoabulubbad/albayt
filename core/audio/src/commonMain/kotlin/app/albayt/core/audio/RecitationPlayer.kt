package app.albayt.core.audio

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.SystemAppClock
import app.albayt.core.common.TryAgain
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.model.Reciter
import app.albayt.core.model.Sound
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Where the engine is in the loaded file, and what it is doing there. The wish to play and the sound are two things,
 * and an engine says both:
 *
 * - [playing] is the **wish** to play: true from play until pause, whoever paused (the person, the app, or the phone
 *   when it takes the sound away for good). It stays true while no sound comes: while the engine fetches what it
 *   needs, while a call or another app silences it for a time, and after the engine gave up on the file. The
 *   controls follow it, so the button is the pause for as long as the wish is to play.
 * - [sounding] is the engine's own word that sound is heard now, its place moving on. Only this is counted as
 *   listening. It is never true without the wish.
 * - [ended] when the file has run out.
 * - [waiting] when the wish is to play and no sound comes because the engine is still fetching what it needs.
 * - [failed] when the engine gave up on the file: it could not be fetched, or could not be played. Nothing sounds
 *   until a file is loaded again. [why] is the platform's own word for the cause, where it gives one: a connection
 *   that failed ([SoundFailure.ConnectionLost], whether it was ever there or not, which the engine cannot know), a
 *   host that answered with an error, a file that cannot be played. Null where it says nothing the app can use.
 *
 * | | [playing] | [sounding] | [waiting] | [failed] |
 * |---|---|---|---|---|
 * | sound is heard | true | true | false | false |
 * | fetching, to play | true | false | true | false |
 * | paused | false | false | false | false |
 * | silenced for a time by a call or another app | as the platform keeps it | false | false | false |
 * | gave up on the file | as the platform keeps it | false | false | true |
 */
data class EnginePosition(
    val ms: Long,
    val playing: Boolean,
    val sounding: Boolean,
    val ended: Boolean,
    val waiting: Boolean = false,
    val failed: Boolean = false,
    val why: SoundFailure? = null,
)

/**
 * The platform's audio player: Media3 behind a media session on Android (background playback and media controls,
 * ADR 0024), AVPlayer on iOS. It plays one file at a time; [RecitationPlayer] decides what and where.
 */
interface AudioEngine {
    /** Opens [url] and returns once it can be sought (a seek sent before that would be lost). */
    suspend fun load(url: String, title: String, reciter: Reciter)
    suspend fun play()
    suspend fun pause()
    suspend fun seekTo(ms: Long)
    suspend fun setSpeed(speed: Float)
    suspend fun position(): EnginePosition
    suspend fun stop()
}

/**
 * The recitation (design v8 MushafPlay, ADR 0007; design v10 Q4 and Q5): plays one ayah («استمع»), from an ayah
 * onwards, or exactly the selected ayahs, following the timings to know the ayah being recited, repeating an ayah or
 * the surah, and moving to the next surah when one ends. Every surah is one file; the engine is asked where it is
 * every [tickMs], and sooner when an ayah is about to end.
 *
 * **Where it stops by itself.** A recitation that runs on from an ayah stops after the last ayah of the person's
 * «استمع حتى» ([choices]), which may be in a later surah. «مؤقت النوم» stops any recitation at the end of the ayah
 * being recited once its time, counted on [clock], has run out. Either way [PlaybackState.ended] says why.
 *
 * **A recitation, for the timer and the counts,** begins when sound is asked for from silence or in place of another
 * recitation, and is over when it ends by itself, fails, or the person stops it. Pausing, playing on and skipping
 * are inside it. [usage] is told of its start and of its end, and of the time it sounded: the time the engine said
 * sound was heard ([EnginePosition.sounding]), not the time the wish was to play.
 *
 * **A sound that fails.** It fails when its surah cannot be had from the source, and when the engine gives up on the
 * file, at its opening or in the middle of it ([EnginePosition.failed]). Either way the recitation is over, once,
 * with [PlaybackState.failure], which says why as far as it is known: the source's own answer, or the engine's
 * ([EnginePosition.why]). The wish to play ends with it, and nothing is tried again until the person asks: play
 * then goes on from the ayah where the sound stopped, with the file fetched anew.
 *
 * **A connection that fails is waited for** ([connected]; docs/specs/errors.md, "Solve it first"). The recitation is
 * then held and not over ([PlaybackState.held]): when the connection is back it goes on by itself, from the start of
 * the ayah where the sound stopped. Where the phone says that it is connected all the while, it is tried twice more,
 * after two seconds and after four. It fails as above when that does not help, when the connection stays away for
 * [HOLD], since a sound that begins later than that would surprise, when the sleep timer runs out meanwhile, and
 * when the person pauses it. Given no [connected], it waits for nothing.
 *
 * **A place that does not answer.** With a connection there, a surah that could not be had or that broke off is first
 * asked of the other place that holds it, where its reciter has one ([RecitationSource.elsewhere]); once for a surah.
 *
 * **A sound the phone silences.** A call, or another app's sound, can silence the engine while the wish to play
 * stands. The recitation is then still under way and nothing here ends or pauses it: what happens to the sound is
 * the platform's (on Android, Media3's handling of audio focus), and the player follows what the engine says.
 *
 * **One sound.** The player takes [sound] when a recitation is asked for, which stops the radio if that is what
 * plays; and when the radio is asked for, the recitation is stopped: cleared, as when the person stops it, with the
 * speed kept for the next one. Given no [OneSound], it plays alone.
 */
@Suppress(
    "TooManyFunctions", // one player: its controls, its limits and its timer are one state
    "LongParameterList", // the sound's three parts, what the domain answers (names, choices, clock, counts), one sound
)
class RecitationPlayer(
    private val source: RecitationSource,
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val tickMs: Long = TICK_MS,
    private val names: SurahNames = SurahNames { null },
    private val choices: ListeningChoices = ListeningChoices.Default,
    private val clock: AppClock = SystemAppClock(),
    private val usage: RecitationUsage = RecitationUsage.None,
    private val sound: OneSound = OneSound(),
    private val connected: Flow<Boolean>? = null,
) {
    private val playback = MutableStateFlow(PlaybackState())

    val state: StateFlow<PlaybackState> = playback.asStateFlow()

    private val sleepIn = MutableStateFlow<Duration?>(null)

    /**
     * The time left on «مؤقت النوم», in whole seconds, or null while no timer runs. At zero the recitation stops
     * with the ayah being recited.
     */
    val sleepLeft: StateFlow<Duration?> = sleepIn.asStateFlow()

    private var loaded: SurahRecitation? = null

    /** Another reciter was chosen since [loaded] was had: it still says which ayah follows which, and is not played. */
    private var another = false
    private var job: Job? = null

    /** The recitation under way, from its start to its end: what the timer and the counts belong to. */
    private var run: Run? = null

    /** The last ayah a recitation that runs on recites; null for one ayah and for a selection, which have their own. */
    private var limit: AyahKey? = null

    /** The recitation under way runs on with no end, and from the Mushaf's last ayah to its first ([limit] is null). */
    private var round = false

    /** «استمع حتى» was changed while reciting: the limit is asked for again at the next look. */
    private var limitChanged = false

    private var sleepAt: Instant? = null
    private var countdown: Job? = null

    /** Why the sound has just failed: set where that is seen, and read by [recite], which waits or ends it. */
    private var failing: SoundFailure? = null

    /** The engine was given a file since it was last emptied: it can be asked to play from outside the app. */
    private var given = false

    /** Another sound gave way to this one: the engine still holds its file, and is emptied before anything else. */
    private var silence = false

    init {
        sound.seat(Sound.Recitation) { end(RecitationStop.OtherSound) }
    }

    /** «استمع»: this ayah, then stop (or again and again with the ayah repeated). */
    fun playAyah(key: AyahKey) = begin(PlayScope.Ayah(key))

    /** From this ayah onwards, as far as «استمع حتى» says. */
    fun playFrom(key: AyahKey) = begin(PlayScope.FromHere(key))

    /** Exactly [from] to [to] (in Mushaf order), then stop. */
    fun playRange(from: AyahKey, to: AyahKey) = begin(PlayScope.Range(from, to))

    /**
     * Also while the sound is still being fetched: it is then ready, and does not start by itself. One that is held
     * for a connection has nothing to be ready: the waiting is over, and it stands as one that failed.
     */
    fun pause() {
        playback.value.held?.let {
            job?.cancel()
            fail(it)
            if (given) job = scope.launch { watch() }
            return
        }
        if (sound.free(Sound.Recitation)) scope.launch { engine.pause() }
        playback.update { it.copy(playing = false, loading = false) }
    }

    /**
     * Plays on. A recitation that had ended starts again: one ayah or a selection that finished from its start; what
     * the sleep timer stopped, and what ran on to its «استمع حتى», from the ayah after the last one recited.
     */
    fun resume() {
        val now = playback.value
        val play = now.scope ?: return
        // Ended, or failed: there is nothing under way to play on.
        if (run == null) return start(onwards(play, now))
        playback.update { it.copy(playing = true) }
        scope.launch {
            engine.play()
            // A timer that ran out while the recitation was paused counts again from this play.
            if (sleepAt == null) armSleep()
        }
    }

    fun stop() {
        end(RecitationStop.User)
        // The engine is emptied, so the next play loads its surah again. Not while another sound has it.
        if (sound.free(Sound.Recitation)) scope.launch { engine.stop() }
        sound.leave(Sound.Recitation)
    }

    /**
     * The recitation is over and nothing of it is left but the speed and the repeat the person chose: the person
     * stopped it, or another sound began ([OneSound]). The engine is not touched here.
     */
    private fun end(why: RecitationStop) {
        job?.cancel()
        endRun(why)
        loaded = null
        limit = null
        playback.value = PlaybackState(speed = playback.value.speed, repeat = playback.value.repeat)
    }

    /** The speed of this and every later recitation. Another sound that plays meanwhile is never given it. */
    fun setSpeed(speed: Float) {
        if (sound.free(Sound.Recitation)) scope.launch { engine.setSpeed(speed) }
        playback.update { it.copy(speed = speed) }
    }

    /** Off → the ayah → the surah → off. */
    fun cycleRepeat() = playback.update {
        it.copy(repeat = RecitationRepeat.entries[(it.repeat.ordinal + 1) % RecitationRepeat.entries.size])
    }

    /**
     * The next or previous ayah. Past a surah's last ayah, the next surah's first; before a surah's first ayah, and
     * after the Mushaf's last, it stays (the previous surah's last ayah would need its file first).
     */
    fun skip(forward: Boolean) {
        val surah = loaded
        val current = playback.value.current
        val playing = playback.value.scope
        if (surah == null || current == null || playing == null) return
        val target = (if (forward) after(current) else surah.ayahs.getOrNull(surah.indexOf(current) - 1)?.key) ?: return
        start(
            when (playing) {
                is PlayScope.Ayah -> PlayScope.Ayah(target)
                is PlayScope.FromHere -> PlayScope.FromHere(target)
                // Inside the range only: past its end there is nothing to skip to.
                is PlayScope.Range -> if (playing.end < target) return else PlayScope.Range(target, playing.end)
            },
        )
    }

    /**
     * «استمع حتى» was changed: a recitation that runs on takes the new limit from the ayah being recited. One that
     * starts later asks for it then.
     */
    fun untilChanged() {
        limitChanged = true
    }

    /**
     * Another reciter was chosen: a recitation that plays goes on with them, from the start of the ayah being
     * recited. One that is paused, or is over, is theirs when it is played again. The radio is not this player's.
     */
    fun reciterChanged() {
        val now = playback.value
        val play = now.scope ?: return
        another = true
        if (run == null) return
        val from = play.from(now.current ?: play.start)
        if (now.playing) return start(from)
        job?.cancel()
        endRun(RecitationStop.User)
        playback.update { it.copy(scope = from, loading = false) }
        if (sound.free(Sound.Recitation)) scope.launch { engine.stop() }
    }

    /** The same play, begun at [key]. */
    private fun PlayScope.from(key: AyahKey): PlayScope = when (this) {
        is PlayScope.Ayah -> PlayScope.Ayah(key)
        is PlayScope.FromHere -> PlayScope.FromHere(key)
        is PlayScope.Range -> PlayScope.Range(key, end)
    }

    /**
     * «مؤقت النوم» was changed: for a recitation under way the new time counts from now, and «off» ends the count.
     * One that starts later asks for it then.
     */
    fun sleepTimerChanged() {
        if (run != null) scope.launch { armSleep() }
    }

    /** A recitation the person asks for takes the place of the one under way. */
    private fun begin(play: PlayScope) {
        endRun(RecitationStop.User)
        start(play)
    }

    private fun start(play: PlayScope) {
        job?.cancel()
        // One sound: whatever else plays is stopped, and says so, before this says it is loading.
        if (sound.take(Sound.Recitation)) silence = true
        if (run == null) {
            run = Run(clock.now())
            usage.started(selection = play is PlayScope.Range)
            scope.launch { armSleep() }
        }
        // The wish to play holds from the tap; that no sound comes yet is said until the engine has it.
        playback.update {
            it.copy(
                scope = play,
                current = play.start,
                playing = true,
                loading = true,
                failure = null,
                ended = null,
                held = null,
            )
        }
        job = scope.launch {
            if (silence) {
                // Before anything is fetched: the other sound is not heard a moment longer.
                silence = false
                given = false
                engine.stop()
            }
            recite(play)
            if (playback.value.ended != null || playback.value.failed && given) watch()
        }
    }

    /**
     * Recites [play] until it is over: it ended by itself, or its sound failed and waiting did not mend it. A
     * connection that is back is gone on with from the start of the ayah where the sound stopped.
     */
    private suspend fun recite(play: PlayScope) {
        var hold: Hold? = null
        val tried = mutableSetOf<Pair<Int, Boolean>>()
        while (true) {
            failing = null
            reciteFrom(playback.value.current ?: play.start, play)
            val why = failing ?: return
            heard(sounding = false)
            // Sound was heard since the last wait: this is a failure of its own, with a wait of its own.
            val waited = hold?.takeUnless { run?.soundedSince == true } ?: Hold(until = clock.now() + HOLD)
            hold = waited
            run?.soundedSince = false
            // Once for a surah: what fails again is said, and never tried without end.
            val surah = (playback.value.current ?: play.start).surah
            if (elsewhere(surah, why, tried)) continue
            if (!waited.endsWell(why)) return fail(why)
            playback.update { it.copy(held = null) }
        }
    }

    /** One go at [play], from the start of [from] to its end or to a failure ([failing]). */
    private suspend fun reciteFrom(from: AyahKey, play: PlayScope) {
        val surah = load(from.surah) ?: return
        // The surah's record does not hold the ayah asked for: nothing says why.
        val timing = surah.timing(from) ?: return gaveUp(SoundFailure.Unknown)
        takeLimit(play, from, surah)
        limitChanged = false
        engine.setSpeed(playback.value.speed)
        seek(timing.fromMs)
        // Paused while it was being fetched: it stays ready, and waits for the person.
        if (playback.value.playing) engine.play()
        follow(play, surah)
    }

    /**
     * Whether [surah], which failed for [why], can be had from another place now, which needs a connection. A file
     * kept on the phone that did not play is said to the [source], and the sound goes on from the network; one that
     * did not come over the network is asked of the other place that holds it. [tried] is what was, in this go.
     */
    private suspend fun elsewhere(surah: Int, why: SoundFailure, tried: MutableSet<Pair<Int, Boolean>>): Boolean {
        val kept = why == SoundFailure.File
        if (!kept && !connected() || !tried.add(surah to kept)) return false
        if (kept) source.damaged(surah)
        val there = if (kept) connected() else source.elsewhere(surah)
        if (there) playback.update { it.copy(loading = true) }
        return there
    }

    /** Whether the sound is still wanted and the phone has a connection to ask for it with. */
    private suspend fun connected(): Boolean = connected?.first() == true && playback.value.playing

    private fun gaveUp(why: SoundFailure) {
        failing = why
    }

    /** The waiting for one failure of the connection: [until] when, and how often it was tried with one there. */
    private class Hold(val until: Instant, var tries: Int = 0)

    /**
     * Waits until the sound that failed for [why] is worth asking for again. False when it is not to be waited for,
     * or no longer.
     */
    private suspend fun Hold.endsWell(why: SoundFailure): Boolean {
        val connection = connected?.takeIf { why == SoundFailure.NoConnection || why == SoundFailure.ConnectionLost }
        if (connection == null || !playback.value.playing) return false
        val again = if (connection.first()) shortly() else returned(connection, why)
        // By the clock, and not by the wait: a phone that slept through it does not begin to recite an hour later.
        return again && clock.now() < until && !asleep()
    }

    /** The phone has a connection and the sound's place was not reached: quietly, a few times. */
    private suspend fun Hold.shortly(): Boolean {
        if (tries == QUIET_TRIES) return false
        playback.update { it.copy(loading = true) }
        delay(TryAgain.FIRST_WAIT * (1 shl tries++))
        return true
    }

    /** There is no connection: that is said, and it is waited for. */
    private suspend fun Hold.returned(connection: Flow<Boolean>, why: SoundFailure): Boolean {
        tries = 0
        playback.update { it.copy(held = why, loading = true) }
        val left = minOf(until, sleepAt ?: until) - clock.now()
        return withTimeoutOrNull(left) { connection.first { it } } == true
    }

    /**
     * After an end, or a failure, the engine is silent and may still hold its file. Play asked for from outside the app
     * (the lock screen, the notification, a headset) is then taken as the app's own play, so that it is followed, has
     * its limit and its timer, and is counted: sound is never left to run on with nobody following it.
     */
    private suspend fun watch() {
        // The engine's word that it is playing counts only once it has been seen silent after the stop.
        var silent = false
        while (scope.isActive) {
            delay(tickMs)
            val playing = engine.position().playing
            if (playing && silent) {
                engine.pause()
                return resume()
            }
            silent = silent || !playing
        }
    }

    /** Where [play] goes on after it ended ([resume]); as it was when it had not ended by itself. */
    private fun onwards(play: PlayScope, now: PlaybackState): PlayScope {
        val at = now.current ?: play.start
        // After the Mushaf's last ayah there is nothing to go on to: that ayah again.
        val next = after(at) ?: at
        return when (play) {
            is PlayScope.Ayah -> play
            is PlayScope.Range -> when {
                now.ended == RecitationEnd.SleepTimer -> PlayScope.Range(next, play.end)
                // What failed goes on from the ayah where the sound stopped, not from the selection's start.
                now.failed -> PlayScope.Range(at, play.end)
                else -> play
            }
            is PlayScope.FromHere -> PlayScope.FromHere(if (now.ended == null) at else next)
        }
    }

    /**
     * The ayah after [key]: the next in its surah, then the next surah's first. After the Mushaf's last it is its
     * first for a recitation that goes [round], and null for any other.
     */
    private fun after(key: AyahKey): AyahKey? {
        val surah = loaded?.takeIf { it.surah == key.surah } ?: return null
        return surah.ayahs.getOrNull(surah.indexOf(key) + 1)?.key
            ?: surahAfter(surah.surah)?.let { AyahKey(it, 1) }
    }

    private fun surahAfter(surah: Int): Int? = when {
        surah < LAST_SURAH -> surah + 1
        round -> 1
        else -> null
    }

    private fun SurahRecitation.indexOf(key: AyahKey) = ayahs.indexOfFirst { it.key == key }

    /**
     * The last ayah a recitation that runs on from [from] recites. What cannot be told, or would lie behind, ends
     * with the surah: it never runs on unasked.
     */
    private suspend fun limitAt(from: AyahKey, surah: SurahRecitation): AyahKey =
        choices.lastAyah(from)?.takeUnless { it < from } ?: surah.ayahs.last().key

    /** Where [play] stops, asked at [from]: one that runs on has the person's limit, or none when it goes [round]. */
    private suspend fun takeLimit(play: PlayScope, from: AyahKey, surah: SurahRecitation) {
        val last = if (play is PlayScope.FromHere) limitAt(from, surah) else null
        round = last != null && choices.goesRound()
        limit = last.takeUnless { round }
    }

    /**
     * Loads [number]'s recitation into the engine (once per surah), or says why it could not ([failing]). A file the
     * engine gave up on is not taken as loaded: it is fetched anew.
     */
    private suspend fun load(number: Int): SurahRecitation? {
        loaded?.takeIf { it.surah == number && !another && !engine.position().failed }?.let { return it }
        another = false
        return when (val result = source.surah(number)) {
            is AppResult.Success -> opened(result.value)
            is AppResult.Failure -> {
                gaveUp(whyOf(result.error))
                null
            }
        }
    }

    /**
     * [surah] with its file in the engine; or null, having said why ([failing]), when the engine gave up on the file
     * while it opened. That is said at once, and the engine is neither sent to a place nor asked to play: an engine
     * asked to play after it gave up opens its file again from the file's start (Media3 behind its session does),
     * and that place would be taken for the recitation's. With no connection the page went to the surah's first
     * ayah so, and play pressed again began from there (found on an emulator, 31 December 2026).
     */
    private suspend fun opened(surah: SurahRecitation): SurahRecitation? {
        given = true
        engine.load(surah.audioUrl, title = names.title(surah.surah), surah.reciter)
        loaded = surah
        val at = engine.position()
        if (!at.failed) return surah
        broke(at)
        return null
    }

    /**
     * Seeks and waits until the engine reports being there, so a position read before the seek lands (the old place)
     * is never taken for the new one: it would light the wrong ayah or end the play at once.
     */
    private suspend fun seek(toMs: Long) {
        engine.seekTo(toMs)
        var waited = 0L
        while (waited < SETTLE_MAX_MS) {
            val at = engine.position().ms
            if (at in toMs - SETTLE_SLACK_MS..toMs + SETTLE_AHEAD_MS) return
            delay(tickMs)
            waited += tickMs
        }
    }

    private fun fail(why: SoundFailure) {
        endRun(RecitationStop.Error)
        playback.update { it.copy(loading = false, playing = false, failure = why, held = null) }
    }

    /**
     * Why the source could not give a surah. No connection is told from a service that answered; a surah that is not
     * there from both; the rest is not known. An answer that did not pass its check is among the rest: the file's
     * sentence tells the person to delete what is kept on the phone, and here nothing says that anything is.
     */
    private fun whyOf(error: AppError): SoundFailure = when (error) {
        AppError.Offline -> SoundFailure.NoConnection
        is AppError.Remote -> SoundFailure.Service(error.code)
        is AppError.NotFound -> SoundFailure.Gone
        is AppError.Validation, AppError.PermissionDenied, AppError.NoRoom, is AppError.Unexpected ->
            SoundFailure.Unknown
    }

    /**
     * The net under the player's scope took what nothing caught (docs/specs/errors.md, version 1). The player has no
     * screen of its own, so its state says it: the recitation is over, once, as failed, and its file is no longer
     * taken as loaded. The engine is emptied while it is this sound's, so that nothing sounds with nobody following
     * it; if emptying it is what throws, the net takes that too and there is nothing more to say. With no recitation
     * under way there is nothing to say.
     */
    fun unexpected() {
        if (run == null && !playback.value.playing && !playback.value.loading) return
        job?.cancel()
        loaded = null
        fail(SoundFailure.Unknown)
        if (sound.free(Sound.Recitation)) scope.launch { engine.stop() }
    }

    /**
     * The engine gave up on the file, and why is said ([failing]), as for one whose surah could not be had. The
     * engine's wish to play ends with it, so nothing sounds that this player did not ask for, and its file is no
     * longer taken as loaded: the next play fetches it anew.
     */
    private suspend fun broke(at: EnginePosition) {
        val onPhone = loaded?.onPhone == true
        val sounded = run?.sounded == true
        loaded = null
        engine.pause()
        gaveUp(
            when (val why = at.why ?: SoundFailure.Unknown) {
                // A connection that fails before any of the recitation was heard was not there; after, it was lost.
                SoundFailure.ConnectionLost -> if (sounded) why else SoundFailure.NoConnection
                // Only of a file kept on the phone can the person be told what mends it.
                SoundFailure.File -> if (onPhone) why else SoundFailure.Unknown
                else -> why
            },
        )
    }

    /** Follows the engine: the ayah being recited, the end of the scope, repeats, and the next surah. */
    private suspend fun follow(play: PlayScope, first: SurahRecitation) {
        var surah = first
        var wait = tickMs
        while (scope.isActive) {
            delay(wait)
            wait = tickMs
            val at = engine.position()
            if (at.failed) return broke(at)
            // Only what the engine says is heard: not the wish to play, which outlasts a call's silence.
            heard(sounding = at.sounding)
            if (limitChanged) relimit(play, surah)
            if (!at.playing && !at.ended) {
                playback.update { it.copy(playing = false, loading = false) }
                continue
            }
            when (val step = step(play, surah, at)) {
                is Step.Again -> seek(step.fromMs)
                is Step.Done -> return finish(step.why, play)
                Step.SurahEnded -> surah = nextSurah(surah, play) ?: return
                is Step.Reciting -> wait = reciting(play, step.key, surah, at)
            }
        }
    }

    /** [key] is being recited. Answers how long until the next look. */
    private suspend fun reciting(play: PlayScope, key: AyahKey, surah: SurahRecitation, at: EnginePosition): Long {
        playback.update { it.copy(current = key, playing = true, loading = at.waiting) }
        // A place past the limit was not reached by reciting (the lock screen's bar can move there): it takes the
        // limit of where it is, as a skip does.
        if (limit?.let { it < key } == true) takeLimit(play, key, surah)
        return if (at.waiting) tickMs else untilItEnds(key, surah, at)
    }

    /** The new «استمع حتى», from the ayah being recited. */
    private suspend fun relimit(play: PlayScope, surah: SurahRecitation) {
        limitChanged = false
        val at = playback.value.current?.takeIf { it.surah == surah.surah } ?: return
        takeLimit(play, at, surah)
    }

    /**
     * How long until the next look: a tick, or less when the ayah being recited ends sooner, so that what follows an
     * ayah's end (a stop, a repeat) is decided at its last word and not a tick into the next ayah.
     */
    private fun untilItEnds(key: AyahKey, surah: SurahRecitation, at: EnginePosition): Long {
        val end = surah.timing(key)?.toMs ?: return tickMs
        val left = ((end - at.ms) / playback.value.speed).toLong()
        return if (left < tickMs) left.coerceAtLeast(SOONEST_LOOK_MS) else tickMs
    }

    /** What follows from where the engine is. */
    private sealed interface Step {
        /** The ayah ended and is repeated: back to its start. */
        data class Again(val fromMs: Long) : Step

        /** The recitation ends here, after an ayah's last word. */
        data class Done(val why: RecitationEnd) : Step

        /** The surah ended: again, the next surah, or the end of the Mushaf. */
        data object SurahEnded : Step

        data class Reciting(val key: AyahKey) : Step
    }

    private fun step(play: PlayScope, surah: SurahRecitation, at: EnginePosition): Step {
        val reciting = surah.ayahAt(at.ms)
        val previous = playback.value.current?.let(surah::timing) ?: reciting
        val ayahDone = at.ended || at.ms >= previous.toMs
        val surahDone = at.ended || at.ms >= surah.ayahs.last().toMs
        val repeated = playback.value.repeat == RecitationRepeat.Ayah
        // Only ever at an ayah's end. A repeated ayah has no end of its own, so only the timer ends it.
        val end = when {
            !ayahDone -> null
            !repeated && finishes(play, previous.key, surahDone) -> RecitationEnd.Finished
            asleep() -> RecitationEnd.SleepTimer
            else -> null
        }
        return when {
            end != null -> Step.Done(end)
            ayahDone && repeated -> Step.Again(previous.fromMs)
            surahDone -> Step.SurahEnded
            else -> Step.Reciting(reciting.key)
        }
    }

    /**
     * Whether [play] has recited its last ayah once [ended] is over. A repeated surah starts over at its own end,
     * also when «استمع حتى» is that end: the repeat was asked for on the player, for this recitation.
     */
    private fun finishes(play: PlayScope, ended: AyahKey, surahDone: Boolean): Boolean = when (play) {
        is PlayScope.Ayah -> true
        is PlayScope.Range -> ended == play.end
        is PlayScope.FromHere -> ended == limit && !(surahDone && playback.value.repeat == RecitationRepeat.Surah)
    }

    /** The recitation stops by itself, after an ayah's last word. */
    private suspend fun finish(why: RecitationEnd, play: PlayScope) {
        engine.pause()
        val last = playback.value.current
        endRun(if (why == RecitationEnd.Finished) RecitationStop.Finished else RecitationStop.SleepTimer)
        // One ayah or a selection that finished waits at its start, to be heard again; the others where they stopped.
        val again = why == RecitationEnd.Finished && play !is PlayScope.FromHere
        playback.update {
            it.copy(playing = false, loading = false, ended = why, current = if (again) play.start else it.current)
        }
        if (why == RecitationEnd.Finished && play is PlayScope.FromHere && last != null) choices.reached(last)
    }

    /** At a surah's end: the same surah again (repeat surah), the next one, and after the last the first or nothing. */
    private suspend fun nextSurah(ended: SurahRecitation, play: PlayScope): SurahRecitation? {
        val again = playback.value.repeat == RecitationRepeat.Surah
        val end = if (play is PlayScope.Range) play.end else limit
        val after = surahAfter(ended.surah)
        val over = after == null || end?.let { it.surah <= ended.surah } == true
        if (!again && over) {
            finish(RecitationEnd.Finished, play)
            return null
        }
        // The next surah is another file: until it sounds, the player says it is being fetched.
        heard(sounding = false)
        if (!again) playback.update { it.copy(loading = true) }
        val next = if (again) ended else load(after ?: ended.surah) ?: return null
        val first = next.ayahs.first()
        seek(first.fromMs)
        engine.play()
        playback.update { it.copy(current = first.key, playing = true) }
        return next
    }

    // «مؤقت النوم»

    /**
     * Starts the count for the recitation under way from what the person chose, or ends it when that is «off». The
     * time is a moment on the clock, not a number of looks: it holds while the app is in the background, and while
     * the recitation is paused.
     */
    private suspend fun armSleep() {
        val mine = run ?: return
        val minutes = choices.sleepTimer().minutes
        // Stopped, or another recitation, while the choice was being read.
        if (run !== mine) return
        disarmSleep()
        if (minutes == 0) return
        sleepAt = clock.now() + minutes.minutes
        countdown = scope.launch { countDown() }
    }

    private fun disarmSleep() {
        countdown?.cancel()
        countdown = null
        sleepAt = null
        sleepIn.value = null
    }

    private fun asleep(): Boolean = sleepAt?.let { clock.now() >= it } == true

    /** Says the time left, second by second. The stop itself is decided where the ayah's end is seen ([step]). */
    private suspend fun countDown() {
        while (true) {
            val left = (sleepAt ?: return) - clock.now()
            if (left > Duration.ZERO) {
                val seconds = (left.inWholeMilliseconds + MS_PER_SECOND - 1) / MS_PER_SECOND
                sleepIn.value = seconds.seconds
                delay(left - (seconds - 1).seconds)
            } else if (playback.value.playing) {
                // The ayah being recited is heard to its end.
                sleepIn.value = Duration.ZERO
                delay(tickMs)
            } else {
                // It ran out over a paused recitation, which is silent already: the count is over.
                sleepAt = null
                sleepIn.value = null
                return
            }
        }
    }

    // The recitation under way, for the counts

    /**
     * [listened] is the time the recitation sounded, by the clock: not while paused, nor while it was fetched, nor
     * while the phone had silenced it.
     */
    private class Run(var looked: Instant) {
        var listened: Duration = Duration.ZERO
        var sounding = false

        /** Whether any of it was heard, whatever the clock made of how long. */
        var sounded = false

        /** The same, since the last time it was held for a connection. */
        var soundedSince = false
    }

    private fun heard(sounding: Boolean) {
        val run = run ?: return
        val now = clock.now()
        if (run.sounding) run.listened += now - run.looked
        run.looked = now
        run.sounding = sounding
        if (sounding) {
            run.sounded = true
            run.soundedSince = true
        }
    }

    /** The recitation under way is over: the timer goes with it, and the counts are told once. */
    private fun endRun(why: RecitationStop) {
        val ended = run ?: return
        heard(sounding = false)
        run = null
        disarmSleep()
        usage.stopped(why, ended.listened)
    }

    private companion object {
        const val TICK_MS = 100L
        const val LAST_SURAH = 114
        const val MS_PER_SECOND = 1_000L

        /** The least time between two looks at the engine when an ayah is about to end. */
        const val SOONEST_LOOK_MS = 10L

        /** How long to wait for a seek to land, and how far from the target counts as landed. */
        const val SETTLE_MAX_MS = 3_000L
        const val SETTLE_SLACK_MS = 300L
        const val SETTLE_AHEAD_MS = 1_500L

        /** How often a sound that fails is asked for again while the phone says that it is connected. */
        const val QUIET_TRIES = TryAgain.TRIES - 1

        /** How long a recitation waits for its connection before it is over: longer, and its sound would surprise. */
        val HOLD = 5.minutes
    }
}
