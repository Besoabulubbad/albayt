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

    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        PackageManager.GET_SIGNATURES
    }
}
