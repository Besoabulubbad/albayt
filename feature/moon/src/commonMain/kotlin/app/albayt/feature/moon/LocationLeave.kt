package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.albayt.core.platform.PhonePermission
import app.albayt.core.platform.rememberLocationPermission
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_cities_leave_text
import app.albayt.feature.moon.resources.moon_cities_leave_title
import org.jetbrains.compose.resources.stringResource

/**
 * Asks before the phone asks for the approximate place (design v10, permissions; docs/specs/errors.md, version 7):
 * a small sheet says what it is for. «اسمح» brings the phone's own question; «ليس الآن» asks nothing and changes
 * nothing. Once the phone's question was refused, the sheet has said its piece: a press goes to the question while
 * the phone still shows it, and to its settings after that.
 */
internal class LocationLeave(private val permission: () -> PhonePermission) {
    var asking by mutableStateOf(false)
        private set

    fun ask(refused: Boolean) {
        if (refused) permission().request(orSettings = true) else asking = true
    }

    fun allow() {
        asking = false
        permission().request()
    }

    fun later() {
        asking = false
    }
}

/** [onAnswer] is told what is so after each time the phone was asked. */
@Composable
internal fun rememberLocationLeave(onAnswer: (allowed: Boolean) -> Unit): LocationLeave {
    val permission = rememberLocationPermission(onAnswer)
    return remember(permission) { LocationLeave { permission } }
}

@Composable
internal fun LocationLeaveSheet(leave: LocationLeave, reducedMotion: Boolean) = LeaveSheet(
    asking = leave.asking,
    words = stringResource(Res.string.moon_cities_leave_title) to stringResource(Res.string.moon_cities_leave_text),
    onAllow = leave::allow,
    onLater = leave::later,
    reducedMotion = reducedMotion,
)
