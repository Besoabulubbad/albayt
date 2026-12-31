package app.albayt.core.audio

import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.DiscardingTrackOutput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.metadata.id3.ApicFrame
import androidx.media3.extractor.mp3.Mp3Extractor
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The recitation's files hold a photograph and words of their own, and Media3 hands what it reads there to the phone's
 * player: on 29 December 2026 the player outside the app was found showing that photograph. Read as the app reads them,
 * nothing of it comes out, and an ayah's place is still found.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FileTagsTest {
    @Test
    fun read_as_media3_reads_a_file_the_photograph_comes_out() {
        val said = assertNotNull(read(DefaultExtractorsFactory()).format.metadata, "the file here must hold one")
        assertTrue(said.entries().any { it is ApicFrame })
    }

    @Test
    fun read_as_the_app_reads_it_nothing_of_the_files_own_comes_out() {
        assertNull(read(recitationExtractors()).format.metadata)
    }

    @Test
    fun and_an_ayahs_place_is_still_found_by_its_time() {
        val places = read(recitationExtractors()).places
        assertTrue(places.isSeekable)
        val second = places.getSeekPoints(C.MICROS_PER_SECOND).first.position - places.getSeekPoints(0).first.position
        assertTrue(abs(second - BYTES_IN_A_SECOND) < FRAME, "a second of it was taken for $second bytes")
    }

    private class Read(val format: Format, val places: SeekMap)

    private fun read(by: ExtractorsFactory): Read {
        val file = recording()
        var at = 0
        val bytes = DataReader { into, offset, length ->
            val count = minOf(length, file.size - at)
            if (count > 0) file.copyInto(into, offset, at, at + count)
            at += maxOf(count, 0)
            if (count > 0) count else C.RESULT_END_OF_INPUT
        }
        var format: Format? = null
        var places: SeekMap? = null
        val track = object : TrackOutput by DiscardingTrackOutput() {
            override fun format(said: Format) {
                format = said
            }
        }
        val reader = by.createExtractors().first { it.underlyingImplementation is Mp3Extractor }
        reader.init(
            object : ExtractorOutput {
                override fun track(id: Int, type: Int): TrackOutput = track
                override fun endTracks() = Unit
                override fun seekMap(seekMap: SeekMap) {
                    places = seekMap
                }
            },
        )
        val input = DefaultExtractorInput(bytes, 0, file.size.toLong())
        while (format == null) reader.read(input, PositionHolder())
        return Read(assertNotNull(format), assertNotNull(places))
    }

    private fun Metadata.entries() = List(length()) { get(it) }

    /** Two seconds of silence at one steady rate, as the recitation's files are, with a picture in front of them. */
    private fun recording(): ByteArray {
        val picture = "\u0000image/png\u0000\u0003\u0000".encodeToByteArray() + ByteArray(PICTURE)
        val frame = "APIC".encodeToByteArray() + ByteBuffer.allocate(Int.SIZE_BYTES).putInt(picture.size).array() +
            ByteArray(2) + picture
        // The tag's own length is written seven bits to a byte.
        val length = ByteArray(Int.SIZE_BYTES) { place ->
            (frame.size shr SEVEN * (Int.SIZE_BYTES - 1 - place) and LOW_SEVEN).toByte()
        }
        val tag = "ID3".encodeToByteArray() + byteArrayOf(3, 0, 0) + length + frame
        // MPEG 1, layer III, 128 kbit/s, 44.1 kHz.
        val sound = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0) + ByteArray(FRAME - Int.SIZE_BYTES)
        return List(FRAMES) { sound }.fold(tag) { all, one -> all + one }
    }

    private companion object {
        const val PICTURE = 2_000
        const val SEVEN = 7
        const val LOW_SEVEN = 0x7F
        const val FRAME = 417
        const val FRAMES = 77
        const val BYTES_IN_A_SECOND = 16_000L
    }
}
