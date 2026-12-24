package app.albayt.core.quran.font

import java.io.File

/**
 * A test's temporary folder is removed when the tests' process ends, so that thousands of runs leave nothing behind
 * on the developer's disk.
 */
internal fun File.goesWithTheTests(): File = also { folder ->
    Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
}
