# The brief for a helper

For an agent given one piece of work in its own working copy. It replaces reading the whole rule book: read this page, `CLAUDE.md`'s "Non-negotiable rules", and the documents your task names. Nothing else unless the work sends you there. `STATUS.md`, the plan and the changelog are not yours to read or edit.

## The work

- **Your task says** what to build, which design frames and which sections of the specs it follows, what was already ruled, and which files other pieces are touching.
- **Where the design is silent,** take the reading closest to its own words, write it under "Decided, not asked" in `docs/design-requests.md`, and go on. That page is long: search it for your frame's code, do not read it through.
- **The specs are one page per place** (`docs/specs/screens/`): read your place's page, not the others.
- **A behaviour changes in its document in the same change:** your screen's own section of the specs, an ADR for a new library or a reversed decision, the tracking plan for an event (never an event the plan does not list).
- **Not yours:** the search and its data, `firebase/`, the release tooling, tags, publishing, merging, any phone or emulator, any iPhone run.

## Saving and building

- **Commit after every step** (`wip: what is done, what is next`). A usage limit can stop you without warning.
- **Every Gradle command goes through the build wrapper your task names.** Read and write first, then build; do not build to find out what you could have read.
- **Check with `tooling/check/reach.sh`.** It says what your change reaches and runs that. Do not add the page check or the search proofs yourself, and do not run the whole check "to be safe": the script adds them when your change touches what they prove.
- **A journey that fails is read before it is run again.** If it failed from a wait on a busy machine, say so in your report and run that one class again; if it fails twice, it is yours to understand.
- **Pictures:** record the Android pictures of the module you changed, look at the new and changed ones, and count them. The iPhone's pictures are the weekly check's.
- **A new screen brings its scripted drive** in `tooling/flows/` (written as a person does it; the main session runs it).

## An emulator, when your task lends you one

It runs on somebody's own Mac, in their room.

- **Always with `-no-audio`.** Without it the emulator plays aloud through the Mac, and may open its microphone. Feeding a voice to the emulator's own microphone (`injectAudio`) turns the Mac's on by itself, and says nothing of it: on 27 December 2026 a drive played a tone in the owner's room and had his microphone open for a quarter of an hour, and at times before that.
- **After starting it, ask the Mac** who holds its microphone and its speaker: `pmset -g assertions` names the process beside `BuiltInMicrophoneDevice` or `BuiltInSpeakerDevice`. If it is an emulator, shut it down. A drive's script asks this itself, and refuses to go on.
- **A test that needs a sound to be heard or spoken** is asked for first, and waits for a yes.
- **An emulator belongs to whoever started it.** Look whose it is in one command, and act on it in the next.
- **A real phone is never yours.**

## Handing over

- A Conventional Commit, pushed to your branch, and a pull request that names the design frames, what was checked with its numbers, and what was not. Do not merge.
- **Your report, in at most 200 words:** the pull request; what was built; the check's last line; pictures new and changed, and three to look at first, by absolute path; what you decided; what is not done or not verified.
