package app.albayt.buildlogic.pictures

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Generates the Kotlin source of the profile pictures from `design/v10/brand/avatars` (see [PersonPictureCodegen]).
 */
@CacheableTask
abstract class GeneratePersonPicturesTask : DefaultTask() {

    /** `design/v10/brand/avatars`: `avatars.json`, `light/` and `dark/`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val picturesDirectory: DirectoryProperty

    /** `design/v10/tokens.json`: the six tones are held to it. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tokensFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val pictures = picturesDirectory.get().asFile
        val packageDir = outputDirectory.get().asFile.resolve(PersonPictureCodegen.PACKAGE.replace('.', '/'))
        packageDir.deleteRecursively()
        packageDir.mkdirs()
        packageDir.resolve(PersonPictureCodegen.FILE).writeText(
            PersonPictureCodegen.generate(
                index = pictures.resolve("avatars.json").readText(),
                tokens = tokensFile.get().asFile.readText(),
                light = set(pictures.resolve("light")),
                dark = set(pictures.resolve("dark")),
            ),
        )
    }

    companion object {
        /** Every `.svg` of one theme's folder, by its name without the ending. */
        fun set(folder: File): Map<String, String> =
            folder.listFiles { file -> file.extension == "svg" }.orEmpty().associate { it.nameWithoutExtension to it.readText() }
    }
}
