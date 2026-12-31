# Checks of the engine that follows a recitation

They measure an engine that hears a recitation and says the ayah and the word (`docs/testing/verse-tracking.md`). What they found is in [docs/research/verse-tracking.md](../../docs/research/verse-tracking.md). Nothing here is part of the app or of any server, and no sound and no model is kept in the repository.

| Script | What it checks |
|---|---|
| `fetch.py RECITATION SURAH SOUND TRUTH` | Nothing: it fetches one surah from mp3quran.net with the times of its ayahs and words. No other source is written in it |
| `pauses.py WAV TRUTH` | Whether those times fit the sound: the ayahs that end on a pause, by loudness alone, with no model |
| `same.py OURS TRUTH` | Whether the copy is the recitation our own ayah times were made for. It reads no sound |
| `replay.mjs OUT WAV...` | Nothing by itself: it pushes a recording through the engine as a live would and saves what it reports. `ENGINE` names the folder that holds the engine, outside the repository |
| `hard.py ...` | Nothing: it makes the hard cases of set D from recordings at hand, each known by how it was built. The cases with a talk in them are made twelve times, SPEECH beginning at another place each time: one talk says little |
| `changed.sh WAV OUT` | Nothing: it makes the changed conditions of a recording (speed, noise, echo, distance, Opus with lost packets) |
| `counts.py QURAN_DB` | Nothing: the words of the Quran, for the scorer to count and compare. What it prints stays outside the repository |
| `run` (Kotlin: `:tooling:tracking-check`) | Layer 3: hands those reports to the app's own rules, `:core:tracking`, and marks what a listener would have been shown against what was recited. Given several sets of numbers it says of each how the ayahs stand that the first one shows |
| `words.py QURAN_DB REFERENCE` | Layer 1: the engine's word 3 of an ayah is our word 3, for all 6,236 ayahs. Python's standard library only. It prints places and counts, never a word of the Quran, and fails on a reference or a difference it has not seen before |

`QURAN_DB` is the app's built verse data, `core/quran/build/generated/quran/composeResources/files/quran.db`. `REFERENCE` is `assets/ref-v6-45.json` of the npm package `@tilawa/core` 3.0.0, unpacked outside the repository.
