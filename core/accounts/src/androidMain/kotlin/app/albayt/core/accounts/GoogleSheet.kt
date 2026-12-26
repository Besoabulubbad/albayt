package app.albayt.core.accounts

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import app.albayt.core.common.Cause
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.SecureRandom

/**
 * Google's own sheet, through Android's Credential Manager
 * (https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation, "Create the button
 * flow"): the app's own button «تابع بحساب Google» asks for it, so it is the button's option
 * (`GetSignInWithGoogleOption`), which also lets a person add a Google account the phone does not have yet.
 *
 * [serverClientId] is the project's web client, which Google's answer is made out for; the build reads it from the
 * app's settings file and it is typed nowhere. The sheet is shown over [front]'s activity.
 *
 * What it can end as, by Android's own list
 * (https://developer.android.com/identity/sign-in/credential-manager-troubleshooting-guide):
 * - the person closed it, or Google did not let it finish ("can also signal that the request was not authorized"):
 *   a closed sheet, and nothing is said, since Google's own page has already said what it had to;
 * - the phone has no Google Play services, or they are off or too old ("no provider dependencies found"): no way
 *   in on this phone;
 * - anything else (no account that can be used, an interruption, an answer that cannot be read): the code cannot
 *   tell which, so it is the unexpected cause. Its kind, never its words, goes to the phone's log.
 */
internal class GoogleSheet(
    private val context: Context,
    private val front: FrontActivity,
    private val serverClientId: String,
    private val said: (String) -> Unit = {},
) : ProviderSheet {

    override suspend fun ask(): SheetAnswer {
        val activity = front.activity ?: return SheetAnswer.Failed(Cause.Unexpected)
        val option = GetSignInWithGoogleOption.Builder(serverClientId).setNonce(nonce()).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            read(CredentialManager.create(activity).getCredential(activity, request))
        } catch (@Suppress("SwallowedException") e: GetCredentialCancellationException) {
            SheetAnswer.Closed
        } catch (@Suppress("SwallowedException") e: GetCredentialProviderConfigurationException) {
            said("the sheet: no provider on this phone")
            SheetAnswer.NoneHere
        } catch (@Suppress("SwallowedException") e: GetCredentialException) {
            said("the sheet: ${e.type}")
            SheetAnswer.Failed(Cause.Unexpected)
        }
    }

    private fun read(response: GetCredentialResponse): SheetAnswer {
        val credential = response.credential
        val googles = GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        if (credential !is CustomCredential || credential.type != googles) {
            said("the sheet: an answer of another kind")
            return SheetAnswer.Failed(Cause.Unexpected)
        }
        return try {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            SheetAnswer.Chosen(google.idToken, google.givenName?.takeIf { it.isNotBlank() })
        } catch (@Suppress("SwallowedException") e: GoogleIdTokenParsingException) {
            said("the sheet: an answer that cannot be read")
            SheetAnswer.Failed(Cause.Unexpected)
        }
    }

    /** "Notify all credential providers that any stored credential session for the given app should be cleared." */
    override suspend fun forget() {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (@Suppress("SwallowedException") e: ClearCredentialException) {
            said("the sheet: its choice could not be cleared")
        }
    }

    /** A fresh random word for each request, which Google writes into its answer. */
    private fun nonce(): String {
        val bytes = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    private companion object {
        const val NONCE_BYTES = 32
    }
}
