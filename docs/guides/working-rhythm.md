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
- **On GitHub** the check of a change runs by itself every Sunday, and nothing runs at a merge ([below](#what-github-runs)).
- **What the weekly check finds is fixed that week,** before new work. The iPhone app is built from the same code, so it may fall a week behind in being checked, never in being built.
- A change that touches only iPhone code runs the weekly check before it is merged.

## As far as the change reaches

The owner, 25 December 2026: "I'm not seeking to cut cost, I'm seeking optimization, run things when needed, if we changed small thing it should run on smaller test not full test, and details like that that will not effect quality ... I want to see more work shipping." Nothing below lowers what a version must pass. It changes when each thing runs.

**What was measured first** (25 December, this Mac, nothing else running):

| | |
|---|---|
| The whole check, everything built and run again from nothing | 4 min 47 s |
| The whole check when little changed | 30 to 45 s |
| The whole-Mushaf page check alone | 2 min 54 s |
| Of the whole check, the shell's journeys (`:app:shared`), which run alone at the end | 4 min 7 s |
| Of those, the journeys through the Quran's own screens | 3 min 10 s |
| The same day, what a piece of work waited for "its check" | about 25 min |

The check was never the slow part. Three and four helpers queued for one build slot, and each added the page check and the iPhone's pictures to a change that touched neither.

**The rules:**

- **A change runs `tooling/check/reach.sh`.** It reads what the change touched and says, before it runs, what it will check and why:
  - only documents and scripts: nothing is built;
  - a foundation (`core:designsystem`, `core:ui`, `core:common`, `core:model`, `core:navigation`, `core:localization`, `core:testing`, the build itself, the design's tokens): the whole check;
  - anything else: the whole check of each changed module and of each module that names it, the journeys in the real app, the architecture rules, and the app built. A change that touches nothing the Quran's screens stand on leaves their journeys to the version's check. One changed feature is checked in one to two minutes.
  - The whole-Quran search proofs and the whole-Mushaf page check are added by the script when the change touches what they prove, and not otherwise. Nobody adds them "to be safe".
- **The whole check runs on the commit a version is tagged on,** with the page check. What a change's check left out is seen there, before anyone gets the version.
- **Pictures:** a change records the pictures of what it changed, on Android. The iPhone's pictures are recorded by the weekly check, not by each change.
- **Trying a version is scripted.** Each thing a person does is written once as a flow in `tooling/flows/` (a note, a mark, the radio, the city) and run against the published file; `tooling/release/kept.sh` proves an update keeps what a person saved. A new screen brings its flow in the same change. What a script cannot judge (how it looks, how it sounds) is looked at once, from the pictures the flows take.
- **Who does the work.** Small and medium changes are made in the main session. A helper is for a large piece that stands apart; it is given a short brief, not the whole rule book, and it does not run a check another helper is waiting behind. Two builds may run at once while no emulator is running.
- **Tried and not kept:** running the shell's journeys in four JVMs side by side took them from 247 to 85 seconds, and in five runs one journey timed out once and one run hung. It is not used until the reason is found.

### What GitHub runs

- **Every Sunday, and when asked, the check of a change** (`checks.yml`; `gh workflow run checks.yml`): the same script on a machine that is not ours, with every test run for real, also one whose result is kept (`tooling/check/anew.init.gradle`). A slower machine finds what a fast one hides. In December 2026 it alone saw a live's microphone closed by the page that had just opened it.
- **When asked, the iPhone app** (`iphone.yml`): its tests without the pictures, which take a fast machine, and the app built by Xcode. The weekly check on the developer's Mac stays the one the work follows.
- **A version's tag** builds and signs that version ([release.md](release.md)). The public pages are published when asked ([their README](../../site/README.md)).
- **Not at each merge, nor at night.** One workflow did both until 28 December 2026. From the 24th it ran 228 times and passed none of them: 86 failed, each of them a mail to the owner, and 142 were cancelled by the next merge. What had broken it: names of tests that the iPhone's compiler refuses (a rule of `:tooling:konsist` refuses them here now), the iPhone's pictures past the hour, no Mac free at GitHub, and since the 27th that microphone.
- **A run that fails is mended the day it is seen.** A check nobody acts on is switched off, not left to fail.
- **From stage 7** both run on every pull request, and `main` takes no change they have not passed ([the plan](../plan.md)).

### Pictures in the repository

| Kept in the tree | 26 December 2026 | 28 December 2026 |
|---|---|---|
| Android's test pictures | 5,612, 787 MB | 8,580, 1,332 MB |
| The iPhone's test pictures | 1,254, 187 MB | 928, 119 MB |
| Everything else | 1,882 files, 92 MB | 2,366 files, 119 MB |

Of the repository's history most is test pictures too: a change to one shared drawing, the moon, recorded 438 of them again.

- Tried: recording at half scale would make a picture 33% smaller, not four times; packing the same picture harder made it larger. Neither is worth what it would hide.
- Done: the iPhone's pictures are recorded weekly and not with each change.
- **The iPhone draws each state once** (28 December 2026): in the light theme at 100% text, as most people see it; the design system's parts also in the dark at 200%, because the iPhone measures and breaks a text by itself. The screens are one shared code on both phones, and Android draws every state in both themes at the three sizes of text. Of the 928 pictures 488 had never been drawn and 52 were out of date: the full set, 5,118 pictures, had stopped being kept.
- **Before the iPhone's first version is handed out** every state is drawn in every size and looked at once.
- **370 of Android's pictures leave out one thing the phone draws:** the dark ring around a field that is being written in (the account, the reader, قُرآن, the shelf). The suite that draws them is on Compose's older test rule, which runs what a page starts by itself at once; every test of what a page does is on the newer one, where it waits its turn as on a phone. The suite follows when these pictures are next drawn again, and not for the ring alone, which would add some 50 MB.
- Decided by the owner, 26 December 2026: the pictures stay in the repository as they are, with no large-file store; a picture no test writes any more is removed when it is found (that night's sweep found none: all 2,342 Android pictures were written again unchanged, and every iPhone picture has its Android twin).
- Not decided: whether the middle text size (130%) is needed for every screen. It is a third of all pictures; nothing yet shows it catches what 100% and 200% do not, and nothing shows it does not.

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
- **The main page (`README.md`) is read again with each version:** its table "Where it stands" follows `STATUS.md`. Its pictures change only when what they draw does (`tooling/face/make.sh`; [for whom the work is](copy-and-accessibility.md#for-whom-the-work-is)).
- **`STATUS.md` is updated with each version,** not with each change: what the version brought, and what is owed. It keeps the newest version only; earlier ones are in `CHANGELOG.md`, so the page a session reads first stays short (it had grown to 10,000 words by 25 December 2026).
- **A helper reads [the brief](helper-brief.md),** not the rule book.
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
