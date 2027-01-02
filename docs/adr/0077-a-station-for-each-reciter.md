# 0077. A station for each reciter, chosen on its own, and the time read from the host its sound comes from

- **Status:** accepted
- **Date:** 2027-01-02
- **Deciders:** the owner ("support radio with each reader", 2 January 2027); engineering for the rest
- **Extends:** [ADR 0052](0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md), whose way of working out what is on air holds for every station, and [ADR 0076](0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md)
- **Supersedes:** the sentence of ADR 0076 that keeps the radio to علي جابر

## Context

The radio had one station, علي جابر's. Since 0.44.1 the app has a second reciter, and one more comes with each version. The owner asked for the radio with each of them.

What is on air is worked out on the phone from a table and the clock. Two things of that were علي جابر's alone. His table is made when the app is built, from Quran Foundation's timings. And the phone's clock is corrected by the time our `recitation` function gives with its answers, which is asked for his surahs only.

## Decision

**Every reciter in the app has a station,** and a new reciter brings theirs with them. Its table comes from the reciter's own times, already in the app: a surah is on air from the beginning of its file to the end of its last ayah. Every loop began at the same moment as the first one's, 1 January 2026 at 00:00 UTC.

**The station is a choice of its own,** kept on the phone, and is علي جابر's until the person chooses. It is not the reciter of the Mushaf's page: a person may study with one and have another's station on. It is one choice for the card, the radio's page, the docks and the widget.

**Changed while the radio is heard, the new station is joined where it is now,** and the listening goes on as one.

**The sound comes from the reciter's own places,** as in the Mushaf: the phone's file if it is there, otherwise mp3quran.net, otherwise our own copy.

**The time is read from the host the sound is about to come from,** for a station that our function is not asked for. The head of the same file is asked for, with nothing added to it, and its `Date` is the time. It is asked only while the clock has no answer newer than an hour, and waited for no longer than a second and a half. With no answer the phone's own clock serves, as ADR 0052 has it.

## Consequences

- Two phones on one station hear the same moment within the same 2 seconds, whichever reciter it is.
- mp3quran.net sees one more request, for a file it is about to be asked for anyway. It learns nothing by it that it did not.
- A new version that changes a reciter's table moves that station for the phones that have it, until the others update. The version's notes say so, as before.
- The choice of a station is not counted until the tracking plan names it.
- The first station's code inside the app is now the reciter's own. Nothing kept on a phone held the old one.

## Alternatives considered

- **The radio follows the reciter chosen in the Mushaf.** Rejected: a person who changes the voice to study one ayah would find another station at night.
- **Asking our function for the time.** Rejected: it would make the radio of every reciter wait for a server of ours, which ADR 0052 was written to avoid.
- **Starting each loop at another moment,** so that the stations are never on the same surah. Not needed: the recitations differ in length, and the stations part by themselves.
