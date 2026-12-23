package app.albayt.core.audio

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

/**
 * How the app's notifications look (design v10 N1): the mark as the small icon, which the system tints, and the
 * brand's accent colour. The brand's resources belong to the app's shell, which gives them through its Application.
 */
class NotificationLook(@param:DrawableRes val smallIcon: Int, @param:ColorInt val accent: Int)

/** The Application, where a notification finds the [NotificationLook]. */
interface NotificationLookOwner {
    val notificationLook: NotificationLook
}

/** The app's look, or null where the Application does not give one (a test's bare application). */
internal fun Context.notificationLook(): NotificationLook? =
    (applicationContext as? NotificationLookOwner)?.notificationLook
