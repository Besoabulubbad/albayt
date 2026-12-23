package app.albayt

import android.content.Context
import app.albayt.core.update.UpdateSchedule
import app.albayt.core.update.updateModule
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * The app that is handed out as a file (ADR 0010): it updates itself, from the small file at the address the build
 * was given (`albayt.updateFeed`).
 */
internal object Flavor {
    fun modules(context: Context): List<Module> = listOf(updateModule(context.getString(R.string.update_feed)))

    /** The check in the background, about twice a day. */
    fun started(koin: Koin) = koin.get<UpdateSchedule>().start()
}
