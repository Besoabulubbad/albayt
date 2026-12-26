package app.albayt

import android.app.Application
import app.albayt.core.accounts.accountsModule
import app.albayt.core.domain.AppSettings
import app.albayt.core.update.UpdateSchedule
import app.albayt.core.update.updateModule
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * The app that is handed out as a file (ADR 0010): it updates itself, from the small file at the address the build
 * was given, and from the earlier place too for a person who chose early versions (ADR 0043). A release has the
 * published addresses; a developer's build has none and updates nothing, unless a trial names them
 * (`albayt.updateFeed`, `albayt.updateFeedEarly`).
 *
 * It is also the app a person can sign in to, while the sign-in is being tried (ADR 0057;
 * docs/specs/screens/account.md, "Who is offered the way in"): the session, the person's own account, and roles with
 * the owner's page on Firebase take the place of "no service", in a build that was given the app's Firebase settings
 * with the sign-in's client in them. The way in is offered only to a person who turned «النسخ المبكرة» on, and that
 * switch is this app's alone.
 */
internal object Flavor {
    fun modules(context: Application): List<Module> {
        val feed = context.getString(R.string.update_feed)
        val early = context.getString(R.string.update_feed_early)
        val update = if (feed.isBlank()) emptyList() else listOf(updateModule(feed, early))
        return update + listOfNotNull(accountsModule(context) { get<AppSettings>().earlyVersions })
    }

    /** The check in the background, about twice a day, and the word that a version was published. */
    fun started(context: Application, koin: Koin) {
        val schedule = koin.getOrNull<UpdateSchedule>() ?: return
        schedule.start()
        UpdatePush.follow(context, koin)
    }
}
