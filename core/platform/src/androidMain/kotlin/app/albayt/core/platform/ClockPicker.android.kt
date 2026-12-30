package app.albayt.core.platform

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

private const val MINUTES_IN_AN_HOUR = 60

/** Android's own clock dialog, in twelve or twenty-four hours as the phone is set. */
@Composable
actual fun rememberClockPicker(onPicked: (minute: Int) -> Unit): ClockPicker? {
    val context = LocalContext.current
    val picked by rememberUpdatedState(onPicked)
    return remember(context) {
        ClockPicker { minute ->
            TimePickerDialog(
                context,
                { _, hour, inHour -> picked(hour * MINUTES_IN_AN_HOUR + inHour) },
                minute / MINUTES_IN_AN_HOUR,
                minute % MINUTES_IN_AN_HOUR,
                DateFormat.is24HourFormat(context),
            ).show()
        }
    }
}
