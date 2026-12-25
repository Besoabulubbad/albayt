package app.albayt.core.audio.radio

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.SurahNames
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.SystemAppClock
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.Sound
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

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
 * an ayah, and it does not know one: the timings a surah comes with are not read here.
 *
 * It plays at the reciter's own speed whatever the recitation was last set to.
 *
 * **One sound.** The player takes [sound] when a station is asked for, which stops a recitation if one plays; and
 * when a recitation is asked for, the radio is stopped: [state] is off. Given no [OneSound], it plays alone.
 */
@Suppress("LongParameterList") // the station and the sound's three parts, then the tick, names, the clock, one sound
class RadioPlayer(
    private val stations: RadioStations,
    private val source: RecitationSource,
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val tickMs: Long = TICK_MS,
    private val names: SurahNames = SurahNames { null },
    private val clock: AppClock = SystemAppClock(),
    private val sound: OneSound = OneSound(),
) {
    private val radio = MutableStateFlow<RadioState>(RadioState.Off)

    val state: StateFlow<RadioState> = radio.asStateFlow()

    private var job: Job? = null

    /** The surah whose file the engine holds. */
    private var held: Int? = null

    /** The next surah's answer from the source, asked for before it is needed. */
    private var ahead: Ahead? = null

    /** Another sound gave way to this one: the engine still holds its file, and is emptied before anything else. */
    private var silence = false

    init {
        // Another sound begins: the radio is off. The engine is the other sound's by then, and is not touched.
        sound.seat(Sound.Radio) {
            cancel()
            held = null
            radio.value = RadioState.Off
        }
    }

    /** Joins [station] where it is now. Asked for while it plays, it joins the present again. */
    fun start(station: String) {
        cancel()
        // One sound: whatever else plays is stopped, and says so, before this says it is loading.
        if (sound.take(Sound.Radio)) silence = true
        radio.value = RadioState.Loading(station)
        job = scope.launch { play(station) }
    }

    /** The sound ends and the engine is emptied. Nothing is kept of where it was: a radio has no place of its own. */
    fun stop() {
        if (radio.value == RadioState.Off) return
        cancel()
        held = null
        scope.launch { engine.stop() }
        radio.value = RadioState.Off
        sound.leave(Sound.Radio)
    }

    private fun cancel() {
        job?.cancel()
        job = null
        ahead?.answer?.cancel()
        ahead = null
    }

    private suspend fun play(id: String) {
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

    /** Has the engine hold [surah]'s file. False when it cannot be fetched; [state] then says why. */
    private suspend fun open(station: RadioStation, surah: Int): Boolean {
        if (held == surah) return true
        val early = ahead?.takeIf { it.surah == surah }?.let {
            ahead = null
            it.answer.await()
        }
        val recitation = early ?: when (val got = source.surah(surah)) {
            is AppResult.Success -> got.value
            is AppResult.Failure -> {
                fail(station.id, got.error)
                return false
            }
        }
        held = null
        engine.load(recitation.audioUrl, title = names.of(surah) ?: "$surah")
        held = surah
        return true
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
            val place = station.now()
            // Paused from outside the app: a radio has no pause, so it is over.
            if (!at.playing && !at.ended) return silenced()
            // The same surah, the same time round the loop: its end is the one moment that names it.
            val onIt = place.changeAtMs == file.untilMs
            val over = at.ended || at.ms >= file.endMs
            val heard = !at.waiting && !at.ended && at.ms != file.markMs
            file.markMs = at.ms
            val leaves = if (onIt) over && place.untilChangeMs <= OFF_AIR_MAX_MS else over || !hearsOut(file, at, place)
            if (leaves) {
                // What the file holds past the surah's time is not on air.
                engine.pause()
                return if (onIt) tune(station, place.nextSurah, after = file.untilMs) else tune(station, place.surah)
            }
            wait = if (onIt) {
                mayRejoin = look(station, file, Seen(at, place, heard), mayRejoin)
                min(tickMs, place.untilChangeMs)
            } else {
                // The schedule has changed and a little of the surah is left: it is heard out.
                min(tickMs, file.endMs - at.ms)
            }.coerceAtLeast(SOONEST_LOOK_MS)
        }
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
        askAhead(seen.place)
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
        radio.value = RadioState.Playing(station.id, seen.place.onAir())
        return !off
    }

    /** Asks the source for the next surah a little before its time, so the change waits for the file alone. */
    private fun askAhead(place: RadioPlace) {
        val next = place.nextSurah
        if (place.untilChangeMs > AHEAD_MS || next == place.surah || ahead?.surah == next) return
        ahead?.answer?.cancel()
        ahead = Ahead(next, scope.async { (source.surah(next) as? AppResult.Success)?.value })
    }

    private class Ahead(val surah: Int, val answer: Deferred<SurahRecitation?>)

    private fun RadioPlace.onAir() = RadioOnAir(surah, nextSurah)

    private fun loading(station: RadioStation, place: RadioPlace = station.now()) {
        radio.value = RadioState.Loading(station.id, place.onAir())
    }

    /** The station or its sound cannot be had: nothing plays, and [state] says whether a connection is what lacks. */
    private suspend fun fail(station: String, error: AppError) {
        over()
        radio.value = if (error == AppError.Offline) RadioState.NoConnection(station) else RadioState.Failed(station)
    }

    /** The sound was paused from outside the app. */
    private suspend fun silenced(): Sounding? {
        over()
        radio.value = RadioState.Off
        sound.leave(Sound.Radio)
        return null
    }

    private suspend fun over() {
        ahead?.answer?.cancel()
        ahead = null
        held = null
        engine.stop()
    }

    private companion object {
        const val TICK_MS = 100L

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
