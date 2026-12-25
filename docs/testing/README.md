# Testing strategy

البيت is used to read the Quran and to listen to it with other people. A wrong word, a verse shown that is not the one recited, a microphone that opens when it must not, or a lost note each cost a person's trust. This page names the parts where a mistake is not acceptable, and how each is proven before it ships.

- [The Quran: reader and listening](quran.md)
- [The search](search.md)
- [Automatic verse tracking](verse-tracking.md)
- [The live](live.md)
- [The quality bar for every screen](../guides/quality-bar.md)

## The rules

1. **A bug becomes a test first.** It is reproduced in the lowest layer that can show it, then fixed. The PR names the test.
2. **Check what the person perceives, not what the code believes.** Compare timings with the sound, lay the pages out, record what a listener's device hears.
3. **Prove over everything where everything is finite.** The Quran has 6,236 ayahs and 604 pages: test them all, not a sample.
4. **Test it as it is used.** Drive the real screen over the real data, on a device, before saying done.
5. **A bar is a number.** It is set from a first measured run and is never loosened without an ADR.

## The critical parts

| Part | What must never happen | How it is proven | Where |
|---|---|---|---|
| The Quran's text | A wrong, cut or retyped verse | Every quote and highlight is placed by word range and checked at build time | `core:quran` tests |
| The page | A word that overlaps, a line outside the page, a page unlike the printed one | All 604 pages laid out by the real reader on five screens at three text sizes, with and without the player, in the pages' own fonts and the fallback; the faults it has found stay listed until mended; screenshots | [quran.md](quran.md#the-page-check) |
| Search | A missed ayah, one that does not belong, or a wrong highlight | Two builders compared over the whole Quran, with 0 problems | [search.md](search.md) |
| Listening | The lit ayah drifting from the voice | Timings checked against the audio itself | `tooling/recitation-check` |
| The radio | Two people hearing different moments | A station's place is arithmetic over three things it is given: its table of lengths, the moment its loop began, and a moment in time. That arithmetic is tested by property over many made-up tables and moments, and over the reciter's real timings. Where the loop's start and the moment come from is still open (ADR 0038 says a value in Firebase, and its ADR is owed; [the map of stage 4](../specs/stage-4-map.md), points 1 to 5 and 9), and so is which length a surah has on air (points 7 and 8). Nothing plays a station yet, so two players are not yet tried against each other | `core:audio` tests (`RadioScheduleTest`, `RadioRealTableTest`) |
| Verse tracking | Listeners shown an ayah the reciter is not reading | Six layers, from a word-by-word proof to rehearsals | [verse-tracking.md](verse-tracking.md) |
| The live's rules | A voice heard during the recitation; a role taken without being given | Rules tested for every sequence, then attacked from outside | [live.md](live.md) |
| Privacy | A recording, a kept message, a name beside a question, usage data sent after the person turned it off or about what they read | Checks on the service, the logs and the network | [live.md](live.md), [verse-tracking.md](verse-tracking.md) |
| Roles and opened features | A role held without being given; a closed part shown to someone it is not open for; an open part lost because the network went | Rule tests on the service; the access list tested closed, open for one, open for all, and offline | [live.md](live.md), ADR 0040 |
| A person's own shelf | A lost bookmark, note or collection | Every stored-data change tested from each shipped version; restart and killed-process tests | `core:database`, `core:data` tests |
| The app's own update | A file we did not sign installed; a broken version left running; an update that cannot finish; an early version offered to a person who did not choose it, or kept on offer after they left | The file's checksum and its signer checked before it is offered; a required update that cannot be passed; the two places tested in every order of answers; the whole cycle run end to end on the emulator before each release | ADR 0041; `core:update` tests (the cycle, the file, the signer, the installer, the background check, the notification in each state and the download behind its button), `UpdateJourneyTest` in `app:shared`, `check…StoreRules` on every `play` build, and the trial of each candidate on the emulator before it is promoted ([the release guide](../guides/release.md)) |
| Secrets | A key in the repository or the app | Secret scanning on push; a search of the built app | CI, release checks |

## When each check runs

Three rhythms (ADR 0043, [the working rhythm](../guides/working-rhythm.md)): every change passes the checks that protect the app people have today (`tooling/check/change.sh`); every version passes them again on its tagged commit and is tried before it becomes the newest; the iPhone side runs weekly (`tooling/check/weekly.sh`). In the table below, "every change" means the first of these.

**The check reads the results itself** (24 December 2026). When every module's tests run together, a test that fails does not fail its own task, and its kept result can be reused later with the failure inside while the build says BUILD SUCCESSFUL. So `tooling/check/change.sh` and `weekly.sh` end by reading every result file (`tooling/check/failed-tests.sh`) and fail on any failure, whatever Gradle said. A one-off failure is cleared only by running that module's tests again for real (`--rerun`).

## The layers

| Layer | What it covers | When |
|---|---|---|
| Unit and property | Rules with no screen and no network: the engines, the live's rules, tracking rules, the radio's schedule | Every change |
| Whole-Quran proofs | Search, word alignment, page layout | Every change to what they cover |
| ViewModel | Every interaction of a screen | Every change |
| Compose UI | Real taps on real components, read from the semantics tree | Every UI change |
| Journeys | The real app over the real data, used as a person uses it | Every change |
| Screenshots | Light and dark, 100/130/200% text, 320 and 390 dp, Android and iPhone. On Android, a page whose layout answers to the shape of the screen is also drawn whole, in its column: a phone on its side (800 by 360, at the three text sizes) and a tablet upright (800 by 1140). An Android picture must match its kept one in every pixel on the Mac where the pictures are recorded; on another machine, and for the iPhone pictures, up to 0.5% of its pixels may differ, since thin strokes are drawn a little differently there | Android with every visual change, iPhone weekly; new baselines only when reviewed |
| From outside | The service and the voice server tried by a client that breaks the rules | Every change to the live |
| On devices | The new thing on the emulator as a person uses it, and the update's trial; then real phones: one flagship, one mid-range Android, one iPhone | The emulator with every version; real phones before each stage is called done |
| Load and time | A full, long live; a long recitation | Before rehearsals and before release |
| Rehearsals | Real people, with a checklist | Before the live ships |

## How the device tests are run

| What | Command | Needs |
|---|---|---|
| Speed tests | `./gradlew :tooling:benchmark:connectedBenchmarkAndroidTest` | A phone, with the app's `benchmark` build. On an emulator add `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR`; those numbers only show that the tests run |
| Scripted flows | `./gradlew :app:android:installDirectDebug`, then `tooling/flows/run.sh` | A phone or an emulator, and Maestro |

- A bar is read only from a real phone, in the middle of the range, with the release build.
- Each stage adds the measurements and the flows of its own screens; a flow that follows a screen is rewritten when that screen is.
- The two-device setup for a reciter and a listener is built with the live's first trial (plan, stage 5).

## The gate of each stage

A stage of [the plan](../plan.md) is done when:

- its tests pass in every layer that applies;
- the local gate passes: `check buildHealth`, the app builds for Android, and `xcodebuild` builds for iPhone;
- the whole-Quran proofs pass with 0 problems when the stage touches what they cover;
- its bars are met, with the measured numbers in the PR;
- it was tried on a device, and what was tried is written in the PR;
- nothing was skipped silently: a check that could not run is named.

## What is not automated

- **The ear and the eye.** A person listens to the voice at other speeds, and compares pages with the printed Mushaf.
- **Real voices.** Reciters record for the tracking tests, with their consent.
- **Rehearsals.** A live with real people before it is offered to anyone.
