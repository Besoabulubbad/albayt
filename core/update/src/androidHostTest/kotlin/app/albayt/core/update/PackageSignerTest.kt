package app.albayt.core.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Only an app file signed by the same key as the running app passes (ADR 0010). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PackageSignerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val packages = shadowOf(context.packageManager)
    private val ours = Signature("0a0b0c")
    private val another = Signature("0d0e0f")
    private val file: File = Files.createTempFile("albayt", ".apk").toFile().apply { deleteOnExit() }
    private val signer = PackageSigner(context)

    @Before
    fun installed() {
        packages.installPackage(packageInfo(context.packageName, ours))
    }

    @Test
    fun a_file_signed_by_the_running_apps_key_passes() {
        packages.setPackageArchiveInfo(file.absolutePath, packageInfo(context.packageName, ours))
        assertTrue(signer.signed(file))
    }

    @Test
    fun a_file_signed_by_another_key_is_refused() {
        packages.setPackageArchiveInfo(file.absolutePath, packageInfo(context.packageName, another))
        assertFalse(signer.signed(file))
    }

    @Test
    fun a_file_with_a_second_signer_beside_ours_is_refused() {
        packages.setPackageArchiveInfo(file.absolutePath, packageInfo(context.packageName, ours, another))
        assertFalse(signer.signed(file))
    }

    @Test
    fun another_app_signed_by_our_key_is_refused() {
        packages.setPackageArchiveInfo(file.absolutePath, packageInfo("org.example.other", ours))
        assertFalse(signer.signed(file))
    }

    @Test
    fun a_file_that_is_no_app_file_or_has_no_signer_is_refused() {
        assertFalse(signer.signed(file), "Android cannot read it as an app file")
        packages.setPackageArchiveInfo(file.absolutePath, PackageInfo().apply { packageName = context.packageName })
        assertFalse(signer.signed(file), "it has no signer")
    }

    /** Seen on an emulator: with the newer name alone, Android 9 gives no signer for a file, and no update passes. */
    @Test
    @Suppress("DEPRECATION")
    fun android_9_is_asked_by_both_names() {
        val newer = PackageManager.GET_SIGNING_CERTIFICATES
        val older = PackageManager.GET_SIGNATURES
        assertEquals(
            mapOf(26 to older, 27 to older, 28 to (older or newer), 29 to newer, 37 to newer),
            listOf(26, 27, 28, 29, 37).associateWith(PackageSigner::signatureFlags),
        )
    }

    private fun packageInfo(name: String, vararg signers: Signature) = PackageInfo().apply {
        packageName = name
        signingInfo = Shadow.newInstanceOf(SigningInfo::class.java).also { info ->
            shadowOf(info).setSignatures(signers)
            // A file signed by one key carries that key as its whole history.
            if (signers.size == 1) shadowOf(info).setPastSigningCertificates(signers)
        }
    }
}
