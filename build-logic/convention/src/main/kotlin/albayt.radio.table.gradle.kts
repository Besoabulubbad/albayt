// Generates the radio's table (for each surah, where its time on air begins in its file and how long it lasts) from
// the reciter's timings, firebase/functions/src/timings/ali-jaber.json, into commonMain (ADR 0052). Applied by
// core:audio only. The timings file itself is never put in the app.
// The generated file lives under build/ and is never committed or edited by hand.
import app.albayt.buildlogic.radio.GenerateRadioTableTask

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

val timings = "firebase/functions/src/timings/ali-jaber.json"

val generateRadioTable by tasks.registering(GenerateRadioTableTask::class) {
    group = "build"
    description = "Generates the radio's table from $timings."
    timingsFile.set(rootProject.layout.projectDirectory.file(timings))
    tableName.set("AliJaberTable")
    sourcePath.set(timings)
    outputDirectory.set(layout.buildDirectory.dir("generated/radioTable/commonMain/kotlin"))
}

kotlin {
    sourceSets {
        commonMain {
            kotlin.srcDir(generateRadioTable.map { it.outputDirectory })
        }
    }
}
