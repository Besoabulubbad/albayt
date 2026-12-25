# `:core:common`

Dispatchers, clock, results and errors, logging.

**The corrected clock** (ADR 0052): `CorrectedClock` is the phone's clock, corrected by a server's time and held against `SteadyTime`, a clock that does not jump and does not stop while the phone sleeps (`SystemClock.elapsedRealtimeNanos` on Android, `CLOCK_MONOTONIC_RAW` on the iPhone; not `TimeSource.Monotonic`, which stops in deep sleep on Android). Only the radio reads it.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). Skeleton since Phase 1; code arrives in the phase named in [docs/plan.md](../../docs/plan.md).
