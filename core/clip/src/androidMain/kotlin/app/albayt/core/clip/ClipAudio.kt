package app.albayt.core.clip

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One coded sample of a film: its bytes, its moment and what the coder said of it. */
internal class Coded(val bytes: ByteBuffer, val timeUs: Long, val flags: Int)

/**
 * A sound coded for a film, whole: three minutes of it are under four megabytes. Whoever plays it hears its first
 * number [lateMs] after the film's beginning: a coder of AAC begins with a silence of its own, and no film says so.
 */
internal class CodedSound(val format: MediaFormat, val samples: List<Coded>, val lateMs: Long)

/**
 * The sound of a clip, from the recitation's own file to what a film holds (AAC): the part between [piece]'s start and
 * its end, to the sample. At the two cuts alone it rises from nothing and falls to it within [RAMP_MS], since a sound
 * that is cut in the middle of a wave is heard as a knock. Nothing else of it is changed.
 */
internal class ClipAudio(private val piece: ClipPiece) {

    suspend fun coded(): CodedSound {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(piece.path)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw AppFailure(AppError.Validation("no sound in the file"))
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            return code(decoded(extractor, format), format)
        } finally {
            extractor.release()
        }
    }

    /** The sound as numbers: 16 bits each, the two sides in turn, only from the clip's start to its end. */
    private suspend fun decoded(extractor: MediaExtractor, format: MediaFormat): ShortArray {
        val rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val sides = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val first = samples(piece.startMs, rate) * sides
        val cut = Cut(first, ShortArray(samples(piece.lengthMs, rate) * sides))
        val decoder = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
        decoder.run(format, null, 0) {
            var told = false
            var ended = false
            val info = MediaCodec.BufferInfo()
            while (!cut.full && !ended) {
                currentCoroutineContext().ensureActive()
                if (!told) told = feed(decoder, extractor)
                val at = decoder.dequeueOutputBuffer(info, WAIT_US)
                if (at < 0) continue
                cut.take(checkNotNull(decoder.getOutputBuffer(at)), info)
                decoder.releaseOutputBuffer(at, false)
                ended = info.ends
            }
        }
        // The file ends a little after the clip: less than all of it is a file that is not whole.
        if (!cut.full) throw AppFailure(AppError.Validation("the sound is not whole"))
        return cut.into.also { soften(it, samples(RAMP_MS, rate), sides) }
    }

    /** Gives [decoder] the next of the file; true once it has been told that there is no more. */
    private fun feed(decoder: MediaCodec, extractor: MediaExtractor): Boolean {
        val at = decoder.dequeueInputBuffer(WAIT_US)
        if (at < 0) return false
        val size = extractor.readSampleData(checkNotNull(decoder.getInputBuffer(at)), 0)
        if (size < 0) {
            decoder.queueInputBuffer(at, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            return true
        }
        decoder.queueInputBuffer(at, 0, size, extractor.sampleTime, 0)
        extractor.advance()
        return false
    }

    /** What is kept of a sound that comes in parts: [into], from its number [first] on. */
    private class Cut(private val first: Int, val into: ShortArray) {
        private var come = 0
        private var have = 0
        val full: Boolean get() = have == into.size

        fun take(part: ByteBuffer, info: MediaCodec.BufferInfo) {
            part.position(info.offset).limit(info.offset + info.size)
            val numbers = part.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val skip = (first - come).coerceIn(0, numbers.remaining())
            come += numbers.remaining()
            numbers.position(numbers.position() + skip)
            val more = minOf(numbers.remaining(), into.size - have)
            numbers.get(into, have, more)
            have += more
        }
    }

    private fun soften(sound: ShortArray, ramp: Int, sides: Int) {
        val all = sound.size / sides
        for (i in 0 until minOf(ramp, all / 2)) {
            val share = i.toFloat() / ramp
            for (side in 0 until sides) {
                val start = i * sides + side
                val end = (all - 1 - i) * sides + side
                sound[start] = (sound[start] * share).toInt().toShort()
                sound[end] = (sound[end] * share).toInt().toShort()
            }
        }
    }

    private suspend fun code(sound: ShortArray, from: MediaFormat): CodedSound {
        val rate = from.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val sides = from.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, sides).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BITS)
        }
        val encoder = aacCoder()
        val samples = mutableListOf<Coded>()
        var said: MediaFormat? = null
        encoder.run(format, null, MediaCodec.CONFIGURE_FLAG_ENCODE) {
            var given = 0
            var ended = false
            val info = MediaCodec.BufferInfo()
            while (!ended) {
                currentCoroutineContext().ensureActive()
                if (given < sound.size) given += give(encoder, sound, given, sides, rate)
                val at = encoder.dequeueOutputBuffer(info, WAIT_US)
                if (at == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) said = encoder.outputFormat
                if (at < 0) continue
                if (info.holds) samples += copied(checkNotNull(encoder.getOutputBuffer(at)), info)
                encoder.releaseOutputBuffer(at, false)
                ended = info.ends
            }
        }
        return CodedSound(checkNotNull(said), samples, lateMs = SILENCE * SECOND_MS / rate)
    }

    /** Gives [encoder] what it has room for of [sound] after [given], and tells it of the last; how much that was. */
    private fun give(encoder: MediaCodec, sound: ShortArray, given: Int, sides: Int, rate: Int): Int {
        val into = encoder.dequeueInputBuffer(WAIT_US)
        if (into < 0) return 0
        val room = checkNotNull(encoder.getInputBuffer(into)).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val more = minOf(room.remaining() / sides * sides, sound.size - given)
        room.put(sound, given, more)
        val flags = if (given + more == sound.size) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
        encoder.queueInputBuffer(into, 0, more * 2, given / sides * SECOND_US / rate, flags)
        return more
    }

    /**
     * Android's own coder, which is on every phone and whose silence is known ([SILENCE]); a phone's maker may have put
     * another before it.
     */
    private fun aacCoder(): MediaCodec {
        val names = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.filter { it.isEncoder }.map { it.name }
        return ANDROIDS.firstOrNull(names::contains)?.let(MediaCodec::createByCodecName)
            ?: MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    }

    private fun samples(ms: Long, rate: Int): Int = (ms * rate / SECOND_MS).toInt()

    internal companion object {
        const val SECOND_US = 1_000_000L
        private const val SECOND_MS = 1_000L
        private const val WAIT_US = 5_000L
        private const val RAMP_MS = 40L
        private const val BITS = 160_000

        /** The samples of silence Android's coder of AAC begins with (docs/testing/clips.md: measured). */
        private const val SILENCE = 2_048L
        private val ANDROIDS = listOf("c2.android.aac.encoder", "OMX.google.aac.encoder")
    }
}

/** [info]'s part of [out], kept apart: the coder takes its own buffer back. */
internal fun copied(out: ByteBuffer, info: MediaCodec.BufferInfo): Coded {
    out.position(info.offset).limit(info.offset + info.size)
    val bytes = ByteBuffer.allocate(info.size).put(out)
    bytes.flip()
    return Coded(bytes, info.presentationTimeUs, info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM.inv())
}

/** Sets this coder up, does [work] with it, and lets go of it however the work ends. */
internal inline fun MediaCodec.run(
    format: MediaFormat,
    surface: android.view.Surface?,
    flags: Int,
    work: () -> Unit,
) {
    try {
        configure(format, surface, null, flags)
        start()
        work()
        stop()
    } finally {
        release()
    }
}

/** Whether this is the last of what a coder gives, and whether it holds a part and not only how parts are written. */
internal val MediaCodec.BufferInfo.ends: Boolean get() = flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
internal val MediaCodec.BufferInfo.holds: Boolean
    get() = flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && size > 0
