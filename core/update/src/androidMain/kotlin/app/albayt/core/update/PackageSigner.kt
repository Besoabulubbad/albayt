package app.albayt.core.update

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File

/**
 * Whether an app file is signed by the same key as the app that is running (ADR 0010): it must be this app's
 * package, and its signing certificates must be exactly this app's. A file with another signer, with none, or that
 * cannot be read is refused.
 */
internal class PackageSigner(private val context: Context) : SameSigner {

    override fun signed(file: File): Boolean {
        val packages = context.packageManager
        val ours = PackageInfoCompat.getSignatures(packages, context.packageName).toSet()
        val theirs = packages.getPackageArchiveInfo(file.absolutePath, signatureFlags()) ?: return false
        return theirs.packageName == context.packageName && ours.isNotEmpty() && signers(theirs) == ours
    }

    /** The certificates that sign an app file. Android reads them under another name before version 9. */
    @Suppress("DEPRECATION")
    private fun signers(file: android.content.pm.PackageInfo): Set<Signature> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = file.signingInfo
            when {
                info == null -> emptySet()
                info.hasMultipleSigners() -> info.apkContentsSigners.orEmpty().toSet()
                // The history runs from the first key to the one that signs today.
                else -> info.signingCertificateHistory.orEmpty().toSet()
            }
        } else {
            file.signatures.orEmpty().toSet()
        }

    companion object {
        /**
         * What Android is asked for, to read who signed an app file. Android 9 has the newer name and reads nothing
         * under it from a file, unless the older one is asked for with it: with the newer alone every file came back
         * with no signer, and was refused (found on an emulator with Android 9, 27 December 2026). The answer is
         * taken from the newer name all the same.
         */
        @Suppress("DEPRECATION")
        fun signatureFlags(android: Int = Build.VERSION.SDK_INT): Int = when {
            android > Build.VERSION_CODES.P -> PackageManager.GET_SIGNING_CERTIFICATES
            android == Build.VERSION_CODES.P ->
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
            else -> PackageManager.GET_SIGNATURES
        }
    }
}
