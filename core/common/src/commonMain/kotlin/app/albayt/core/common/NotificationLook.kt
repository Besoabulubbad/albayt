package app.albayt.core.common

/**
 * How the app's notifications look on Android (design v10 N1): the mark as the small icon (a drawable resource),
 * which the system tints, and the brand's accent colour (ARGB). The brand's resources belong to the app's shell,
 * which gives them through its Application, so every module that posts a notification draws the same mark.
 */
class NotificationLook(val smallIcon: Int, val accent: Int)

/** The Android Application, where a notification finds the [NotificationLook]. */
interface NotificationLookOwner {
    val notificationLook: NotificationLook
}
