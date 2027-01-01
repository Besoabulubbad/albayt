# 0073. A person's findings keep every wording, and «دراسة» has a lock

- **Status:** accepted
- **Date:** 2027-01-02
- **Deciders:** engineering, inside ADR 0067 and the designer's round 6

## Context

The last part of «دراسة» ([ADR 0067](0067-round-6-study-wallpapers-and-clips.md), update 6) is what a person makes of what they gathered: a question, sections, findings, ties between studies, a note on a root, and the whole study as text. The design (Q9 to Q9e, Q8c, C4) asks that a finding keep its earlier wordings. It does not say when a wording ends and the next begins, and a finding is kept as it is typed, so that had to be decided.

The design also draws the lock (Q8L): the owner may close «دراسة», open it for some people or for everyone (O6, [ADR 0040](0040-roles-and-access.md)). The service has kept that choice since December, and nothing in the app read it.

## Decision

**What is kept.** Eight new tables, in schema version 4: the study's question, its sections, the ayahs of each, the ties, the findings with the ayahs they rest on, their earlier wordings, and the notes on roots. They are apart from the collections' own tables, which are not changed.

**One visit is one wording.** What is typed from the moment a finding's page opens until it is left replaces the wording that stood when it opened, once. The one that stood then is kept as an earlier wording. So a wording is what the person left, never half a word.

- **An emptied field keeps nothing in the words' place:** the finding goes back to the words it had as the visit began. Deleting a finding is a press of its own, and asks.
- **Bringing an earlier wording back** keeps the present one among the earlier ones. Nothing is lost by it.
- **A finding left with neither words nor ayahs is none,** and goes.

**All of it stays on the phone.** Nothing of a question, a section, a finding or a note on a root is sent, counted, logged or reported.

**The lock is read from the house.** `StudyDoor` has two words: `open`, which the build says (ADR 0069), and `locked`, which the service says for the person signed in. A phone where nobody is signed in, or that the service has not answered, goes by the build: the app asks the service nothing for a visitor. «Not said» and «nothing is open» are two different answers, in the seam and in what the phone remembers.

**Closed, what the person made stays theirs.** Their studies, sections, findings and notes open and change as before, and a kept search opens its results as the simple list. What closes is the ways to study: «ادرس», «الدراسة مباشرة», the three tools of the shelf, a word of a study, «ادرس هذه الكلمة», and the new advanced search, whose place the old one takes.

## Consequences

- A phone updated from any published version gets the tables empty (`3.sqm`), and a phone that began with this version has the same schema (`KeptSchemaTest`).
- The lock is a matter of what is shown. Everything of «دراسة» is on the phone already, so there is nothing behind it for the service to refuse; it is not a protection of anything secret.
- An owner can close «دراسة» on the early versions today, without a new version, within the time a phone takes to ask its house again.
- A person inside a page of «دراسة» when it closes finishes that page.

## Alternatives considered

- **A wording for every pause in typing.** Rejected: the list would be full of halves of sentences.
- **A button that keeps a wording.** Rejected: whoever forgets it loses what the design promises to keep.
- **Closing the whole study with the lock,** the person's own findings with it. Rejected by the design, and rightly: what a person wrote is never behind a door.
