package app.albayt.core.clip

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.MadeClip
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

/**
 * Makes a clip with the phone's own coders (ADR 0074): H.264 and AAC in an MP4, [FPS] pictures a second. A picture is
 * drawn once for as long as it stands; the film holds it again each time, since short-video places want a steady rate.
 *
 * All of it is on one thread of its own, which the drawing of the pictures needs.
 */
internal class AndroidClipMaker(context: Context, private val dispatchers: DispatcherProvider) : ClipMaker {
    private val storage = AndroidClipStorage(context)
    private val folder = File(storage.directory, "made")

    override val can: Boolean = true

    override suspend fun make(
        frames: ClipFrames,
        piece: ClipPiece,
        name: String,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip> = Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { alone ->
        withContext(alone) {
            runCatchingApp {
                if (storage.freeBytes() < ROOM) throw AppFailure(AppError.NoRoom)
                folder.mkdirs()
                val file = File(folder, "$name.mp4")
                var whole = false
                try {
                    val sound = ClipAudio(piece).coded()
                    Film(file, sound).use { film -> pictures(Late(frames, sound.lateMs), film, going, onPart) }
                    whole = true
                } finally {
                    if (!whole) withContext(NonCancellable) { file.delete() }
                }
                MadeClip(file.path, file.length())
            }
        }
    }

    override suspend fun forget() {
        withContext(NonCancellable + dispatchers.io) { folder.deleteRecursively() }
    }

    private suspend fun pictures(frames: ClipFrames, film: Film, going: Flow<Boolean>, onPart: (Float) -> Unit) {
        val (width, height) = sizeFor(frames.width, frames.height)
        val coder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        try {
            coder.configure(formatOf(width, height), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            ClipSurface(coder.createInputSurface(), width, height, frames.width, frames.height).use { surface ->
                coder.start()
                val drawn = Drawn(frames, surface)
                val count = (frames.lengthMs * FPS / SECOND_MS).toInt().coerceAtLeast(1)
                repeat(count) { i ->
                    currentCoroutineContext().ensureActive()
                    going.orBeginAgain(surface)
                    drawn.at(i * SECOND_MS / FPS)
                    surface.show(i * SECOND_NS / FPS)
                    drain(coder, film, toEnd = false)
                    onPart((i + 1f) / count)
                }
                coder.signalEndOfInputStream()
                drain(coder, film, toEnd = true)
                coder.stop()
            }
        } finally {
            coder.release()
        }
    }

    /**
     * Waits while the app is away. What the phone's graphics held may be gone when it is back, so [surface] begins
     * again (docs/testing/clips.md).
     */
    private suspend fun Flow<Boolean>.orBeginAgain(surface: ClipSurface) {
        if (first()) return
        first { it }
        surface.again()
    }

    /** Hands on what the coder has ready, or, [toEnd], everything to its last picture. */
    private suspend fun drain(coder: MediaCodec, film: Film, toEnd: Boolean) {
        val info = MediaCodec.BufferInfo()
        while (true) {
            currentCoroutineContext().ensureActive()
            val at = coder.dequeueOutputBuffer(info, if (toEnd) WAIT_US else 0)
            if (at == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) film.begin(coder.outputFormat)
            if (at == MediaCodec.INFO_TRY_AGAIN_LATER && !toEnd) return
            if (at < 0) continue
            if (info.holds) film.picture(copied(checkNotNull(coder.getOutputBuffer(at)), info))
            coder.releaseOutputBuffer(at, false)
            if (info.ends) return
        }
    }

    /** The size asked for, or two thirds of it on a phone whose coder does not reach it. */
    private fun sizeFor(width: Int, height: Int): Pair<Int, Int> {
        val type = MediaFormat.MIMETYPE_VIDEO_AVC
        val reaches = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { info -> info.isEncoder && info.supportedTypes.any { it.equals(type, ignoreCase = true) } }
            .any { it.getCapabilitiesForType(type).videoCapabilities?.isSizeSupported(width, height) == true }
        return if (reaches) width to height else lower(width) to lower(height)
    }

    private fun lower(side: Int) = side * LOWER / OF

    private fun formatOf(width: Int, height: Int) =
        MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BITS)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            // The colours are the design's own, so the film says how they are written.
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }

    private companion object {
        const val FPS = 30
        const val SECOND_MS = 1_000L
        const val SECOND_NS = 1_000_000_000L
        const val BITS = 6_000_000
        const val WAIT_US = 10_000L
        const val ROOM = 200_000_000L
        const val LOWER = 2
        const val OF = 3
    }
}

/** What is on [surface]: a picture is drawn only when it is another than the last. */
private class Drawn(private val frames: ClipFrames, private val surface: ClipSurface) {
    private val into = IntArray(frames.width * frames.height)
    private var look: Any? = null

    fun at(ms: Long) {
        val now = frames.look(ms)
        if (now == look) return
        frames.draw(ms, into)
        surface.take(into)
        look = now
    }
}

/** [frames], each [byMs] later than it says: a word is lit when it is heard. */
private class Late(private val frames: ClipFrames, private val byMs: Long) : ClipFrames by frames {
    override val lengthMs: Long get() = frames.lengthMs + byMs

    override fun look(ms: Long): Any = frames.look(at(ms))

    override fun draw(ms: Long, into: IntArray) = frames.draw(at(ms), into)

    private fun at(ms: Long) = (ms - byMs).coerceAtLeast(0)
}

/** The film's file: the sound beside the pictures, each sample of it in its turn. */
private class Film(file: File, private val sound: CodedSound) : AutoCloseable {
    private val muxer = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private var pictures = -1
    private var heard = -1
    private var next = 0

    fun begin(format: MediaFormat) {
        pictures = muxer.addTrack(format)
        heard = muxer.addTrack(sound.format)
        muxer.start()
    }

    fun picture(sample: Coded) {
        sounds(sample.timeUs)
        write(pictures, sample)
    }

    private fun sounds(untilUs: Long) {
        while (next < sound.samples.size && sound.samples[next].timeUs <= untilUs) write(heard, sound.samples[next++])
    }

    private fun write(track: Int, sample: Coded) {
        val info = MediaCodec.BufferInfo().apply { set(0, sample.bytes.remaining(), sample.timeUs, sample.flags) }
        muxer.writeSampleData(track, sample.bytes, info)
    }

    override fun close() {
        try {
            if (pictures >= 0) {
                sounds(Long.MAX_VALUE)
                muxer.stop()
            }
        } finally {
            muxer.release()
        }
    }
}
