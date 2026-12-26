package app.albayt.app.shared

import androidx.compose.ui.test.junit4.ComposeTestRule

/**
 * Waits until [condition] holds, and lets the app go on between its looks. Every wait of a journey for something
 * that is not on the screen goes through here: the player's state, what was counted, what is kept on the device.
 *
 * On a phone the main thread's queue turns by itself. In these tests it turns only when the test turns it, and
 * `waitUntil` alone does not: between two looks it moves Compose's own clock and sleeps. A wait for something on the
 * screen turns the queue by reading the screen. A wait for anything else turns nothing; work that comes back to the
 * main thread from another thread after the last look at the screen then stays in the queue, and the wait runs out
 * however long it is.
 *
 * That is how `DockJourneyTest`'s wait for a recitation's first sound ran out after thirty seconds, once in ten runs
 * on a loaded machine and never on a quiet one (26 December 2026). The player reads the surah's name and the
 * person's «استمع حتى» from the device on another thread and comes back to the main thread to start the sound. On a
 * quiet machine that answer is back before the test's last look at the screen; on a loaded one it arrives after it.
 * In the run that failed the queue held that one task when the wait ran out, every other thread was idle, and the
 * sound started at one turn of the queue.
 */
internal fun ComposeTestRule.until(timeoutMillis: Long, condition: () -> Boolean) = waitUntil(timeoutMillis) {
    waitForIdle()
    condition()
}
