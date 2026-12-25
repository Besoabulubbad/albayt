package app.albayt.buildlogic.radio

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Generates the radio's table for one reciter from his timings (see [RadioTableCodegen]). */
@CacheableTask
abstract class GenerateRadioTableTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val timingsFile: RegularFileProperty

    /** The generated object's name, which is also its file's: `AliJaberTable`. */
    @get:Input
    abstract val tableName: Property<String>

    /** The timings file as the generated source names it: its path in the repository. */
    @get:Input
    abstract val sourcePath: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val packageDir = outputDirectory.get().asFile.resolve(RadioTableCodegen.PACKAGE.replace('.', '/'))
        packageDir.deleteRecursively()
        packageDir.mkdirs()
        val source = RadioTableCodegen.generate(timingsFile.get().asFile.readText(), tableName.get(), sourcePath.get())
        packageDir.resolve("${tableName.get()}.kt").writeText(source)
    }
}
