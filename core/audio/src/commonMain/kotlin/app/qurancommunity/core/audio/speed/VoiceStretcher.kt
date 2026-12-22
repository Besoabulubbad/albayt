package app.qurancommunity.core.audio.speed

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Changes how fast a recitation is read, not how high the voice is (ADR 0035). The sound is laid down in overlapping
 * pieces of [PIECE_MS]; each next piece is taken, within [REACH_MS] of where the speed says it should start, from the
 * place that goes on most like the piece before it (WSOLA). A long, melodic مدّ keeps its shape, where cutting out one
 * short period of the voice again and again makes it tremble.
 *
 * Samples are 16-bit, the channels interleaved. The output keeps time with the input to within a fortieth of a second
 * at every moment, so the ayah that is lit is the ayah that is heard. Not thread-safe.
 */
internal class VoiceStretcher(private val sampleRate: Int, private val channels: Int, private val speed: Float) {

    private val hop = sampleRate * PIECE_MS / 2 / MILLIS
    private val reach = sampleRate * REACH_MS / MILLIS

    /** How each piece fades in; the one before it fades out by the rest. */
    private val rise = FloatArray(hop) { (HALF - HALF * cos(PI * (it + HALF) / hop)).toFloat() }

    private val input = Track(channels)
    private val search = BestStart(hop, reach, coarse = (sampleRate / COARSE_RATE).coerceAtLeast(1))

    private var pieces = 0L
    private var last = 0L
    private var ended = false

    private var ready = ShortArray(0)
    private var readyFrom = 0
    private var readyTo = 0
    private var written = 0L

    /** How many samples [read] can give now. */
    val available: Int get() = readyTo - readyFrom

    /** Takes [count] samples of the recitation. */
    fun write(samples: ShortArray, count: Int) {
        input.add(samples, count)
        lay()
    }

    /** The recitation ends here (or its speed is about to change): what is left of it can be read. */
    fun finish() {
        if (ended) return
        ended = true
        lay()
    }

    /** Gives up to [count] samples into [into]; returns how many. */
    fun read(into: ShortArray, count: Int): Int {
        val given = min(count, available)
        ready.copyInto(into, 0, readyFrom, readyFrom + given)
        readyFrom += given
        return given
    }

    private fun lay() {
        val whole = (input.end / speed.toDouble()).roundToLong()
        while (true) {
            val wanted = due(pieces)
            val natural = last + hop
            val enough = maxOf(wanted + reach, natural) + 2 * hop <= input.end
            if (if (ended) written >= whole else !enough) return
            val start = if (pieces == 0L) 0L else search.of(input, wanted, natural)
            give(start, natural, if (ended) min(hop.toLong(), whole - written).toInt() else hop)
            last = start
            pieces++
            input.forget(min(last + hop, due(pieces) - reach))
        }
    }

    /** Where the speed wants a piece to start, so that its middle is heard on time. */
    private fun due(piece: Long): Long = ((piece + 1) * hop * speed.toDouble()).roundToLong() - hop

    /** The next [frames]: the piece at [start] fading in over the one that would have gone on at [natural]. */
    private fun give(start: Long, natural: Long, frames: Int) {
        makeRoom(frames * channels)
        for (i in 0 until frames) {
            val up = if (pieces == 0L) 1f else rise[i]
            for (c in 0 until channels) {
                val going = if (up == 1f) 0f else input.at(natural + i, c) * (1f - up)
                ready[readyTo++] = (input.at(start + i, c) * up + going).roundToInt().toShort()
            }
        }
        written += frames
    }

    private fun makeRoom(samples: Int) {
        if (readyTo + samples <= ready.size) return
        val left = available
        val into = if (left + samples <= ready.size) ready else ShortArray((left + samples) * 2)
        ready.copyInto(into, 0, readyFrom, readyTo)
        ready = into
        readyFrom = 0
        readyTo = left
    }

    companion object {
        const val PIECE_MS = 50
        const val REACH_MS = 13
        private const val MILLIS = 1000
        private const val COARSE_RATE = 12_000
        private const val HALF = 0.5
    }
}

/** The part of the recitation still needed, by its frame's number from the start; silence outside it. */
internal class Track(private val channels: Int) {
    private var samples = ShortArray(0)
    private var mixed = FloatArray(0)
    private var from = 0L
    private var frames = 0

    val end: Long get() = from + frames

    fun add(added: ShortArray, count: Int) {
        val more = count / channels
        if ((frames + more) * channels > samples.size) {
            samples = samples.copyOf((frames + more) * channels * 2)
            mixed = mixed.copyOf((frames + more) * 2)
        }
        added.copyInto(samples, frames * channels, 0, more * channels)
        for (i in 0 until more) {
            var sum = 0
            for (c in 0 until channels) sum += added[i * channels + c]
            mixed[frames + i] = sum.toFloat() / channels
        }
        frames += more
    }

    fun at(frame: Long, channel: Int): Float {
        val i = (frame - from).toInt()
        return if (i in 0 until frames) samples[i * channels + channel].toFloat() else 0f
    }

    /** All channels together, which is what the ear follows. */
    fun mixed(frame: Long): Float {
        val i = (frame - from).toInt()
        return if (i in 0 until frames) mixed[i] else 0f
    }

    /** Frames before [frame] are not asked for again. */
    fun forget(frame: Long) {
        val gone = (frame - from).coerceIn(0, frames.toLong()).toInt()
        if (gone < frames / 2) return // moving the rest every time would cost more than it saves
        samples.copyInto(samples, 0, gone * channels, frames * channels)
        mixed.copyInto(mixed, 0, gone, frames)
        from += gone
        frames -= gone
    }
}

/**
 * Finds where, around the wanted place, the sound goes on most like what comes naturally: first over all of the reach
 * on every [coarse]-th sample, smoothed, then around the best of those on every sample.
 */
internal class BestStart(private val length: Int, private val reach: Int, private val coarse: Int) {

    private val model = FloatArray(length)
    private val near = FloatArray(length + 2 * reach + coarse)

    fun of(track: Track, wanted: Long, natural: Long): Long {
        // Nothing to join: the piece before simply goes on.
        if (natural >= wanted - reach && natural <= wanted + reach) return natural
        val first = maxOf(0L, wanted - reach)
        val starts = (wanted + reach - first).toInt()
        for (i in model.indices) model[i] = track.mixed(natural + i)
        for (i in 0 until length + starts + coarse) near[i] = track.mixed(first + i)

        val rough = best(0..starts step coarse) { smoothLikeness(it) }
        val fine = best(maxOf(0, rough - coarse)..min(starts, rough + coarse)) { likeness(it, 1) { x, i -> x[i] } }
        return first + fine
    }

    private inline fun best(candidates: IntProgression, likeness: (Int) -> Float): Int {
        var best = candidates.first
        var most = Float.NEGATIVE_INFINITY
        for (start in candidates) {
            val value = likeness(start)
            if (value > most) {
                most = value
                best = start
            }
        }
        return best
    }

    /** Every [coarse]-th sample stands for the ones around it: nothing above its rate is taken for something else. */
    private fun smoothLikeness(start: Int) = likeness(start, coarse) { x, i ->
        var sum = 0f
        for (j in i until min(i + coarse, x.size)) sum += x[j]
        sum
    }

    /** How alike the two are, whatever their loudness: 1 is the same shape. */
    private inline fun likeness(start: Int, step: Int, value: (FloatArray, Int) -> Float): Float {
        var together = 0f
        var power = QUIET
        for (i in 0 until length step step) {
            val a = value(near, start + i)
            together += a * value(model, i)
            power += a * a
        }
        return together / sqrt(power)
    }

    private companion object {
        /** Keeps silence from dividing by nothing. */
        const val QUIET = 1f
    }
}
