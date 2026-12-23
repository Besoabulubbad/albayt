package app.albayt.core.update

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppRelease
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The last version the app learned of, kept as its small file in the app's own folder. An empty file beside it marks
 * a version heard of only in the earlier place (ADR 0043).
 */
internal class FileUpdateMemory(private val folder: File, private val dispatchers: DispatcherProvider) : UpdateMemory {

    private val file get() = File(folder, NAME)
    private val marker get() = File(folder, EARLY)

    override suspend fun known(): AppRelease? = withContext(dispatchers.io) {
        file.takeIf { it.exists() }?.let { ReleaseFile.parse(it.readText()) }
    }

    override suspend fun early(): Boolean = withContext(dispatchers.io) { marker.exists() }

    override suspend fun remember(release: AppRelease, early: Boolean) = withContext(dispatchers.io) {
        folder.mkdirs()
        // Written beside and moved into place, so a cut never leaves half a file.
        val beside = File(folder, "$NAME.new")
        beside.writeText(ReleaseFile.write(release))
        check(beside.renameTo(file)) { "The update's small file could not be kept" }
        if (early) marker.createNewFile() else marker.delete()
        Unit
    }

    override suspend fun forget() = withContext(dispatchers.io) {
        file.delete()
        marker.delete()
        Unit
    }

    private companion object {
        const val NAME = "known.json"
        const val EARLY = "known.early"
    }
}
