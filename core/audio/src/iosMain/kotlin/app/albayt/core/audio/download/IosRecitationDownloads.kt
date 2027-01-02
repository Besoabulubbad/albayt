package app.albayt.core.audio.download

import app.albayt.core.audio.RecitationDownloaders
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/** In Application Support/recitation, excluded from iCloud and device backups. */
@OptIn(ExperimentalForeignApi::class)
internal class IosRecitationStorage : RecitationStorage {

    private val files = NSFileManager.defaultManager

    override val directory: String by lazy {
        val base = files.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, create = true, null)
        val path = checkNotNull(base?.path) { "No Application Support directory" } + "/recitation"
        files.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
        NSURL.fileURLWithPath(path).setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
        path
    }

    override fun freeBytes(): Long {
        val size = files.attributesOfFileSystemForPath(directory, null)?.get(NSFileSystemFreeSize) as? NSNumber
        return size?.longLongValue ?: Long.MAX_VALUE
    }
}

/**
 * On iOS the queue runs while the app is open and carries on at its next launch, like the page fonts
 * (`IosFontScheduler`): a background `URLSession` comes before iOS is distributed (ADR 0010).
 */
internal class IosRecitationScheduler(
    private val downloaders: RecitationDownloaders,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : RecitationDownloadScheduler {

    private var job: Job? = null

    override fun start(allowMobileData: Boolean) {
        job?.cancel()
        job = scope.launch { downloaders.run { it.run() } }
    }

    override fun stop() {
        job?.cancel()
        job = null
    }
}
