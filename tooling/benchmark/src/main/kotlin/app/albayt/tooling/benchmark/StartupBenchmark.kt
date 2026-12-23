package app.albayt.tooling.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * How long the app takes to show its first screen after a cold start, measured from outside the app. The bar is
 * in docs/guides/quality-bar.md ("Cold start"); a number counts only from a real mid-range phone
 * (docs/testing/README.md, "How the device tests are run").
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val benchmark = MacrobenchmarkRule()

    /** As a person meets it after installing from a file: no profile yet beyond what ships in the app. */
    @Test
    fun coldStart() = measure(CompilationMode.DEFAULT)

    /** With nothing compiled ahead: the slowest a start can be, so a regression in start-up work shows clearly. */
    @Test
    fun coldStartWithNothingCompiled() = measure(CompilationMode.None())

    private fun measure(compilation: CompilationMode) = benchmark.measureRepeated(
        packageName = APP,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilation,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }

    private companion object {
        const val APP = "app.albayt"
        const val ITERATIONS = 5
    }
}
