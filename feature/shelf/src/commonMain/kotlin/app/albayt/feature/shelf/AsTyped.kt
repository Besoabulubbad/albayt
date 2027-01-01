package app.albayt.feature.shelf

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Words kept as they are typed (docs/specs/screens.md, "Notes"): there is no save button. What is typed is kept
 * [AFTER] a key, and a key that comes while a keeping waits is kept with it, so what is on the screen is never older
 * on the device than that wait. [start] begins work that ends with the page, and [keep] keeps what the field holds.
 */
internal class AsTyped(private val start: (suspend () -> Unit) -> Job, private val keep: suspend () -> Unit) {

    /** The keeping that waits its moment after a key; null while none waits. */
    private var waiting: Job? = null

    /** Whether the person typed in this visit: until then what is on the device is not touched. */
    var typed = false
        private set

    fun typed() {
        typed = true
        if (waiting != null) return
        waiting = start {
            delay(AFTER)
            waiting = null
            keep()
        }
    }

    /** Whatever waits is kept now, without its wait. */
    fun atOnce() {
        if (!typed) return
        drop()
        start { keep() }
    }

    /** What waited to be kept is not kept. */
    fun drop() {
        waiting?.cancel()
        waiting = null
    }

    /** As if nothing had been typed: what the field held is kept or gone. */
    fun forget() {
        drop()
        typed = false
    }

    companion object {
        /** How long after a key what is typed is kept on the device. */
        val AFTER: Duration = 500.milliseconds
    }
}
