# Tech stack

Every library and tool, the version we intend to pin, and where it was checked. **Checked 2026-11-26** against Maven Central and Google Maven metadata (latest stable releases; pre-releases noted). **Upgraded 2026-12-23** (owner): Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4, AGP 9.5.3 and the libraries that follow them. Sojourn's stack was verified on 2026-11-15/16 and is reused where it still holds. Versions are pinned in `gradle/libs.versions.toml` in Phase 1; Renovate keeps them current. Rules: stable releases only unless marked, and every entry is used through its official documentation for that version.

## Language, build, platform

| Tool | Version | Notes |
|---|---|---|
| Kotlin | 2.5.0 | Latest stable |
| Gradle / AGP | 9.9.4 / 9.5.3 | Since 2026-12-23 (owner). Both are newer than Kotlin 2.5.0's fully supported range (Gradle up to 9.8.1, AGP up to 9.4.1), so they are held by our own full gate. If a build problem looks like the toolchain's, try that pair first |
| JDK toolchain | 21 | JVM target 11 for Android bytecode |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 26 | minSdk 26 (Android 8) for `PackageInstaller` session behaviour and adaptive icons |
| Compose Multiplatform | 1.13.0 | |

## Architecture

| Library | Version |
|---|---|
| Lifecycle ViewModel (JetBrains) | 2.11.0 |
| Navigation 3 UI (JetBrains) | 1.2.0 |
| Koin | 4.2.2 (4.3.0 at beta) |
| kotlinx.coroutines | 1.11.0 |
| kotlinx.serialization | 1.13.0 |
| kotlinx-datetime | 0.9.1 |
| kotlinx-io | 0.9.3 (files in common code, ADR 0034) |
| SQLDelight | 2.4.1 |
| Ktor client | 3.6.3 |

## Firebase and Google

| Library | Version | Notes |
|---|---|---|
| Firebase Android BoM | 35.3.0 | Analytics and Crashlytics, used directly inside `:core:firebase` on Android (ADR 0048). Authentication (25.0.0 by this list), inside `:core:accounts` (ADR 0057). No functions library and no Firestore: the functions are asked over the app's own HTTP client |
| Google Services / Crashlytics Gradle plugins | 4.6.0 / 3.0.8 | Tried with this project's build tools, 24 December 2026 |
| Firebase on the iPhone | not chosen yet | Decided when the iPhone side is built; GitLive's wrapper (3.0.0) is the candidate |
| Credential Manager (with its Play services side) / Google ID | 1.6.0 / 1.2.1 | Google's sign-in sheet on Android, inside `:core:accounts` (ADR 0057) |
| Cloud Functions | TypeScript, Node LTS | Versions pinned in `firebase/functions/package.json` |

## Quran, audio, astronomy, media

| Item | Version | Notes |
|---|---|---|
| Media3 (ExoPlayer, session) | 1.11.2 | Android playback, background service, media controls; iOS uses AVPlayer behind the same `core:audio` interface |
| LiveKit server / its Android library | 1.14.1 / 2.32.0 | The live's voice (ADR 0058): the server on the owner's Mac, the library inside `:core:voice`, and only in a build that is given the server's address |
| The voice's program on the Mac | Node, `server/` | Carries out the service's orders to the voice server (ADR 0059); versions pinned in `server/package.json` |
| Astronomy Engine | source at commit `826e26f` (2025-01-27), vendored as common Kotlin | ADR 0017: the JVM-only artifact is not used; checked against USNO data |
| QPC V1 fonts (1405H), QUL layout and word roots, Tanzil text, Digital Khatt | pinned by checksum | `SOURCES.md` beside each asset (ADR 0004) |

## Testing and quality

| Tool | Version |
|---|---|
| kotlin-test, Turbine | 2.5.0, 1.2.1 |
| Roborazzi | 1.82.0 |
| Konsist | 0.18.1 (1.0.0 at beta) |
| detekt + Compose rules | 1.23.8 + 0.7.0 (our rules are tested against the Kotlin 2.0.21 compiler that detekt contains) |
| dependency-analysis | 3.9.0 (3.21.0 gives wrong advice with this toolchain) |
| Macrobenchmark, UI Automator, ProfileInstaller | 1.5.0, 2.4.1, 1.4.1 |
| AndroidX Core SplashScreen | 1.2.0 |
| Maestro | CLI 2.12.1 |
| Firebase emulator suite | pinned in CI |

## Deliberately not used

| Instead of | We use | Because |
|---|---|---|
| Hilt / Dagger | Koin | multiplatform (Sojourn ADR 0004) |
| Navigation 2 | Navigation 3 | back stack as state (Sojourn ADR 0005) |
| Room | SQLDelight | SQL-first, mature KMP drivers |
| Firebase's libraries in shared code | Google's own Android libraries, each inside one module (`:core:firebase`, `:core:accounts`), behind interfaces of ours | Firebase has no official library for shared code, and only an app built with its settings carries it (ADR 0048, ADR 0057) |
| Material 3 | our own components, drawn on Compose's foundation | the design is its own; no component of Material was left in use, and the library was taken out of the build on 28 December 2026 |
| quran_android code | our own engine | GPL-3.0 (`CLAUDE.md`, "Do not") |
