# 0070 — An advanced search is built in steps, counted by rules of its own, and kept in a study

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner, who agreed to the designer's answer and its order ("Yes go on. Let's do them one by one", ADR 0067); the designer (Q7, Q7a, Q7b, Q7c, C2, `STUDY.md`); the rules under it, where a search is kept and where it opens are engineering's (Claude)
- **Tags:** study, search, data
- **Extends:** [0069](0069-the-study-of-a-word-and-a-collection-is-a-study.md), [0067](0067-round-6-study-wallpapers-and-clips.md)

## Context and problem statement

Round 6 takes the advanced search out of the panel under the simple search's field and makes it a place: a word, how it is taken, the words tied to it, where it is looked for, and what is left out. It also shows how the Mushaf writes a word (C2). The design leaves open what each tie measures, what is counted when a second word is there, what «كما رُسمت» compares, and where a saved search lives.

## Decision drivers

- **One question has one number,** on the button, on the page, in a study and in the walk.
- **Every number is proven over the whole Quran,** by a second count that shares no code with the first.
- **A search looked for as the Mushaf writes it** must find that writing and no other.

## Decision outcome

**The rules are a section of their own, [search-rules §11](../specs/search-rules.md).** The simple search keeps its steps as they are. What the two share, «كما كتبتها», «كل صيغها» and «الجذر كله», rests on the same words and forms. One difference is deliberate: whoever studies «الزكاة» does not mean «زكاها», so a typed ة is a ة here, or the ت the Mushaf writes for some.

**The places of a search are its first word's,** and those of every word tied to it by «أي منهما». A second word is a condition: it is lit, and not counted. So a search has the same places in «حسب الصيغة», in the walk and in a study.

**«كما رُسمت» compares the letters the Mushaf draws,** without vowel marks. Letters joined to the word's front are allowed, as everywhere. The 14,867 shapes are read from the printed words when they are first asked for, and not stored.

**A kept search is a word of a study.** It is a third kind in `study_word`, by a code of its own. So it is walked, remembers where the walk stopped, and is deleted with its study, with no new table and no migration. A study's card counts searches apart from words. What is kept is the question: its result is counted again each time it is opened.

**It is open where the study is open** (`StudyDoor`). There «بحث متقدم» beside the simple search opens this place, with what was typed. In a version for everyone the panel stays as it was.

### Alternatives

- **One engine for both searches:** fewer rules, but the simple search's results would change for everyone with a study nobody there can open.
- **Keeping the ayahs found instead of the search:** offered beside it («احفظ آياته»), since a person may want the ayahs as they are today to sort and annotate.
- **A table of saved searches outside the studies:** the design keeps them in a study, and two lists would need two places to delete from.

## Consequences

- **Good:** the proof counts every writing of every word, every form, every root and 8,000 searches at random a second time from the source files.
- **Good:** a phone's kept data does not change its shape.
- **Cost:** two advanced searches live in the code until the study is open to everyone.
- **Cost:** the Mushaf's shapes take memory from the first search that asks for them, for as long as the app is open.
- **Risk:** forms and roots rest on data with no written licence yet (ADR 0069).

## More information

- [The pages](../specs/screens/study.md); [the rules](../specs/search-rules.md), section 11; [the proofs](../testing/search.md).
