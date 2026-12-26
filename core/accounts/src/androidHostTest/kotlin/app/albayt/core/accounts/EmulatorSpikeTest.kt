package app.albayt.core.accounts

import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.SignInProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorSpikeTest {

    @Before
    fun onlyWithTheEmulators() = assumeTrue(System.getProperty("albayt.accountsEmulator") == "true")

    @Test
    fun a_sign_in_reaches_the_emulator() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val options = FirebaseOptions.Builder()
            .setProjectId("demo-albayt").setApplicationId("1:1:android:1").setApiKey("made-up").build()
        val firebase = FirebaseApp.initializeApp(context, options, "spike")
        val auth = FirebaseAuth.getInstance(firebase).apply { useEmulator("127.0.0.1", 9109) }
        val sheet = object : ProviderSheet {
            override suspend fun ask() = SheetAnswer.Chosen(
                """{"sub":"spike-1","email":"spike@example.com","email_verified":true,"name":"Spike One"}""",
                "Spike",
            )
            override suspend fun forget() = Unit
        }
        val accounts = AccountsOnFirebase(
            sheet = sheet,
            signIns = FirebaseSignIns({ auth }, { true }, ::println),
            functions = HttpFunctions(HttpClient(OkHttp), "http://127.0.0.1:5101/demo-albayt/europe-west1", { true }, said = ::println),
            kept = PhoneKeptSession(context, "spike"),
            connected = { true },
            early = MutableStateFlow(true),
            scope = backgroundScope,
        )
        testScheduler.runCurrent()
        val answer = accounts.session.signIn(SignInProvider.Google)
        println("SPIKE: $answer")
        assertTrue(assertIs<Answer.Done<*>>(answer).value.toString().contains("number"))
    }
}
