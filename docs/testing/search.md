# Testing the search

People trust a search over the Quran to find every ayah that holds what they typed, and no other. One missed ayah or one that does not belong is a failure of the app, not a detail. So the search is not tested on examples: it is **proven over the whole Quran**, and nothing about it changes without that proof being run again (owner, 2026-12-02 and 2026-12-23).

It applies to the search engine in `core:quran`, its rules, the Quran's sources, the database build, and the search screens. It adds to [the testing strategy](README.md).

## The promise we test

1. **Nothing missed.** Every ayah that fits the rules for what was typed is in the results.
2. **Nothing extra.** No ayah is in the results that the rules do not give.
3. **Right where it is drawn.** Every highlight covers exactly the words that matched, and every count on screen is true.
4. **The same for every way of typing it:** with or without marks, in any spelling the printed text uses, finished or still being typed.
5. **Fast enough to feel instant,** with the results in their printed shape.

## How it is made provable

- **The rules are written first.** [specs/search-rules.md](../specs/search-rules.md) says, in words, what matches what. A change to the search starts there, with its numbers computed again.
- **Two builders, one answer.** The engine in the app and a second program, the oracle, are each written from the rules. The oracle reads the raw sources itself and shares no code with the engine. For every question the two must give the same ayahs.
- **Every case, not a sample.** The Quran is finite: 6,236 ayahs, about 18,000 different words, 1,642 roots. The proofs ask about all of them.
- **A harness that is tested too.** `HarnessBitesTest` plants known faults and checks they are caught. A test that cannot fail proves nothing.

## The layers

| # | Layer | What it proves | Where | When |
|---|---|---|---|---|
| 1 | Unit tests | Each rule on small, named cases: normalisation, attached letters, the open taa, one-letter words, references | `commonTest` and host tests of `core:quran` | Every PR |
| 2 | Golden numbers | The numbers people quote, such as how many ayahs hold a phrase at each step | `SmartSearchGoldenTest`, `ManualSearchGoldenTest`, against section 9 of the rules | Every PR |
| 3 | **The proofs** | The engine equals the oracle over the whole Quran | Ten proof classes, run with `-PsearchProof=true` | Every change named below |
| 4 | ViewModel | What the screen does with a result: counts, the step that answered, the ways on when nothing is found | `SearchViewModelTest` | Every PR touching the screens |
| 5 | Journeys | The real screen over the real Quran, used as a person uses it | `SearchJourneyTest`, 16 journeys; `SearchBeforeTypingJourneyTest`, 2 | Every PR |
| 6 | Drawing | Results in their printed shape: the right words lit, nothing cut, at every size | Screenshot tests; the check of the answers file's point 2 | Every change to the result list |
| 7 | Speed | Results within the bar, on a mid-range phone | Macrobenchmark | Every change to search or its list; before release |
| 8 | On a phone | The same journeys with a real keyboard | By hand, written in the PR | Before a stage is called done |

### 3. The proofs

Each line is one question asked of both builders for every case, and each must end with **0 problems**. A difference in the ayahs found, in their order, or in a single highlighted word is a problem:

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
| References and quick open: every ayah in every form the rules allow, every page, juz and hizb, ranges in both directions, and the places just outside them | all |
| Every word as written with its marks, every root and lemma, every whole ayah as a phrase, with the highlighted words compared one by one | all |

- **The count of cases is part of the proof.** Each line prints how many it checked. A proof that checked fewer than the line above says has not passed.
- **A problem is never waved through.** A difference between the engine and the oracle is a fault in the engine, in the oracle, or in the rules. It is found and fixed; the proof is not edited to pass.

### When the proofs must run

Before any PR that touches one of these, on the developer's machine, with the result in the PR:

- the search engine, the oracle or their tests;
- `docs/specs/search-rules.md`;
- the Quran's sources, or the build of the database (the text, the morphology, its repairs);
- the Kotlin compiler or a library the engine uses.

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

Results are drawn with the page fonts, so a highlight covers whole words (answers file, point 2).

- The proofs already compare every highlighted word with the oracle's. When the result list is rebuilt with the page fonts (plan, stage 2), a test also checks that the words lit on screen are the words the engine named, for every result of the journeys.
- The count line counts matches and ayahs, and equals the oracle's counts.
- Screenshots at 360 and 412 wide, at 100% and 200% text, light and dark: nothing cut, the marks of two lines never touching.

### 7. Speed

| Measure | Bar |
|---|---|
| From the last key to the results on screen | Within 150 ms, 95 times in 100 |
| The first search after the app opens | Within 300 ms |
| Scrolling the result list in its printed shape | No frame over 16 ms |
| Opening a result on its page | Within 100 ms |

Measured on a mid-range phone in a release build, with the page fonts on the device. The first-search bar is a starting value, set once from the first measured run. A bar is never loosened without an ADR.

## Done means

A search change is done when the rules page says what it does, the proofs pass with 0 problems and the PR shows their case counts, the journeys pass, its drawing is reviewed, and its speed is measured.
