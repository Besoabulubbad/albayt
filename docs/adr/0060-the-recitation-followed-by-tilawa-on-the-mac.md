# 0060 — The recitation is followed by Tilawa, on the Mac beside the voice server, and a new ayah needs two words

- **Status:** accepted on 28 December 2026 for the owner's own lives, in early versions; proposed for everyone
- **Date:** 2026-12-27
- **Deciders:** the owner
- **Tags:** live, tracking, privacy, licences
- **Follows:** [0036](0036-design-v10-final.md) ("tracking by hand is built first"; where it listens "is chosen by a trial, with numbers")

## Context and problem statement

In a live the wheel shows every listener the ayah being recited, and today a person moves it. The first trial of an engine that hears it by itself is done ([its result](../research/verse-tracking.md)), measured by [testing/verse-tracking.md](../testing/verse-tracking.md). Three things are to be decided: whether this engine is taken, where it listens, and by which numbers our rules believe it.

It was proposed before a reciter of ours or a phone of theirs had been heard, and before the engine had listened inside the voice server's room. It has listened there since 28 December 2026, in trials and to the owner.

## Decision drivers

- Listeners never see a guessed ayah. Holding is acceptable; another ayah is not.
- The reciter's voice goes nowhere but the live itself.
- What we build on has a licence that lets us.
- The voice never depends on it.

## Options considered

1. **Tilawa 3.0.0 on the Mac, beside the voice server.**
2. **Tilawa on the reciter's phone.** Its phone libraries are experimental by its authors' own word, and nothing of them was measured. The app would gain about 42 MB.
3. **By hand, as today.** Always there, and what the live falls back to.

Another engine was not tried: nothing ruled this one out.

## Decision outcome

**Proposed: option 1,** switched off until set C and the rest of the testing page's conditions are met.

**In the owner's own lives it is on since 28 December 2026,** in early versions (the owner, that day: "I would like to give it to me on an update ready to use. And while testing you will read my voice and what the engine decide and if it was wrong I moved manually or not"). The program is started by hand on the machine that holds the voice server, and it is off wherever nobody started it. It keeps which ayah it took and when, and which ayahs were put by hand, and nothing of a voice: those lives are how it is measured on a reciter of ours. For everyone else the sentence above stands.

**In those lives the quicker rule is on,** which asks for no sure word where the words read on ([a run of words](../research/verse-tracking.md#a-run-of-words)). It did not pass: in one recording of 172 it showed a wrong ayah for 1.3 seconds, where the rule of two sure words shows none. That rule had lost the owner for about half of a recitation, and with the quicker one they wrote "It's good the following". It is one word on the machine (`--run`), taken off between two lives, and no other live has it.

- **The version, both models and the reference are pinned** by number and SHA-256 (the result's table), and handed to it as files. It fetches nothing.
- **Its usage counts are off,** in the code and by `TILAWA_TELEMETRY=0`, and it runs with no way out to the internet. Its report, which holds sound, is never called.
- **So are those of the library under it.** *Corrected on 28 December 2026:* the trial had said that the engine's one setting is enough. It is not: ONNX Runtime 1.31.1 reports its own use to Microsoft unless `ORT_DISABLE_TELEMETRY=1` is set. Nothing left the Mac in the trial, because the system denied every run the network ([the correction](../research/verse-tracking.md#1-may-we-use-it)).
- **What holds his voice is locked in by macOS,** and not by a setting: it can write no file, and reach nothing but the voice server on the same Mac. It hears nobody when that lock is not in force.
- **A new ayah needs two words in a row, each of 0.6 or more, and a jump four, each of 0.8,** with the other numbers the result gives. *Changed on 28 December 2026:* the rule had counted a word said twice as two, and a jump had needed two; with that, a reciter who stops to explain was followed wrongly in most talks ([the result](../research/verse-tracking.md#3-how-well-it-follows), "The owner's own case, again"). This changes the rules' shape, which [tracking-rules.md](../specs/tracking-rules.md) left to the trial.
- **The ayah reaches the phones in the live's own room,** as a word on the reciter that only the service and the Mac can write, and not through the service, where every change makes every phone ask. *Added and built on 28 December 2026* ([how](../specs/realtime.md#the-wheel-that-follows-him)). The room's word stays the one number of [ADR 0059](0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md). An order of the service may hold an ayah.
- **A person's word holds until the engine has agreed with it once.** *Added and built on 28 December 2026* ([the rule](../specs/tracking-rules.md#a-persons-word-holds-until-the-engine-has-agreed-once)).

### Open, for the owner

1. **One of the sets the models learnt from says it is not for commercial use, and to be shared alike** (`rabah2026/Quran-Ayah-Corpus`, CC BY-NC-SA on its own page, Apache-2.0 on its label). The models are given to us under MIT, and the app is not commercial. Whether to take them as they are given, or to ask the authors first.
2. **A second later, or a wrong ayah now and then.** With two words an ayah's mark comes 1.5 s after it begins, in place of 0.5, and the wheel holds while a reciter talks. The bar of 2 s for nine ayahs in ten is missed (2.1 to 3.3 s), and four reciters of seven are followed for less than 95% of the time. Whether those bars give way to "never a guess", or the engine waits for something better.

### Consequences

- Good: over 32 hours of recitation by seven reciters the wheel never jumped to an ayah that was not being recited, and never showed a wrong one for longer than 2.8 s; and in the owner's own case, a reciter who stops to explain, the wheel holds in twelve talks of twelve. They are a made voice's.
- Good: no model and no library is added to the app, only the reading of a few words; and one place is measured and changed.
- Bad: with a second voice close to the reciter it loses him and holds. A person moves the wheel then.
- Bad: ayahs of a few words may be passed over (138 of 6,242).
- Bad: a quote of more than four words, recited well, from inside his own portion still moves the wheel, as going back does.
- Bad: after a person's word the wheel may hold for longer than it did, since a jump cannot take it. It says so, and the next press ends it.
- Neutral: whoever holds the Mac holds the reciter's sound for as long as it takes to hear it. Nothing of it is written.

### Confirmation

`tooling/tracking-check` over sets A, B and D gives the result's numbers again; `words.py` refuses another reference; the tests of the lock and of the program that hears the reciter ([testing/verse-tracking.md](../testing/verse-tracking.md#4-where-it-runs)); and the five rehearsals of the testing page, before it is switched on.
