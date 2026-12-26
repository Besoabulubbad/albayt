plugins {
    id("albayt.kmp.library")
}

kotlin {
    // The same rules decide on the phone and where they are believed (ADR 0054), so they are also built for the
    // JVM, and they name no library at all: nothing of Android, of Compose or of Firebase can come in.
    jvm()

    // Where they are believed is a Cloud Function, which runs on Node (docs/research/accounts-on-firebase-emulator.md):
    // the rules are compiled to JavaScript, and every test of this module also runs on Node. `:firebase:rules` is what
    // the functions import.
    js {
        nodejs {
            // The longest tests walk thousands of sequences. Mocha gives a test two seconds unless it is told.
            testTask { useMocha { timeout = "5m" } }
        }
    }
}
