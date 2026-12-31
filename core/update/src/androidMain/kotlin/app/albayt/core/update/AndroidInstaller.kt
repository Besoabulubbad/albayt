package app.albayt.core.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.IntentCompat
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Android's own installer (ADR 0010): the checked file is written into an install session, and Android asks the
 * person before it replaces the app. Nothing is installed without that question.
 */
internal class AndroidInstaller(
    private val context: Context,
    private val file: PhoneAppFile,
    private val dispatchers: DispatcherProvider,
    private val wayBack: WayBack,
    /** The room Android has for its own copy of the file. */
    private val free: () -> Long = { Environment.getDataDirectory().usableSpace },
) : Installer {

    private val installer get() = context.packageManager.packageInstaller

    override fun allowed(): Boolean = context.packageManager.canRequestPackageInstalls()

    override fun after(): AfterInstall = wayBack.after()

    override fun openPermission() {
        val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        context.startActivity(settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override suspend fun install(release: AppRelease): InstallEnd = withContext(dispatchers.io) {
        val apk = file.checked(release)
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
        }
        val id = try {
            installer.createSession(params)
        } catch (_: IOException) {
            return@withContext notHandedOver(release)
        }
        val answer = InstallAnswers.expect(id)
        val ended = SessionEnded(id)
        installer.registerSessionCallback(ended, Handler(Looper.getMainLooper()))
        var answered = false
        try {
            handOver(id, apk)
            val status = answer.await()
            answered = true
            end(status)
        } catch (_: IOException) {
            // Android copies the file into its own storage first; that is where a full phone shows.
            notHandedOver(release)
        } finally {
            installer.unregisterSessionCallback(ended)
            InstallAnswers.forget(id)
            // Not answered: the hand-over was cut, or the person tapped «ثبّت» again. The session is taken back.
            if (!answered) takeBack(id)
        }
    }

    /**
     * Android ending the session [id] without success, heard from the installer itself. Its answer normally comes
     * first and says why; should it not come (the question was closed in a way that sends none), the wait still
     * ends, as an install the person did not go through with. Nobody is left looking at an install that is over.
     */
    private class SessionEnded(private val id: Int) : PackageInstaller.SessionCallback() {
        override fun onCreated(sessionId: Int) = Unit
        override fun onBadgingChanged(sessionId: Int) = Unit
        override fun onActiveChanged(sessionId: Int, active: Boolean) = Unit
        override fun onProgressChanged(sessionId: Int, progress: Float) = Unit
        override fun onFinished(sessionId: Int, success: Boolean) {
            if (sessionId != id || success) return
            // The answer that says why is given a moment to arrive first.
            Handler(Looper.getMainLooper()).postDelayed(
                { InstallAnswers.answer(id, PackageInstaller.STATUS_FAILURE_ABORTED) },
                ANSWER_GRACE_MS,
            )
        }
    }

    private fun takeBack(id: Int) {
        try {
            installer.abandonSession(id)
        } catch (_: SecurityException) {
            // Android has already ended this session: there is nothing left to take back.
        }
    }

    private fun handOver(id: Int, apk: File) {
        installer.openSession(id).use { session ->
            session.openWrite(apk.name, 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val answer = Intent(context, InstallAnswerReceiver::class.java).setPackage(context.packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            session.commit(PendingIntent.getBroadcast(context, id, answer, flags).intentSender)
        }
    }

    /** The file could not be given to Android: for want of room when the phone has none for a copy, else unforeseen. */
    private fun notHandedOver(release: AppRelease): InstallEnd =
        if (free() < release.size) InstallEnd.NoSpace else InstallEnd.NotHandedOver

    private fun end(status: Int): InstallEnd = when (status) {
        PackageInstaller.STATUS_FAILURE_STORAGE -> InstallEnd.NoSpace
        // A device policy or a service that checks app files stopped it (Android's own words for this answer).
        PackageInstaller.STATUS_FAILURE_BLOCKED -> InstallEnd.Blocked
        // Not an app file Android can put in this app's place.
        PackageInstaller.STATUS_FAILURE_INVALID,
        PackageInstaller.STATUS_FAILURE_CONFLICT,
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
        -> InstallEnd.Refused
        // The person said no, or Android gave up without saying more: the file is good, and stays.
        else -> InstallEnd.Declined
    }
}

/** How long Android's own answer is waited for after it ended a session, before the end is taken as it stands. */
private const val ANSWER_GRACE_MS = 2_000L

/** The answers Android's installer sends back, each to the hand-over that waits for it. */
internal object InstallAnswers {
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<Int>>()

    fun expect(session: Int): CompletableDeferred<Int> = CompletableDeferred<Int>().also { waiting[session] = it }

    fun forget(session: Int) {
        waiting.remove(session)
    }

    fun answer(session: Int, status: Int) {
        waiting[session]?.complete(status)
    }
}

/** Android's answer to an install: when it wants the person's leave, its own question is shown. */
class InstallAnswerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val question = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java) ?: return
            context.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            InstallAnswers.answer(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, NO_SESSION), status)
        }
    }

    private companion object {
        const val NO_SESSION = -1
    }
}
