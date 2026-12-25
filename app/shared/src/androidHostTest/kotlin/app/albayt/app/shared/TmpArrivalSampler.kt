package app.albayt.app.shared

import java.util.concurrent.locks.LockSupport

/** TEMPORARY (not to be merged): samples the main thread's stack while a tag is set, to see where a frame goes. */
internal class TmpArrivalSampler(private val main: Thread) {
    @Volatile var tag: String? = null
    @Volatile private var running = true
    private val inclusive = HashMap<String, HashMap<String, Int>>()
    private val self = HashMap<String, HashMap<String, Int>>()
    private val totals = HashMap<String, Int>()

    private val thread = Thread {
        while (running) {
            val now = tag
            if (now == null) {
                LockSupport.parkNanos(20_000)
                continue
            }
            val stack = main.stackTrace
            if (tag != now || stack.isEmpty()) continue
            synchronized(this) {
                totals.merge(now, 1, Int::plus)
                val keys = HashSet<String>()
                stack.forEach { keys += key(it) }
                val into = inclusive.getOrPut(now) { HashMap() }
                keys.forEach { into.merge(it, 1, Int::plus) }
                self.getOrPut(now) { HashMap() }.merge(key(stack.first()), 1, Int::plus)
            }
            LockSupport.parkNanos(50_000)
        }
    }.apply { isDaemon = true; start() }

    private fun key(frame: StackTraceElement): String {
        val cls = frame.className
        val base = cls.substringBefore('$')
        val owner = cls.substringAfter('$', "").substringBefore('$')
        return if (owner.isNotEmpty() && !owner.first().isDigit()) "$base.$owner" else "$base.${frame.methodName}"
    }

    fun report(): String = synchronized(this) {
        running = false
        buildString {
            totals.keys.sorted().forEach { tag ->
                val total = totals.getValue(tag)
                append("PROFILE $tag: $total samples\n")
                append("  SELF: ")
                append(self.getValue(tag).entries.sortedByDescending { it.value }.take(40)
                    .joinToString("; ") { "${it.key} ${it.value * 100 / total}%" })
                append("\n")
                val all = inclusive.getValue(tag).entries.sortedByDescending { it.value }
                all.filter { it.key.startsWith("app.albayt.") && "ArrivingPageSpeedTest" !in it.key }.take(70)
                    .forEach { append("  APP ${it.value * 100 / total}% ${it.key}\n") }
                all.filter { e -> LIBRARY.any { e.key.startsWith(it) } }.take(70)
                    .forEach { append("  LIB ${it.value * 100 / total}% ${it.key}\n") }
            }
        }
    }

    private companion object {
        val LIBRARY = listOf(
            "org.jetbrains.compose.resources", "org.koin", "androidx.lifecycle", "androidx.navigation3",
            "androidx.compose.ui.text.", "androidx.compose.foundation.text.modifiers.ParagraphLayoutCache.layoutText",
            "android.graphics.Typeface", "android.graphics.fonts", "android.text.",
            "androidx.compose.ui.graphics.vector", "androidx.compose.foundation.lazy.layout.LazyLayoutMeasureScopeImpl",
            "androidx.compose.runtime.Recomposer.runRecomposeAndApplyChanges",
            "androidx.compose.runtime.Recomposer.performRecompose", "androidx.compose.runtime.CompositionImpl.applyChanges",
            "androidx.compose.ui.node.MeasureAndLayoutDelegate.measureAndLayout", "androidx.compose.runtime.CompositionImpl.dispose",
            "androidx.compose.ui.layout.LayoutNodeSubcompositionsState.subcompose", "androidx.compose.animation.AnimatedContentKt",
            "androidx.compose.runtime.saveable", "androidx.savedstate", "kotlinx.coroutines.BuildersKt",
            "androidx.compose.ui.platform.AndroidComposeView.onSemanticsChange", "androidx.compose.ui.semantics",
            "androidx.compose.ui.platform.AndroidComposeViewAccessibilityDelegateCompat", "androidx.compose.ui.contentcapture",
            "androidx.compose.ui.node.NodeChain", "androidx.compose.ui.Modifier", "androidx.compose.ui.ComposedModifier",
            "androidx.compose.foundation.ClickableKt", "androidx.compose.foundation.layout.WindowInsets",
            "androidx.compose.ui.test.AndroidComposeUiTestEnvironment.AndroidComposeUiTestImpl.waitForIdle",
        )
        val NOISE = listOf(
            "java.", "jdk.", "sun.", "kotlin.", "org.junit", "org.robolectric", "org.gradle", "worker.",
            "androidx.compose.runtime.internal.ComposableLambda", "androidx.test", "com.sun",
        )
    }
}
