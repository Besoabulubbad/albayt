package app.albayt.core.audio

import android.content.Context
import app.albayt.core.common.NotificationLook
import app.albayt.core.common.NotificationLookOwner

/** The app's look for a notification, or null where the Application does not give one (a test's bare application). */
internal fun Context.notificationLook(): NotificationLook? =
    (applicationContext as? NotificationLookOwner)?.notificationLook
