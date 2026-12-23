# `:core:audio`

Recitation player, ayah and word timing, play scope, speed, sleep timer, downloads (ADR 0007).

**Loading** (owner, 2026-12-23): `PlaybackState.playing` is the wish to play, from the tap on; `loading` says that no sound comes yet. It is true from the tap until the engine has sound, and again whenever the engine stops to fetch more (`EnginePosition.waiting`: Media3's buffering state on Android, AVPlayer's "waiting to play" on iPhone) or the next surah's file is on its way. A pause while it loads is kept: what arrives after it does not start by itself.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). Skeleton since Phase 1; code arrives in the phase named in [docs/plan.md](../../docs/plan.md).
