package app.qurancommunity.core.audio.download

import android.content.Context
import java.io.File

/** In `noBackupFilesDir/recitation`: private to the app, and too large for a backup. */
internal class AndroidRecitationStorage(context: Context) : RecitationStorage {
    private val folder = File(context.noBackupFilesDir, "recitation")

    override val directory: String get() = folder.path

    override fun freeBytes(): Long = folder.apply { mkdirs() }.usableSpace
}
