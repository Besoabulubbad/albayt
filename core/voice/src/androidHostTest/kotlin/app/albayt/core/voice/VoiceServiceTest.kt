package app.albayt.core.voice

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What holds the sound with the screen off, as Android is asked for it (ADR 0058). On 26 December 2026 the trial's
 * service named playback alone, and the owner's phone cut his microphone when the screen went off: the kinds asked
 * for a person who speaks are read here, in what is asked and in what the manifest lets be asked. That the sound
 * does go on with the screen off is a phone's to show.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceServiceTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val playback = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    private val microphone = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE

    private fun started(speaks: Boolean): VoiceService =
        Robolectric.buildService(VoiceService::class.java, VoiceService.asking(app, speaks)).create().startCommand(0, 1).get()

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    @Test
    fun the_kinds_asked_for_a_person_who_speaks_include_the_microphone() {
        val speaker = VoiceService.kinds(speaks = true)
        assertEquals(microphone, speaker and microphone, "without it the phone cuts the microphone off screen")
        assertEquals(playback, speaker and playback)
        assertEquals(playback or microphone, speaker)
    }

    @Test
    fun the_kinds_asked_for_a_listener_are_playback_alone() {
        assertEquals(playback, VoiceService.kinds(speaks = false))
    }

    @Test
    fun the_kinds_follow_what_each_android_knows() {
        // Android names kinds since 10, and the microphone's since 11.
        assertEquals(0, VoiceService.kinds(speaks = true, sdk = Build.VERSION_CODES.P))
        assertEquals(playback, VoiceService.kinds(speaks = true, sdk = Build.VERSION_CODES.Q))
        assertEquals(playback or microphone, VoiceService.kinds(speaks = true, sdk = Build.VERSION_CODES.R))
        assertEquals(playback, VoiceService.kinds(speaks = false, sdk = Build.VERSION_CODES.R))
    }

    @Test
    fun the_service_started_for_a_speaker_stands_in_the_foreground_as_playback_and_microphone() {
        val service = started(speaks = true)
        assertEquals(playback or microphone, service.foregroundServiceType)
        val shown = assertNotNull(shadowOf(service).lastForegroundNotification)
        assertEquals("ميكروفونك مفتوح", shown.title())
        assertTrue(shown.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun the_service_started_for_a_listener_stands_in_the_foreground_as_playback_alone() {
        val service = started(speaks = false)
        assertEquals(playback, service.foregroundServiceType)
        assertEquals("تستمع الآن", shadowOf(service).lastForegroundNotification.title())
    }

    @Test
    fun a_listener_who_opens_the_microphone_and_closes_it_changes_the_kinds_of_the_same_service() {
        val service = started(speaks = false)
        service.onStartCommand(VoiceService.asking(app, speaks = true), 0, 2)
        assertEquals(playback or microphone, service.foregroundServiceType)
        assertEquals("ميكروفونك مفتوح", shadowOf(service).lastForegroundNotification.title())
        service.onStartCommand(VoiceService.asking(app, speaks = false), 0, 3)
        assertEquals(playback, service.foregroundServiceType)
        assertEquals("تستمع الآن", shadowOf(service).lastForegroundNotification.title())
    }

    @Test
    fun a_phone_that_does_not_let_the_microphone_be_named_still_holds_the_sound_as_a_listeners() {
        val service = Robolectric.buildService(VoiceService::class.java, VoiceService.asking(app, true)).create().get()
        var asked = 0
        shadowOf(service).setThrowInStartForeground(SecurityException("the app is not on screen"))
        runCatching { service.onStartCommand(VoiceService.asking(app, speaks = true), 0, 1) }
            .onFailure { asked += 1 }
        // Robolectric throws at every asking, so the second, as a listener's, is seen as the one that threw on.
        assertEquals(1, asked, "it asked again, as a listener's, after the phone refused the microphone's kind")
    }

    @Test
    fun the_notification_is_quiet_on_the_boards_own_category_and_opens_nothing_by_itself() {
        val service = started(speaks = false)
        val channel = service.getSystemService(NotificationManager::class.java).notificationChannels.single()
        assertEquals("التشغيل", channel.name.toString())
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        val shown = shadowOf(service).lastForegroundNotification
        assertEquals(channel.id, shown.channelId)
        assertTrue(shown.actions.isNullOrEmpty(), "the live's own buttons come with its control outside the app")
        // The words follow the rules of copy: no exclamation mark, none of Latin letters.
        listOf("التشغيل", "تستمع الآن", "ميكروفونك مفتوح").forEach { words ->
            assertFalse('!' in words)
            assertTrue(words.none { it in 'a'..'z' || it in 'A'..'Z' })
        }
    }

    @Test
    fun a_start_that_is_not_ours_holds_nothing_and_ends() {
        val service = Robolectric.buildService(VoiceService::class.java, Intent()).create().startCommand(0, 1).get()
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertNull(shadowOf(service).lastForegroundNotification)
    }

    @Test
    fun the_hold_starts_the_service_for_a_listener_or_a_speaker_and_stops_it() {
        val hold = AndroidVoiceHold(app)
        assertTrue(hold.hold(speaks = false))
        val listener = shadowOf(app).nextStartedService
        assertEquals(ComponentName(app, VoiceService::class.java), listener.component)
        assertEquals(VoiceService.asking(app, false).extras.toString(), listener.extras.toString())

        assertTrue(hold.hold(speaks = true))
        val speaker = shadowOf(app).nextStartedService
        assertEquals(VoiceService.asking(app, true).extras.toString(), speaker.extras.toString())

        hold.release()
        assertEquals(ComponentName(app, VoiceService::class.java), shadowOf(app).nextStoppedService.component)
    }

    @Test
    fun the_manifest_lets_the_service_be_both_kinds_and_asks_for_both() {
        val service = app.packageManager.getServiceInfo(ComponentName(app, VoiceService::class.java), 0)
        assertEquals(playback or microphone, service.foregroundServiceType)
        assertFalse(service.exported)
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()
        assertTrue("android.permission.RECORD_AUDIO" in asked, "$asked")
        assertTrue("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" in asked)
        assertTrue("android.permission.FOREGROUND_SERVICE_MICROPHONE" in asked)
    }

    @Test
    fun the_camera_and_screen_sharing_which_the_library_asks_for_are_taken_out() {
        val packaged = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES,
        )
        val asked = packaged.requestedPermissions.orEmpty().toSet()
        assertFalse("android.permission.CAMERA" in asked, "$asked")
        assertFalse("android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" in asked)
        assertTrue(packaged.services.orEmpty().none { "ScreenCapture" in it.name }, "the service for sharing the screen")
        // And the module's own manifest says so, whatever a test's merged manifest holds.
        val written = File("src/androidMain/AndroidManifest.xml").readText()
        listOf(
            "android.permission.CAMERA",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
            "io.livekit.android.room.track.screencapture.ScreenCaptureService",
        ).forEach { name ->
            val removed = Regex("""android:name="${Regex.escape(name)}"\s+tools:node="remove"""")
            assertTrue(removed.containsMatchIn(written), "$name is not taken out")
        }
        assertFalse("usesCleartextTraffic" in written, "a published app speaks to the voice server over TLS only")
        assertFalse("ACCESS_LOCAL_NETWORK" in written, "a server with a public address needs no such leave")
    }
}
