# The working rhythm

How work reaches people: small versions, often, each one checked as far as it can hurt someone today (owner, 2026-12-24; ADR 0043). The quality of a version does not change. What changes is how much each version holds, and when each kind of check runs.

## Three rhythms

| When | What is done | The command |
|---|---|---|
| **Every change** | The code is formatted. Then every check that protects the app people have: the tests of every module, the journeys in the real app, the Android screenshots, the architecture and dependency rules, both Android builds, the store-build rule | `tooling/check/change.sh` |
| **Every version** | The same check on the commit that is tagged. The new thing tried on the emulator as a person uses it. Then candidate, trial, promotion ([release.md](release.md)). One line in `STATUS.md` | `tooling/check/change.sh --no-format`, then the release guide |
| **Every week** | The iPhone tests, screenshots and build. The speed tests when a phone is at hand. What the designer was asked and has not answered | `tooling/check/weekly.sh` |

- **A small fix has a fast lane** (owner, 24 December 2026: "faster, I feel like we are doing too many tests"). A fix of something the owner reported, which changes one place and adds nothing new, runs the tests of what it changed, the linter, the build and the update trial, and goes straight out. The full check and the look-through on the emulator are not repeated for it; they run on the next version that brings something new, which holds the fix too.
  - **The update trial is never skipped:** a version that cannot update itself cannot be repaired from here.
  - **Not in the fast lane:** anything new (a screen, a setting, a rule), the search, the Quran's text and pages, the update itself, and anything "What never waits" below names. Those take the whole check.
  - **Once per change, not three times:** the full check runs once on a change, at its end, and once more on the tagged commit.
- **The whole-Quran search proofs** keep their own rule: they run with every change to the search, its rules, the Quran's sources or the database build (`-PsearchProof=true`), with 0 problems, before that change is merged.
- **What the weekly check finds is fixed that week,** before new work. The iPhone app is built from the same code, so it may fall a week behind in being checked, never in being built.
- A change that touches only iPhone code runs the weekly check before it is merged.

## What a version holds

- **What belongs together, to try in one sitting** (owner, 24 December 2026: "give me more with each release"): the screens of one place that are ready together, a fix, a behaviour. It was "one thing a person can try in two minutes" for the first nine versions.
- **Bigger work is cut by screen, never by quality.** The moon page is seven pages; it ships as tonight and the city first, then the month, then the next crescent, and so on.
- **Each slice is whole:** every state of the screens it touches, Arabic and right to left, large text, both themes, its tests, and its place in the documents.

## What may wait, and what never does

**May wait, written in `STATUS.md` as owed:**

- The iPhone screenshots of a screen: the weekly check records them.
- A screen's layout on a phone on its side and on a tablet: the version after the one that brings the screen.
- The designer's answer: build what "Meanwhile" says in [design-requests.md](../design-requests.md), and change it when the answer comes.

**Never waits:**

- The rules of the Quran's text: every verse from the data, in its printed shape, every quote placed by its word range.
- The search proofs, when the search or its data changed.
- The trial of a version before it becomes the newest, and the check of who signed it.
- The tests of the logic a change adds.

## Two paces of versions

Every update costs the person a few taps, so not everyone should get every version.

- **Early:** every version that passed its trial. For the owner, and for whoever turns on «النسخ المبكرة» in الإعدادات.
- **Everyone:** about once a week, the newest early version becomes the newest for all.

How the two are published is in [release.md](release.md).

## The documents

- A change of behaviour still starts in its document, in the same change: the spec, the ADR, the screens page.
- **`STATUS.md` is updated with each version,** not with each change: what the version brought, and what is owed.
- The plan changes when the order of work changes.

## Why

Measured on 23 December 2026, over fifteen changes and two versions:

| | |
|---|---|
| The full check before each merge | 10 to 11 minutes |
| Of it, the iPhone tests and build | 6 to 7 minutes |
| Of it, two search proofs that ran by mistake on every check | about 3 minutes |
| Publishing a version | about 15 minutes |

And on 24 December, with the rhythms in place: the check a change runs takes 30 to 45 seconds when nothing has to be built again, and the weekly check 9 minutes (ADR 0043, "Confirmation").
