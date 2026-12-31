package app.albayt

import android.content.Context
import app.albayt.core.accounts.AccountPushes
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.domain.AppSettings
import app.albayt.core.update.UpdateSchedule
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.context.GlobalContext

/**
 * The word that a version was published (ADR 0049). When a version is made the newest, one message is sent to
 * every phone that listens: it says "a version is published" and its number, and nothing else. The phone then asks
 * for the small file itself, as its own check does, and tells the person with the update's notification.
 *
 * A phone listens to one subject, and to a second while «النسخ المبكرة» is on. To listen, Firebase's messaging
 * gives this install a random number, and «ما نحفظه عنك» says so. Nothing here reads it: it is read only for a
 * signed-in person who lets the app notify of their account, and given to the service for that alone (ADR 0054,
 * as amended). Nothing is listened to in a build that was not given the app's Firebase settings. The check twice a
 * day stays as the net under this.
 */
internal object UpdatePush {
    const val EVERYONE = "updates"
    const val EARLY = "updates-early"

    /** Whether «النسخ المبكرة» is on, as last read; kept so that a new number listens to the same subjects. */
    @Volatile
    private var early = false

    /** Set going once when the app starts: listens, and follows the switch «النسخ المبكرة». */
    fun follow(context: Context, koin: Koin) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        listen()
        val settings = koin.get<AppSettings>()
        CoroutineScope(SupervisorJob() + koin.get<DispatcherProvider>().default + net()).launch {
            settings.earlyVersions.distinctUntilChanged().collect { on ->
                early = on
                listen()
            }
        }
    }

    /** Said again whenever Firebase gives the install a new number, which forgets what the old one listened to. */
    fun listen() {
        val messaging = FirebaseMessaging.getInstance()
        messaging.subscribeToTopic(EVERYONE)
        if (early) messaging.subscribeToTopic(EARLY) else messaging.unsubscribeFromTopic(EARLY)
    }
}

/**
 * The app's one messaging service. It receives the word that a version was published, and hands it to the app's
 * own check; and, for a signed-in person who lets the app notify, a word about their account (ADR 0054), which it
 * hands to the account's side. The account's side is asked first, and says whether the word was its own: it knows
 * its kinds, and every other word is the update's, as before. The word that the lives' schedule moved, which goes to
 * a subject a phone listens to while somebody is signed in on it, is the account's side's too.
 *
 * The phone is registered with the messaging service by its install's own id (the manifest's
 * `firebase_messaging_installation_id_enabled`), so the service says [onRegistered] where it said [onNewToken]
 * before; a phone whose Google Play services cannot register that way still says the older one. Either way the
 * subjects are listened to again, the update's here and the lives' by the account's side. Only the first carries an
 * address a function can send to, and it is handed on for the account, which gives it to the service only for a
 * signed-in person who lets the app notify.
 */
class UpdatePushService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val koin = GlobalContext.getOrNull() ?: return
        if (koin.getOrNull<AccountPushes>()?.told(message.data) == true) return
        // Messaging names the subject a word was sent to: the one every phone listens to, or the early versions'.
        val everyone = message.from == "/topics/${UpdatePush.EVERYONE}"
        koin.getOrNull<UpdateSchedule>()?.told(message.data, everyone)
    }

    override fun onNewToken(token: String) {
        UpdatePush.listen()
        GlobalContext.getOrNull()?.getOrNull<AccountPushes>()?.renewed()
    }

    override fun onRegistered(installationId: String) {
        UpdatePush.listen()
        GlobalContext.getOrNull()?.getOrNull<AccountPushes>()?.registered(installationId)
    }
}
