package app.albayt.core.accounts

import android.app.Application
import android.util.Log
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.serviceModule
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The same side of the seam as [accountsModule], over the Firebase emulator suite of a developer's own Mac
 * (docs/specs/realtime.md, "The real functions in a developer's build"): the app's own requests, the real functions
 * and the real rules, with nothing of Google's reached. The project is the made-up `demo-albayt`; the suite is at
 * [mac], this Mac as its Android emulator sees it.
 *
 * Google's sheet is the one thing replaced: «تابع بحساب Google» signs in the made-up person [person], by the plain JSON
 * the Authentication emulator takes in place of Google's signed word. The same name is the same account at every start.
 *
 * Only a developer's build asks for it (`app/android/src/directDebug`), so nothing of it is in an app handed out.
 */
fun emulatorAccountsModule(application: Application, mac: String, person: String): Module {
    val front = FrontActivity(application)
    return module {
        single {
            val network = get<NetworkInfo>()
            val connected: suspend () -> Boolean = { network.connected.first() }
            val scope = CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default)
            val functions = "http://$mac:$FUNCTIONS_PORT/$DEMO/${HttpFunctions.REGION}"
            val accounts = AccountsOnFirebase(
                sheet = MadeUpPerson(person),
                signIns = FirebaseSignIns({ auth(application, mac) }, connected, ::said),
                functions = HttpFunctions(get(), functions, connected),
                kept = PhoneKeptSession(application),
                connected = connected,
                early = flowOf(true),
                scope = scope,
                zone = { java.util.TimeZone.getDefault().id },
                sound = get<Voice>().state,
                network = network.connected,
            )
            front.onFront = { scope.launch { accounts.refresh() } }
            Bound(accounts, scope)
        }
        includes(serviceModule { get<Bound>().accounts })
    }
}

/** Firebase's own library for a project that does not exist, pointed at the emulator before it is used. */
private fun auth(application: Application, mac: String): FirebaseAuth {
    val options = FirebaseOptions.Builder().setProjectId(DEMO).setApplicationId("1:1:android:$DEMO").setApiKey(DEMO)
    val firebase = FirebaseApp.getApps(application).firstOrNull { it.name == DEMO }
        ?: FirebaseApp.initializeApp(application, options.build(), DEMO)
    return FirebaseAuth.getInstance(firebase).apply { useEmulator(mac, AUTH_PORT) }
}

private class MadeUpPerson(private val name: String) : ProviderSheet {
    override suspend fun ask(): SheetAnswer {
        val word = buildJsonObject {
            put("sub", "google-$name")
            put("email", "$name@example.com")
            put("email_verified", true)
            put("name", name)
        }
        return SheetAnswer.Chosen(word.toString(), firstName = name)
    }

    override suspend fun forget() = Unit
}

private fun said(words: String) {
    Log.i("albayt", "account: $words")
}

/** `firebase/emulator.json` and `firebase/emulator.sh`. */
private const val DEMO = "demo-albayt"
private const val AUTH_PORT = 9109
private const val FUNCTIONS_PORT = 5101
