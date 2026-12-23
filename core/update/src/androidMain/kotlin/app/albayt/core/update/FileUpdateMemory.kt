package app.albayt.core.update

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppRelease
import kotlinx.coroutines.withContext
import java.io.File

/** The last version the app learned of, kept as its small file in the app's own folder. */
internal class FileUpdateMemory(private val folder: File, private val dispatchers: DispatcherProvider) : UpdateMemory {

    private val file get() = File(folder, NAME)

    override suspend fun known(): AppRelease? = withContext(dispatchers.io) {
        file.takeIf { it.exists() }?.let { ReleaseFile.parse(it.readText()) }
    }

    override suspend fun remember(release: AppRelease) = withContext(dispatchers.io) {
        folder.mkdirs()
        // Written beside and moved into place, so a cut never leaves half a file.
        val beside = File(folder, "$NAME.new")
        beside.writeText(ReleaseFile.write(release))
        check(beside.renameTo(file)) { "The update's small file could not be kept" }
    }

    private companion object {
        const val NAME = "known.json"
    }
}
