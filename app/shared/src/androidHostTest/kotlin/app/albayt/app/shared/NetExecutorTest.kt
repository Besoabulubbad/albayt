package app.albayt.app.shared

import android.database.sqlite.SQLiteFullException
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.underTheNet
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** WorkManager's own bookkeeping never ends the app (docs/specs/errors.md, row A3). */
@RunWith(RobolectricTestRunner::class)
class NetExecutorTest {
    private val books = NetExecutor(Executor(Runnable::run))

    @Test
    fun a_write_with_no_room_does_not_end_the_app_and_the_next_task_runs() = underTheNet {
        books.execute { throw SQLiteFullException("database or disk is full") }
        var ran = false
        books.execute { ran = true }
        assertTrue(ran)
    }

    @Test
    fun what_nothing_foresaw_is_handed_to_the_one_place() = expectingFailure { failures ->
        books.execute { throw IllegalStateException("something else") }
        assertEquals(listOf<String?>("something else"), failures.seen.map { it.message })
    }

    @Test
    fun with_no_net_spread_a_test_sees_the_failure() {
        assertFailsWith<SQLiteFullException> { books.execute { throw SQLiteFullException("full") } }
    }
}
