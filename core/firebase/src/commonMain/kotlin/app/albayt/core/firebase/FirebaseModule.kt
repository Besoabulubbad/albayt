package app.albayt.core.firebase

import org.koin.core.module.Module

/**
 * The one seam over Firebase (ADR 0048): where the app's usage counts and crash reports go. It gives the
 * `AnalyticsSink` that `core:analytics` sends through, and nothing else in the app touches Firebase.
 *
 * On Android it is Firebase Analytics and Crashlytics, when the build was given the app's Firebase settings and is
 * not a developer's build; otherwise, and on the iPhone until its turn, it sends nothing.
 */
expect val firebaseModule: Module
