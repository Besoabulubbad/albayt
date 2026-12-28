# 0043 — The working rhythm: checks by change, by version and by week, and two paces of versions

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner, engineering
- **Tags:** process, testing, release

## Context and problem statement

The first two versions went out on 23 December 2026. The owner then asked how to work faster at the same quality: what each cycle must hold, what can wait, and how to send updates as often as they can be accurate. A day of work was measured to answer it.

- Fifteen changes were merged and two versions published. Every change waited for one full check of 10 to 11 minutes.
- More than half of that check was the iPhone tests and build (6 to 7 minutes). Nobody has the iPhone app yet.
- About 3 minutes of every check were two whole-Quran search proofs that ran by mistake: their names end in A and B, and the filter that keeps the proofs for the proof run looked for names that end in "Proof".
- Publishing a version cost about 15 minutes: 5 for the workflow, 5 to 8 for the trial by hand, up to a minute and a half before GitHub served it.
- Every change also touched four to eight documents, and went two to four times around the formatter.
- On the owner's phone each update asked for a few taps, and Play Protect offered a scan of each new file.

## Decision drivers

- The quality of what reaches a person does not go down.
- A check runs when what it protects can be hurt.
- A version is small enough to try in two minutes and to blame when something breaks.
- A tester is not asked to update more often than is useful to them.

## Options considered

1. **Keep one full check before every merge,** and publish when a stage ends.
2. **Three rhythms:** the checks that protect today's app with every change, the release steps with every version, the iPhone side weekly; small versions; two paces of versions.
3. **Drop the iPhone checks until the iPhone app is handed out.**

## Decision outcome

**Chosen: option 2** (owner, 2026-12-24). It is written for daily use in [the working rhythm](../guides/working-rhythm.md).

- **Every change** is formatted, then passes everything `check` runs except the iPhone tests, with the dependency check and both Android builds (`tooling/check/change.sh`).
- **Every version** passes that check on its tagged commit, is tried on the emulator as a person uses it, and goes through candidate, trial and promotion (ADR 0041). `STATUS.md` gets its line then, not with every change.
- **Every week** the iPhone tests, screenshots and build run (`tooling/check/weekly.sh`), and what they find is fixed before new work.
- **The search proofs keep their rule:** with every change to what they cover, before it is merged. The two that ran on every check return to the proof run.
- **A version holds one thing.** Bigger work is cut by screen, and each slice is whole in its states, its sizes of text and its tests.
  - **Amended the same day by the owner,** after the first Moon page went out alone as 0.1.9: "give me more with each release". A version now holds what belongs together, several screens of one place where they are ready together, and is still whole in each of them. Nothing else of this decision changes: the checks, the trial and the two paces stand.
- **Two paces of versions (amends ADR 0041).** Every tried version goes to those who chose early versions; about once a week the newest of them becomes the newest for everyone. The app gets a switch for it, «النسخ المبكرة», off unless turned on.
  - **While the live is on trial in one house** (28 December 2026; [ADR 0059](0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md), amended), early versions have it and a version for everyone does not. So the newest early version is no longer the file everyone gets: both are made from the same code, each under its own number.
  - **Amended again by the owner on 24 December,** after a day of ten versions: "faster, I feel like we are doing too many tests? or are they all needed on each change?" They are not. A small fix of something he reported takes a fast lane: the tests of what it changed, the linter, the build and the update trial. The full check runs once per change that brings something new and once on the tagged commit, and the update trial stays on every version ([the working rhythm](../guides/working-rhythm.md)).

Option 3 was not taken: the app is built for both platforms together, and a week is the longest a break on the other one should stay unseen.

### What this replaces

- "The full gate before every merge" of the notes on working without GitHub's checks. The checks on GitHub stay off until stage 7; when they return, they follow these rhythms.
  - **Amended 28 December 2026.** One of them had been left on, at every merge and every night, and had passed nothing since the 24th. Now the check of a change runs there every Sunday and when asked, and the iPhone's when asked ([what GitHub runs](../guides/working-rhythm.md#what-github-runs)). Pull requests and the protection of `main` still wait for stage 7.
- "`STATUS.md` in every pull request" becomes "with every version".
- ADR 0041's single place to ask for the newest version gains a second, earlier one.

### Consequences

- **Good:** a change is checked in a few minutes, and a fix can reach a phone the same hour.
- **Good:** when something breaks, the version that brought it is small.
- **Good:** friends are asked to update about weekly, the owner as often as there is something to try.
- **Bad:** an iPhone-only break can stay unseen for up to a week.
- **Bad:** the iPhone screenshots are a week behind the Android ones at most times.
- **Neutral:** more versions exist than most people ever install.

### Confirmation

Measured on 24 December 2026, on the commit that brings this record:

| What | Result |
|---|---|
| The check a change runs, from a clean checkout with nothing to rebuild | 45 seconds, then 30; no iPhone task in it |
| The same checks the day before, with the iPhone tests and build | 10 to 11 minutes |
| The Quran engine's ordinary tests | 105 tests in 29 seconds, no proof class; not run again when nothing of theirs changed. They were 107 tests in about three minutes |
| The proof run (`-PsearchProof=true`) | All ten proof classes, the two that moved among them; 124 tests, 0 failed, in 5 minutes 22 seconds |
| The formatting step on a clean tree | 25 seconds, no file changed. **Corrected the same day:** the step corrected nothing at all until the player's loading change, because the linter's formatting rules had automatic correction turned off (`config/detekt/detekt.yml`), and a clean tree could not show that. With it on, the step fixes wrapping, trailing commas and unused imports; the order of imports is still reported for a hand fix |
| The weekly check | The iPhone tests and the app build passed, in 9 minutes |

A change that touches code runs again the tests of what it reaches, so its check takes longer than the first row. With the first version built this way (0.1.2, the same day):

| What | Result |
|---|---|
| The check of a change to 27 files in five modules, formatting included | 1 minute 46 seconds |
| The trial of a candidate, once scripted | 1 minute 29 seconds, and 1 minute 49 with Play Protect's scan of a new file (0.1.3); it took 5 to 8 minutes by hand |
| From the merged change to the newest version for everyone | 16 minutes: 5 for the workflow on GitHub, 9 for the trial, still by hand that once, and the two promotions |

## Links

- [The working rhythm](../guides/working-rhythm.md), [Publishing a version](../guides/release.md), [the testing strategy](../testing/README.md)
- ADR [0041](0041-round-2-and-the-apps-own-update.md), [0010](0010-self-updating-apk.md)
