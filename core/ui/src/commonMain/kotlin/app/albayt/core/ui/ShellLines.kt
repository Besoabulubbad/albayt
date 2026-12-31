package app.albayt.core.ui

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * What a page that is closing leaves to be said over the page it returns to: a sentence that names what it is about
 * ([NamedLine]). The app's shell listens, and says it as it says a failure no page answered.
 */
object ShellLines {
    private val unsaid =
        MutableSharedFlow<NamedLine>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val said: SharedFlow<NamedLine> = unsaid.asSharedFlow()

    fun say(line: NamedLine) {
        unsaid.tryEmit(line)
    }
}
