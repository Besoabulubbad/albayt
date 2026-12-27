# The recitation followed by itself: the first trial

27 December 2026. What was found of the engine that would listen to a reciter and say where he is, before anything of it enters the app. The measure is [testing/verse-tracking.md](../testing/verse-tracking.md); the tools are in `tooling/tracking-check`. Questions 1 and 2 are answered here; the rest follows.

## 1. May we use it?

**Yes, and with one setting it sends nothing.** Nothing needs an account, money, or terms to accept.

**What was read.** Tilawa, `github.com/yazinsai/tilawa`, at the tag `v3.0.0` (24 December 2026), and the package `@tilawa/core` 3.0.0 as npm gives it. The testing page read 2.5.1. Version 3 has new models and is the one to try: 2.x says that its alphabet, its models' output and a rule of its engine were "informed by" another project's description (Quran Lab, whose own licence binds what is made from it), and 3.0.0 says all three are removed.

| | Its licence | Where it says so |
|---|---|---|
| The code | MIT | `LICENSE`; `package.json` |
| Both models of version 6 | MIT: "The MIT licence covers the `@tilawa/core` 3.x TypeScript/native SDK code and both Tilawa v6 ONNX models" | `NOTICE.md` |
| The reference text | The Tanzil Uthmani text, CC-BY-3.0, copied verbatim with its source named. It is the text our own data is checked against | `NOTICE.md`; the file's own `copyright` |
| How each word is said | Made with `quran-transcript` 0.6.4, MIT | The same |
| ONNX Runtime, which runs the models | MIT | Its `package.json` |

**What the models were made from,** by their authors' word: seven public sets of recordings, and recordings of their own users who consented. Each set's licence was read at its own page: `MBZUAI/ArVoice` and `tarteel-ai/tlog` CC-BY-4.0; `obadx/muaalem-annotated-v3` MIT; `fawazahmed0/quran-audio` CC0; `rabah2026/Quran-Ayah-Corpus` and `zaibihassan/Quranic-Recitation-Data` Apache-2.0; `Salama1429/tarteel-ai-everyayah-Quran` MIT, where the notice says CC-BY-4.0. All are open.

**What it can send, read in the code.** Three things and no other, all to `tilawa.dev`:

1. **The models' download,** when it is not handed the files. We hand it the files.
2. **Usage counts, on unless turned off:** that a session began and ended, how long it was, errors, the app's name, and a random number for the install. Not sound, words or places. `telemetry: false`, or `TILAWA_TELEMETRY=0`, turns it off before anything is made.
3. **A report with sound,** for a mistake a person wants to show them. It is a separate part (`@tilawa/core/report`) that nothing else in the package calls, and it refuses to send without a consent written into it.

**What it was seen to do.** It ran on this Mac over الفاتحة and الإخلاص with the network denied to it by the system, and every attempt to look up a name or open a connection was written down, by a watch inside Node and by the system's own log.

| | Attempts | What it heard |
|---|---|---|
| Left as it comes | Two posts of the counts to `tilawa.dev`, at the start and the end of the session; both refused by the system. (The control: the watch sees an attempt when there is one) | Both surahs to their ends |
| `telemetry: false` | None, in either log | The same |

So nothing of ours has reached its authors. The models were taken from the project's release on GitHub, not from their site.

**The files, by SHA-256** (the two models as the package's own registry has them):

| File | Bytes | SHA-256 |
|---|---|---|
| `tilawa-v6-lite-int8`, version 2 | 25,730,001 | `fa3afec750979740f4477cee9837f9fbe07290eea239e11743baddb06f19d8a0` |
| `tilawa-v6-verifier-int8`, version 2 | 13,692,713 | `292b3eb01361e3d6c43b4ab07f68770026708e74abd0f9b0a91fc95057299a2a` |
| `ref-v6-45.json` | 2,274,422 | `09d628ac59dde4dd5f2c6cb159a3019f1ac95761c012d2eea347991aadc8ee08` |

**Not settled, and not ours to settle by reading**

- That the models were trained on what the notice lists, and on nothing else, is their authors' word.
- Whether whoever published those sets of recordings had the reciters' leave is not known. A set's licence is given by who published it.
- Version 3.0.0 was three days old when it was tried.

## 2. Are its words our words?

**Yes, in 6,235 ayahs of 6,236, word for word; and the one that differs is mapped.** `tooling/tracking-check/words.py`, over the built verse data and the reference above.

| | |
|---|---|
| Ayahs, ours and theirs | 6,236 and 6,236, the same ones |
| Words, ours and theirs | 77,432 and 77,433 |
| Ayahs cut into another number of words | One: 37:130, where our third word is their third and fourth |
| Words in the other ayahs whose letters differ | None |
| Ayahs whose words could not be mapped | None |

- **The table is one line:** in 37:130 their word 4 is our word 3. Everywhere else word N is word N, the basmala, the opening letters and the ayahs of sajda with the rest.
- **Our words** are the ones the app draws: the Mushaf's, without the mark at an ayah's end.
- **What was compared is the letters.** Vowels, marks of recitation, and the hamza a letter carries were left out: they cannot shift a word's number.
- **The comparison was seen to fail:** two words of an ayah exchanged, a word taken out, and one letter changed were each planted in a copy of the reference, and each was found at its place.
- **It must be run again** for another reference or another version of our verse data. It refuses a reference it has not proven. It is run by hand today; as a test of every change it comes with the engine.
