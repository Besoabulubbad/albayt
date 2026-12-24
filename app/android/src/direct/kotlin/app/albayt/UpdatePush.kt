package app.albayt

import android.content.Context
import app.albayt.core.common.DispatcherProvider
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
 * gives this install a random number; the app never reads it, and «ما نحفظه عنك» says so. Nothing is listened to
 * in a build that was not given the app's Firebase settings. The check twice a day stays as the net under this.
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
        CoroutineScope(SupervisorJob() + koin.get<DispatcherProvider>().default).launch {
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

/** Receives the word that a version was published, and hands it to the app's own check. */
class UpdatePushService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        GlobalContext.getOrNull()?.getOrNull<UpdateSchedule>()?.told(message.data)
    }

    override fun onNewToken(token: String) = UpdatePush.listen()
}
