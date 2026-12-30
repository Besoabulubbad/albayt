package app.albayt.core.platform

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberExactAlarmLeave(): ExactAlarmLeave {
    val context = LocalContext.current
    var given by remember { mutableStateOf(mayBeExact(context)) }
    // Back from the phone's settings: read the answer again.
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        given = mayBeExact(context)
    }
    return remember(given, settings) {
        ExactAlarmLeave(given) {
            try {
                settings.launch(exactAlarmSettings(context))
            } catch (_: ActivityNotFoundException) {
                // A phone with no such page: the app's own page of the phone's settings has it.
                runCatching { settings.launch(appSettings(context)) }
            }
        }
    }
}

private fun mayBeExact(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

/** The phone's own page «المنبّهات والتذكيرات» for this app. */
private fun exactAlarmSettings(context: Context): Intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
} else {
    appSettings(context)
}

private fun appSettings(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
