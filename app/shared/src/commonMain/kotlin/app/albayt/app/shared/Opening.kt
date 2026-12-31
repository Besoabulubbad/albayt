package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.albayt.core.common.Cause
import app.albayt.core.common.causeOf
import app.albayt.core.common.failureOf
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Look
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.ReaderSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlin.time.Duration.Companion.seconds

/** What the app needs from the device before it draws anything: read, or why it cannot be. */
internal sealed interface Start {
    data class Read(val look: Look, val page: PageTheme) : Start
    data class Stopped(val cause: Cause) : Start
}

/** The app as it opens: [start] is null until the device has answered. */
@Stable
internal class Opening(private val settings: AppSettings, private val reader: ReaderSettings) {
    var start by mutableStateOf<Start?>(null)
        private set

    /** Which try this is: a new one is made by [again]. */
    var tries by mutableIntStateOf(0)
        private set

    fun again() {
        tries++
    }

    /**
     * Follows the look and the page's colour. When they cannot be read at all, the app stops at that, with why. Once
     * they were read, the app goes on as it is through a failure, and follows them again a moment later.
     */
    suspend fun follow() {
        while (true) {
            try {
                combine(settings.look, reader.theme) { look, page -> Start.Read(look, page) }.collect { start = it }
                return
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (unread: Exception) {
                val cause = causeOf(failureOf(unread))
                if (start !is Start.Read) {
                    start = Start.Stopped(cause)
                    return
                }
                delay(AGAIN)
            }
        }
    }

    private companion object {
        val AGAIN = 2.seconds
    }
}

@Composable
internal fun rememberOpening(settings: AppSettings, reader: ReaderSettings): Opening {
    val opening = remember(settings, reader) { Opening(settings, reader) }
    LaunchedEffect(opening, opening.tries) { opening.follow() }
    return opening
}
