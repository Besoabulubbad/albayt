package app.albayt.core.update

import android.content.Context
import android.os.Build
import androidx.work.WorkerFactory
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.runningVersion
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import java.io.File

/**
 * Koin module for the app that is handed out as a file (ADR 0010): its own update, read from the small file at
 * [feed]. Loaded after the app's modules, it takes the place of the build that does not update itself.
 */
fun updateModule(feed: String): Module = module {
    single<AppUpdates> {
        val context = get<Context>()
        val dispatchers = get<DispatcherProvider>()
        val folder = File(context.filesDir, FOLDER)
        val client = HttpClient(OkHttp)
        val file = PhoneAppFile(client, folder, PackageSigner(context), dispatchers)
        SelfUpdates(
            running = context.runningVersion(),
            ports = UpdatePorts(
                feed = HttpReleaseFeed(client, feed, dispatchers),
                memory = FileUpdateMemory(folder, dispatchers),
                file = file,
                installer = AndroidInstaller(context, file, dispatchers),
            ),
            scope = CoroutineScope(SupervisorJob() + dispatchers.default),
            clock = get(),
            android = Build.VERSION.SDK_INT,
        )
    }
    single { UpdateNotifications(get()) }
    single { UpdateWorkerFactory(get(), get()) } bind WorkerFactory::class
    single { UpdateSchedule(get(), get()) }
}

private const val FOLDER = "update"
