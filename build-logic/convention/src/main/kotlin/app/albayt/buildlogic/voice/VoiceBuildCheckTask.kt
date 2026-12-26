package app.albayt.buildlogic.voice

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * What the voice library may add to a build that carries it (ADR 0058), read on the build's manifest after every
 * module's manifest is merged into it:
 *
 * - **Not the camera, and not sharing the screen.** LiveKit's library asks for both, with a service for the second;
 *   a voice-only app takes all three out.
 * - **The service that holds the sound names the microphone as well as playback.** A service that named playback
 *   alone held the owner's phone on 26 December 2026, and the phone cut his microphone when the screen went off.
 * - **No plain connection.** A published app speaks to the voice server over TLS only.
 */
@CacheableTask
abstract class VoiceBuildCheckTask : DefaultTask() {

    /** The build's manifest, after merging. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val problems = problemsIn(manifest.get().asFile.readText())
        report.get().asFile.writeText((if (problems.isEmpty()) "ok" else problems.joinToString("\n")) + "\n")
        if (problems.isNotEmpty()) {
            throw GradleException("What the voice library adds to this build (ADR 0058):\n  " + problems.joinToString("\n  "))
        }
    }

    companion object {
        private const val SERVICE = "app.albayt.core.voice.VoiceService"
        private val REMOVED = listOf(
            "android.permission.CAMERA" to "its manifest asks for the camera",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" to "its manifest asks to share the screen",
            "io.livekit.android.room.track.screencapture.ScreenCaptureService" to
                "its manifest holds LiveKit's service for sharing the screen",
        )
        private val ASKED = listOf(
            "android.permission.RECORD_AUDIO",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "android.permission.FOREGROUND_SERVICE_MICROPHONE",
        )

        /** What is wrong in a merged manifest, each as one line; nothing when it is as ADR 0058 says. */
        fun problemsIn(merged: String): List<String> {
            val removed = REMOVED.filter { (name, _) -> "\"$name\"" in merged }.map { it.second }
            val service = Regex("""<service\b[^>]*android:name="${Regex.escape(SERVICE)}"[^>]*>""").find(merged)?.value
            val kinds = service?.let { Regex("""android:foregroundServiceType="([^"]*)"""").find(it) }
                ?.groupValues?.get(1)?.split('|').orEmpty().toSet()
            val held = when {
                service == null -> listOf("the service that holds the sound is not in its manifest")
                kinds != setOf("mediaPlayback", "microphone") ->
                    listOf("the service that holds the sound names $kinds, not playback and the microphone")
                else -> emptyList()
            }
            val asked = ASKED.filterNot { "\"$it\"" in merged }.map { "its manifest does not ask for $it" }
            val plain = if (Regex("""android:usesCleartextTraffic="true"""").containsMatchIn(merged)) {
                listOf("it allows a plain connection")
            } else {
                emptyList()
            }
            return removed + held + asked + plain
        }
    }
}
