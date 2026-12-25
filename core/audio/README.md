# `:core:audio`

Recitation player, ayah and word timing, play scope, speed, sleep timer, downloads (ADR 0007).

**Loading** (owner, 2026-12-23): `PlaybackState.playing` is the wish to play, from the tap on; `loading` says that no sound comes yet. It is true from the tap until the engine has sound, and again whenever the engine stops to fetch more (`EnginePosition.waiting`: Media3's buffering state on Android, AVPlayer's "waiting to play" on iPhone) or the next surah's file is on its way. A pause while it loads is kept: what arrives after it does not start by itself.

**The radio's schedule** (stage 4): `radio/RadioSchedule` works out a station's place (the surah on air, how far into it, the one after, the next change) from a table of lengths, the moment a loop began and a moment in time, in whole milliseconds, reading no clock. The table and the loop's start are the app's own (ADR 0052): `AliJaberTable` is generated at build time from `firebase/functions/src/timings/ali-jaber.json` by the `albayt.radio.table` plugin (the file is not in the app), and every loop began at `LOOP_BEGAN_MS`. `radio/RadioPlayer` plays a station, with its own sleep timer and its counts; its clock is `CorrectedClock` (`core:common`), which `FunctionRecitationSource` teaches from the `Date` header of the function's answers.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). Skeleton since Phase 1; code arrives in the phase named in [docs/plan.md](../../docs/plan.md).
