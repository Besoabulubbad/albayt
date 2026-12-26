package app.albayt.buildlogic.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the voice library may add to a build (ADR 0058), read on a merged manifest. */
class VoiceBuildCheckTest {

    private fun manifest(
        permissions: List<String> = ASKED,
        kinds: String? = "mediaPlayback|microphone",
        more: String = "",
        application: String = "",
    ) = buildString {
        appendLine("""<manifest xmlns:android="http://schemas.android.com/apk/res/android">""")
        permissions.forEach { appendLine("""    <uses-permission android:name="android.permission.$it" />""") }
        appendLine("""    <application android:label="البيت" $application>""")
        if (kinds != null) {
            appendLine("""        <service""")
            appendLine("""            android:name="app.albayt.core.voice.VoiceService"""")
            appendLine("""            android:exported="false"""")
            appendLine("""            android:foregroundServiceType="$kinds" />""")
        }
        appendLine(more)
        appendLine("""    </application>""")
        appendLine("""</manifest>""")
    }

    @Test
    fun `a build as the decision says it has nothing wrong`() {
        assertEquals(emptyList(), VoiceBuildCheckTask.problemsIn(manifest()))
    }

    @Test
    fun `a service that names playback alone is caught - it is what cut the owner's microphone`() {
        val problems = VoiceBuildCheckTask.problemsIn(manifest(kinds = "mediaPlayback"))
        assertEquals(1, problems.size)
        assertTrue("not playback and the microphone" in problems.single(), problems.single())
        assertEquals(1, VoiceBuildCheckTask.problemsIn(manifest(kinds = "microphone")).size)
        assertEquals(1, VoiceBuildCheckTask.problemsIn(manifest(kinds = null)).size)
        // The order the kinds are written in means nothing.
        assertEquals(emptyList(), VoiceBuildCheckTask.problemsIn(manifest(kinds = "microphone|mediaPlayback")))
    }

    @Test
    fun `the camera and sharing the screen are caught, each by its name`() {
        assertEquals(
            listOf("its manifest asks for the camera"),
            VoiceBuildCheckTask.problemsIn(manifest(permissions = ASKED + "CAMERA")),
        )
        assertEquals(
            listOf("its manifest asks to share the screen"),
            VoiceBuildCheckTask.problemsIn(manifest(permissions = ASKED + "FOREGROUND_SERVICE_MEDIA_PROJECTION")),
        )
        val service = """<service android:name="io.livekit.android.room.track.screencapture.ScreenCaptureService" />"""
        assertEquals(
            listOf("its manifest holds LiveKit's service for sharing the screen"),
            VoiceBuildCheckTask.problemsIn(manifest(more = service)),
        )
    }

    @Test
    fun `a permission the voice needs and the manifest lost is caught`() {
        assertEquals(
            listOf("its manifest does not ask for android.permission.FOREGROUND_SERVICE_MICROPHONE"),
            VoiceBuildCheckTask.problemsIn(manifest(permissions = ASKED - "FOREGROUND_SERVICE_MICROPHONE")),
        )
        assertEquals(1, VoiceBuildCheckTask.problemsIn(manifest(permissions = ASKED - "RECORD_AUDIO")).size)
    }

    @Test
    fun `a plain connection is caught`() {
        assertEquals(
            listOf("it allows a plain connection"),
            VoiceBuildCheckTask.problemsIn(manifest(application = """android:usesCleartextTraffic="true"""")),
        )
    }

    private companion object {
        val ASKED = listOf(
            "INTERNET",
            "RECORD_AUDIO",
            "FOREGROUND_SERVICE",
            "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "FOREGROUND_SERVICE_MICROPHONE",
        )
    }
}
