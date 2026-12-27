# Checks of the engine that follows a recitation

They measure an engine that hears a recitation and says the ayah and the word (`docs/testing/verse-tracking.md`). What they found is in [docs/research/verse-tracking.md](../../docs/research/verse-tracking.md). Nothing here is part of the app or of any server, and no sound and no model is kept in the repository.

| Script | What it checks |
|---|---|
| `words.py QURAN_DB REFERENCE` | Layer 1: the engine's word 3 of an ayah is our word 3, for all 6,236 ayahs. Python's standard library only. It prints places and counts, never a word of the Quran, and fails on a reference or a difference it has not seen before |

`QURAN_DB` is the app's built verse data, `core/quran/build/generated/quran/composeResources/files/quran.db`. `REFERENCE` is `assets/ref-v6-45.json` of the npm package `@tilawa/core` 3.0.0, unpacked outside the repository.
