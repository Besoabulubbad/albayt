# Testing the Quran: reader, listening and search

The Quran section is the core of an app for people who study. A wrong word, a lit ayah that drifts from the recitation, a line that overlaps, or a tap that does the unexpected each cost the reader's trust. This page says how every change to it is tested.

It applies to `feature/mushaf`, `feature/quran-hub`, `core:quran`, `core:audio`, the reader's parts of `core:designsystem`, and the recitation function. It is one page of [the testing strategy](README.md), and adds to the [quality bar](../guides/quality-bar.md) without replacing it.

## The rules

1. **A bug becomes a test first.** It is reproduced in the lowest layer that can show it (unit, ViewModel, UI), then fixed. The PR names the test.
2. **Check what the reader perceives, not what the code believes.**
   - The engine being "at the timing" proved nothing when the timings were wrong. The audio check compares timings with the audio itself.
   - A line that "fits by arithmetic" proves nothing if its words overlap on a device. The page check lays the pages out.
   - Proofs that the search engine follows its rules proved nothing about the rules. «الجذر» found nothing for 626 of the 1,642 roots, as the rules then said, and the search key left the results behind the keyboard (owner, 2026-12-22). So: test what a person means by each choice, over everything they could type, and test the screen as they use it.
3. **Every reader change is tried live** on the emulator, with recorded checks (positions, titles, screenshots), and on a phone before release.

## Layers

| Layer | What it covers | Where | When |
|---|---|---|---|
| Unit | The Quran engine, search rules, the domain, `RecitationPlayer` (scope, ranges, repeat, seeks), reading settings, selection rules | `commonTest` of each module | Every PR |
| Whole-Quran proofs | Search is exact on all 6,236 ayahs ([search.md](search.md)) | `:core:quran:testAndroidHostTest -PsearchProof=true` | Every search, data or source change (CLAUDE.md) |
| ViewModel | Every reader interaction: tap, re-tap, long press, play the selection, close, full screen, follow the recitation, open elsewhere | `MushafViewModelTest`, `SearchViewModelTest` | Every PR touching the reader or search |
| Compose UI | Real taps and long presses on the page and the ayah bar, asserted from the semantics tree: which ayahs are selected, the bar's actions, and that the bar never covers the selection | `runComposeUiTest` in `feature/mushaf` tests | Every reader UI change |
| Screen reader | What TalkBack and VoiceOver are given for a page, read from the semantics tree over the real Mushaf, all 604 pages: each ayah is one stop that says its name and then its words from the verse data; the stops follow the page's order; no code of a page font is in any node; no word is given twice; activating a stop does what a tap on the ayah does. With `QPC_WOFF_DIR` set the pages are drawn with the real page fonts, otherwise with Digital Khatt | `ScreenReaderTest` in `feature/mushaf` (the real pages); `PageReadingTest` and `PageStopsTest` in `core:designsystem` (the components and the rules) | Every change to `PrintedPage`, to a component that draws a verse, or to how the reader fills its page |
| Journeys | The real screen over the real Quran, used as a person uses it: they type, press the keyboard's search key, and must see the right results with the keyboard gone; after a search that finds nothing, the next one works; every dead end offers a way on | `SearchJourneyTest` in `app:shared` | Every PR |
| Page rendering | All 604 pages of the 1405H printing, at 4 widths × 3 font scales: no word wider than its share of the line, no line wider than the page or taller than its slot | Host test in `core:designsystem` (real fonts when present, Digital Khatt otherwise) | Every change to `PrintedPage`, the fonts or the layout |
| Screenshots | Light/dark × 100/130/200% × 320/390 dp | Roborazzi, Android and iOS | Every visual change; new baselines only when reviewed |
| Recitation data | A reciter's timings against its audio (pauses at ayah ends, length) | `tooling/recitation-check` | When timings or the reciter change, and before release |
| Performance | Budgets: no frame over 16 ms after first draw on cold start and the first Quran tab; search results within 150 ms of the last key; page turn within 100 ms. Baseline profiles from the same flows | Macrobenchmark module | Every change to start-up, the reader or search; before release |
| Ease of use | Scripted student flows: open a surah, read, select, play, copy a range, leave for another place and return to the same page, full screen, search simple then advanced | Maestro flows run on the emulator | Before each merge to the reader or search; before release |
| On a phone | The same flows on a real device (the owner's SM-S931B when allowed) | Manual, recorded in the PR | Before release; for bugs seen only on a device |

## Live checks on the emulator

The live checks follow the method that found the listening bugs:
- **Positions:** read the engine's position from `dumpsys media_session` and the UI from `uiautomator dump`, bracketing each UI read between two position reads.
- **Expected values:** compare against the data. For the recitation that's the ayah timings; for search, the expected ayahs.
- **The record:** paste the table into the PR. Failures become tests (rule 1).

## Ease of use: what each reader PR checks

- **One tap does one thing:**
  - tap an ayah to select it;
  - tap it again to unselect;
  - tap between words to clear.
- **Nothing covers what the reader is looking at:** the ayah bar sits beside the selection, never over it. It shows only on a page that holds part of the selection, and comes back with that page (owner, 2026-12-22).
- **Every action is undoable or harmless:** save, then unsave; selection never deletes anything.
- **The reader never loses its place:** leaving for another place and coming back, opening search, rotating, or the app being killed leaves the page and the reading where they were.
- **Large text and small screens:** checked at 200% and 320 dp.
- **Screen readers:** every action is announced and reachable with TalkBack and VoiceOver. A page is read ayah by ayah, in the words of the text, never in a font's codes (below).

## Screen readers

The page fonts reach each word through a code that is not the word's letters (ADR 0013). A screen reader given what is drawn would read those codes. So what is drawn and what is read are kept apart where verses are drawn, in `core:designsystem`, and the rule is checked on every page:

- **A word is two things:** what its font is given, and its own letters from the verse data (`PrintedWord`). Only the letters reach a screen reader, whichever font draws the page.
- **An ayah is one stop,** however many lines it crosses. It says the ayah's name as its sheet does («البقرة ، الآية ٢٥٥»), then its words in order. The end mark is not read: the name says the number. A surah's band and the basmala are stops of their own, in their places.
- **The order is the page's:** top to bottom, right to left, whatever areas the stops take.
- **A stop acts as its ayah:** activating it selects the ayah, a long press marks a range, and a selected ayah is said to be selected.
- **Nothing drawn changes.** The stops draw nothing and take no touch.

The tests read the semantics tree, which is what TalkBack and VoiceOver are given. They cannot hear. Before a release, and after any change here, a person checks on a phone with TalkBack, with the page fonts on the device:

1. Open a page and move forward: each move lands on one ayah and reads its name, then its words in Arabic. No letters are spelled out, and nothing is read twice.
2. The order is the page's order, also where short ayahs share a line (page 604) and where a surah starts in the middle of a page (page 106): the band, the basmala, then the ayahs.
3. Touch the page and move the finger: the ayah under it is read.
4. Double-tap an ayah: it is selected and said to be, and the ayah bar's actions can be reached. Double-tap again: it is cleared.
5. Double-tap and hold another ayah: the range between the two is selected.
6. Start a recitation: the page still reads the same, and the page turns with the recitation.
7. Pages 1 and 2, and a phone on its side: the same.

## Done means

A Quran change is done when:
- its tests in each relevant layer pass;
- the local gate passes (`check buildHealth`, the iOS tests, `xcodebuild`);
- the live checks are recorded in the PR;
- for user-visible changes, screenshots are reviewed.
