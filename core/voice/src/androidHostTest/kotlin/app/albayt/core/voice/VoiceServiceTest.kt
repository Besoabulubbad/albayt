package app.albayt.core.voice

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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

    private fun started(whose: Held): VoiceService =
        Robolectric.buildService(VoiceService::class.java, VoiceService.asking(app, whose))
            .create().startCommand(0, 1).get()

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    @Test
    fun the_kinds_asked_for_a_person_who_speaks_include_the_microphone() {
        val speaker = VoiceService.kinds(Held.Speaker)
        assertEquals(microphone, speaker and microphone, "without it the phone cuts the microphone off screen")
        assertEquals(playback, speaker and playback)
        assertEquals(playback or microphone, speaker)
    }

    @Test
    fun the_kinds_asked_for_a_listener_are_playback_alone() {
        assertEquals(playback, VoiceService.kinds(Held.Listener))
    }

    @Test
    fun the_kinds_follow_what_each_android_knows() {
        // Android names kinds since 10, and the microphone's since 11.
        assertEquals(0, VoiceService.kinds(Held.Speaker, sdk = Build.VERSION_CODES.P))
        assertEquals(playback, VoiceService.kinds(Held.Speaker, sdk = Build.VERSION_CODES.Q))
        assertEquals(playback or microphone, VoiceService.kinds(Held.Speaker, sdk = Build.VERSION_CODES.R))
        assertEquals(playback, VoiceService.kinds(Held.Listener, sdk = Build.VERSION_CODES.R))
    }

    @Test
    fun the_service_started_for_a_speaker_stands_in_the_foreground_as_playback_and_microphone() {
        val service = started(Held.Speaker)
        assertEquals(playback or microphone, service.foregroundServiceType)
        val shown = assertNotNull(shadowOf(service).lastForegroundNotification)
        assertEquals("ميكروفونك مفتوح", shown.title())
        assertTrue(shown.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun the_service_started_for_a_listener_stands_in_the_foreground_as_playback_alone() {
        val service = started(Held.Listener)
        assertEquals(playback, service.foregroundServiceType)
        assertEquals("تستمع الآن", shadowOf(service).lastForegroundNotification.title())
    }

    @Test
    fun a_listener_who_opens_the_microphone_and_closes_it_changes_the_kinds_of_the_same_service() {
        val service = started(Held.Listener)
        service.onStartCommand(VoiceService.asking(app, Held.Speaker), 0, 2)
        assertEquals(playback or microphone, service.foregroundServiceType)
        assertEquals("ميكروفونك مفتوح", shadowOf(service).lastForegroundNotification.title())
        service.onStartCommand(VoiceService.asking(app, Held.Listener), 0, 3)
        assertEquals(playback, service.foregroundServiceType)
        assertEquals("تستمع الآن", shadowOf(service).lastForegroundNotification.title())
    }

    /** With the screen off the kind could not be taken again, and nothing says "open" of a microphone that is not. */
    @Test
    fun a_speaker_whose_connection_dropped_keeps_the_microphones_kind_under_a_listeners_words() {
        val service = started(Held.Speaker)
        service.onStartCommand(VoiceService.asking(app, Held.SpeakerAway), 0, 2)
        assertEquals(playback or microphone, service.foregroundServiceType)
        assertEquals("تستمع الآن", shadowOf(service).lastForegroundNotification.title())
    }

    @Test
    fun a_phone_that_lets_nothing_be_held_ends_the_service_and_nothing_breaks() {
        val asked = VoiceService.asking(app, Held.Speaker)
        val service = Robolectric.buildService(VoiceService::class.java, asked).create().get()
        shadowOf(service).setThrowInStartForeground(SecurityException("the app is not on screen"))
        service.onStartCommand(VoiceService.asking(app, Held.Speaker), 0, 1)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun the_notification_is_quiet_on_the_boards_own_category_and_opens_nothing_by_itself() {
        val service = started(Held.Listener)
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
        assertTrue(hold.hold(Held.Listener))
        val listener = shadowOf(app).nextStartedService
        assertEquals(ComponentName(app, VoiceService::class.java), listener.component)
        assertEquals(VoiceService.asking(app, Held.Listener).extras.toString(), listener.extras.toString())

        assertTrue(hold.hold(Held.Speaker))
        val speaker = shadowOf(app).nextStartedService
        assertEquals(VoiceService.asking(app, Held.Speaker).extras.toString(), speaker.extras.toString())

        hold.release()
        assertEquals(ComponentName(app, VoiceService::class.java), shadowOf(app).nextStoppedService.component)
    }

    /** Whoever holds the sound hears of it, although Android and not the app made the service. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun the_app_swiped_away_is_said_to_the_hold() = runTest(UnconfinedTestDispatcher()) {
        val said = async { AndroidVoiceHold(app).swipedAway.first() }
        val service = started(Held.Listener)
        assertFalse(said.isCompleted)
        service.onTaskRemoved(Intent())
        assertTrue(said.isCompleted)
        // Stopped by the room's leaving and by nothing else, so that the leaving has its time.
        assertFalse(shadowOf(service).isStoppedBySelf)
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
        assertTrue(packaged.services.orEmpty().none { "ScreenCapture" in it.name }, "the screen-sharing service")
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
