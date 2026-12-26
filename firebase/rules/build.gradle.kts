// The live's shared rules as the functions import them: `:core:live` compiled to JavaScript for Node, behind a
// handful of exported functions that speak text and numbers (docs/research/accounts-on-firebase-emulator.md, step 1).
// It names no library: the JSON at its edge is JavaScript's own.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    id("albayt.detekt")
    // Not the dependency analyser: it reads JVM classes, and this module has none. It called `:core:live` unused.
}

kotlin {
    js {
        outputModuleName = "albayt-rules"
        nodejs {
            testTask { useMocha { timeout = "5m" } }
        }
        // The functions are ES modules (`"type": "module"` in firebase/functions/package.json).
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":core:live"))
        }
        jsTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// `./gradlew :firebase:rules:toFunctions` puts the built package where the functions import it from. The folder is
// made by the build and is not committed.
tasks.register<Sync>("toFunctions") {
    from(tasks.named("jsNodeProductionLibraryDistribution"))
    into(rootProject.layout.projectDirectory.dir("firebase/functions/rules"))
}
