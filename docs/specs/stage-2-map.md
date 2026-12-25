# Stage 2, قُرآن: a map of what is built and what is left

**What this page is.** A reading of the tree as it stood on 24 December 2026 (commit `6d39422`), made to plan stage 2 of [the plan](../plan.md): every board frame of قُرآن against today's code, the design-system pieces they need, where the documents leave something open or disagree, and a proposed cut into small versions ([the working rhythm](../guides/working-rhythm.md)). It was written by an agent that changed and built nothing, and then read by engineering.

**How to use it.** It is a working paper, not a decision. The plan, the ADRs, [screens.md](screens.md) and [design-requests.md](../design-requests.md) win wherever they differ from it. Each open point in part 3 is settled in its own document, in the version that needs it, and is struck here when it is. When stage 2 ends, this page is deleted.

**Checked by engineering so far:**

- Open point 22 is true: `docs/testing/quran.md` promised a check that lays out all 604 pages, and no such test was in the tree. It is being built (24 December 2026).
- Version 2 of the proposed cut, the player saying that it is loading, is built (24 December 2026): the engines report when no sound comes, and the next surah's file counts.
- Version 1, the player bar (Q4, Z10, the one-row form of Z2), is built (24 December 2026). The rows of Q4 and Z10 in part 1 and the player bar's row in part 2 describe the tree before it.
- **The bar and the dock changed on 25 December 2026 (ADR [0051](../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)), after the owner used them on his phone.** The bar has five controls around play, and close in its corner, at the end of the caption's line. The dock has close at its end where the next ayah was, and shows on the main page and on قُرآن's pages only. The board's Q4, Q4b, Z2 and Z10 are no longer what is drawn; what is built is in [screens.md](screens.md), "The dock" and "The player bar in the reader". Where this map says "six controls", "×", "next" in the dock, or "every screen", it describes the board and the tree before that day.
- Stage 1's cleanup is done (24 December 2026): «مكية / مدنية» is gone from the index's rows and from what the surah band says aloud, the doors line is gone from the ayah's sheet, and 29 icons that no screen uses left `AppIcon`. The rows of Q1 and Q3b in part 1, versions 6 and 15, and the last line of this page describe the tree before it. Open point 5 stays open: the board's K4 still draws the label.
- Version 3, the reader's bars (Q2's look), is built (24 December 2026): the top bar with back, search and ⋮, the line over each page, and the two-ended page bar ([screens.md](screens.md), "The reader's bars"). The rows of Q2 and Z2 in part 1 and the reader's rows in part 2 describe the tree before it. Open point 8 is settled and struck. Of open point 9, the reader's part is settled: the switch «قراءة ، دراسة» is not drawn until «دراسة» exists. The bars around the page changed, so the whole-Mushaf page check ran and its list was written again ([quran.md](../testing/quran.md), "What it has found").
- Version 4, the bars hiding by themselves (Q2's behaviour, Z2), is built (24 December 2026): the top bar leaves 4 seconds after the last touch and on a page turn, and a tap outside the words hides or shows it ([screens.md](screens.md), "The reader's bars hide by themselves"). The rows of Q2 and Z2 in part 1 describe the tree before it. Open point 7 is settled and struck. The switch «أخفِ الأشرطة وحدها» is left to version 8; its setting is kept already. The bar keeps its room while hidden, so the page's room did not change; the whole-Mushaf page check ran with it all the same.
- Version 6, the index's «سورة» (Q1), is built (24 December 2026): the tabs, the flat row, the band where a juz starts, the grey blocks and the ⋮ menu, in place of the segmented tabs, the card rows, the download button and the card «استمع دون اتصال». The rows of Q1 in part 1, and of the index row, the index tabs, the juz band, the ⋮ menu and the grey blocks in part 2, describe the tree before it. Open points 11, 12 and 17 are settled, and point 9 for «المرجعيات»: [screens.md](screens.md), "The index, سورة and الجزء", and [design-requests.md](../design-requests.md), "Decided, not asked".
- Version 7, the index's «الجزء» (Q1b), is built (24 December 2026): each juz with its two hizbs in quarters, with the pies, in place of the lists «الأجزاء» and «الأحزاب»; `GetQuranIndex` gives the 240 quarters. The row of Q1b in part 1 and of the quarter row and the pies in part 2 describe the tree before it. Open point 4 is settled: [screens.md](screens.md), "The index, سورة and الجزء".
- Version 11, the search before typing and the typed place (Q6c, Q6b), is built (24 December 2026). The rows of Q6b and Q6c in part 1 and the row of the slim row in part 2 describe the tree before it. Open points 3 and 18 are settled: a number alone stays a page, and the quick chips are not drawn until the app has a true list for them ([design-requests.md](../design-requests.md), "Decided, not asked"). The search rules did not change, so the proofs were not needed. Still owed from Q6c: «بحث متقدّم» at the end of the first line, which comes with the results (version 10).
- Version 14, «التنزيلات» (Q10, and the page's own question in Q10b's look), is built (24 December 2026). The rows of Q10 and Q10b in part 1 describe the tree before it. Open point 25 is settled: what the page had and the board lacks stays, in the board's rows and buttons ([design-requests.md](../design-requests.md), "Decided, not asked"). Still owed from Q10b: the line of progress under the reader's top bar and the reader's own sheet, which come with the reader's bars (version 3).
- Version 5, «علامة», its line and «أضف إلى مجموعة» (Q3, Q3c, Q3d), is built (24 December 2026): the bar in the board's order and words, the line at the page's foot with its way on, the sheet of collections with its checks, and the asking for a new collection's name ([screens.md](screens.md), "The ayah bar, «علامة» and «أضف إلى مجموعة»"). The rows of Q3, Q3c and Q3d in part 1, and the rows of the name field and the `layers` icon in part 2, describe the tree before it. Open points 6, 10 and 14 are settled and struck; of open point 9, «ملاحظة» and «ادرس» are not drawn until their places exist. The reader now depends on `core:analytics` and sends the five events of the selection (open point 28, for the reader's part).
- Version 10, the results of a search (Q6, Q6r, the results of Q7), is built (24 December 2026), with the owner's change of that day: a result shows its verse in one of three forms, the printed shape by default, and ordinary text with or without its marks as a choice, and a surah's name in the index follows the same choice (ADR 0050; [screens.md](screens.md), "The results of a search"). The rows of Q6 and Q6r in part 1, of the result row, the count line and the printed verse outside the page in part 2, and the list of what the stage's exit lacks describe the tree before it. Open points 20, 21 and 28 are settled; of points 19 and 23, the results' part ([design-requests.md](../design-requests.md), "Decided, not asked"; [testing/search.md](../testing/search.md)). **The map was wrong on one thing:** it took a verse to be printed across two pages. In this print none is, so `QuranWord` needed no page and the reader in `core/quran` did not change; a test holds it over all 6,236. Still owed from Q6 and Q7: the chips leaving (version 12) and the advanced search's own page (version 13).
- Version 9, «استمع حتى» and «مؤقت النوم», is built as far as the player (24 December 2026): a recitation that runs on stops after the last ayah of its limit, the timer stops one at the end of its ayah, both choices are kept on the phone, and `audio_play` and `audio_stop` are sent ([screens.md](screens.md), "«استمع حتى» and «مؤقت النوم»"). Version 9's entry in part 4 describes the tree before it. **Left: the two rows of Q5,** with the place where each choice is made and the way an ayah is picked, which is open point 13 and stays open; they call `ListeningSettings` in `core:domain` and send the two `setting_change` events. Of open point 28, listening's two events are sent from the player's side, so no screen sends them.
- Version 8, «إعدادات القراءة» (Q5), is built (24 December 2026), without its two listening rows, which version 9 still owes: the sheet in the board's order, «لون الصفحة» changing the page's colours alone, the two switches, and «التنزيلات» with its line ([screens.md](screens.md), «إعدادات القراءة»). «تنزيل الخط» and the choice of networks left the sheet. The app can now keep the screen on (`ScreenAwake` in `core:platform`). The row of Q5 in part 1, and what the row of Q2 says of «لون الصفحة», describe the tree before it. Open point 16 is settled and struck; of open point 9, «الدراسة مباشرة» is not drawn, and with it the whole of «الضغط على آية يفتح»; of open point 12, the sheet is reached from the reader only; of open point 28, the reader sends `setting_change` for the three settings it has. The page's room did not change; the whole-Mushaf page check ran with it all the same.
- Version 9's two rows of Q5 are built (25 December 2026): «استمع حتى» and «مؤقت النوم» in «إعدادات القراءة», each opening its choices in a sheet in the settings' place, and sending `setting_change` ([screens.md](screens.md), "The two listening rows"). Open point 13 is settled for where each choice is made, and struck; **still owed from it: picking an ayah for «آية أختارها»,** which will live in the ayah's own «المزيد» on the page, in a later version. The reader's player bar now takes the page's side where «لون الصفحة» sets the page apart, which version 8 had left open ([design-requests.md](../design-requests.md), "Decided, not asked"). The page's room did not change; the whole-Mushaf page check ran with it all the same.
- The rest is as the agent read it, not yet checked line by line.

**What this rests on**
- **Read:** the documents named in the task, the board's captions and styles, `design/v10/COPY.md`, and the code of `feature/quran`, `feature/mushaf`, `core/designsystem`, `core/audio`, `core/domain`, `app/shared`.
- **Looked at:** the design previews (light) of every frame below, and the committed Android screenshots at light, 100% text, 390 dp. Dark, 130%, 200%, 320 dp and the iPhone screenshots were not looked at, so "matches" holds for that one setting only.
- **Inferred:** the generated token objects are not in the tree. I take a token as available when `design/v10/tokens.json` names it.

## 1. The screens

**How the list was decided.** The plan's stage 2 names Q1, Q1b, Q6, Q6b, Q6c, Q7, Q2, Q3, Q3b, Q3c, Q3d, Q5, Q4, Q4b, Q10, Q10b. `docs/architecture/modules.md` agrees, and puts Q1c, Q9 and Q8 in stage 3; the plan puts Q8L there too. I added E2 (the search's own empty state) and four frames that are rules or pictures for these screens: Q6r, K4, Z2, Z10. Left out: Q1c, Q8, Q8L, Q9, E1, Q8r, Q9r (stage 3) and the widgets (stage 6).

| Code, name | Shows | State today |
|---|---|---|
| **Q1** الفهرس ، سورة | Back, «قُرآن», ⋮ (إعدادات القراءة, التنزيلات); search field; tabs سورة / الجزء / المرجعيات; surahs with a band where each juz starts | **Built in the old look** (`QuranIndexScreen.kt`). Layout: a segmented control السور / الأجزاء / الأحزاب, rows inside one card with a chevron, no juz bands. Components: old `IndexRow`, `CardRow`; a download icon in place of ⋮. Copy: field says «آية، كلمات، سورة، ٢:٢١٩»; rows say «مكية / مدنية»; name in the app's font. Extra: the card «استمع دون اتصال». States: loading draws nothing; error says «حاول مجددًا» |
| **Q1b** الفهرس ، الجزء | Each juz with its two hizbs in quarters: a pie, opening words, surah and ayah, page | **Partly built.** Juz and hizb starts exist as two tabs of plain rows. Not built: quarters, pies, opening words. The data exists (`Hizb.quarters`, table `quarter`), but `GetQuranIndex` does not give it |
| **Q6** البحث ، النتائج | Count and «بحث متقدّم» on one line; a slim row to open a surah; a flat list of whole ayahs in their printed shape with matches lit; one small line under each | **Built in the old look** (`SearchScreen.kt`). Each result is an outlined card (`VerseCard`), drawn in Digital Khatt only. Meta is «السورة ١ ، الفاتحة ، الصفحة ١ ، الجزء ١». Count sits on its own line. The chips «كما كتبتها n» / «وما اتصل بها n» are still there. Widening shows as a yellow box (`SmartLine`). No closing line. Loading draws nothing |
| **Q6b** فتح سريع | A surah and a number offers one slim row («الآية ٥٢ من ٧٨») and a hint line | **Built in the old look.** The row is a card with no meta and no hint. The ayah itself is also shown under it, which the board does not draw |
| **Q6c** قبل الكتابة | «افتح سريعًا» chips, recent searches each removable, «بحث متقدّم» | **Partly built.** Recent searches exist (a card, «عمليات البحث الأخيرة», «امسح الكل», not removable one by one). The quick chips are not built |
| **E2** بحث بلا نتيجة | «لم نجد «…» كما كتبتها», then offers each with its count: nearest spelling, all forms, the root | **Partly built.** The advanced search has such offers (card rows). The simple search widens by itself, or says «لم نجد شيئًا» with a hint and no offer |
| **Q7** البحث المتقدّم | Its own page: title, field, one card (صيغ الكلمة, الكلمات, أين, استبعد, «طابق التشكيل»), the line of conditions, «البحث البسيط» and «اعرض ٤٢ آية» | **Built in the old look** (`AdvancedSearchPanel.kt`). A panel inside the search screen, with no title or back of its own. «استبعد» is a field, not a «+ كلمة» chip. «إعادة ضبط» is extra. The switch has a second line. «اعرض…» is pinned full width at the bottom. The conditions line shows only after the panel closes. Behaviour is as the board says |
| **Q2** المصحف ، قراءة | Back, «قراءة ، دراسة», search, ⋮; a line with the surah and «الجزء ، الحزب»; the page; «الصفحة ٢٣» and «من ٦٠٤» at the two ends. Bars hide on a tap outside the words and after 4 seconds | **Built in the old look** (`MushafScreen.kt`, `ReaderTopBar`). Bar is back, surah name with a chevron, «الجزء ، الحزب ، الربع», search, gear, index. No switch, no ⋮, no line over the page; page number centred in one piece. Bars never hide upright. A tap outside the words clears the selection. «لون الصفحة» switches the reader's whole theme, sheets included, not paper and ink alone. The page itself matches K4 |
| **Q3** أدوات الآية | The bar beside the selection: استمع, انسخ, شارك, علامة, المزيد | **Built in the old look**, by order and one word only. The screen orders them استمع, احفظ, شارك, انسخ, المزيد and says «احفظ». Placement, never covering the selection, and wrapping are built |
| **Q3b** المزيد | A sheet titled «البقرة ١٥٢» with two rows: ملاحظة, ادرس | **Built in the old look.** Only the way in is the same. The sheet holds a v8 title, tiles احفظ / شارك / انسخ, the doors line and «نزّل تلاوة …». Neither row's target exists (notes, Q8) |
| **Q3c** علامة | Saves at once, turns «محفوظة»; a line at the bottom for five seconds with «أضف إلى مجموعة» | **Partly built.** Save, «محفوظة» and remove work. The line is at the top, for four seconds, says «حُفظت في المحفوظات», and has no action |
| **Q3d** أضف إلى مجموعة | The person's collections with a check; «مجموعة جديدة» | **Not built.** The storage exists (`CollectionsRepository`) |
| **Q4** التلاوة تعمل | A caption («البقرة ١٥٢», reciter), then six 48 dp controls: repeat, previous, play or pause, next, speed, ×. One row from 420 dp | **Built in the old look** (`MiniPlayer` in `Bars.kt`). One row of title and five controls; no ×, a long press stops; play disc 36; corner 16; no reciter; one row "when the title fits". The lit ayah and the page turn are built. Nothing shows loading |
| **Q4b** التلاوة خارج المصحف | The dock: play or pause, the ayah, reciter line, next | **Built; since 25 December 2026 no longer the board's** (ADR 0051: close at its end in place of next, and only on the main page and قُرآن's pages). `Dock` in `MainPage.kt`, `RecitationDock` in `AppScaffold.kt`, `dockShowsOn` in `DockPlace.kt`. It showed no loading, which the board does not draw either |
| **Q5** إعدادات القراءة | الضغط على آية يفتح; لون الصفحة; استمع حتى; مؤقت النوم; أبقِ الشاشة مضيئة; أخفِ الأشرطة وحدها; التنزيلات with its status | **Partly built** (`ReadingSettingsSheet.kt`). Built: «لون الصفحة», the «التنزيلات» row (fixed words, not the status). Not built: the other five. It still holds «تنزيل الخط» with the network choice, and «الهوامش». The sheet has no nine-tenths limit |
| **Q10** التنزيلات | The Mushaf's pages with the network choice; the recitation with «نزّل كل القرآن» and a row per surah | **Built in the old look**, close (`DownloadsScreen.kt`). Head says «المصحف»; the network choice is its own section; a «المساحة المستخدمة» card is extra; the progress bar runs under the row; no check when complete. The eight row states and the delete question exist |
| **Q10b** أول تنزيل | On mobile data one sheet asks once; a quiet line under the top bar gives the progress | **Built in the old look.** Title is «نزّل خط المصحف الدقيق», the body differs and points to reading settings, the second button is words only, and the line sits under the page number |
| **Q6r** (picture) | Q6 with the real page fonts: the look to reach | **Not built.** No verse outside the page uses the page fonts (`AppTheme.verse` says so) |
| **K4** (rule) | The page's eight colours, the bands, the surah band, the switch on paper | **Partly built.** Colours, bands and surah band match (`PrintedLine.kt`). The switch on paper does not exist |
| **Z2** (rule) | The reader on its side: the page fills the width and scrolls; the player on one row | **Built in the old look.** The scrolled page and sliding bar are built (`ScrolledPage.kt`, `LandscapeTest`); the bars and player are the old ones |
| **Z10** (rule) | The player at 320 dp: six 48 dp controls fit exactly | **Not built** (the player is the old one) |

## 2. The components

Files are under `core/designsystem/src/commonMain/kotlin/app/albayt/core/designsystem/`.

| Piece (board style) | Needed by | State | File |
|---|---|---|---|
| Top bar (`.top`) | Q1, Q7, Q10 | Matches | `component/TopBar.kt` |
| Search field and its button form (`.field`) | Q1, Q6, Q7 | Matches | `component/Search.kt` |
| Segmented control (`.seg`) | Q5, Q7, Q10 | Matches | `component/Chips.kt` |
| Chip (`.chip`) | Q6, Q6c, Q7 | Matches; the 48 pitch of wrapped rows is the caller's and is not applied | `component/Chips.kt` |
| Card, list, row, divider, section head | Q3b, Q3d, Q5, Q7, Q10 | Match; a row has no still check mark for its end (Q3d, Q10) | `component/Containers.kt` |
| Switch, buttons, icon button | Q5, Q7, Q10b | Match | `component/Switch.kt`, `component/ButtonKind.kt` |
| Sheet and scrim (`.sheet`) | Q3b, Q3d, Q5, Q10b | Look matches; no limit of nine tenths, no scroll inside, no 560 width | `component/Sheet.kt` |
| Line of confirmation (`.toast`) | Q3c | Matches, action included; place and time are the caller's | `component/Containers.kt` |
| Ayah bar and its placing (`.fbar`) | Q3, Q3c | Matches | `component/AyahBar.kt` |
| Dock (`.mp`) | Q4b | Close where the board has next (ADR 0051) | `component/MainPage.kt` |
| Level bar, turning ring | Q10, loading | Match | `component/MainPage.kt`, `component/Settings.kt` |
| Printed page, bands, surah band, frame, scrolled page | Q2 to Q4, K4, Z2 | Match | `component/PrintedLine.kt`, `PageFrame.kt`, `Frame*.kt`, `ScrolledPage.kt` |
| Pressed and focus states, shadows | all | Match | `component/Interaction.kt`, `component/Elevation.kt` |
| Player bar (`.plb`) | Q4, Z2, Z10 | Old look: redraw | `component/Bars.kt` (`MiniPlayer`) |
| Reader top bar (`.rtop`), page bar (`.pgbar`) | Q2 | Old look: redraw; the line over the page (`.phd`) is missing | `component/Bars.kt` |
| Index row (`.srow`) | Q1 | Old look: redraw | `component/Search.kt` (`IndexRow`), `component/CardRow.kt` |
| Result row (`.sr`) | Q6, Q7 | Old look: redraw | `component/Verse.kt` (`VerseCard`) |
| Count line (`.srh`), slim row (`.srq`) | Q6, Q6b, Q6c, E2 | Old look: redraw | `component/Search.kt` (`ResultsHeader`, `SuggestionRow`) |
| Widening box and step chips | Q6, E2 | Old look; their future hangs on open points 1 and 2 | `component/Search.kt` (`SmartLine`, `StepChips`) |
| Ayah sheet of tiles | Q3b | Old look: replaced by a titled list | `component/Sheet.kt` (`AyahSheet`) |
| Verse style outside the page | Q6, Q7 | Stand-in font only | `AppTheme.kt` (`verse`), `component/Verse.kt` (`QuranText`) |
| Printed verse outside the page | Q6, Q6r, Q7 | Missing: each word from its own page's font, gap 0.14, page 1 at 4/3, end mark kept with the last word | none |
| Index tabs (`.qtabs`), juz band (`.jh`) | Q1, Q1b | Missing | none |
| Quarter row and the hizb pies | Q1b | Missing | none |
| Switch on paper | Q2 | Missing | none |
| ⋮ menu | Q1 | Missing, and not drawn | none |
| Grey blocks while loading | every list | Missing; every loading state draws nothing | none |
| A field for a name, a picker of options | Q3d, Q5 | Missing, and not drawn | none |
| Play button while loading | Q4, Q4b | Missing, and not drawn | none |
| Icons `ellipsis-vertical`, `sprout`, `layers`, `pen-line` | Q1, Q2, Q3b, Q3d | Missing drawables | `icon/AppIcon.kt` |

## 3. Left open, or where documents disagree

Nothing here is decided.

1. **Chips in the simple search.** `design/v10/BRIEF-v10.md` §0 "Removed" and the Q6 caption end them. `docs/specs/search-rules.md` §5 ("What the app asks for") says the simple search shows steps 1 and 2 with their counts, and the code does.
2. **Nothing found as written.** Brief §5 says the search widens by itself and says so in one line. E2's caption and drawing offer choices with counts. Search rules §5 keep the ladder.
3. ~~**A number alone.** The Q6b caption says "that page or juz". Search rules §8 say a page only.~~ Settled with version 11: the rules stand, a number alone is a page ([screens.md](screens.md), "The search before typing, and a typed place").
4. ~~**Opening words in Q1b** are cut with «…». `CLAUDE.md` and `docs/guides/quality-bar.md` say a verse is never cut.~~ Settled with version 7: the words are not shown; a quarter says where it begins by the surah's name and the ayah's number.
5. **«مدنية» in K4.** The board's "outside the page" block shows it. Brief §0 removes the label everywhere.
6. ~~**Long press.** The Q3 caption keeps it to extend a selection. Brief §0 removes "every action that existed only as a long press".~~ Settled with version 5: a long press still extends a selection.
7. ~~**A tap outside the words.** Answers B.6 says it hides or shows the bars. `docs/testing/quran.md` ("Ease of use") says it clears the selection, and the code does.~~ Settled with version 4: with an ayah selected it clears the selection; with none it hides or shows the top bar.
8. ~~**The way to the index.** `docs/specs/screens.md` ("One history") speaks of «الفهرس» in the reader. Q2's bar has no such control.~~ Settled with version 3: Q2 is followed, and Back leaves the reader the way it was entered.
9. **Controls that lead to stage 3.** «دراسة» (Q2), «المرجعيات» (Q1), «ملاحظة» and «ادرس» (Q3b), «الدراسة مباشرة» (Q5). No document says what they do in stage 2. Q8L's lock is defined only for a part the owner closed.
10. ~~**Keeping without a shelf.** The plan's stage 2 holds Q3c and Q3d; the pages that show bookmarks and collections (Q1c, Q9) are stage 3.~~ Settled with version 5: a person sets and removes a bookmark and adds to a collection, and sees in the reader that it is so; the pages that list them are stage 3.
11. ~~**The ⋮ menu of Q1** is described and not drawn.~~ Settled with version 6: drawn as L4e draws a menu, with what exists.
12. ~~**Reading settings from the index.** Q5 is drawn only as a sheet over the reader, and it lives in `feature/mushaf`; `docs/architecture/modules.md` forbids one feature depending on another.~~ Settled with version 6: not in the index's menu until the version that builds Q5.
13. ~~**«استمع حتى» and «مؤقت النوم»** end in arrows; where the choice is made, and how «آية أختارها» is picked, is not drawn.~~ Settled 25 December 2026 for where the choice is made: a sheet in the settings' place, the one of «أضف إلى مجموعة» ([design-requests.md](../design-requests.md), "Decided, not asked"). Still owed: «آية أختارها» is picked from the ayah's own «المزيد» on the page, in a later version.
14. ~~**«مجموعة جديدة»** "asks for a name" (Q3d caption); the asking is not drawn.~~ Settled with version 5: a sheet with one field, in the look of A4b ([design-requests.md](../design-requests.md), "Decided, not asked").
15. **The player while it loads** is not drawn: `docs/design-requests.md`, round 4, point 4, not sent.
16. ~~**«الهوامش»** stays if built (answers A.3); its place in Q5's order is not said.~~ Settled with version 8: right after «لون الصفحة», with the page's other look.
17. ~~**The surah's name "in the Mushaf font"** (Q1 caption): which font, and what shows before the fonts are on the device, is not said.~~ Settled with version 6: the font of the reader's surah band, and the app's own font until it is on the device.
18. ~~**The quick chips of Q6c** are example data (head of `COPY.md`), with «آية الكرسي» among surahs. No document fixes the list.~~ Settled with version 11: not drawn until the app has a true list for them ([design-requests.md](../design-requests.md), "Decided, not asked").
19. **Arriving from a result.** The Q6 caption says the ayah is "selected". Today it is lit with the recited band and no bar shows.
20. ~~**P outside the page.** Answers, round 3, point 3 asks which width P is divided by (13.95 to 14.06, or ADR 0033's 14.7). `AppTheme.verse` uses 14.7 and the window's width. P inside the 560 column is not said.~~ Settled with version 10: ADR 0033's 14.7, and inside the column the column's width.
21. ~~**Page 2's scale** is not measured (answers "Still open" 3; design-requests "Still owed").~~ Settled with version 10: measured, the same as page 1's.
22. **The page check.** `docs/testing/quran.md` names a test in `core/designsystem` that lays out all 604 pages, and the plan's exit relies on it. I found none: only `QpcCorpusTest` in `core/quran`, which needs the fonts folder, and `tooling/mushaf-check/measure.py`.
23. **When a screen change needs the proofs.** `docs/testing/search.md` lists no screen under "When the proofs must run". ADR 0036's "Confirmation" asks for them after the result list changes its drawing. The same page says fifteen minutes; ADR 0043 measured 5 minutes 22 seconds.
24. **Words.** Strings say «حاول مجددًا», answers D.24 says «أعد المحاولة». Strings say «بحث متقدم», `COPY.md` says «بحث متقدّم». Answers B.5 says the built labels win, for Q7.
25. ~~**Q10 "stays as built"** (answers A.1), yet the built page has parts the board lacks: «المساحة المستخدمة», «أوقف التنزيل», «أظهر التنزيل في الإشعارات», and a second question on mobile data for the recitation.~~ Settled 24 December 2026: they stay, in the board's look ([screens.md](screens.md), «التنزيلات»).
26. **Short screens.** Which parts of Q6 and Q7 stay pinned under 480 dp, or with the keyboard up, is not drawn. Q7's button is not pinned on the board; `SearchJourneyTest` holds it in sight on a small phone.
27. **The reading place.** Brief §5 says قُرآن does not track reading. `screens.md` keeps "the reader's places", and `ReadMushaf.read` still saves one.
28. ~~**Usage events.** `docs/analytics/tracking-plan.md` names events for these screens. Neither feature depends on `core:analytics`, and no document says whether each version adds its events.~~ Settled: each version sends the events the plan lists for what it builds.

## 4. A proposed cut into versions

Before any of it, as plain changes with nothing to try:
- **Renamed, 24 December 2026:** `:feature:quran-hub` is now `:feature:quran`.
- **Split** `component/Bars.kt` (player, reader bars, surah band) and `component/Search.kt` (index row, search rows), so two people do not meet in one file.

Reading and listening first, then the index, then search, then downloads.

**1. The player bar** (Q4, Z10, the one-row form of Z2)
- Needs first: the player redrawn (caption, six 48 dp targets, play disc 40, corner 18, one row from `size.playerOneRowFrom`).
- Replaces: `MiniPlayer`, the long press that stops, the "title fits" rule. Keeps: `Listening`, speeds, repeat.
- Could break: stopping, the lit ayah, the page turn. Guards: `MushafViewModelTest` (play tests), `RecitationPlayerTest`, `LandscapeTest`, the `miniPlayer_ar` screenshots.
- Search: no.

**2. The player and the dock say they are loading** (Q4, Q4b; open point 15, build its "meanwhile")
- Needs first: a true "first sound" signal. `RecitationPlayer.start` clears `loading` when `engine.play()` returns, and `nextSurah` never sets it. `AudioEngine` has no such signal (`Media3Engine.kt`, `AvEngine.kt`).
- Replaces: nothing. Adds the state to the player bar, `Dock` and `RecitationDock`.
- Could break: play and pause, skip, repeat, background play. Guards: `RecitationPlayerTest`, `MushafViewModelTest.a_recitation_that_is_not_available_says_so`, the `dock_ar` screenshots. The test with a held connection does not exist yet.
- Search: no.

**3. The reader's bars** (Q2's look, K4's switch)
- Needs first: the new top bar, the line over the page, the two-ended page bar, the switch on paper, the `ellipsis-vertical` icon. Open points 8 and 9.
- Replaces: `ReaderTopBar`, `PageBar`. Keeps: the page, the landscape form.
- Could break: the ways out of the reader. Guards: `NavigationJourneyTest` (it taps «ابحث» and «الفهرس»), `LandscapeTest`, `tooling/flows/smoke.yaml`, the reader screenshots.
- Search: no.

**4. The bars hide by themselves** (Q2's behaviour, answers B.6)
- Needs first: a way to know a screen reader is on (`core/platform` has none). Open point 7.
- Replaces: what a tap outside the words does. Keeps: tap to select, tap again or Back to clear.
- Could break: selection and the bar's place. Guards: `ReaderInteractionTest`, `SelectionBarTest`, `LandscapeTest`, `MushafViewModelTest`.
- Search: no.

**5. «علامة», its line, and «أضف إلى مجموعة»** (Q3, Q3c, Q3d)
- Needs first: a still check on a row, the `layers` icon, the asking for a name (open point 14). Open point 10.
- Replaces: the order and words of `SelectionBar`, the top notice. Keeps: `AyahActions`, `CollectionsRepository`.
- Could break: saving a range, copy and share. Guards: `MushafViewModelTest` (save tests), `CollectionsRepositoryTest`, `SelectionBarTest`.
- Search: no.

**6. The index, سورة** (Q1)
- Needs first: index tabs, flat row, juz band, grey blocks, the ⋮ menu. Open points 9, 11, 12, 17.
- Replaces: the segmented tabs, card rows, the download icon, the «استمع دون اتصال» card with `DownloadsInvitation` and its test, «مكية / مدنية», the field's words. Keeps: `GetQuranIndex`.
- Could break: the first frame of 114 rows; every test that finds the field by its words (`SearchJourneyTest`, `NavigationJourneyTest`, `smoke.yaml`).
- Search: no. The field's words are shared with the search screen.

**7. The index, الجزء** (Q1b)
- Needs first: the pies and the quarter row; `GetQuranIndex` giving the 240 quarters. Open point 4.
- Replaces: the الأجزاء and الأحزاب tabs.
- Could break: where a juz or hizb opens. Guards: `QuranHubTest`, `ContentReaderTest`.
- Search: no.

**8. Reading settings** (Q5, without the two listening rows)
- Needs first: the sheet's nine-tenths rule; a way to keep the screen on (`core/platform` has none). Open points 9 and 16.
- Replaces: «تنزيل الخط» and its network choice in the sheet, and the whole-theme switch for «لون الصفحة» (`AppTheme` already has `pageColor`; nothing uses it). Keeps: `ReaderSettings`.
- Could break: the ground behind the system bars, which `AppScaffold` reads outside the reader. Guards: `ContrastTest`, `MushafViewModelTest` (settings tests; one asserts the network choice in the sheet).
- Search: no.

**9. «استمع حتى» and «مؤقت النوم»** (the two rows of Q5)
- Needs first: the engine. `PlayScope` has no "until" and there is no timer; today «استمع» runs on into the next surah. Open point 13.
- Could break: every play. Guards: `RecitationPlayerTest`, `MushafViewModelTest`.
- Search: no.

**10. Search results, flat, in the printed shape** (Q6, Q6r, the results of Q7)
- Needs first: the printed verse outside the page. `QuranWord` carries no page and `Ayah.page` is one page; the `word` table has it, the `ayahWords` query does not read it. Open points 20, 21.
- Replaces: `VerseCard`, the count's place, the meta line. Keeps: the engine and its highlights.
- Could break: the lit words, what a screen reader hears, speed, and the fonts' download order (`MushafFonts.font` moves a page to the front when asked). Guards: `SearchViewModelTest`, `SearchJourneyTest` (it looks for «السورة»), `MushafAlignmentTest`. No search speed test exists.
- **Search: yes, run the proofs.** It changes `core/quran`'s reader, and ADR 0036 asks for them here.

**11. Before typing, and quick open** (Q6c, Q6b)
- Needs first: the slim row; removing one recent search (`SearchHistoryRepository` has only `clear`). Open points 3 and 18.
- Could break: recent searches, typed places. Guards: `SearchHistoryRepositoryTest`, `SearchViewModelTest`, `SearchJourneyTest`.
- **Search: only if point 3 changes the rule;** then the rules page and the proofs.

**12. When nothing is found, and the chips leave** (E2)
- Needs first: open points 1 and 2 settled.
- Replaces: `SmartLine`, `StepChips`, `showLevel`.
- Guards: `SearchViewModelTest`, `SearchJourneyTest`, `SmartSearchGoldenTest`.
- **Search: yes.** It changes the rules page, so the proofs run.

**13. Advanced search on its own page** (Q7)
- Needs first: a navigation key; «+ كلمة» for exclusions. Open point 26.
- Replaces: the panel inside the search. Keeps: `AdvancedSearch`, the built labels.
- Could break: all sixteen journeys of `SearchJourneyTest`.
- **Search: only if the way exclusions are passed to the engine changes.**

**14. «التنزيلات»** (Q10, Q10b)
- Replaces: layout and words; moves the progress line under the reader's top bar. Keeps: `Downloads`, `DownloadsViewModel`. Open point 25.
- Guards: `DownloadsViewModelTest`, `RecitationDownloaderTest`, `MushafViewModelTest` (mobile-data tests).
- Search: no.

**15. «المزيد»** (Q3b)
- Last, at the edge of stage 3: both its rows need notes and «دراسة» (open point 9). Needs the `pen-line` and `sprout` icons.
- Replaces: `AyahSheet`, `RangeSheet`, `RecitationRow`, the doors line.
- Search: no.

**In parallel**
- **Reader and listening:** 1, 2, 3, 4, 5, 8, 9, 15. Files: `feature/mushaf`, `core/audio`, the player and reader files of the design system, `AppScaffold.kt`.
- **Index and search:** 6, 7, 10, 11, 12, 13. Files: `feature/quran` (index and search), `component/Verse.kt`, `core/quran`'s reader, `core/domain/QuranHub.kt`.
- **Downloads:** 14, alone, except for a few lines in `MushafScreen.kt`.
- Inside a track: the engine half of 2 beside 1; the printed verse of 10 beside 6 and 7.
- **Where the tracks still meet:** `component/Sheet.kt`, `component/Containers.kt`, `component/Chips.kt`, `icon/AppIcon.kt`, `core/navigation/src/commonMain/kotlin/app/albayt/core/navigation/AppNavKey.kt`, the one strings file of `feature/quran`, `NavigationJourneyTest` (one test walks index, search and reader), `smoke.yaml`, `screens.md`, `STATUS.md`.
- 4 and 8 meet on the switch «أخفِ الأشرطة وحدها»; 6 and 8 meet on open point 12.

**What the stage's exit asks for and the tree does not have**
- A speed test for search: `tooling/benchmark` holds only `StartupBenchmark`.
- A reader journey: only `SearchJourneyTest` and `NavigationJourneyTest` exist.
- The page check of open point 22.
- The test with a held connection.
- The test that the words lit on screen are the engine's (`search.md`, "Drawing").

**Stage 1's leftovers that touch this**
- The rules for sizes: the sheet rule is needed by version 8.
- The cleanup of «مكية / مدنية» and the doors line overlaps versions 6 and 15.
