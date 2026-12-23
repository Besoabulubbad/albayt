package app.albayt

import android.content.Context
import app.albayt.core.update.UpdateSchedule
import app.albayt.core.update.updateModule
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * The app that is handed out as a file (ADR 0010): it updates itself, from the small file at the address the build
 * was given. A release has the published address; a developer's build has none and updates nothing, unless a
 * trial names one (`albayt.updateFeed`).
 */
internal object Flavor {
    fun modules(context: Context): List<Module> {
        val feed = context.getString(R.string.update_feed)
        return if (feed.isBlank()) emptyList() else listOf(updateModule(feed))
    }

    /** The check in the background, about twice a day. */
    fun started(koin: Koin) {
        koin.getOrNull<UpdateSchedule>()?.start()
    }
}
