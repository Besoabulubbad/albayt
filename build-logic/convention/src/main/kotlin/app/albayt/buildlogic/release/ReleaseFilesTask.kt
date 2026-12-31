package app.albayt.buildlogic.release

import com.android.build.api.variant.BuiltArtifactsLoader
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Puts what a release publishes into one folder (ADR 0041): the signed app file under its one name, `albayt.apk`,
 * and the small file `latest.json` that describes it. The name never changes, so one link always gives the newest
 * version (`…/releases/latest/download/albayt.apk`), while the small file points at this version's own copy.
 */
abstract class ReleaseFilesTask : DefaultTask() {

    /** The folder Android's build put the signed app file in. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val apkFolder: DirectoryProperty

    @get:Internal
    abstract val loader: Property<BuiltArtifactsLoader>

    /** The version being published, as the tag gives it. Empty when none was given: then nothing is published. */
    @get:Input
    abstract val version: Property<String>

    /** Whether the build was given the signing key. */
    @get:Input
    abstract val signed: Property<Boolean>

    /** The lowest version that may still run; a phone below it is locked until it updates. */
    @get:Input
    abstract val lowestAllowed: Property<String>

    @get:Input
    abstract val minSdk: Property<Int>

    /** One line about the version. */
    @get:Input
    abstract val notes: Property<String>

    /** The same line in English; empty when the version came without one. */
    @get:Input
    abstract val notesInEnglish: Property<String>

    /** Whether the version stays in the earlier place: it holds the live of one house (ADR 0059). */
    @get:Input
    abstract val earlyOnly: Property<Boolean>

    /** Where this version's files will be fetched from, without the file's name. */
    @get:Input
    abstract val downloadFrom: Property<String>

    @get:OutputDirectory
    abstract val into: DirectoryProperty

    @TaskAction
    fun write() {
        check(version.get().isNotBlank()) { "A release has a version: -Palbayt.version=0.1.0" }
        check(signed.get()) { "A release is signed: name the key through ALBAYT_KEYSTORE" }
        val built = requireNotNull(loader.get().load(apkFolder.get())) { "No app file was built" }
        val apk = File(built.elements.single().outputFile)
        val folder = into.get().asFile.apply {
            deleteRecursively()
            mkdirs()
        }
        val published = apk.copyTo(File(folder, APP_FILE))
        val release = ReleaseVersion.parse(version.get())
        File(folder, SMALL_FILE).writeText(
            ReleaseFile.write(
                version = release,
                url = "${downloadFrom.get().trimEnd('/')}/v${release.name}/$APP_FILE",
                app = published,
                notes = notes.get(),
                lowestAllowed = ReleaseVersion.parse(lowestAllowed.get()),
                minSdk = minSdk.get(),
                earlyOnly = earlyOnly.get(),
                notesInEnglish = notesInEnglish.get(),
            ),
        )
        logger.lifecycle("البيت ${release.name} (${release.code}): ${published.length()} bytes, in $folder")
    }

    private companion object {
        const val APP_FILE = "albayt.apk"
        const val SMALL_FILE = "latest.json"
    }
}
