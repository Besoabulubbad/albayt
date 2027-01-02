package app.albayt.core.audio.radio

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.title
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.SystemAppClock
import app.albayt.core.model.AyahKey
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.Sound
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * A station as this phone plays it (design v10 R1; brief §6.2: "every station recites the Quran from start to end,
 * and everyone hears the same moment. No seeking"). It stands beside the recitation's player, over the same source
 * of sound and the same engine. Where the station is, at any moment, is [RadioSchedule]'s arithmetic over the
 * station's table and the start of its loop ([RadioStations]) and the moment on [clock]; this class brings the
 * engine there and keeps it there.
 *
 * **Joining.** The station is asked for, then the surah on air, then its file is opened; only then is the place asked
 * for again, so a file that opens late is joined where the air is by then, not where it was at the tap. If the air
 * has gone on to another surah meanwhile, that one is opened. A seek that itself takes time is aimed that far ahead,
 * and the sound starts when the air arrives there.
 *
 * **A surah's end, and the loop's.** The schedule decides when a surah is over, not the file: the phone looks at the
 * moment of the change, and goes on into the next surah, which after the last is the first.
 * - A phone whose sound is **behind** the air has some of the surah left at the change. It is heard to the end of
 *   the surah's time in the file, so a last ayah is not cut, as long as that end comes within [OFF_AIR_MAX_MS] of the
 *   change; past that the schedule wins and the rest is cut.
 * - A phone whose sound is **ahead** reaches that end before the change. It falls silent there, opens the next
 *   surah's file in the silence, and starts it at the change.
 * - Either way the next surah is joined where the air is by the time its file is open. The engine holds one file at
 *   a time, so the next cannot be opened while the present one sounds: what was on air while it opened is not heard
 *   on this phone. Whether that is part of an ayah depends on the table: where a surah's time on air begins with
 *   what its file holds before the first ayah, and that is longer than the opening takes, no ayah is touched; where
 *   it begins with the first ayah, the ayah's first moment is lost. The source's answer for the next surah is asked
 *   for ahead of the change ([AHEAD_MS]), so only the file's own opening is left to wait for.
 *
 * **Staying on the air.** A sound that stopped to fetch more comes back behind the air by as long as it stopped. A
 * phone found more than [OFF_AIR_MAX_MS] from the air, behind or ahead, joins the present again: what was on air
 * meanwhile is not heard, as on any radio. It is tried once; if the phone is still off the air after it (a
 * connection too slow to hold the present), it is left where it is until the surah's end, where it joins anyway.
 * Within that distance nothing is corrected: a jump is heard, a second is not.
 *
 * **No pause.** [stop] ends the sound and empties the engine; [start] always joins the present. A pause that comes
 * from outside the app (the notification, a headset, another app's sound) is taken as a stop, and nothing brings
 * the radio back by itself (the stage's map, open point 12).
 *
 * **What it says** ([state]): that it is loading, from the tap to the first sound and again whenever no sound comes;
 * the surah on air and the one after it while it plays; that it failed; that there is no connection. It never says
 * an ayah in its state. [verseOnAir] works one out when it is asked, for the one control that opens the Mushaf
 * there, and [ayahOnAir] says the ayah that is heard, for the Mushaf page alone, which lights it.
 *
 * It plays at the reciter's own speed whatever the recitation was last set to.
 *
 * **A sound that fails.** A file the engine gives up on in its middle ([EnginePosition.failed]) is opened anew by
 * itself, once, and the present joined: the listening goes on and nothing is said but that it loads (the owner,
 * 25 December 2026: "whenever possible to solve we should solve it"). The radio fails when that does not bring
 * sound back, when the engine cannot open a file, and when the station or a surah cannot be had from the source.
 * Then the listening is over, once, and [state] says that it failed, or that there is no connection when that is
 * what the source said. Nothing more is tried until the person asks.
 *
 * **A listening, for the timer and the counts,** begins when the radio is asked for while it is not under way, and
 * is over when the person stops it, another sound begins, its timer runs out or it fails. [start] says whether one
 * began, and [usage] is told of its end, why, and for how long it sounded: the time the engine said sound was heard
 * ([EnginePosition.sounding]), never the time the wish was to hear it. That time and the timer are counted on
 * [steady], a clock that does not jump: [clock] may be corrected by a server's answer in the middle of a listening.
 *
 * **«مؤقت النوم»** is the radio's own ([choices]), apart from the recitation's. Its time counts from the start of a
 * listening, or from the moment it is chosen while one is under way. When it has run out the ayah on air is heard
 * to its end, by the timings the surah's file came with, and the radio stops there; with no sound at that moment it
 * stops at once.
 *
 * **More than one station** (ADR 0077). A station's surahs come from its own source, in [others] by its code, or from
 * [source]. Another station chosen while one is heard is joined where it is now, and the sound of the first ends at
 * once; it is the same listening. Where a source has another place for a surah that does not open
 * ([RecitationSource.elsewhere]), that place is asked before the radio fails. [connected] is the phone's own word of
 * whether it has a connection. It is asked when a file did not open, to say why, and before a start that nobody
 * pressed; a press always tries.
 *
 * **One sound.** The player takes [sound] when a station is asked for, which stops a recitation if one plays; and
 * when a recitation is asked for, the radio is stopped: [state] is off. Given no [OneSound], it plays alone.
 */
@Suppress(
    // The station and the sound's three parts, the tick, names, two clocks, one sound, the domain, and whether
    // the clock is known to be right.
    "LongParameterList",
    "TooManyFunctions", // one player: joining, following, its timer and its counts are one state
)
class RadioPlayer(
    private val stations: RadioStations,
    private val source: RecitationSource,
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val tickMs: Long = TICK_MS,
    private val names: SurahNames = SurahNames { null },
    private val clock: AppClock = SystemAppClock(),
    private val sound: OneSound = OneSound(),
    private val usage: RadioUsage = RadioUsage.None,
    private val choices: RadioChoices = RadioChoices.Default,
    private val steady: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val others: Map<String, RecitationSource> = emptyMap(),
    private val connected: Flow<Boolean>? = null,
) {
    private val radio = MutableStateFlow<RadioState>(RadioState.Off)

    val state: StateFlow<RadioState> = radio.asStateFlow()

    /** The ayah the last look found this phone's sound in, while that sound was on the air. */
    private val heardAyah = MutableStateFlow<AyahKey?>(null)

    /**
     * The ayah on air while the station is heard, for the Mushaf page, which lights it and turns with it
     * (docs/specs/screens/reader.md, "The radio on the Mushaf page"). It is the ayah this phone's sound is in, by the
     * timings the surah's file came with, and it is said while sound is heard ([RadioState.Playing]): not while it
     * loads, and never once the radio is off or failed.
     *
     * It is what THIS phone sounds, which is what the person follows with their eyes. It does not wait for the clock
     * to be corrected, nor for the phone to be on the air to the second: a phone that plays a few seconds from the
     * air, or on a clock no server has answered since the app started, still knows exactly which ayah it is
     * sounding. (Until 0.14.1 it waited for both, and on the owner's phone nothing was ever lit: found on
     * 26 December 2026.) Otherwise it is null and nothing is lit: an ayah is never guessed. It is never sent, and
     * the radio's own screens never show it.
     */
    val ayahOnAir: Flow<AyahKey?> =
        combine(radio, heardAyah) { state, ayah -> ayah.takeIf { state is RadioState.Playing } }.distinctUntilChanged()

    private val sleepIn = MutableStateFlow<Duration?>(null)

    /**
     * The time left on «مؤقت النوم», in whole seconds, or null while no timer runs. At zero the radio stops with
     * the ayah on air.
     */
    val sleepLeft: StateFlow<Duration?> = sleepIn.asStateFlow()

    private var job: Job? = null

    /** The listening under way: what the timer and the counts belong to. */
    private var run: Run? = null

    private var sleepAt: ComparableTimeMark? = null
    private var countdown: Job? = null

    /** The surah whose file the engine holds, as the source gave it. */
    private var heldFile: SurahRecitation? = null

    /** The surah whose file the engine holds. */
    private var held: Int? = null

    /** The next surah's answer from the source, asked for before it is needed. */
    private var ahead: Ahead? = null

    /** The station the held file is of: the same surah of another one is another file. */
    private var heldOf: String? = null

    /** The station last asked for: what is said of one that was not named, until the choice is read. */
    private var last = FIRST_STATION

    /** Another sound gave way to this one: the engine still holds its file, and is emptied before anything else. */
    private var silence = false

    /** A file the engine gave up on was opened anew, and no sound has been heard since: it is not tried twice. */
    private var triedAgain = false

    init {
        // Another sound begins: the radio is off. The engine is the other sound's by then, and is not touched.
        sound.seat(Sound.Radio) {
            cancel()
            endRun(RadioStop.OtherSound)
            held = null
            radio.value = RadioState.Off
        }
    }

    /**
     * Joins [station] where it is now. Asked for while it plays, it joins the present again, and that is the same
     * listening. Answers whether a listening began with this ask.
     */
    fun start(station: String): Boolean = begin(station, asked = true)

    /** The same, for the station the person chose ([RadioChoices.station]). */
    fun startChosen(): Boolean = begin(station = null, asked = true)

    /**
     * Joins [station] with no press asking for it (design v10 R3, «شغّلها عند فتح ذِكر»), when it can be had: the
     * radio is not under way, no other sound has the engine (one sound: a start nobody pressed stops nothing), and
     * the source answers for the surah on air, from the phone or over a connection. Otherwise nothing starts and
     * nothing is said. A listening begun this way that fails before any of it is heard ends off, with no word of a
     * failure: nobody asked for it. Once it has been heard it is a listening like any other. Answers whether a
     * listening began.
     */
    suspend fun startUnasked(station: String): Boolean {
        if (!silent()) return false
        val known = (stations.station(station) as? AppResult.Success)?.value
        val sound = known?.let { soundOf(it.id).surah(it.now().surah) as? AppResult.Success }?.value
        val within = sound != null && reachable(sound)
        // Asked again: a press, or another sound, may have come while the source answered.
        return within && silent() && begin(station, asked = false)
    }

    /** Nothing is under way that a start nobody pressed would end or join: not the radio, and no other sound. */
    private fun silent(): Boolean = !radio.value.active && sound.free(Sound.Radio)

    private fun begin(station: String?, asked: Boolean): Boolean {
        cancel()
        // One sound: whatever else plays is stopped, and says so, before this says it is loading.
        if (sound.take(Sound.Radio)) silence = true
        val began = run == null
        triedAgain = false
        if (began) {
            run = Run(steady.markNow(), asked)
            scope.launch { armSleep() }
        } else if (asked) {
            run?.asked = true
        }
        radio.value = RadioState.Loading(station ?: last)
        job = scope.launch { play(station ?: choices.station()) }
        return began
    }

    /** The sound ends and the engine is emptied. Nothing is kept of where it was: a radio has no place of its own. */
    fun stop() {
        if (radio.value == RadioState.Off) return
        cancel()
        endRun(RadioStop.User)
        held = null
        scope.launch { engine.stop() }
        radio.value = RadioState.Off
        sound.leave(Sound.Radio)
    }

    /**
     * The net under the radio's scope took what nothing caught (docs/specs/errors.md, version 1). The radio has no
     * screen of its own, so its state says it: the listening is over, once, as failed, and not for lack of a
     * connection, which nothing here knows. The engine is emptied, so that nothing sounds with nobody following it;
     * if emptying it is what throws, the net takes that too and there is nothing more to say. With no listening
     * under way there is nothing to say.
     */
    fun unexpected() {
        val station = when (val now = radio.value) {
            is RadioState.Loading -> now.station
            is RadioState.Playing -> now.station
            RadioState.Off, is RadioState.Failed, is RadioState.NoConnection -> return
        }
        cancel()
        endRun(RadioStop.Error)
        held = null
        radio.value = RadioState.Failed(station)
        scope.launch { engine.stop() }
    }

    /**
     * «مؤقت النوم» was changed: for a listening under way the new time counts from now, and «off» ends the count.
     * One that starts later asks for it then.
     */
    fun sleepTimerChanged() {
        if (run != null) scope.launch { armSleep() }
    }

    /**
     * The ayah on air on [station] at this moment, for «افتح السورة التي تُتلى» alone: the place the schedule gives,
     * read against the timings the surah's file comes with, the same ones the reader's recitation follows. What is
     * recited before a surah's first ayah counts as its first ayah. When those timings are not on the phone and
     * cannot be fetched, it is the first ayah of the surah on air; null only when the station itself is not known.
     *
     * It is the air's ayah, not this phone's sound's, which may be a moment off it; and it is worked out whether or
     * not the radio plays. It is never shown as a number on the radio's own screens, and never sent.
     */
    suspend fun verseOnAir(station: String): AyahKey? {
        val known = (stations.station(station) as? AppResult.Success)?.value ?: return null
        val place = known.now()
        val inFile = known.table[place.surah - 1].startMs + place.intoMs
        val timings = (soundOf(station).surah(place.surah) as? AppResult.Success)?.value
        return timings?.ayahAt(inFile)?.key ?: AyahKey(place.surah, 1)
    }

    /**
     * What [station] is on, now and at each change, whether or not anyone listens; null when it is no station of this
     * version. It goes on for as long as it is collected.
     */
    fun onAir(station: String): Flow<RadioOnAir?> = flow {
        val known = (stations.station(station) as? AppResult.Success)?.value ?: return@flow emit(null)
        while (true) {
            val place = known.now()
            emit(place.onAir())
            delay(place.untilChangeMs)
        }
    }

    private fun soundOf(station: String): RecitationSource = others[station] ?: source

    /** Whether [surah]'s file is on the phone, or the phone has a connection as far as it knows. */
    private suspend fun reachable(surah: SurahRecitation): Boolean = surah.onPhone || connected?.first() != false

    private fun cancel() {
        job?.cancel()
        job = null
        ahead?.answer?.cancel()
        ahead = null
    }

    private suspend fun play(id: String) {
        last = id
        // Which station was chosen is known only now, when it was not named.
        if (radio.value is RadioState.Loading) radio.value = RadioState.Loading(id)
        if (held != null && heldOf != id) {
            // Another station: the first is not heard while this one is fetched.
            held = null
            engine.stop()
        }
        if (silence) {
            // Before anything is fetched: the other sound is not heard a moment longer.
            silence = false
            held = null
            engine.stop()
        }
        val station = when (val got = stations.station(id)) {
            is AppResult.Success -> got.value
            is AppResult.Failure -> return fail(id, got.error)
        }
        var sounding = tune(station, station.now().surah) ?: return
        while (true) sounding = follow(station, sounding) ?: return
    }

    private fun nowMs(): Long = clock.now().toEpochMilliseconds()

    private fun RadioStation.now(): RadioPlace = schedule.at(loopBeganMs, nowMs())

    /**
     * The surah this phone sounds: where its time on air lies in its file ([startMs] to [endMs]), and the moments
     * that time begins and is over on the clock ([beganMs], [untilMs]). [markMs] is where the engine was at the last
     * look.
     */
    private class Sounding(row: StationSurah, val beganMs: Long) {
        val startMs = row.startMs
        val endMs = row.startMs + row.lengthMs
        val untilMs = beganMs + row.lengthMs
        var markMs = startMs

        /** Once the sleep timer has run out: where in the file the ayah then on air ends. */
        var sleepEndMs: Long? = null

        /** Where the air is in the file at [momentMs]. */
        fun at(momentMs: Long): Long = startMs + (momentMs - beganMs)
    }

    /**
     * Brings the engine to the air and starts it: opens [first], or whichever surah the air has reached by the time
     * a file is open. With [after], [first] was opened early, in the silence a sound left that ended ahead of the
     * air: it waits at its start and begins at that moment. Null when the sound cannot be had; [state] then says why.
     */
    private suspend fun tune(station: RadioStation, first: Int, after: Long? = null): Sounding? {
        var want = first
        while (true) {
            loading(station)
            if (!open(station, want)) return null
            val row = station.table[want - 1]
            // Asked again now that the file is open: the air did not wait for it.
            val place = station.now()
            loading(station, place)
            engine.setSpeed(ON_AIR_SPEED)
            when {
                place.changeAtMs == after && place.nextSurah == want -> {
                    val next = Sounding(row, beganMs = place.changeAtMs)
                    next.markMs = seek(next.startMs)
                    delay(next.beganMs - nowMs())
                    engine.play()
                    return next
                }
                place.surah == want -> {
                    val joined = Sounding(row, beganMs = place.momentMs - place.intoMs)
                    joined.markMs = join(joined)
                    return joined
                }
                else -> want = place.surah
            }
        }
    }

    /**
     * Has the engine hold [surah]'s file. False when it cannot be fetched, or the engine could not open it, from
     * either of its places when it has two: the radio is then over, and [state] says why.
     */
    private suspend fun open(station: RadioStation, surah: Int): Boolean {
        if (held == surah) return true
        val early = ahead?.takeIf { it.surah == surah }?.let {
            ahead = null
            it.answer.await()
        }
        val sound = soundOf(station.id)
        var error = opened(station, surah, early?.let { AppResult.Success(it) } ?: sound.surah(surah))
        if (error != null && sound.elsewhere(surah)) error = opened(station, surah, sound.surah(surah))
        if (error != null) fail(station.id, error)
        return error == null
    }

    /** What went wrong with the source's answer for [surah], or with its file; null once the engine holds it. */
    private suspend fun opened(station: RadioStation, surah: Int, got: AppResult<SurahRecitation>): AppError? =
        when (got) {
            is AppResult.Failure -> got.error
            is AppResult.Success ->
                load(station, surah, got.value)?.let { if (reachable(got.value)) it else AppError.Offline }
        }

    /**
     * Opens [recitation]'s file in the engine. Answers what went wrong when the engine gave up on the file at its
     * opening: such a file is not joined, and is never said to play.
     */
    private suspend fun load(station: RadioStation, surah: Int, recitation: SurahRecitation): AppError? {
        held = null
        engine.load(recitation.audioUrl, title = names.title(surah), recitation.reciter)
        if (engine.position().failed) return GaveUp
        held = surah
        heldOf = station.id
        heldFile = recitation
        return null
    }

    /** Brings the silent engine to where the air is in [file] and starts it there. Answers where it landed. */
    private suspend fun join(file: Sounding): Long {
        val asked = nowMs()
        var landed = seek(file.at(asked))
        val took = nowMs() - asked
        if (took >= tickMs) {
            // The seek itself took time and the air went on: aim that far ahead, and start when the air arrives.
            landed = seek(file.at(nowMs()) + took)
            delay((landed - file.at(nowMs())).coerceIn(0, took + SETTLE_AHEAD_MS))
        }
        engine.play()
        return landed
    }

    /**
     * Seeks and waits until the engine reports being there, so a place read before the seek lands is never taken for
     * the new one. Answers where the engine is.
     */
    private suspend fun seek(toMs: Long): Long {
        engine.seekTo(toMs)
        var waited = 0L
        var at = engine.position().ms
        while (at !in toMs - SETTLE_SLACK_MS..toMs + SETTLE_AHEAD_MS && waited < SETTLE_MAX_MS) {
            delay(tickMs)
            waited += tickMs
            at = engine.position().ms
        }
        return at
    }

    /**
     * Follows the engine and the schedule while [file] sounds. Answers the next surah once this one is left, or null
     * when the radio is over ([state] says how).
     */
    private suspend fun follow(station: RadioStation, file: Sounding): Sounding? {
        var wait = tickMs
        var mayRejoin = true
        while (true) {
            delay(wait)
            val at = engine.position()
            // Only what the engine says is heard is counted: not the wish to hear it.
            count(sounding = at.sounding)
            outside(at)?.let { why -> return if (solves(why)) again(station) else end(station, why) }
            val place = station.now()
            // The same surah, the same time round the loop: its end is the one moment that names it.
            val onIt = place.changeAtMs == file.untilMs
            val heard = !at.waiting && !at.ended && at.ms != file.markMs
            file.markMs = at.ms
            val leaves = leaves(file, at, place)
            // «مؤقت النوم» has run out: the ayah on air is heard to its end, and no further.
            val untilSleep = if (asleep()) sleepEnd(file, at) - at.ms else null
            if (untilSleep != null && sleeps(untilSleep, leaves, at)) return end(station, RadioStop.SleepTimer)
            if (leaves) {
                // What the file holds past the surah's time is not on air.
                count(sounding = false)
                engine.pause()
                return if (onIt) tune(station, place.nextSurah, after = file.untilMs) else tune(station, place.surah)
            }
            wait = if (onIt) {
                mayRejoin = look(station, file, Seen(at, place, heard), mayRejoin)
                min(tickMs, place.untilChangeMs)
            } else {
                // The schedule has changed and a little of the surah is left: it is heard out.
                min(tickMs, file.endMs - at.ms)
            }.coerceAtMost(untilSleep ?: tickMs).coerceAtLeast(SOONEST_LOOK_MS)
        }
    }

    /**
     * What ended the radio from outside this player, if anything did: the engine gave up on the file, or the sound
     * was paused from outside the app. A radio has no pause, so a pause is its end.
     */
    private fun outside(at: EnginePosition): RadioStop? = when {
        at.failed -> RadioStop.Error
        !at.playing && !at.ended -> RadioStop.User
        else -> null
    }

    /**
     * Whether an end that came from outside can be mended here: the engine gave up on the file, and since sound was
     * last heard the file has not been opened anew.
     */
    private fun solves(why: RadioStop): Boolean = why == RadioStop.Error && !triedAgain

    /**
     * The engine gave up on the file in its middle: the file is opened anew, from its other place when it has one,
     * and the present joined, once. If the
     * engine cannot open it again, or the source no longer has it, the radio fails there ([open]); if it gives up
     * again before any sound is heard, it fails at that look.
     */
    private suspend fun again(station: RadioStation): Sounding? {
        triedAgain = true
        count(sounding = false)
        held = null
        val surah = station.now().surah
        soundOf(station.id).elsewhere(surah)
        return tune(station, surah)
    }

    /** Whether the sound leaves [file] at this look: the surah's time is over, on the air and in the file. */
    private fun leaves(file: Sounding, at: EnginePosition, place: RadioPlace): Boolean {
        val over = at.ended || at.ms >= file.endMs
        val onIt = place.changeAtMs == file.untilMs
        return if (onIt) over && place.untilChangeMs <= OFF_AIR_MAX_MS else over || !hearsOut(file, at, place)
    }

    /**
     * Whether a timer that has run out stops the radio at this look: the ayah that was on air has [untilSleep] left
     * and that is nothing, or the surah is left here, or no sound is heard that could be heard out.
     */
    private fun sleeps(untilSleep: Long, leaves: Boolean, at: EnginePosition): Boolean =
        leaves || !at.sounding || untilSleep <= 0

    /** Where in [file] the ayah ends that was on air when the timer ran out; found once, at the first look after. */
    private fun sleepEnd(file: Sounding, at: EnginePosition): Long = file.sleepEndMs ?: run {
        val timings = heldFile?.takeIf { it.surah == held }
        // Past the last ayah, or with no timings: there is nothing to hear out.
        val end = timings?.ayahAt(at.ms)?.toMs?.takeIf { it > at.ms } ?: at.ms
        min(end, file.endMs).also { file.sleepEndMs = it }
    }

    /**
     * Whether a surah the schedule has just left may be heard to its end: the change is behind, and the sound left
     * will be over within [OFF_AIR_MAX_MS] of it.
     */
    private fun hearsOut(file: Sounding, at: EnginePosition, place: RadioPlace): Boolean {
        val sinceChange = place.momentMs - file.untilMs
        return sinceChange >= 0 && sinceChange + (file.endMs - at.ms) <= OFF_AIR_MAX_MS
    }

    /** One look at the engine and at the schedule: where each is, and whether sound is [heard]. */
    private class Seen(val at: EnginePosition, val place: RadioPlace, val heard: Boolean)

    /**
     * The air is in the surah this phone sounds. Says what is heard, asks for the next surah when its time is near,
     * and brings a phone that is off the air back to it. Answers whether it may be brought back again.
     */
    private suspend fun look(station: RadioStation, file: Sounding, seen: Seen, mayRejoin: Boolean): Boolean {
        askAhead(station, seen.place)
        if (!seen.heard) {
            loading(station, seen.place)
            return mayRejoin
        }
        val off = abs(file.at(seen.place.momentMs) - seen.at.ms) > OFF_AIR_MAX_MS
        if (off && mayRejoin) {
            loading(station, seen.place)
            file.markMs = seek(file.at(nowMs()))
            return false
        }
        // Sound is heard: a file lost after this is one more that may be opened anew.
        triedAgain = false
        // Said before the state, so that whoever reads the two together never has a new surah with an old ayah.
        heardAyah.value = ayahHeard(seen.at)
        radio.value = RadioState.Playing(station.id, seen.place.onAir())
        return !off
    }

    /**
     * The ayah the sound is in, by the timings the held file came with; what is recited before a surah's first
     * ayah counts as its first ayah. Null when the timings are not the held file's own.
     */
    private fun ayahHeard(at: EnginePosition): AyahKey? = heldFile?.takeIf { it.surah == held }?.ayahAt(at.ms)?.key

    /** Asks the source for the next surah a little before its time, so the change waits for the file alone. */
    private fun askAhead(station: RadioStation, place: RadioPlace) {
        val next = place.nextSurah
        if (place.untilChangeMs > AHEAD_MS || next == place.surah || ahead?.surah == next) return
        ahead?.answer?.cancel()
        ahead = Ahead(next, scope.async { (soundOf(station.id).surah(next) as? AppResult.Success)?.value })
    }

    private class Ahead(val surah: Int, val answer: Deferred<SurahRecitation?>)

    private fun RadioPlace.onAir() = RadioOnAir(surah, nextSurah)

    private fun loading(station: RadioStation, place: RadioPlace = station.now()) {
        radio.value = RadioState.Loading(station.id, place.onAir())
    }

    /** The station or its sound cannot be had: nothing plays, and [state] says whether a connection is what lacks. */
    private suspend fun fail(station: String, error: AppError) {
        // A listening nobody asked for, of which nothing was heard: it ends as if it had not begun ([startUnasked]).
        val unsaid = run?.let { !it.asked && !it.heard } == true
        endRun(RadioStop.Error)
        over()
        radio.value = when {
            unsaid -> RadioState.Off
            error == AppError.Offline -> RadioState.NoConnection(station)
            else -> RadioState.Failed(station)
        }
        if (unsaid) sound.leave(Sound.Radio)
    }

    /**
     * The radio ends by itself, for [why]. When its sound failed in the middle of a file it says that it failed, as
     * one whose surah could not be had: nobody can tell there why the engine gave up, so that is not said to be the
     * connection. Otherwise it is off, as when the person stops it: paused from outside the app, or its timer ran
     * out and the ayah that was on air has been heard to its end. Either way the engine is emptied, so nothing
     * sounds by itself later, and nothing is tried again from here.
     */
    private suspend fun end(station: RadioStation, why: RadioStop): Sounding? {
        if (why == RadioStop.Error) {
            fail(station.id, GaveUp)
        } else {
            endRun(why)
            over()
            radio.value = RadioState.Off
            sound.leave(Sound.Radio)
        }
        return null
    }

    private suspend fun over() {
        ahead?.answer?.cancel()
        ahead = null
        held = null
        engine.stop()
    }

    // «مؤقت النوم»

    /**
     * Starts the count for the listening under way from what the person chose, or ends it when that is «off». The
     * time is a moment on the steady clock, not a number of looks: it holds while the app is in the background.
     */
    private suspend fun armSleep() {
        val mine = run ?: return
        val minutes = choices.sleepTimer().minutes
        // Stopped, or another listening, while the choice was being read.
        if (run !== mine) return
        disarmSleep()
        if (minutes == 0) return
        sleepAt = steady.markNow() + minutes.minutes
        countdown = scope.launch { countDown() }
    }

    private fun disarmSleep() {
        countdown?.cancel()
        countdown = null
        sleepAt = null
        sleepIn.value = null
    }

    private fun asleep(): Boolean = sleepAt?.hasPassedNow() == true

    /** Says the time left, second by second. The stop itself is decided where the ayah's end is seen ([follow]). */
    private suspend fun countDown() {
        while (true) {
            val left = -(sleepAt ?: return).elapsedNow()
            if (left > Duration.ZERO) {
                val seconds = (left.inWholeMilliseconds + MS_PER_SECOND - 1) / MS_PER_SECOND
                sleepIn.value = seconds.seconds
                delay(left - (seconds - 1).seconds)
            } else {
                // The ayah on air is heard to its end.
                sleepIn.value = Duration.ZERO
                delay(tickMs)
            }
        }
    }

    // The listening under way, for the counts

    /**
     * [listened] is the time the radio sounded, on the steady clock: not while its sound was on its way. [asked]
     * when a press began it, or joined it since; [heard] once any of it has sounded.
     */
    private class Run(var looked: ComparableTimeMark, var asked: Boolean) {
        var listened: Duration = Duration.ZERO
        var sounding = false
        var heard = false
    }

    private fun count(sounding: Boolean) {
        val run = run ?: return
        val now = steady.markNow()
        if (run.sounding) run.listened += now - run.looked
        run.looked = now
        run.sounding = sounding
        if (sounding) run.heard = true
    }

    /** The listening under way is over: the timer goes with it, and the counts are told once. */
    private fun endRun(why: RadioStop) {
        val ended = run ?: return
        count(sounding = false)
        run = null
        disarmSleep()
        usage.stopped(why, ended.listened)
    }

    private companion object {
        const val TICK_MS = 100L
        const val MS_PER_SECOND = 1_000L

        /** The engine gave up on a file: a failure that is not known to be the connection. */
        val GaveUp: AppError = AppError.Unexpected()

        /** The least time between two looks at the engine when a surah is about to end. */
        const val SOONEST_LOOK_MS = 10L

        /**
         * How far this phone's sound may be from the air, behind or ahead, and be left alone. It is also how long
         * after a change a surah's last sound may still be heard out. A number of ours until the owner sets one
         * (the stage's map, open point 10); it has to be more than what a seek may land ahead ([SETTLE_AHEAD_MS]).
         */
        const val OFF_AIR_MAX_MS = 2_000L

        /** How long before a change the source is asked for the next surah. */
        const val AHEAD_MS = 30_000L

        /** A station is never sped up or slowed down. */
        const val ON_AIR_SPEED = 1f

        /** How long to wait for a seek to land, and how far from the target counts as landed (as the recitation's). */
        const val SETTLE_MAX_MS = 3_000L
        const val SETTLE_SLACK_MS = 300L
        const val SETTLE_AHEAD_MS = 1_500L
    }
}
