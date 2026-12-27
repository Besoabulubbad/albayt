package app.albayt

import android.content.Context
import org.koin.core.module.Module

/**
 * The voice, in a `direct` build that was given no voice server, which is every build that is published today: it
 * has none. This file names nothing of the module that holds the voice library, because such a build does not
 * carry it (`app/android/build.gradle.kts`); the build that was given a voice server has the other file
 * (`src/voice`).
 */
internal object VoiceBuild {
    @Suppress("UnusedParameter") // the same shape as the build that has a voice
    fun modules(context: Context): List<Module> = emptyList()
}
