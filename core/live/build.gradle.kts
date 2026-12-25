plugins {
    id("albayt.kmp.library")
}

kotlin {
    // The same rules decide on the phone and where they are believed (ADR 0054), so they are also built for the
    // JVM, and they name no library at all: nothing of Android, of Compose or of Firebase can come in.
    jvm()
}
