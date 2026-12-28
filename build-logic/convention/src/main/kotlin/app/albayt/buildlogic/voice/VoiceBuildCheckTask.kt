package app.albayt.buildlogic.voice

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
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
 * What a build may hold of the voice (ADR 0058, ADR 0059), read on what it really holds: every module and library on
 * its runtime classpath, its manifest after every module's manifest is merged into it, and the network configuration
 * made for it.
 *
 * **A build that was given no voice server holds nothing of the voice:** not the module, not LiveKit's library or
 * the WebRTC and the other library it brings, not the microphone's permission or its kind of service, not the
 * service that holds the sound. That is every version for everyone, which is so exactly as it was before the
 * library came.
 *
 * **A build that was given one holds the module, and of what the library adds only this:**
 *
 * - **Not the camera, and not sharing the screen.** LiveKit's library asks for both, with a service for the second;
 *   a voice-only app takes all three out.
 * - **The service that holds the sound names the microphone as well as playback.** A service that named playback
 *   alone held the owner's phone on 26 December 2026, and the phone cut his microphone when the screen went off.
 * - **Plain traffic to one host at most:** the voice server of the build's own setting, when that is a plain address
 *   on the house's Wi-Fi, and never plain traffic at large. A build with no such setting allows none.
 * - **The leave to reach the local network only for a voice server that is there.**
 * - **For one house, the earlier place among those it asks for its next version.** Only there is a version with the
 *   live: a phone that asked the others alone would lose the live with its next update.
 */
@CacheableTask
abstract class VoiceBuildCheckTask : DefaultTask() {

    /** The build's manifest, after merging. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /** The build's runtime classpath, as resolved. */
    @get:Input
    abstract val classpath: Property<ResolvedComponentResult>

    /** `albayt.voiceServer` as the build was given it; empty when it was not. */
    @get:Input
    abstract val address: Property<String>

    /** The resources the build made for that setting ([VoiceNetworkTask]). */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val made: DirectoryProperty

    /** Every place this build asks for its next version, as written into it; an empty text where it asks nowhere. */
    @get:Input
    abstract val versionsFrom: ListProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val config = made.get().asFile.resolve("xml/${VoiceNetwork.CONFIG}.xml").takeIf { it.exists() }?.readText()
        val setting = VoiceSetting.of(address.get())
        val problems = problemsIn(manifest.get().asFile.readText(), setting, config, held(classpath.get())) +
            versions(setting, versionsFrom.get())
        val said = if (problems.isEmpty()) "ok: ${if (setting == null) "nothing of the voice" else "the voice"}" else null
        report.get().asFile.writeText((said ?: problems.joinToString("\n")) + "\n")
        if (problems.isNotEmpty()) {
            throw GradleException(
                "What this build may hold of the voice (ADR 0058, ADR 0059):\n  " + problems.joinToString("\n  "),
            )
        }
    }

    /** Every module of this build (`:core:voice`) and every library (`io.livekit:livekit-android`) it reaches. */
    private fun held(root: ResolvedComponentResult): Set<String> {
        val seen = mutableSetOf<ResolvedComponentResult>()
        val waiting = ArrayDeque(listOf(root))
        while (waiting.isNotEmpty()) {
            val component = waiting.removeFirst()
            if (!seen.add(component)) continue
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { waiting += it.selected }
        }
        return seen.mapNotNull { component ->
            when (val id = component.id) {
                is ProjectComponentIdentifier -> id.projectPath
                is ModuleComponentIdentifier -> "${id.group}:${id.module}"
                else -> null
            }
        }.toSet()
    }

    companion object {
        private const val MODULE = ":core:voice"

        /** LiveKit's libraries, the WebRTC they bring, and the one library fetched from JitPack. */
        private val LIBRARIES = listOf("io.livekit:", "io.github.webrtc-sdk:", "com.github.davidliu:")
        private const val SERVICE = "app.albayt.core.voice.VoiceService"

        /** The standing release `early`, in the address of its small file (ADR 0043). */
        private const val EARLIER_PLACE = "/releases/download/early/"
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
         * What is wrong in a build given [setting]: [held] is every module and library it carries, [merged] its
         * manifest, [config] its network configuration (null when it has none). Each as one line; nothing when the
         * build is as the decisions say.
         */
        fun problemsIn(merged: String, setting: VoiceSetting?, config: String?, held: Set<String>): List<String> =
            (if (setting == null) nothing(merged, held) else carried(held) + library(merged)) +
                network(merged, setting, config)

        /**
         * What is wrong in the places [asked] for the next version by a build given [setting]: each as one line. A
         * build that asks nowhere, a developer's, has nothing wrong in it.
         */
        fun versions(setting: VoiceSetting?, asked: List<String>): List<String> {
            val places = asked.filter { it.isNotEmpty() }
            return if (setting?.plainHost == null || places.isEmpty() || places.any { EARLIER_PLACE in it }) {
                emptyList()
            } else {
                listOf("it is for one house and does not ask the earlier place, which alone has versions with the live: $places")
            }
        }

        /** A build that was given no voice server: nothing of the voice is in it. */
        private fun nothing(merged: String, held: Set<String>): List<String> {
            val carried = held.filter { it == MODULE || LIBRARIES.any(it::startsWith) }.sorted()
                .map { "it was given no voice server and carries $it" }
            val named = listOf("android.permission.RECORD_AUDIO", "android.permission.FOREGROUND_SERVICE_MICROPHONE") +
                REMOVED.map { it.first } + SERVICE
            return carried + named.filter { "\"$it\"" in merged }
                .map { "it was given no voice server and its manifest holds $it" }
        }

        private fun carried(held: Set<String>): List<String> =
            if (MODULE in held) emptyList() else listOf("it was given a voice server and does not carry $MODULE")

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
