# 0069 — The study of a word: what a place and a form are, and a collection is a study

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner, who asked for the study to be designed again and agreed to the designer's answer and its order ("Yes go on", ADR 0067); the designer (Q8, C1, C1b, C5, Q1c, `STUDY.md`); how it is counted, kept and closed is engineering's (Claude)
- **Tags:** study, search, data, migrations, modules, licences
- **Extends:** [0012](0012-study-engine.md), [0067](0067-round-6-study-wallpapers-and-clips.md)

## Context and problem statement

Round 6 draws «دراسة» around one act: a person takes a word and walks through every place it stands in the Quran. This is its first version: an ayah and its words, a word and its places, the walk, and the shelf's studies. It needs answers the design does not give: what is one place, what is one form, where a study is kept, and how it stays out of a version for everyone until there is leave for the data it rests on.

## Decision drivers

- **The search and the study never say two numbers for one question.**
- **Nothing a person has kept is moved, and nothing of it can be lost.**
- **Nothing of the study reaches everyone by accident** before the written leave (ADR 0067).

## Decision outcome

**A place is one printed word.** Where the Mushaf prints a call joined to its word, that is one place. The search counted it twice; it was mended, so that both say one number ([search-rules §10](../specs/search-rules.md)).

**A form is a lemma with its marks, and its root.** The search reads letters, and would join «عِلْم» with «عَلِمَ» and «عَلَّمَ»: 327 spellings of one root hold more than one form. Whoever studies a word studies it by itself. A word that has a root and no form in the data opens its root; a word with neither is studied by the way it is written.

**A collection is a study.** They are one thing under a new name. The tables and their ids stay as they are, and migration 2 only adds a table, `study_word`: a study's words, their order, and where each walk stopped. A study kept apart from the collections would have left people with two lists of the same ayahs.

**«دراسة» is a module of its own, `:feature:study`.** `modules.md` gave Q8 to the reader when it was a switch of the reader's page. Now three pages are opened from the reader, the search and the shelf, and the reader draws none of them.

**One switch says whether the study is open: `StudyDoor`.** The build gives it a resource, `study_open`: true in a version for early phones and in a developer's build, false in every other. Closed, the ways to the study's pages are not drawn, and a study is the list of ayahs it always was. Its name on the shelf is «دراسة» in every version, since a name cannot differ between two versions of one app's data.

### Alternatives

- **The study's forms by letters, as the search's:** one number everywhere, and the wrong word studied. The proof holds the two together instead: the forms of one spelling add up to what the search finds.
- **The access list of ADR 0040 as the switch:** it is the service's answer and can be changed for a published version. What is asked here is that the file handed to everyone does not offer the data's use at all.

## Consequences

- **Good:** every number on the study's pages is counted a second time from the source files, over the whole Quran (`WordStudyProof`).
- **Good:** a phone at schema 1 or 2 opens with everything it had. Tested from every kept schema, and through a kill in the middle of the migration.
- **Cost:** the search's count of places fell by the joined calls. Its ayahs did not change.
- **Cost:** people who know «مجموعة» meet «دراسة».
- **Risk:** the data of the roots and forms has no written licence yet. The switch keeps the study from everyone; it does not settle the question, which also covers the search by root.

## More information

- [The study's pages](../specs/screens/study.md); `design/v10/STUDY.md`; [the search's rules](../specs/search-rules.md), section 10; [what the app keeps](../testing/README.md#changing-what-the-app-keeps).
