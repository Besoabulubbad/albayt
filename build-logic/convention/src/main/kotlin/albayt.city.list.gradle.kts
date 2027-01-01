// Builds the offline city list from core/astronomy/sources/geonames into Compose Resources, so the app reads it as
// `files/cities.tsv` (and countries.tsv, regions.tsv) on Android and iOS, with the stars beside it (`files/stars.tsv`,
// from core/astronomy/sources/stars). Applied by core:astronomy only.
import app.albayt.buildlogic.cities.GenerateCityListTask

plugins {
    id("org.jetbrains.compose")
    // Required with the Compose plugin; core:astronomy declares no composables.
    id("org.jetbrains.kotlin.plugin.compose")
}

val generateCityList = tasks.register("generateCityList", GenerateCityListTask::class) {
    group = "build"
    description = "Builds the offline city list from core/astronomy/sources/geonames."
    sources.set(project.layout.projectDirectory.dir("sources/geonames"))
    outputDirectory.set(project.layout.buildDirectory.dir("generated/cities/composeResources"))
}

// Compose Resources take one directory for a source set: the city list and the stars are brought together in it.
val bundleSkyFiles = tasks.register("bundleSkyFiles", Sync::class) {
    group = "build"
    description = "Brings the city list and the stars together for Compose Resources."
    from(generateCityList.flatMap { it.outputDirectory })
    from(project.layout.projectDirectory.file("sources/stars/stars.tsv")) { into("files") }
    into(project.layout.buildDirectory.dir("generated/sky/composeResources"))
}

compose.resources {
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = project.layout.dir(bundleSkyFiles.map { it.destinationDir }),
    )
}
