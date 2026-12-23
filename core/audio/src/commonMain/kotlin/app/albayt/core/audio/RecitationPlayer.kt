package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationStore
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where a recitation comes from: one surah's file and its ayahs' timings (ADR 0007). */
interface RecitationSource {
    suspend fun surah(surah: Int): AppResult<SurahRecitation>
}

/** The source's own words for a surah: the answer to keep with a downloaded file, read by `parse` when it is played. */
internal interface RecitationRecords {
    suspend fun record(surah: Int): AppResult<String>
}

/** A downloaded surah is played from the device, with or without a connection; the others from [remote]. */
internal class DeviceFirstRecitationSource(
    private val store: RecitationStore,
    private val remote: RecitationSource,
    private val dispatchers: DispatcherProvider,
) : RecitationSource {
    override suspend fun surah(surah: Int): AppResult<SurahRecitation> =
        withContext(dispatchers.io) { store.recitation(surah) }?.let { AppResult.Success(it) } ?: remote.surah(surah)
}

/**
 * Where the engine is in the loaded file. [playing] is the wish to play (it stays true while buffering after a seek);
 * [ended] when the file has run out; [waiting] when the wish is to play and no sound comes, because the engine is
 * still fetching what it needs.
 */
data class EnginePosition(val ms: Long, val playing: Boolean, val ended: Boolean, val waiting: Boolean = false)

/**
 * The platform's audio player: Media3 behind a media session on Android (background playback and media controls,
 * ADR 0024), AVPlayer on iOS. It plays one file at a time; [RecitationPlayer] decides what and where.
 */
interface AudioEngine {
    /** Opens [url] and returns once it can be sought (a seek sent before that would be lost). */
    suspend fun load(url: String, title: String)
    suspend fun play()
    suspend fun pause()
    suspend fun seekTo(ms: Long)
    suspend fun setSpeed(speed: Float)
    suspend fun position(): EnginePosition
    suspend fun stop()
}

/**
 * The recitation (design v8 MushafPlay, ADR 0007): plays one ayah («استمع») or from an ayah onwards («من هنا»),
 * following the timings to know the ayah being recited, repeating an ayah or the surah, and moving to the next surah
 * when one ends. Every surah is one file; the engine is asked where it is every [tickMs].
 */
class RecitationPlayer(
    private val source: RecitationSource,
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val tickMs: Long = TICK_MS,
    private val names: SurahNames = SurahNames { null },
) {
    private val playback = MutableStateFlow(PlaybackState())

    val state: StateFlow<PlaybackState> = playback.asStateFlow()

    private var loaded: SurahRecitation? = null
    private var job: Job? = null

    /** «استمع»: this ayah, then stop (or again and again with the ayah repeated). */
    fun playAyah(key: AyahKey) = start(PlayScope.Ayah(key))

    /** From this ayah onwards, surah after surah. */
    fun playFrom(key: AyahKey) = start(PlayScope.FromHere(key))

    /** Exactly [from] to [to] (in Mushaf order), then stop. */
    fun playRange(from: AyahKey, to: AyahKey) = start(PlayScope.Range(from, to))

    /** Also while the sound is still being fetched: it is then ready, and does not start by itself. */
    fun pause() {
        scope.launch { engine.pause() }
        playback.update { it.copy(playing = false, loading = false) }
    }

    /**
     * Plays on. When the play had finished («استمع» reached its ayah's end), it starts that ayah again rather than
     * running on unfollowed into the next one.
     */
    fun resume() {
        val play = playback.value.scope ?: return
        if (job?.isActive != true) {
            // A finished play starts again: the same ayah or range; from where it was, onwards.
            val at = playback.value.current ?: play.start
            start(if (play is PlayScope.FromHere) PlayScope.FromHere(at) else play)
            return
        }
        scope.launch { engine.play() }
        playback.update { it.copy(playing = true) }
    }

    fun stop() {
        job?.cancel()
        // The engine is emptied, so the next play loads its surah again.
        loaded = null
        scope.launch { engine.stop() }
        playback.value = PlaybackState(speed = playback.value.speed, repeat = playback.value.repeat)
    }

    fun setSpeed(speed: Float) {
        scope.launch { engine.setSpeed(speed) }
        playback.update { it.copy(speed = speed) }
    }

    /** Off → the ayah → the surah → off. */
    fun cycleRepeat() = playback.update {
        it.copy(repeat = RecitationRepeat.entries[(it.repeat.ordinal + 1) % RecitationRepeat.entries.size])
    }

    /**
     * The next or previous ayah. Past a surah's last ayah, the next surah's first; before a surah's first ayah, it
     * stays (the previous surah's last ayah would need its file first).
     */
    fun skip(forward: Boolean) {
        val surah = loaded
        val current = playback.value.current
        val playing = playback.value.scope
        if (surah == null || current == null || playing == null) return
        val index = surah.ayahs.indexOfFirst { it.key == current }
        val target = surah.ayahs.getOrNull(if (forward) index + 1 else index - 1)?.key
            ?: AyahKey(surah.surah + 1, 1).takeIf { forward && surah.surah < LAST_SURAH }
            ?: return
        start(
            when (playing) {
                is PlayScope.Ayah -> PlayScope.Ayah(target)
                is PlayScope.FromHere -> PlayScope.FromHere(target)
                // Inside the range only: past its end there is nothing to skip to.
                is PlayScope.Range -> if (before(playing.end, target)) return else PlayScope.Range(target, playing.end)
            },
        )
    }

    private fun start(play: PlayScope) {
        job?.cancel()
        // The wish to play holds from the tap; that no sound comes yet is said until the engine has it.
        playback.update { it.copy(scope = play, current = play.start, playing = true, loading = true, failed = false) }
        job = scope.launch {
            val surah = load(play.start.surah) ?: return@launch
            val timing = surah.timing(play.start) ?: return@launch fail()
            engine.setSpeed(playback.value.speed)
            seek(timing.fromMs)
            // Paused while it was being fetched: it stays ready, and waits for the person.
            if (playback.value.playing) engine.play()
            follow(play)
        }
    }

    /** Loads [number]'s recitation into the engine (once per surah), or marks the play failed. */
    private suspend fun load(number: Int): SurahRecitation? {
        loaded?.takeIf { it.surah == number }?.let { return it }
        return when (val result = source.surah(number)) {
            is AppResult.Success -> result.value.also {
                engine.load(it.audioUrl, title = names.of(it.surah) ?: "${it.surah}")
                loaded = it
            }
            is AppResult.Failure -> {
                fail()
                null
            }
        }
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

    private fun fail() {
        playback.update { it.copy(loading = false, playing = false, failed = true) }
    }

    /** Follows the engine: the ayah being recited, the end of the scope, repeats, and the next surah. */
    private suspend fun follow(play: PlayScope) {
        var surah = loaded ?: return
        while (scope.isActive) {
            delay(tickMs)
            val at = engine.position()
            if (!at.playing && !at.ended) {
                playback.update { it.copy(playing = false, loading = false) }
                continue
            }
            when (val step = step(play, surah, at)) {
                is Step.Again -> seek(step.fromMs)
                Step.Done -> {
                    engine.pause()
                    playback.update { it.copy(playing = false, loading = false, current = play.start) }
                    return
                }
                Step.SurahEnded -> surah = nextSurah(surah, play) ?: return
                is Step.Reciting ->
                    playback.update { it.copy(current = step.key, playing = true, loading = at.waiting) }
            }
        }
    }

    /** What follows from where the engine is. */
    private sealed interface Step {
        /** The ayah ended and is repeated: back to its start. */
        data class Again(val fromMs: Long) : Step

        /** «استمع» covers one ayah, and it ended. */
        data object Done : Step

        /** The surah ended: again, the next surah, or the end of the Mushaf. */
        data object SurahEnded : Step

        data class Reciting(val key: AyahKey) : Step
    }

    private fun step(play: PlayScope, surah: SurahRecitation, at: EnginePosition): Step {
        val reciting = surah.ayahAt(at.ms)
        val previous = playback.value.current?.let(surah::timing) ?: reciting
        val ayahDone = at.ended || at.ms >= previous.toMs
        return when {
            ayahDone && playback.value.repeat == RecitationRepeat.Ayah -> Step.Again(previous.fromMs)
            ayahDone && play is PlayScope.Ayah -> Step.Done
            ayahDone && play is PlayScope.Range && previous.key == play.end -> Step.Done
            at.ended || at.ms >= surah.ayahs.last().toMs -> Step.SurahEnded
            else -> Step.Reciting(reciting.key)
        }
    }

    /** At a surah's end: the same surah again (repeat surah), the next one, or nothing after the last. */
    private suspend fun nextSurah(ended: SurahRecitation, play: PlayScope): SurahRecitation? {
        val again = playback.value.repeat == RecitationRepeat.Surah
        val rangeEnds = play is PlayScope.Range && play.end.surah <= ended.surah
        if (!again && (ended.surah == LAST_SURAH || rangeEnds)) {
            engine.pause()
            playback.update { it.copy(playing = false, loading = false) }
            return null
        }
        // The next surah is another file: until it sounds, the player says it is being fetched.
        if (!again) playback.update { it.copy(loading = true) }
        val next = if (again) ended else load(ended.surah + 1) ?: return null
        val first = next.ayahs.first()
        seek(first.fromMs)
        engine.play()
        playback.update { it.copy(current = first.key, playing = true) }
        return next
    }

    /** Whether [a] comes before [b] in the Mushaf. */
    private fun before(a: AyahKey, b: AyahKey) = a.surah < b.surah || (a.surah == b.surah && a.ayah < b.ayah)

    private companion object {
        const val TICK_MS = 100L
        const val LAST_SURAH = 114

        /** How long to wait for a seek to land, and how far from the target counts as landed. */
        const val SETTLE_MAX_MS = 3_000L
        const val SETTLE_SLACK_MS = 300L
        const val SETTLE_AHEAD_MS = 1_500L
    }
}
