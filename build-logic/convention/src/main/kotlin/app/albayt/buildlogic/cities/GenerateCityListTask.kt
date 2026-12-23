package app.albayt.buildlogic.cities

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Writes `files/cities.tsv`, `countries.tsv`, `regions.tsv` and `zones.tsv` under [outputDirectory] (Compose Resources). */
@CacheableTask
abstract class GenerateCityListTask : DefaultTask() {

    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val output = CityListBuilder.build(sources.get().asFile)
        val files = outputDirectory.get().asFile.resolve("files").apply { mkdirs() }
        files.resolve("cities.tsv").writeText(output.cities)
        files.resolve("countries.tsv").writeText(output.countries)
        files.resolve("regions.tsv").writeText(output.regions)
        files.resolve("zones.tsv").writeText(output.zones)
        logger.lifecycle("City list: ${output.cityCount} cities")
    }
}
