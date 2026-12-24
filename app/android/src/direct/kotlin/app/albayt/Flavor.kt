package app.albayt

import android.content.Context
import app.albayt.core.update.UpdateSchedule
import app.albayt.core.update.updateModule
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * The app that is handed out as a file (ADR 0010): it updates itself, from the small file at the address the build
 * was given, and from the earlier place too for a person who chose early versions (ADR 0043). A release has the
 * published addresses; a developer's build has none and updates nothing, unless a trial names them
 * (`albayt.updateFeed`, `albayt.updateFeedEarly`).
 */
internal object Flavor {
    fun modules(context: Context): List<Module> {
        val feed = context.getString(R.string.update_feed)
        val early = context.getString(R.string.update_feed_early)
        return if (feed.isBlank()) emptyList() else listOf(updateModule(feed, early))
    }

    /** The check in the background, about twice a day, and the word that a version was published. */
    fun started(context: Context, koin: Koin) {
        val schedule = koin.getOrNull<UpdateSchedule>() ?: return
        schedule.start()
        UpdatePush.follow(context, koin)
    }
}
