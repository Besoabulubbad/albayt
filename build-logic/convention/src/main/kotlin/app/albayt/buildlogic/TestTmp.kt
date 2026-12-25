package app.albayt.buildlogic

import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Internal
import org.gradle.process.CommandLineArgumentProvider

/**
 * Tells a test's JVM where its temporary files go (albayt.kmp.library). The folder is not an input of the test: it
 * differs between working copies, and a kept result must still be reused across them.
 */
class TestTmp(@get:Internal val folder: Provider<Directory>) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("-Djava.io.tmpdir=" + folder.get().asFile.absolutePath)
}
