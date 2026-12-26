package app.albayt.core.accounts

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.flowOf
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A build that has no sign-in binds nothing, and the app is then a build with no service, as before
 * (docs/specs/realtime.md, "Where it is bound"): one that was not given the app's Firebase settings, and one whose
 * settings hold no web client for Google's sheet to answer to. Neither is typed anywhere, so neither can be faked
 * here: this module's own tests are such a build.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountsModuleTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun without_the_apps_firebase_settings_or_without_a_web_client_in_them_nothing_is_bound() {
        // Not given the settings file: Firebase never started.
        assertTrue(FirebaseApp.getApps(app).none { it.name == FirebaseApp.DEFAULT_APP_NAME })
        assertNull(accountsModule(app) { flowOf(true) })

        // Given settings that hold no client for the sign-in: Firebase is there, and the sign-in is not.
        val options = FirebaseOptions.Builder()
            .setProjectId(PROJECT).setApplicationId("1:1:android:none").setApiKey("made-up").build()
        FirebaseApp.initializeApp(app, options)
        assertNull(app.webClientId())
        assertNull(accountsModule(app) { flowOf(true) })
    }
}
