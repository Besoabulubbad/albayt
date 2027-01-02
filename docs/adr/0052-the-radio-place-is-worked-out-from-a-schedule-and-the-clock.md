# 0052 — What is on air is worked out from a schedule and the clock, on the phone

- **Status:** accepted
- **Date:** 2026-12-25
- **Deciders:** the owner (what the radio must do), engineering (how; the owner: "you decide")
- **Tags:** radio, listening, privacy, server
- **Supersedes:** the part of [0038](0038-design-v10-answers.md) ("The radio (also decided)"), of the plan's stage 4 and of the brief §6.2 that puts "what each station plays now" in a value in Firebase; and [0031](0031-v9-main-page-radio-moon.md) stands again in its idea, with the changes below

## Context and problem statement

The radio is one station per reciter that recites the Quran from its first surah to its last and begins again, and every phone that joins hears the same moment. Design v10 put that moment in "a value in Firebase that says what each station plays now", kept moving by something on a server (ADR 0038); an owner's note of 23 December spoke of a small service of ours on the team's Mac. Stage 4's map set the choices side by side and found three things: a stored value cannot keep up with the short surahs (twenty of the last juz's surahs end within a minute); anything that must be kept moving is a thing that can stop; and a request for "what is on air" tells a server that this address was listening then.

Asked on 25 December 2026, the owner wrote:

> "the radio can be run locally or from Quran foundation. We need something that keep the radio verses moving and whenever someone want to listen, he will get which Surah and verse and reciter and will play it."

So he asks for two things and leaves the rest: a "now" that keeps moving by itself, and that any phone, at any moment, can know the reciter, the surah and the verse on air and play it. The sound may come from the phone's own files or from Quran Foundation.

## Decision

- **Nothing is stored that has to be kept moving. Time moves it.** A station is a table (for each surah, where its time on air begins in its file and how long it lasts) and one fixed moment at which its loop began. From these and the present moment the place on air is worked out exactly: the surah, and how far into it (`RadioSchedule`, built and proven in stage 4's first version). The loop is taken as running for ever in both directions, so there is no moment without an answer.
- **It is worked out on the phone.** The table and the loop's start are in the app, made at build time from the reciter's own timings, the same ones the reader's recitation uses. No phone asks anyone what is on air, so nobody is told who is listening, and there is no service of ours that can stop.
- **The verse** on air is worked out the same way, from the surah's timings the phone already has for the reader. The radio's screens show the surah, as the board draws them; «افتح السورة التي تُتلى» opens the Mushaf at the verse.
- **Whose clock.** The phone's, corrected. Whenever our `recitation` function answers (it is asked for a surah's address as the reader's recitation asks it), the answer's own time is read, and the difference from the phone's clock is kept for as long as the app runs, measured against a clock that does not jump when the person changes the phone's time. With no answer yet (every surah downloaded, or no connection), the phone's own clock is used as it is.
- **So the radio can play with no connection,** from downloaded surahs. ADR 0038 accepted that it "needs a connection even to know where it is"; that is no longer so. «الإذاعة تحتاج اتصالًا» is said only when the surah on air is not on the phone and cannot be fetched.
- **What a surah's time on air is:** from the beginning of its file's recitation (what is recited before the first ayah is on air too) to the end of its last ayah. What a file holds after its last ayah is never on air. A start the timings give below zero is taken as zero.
- **The sound** is the phone's own file when it has the surah (ADR 0034), and otherwise Quran Foundation's stream, fetched as the reader's recitation fetches it, credited as it is, never rehosted (ADR 0007). The owner allows a station to stream from it.
- **"The same moment" is a number:** two phones that both have a corrected clock are within 2 seconds of each other (the answer's time has a resolution of one second, and a phone is left alone while it is within 2 seconds of the air: stage 4's player). It is measured in the stage's proof.
- **A station is a release, for now.** A second reciter needs his timings studied as the first one's were; when there is one, his table joins the app. (Since 2 January 2027 every reciter has a station: [ADR 0077](0077-a-station-for-each-reciter.md).) Stations added without a release wait for the owner's page (O8) and a service.

## Consequences

- Good: no server to run, to pay for or to fail; nothing new is sent or logged; the radio works on a train with downloaded surahs.
- Good: what the owner asked for is true at every moment, also at 3 in the night ten years on: the test walks the loop that far.
- Bad: a phone whose clock is wrong and that has had no answer from the function plays another moment than its neighbours, without knowing. It is right again with the first answer.
- Bad: two phones side by side can be a second or two apart, and sound like an echo. Closer needs a time source finer than a second, which is a later choice.
- Bad: changing a reciter's table (new files, corrected timings) changes what every phone plays at the moment its update is installed, and for a while two versions of the app are on different air. A table is therefore changed rarely and its change is said in the version's notes.
- The plan's stage 4, ADR 0038's paragraph and `docs/testing/README.md`'s line on the radio are brought in step with this in the change that builds it. `:core:firebase` holds no "on-air value".

## Confirmation

- `RadioScheduleTest` and `RadioRealTableTest` (the place for any moment; ten years on against a surah-by-surah walk; both loop lengths).
- A test that the table in the app is the one the timings give, so the two cannot part.
- Two players given clocks that differ, each corrected by the same answer, report the same place.
- A changed phone clock does not move the radio while the app runs.
- The stage's proof on two phones: the difference heard, measured.

## Links

- ADR [0007](0007-recitation-audio-quran-foundation.md), [0031](0031-v9-main-page-radio-moon.md), [0034](0034-recitation-downloads.md), [0038](0038-design-v10-answers.md), [0051](0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md); `docs/specs/stage-4-map.md`, open points 1 to 5, 7 to 10, 13 to 15, 18
