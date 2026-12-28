// The rules of the tracking as the program on the Mac imports them: `:core:tracking` compiled to JavaScript for Node,
// behind one exported class that speaks text and numbers (docs/specs/realtime.md, "The program that hears the
// reciter"). It names no library: the JSON at its edge is JavaScript's own.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    id("albayt.detekt")
    // Not the dependency analyser: it reads JVM classes, and this module has none (as `:firebase:rules`).
}

kotlin {
    js {
        outputModuleName = "albayt-tracking"
        nodejs()
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":core:tracking"))
            implementation(project(":core:live"))
        }
        jsTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// `./gradlew :server:rules:toServer` puts the built package where the program imports it from. The folder is made by
// the build and is not committed.
tasks.register<Sync>("toServer") {
    from(tasks.named("jsNodeProductionLibraryDistribution"))
    into(rootProject.layout.projectDirectory.dir("server/tracking"))
}
