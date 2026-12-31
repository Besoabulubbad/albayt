# Testing the Quran: reader, listening and search

The Quran section is the core of an app for people who study. A wrong word, a lit ayah that drifts from the recitation, a line that overlaps, or a tap that does the unexpected each cost the reader's trust. This page says how every change to it is tested.

It applies to `feature/mushaf`, `feature/quran`, `core:quran`, `core:audio`, the reader's parts of `core:designsystem`, and the recitation function. It is one page of [the testing strategy](README.md), and adds to the [quality bar](../guides/quality-bar.md) without replacing it.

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
| Unit | The Quran engine, search rules, the domain, `RecitationPlayer` (scope, ranges, repeat, seeks), where a recitation stops by itself and the sleep timer ([below](#where-a-recitation-stops-by-itself)), reading settings, selection rules | `commonTest` of each module | Every PR |
| Whole-Quran proofs | Search is exact on all 6,236 ayahs ([search.md](search.md)) | `:core:quran:testAndroidHostTest -PsearchProof=true` | Every search, data or source change (CLAUDE.md) |
| ViewModel | Every reader interaction: tap, re-tap, long press, play the selection, close, full screen, follow the recitation, open elsewhere; what hides the top bar, what brings it back and what holds it; the bookmark set and taken off, apart from the collections; an ayah put in a collection and taken out; a new collection's name; and what of it is counted. The reading settings: each choice kept and followed from the device, the look read before anything is drawn, and a setting counted once when it changes. The two listening rows, over the app's own settings and player: the rows say what the player holds, each choice reaches it and is kept, a timer that counts shows its time left a minute at a time and no longer when it ends, and none of the ends offered is ever refused. The radio on the Mushaf page, over the app's own radio and recitation: its dock and the ayah on air in every state, the page turning with the air by the recitation's rule, and nothing lit while the ayah is not known | `MushafViewModelTest`, `ReadingSettingsModelTest`, `ListeningRowsModelTest`, `RadioOnPageModelTest`, `SearchViewModelTest` | Every PR touching the reader or search |
| Compose UI | Real taps and long presses on the page and the ayah bar, asserted from the semantics tree: which ayahs are selected, the bar's actions and their order, and that the bar never covers the selection. Keeping: the line of confirmation at the page's foot, its time, and the ayah bar keeping clear of it; the sheet of collections and its checks; the name's field, its done key and its button. The top bar with the test's clock: it leaves 4 seconds after the last touch and on a page turn, a tap outside the words brings it back, its controls are gone for a finger and a screen reader while it is hidden, and the page's own parts stand where they stood. «إعدادات القراءة»: what the sheet holds and no longer holds, what each control asks for and says aloud, the line under «التنزيلات», and the sheet scrolling inside its nine tenths; its two listening rows: where they stand, what a screen reader hears of each, the choices each opens with the one that holds marked, the time left on a timer, and a long value at the largest text on the narrowest phone cutting nothing; and the screen held on only while the reader is in front. Arriving: the open page laid out alone, the pages beside it once it has arrived (the next one first), and at once when the page is moved before that; and a downloaded font's file made a family once. The radio's dock in the player bar's slot: where it stands, what it says, its two targets, and that it never stands with the player bar | `SelectionBarTest`, `KeepingTest`, `BarHidingTest`, `LandscapeTest`, `ReadingSettingsTest`, `ListeningRowsTest`, `KeepScreenOnTest`, `PagesBesideTest`, `RadioOnPageTest` in `feature/mushaf`; `BarHidingTest`, `ReaderInteractionTest`, `KeptFamiliesTest` in `core:designsystem` | Every reader UI change |
| Screen reader | What TalkBack and VoiceOver are given for a page, read from the semantics tree over the real Mushaf, all 604 pages: each ayah is one stop that says its name and then its words from the verse data; the stops follow the page's order; no code of a page font is in any node; no word is given twice; activating a stop does what a tap on the ayah does. With `QPC_WOFF_DIR` set the pages are drawn with the real page fonts, otherwise with Digital Khatt | `ScreenReaderTest` in `feature/mushaf` (the real pages); `PageReadingTest` and `PageStopsTest` in `core:designsystem` (the components and the rules) | Every change to `PrintedPage`, to a component that draws a verse, or to how the reader fills its page |
| Journeys | The real screen over the real Quran, used as a person uses it: they type, press the keyboard's search key, and must see the right results with the keyboard gone; after a search that finds nothing, the next one works; every dead end offers a way on | `SearchJourneyTest` in `app:shared`; `ReaderJourneyTest` there for the reader's top bar, with the phone's own answer on TalkBack, for «لون الصفحة» turning the phone's bars in the reader only and the window kept on only there, and for a sleep timer and an end chosen from the reading settings, said by their rows and held by the player's settings; `ShelfJourneyTest` there for the shelf: the empty shelf's way to the Mushaf, an ayah kept in the reader found on the shelf and opened, and a collection made in the reader found as a card, opened, reordered, renamed, emptied of an ayah and deleted, with the bookmarks left as they were; `RadioJourneyTest` there for the radio on the Mushaf page: the ayah on air lit and moving, read from the picture of the screen, the page turning with it, and «استمع» ending the radio | Every PR |
| Page rendering | All 604 pages of the 1405H printing as the reader draws them, on 5 screens × 3 text sizes, with and without the player, in the pages' own fonts and in Digital Khatt: the words are the verse data's, no word wider than its share of the line or cut, no line wider than the page, and the rest of [the page check](#the-page-check) | Host test in `app:shared`, package `pagecheck`: the real reader over the bundled Quran. Not in `core:designsystem`, which may not read the Quran ([modules](../architecture/modules.md)) | 23 pages with every change; the whole Mushaf with every version, and with every change to `PrintedPage`, the fonts or the layout ([below](#the-page-check)) |
| Screenshots | Light/dark × 100/130/200% × 320/390 dp | Roborazzi, Android and iOS | Every visual change; new baselines only when reviewed |
| Recitation data | A reciter's timings against its audio (pauses at ayah ends, length) | `tooling/recitation-check` | When timings or the reciter change, and before release |
| Performance | Budgets: no frame over 16 ms after first draw on cold start and the first Quran tab; search results within 150 ms of the last key; page turn within 100 ms. Baseline profiles from the same flows | Macrobenchmark module | Every change to start-up, the reader or search; before release |
| Ease of use | Scripted student flows: open a surah, read, select, play, copy a range, leave for another place and return to the same page, full screen, search simple then advanced | Maestro flows run on the emulator | Before each merge to the reader or search; before release |
| On a phone | The same flows on a real device (the owner's SM-S931B when allowed) | Manual, recorded in the PR | Before release; for bugs seen only on a device |

## The page check

The real reader (`MushafScreen`) draws a real page, read by `ReadMushaf` as the reader's ViewModel reads it. Android's own text engine lays the screen out, under Robolectric. Every line is then read back from the laid-out screen and judged. Nothing in the check computes where a word should be.

**How the page is read.** The page gives a screen reader none of what it draws, so the check cannot read the words there. `PrintedPage` tells a probe (`PageProbe`, set through `LocalPageProbe`) of each word as it places it: its line, its place in the line, what was drawn, the style, and where it is. The line, its slot and the page are the layout's own parents of the word. The app sets no probe; a page with none is laid out and drawn exactly as a page with one.

**What it lays out**

- **Five screens,** each the whole screen of the reader, so the page gets the room the bars and margins really leave it: 320 by 568 dp (the narrowest the app is built for), 360 by 780 (the owner's phone class), 390 by 844 (the design's phone), 560 by 800 (the widest column, in the shape of the designer's tablet) and 844 by 390 (a phone on its side, where the page is scrolled). All at 3 pixels a dp.
- **Three text sizes:** 100, 130 and 200%, the phone's own setting.
- **With and without a recitation under way:** the player bar takes height from the page.
- **Two kinds of letters:** the pages' own fonts, when `QPC_WOFF_DIR` names a folder of them (`p1.woff` to `p604.woff`; never in the repository, ADR 0013), kept and made ready the way a downloaded font is; and Digital Khatt, as on a phone whose fonts are still coming down. Without the folder, the tests of the pages' own fonts are reported as skipped, never as passed.

**The page of a live's reciter** ([live.md](../specs/screens/live.md), "The page that never moves") is laid out by the same check, from his own screen (`ReciterPageCheck`), since 27 December 2026: on the owner's own phone as he has it (384 by 780 dp at 450 to the inch, its two bars taken off), his phone's class, the narrowest and the design's. It has two rules of its own. Its letters are never smaller than the reader's on the same screen; and through a whole live in one composition, in every state its foot has, no word moves by a pixel. It has no list of known faults: it has none.

**What it asserts, for every line of every page**

- The screen holds the line's words as the verse data has them: each once, in order, on its own line.
- No word is cut, and none is wider than the room its line gives it.
- No two words of a line overlap; they run from the right.
- The line's words together are no wider than the page.
- Every word is inside its line, the line inside its slot, the slot inside the page, the page inside the screen.
- The slots are equal shares of the page's height, one under the other.
- The page's words are all of one size, never larger than the printed line's width allows (14.7 ems; 9.42 in the frame of pages 1 and 2).
- In its own font, each word is as wide as the font file's own table says at the size it is drawn, within a pixel of letter size and a pixel a glyph. A page drawn in another font, or with a missing glyph, fails this.
- **The page never follows the text size.** At 130 and 200% each line's letters are held against the same line at 100%. Where they differ, the page is laid out a third time, at 100% in the very room it has at the larger text size, to tell two things apart:
  - the letters differ in the same room: the page itself follows the text size, which is a fault;
  - they are the same in the same room: the bars grew with the text and left the page less height. That is a question for the design, and is listed as such.

**What it measures and does not assert**

- **Text taller than its slot.** The fonts' own line (about 1.9 ems in the pages' fonts) is taller than a slot of the printed page (1.55 to 1.6 ems). That is how these fonts are built, and by itself is not something a person sees. Each run prints, look by look, on how many pages the text engine's line is taller than its slot and by how much at most.
- **The ink is not compared.** What a person would see is one line's ink on the next line's, or ink cut at the page's edge. The check reads the boxes the text engine measures, not the drawn glyphs. Glyph bounds alone cannot tell two lines that touch from two lines that nest as they do in print, so no such rule is asserted.

**How to run it**

| Run | Command | Takes | Lays out |
|---|---|---|---|
| With every check | part of `:app:shared:testAndroidHostTest`: `PageCheckTest`, `ReciterPageCheckTest` and `PageCheckBitesTest` | about 30 seconds of the task | 23 pages chosen for what they hold (listed in `PageCheckTest`): 1,380 layouts; twelve under a live, and a whole live on three |
| The whole Mushaf | `QPC_WOFF_DIR=<folder> ./gradlew :app:shared:testAndroidHostTest -PpageCheck=true --tests "app.albayt.app.shared.pagecheck.*"` | about two and a half minutes, one JVM a screen | 604 pages × 5 screens × 3 text sizes × with and without the player × 2 kinds of letters: 36,240 layouts, 542,640 lines, about 5 million words; and under a live, 604 pages × 2 screens × 3 text sizes × 2 kinds of letters: 7,248 layouts |

- **The whole run is done, with the real fonts, with every version** (it is part of the version's check: `QPC_WOFF_DIR=<folder> tooling/check/change.sh --no-format -PpageCheck=true`, [release.md](../guides/release.md)), **and before merging any change to `PrintedPage`, the fonts or the layout:** the page and what it uses, the reader's page and the bars around it in `feature:mushaf`, the page fonts or how they are made ready, the layout data, and the versions of Compose and Robolectric. The PR says it was run and what it found. The fonts are never on GitHub, so this run is done on the developer's machine.
- The whole run's classes are a package of their own (`pagecheck.whole`), which the build leaves out of an ordinary check. A class of it that ran without `-PpageCheck=true` fails at once and says so.

**What it has found**

Run for the first time on 24 December 2026, it found three kinds of fault on real pages:

- **A line wider than its page,** so that its last word was squeezed or cut. In the pages' own fonts: 21 pages on the design phone, 25 on the owner's phone class at 130%, 12 on a phone on its side. In Digital Khatt: at 100%, page 2 on four of the five screens and page 1 on three (its sixth line, which is very likely what the owner once saw on a phone whose page fonts had not arrived); at large text sizes, up to 96 pages. **Mended the same day:** the page's lines are now measured at the very size they are drawn in, and the letters made smaller by the least that makes every line fit. A whole run finds no such line on any page, screen, font or text size.
- **Letters that changed with the text size in the same room:** every page in Digital Khatt; in the pages' own fonts, the basmala's line and a few of the widest pages by up to a pixel. **Mended the same day:** the page's size no longer takes the text size at all. A whole run finds none.
- **Letters made smaller by the bars:** wherever the page is fitted to the height and the bars above and below it grew with the text. It was a question for the design, and the design answered it (round 4, point 9: the bars give way, not the page). **Mended on 31 December 2026:** around a fitted page every bar is as tall as it is at 100%, and its words grow only as far as that height holds ([screens/reader.md](../specs/screens/reader.md), "Large text around the page"). A whole run finds no fault on any of the 604 pages, on the five screens, in both fonts, at 100%, 130% and 200%, with a recitation under way and without one. `KnownFaults.kt` lists nothing, and the rule that found the fault stays in the check.

**With the bars of Q2** (24 December 2026: the top bar of 60, the line over the page, the page bar), a whole run with the real fonts found the same one kind of fault and nothing else, on other pages:

- **The page's own fonts on the two ordinary phones** (360 by 780, 390 by 844): as before, only at 200% with the player open.
- **The stand-in font on those phones:** at 130% on more pages than before (282 and 283, from 181 and 238), at 200% on fewer (427 and 436, from 534 and 554). The top bar no longer grows with the text; the two lines do.
- **The narrowest phone and the 560 column,** where every page is fitted to its height: every page still, by less at 200% (the narrowest phone, the page's own font: 57 pixels become 53; under the old bars 60 became 44).
- **At 100% the page's lines have 21 dp less height** than under the old bars, measured on pages 3, 50, 300 and 585 on four screens. On the two ordinary phones the letters are the same size as before, in both fonts, and the lines stand closer. On the narrowest phone the letters are 2.5 to 4.6% smaller, and 3.1% in the 560 column.

**With the player bar of ADR 0051** (25 December 2026). On a phone the bar is 98 tall at every text size, since the line of its caption is as tall as the target of its close; it was 75 at 100%, 82 at 130% and 93 at 200%. Its one-row form, from 420 of width, has the height it had (58 at 100%). A whole run with the real fonts found the same one kind of fault and nothing else:

- **The list grew in four places, all with the player open:** the stand-in font at 130% on the design's phone (590 pages, from 570) and on the owner's phone class (592, from 585), and at 200% on the design's phone (602, from 599); and, new, the pages' own fonts at 130% on the owner's phone class (602 pages). Nothing left the list.
- **What the taller bar costs the page at 100%,** measured on pages 3 and 300, in the check's pixels (3 to a dp); the letters with no recitation, under the bar before, and under the bar now:

  | Screen | Letters | No recitation | The bar before | The bar now |
  |---|---|---|---|---|
  | 320 by 568 | the page's own font | 56.86 | 46.88 | 43.96 (6.2% smaller than before) |
  | 320 by 568 | the stand-in font | 38.45 | 31.37 | 29.30 (6.6% smaller) |
  | 360 by 780 | the page's own font | 70.20 | 70.20 | 70.20 (the same; a line's share of the height is 110, was 116) |
  | 360 by 780 | the stand-in font | 57.09 and 52.85 | 50.10 | 48.06 (4.1% smaller) |
  | 390 by 844 | the page's own font | 76.33 | 76.33 | 76.33 (the same; a line's share is 124, was 127) |
  | 390 by 844 | the stand-in font | 62.95 and 58.24 | 55.96 | 53.91 (3.7% smaller) |
  | 560 by 800 | both | | | as before: the bar is in its one-row form |

- **At larger text with the player open,** the pages' own fonts, on the same two pages: on the owner's phone class 70.20 at 100%, 70.02 at 130% and 67.10 at 200%; on the design's phone 76.33, 76.33 and 75.35; on the narrowest phone 43.96, 42.67 and 39.74.
- **How "the bar before" was measured.** That bar is no longer in the tree. Its page is the page with no bar on a screen shorter by the room that bar took (232 pixels, read from its pictures). The same way gives the new bar's page exactly (300 pixels), letter for letter, on the three phones, so it is the layout that was measured and not an estimate. The probe that did it was not kept.
- **None of this was looked at on a phone.**

**27 December 2026: what it had not seen.** The owner saw every page "crumbled" on the first live he held. The check had never laid that page out, and its pictures were of one page in Digital Khatt. The page is checked now. With it came a page drawn after a long sitting (`a_page_after_a_long_sitting_is_still_in_its_own_letters`): forty-nine pages' fonts asked for once, then page 50 and page 5, which on the code before was a page of letters of no verse.

The check passes only while what it finds is exactly what is listed: a fault that is not listed fails it, and so does a listed fault that is gone, so mending one means taking it off the list. None of this has been looked at on a phone that showed the fault.

**Its teeth**

`PageCheckBitesTest` puts one fault at a time where the check looks and asserts it is reported: a page narrower than its lines, a word made longer, a text size that breaks a line, letters that follow the text size and letters that only the room made smaller, words on each other, a line off its page, unequal slots, two sizes of letters, a word the screen lacks or has too many of, words out of order, a page in another page's font, a page built in another shape, a page that tells the probe nothing. It also asserts that a sound page of the same make has no fault.

**What it cannot see**

- **The ink,** as said above.
- **A phone.** The host runs Android's text engine, but not a phone's build of it, its fonts for other scripts, or its screen. A fault that only a phone's engine makes is not caught here; that is what the check on a phone is for.
- **iPhone.** Its text engine is another one. Nothing here speaks for it.
- **Other looks:** other densities than 3 pixels a dp, the wider margins of «إعدادات القراءة», and the surahs' names in their calligraphy font (the band draws them as text here).

## Where a recitation stops by itself

«استمع حتى» and «مؤقت النوم» ([screens.md](../specs/screens.md), "«استمع حتى» and «مؤقت النوم»"). Every recitation passes through this, so the tests that held before must hold after: `RecitationPlayerTest` and the play tests of `MushafViewModelTest`.

| What must hold | The test |
|---|---|
| A recitation that runs on stops after the last ayah of its limit and says it finished: the surah's end until another is chosen, a limit inside the surah, a limit in the next surah with that surah's sound fetched. The stop is at the ayah's last word and not a look later. One ayah and a selection keep their own end. A limit changed while reciting holds from the ayah being recited. Play after the stop goes on from the next ayah. A skip, or the lock screen's bar, past the limit takes the new place's limit. Play from the lock screen after the stop is followed and limited like the app's own. A repeated surah, the Mushaf's last ayah, and «التالي» on it | `ListenUntilTest` in `core:audio`, with a sound the test moves, and one that runs by itself on the test's clock |
| The timer stops at the end of the ayah being recited and says why. The time left counts down in seconds. It is a time on the clock, and holds when the clock moves while the app stood still. Skips and pauses do not restart it. One that runs out over a pause ends quietly. It ends a repeated ayah and a selection. A change counts from then, and off ends it | `SleepTimerTest` in `core:audio`, on the test's clock |
| Each recitation is told once at its start and once at its end, with why, and the time is the time it sounded: not a pause, not the wait for the sound, not the time a call silenced it while the wish to play stood. A file the phone's player gives up on, at its opening or in its middle, ends the recitation as an error, once, with the minutes that sounded before it, and nothing is tried again until the person asks. Three faults planted in the player, one at a time, were each caught: the wish to play counted as sound, the failure not looked at, a second end told | `RecitationUsageTest` in `core:audio`, with an engine that can be silenced and can give up; the player's state for both in `RecitationPlayerTest`, and the reader's words in `FailedSoundTest` of `feature/mushaf` |
| What the Android engine says of a Media3 player in each state Media3 documents: sound heard, fetching, paused, silenced by a call, a file given up on, the file's end. The player it reads is Media3's own base player given that state, so whether it "is playing" is Media3's rule. Two faults planted in what the engine says, one at a time, were each caught: the wish to play said as sound (the fault of 0.11.0 and 0.12.0), and an error not said | `Media3PositionTest` in `core:audio` |
| **Every ayah of the Mushaf, all 6,236:** the surah's, the hizb's and the quarter's end is an ayah, is not behind the ayah, is in the same part, and the ayah after it begins another part. The ends are worked out from the hizbs' file and judged by the database's own table of quarters, which is another source. There are 114, 60 and 240 of them | `MushafPartsTest` in `core:quran`, on the real data |
| What is chosen is kept; a kept value that is not a choice counts as never chosen; a part's end across a surah's end; a chosen ayah ahead, behind, reached; an ayah before the one being recited is refused and nothing changes; a change reaches the recitation under way, over the real player | `ListeningSettingsTest` in `core:domain` |
| What is sent: `audio_play` and `audio_stop` with each reason and the time's range, once each, and nothing once counting is off | `ListeningCountsTest` in `core:domain`, with `RecordingSink` |
| The rows of «إعدادات القراءة» over the same settings and player: a choice made in the reader is where the recitation under way stops; each of the three ends offered is kept in every state of the player (nothing recited, running on, paused, ended, a selection, a chosen ayah held), so the sheet needs no error; the time left as the row says it, and `setting_change` once for a change | `ListeningRowsModelTest` in `feature/mushaf` |

**What these do not show.** They move a stand-in for the sound, so they prove what the player decides and when, not what is heard.
- **The lock screen's own play and bar** are stood in for by moving the stand-in: that Android's notification and a headset's button do reach the player this way is checked on a phone.
- **Heard on a phone, before a release:** that a stop at a limit and at the timer's end lets the ayah's last word finish and the next ayah's first word not begin, with the screen off; on Android and on the iPhone.
- **The timer over a long time in the background** on a real phone, screen off, on battery: the count is a time on the clock and the stop is decided where the ayah's end is seen, which needs the app to be running, as it is while its sound plays.
- **The timings themselves** are the recitation data's (`tooling/recitation-check`): a stop is only as exact as the ayah's end in them.
- **A call and a lost file on a real phone.** What each engine says in each case is read from Media3's and Apple's documents, and the tests stand in for it. To be watched on a phone before a release: a call during a recitation (silent, then going on by itself; its minutes not counted), music started in another app (paused), and the connection cut while a surah that is not on the phone plays (the line in the reader, one `audio_stop` with `error`). The iPhone's engine is compiled and not heard.

## Live checks on the emulator

The live checks follow the method that found the listening bugs:
- **Positions:** read the engine's position from `dumpsys media_session` and the UI from `uiautomator dump`, bracketing each UI read between two position reads.
- **Expected values:** compare against the data. For the recitation that's the ayah timings; for search, the expected ayahs.
- **The record:** paste the table into the PR. Failures become tests (rule 1).

## Ease of use: what each reader PR checks

- **One tap does one thing:**
  - tap an ayah to select it;
  - tap it again to unselect;
  - tap outside the words to clear the selection;
  - with nothing selected, tap outside the words to hide the top bar, and again to show it.
- **The top bar gets out of the way and the page does not move:** it leaves 4 seconds after the last touch and on a page turn, never while an ayah is selected, a sheet is open, a notice shows, or the page is not there. Its room stays, so the page's letters and lines are the same with it and without it ([screens.md](../specs/screens.md), "The reader's bars hide by themselves").
- **Nothing covers what the reader is looking at:** the ayah bar sits beside the selection, never over it. It shows only on a page that holds part of the selection, and comes back with that page (owner, 2026-12-22).
- **Every action is undoable or harmless:** set a bookmark, then take it off; put an ayah in a collection, then take it out. Taking a bookmark off never takes an ayah out of a collection, and selection never deletes anything.
- **The reader never loses its place:** leaving for another place and coming back, opening search, rotating, or the app being killed leaves the page and the reading where they were.
- **Large text and small screens:** checked at 200% and 320 dp.
- **Screen readers:** every action is announced and reachable with TalkBack and VoiceOver. A page is read ayah by ayah, in the words of the text, never in a font's codes (below). The top bar never hides while one is on.

## Screen readers

The page fonts reach each word through a code that is not the word's letters (ADR 0013). A screen reader given what is drawn would read those codes. So what is drawn and what is read are kept apart where verses are drawn, in `core:designsystem`, and the rule is checked on every page:

- **A word is two things:** what its font is given, and its own letters from the verse data (`PrintedWord`). Only the letters reach a screen reader, whichever font draws the page.
- **An ayah is one stop,** however many lines it crosses. It says the ayah's name as its sheet does («البقرة ، الآية ٢٥٥»), then its words in order. The end mark is not read: the name says the number. A surah's band and the basmala are stops of their own, in their places.
- **What the print writes for the eye and for a reciter's voice is said in words, or passed over** (the design's answers, round 4, point 7; built 31 December 2026). The verse data is not changed: this is the ayah's spoken label, and the page draws every sign as before.
  - **The pause marks are passed over.** Read aloud they break the ayah. They are the six small high letters at a word's end, and the small seen where no letter follows it (five words). The small seen over a صاد inside a word (two words) says how the letter is read and stays, as does every mark of a letter's reading.
  - **«بداية ربع حزب»** is said between the name and the words of an ayah the print opens with the quarter's sign: 199 ayahs. A quarter that begins with a surah has no sign in the print (41 of the 240), and nothing is said there: the surah's band is the stop before it.
  - **«موضع سجدة»** is said after the words of an ayah the print closes with the prostration's sign: 15 ayahs. Whether it is owed is a ruling and is not said ([copy and accessibility](../guides/copy-and-accessibility.md) §1).
  - **«تُتلى الآن»** is said before the name of the ayah that is heard: the one a recitation is on, or the one on air. It is heard when the reader comes to that ayah, and never by itself as the recitation moves, which would talk over the recitation. A verse a jump landed on is lit and is not said to be recited.
  - **Proven over the whole Mushaf:** `QuranReaderTest` reads every word and counts what is taken out, mark by mark (1,651, 511, 21, 2,083 and 6 of the pause letters, 5 of the small seen, 199 and 15 of the two signs), with the marks told another way than the app tells them, and finds no other difference between a word and what is read of it. The reader's `ScreenReaderTest` reads all 604 pages as they are given to a screen reader and finds the two phrases 199 and 15 times, and no sign in anything that is read.
  - **Found while building it, and not changed:** the print writes the quarter's sign at الحجر 49, and the table of quarters the app reads for «نهاية الربع» and the index has that quarter at الحجر 50. It is the one place of the 240 where the two differ. Which one the app should follow is the owner's to say; mending it is a change to the database build.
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
8. Stay on a page for ten seconds, then turn it: back, search and «إعدادات القراءة» are still there to be reached. Turn TalkBack off, wait until the top bar leaves, and turn it on again: the bar is back.

## Done means

A Quran change is done when:
- its tests in each relevant layer pass;
- the local gate passes (`check buildHealth`, the iOS tests, `xcodebuild`);
- the live checks are recorded in the PR;
- for user-visible changes, screenshots are reviewed.
