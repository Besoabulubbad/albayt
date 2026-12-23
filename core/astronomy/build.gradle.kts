import java.security.MessageDigest

plugins {
    id("albayt.kmp.library")
    // Builds files/cities.tsv (and countries, regions) from sources/geonames into Compose Resources.
    id("albayt.city.list")
}

kotlin {
    android {
        androidResources {
            // Compose Resources ship as Android assets.
            enable = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // Place, MoonState, SunDay, LunarNight
            api(libs.kotlinx.datetime) // LocalDate, TimeZone in the API
            api(libs.koin.core) // astronomyModule is public
            // Reads the bundled city list on Android and iOS. Resources only: core:astronomy has no UI.
            implementation(libs.compose.components.resources)
            // The Compose compiler, required by the Compose plugin, needs the runtime on the classpath.
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.coroutines.core) // Mutex for the lazily loaded city list
        }
    }
}

// Astronomy Engine is vendored as upstream code (ADR 0017): kept as close to the original as possible, so our style
// rules do not apply to it. Its three marked [albayt] patches are the only changes.
tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    exclude("**/io/github/cosinekitty/**")
}

compose.resources {
    publicResClass = false
    packageOfResClass = "app.albayt.core.astronomy.resources"
}

// Every GeoNames source is listed in sources/geonames/SOURCES.md with its checksum. Fails the build if a file is
// missing, changed, or committed without a line there.
val verifyCitySources = tasks.register("verifyCitySources") {
    group = "verification"
    description = "Checks core/astronomy/sources/geonames against the SHA-256 checksums in its SOURCES.md."
    val sources = layout.projectDirectory.dir("sources/geonames")
    inputs.dir(sources)
    val marker = layout.buildDirectory.file("verifyCitySources/ok")
    outputs.file(marker)
    doLast {
        val dir = sources.asFile
        val listed = Regex("""^\| `([^`]+)` \|.*\| `([0-9a-f]{64})` \|$""", RegexOption.MULTILINE)
            .findAll(dir.resolve("SOURCES.md").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
        val present = dir.listFiles().orEmpty().map { it.name }.filter { it != "SOURCES.md" }.toSet()
        val problems = buildList {
            (present - listed.keys).forEach { add("$it is not listed in SOURCES.md") }
            listed.forEach { (name, expected) ->
                val file = dir.resolve(name)
                if (!file.exists()) {
                    add("$name is listed but missing")
                } else {
                    val actual = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                        .joinToString("") { "%02x".format(it) }
                    if (actual != expected) add("$name changed: expected $expected, found $actual")
                }
            }
        }
        check(problems.isEmpty()) { "City sources do not match SOURCES.md:\n" + problems.joinToString("\n") }
        marker.get().asFile.apply { parentFile.mkdirs() }.writeText("ok")
    }
}

tasks.named("check") { dependsOn(verifyCitySources) }

// CityDirectoryTest reads the generated list; declared, so a cached result is reused only while it is unchanged.
tasks.withType<Test>().configureEach {
    inputs.dir(layout.buildDirectory.dir("generated/cities/composeResources")).withPropertyName("cityList")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    dependsOn("generateCityList")
}
