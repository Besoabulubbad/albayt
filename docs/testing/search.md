# Testing the search

People trust a search over the Quran to find every ayah that holds what they typed, and no other. One missed ayah or one that does not belong is a failure of the app, not a detail. So the search is not tested on examples: it is **proven over the whole Quran**, and nothing about it changes without that proof being run again (owner, 2026-12-02 and 2026-12-23).

It applies to the search engine in `core:quran`, its rules, the Quran's sources, the database build, and the search screens. It adds to [the testing strategy](README.md).

## The promise we test

1. **Nothing missed.** Every ayah that fits the rules for what was typed is in the results.
2. **Nothing extra.** No ayah is in the results that the rules do not give.
3. **Right where it is drawn.** Every highlight covers exactly the words that matched, and every count on screen is true.
4. **The same for every way of typing it:** with or without marks, in any spelling the printed text uses, finished or still being typed.
5. **What was meant.** A person who types words of an ayah, unfinished or with one mistake, finds that ayah, among few others (owner, 1 January 2027).
6. **Fast enough to feel instant,** with the results in their printed shape.

## How it is made provable

- **The rules are written first.** [specs/search-rules.md](../specs/search-rules.md) says, in words, what matches what. A change to the search starts there, with its numbers computed again.
- **Two builders, one answer.** The engine in the app and a second program, the oracle, are each written from the rules. The oracle reads the raw sources itself and shares no code with the engine. For every question the two must give the same ayahs.
- **Every case, not a sample.** The Quran is finite: 6,236 ayahs, about 18,000 different words, 1,642 roots. The proofs ask about all of them.
- **A harness that is tested too.** `HarnessBitesTest` plants known faults and checks they are caught. A test that cannot fail proves nothing.

- **The meaning is measured, not claimed.** Agreement between two builders proves the rules are kept; it does not prove they are good rules. So words of every ayah are typed the ways people type them, and the ayah they came from must be found ("Intention", below).

## The layers

| # | Layer | What it proves | Where | When |
|---|---|---|---|---|
| 1 | Unit tests | Each rule on small, named cases: normalisation, attached letters, the open taa, one-letter words, references | `commonTest` and host tests of `core:quran` | Every PR |
| 2 | Golden numbers | The numbers people quote, such as how many ayahs hold a phrase at each step | `SmartSearchGoldenTest`, `ManualSearchGoldenTest`, against section 9 of the rules | Every PR |
| 3 | **The proofs** | The engine equals the oracle over the whole Quran, and brings the ayah that was meant | Fourteen proof classes, run with `-PsearchProof=true` | Every change named below |
| 4 | ViewModel | What the screen does with a result: counts, the step that answered, the ways on when nothing is found | `SearchViewModelTest` | Every PR touching the screens |
| 5 | Journeys | The real screen over the real Quran, used as a person uses it | `SearchJourneyTest`, 16 journeys; `SearchBeforeTypingJourneyTest`, 2 | Every PR |
| 6 | Drawing | Results in each of their three forms (ADR 0050): the whole verse, the right words lit, nothing cut | `SearchDrawingTest`, `PlainVerseTest`; screenshot tests | Every change to the result list |
| 7 | Speed | Results within the bar, on a mid-range phone; on the developer's machine, never twice as slow as measured | Macrobenchmark; `SearchSpeedTest` | Every change to search or its list; before release |
| 8 | On a phone | The same journeys with a real keyboard | By hand, written in the PR | Before a stage is called done |

### 3. The proofs

Each line is one question asked of both builders for every case, and each must end with **0 problems**. A difference in the ayahs found, in their order, or in a single highlighted word is a problem. The simple search is asked for every reading a chip opens, not only for the one it shows first:

| Proof | Cases |
|---|---|
| Every word, and every drawing of every word | 18,242 words, 154,865 drawings |
| Each drawing, three ways | 154,865 drawings |
| Each word, six ways | 14,614 words |
| Words typed four ways | 3,000 words |
| Dictionary forms | 4,361 forms |
| Every root | 1,642 roots |
| Words misspelled by one letter | 13,503 words |
| Unfinished words, as while typing | 31,243 |
| Words and pairs cut while typing | 14,504 words, 3,000 pairs |
| Neighbouring pairs and whole ayahs, in two parts | 23,107 pairs, 3,118 ayahs |
| Pairs of words, by what each choice of the advanced search means | 300 pairs |
| Random searches as a person would set them, simple | 3,000 |
| Random searches as a person would set them, advanced | 3,000 |
| Every place: each surah, juz and hizb | all |
| The search of whoever studies (§11): every writing the Mushaf has of a word, every writing of every form, every form and root, every word as typed and by its marks | 14,867 writings, and all |
| The same search at random: up to four words, every way, tie, place, standing and a word left out | 8,000 |
| Words together (§12): the three lists of every form, and the places their rows open | 4,794 forms, 359,892 rows, 290,279 opened |
| The first rows of every form, against the search that asks the same of the two words | 20,547 pairs |
| Two words compared: three lists that share no ayah and are together every ayah of either | 3,000 pairs |
| The ayahs like every ayah, and every run that ayahs share with all its places | 6,236 ayahs, 2,181 runs |
| References and quick open: every ayah in every form the rules allow, every page, juz and hizb, ranges in both directions, and the places just outside them | all |
| Every word as written with its marks, every root and lemma, every whole ayah as a phrase, with the highlighted words compared one by one | all |

**Intention.** From every ayah long enough, one run of its words, typed in each of these ways. The ayah they came from must be in the results at least as often as the line says, and nine searches in ten must give ten ayahs or fewer. One question in four is also put to the oracle.

| Typed | Searches | The ayah meant is found |
|---|---|---|
| Three to five words as they are | 5,610 | 100%, and never less |
| The last of two to five words begun, while typing | 5,744 | 99.4%, at least 99 |
| The last of three to five words begun, and search pressed | 5,582 | 99.9%, at least 99.5 |
| Four to six words, one of them another word | 5,135 | 99.7%, at least 99.5 |
| Five to seven words, one left out | 4,719 | 99.1%, at least 99 |
| Four to six words and one too many | 5,135 | 99.98%, at least 99.9 |
| Three to five words, a letter of one wrong, missing or extra | 5,457 | 99.4%, at least 99 |
| The opening «و» left out | 421 | 100%, and never less |
| An opening «و» too many | 3,408 | 98.0%, at least 98 |

Together: 41,016 of 41,211 (2 January 2027). Of the 195 not found, 127 were typed exactly as another ayah has the words, and that ayah was shown. The other 68 had a mistake that brought them nearer to another ayah, or whose words are also apart in one.

- **The count of cases is part of the proof.** Each line prints how many it checked. A proof that checked fewer than the line above says has not passed.
- **A problem is never waved through.** A difference between the engine and the oracle is a fault in the engine, in the oracle, or in the rules. It is found and fixed; the proof is not edited to pass.

### When the proofs must run

Before any PR that touches one of these, on the developer's machine, with the result in the PR:

- the search engine, the oracle or their tests;
- `docs/specs/search-rules.md`;
- the Quran's sources, or the build of the database (the text, the morphology, its repairs);
- the Kotlin compiler or a library the engine uses;
- the way a result is drawn, or the reader in `core:quran` that gives a result its words (ADR 0036, "Confirmation"; ADR 0050).

They take about fifteen minutes and do not run on GitHub.

### 5. Journeys

Tested as a person searches, on the real app graph and the real Quran:

- They type, press the keyboard's search key, and see the right results with the keyboard gone.
- After a search that finds nothing, the next one works.
- Every dead end offers a way on, with its count, and that count is true when followed.
- A number alone, a surah's name, and a surah with a number each open the right place.
- A typed place has one row that says where it is, in the Quran's own numbers: «الآية ٥٢ من ٧٨» for «الرحمن ٥٢».
- A recent search is removed alone, and another is searched again from its row.
- Each choice of the advanced search does what its words say.

### 6. Drawing

A result shows its verse in one of three forms (ADR [0050](../adr/0050-search-results-in-three-forms.md)): the printed shape, which the app starts with, ordinary text with its marks, or ordinary text with them hidden. In all three a highlight covers whole words.

- **The words lit on screen are the words the engine named.** The proofs already compare every highlighted word with the oracle's. `SearchDrawingTest` then draws the real search screen over the real Quran, in each of the three forms, for seven searches: one word, a phrase, a root, a word of page 1, a word of page 2, the longest verse (البقرة ٢٨٢) and a call that the Mushaf writes as one word; and the page of the advanced search of «دراسة», for a root. For every result on screen it reads back what was drawn and holds it against the engine's answer and the verse data:
  - the words drawn are the whole verse, in order;
  - the words drawn as matches are exactly the engine's ranges;
  - no word is cut, leaves its verse's room or leaves the screen, and the end mark never starts a line;
  - a screen reader is given where the verse is, then its own words with their marks, once, and never a font's code.
  With QPC_WOFF_DIR set it draws the printed shape with the pages' own fonts; without it, with Digital Khatt.
- **Hiding the marks hides marks only.** `PlainVerseTest` goes through all 6,236 verses: with the marks hidden no combining mark is left; what is left is the source's own characters in the source's order; every character taken out is one of the marks named (U+064B to U+0652, U+0670, U+06D6 to U+06ED); every space stays; and the search counts the same words in both, so its ranges name the same words. A verse shown as text is the data's own tokens, less only the basmala's line before a surah's first ayah.
- **A verse needs one font.** `QuranReaderTest` holds that no ayah is printed across two pages, so the font of an ayah's page holds all its words.
- The count line counts matches and ayahs, and equals the oracle's counts.
- Screenshots of the list in each form, light and dark, at 100%, 130% and 200% text, at 320 and 390 wide. With QPC_WOFF_DIR set, `RealResultsPictures` also draws the board's own search over the real Quran with the pages' fonts, at 360 and 412 wide, at 100% and 200%, light and dark, into `feature/quran/build/real-results/`: pictures to look at and to send to the designer, not kept ones.

### 7. Speed

| Measure | Bar |
|---|---|
| From the last key to the results on screen | Within 150 ms, 95 times in 100 |
| The first search after the app opens | Within 300 ms |
| Scrolling the result list in its printed shape | No frame over 16 ms |
| Opening a result on its page | Within 100 ms |

Measured on a mid-range phone in a release build, with the page fonts on the device. The first-search bar is a starting value, set once from the first measured run. A bar is never loosened without an ADR.

**On the developer's machine,** `SearchSpeedTest` runs with every check: the real ViewModel over the real Quran, from a settled query to its first twenty results ready to draw, for a rare word, a common word and a phrase of two words. It times every form: the printed shape with the pages' fonts on the device and without them, and the two text forms. In the printed shape, the one the app starts with, each may take at most twice what it took on 24 December 2026 (0.45 ms, 3.5 ms and 2.5 ms: the fastest of many runs on a Mac with Apple's chip, inside the whole check, where it runs beside every other test; alone it takes about half). It is a guard against a change that quietly slows the search, not the phone's bar: the phone is the benchmark's.

## Done means

A search change is done when the rules page says what it does, the proofs pass with 0 problems and the PR shows their case counts, the journeys pass, its drawing is reviewed, and its speed is measured.
