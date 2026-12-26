package app.albayt.buildlogic.voice

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * What the voice library may add to a build that carries it (ADR 0058, ADR 0059), read on the build's manifest
 * after every module's manifest is merged into it, and on the network configuration made for it:
 *
 * - **Not the camera, and not sharing the screen.** LiveKit's library asks for both, with a service for the second;
 *   a voice-only app takes all three out.
 * - **The service that holds the sound names the microphone as well as playback.** A service that named playback
 *   alone held the owner's phone on 26 December 2026, and the phone cut his microphone when the screen went off.
 * - **Plain traffic to one host at most:** the voice server of the build's own setting, when that is a plain address
 *   on the house's Wi-Fi, and never plain traffic at large. A build with no such setting allows none.
 * - **The leave to reach the local network only for a voice server that is there.**
 */
@CacheableTask
abstract class VoiceBuildCheckTask : DefaultTask() {

    /** The build's manifest, after merging. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /** `albayt.voiceServer` as the build was given it; empty when it was not. */
    @get:Input
    abstract val address: Property<String>

    /** The resources the build made for that setting ([VoiceNetworkTask]). */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val made: DirectoryProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val config = made.get().asFile.resolve("xml/${VoiceNetwork.CONFIG}.xml").takeIf { it.exists() }?.readText()
        val problems = problemsIn(manifest.get().asFile.readText(), VoiceSetting.of(address.get()), config)
        report.get().asFile.writeText((if (problems.isEmpty()) "ok" else problems.joinToString("\n")) + "\n")
        if (problems.isNotEmpty()) {
            throw GradleException(
                "What the voice may add to this build (ADR 0058, ADR 0059):\n  " + problems.joinToString("\n  "),
            )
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
        private val CONFIG_NAMED = Regex("""android:networkSecurityConfig="([^"]*)"""")
        private val DOMAIN = Regex("""<domain\b([^>]*)>([^<]*)</domain>""")

        /**
         * What is wrong in a [merged] manifest for a build given [setting], whose network configuration is
         * [config] (null when it has none), each as one line; nothing when it is as the decisions say.
         */
        fun problemsIn(merged: String, setting: VoiceSetting?, config: String?): List<String> =
            library(merged) + network(merged, setting, config)

        private fun library(merged: String): List<String> {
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
            return removed + held + asked
        }

        private fun network(merged: String, setting: VoiceSetting?, config: String?): List<String> = buildList {
            if (Regex("""android:usesCleartextTraffic="true"""").containsMatchIn(merged)) {
                add("it allows plain traffic to every host")
            }
            val named = CONFIG_NAMED.find(merged)?.groupValues?.get(1)
            val plain = setting?.plainHost
            if (plain == null) {
                if (named != null) add("it has a network configuration ($named) and no plain voice server to need one")
            } else {
                if (named != "@xml/${VoiceNetwork.CONFIG}") add("its manifest does not name the voice server's network configuration")
                addAll(configProblems(config, plain))
            }
            val asksLocal = "\"${VoiceNetwork.LOCAL_NETWORK}\"" in merged
            if (asksLocal && setting?.local != true) add("it asks for the local network with no voice server there")
            if (!asksLocal && setting?.local == true) add("it does not ask for the local network its voice server is on")
        }

        private fun configProblems(config: String?, host: String): List<String> = buildList {
            if (config == null) {
                add("the voice server's network configuration was not made")
                return@buildList
            }
            val domains = DOMAIN.findAll(config).map { it.groupValues[1] to it.groupValues[2].trim() }.toList()
            if (domains.map { it.second } != listOf(host)) {
                add("plain traffic is allowed to ${domains.map { it.second }}, not to the voice server alone")
            }
            if (domains.any { """includeSubdomains="false"""" !in it.first }) add("plain traffic reaches a host's subdomains")
            if ("""<base-config cleartextTrafficPermitted="false" />""" !in config) {
                add("the configuration does not refuse plain traffic to every other host")
            }
            if (Regex("""cleartextTrafficPermitted="true"""").findAll(config).count() != 1) {
                add("plain traffic is allowed in more than one place")
            }
        }
    }
}
