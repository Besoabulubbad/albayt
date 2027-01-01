# 0072 — Words together are counted when a page asks, and ayahs are alike by four words in a row

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner, who agreed to the designer's answer and its order ("Yes go on. Let's do them one by one", ADR 0067); the designer (C3, Q7e, Q8b, Q1c, `STUDY.md` §5.3); where the counting happens, how a run is shown and how a row is kept are engineering's (Claude)
- **Tags:** study, search, data
- **Extends:** [0070](0070-an-advanced-search-is-built-in-steps-and-kept-in-a-study.md), [0069](0069-the-study-of-a-word-and-a-collection-is-a-study.md), [0012](0012-study-engine.md)

## Context and problem statement

The third version of «دراسة» shows what stands beside a word, compares two words, and lists the ayahs close in wording. The design says the neighbours are "made at build". It takes "alike" as it was built, four words or more in a row, and lists the runs themselves on the page of the whole Quran. It leaves open how a run is shown without cutting an ayah, and how any of this is kept.

## Decision outcome

**The neighbours are counted when a word's page opens, not stored.** The words are in memory already for the search. For one form the three lists are one walk over its places; the page of «مِن», the longest of all, stands whole with them in less than half a second on the emulator. Stored, they would be 359,892 rows in every phone's database, and a second copy of a fact that must always equal the first.

**Alike means four words or more in a row,** equal by their letters. It is what the database has held since ADR 0012, and the page says it in those words. A looser measure, shared roots or a likeness in hundredths, would put a number before the reader that they could not check by reading.

**A run is shown in its ayah, lit, and never cut out of it.** The page of the whole Quran's runs is a list of ayahs, the longest run first, each with how many words, in how many ayahs, and which this one is.

**A comparison is three searches** of ADR 0070, so its numbers are the search's own, and each list is kept in a study, walked and grouped as any result is.

**A row of «الجوار» and a run are words of a study,** by codes of their own, as a shape and a search are. Nothing new is stored on the phone, and its schema stays at 3. A run that is kept puts its ayahs in the study.

### Alternatives

- **The neighbours made at build,** as the design says: faster by what is measured above, for a database a good deal larger.
- **Similar by shared roots,** the second half of ADR 0012's line: it finds ayahs close in subject, not in wording, which is another question and not the one the page asks.

## Consequences

- **Good:** every row is proven by a second count over the whole Quran, and its first rows against the search.
- **Good:** no migration.
- **Cost:** ayahs that part after every three words are not found as alike.

## More information

- [The rules](../specs/search-rules.md), section 12; [the pages](../specs/screens/study.md); [the proofs](../testing/search.md).
