// Builds the offline city list from core/astronomy/sources/geonames into Compose Resources, so the app reads it as
// `files/cities.tsv` (and countries.tsv, regions.tsv) on Android and iOS. Applied by core:astronomy only.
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

compose.resources {
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = generateCityList.flatMap { it.outputDirectory },
    )
}
