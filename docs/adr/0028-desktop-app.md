# 0028 — A desktop app for Windows and Mac, from the shared code, in release 2

- **Status:** accepted, amended by [0036](0036-design-v10-final.md)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** platforms, desktop, backend, live

## Context and problem statement

Hosts of live sessions are best served at a computer, and the owner wants البيت on Windows and Mac with release 2 (ADR 0026). The UI is already one shared Compose Multiplatform codebase, which runs on desktop (JVM). Three parts have no desktop version yet:
- the audio players (Media3, AVPlayer);
- the Firebase client SDKs;
- a LiveKit client: as far as we found, there is no official one for a Kotlin desktop app.

## Decision drivers

- Reuse the shared code; no second app.
- Choices made in R1 must not block desktop later.
- Live hosting is the desktop app's main use, so its live client must be dependable.

## Options considered

1. **Compose Desktop from the shared code:** a new `app:desktop` and a JVM target.
2. **Only the iPhone app on Apple-silicon Macs,** with no Windows.
3. **A separate web app.**

## Decision outcome

**Chosen: option 1**, with option 2 as a cheap early step for Mac users.
- **R1 is built ready for it.** Every backend call goes through our own interfaces in `core:firebase`, so desktop can talk to Firebase over its web API. Realtime lives in LiveKit, not Firestore (ADR 0027), so desktop needs no Firestore listeners.
- **R2 starts with a spike:** a short test that chooses the desktop live client, either LiveKit's web client in an embedded browser view or its Rust client through native bindings. The rest of the desktop app follows that choice.
- **Desktop audio** gets its own engine behind the existing `AudioEngine` interface (ADR 0024).
- **Distribution:**
  - Windows through the Microsoft Store (free registration, signed by the Store);
  - Mac notarized, through the Mac App Store or a direct download.

### Consequences

- **Good:** one codebase; the reader, search and study tools come to desktop almost unchanged.
- **Bad:** new per-platform work: the desktop audio engine, the page-font cache on the JVM, the database driver, notifications.
- **Bad:** the live client is the risky part, so the spike comes first.

### Confirmation

- `core:firebase` exposes interfaces only; Konsist forbids Firebase SDK types outside its platform code.
- The R2 gate includes "the desktop spike done", with its result written in `docs/research/`.
