package app.albayt.app.shared

import app.albayt.core.common.net
import java.util.concurrent.Executor
import kotlin.coroutines.EmptyCoroutineContext

/**
 * [executor] with the app's net under each task: a task that throws no longer ends the process (docs/specs/errors.md,
 * row A3). It is what WorkManager keeps its own books on. With the phone full its writes throw there, on a thread of
 * its own that no code of the app can reach, and the app closed under the person's hands (found on an emulator whose
 * storage was filled, 31 December 2026). What it could not write down it asks for again at the app's next start.
 */
internal class NetExecutor(private val executor: Executor) : Executor {
    private val net = net()

    override fun execute(task: Runnable) = executor.execute {
        try {
            task.run()
        } catch (thrown: Exception) {
            net.handleException(EmptyCoroutineContext, thrown)
        }
    }
}
