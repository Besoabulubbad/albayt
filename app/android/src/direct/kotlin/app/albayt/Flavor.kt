package app.albayt

import android.app.Application
import android.content.Intent
import app.albayt.app.shared.AppEntry
import app.albayt.core.accounts.AccountPage
import app.albayt.core.accounts.accountPageOf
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
 *
 * And it is the app that may hold the voice library (ADR 0058): a build that was given the address of a voice server
 * (`albayt.voiceServer`) carries the library and binds the sound of a room in place of "no voice"; every other build
 * carries nothing of it ([VoiceBuild], which has a file for each). No screen joins a room yet.
 */
internal object Flavor {
    fun modules(context: Application): List<Module> {
        val feed = context.getString(R.string.update_feed)
        val early = context.getString(R.string.update_feed_early)
        val own = context.getString(R.string.update_feed_version)
        val update = if (feed.isBlank()) emptyList() else listOf(updateModule(feed, early, own))
        val accounts = accountsModule(context) { get<AppSettings>().earlyVersions }
        return update + listOfNotNull(accounts) + VoiceBuild.modules(context)
    }

    /**
     * The app was opened by [intent]. A tap on one of the account's notices says which page it was about (ADR 0054):
     * a role given opens حسابي, the person's own request its page, a request to answer the list of them, and a live
     * the person asked to be reminded of opens ذِكر.
     */
    fun opened(intent: Intent?) {
        when (accountPageOf(intent)) {
            AccountPage.Account -> AppEntry.openAccount()
            AccountPage.OwnRequest -> AppEntry.openRecitingRequest()
            AccountPage.RequestsToAnswer -> AppEntry.openRequestsToAnswer()
            AccountPage.Dhikr -> AppEntry.openDhikr()
            null -> Unit
        }
    }

    /** The check in the background, about twice a day, and the word that a version was published. */
    fun started(context: Application, koin: Koin) {
        val schedule = koin.getOrNull<UpdateSchedule>() ?: return
        schedule.start()
        UpdatePush.follow(context, koin)
    }
}
