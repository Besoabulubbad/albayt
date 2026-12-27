package app.albayt.core.platform

import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

/**
 * A call, by the mode the phone puts its sound in: ringing, a telephone's call, or a call of an app ("in
 * communication"). The app itself plays and speaks in the ordinary mode (docs/specs/realtime.md, "The Android side"),
 * so any other is somebody else's. Android tells of a change since 12; before it the phone is looked at twice a second,
 * and only while somebody asks.
 */
internal class AndroidPhoneCalls(private val context: Context) : PhoneCalls {
    override val calling: Flow<Boolean>
        get() {
            val audio = context.getSystemService(AudioManager::class.java)
            val modes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) audio.told() else audio.lookedAt()
            return modes.distinctUntilChanged()
        }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun AudioManager.told(): Flow<Boolean> = callbackFlow {
        val listener = AudioManager.OnModeChangedListener { mode -> trySend(isACall(mode)) }
        addOnModeChangedListener({ it.run() }, listener)
        trySend(isACall(mode))
        awaitClose { removeOnModeChangedListener(listener) }
    }

    private fun AudioManager.lookedAt(): Flow<Boolean> = flow {
        while (true) {
            emit(isACall(mode))
            delay(LOOKS_EVERY)
        }
    }

    internal companion object {
        private val LOOKS_EVERY = 500.milliseconds

        /** Whether a phone whose sound is in this [mode] is being called or is in a call. */
        fun isACall(mode: Int): Boolean = mode != AudioManager.MODE_NORMAL && mode != AudioManager.MODE_INVALID
    }
}
