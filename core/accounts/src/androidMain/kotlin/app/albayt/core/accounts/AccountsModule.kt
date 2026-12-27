package app.albayt.core.accounts

import android.app.Application
import android.content.Context
import android.util.Log
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.serviceModule
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module

/**
 * The session, the person's own account, and roles with the owner's page on Firebase, in place of "no service"
 * (docs/specs/realtime.md, "What is bound"; ADR 0054, ADR 0057). It is given after the app's own modules, by the
 * build that has the service.
 *
 * **Null when this build has no sign-in,** and the app is then bound to nothing, as before: a build that was not
 * given the app's Firebase settings, or whose settings hold no web client for Google's sheet to answer to. Neither
 * is typed anywhere: the project's id and the client's id are read from what the build made of the settings file.
 *
 * [early] is whether the person asked for the app's early versions: the way in is offered to them alone, while the
 * sign-in is being tried (docs/specs/screens/account.md, "Who is offered the way in").
 *
 * With it the app's messaging service is given [AccountPushes]: where a word that arrives, and the phone's address
 * at the messaging service, are handed in (docs/specs/realtime.md, "A phone is told").
 *
 * It is called once, as the app starts, so that the activity in front is known from the first one.
 */
fun accountsModule(application: Application, early: Scope.() -> Flow<Boolean>): Module? {
    val firebase = FirebaseApp.getApps(application).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
    val project = firebase?.options?.projectId
    val client = application.webClientId()
    if (firebase == null || project.isNullOrBlank() || client == null) return null
    val front = FrontActivity(application)
    return module {
        single {
            val network = get<NetworkInfo>()
            val connected: suspend () -> Boolean = { network.connected.first() }
            val scope = CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default)
            val accounts = AccountsOnFirebase(
                sheet = GoogleSheet(application, front, client, ::said),
                signIns = FirebaseSignIns({ FirebaseAuth.getInstance(firebase) }, connected, ::said),
                functions = HttpFunctions(get(), HttpFunctions.addressOf(project), connected, said = ::said),
                kept = PhoneKeptSession(application),
                connected = connected,
                early = early(),
                scope = scope,
                // A phone is told of its person's account: its address at the messaging service, its own
                // notifications, its clock.
                telling = Telling(
                    address = MessagingAddress(
                        { FirebaseMessaging.getInstance() },
                        { FirebaseInstallations.getInstance(firebase) },
                        connected,
                        ::said,
                    ),
                    board = AccountNoticeBoard(application),
                    now = System::currentTimeMillis,
                ),
                // The phone's own time zone, by its name: a live is set for an hour where its reciter is.
                zone = { java.util.TimeZone.getDefault().id },
                // The room of the voice server this phone is in: its word is the number of a live's state. A build
                // with no voice is in none.
                sound = get<Voice>().state,
                network = network.connected,
                // The service says that the lives' schedule moved, on a subject the phone listens to while somebody
                // is signed in; an app that is in front then asks for it at once.
                hearing = Hearing(MessagingSubject({ FirebaseMessaging.getInstance() }, ::said), { front.inFront }),
            )
            front.onFront = { scope.launch { accounts.refresh() } }
            Bound(accounts, scope)
        }
        single<AccountPushes> { get<Bound>().pushes }
        includes(serviceModule { get<Bound>().accounts })
    }
}

/** The one side of the seam this build binds, with what the app's messaging service is handed of it. */
internal class Bound(val accounts: AccountsOnFirebase, scope: CoroutineScope) {
    val pushes: AccountPushes = object : AccountPushes {
        override fun told(data: Map<String, String>): Boolean = accounts.told(data)

        override fun registered(address: String) {
            scope.launch { accounts.registered(address) }
        }

        override fun renewed() {
            scope.launch { accounts.renewed() }
        }
    }
}

/**
 * The web client's id as the Google services plugin wrote it into the app from the settings file
 * (`default_web_client_id`). It is looked up by its name because a settings file with no such client makes no such
 * resource, and the app must still build.
 */
internal fun Context.webClientId(): String? {
    @Suppress("DiscouragedApi") // by name on purpose: the resource exists only when the settings file holds a client
    val id = resources.getIdentifier(WEB_CLIENT, "string", packageName)
    return if (id == 0) null else getString(id).takeIf { it.isNotBlank() }
}

/** Said in the phone's own log, by kind and with no word of a person, so that a trial can see what happened. */
private fun said(words: String) {
    Log.i(TAG, "account: $words")
}

private const val WEB_CLIENT = "default_web_client_id"
private const val TAG = "albayt"
