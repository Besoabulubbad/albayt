package app.albayt.buildlogic.voice

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

/**
 * Writes what the build's voice server needs of Android's network rules (ADR 0059): for a plain address on the
 * house's Wi-Fi, a configuration that allows plain traffic to that one host, and the leave to reach the local
 * network in the manifest. For an address over TLS outside the house, or for none, it writes nothing into the app.
 *
 * A setting that is given and is no address fails the build: an app built by mistake with no voice says nothing.
 */
@CacheableTask
abstract class VoiceNetworkTask : DefaultTask() {

    /** `albayt.voiceServer` as the build was given it; empty when it was not. */
    @get:Input
    abstract val address: Property<String>

    /** The resources made: `xml/voice_network.xml`, or nothing. */
    @get:OutputDirectory
    abstract val res: DirectoryProperty

    /** The part of the manifest made. */
    @get:OutputFile
    abstract val manifest: RegularFileProperty

    @TaskAction
    fun write() {
        val given = address.get().trim()
        val setting = VoiceSetting.of(given)
        if (given.isNotEmpty() && setting == null) {
            throw GradleException(
                "albayt.voiceServer is no address the app takes: wss://host[:port] anywhere, or ws://host[:port] " +
                    "for a host of the local network (ADR 0059). It carries no key and no question.",
            )
        }
        val folder = res.get().asFile
        folder.deleteRecursively()
        folder.mkdirs()
        setting?.plainHost?.let { host ->
            folder.resolve("xml").apply { mkdirs() }.resolve("${VoiceNetwork.CONFIG}.xml").writeText(VoiceNetwork.config(host))
        }
        manifest.get().asFile.writeText(VoiceNetwork.manifest(setting))
    }
}
