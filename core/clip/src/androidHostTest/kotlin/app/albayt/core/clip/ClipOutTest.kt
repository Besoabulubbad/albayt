package app.albayt.core.clip

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.albayt.core.model.MadeClip
import app.albayt.core.testing.TestDispatcherProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** A clip's two ways out of the app: to the one app that is chosen, and among the phone's videos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipOutTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val out = AndroidClipOut(context, TestDispatcherProvider())

    @Test
    fun it_goes_out_as_one_film_to_be_read_and_with_no_word_added() {
        val clip = File(context.cacheDir, "clips/made/albayt-2-152-152.mp4").apply {
            checkNotNull(parentFile).mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }
        out.share(MadeClip(clip.path, 3))

        val sheet = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, sheet.action)
        val send = assertNotNull(sheet.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
        assertEquals("video/mp4", send.type)
        assertNull(send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, send.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION.inv())
        val address = assertNotNull(send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals("${context.packageName}.clips", address.authority)
        assertEquals("made/albayt-2-152-152.mp4", address.path?.trimStart('/'))
        assertEquals(3, context.contentResolver.openInputStream(address)?.use { it.readBytes().size })

        // Nothing of the app but a made clip has an address. (The provider keeps its folder for the whole run.)
        val other = File(context.filesDir, "notes.db").apply { writeBytes(byteArrayOf(1)) }
        assertFailsWith<IllegalArgumentException> { out.share(MadeClip(other.path, 1)) }
    }

    @Test
    @Config(sdk = [28])
    fun before_android_10_it_is_not_saved_since_that_needs_leave_to_every_file() {
        assertEquals(false, out.saves)
    }

    @Test
    fun since_android_10_it_is() = assertEquals(true, out.saves)
}
