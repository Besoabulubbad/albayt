package app.albayt.core.quran

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
actual abstract class PlatformTest actual constructor()

internal actual fun newTestStorage(): QuranStorage =
    AndroidQuranStorage(RuntimeEnvironment.getApplication(), TestStorages.next())

/**
 * Where the tests install the Quran database. Each storage holds a copy of it, megabytes each, so they share one
 * folder that is removed when the tests' process ends: left behind, thousands of runs once filled a disk with
 * forty gigabytes of them (found 24 December 2026).
 */
private object TestStorages {
    private val room: File = Files.createTempDirectory("quran-test").toFile().also { folder ->
        Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
    }
    private val made = AtomicInteger()

    fun next(): File = File(room, made.incrementAndGet().toString()).apply { mkdirs() }
}
