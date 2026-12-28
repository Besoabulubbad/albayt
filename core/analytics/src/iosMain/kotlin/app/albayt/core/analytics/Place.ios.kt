package app.albayt.core.analytics

import kotlin.experimental.ExperimentalNativeApi

/**
 * On the iPhone a trace begins with the making of the error itself, which is the same wherever it is thrown, and each
 * of its lines holds the address the code was loaded at, which is another at each start of the app. Neither says where.
 */
@OptIn(ExperimentalNativeApi::class)
internal actual fun firstFrame(error: Throwable): String? =
    error.getStackTrace().firstOrNull { MAKING !in it }?.replace(ADDRESS, "")

private const val MAKING = "#<init>"

private val ADDRESS = Regex("0x[0-9a-fA-F]+")
