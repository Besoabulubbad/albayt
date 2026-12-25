package app.albayt.core.analytics

import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
internal actual fun firstFrame(error: Throwable): String? = error.getStackTrace().firstOrNull()
