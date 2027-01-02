package app.albayt.core.clip

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.MadeClip
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

internal actual val clipPlatformModule: Module = module {
    single<ClipStorage> { AndroidClipStorage(get()) }
    single<ClipMaker> { AndroidClipMaker(get(), get()) }
    single<ClipOut> { AndroidClipOut(get(), get()) }
    factory<ClipVoice> { AndroidClipVoice(get()) }
}

/** In the app's cache: the phone may empty it, and it is in no backup. */
internal class AndroidClipStorage(context: Context) : ClipStorage {
    private val folder = File(context.cacheDir, CLIPS)

    override val directory: String get() = folder.path

    override fun freeBytes(): Long = folder.apply { mkdirs() }.usableSpace
}

/** What another app reads a clip through: a class of our own, so that no library's provider takes its place. */
class ClipFiles : FileProvider()

internal class AndroidClipOut(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
) : ClipOut {

    /** Before Android 10 an app needs leave to write among all of the person's files. It is not asked for. */
    override val saves: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    override suspend fun save(clip: MadeClip): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingApp {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) throw AppFailure(AppError.PermissionDenied)
            keep(File(clip.path))
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun keep(clip: File) {
        val about = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, clip.name)
            put(MediaStore.Video.Media.MIME_TYPE, TYPE)
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Albayt")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val files = context.contentResolver
        val file = checkNotNull(files.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, about))
        var whole = false
        try {
            checkNotNull(files.openOutputStream(file)).use { out -> clip.inputStream().use { it.copyTo(out) } }
            files.update(file, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            whole = true
        } finally {
            // A clip that was cut short is not left among the person's own.
            if (!whole) files.delete(file, null, null)
        }
    }

    override fun share(clip: MadeClip) {
        val address = FileProvider.getUriForFile(context, context.packageName + ".clips", File(clip.path))
        val send = Intent(Intent.ACTION_SEND).apply {
            type = TYPE
            putExtra(Intent.EXTRA_STREAM, address)
            // The sheet shows the clip's own picture by this, and the app that is chosen may read it.
            clipData = android.content.ClipData.newRawUri(null, address)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private companion object {
        const val TYPE = "video/mp4"
    }
}

/** The folder of clips in the cache: `sound` holds the recitation's parts, `made` the finished clips. */
internal const val CLIPS = "clips"
