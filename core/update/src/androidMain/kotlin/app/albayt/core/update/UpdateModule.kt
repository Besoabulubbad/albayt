package app.albayt.core.update

import android.content.Context
import android.os.Build
import androidx.work.WorkerFactory
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.EarlyVersions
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
 * [feed], and from the one at [early] too while the person has chosen early versions (ADR 0043; blank: there is no
 * earlier place). A version the phone was told of is read at [own], the address of each version's own small file
 * with `{version}` in the place of its name, when the first two do not name it yet (ADR 0049; blank: none). Loaded
 * after the app's modules, it takes the place of the build that does not update itself.
 */
fun updateModule(feed: String, early: String = "", own: String = ""): Module = module {
    single {
        val context = get<Context>()
        val dispatchers = get<DispatcherProvider>()
        val folder = File(context.filesDir, FOLDER)
        val client = HttpClient(OkHttp)
        val file = PhoneAppFile(client, folder, PackageSigner(context), dispatchers)
        val chosen = get<EarlyVersions>()
        // The net under the update's work: what nothing caught does not end the app; the update says that it failed.
        lateinit var updates: SelfUpdates
        val net = net { updates.unexpected() }
        updates = SelfUpdates(
            running = context.runningVersion(),
            ports = UpdatePorts(
                feed = HttpReleaseFeed(client, feed, dispatchers),
                memory = FileUpdateMemory(folder, dispatchers),
                file = file,
                installer = AndroidInstaller(context, file, dispatchers, WayBack(context, get())),
                early = early.takeIf { it.isNotBlank() }
                    ?.let { EarlyPlace(HttpReleaseFeed(client, it, dispatchers), chosen::chosen) },
                own = own.takeIf { it.isNotBlank() }?.let { HttpVersionPlace(client, it, dispatchers) },
            ),
            scope = CoroutineScope(SupervisorJob() + dispatchers.default + net),
            clock = get(),
            android = Build.VERSION.SDK_INT,
        )
        updates
    }
    // The app's screens know it by its contract; the notification's own buttons need the cycle itself.
    single<AppUpdates> { get<SelfUpdates>() }
    single {
        // What the app says by itself follows «تحديثات البيت», for as long as this process lives.
        UpdateNotifications(get(), get()).also {
            it.follow(CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default + net()))
        }
    }
    single { UpdateWorkerFactory(get(), get(), get<SelfUpdates>()::check) } bind WorkerFactory::class
    single { UpdateSchedule(get(), get(), get(), get()) }
}

private const val FOLDER = "update"
