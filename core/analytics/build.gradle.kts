plugins {
    id("albayt.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Analytics.consent is a StateFlow.
            api(libs.kotlinx.coroutines.core)
            // A problem's kind is one of the nine causes, and what waits to be said is kept apart (KeptApart).
            api(project(":core:common"))
        }
    }
}

// TrackingPlanTest reads the plan; declared, so a cached test result is reused only while the plan is unchanged.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.layout.projectDirectory.file("docs/analytics/tracking-plan.md"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("trackingPlan")
}
