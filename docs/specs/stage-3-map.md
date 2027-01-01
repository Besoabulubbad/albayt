# Stage 3, «دراسة» and «المرجعيات»: a map of what is built and what is left

**What this page is.** A reading of the tree as it stood on 24 December 2026 (commit `0c388526`), made to plan stage 3 of [the plan](../plan.md): every board frame of «دراسة» and «المرجعيات» against today's code, the design-system pieces they need, where the documents leave something open or disagree, and a proposed cut into small versions ([the working rhythm](../guides/working-rhythm.md)). It was written by an agent that changed, built and ran nothing. Engineering has not yet checked it line by line.

**How to use it.** It is a working paper, not a decision. The plan, the ADRs, [screens.md](screens.md) and [design-requests.md](../design-requests.md) win wherever they differ from it. Each open point in part 3 is settled in its own document, in the version that needs it, and is struck here when it is. When stage 3 ends, this page is deleted.

**What this rests on**
- **Read:** `CLAUDE.md`, the plan, `STATUS.md`, the ADR index and ADRs 0012, 0036, 0038, 0040, 0041 (its lines on Q8L) and 0050; [the map of stage 2](stage-2-map.md); the board's frames and captions, `design/v10/COPY.md`, `BRIEF-v10.md`, `DESIGN-ANSWERS-v10.md`, `ICONS.md`, `TEST-REPORT.md`, `tokens.json`; `screens.md`, `design-requests.md`, `search-rules.md` §1 and §2; `docs/testing/README.md`, `search.md`, `quran.md`; `docs/guides/copy-and-accessibility.md`; `docs/analytics/tracking-plan.md`; `docs/architecture/modules.md`; `THIRD_PARTY.md` and `core/quran/sources/SOURCES.md`; and the code named in each row below.
- **Looked at:** the two pictures made with the real page fonts, `design/v10/board/real/Q8-360-100-L.png` and `Q9-360-100-L.png` (light, 100% text, 360 dp). The other frames were read from the board's own markup, light side. Dark, 130%, 200% and 320 dp were not looked at. No screen of this stage is built, so there are no screenshots of ours to compare.
- **Inferred:** the generated token objects are not in the tree. I take a token as available when `design/v10/tokens.json` names it.
- **Not done:** the bundled Quran database was not built or opened. Every number about the data below is one that a test or a document in the tree pins, and says which.

## 1. The screens

**How the list was decided.** The plan's stage 3 names Q8, Q1c, Q9 and Q8L. The map of stage 2 left to this stage Q1c, Q8, Q8L, Q9, E1, Q8r and Q9r: those seven are the first table. The second table holds ten frames of other stages that carry a control which leads here or a part that waits for this stage: Q2, K4, Q3b, Q3c, Q3d, Q5, Q7, A1, A9 and O6. The third list is what this stage needs and no frame draws. Left out: the widget of قُرآن, whose door «المرجعيات» is stage 6.

### The frames of this stage

| Code, name | Draws | Stands on today | Missing |
|---|---|---|---|
| **Q8** المصحف ، دراسة | The reader's top bar with the switch on «دراسة», search and ⋮. A line under it: a round outlined arrow at each end (the ayah before, the ayah after), «البقرة ١٥٢», and «الصفحة ٢٣ ، الحزب ٣» under it. A card with the whole ayah and its end mark. A segmented control: «الكلمات», «المتشابهة», «ملاحظاتي». Under «الكلمات» a list, one row for a word: the word in the Quran's lettering, «الجذر: ذ ك ر ، من اللغة» under it, an arrow at the row's end. At the bottom three outlined buttons: «ملاحظة», «علامة», «انسخ». Caption: a tap on a word lists every place its root appears; «المتشابهة» is ayahs close in wording, side by side; «علامة» offers the collections as in Q3c; switching back to «قراءة» returns to the page at this ayah | `GetAyahStudy` (`core/domain/GetAyahStudy.kt`, registered in `DomainModule.kt`, `GetAyahStudyTest`) already gathers the ayah, its surah, its place (page, juz, hizb), each word's root, lemma and stem, the phrases it shares, and the collections that hold it with their notes, live. Behind it `QuranStudy` (`core/quran/QuranStudy.kt`): `morphology` (`MorphologyTest`), `sharedPhrases` (`SharedPhrasesTest`), `wordStudy`, every place of a word's root grouped by form (`WordStudyTest`), `rootUsage`. `AyahActions` (`core/domain/AyahActions.kt`) gives «علامة» and the words to copy. `ReaderTopBar` (`component/ReaderBars.kt`) left its middle empty for the switch. `ScreenName.Study`, `StudyTab` and `StudyFollow` are typed (`core/analytics/AnalyticsEvent.kt`, `AnalyticsCodes.kt`) | **Not built.** No feature calls `GetAyahStudy`, `wordStudy` or `rootUsage`. No screen, state, navigation key or strings. `AyahStudy` also carries the doors that quote the ayah, which Q8 does not draw. Only «الكلمات» is drawn: the other two parts, the list a word's tap opens and the note's writing are in the list of what is not drawn |
| **Q8r** (picture) | Q8 with the real page fonts: the ayah at 1.0 P, the word rows at 0.9 P, the gap between words 0.14 of the letter size | `tokens.json` has `verseSize.studyAyah` 1.0, `studyWord` 0.9, `wordGap`, `lineHeight` and `page1Scale` | **Not built.** A verse outside the page is still drawn in the stand-in family (`AppTheme.verse`, whose comment says so; `component/Verse.kt` uses `VerseSizes.searchResult` only). `QuranWord` carries no page and the `ayahWords` query of `Quran.sq` does not read the word's page, so a word cannot yet be given its own page's font (stage 2's version 10) |
| **Q8L** دراسة مغلقة | The reader on «قراءة». In the switch, «دراسة» has a small lock before it. Over the page bar a line of confirmation with a lock and «قريبًا». Caption: the owner can close «دراسة», open it for some people or for everyone (O6); closed, it stays visible with a lock; the same lock is on «ادرس» (Q3b), «الدراسة مباشرة» (Q5) and «الآيات المتشابهة» (Q1c); collections, notes, bookmarks and the advanced search stay open; until the owner's page exists «دراسة» is open for everyone | The main page does the same for ضِياء and فُرقان: `HomeIntent.OpenClosed`, the line «قريبًا» for four seconds (`feature/home/HomeScreen.kt`, `HomeContract.kt`, `HomeViewModelTest`). `AnalyticsEvent.LockedTap`, `LockedPlace.Study` and `UserProperty.Open` are typed. `AppIcon.Locked` and `Toast` (`component/Containers.kt`) exist | **Not built.** Nothing in the tree says whether a part is open: no interface, no kept answer, and the service that decides is stage 5. `UsageCounts.kt` (`app/shared`) sets every `open_…` property to "no". No segment with a lock and no row with a lock |
| **Q1c** الفهرس ، المرجعيات | The index's top bar, the search way in, and the three tabs with «المرجعيات» chosen. Then four chips: «الكل», «العلامات», «المجموعات», «الملاحظات». The head «مجموعاتي للدراسة» with «جديدة» and a plus at its end, and two cards side by side: a folder icon, a name, a line («١٢ آية ، ٣ ملاحظات»). The head «ادرس» and a list of three rows, each an icon, two lines and an arrow: «البحث المتقدّم», «الآيات المتشابهة», «ملاحظاتي» («٧ ملاحظات على ٥ آيات ، لك وحدك»). The head «علاماتي» with «الكل» at its end, and a list of bookmarks: a bookmark icon, the reference («البقرة ١٥٣», «الملك ١ إلى ٥»), «الصفحة ٢٣ ، اليوم», an arrow. Caption: on the device, no account. The caption still names topics; the frame draws none, as answers A.4 say. At 320 dp and 130% the chips wrap (`TEST-REPORT.md`) | The index and its tabs (`feature/quran/QuranIndexScreen.kt`, `IndexTabs` in `component/Index.kt`); `IndexTabCode.Shelf` is typed. `CollectionsRepository.collections()` gives each collection's name, how many ayahs it holds and its last change; `AyahActions.collections()` and `newCollection` with `CollectionNames`; the sheet that asks a new collection's name (`feature/mushaf/Keeping.kt`, `component/NameField.kt`). `Chip`, `SectionHeader`, `RowList`, `ListRow`. `ShelfFilter`, `ShelfOpenItem` and `CollectionFrom.Shelf` are typed | **Not built,** and the tab is not drawn (`screens.md`, "The index"). `IndexTab` has two values. There is no `:feature:shelf`. The repository gives no list of bookmarks with the day each was set (the `verses` query of `Collections.sq` leaves `added_at` out), no count of a collection's notes, no count of all notes and their ayahs, and no list of all notes. Q7 has no page or key of its own for «البحث المتقدّم» to open. The card in a grid is not in the design system. The pages behind «الآيات المتشابهة», «ملاحظاتي» and «الكل», and the other three chips, are not drawn |
| **Q9** مجموعاتي | A top bar: back, «مجموعاتي», a plus in the accent colour. A list of collections: a folder icon in the accent, the name, «٤ آيات ، اليوم», an arrow. A line: «على هذا الجهاز ، بلا تسجيل دخول.» Then one card: «البقرة ٤٥» in small words, six dots (a handle) at its end, and the whole ayah. «بيانات مثال». Caption: named collections of ayahs with private notes | All of `CollectionsRepository` (`core/data/CollectionsRepository.kt`): `collections`, `verses` (the person's order, the note), `create`, `rename`, `delete`, `move`, `setMembership`, `setNote`; seven tests in `CollectionsRepositoryTest`, on a database kept in memory. `ScreenName.Collections` and `Collection` are typed | **Not built.** Outside the repository and its test nothing calls `verses`, `rename`, `delete`, `move` or `setNote`. The frame draws the list of collections and one ayah's card on one screen: a collection opened, its note, its menu, renaming, deleting and what the handle does are not drawn. The card is not today's `VerseCard` (an outline, a play button) |
| **Q9r** (picture) | The ayah of a collection at 0.85 P, with its end-of-verse mark | `verseSize.collection` 0.85 in `tokens.json` | **Not built,** for the reason of Q8r |
| **E1** مرجعيات فارغة | A top bar: back, «مجموعاتي», a plus. In the middle: «لا شيء هنا بعد», then «علّم آية أو اكتب ملاحظة ، فتجدها هنا.», then an outlined button «افتح المصحف». Caption: the pattern for every empty list, the same for bookmarks and notes; loading is grey blocks after 400 ms; an error says what went wrong and offers «أعد المحاولة» | `EmptyState` (`component/Containers.kt`) draws this when it is given no icon. `rememberLoadingBlocksShown` (`component/Index.kt`) holds the 400 ms | **Not built.** The empty words for bookmarks alone and for notes alone are not written anywhere. Grey blocks exist only in the shape of the index's rows (`IndexRowBlocks`, `JuzBandBlocks`) |

### Frames of other stages with a part that waits for this one

| Code, name | The part | State today |
|---|---|---|
| **Q2** المصحف ، قراءة | The switch «قراءة ، دراسة» in the middle of the top bar | The reader's bars are built without it (`ReaderTopBar`; `screens.md`, "The reader's bars": "not drawn yet", it joins with «دراسة») |
| **K4** (rule) | The switch on paper: its track is the page's `neutral`, its thumb the paper, its ring `mushafPage.line` | **Missing.** `SegmentedControl` (`component/Chips.kt`) takes the app's colours only |
| **Q3b** المزيد | A sheet titled «البقرة ١٥٢» with two rows: «ملاحظة» («اكتب ملاحظة على هذه الآية») and «ادرس» («كلماتها والآيات المتشابهة»). With several ayahs selected, «ملاحظة» only | **Built with «ملاحظة», 25 December 2026** (version 5); «ادرس» waits for «دراسة». Before that: **Old look.** «المزيد» still opens `AyahSheet`'s tiles (علامة، شارك، انسخ) and `RecitationRow` («نزّل تلاوة …») (`feature/mushaf/MushafScreen.kt`, `RangeSheet.kt`, `RecitationRow.kt`). `AyahAction.Note` and `Study` are typed (`AnalyticsCodes.kt`); the tracking plan says they "wait for their places". The icons `pen-line` and `sprout` are not in `AppIcon`. This is stage 2's version 15, left for here |
| **Q3c, Q3d** علامة، أضف إلى مجموعة | The bookmark, its line, the sheet of collections | **Built** (`Keeping.kt`, `KeepingTest`, `MushafViewModelTest`). Left for this stage by `screens.md` ("Not built yet"): a page that lists what is kept, a second way to the collections, and renaming, deleting and reordering a collection. Q8's «علامة» is to offer the collections "as in Q3c" |
| **Q5** إعدادات القراءة | Its first row, «الضغط على آية يفتح»: «أدوات الآية» or «الدراسة مباشرة» | **Not built.** `ReadingSettingsSheet.kt` holds the margins, the page's colour, the font's download and the row «التنزيلات». `ReaderSettings` (`core/domain`) keeps margins, theme and `hideBars`. The setting's codes are typed (`SettingValue.Tools`, `Study`). Stage 2's version 8 is not out |
| **Q7** البحث المتقدّم | "Opened by «بحث متقدّم» in the search, and from المرجعيات" | Still a panel inside the search (`feature/quran/AdvancedSearchPanel.kt`). `AppNavKey.kt` has `MushafSearchKey(query)` and no key for the advanced search. Stage 2's version 13 is not out |
| **A1** حسابي | The row «مرجعياتي» («علامات ، مجموعات ، ملاحظات»), "the same shelf as in قُرآن" (brief, §8) | The page is built with two rows, «الإعدادات» and «عن البيت» (`feature/account/AccountScreens.kt`). The rest of A1 is stage 5 |
| **A9** ما نحفظه عنك | «على هاتفك فقط»: «ملاحظاتك ومجموعاتك وعلاماتك» | **Built,** with these words (`keep_phone`, `keep_phone_shelf` in `feature/account`'s strings). Open point 16 is about whether they hold |
| **O6** ما هو مفتوح | The owner's control that sets «دراسة» to «مغلق», «لأشخاص» or «للجميع» | **Not built:** the owner's page and the service are stage 5 (plan; ADR 0040) |

### What this stage needs and no frame draws

1. The part «المتشابهة» of Q8, and what "side by side" looks like.
2. The part «ملاحظاتي» of Q8.
3. The list a tap on a word opens: every place its root appears.
4. Writing and changing a note: the sheet or page, its field, its buttons.
5. The page behind «الآيات المتشابهة» in Q1c.
6. The page behind «ملاحظاتي» in Q1c.
7. The page behind «الكل» beside «علاماتي».
8. Q1c under the chips «العلامات», «المجموعات» and «الملاحظات».
9. One collection, opened: its ayahs, the note on each, its menu.
10. Renaming and deleting a collection, taking an ayah out of one, deleting a note, each with its question and its words.
11. A word's row when the word has no root.
12. Q8 while a recitation plays, on a phone on its side, and at the first and last ayah of the Quran.
13. Q5, Q3b and Q1c with their lock (Q8L draws only the reader's switch).

## 2. The components

Files are under `core/designsystem/src/commonMain/kotlin/app/albayt/core/designsystem/`.

| Piece (board style) | Needed by | State | File |
|---|---|---|---|
| Top bar (`.top`) | Q9, E1, the undrawn pages | Matches, but an action has no accent colour: Q9 draws its plus in the accent, E1 draws it plain | `component/TopBar.kt` (`TopBarAction`) |
| Index tabs (`.qtabs`) | Q1c | Matches; it takes any number of tabs | `component/Index.kt` |
| Chip (`.chip`) | Q1c | Matches; the 48 pitch of wrapped rows is the caller's | `component/Chips.kt` |
| Segmented control (`.seg`) | Q8's three parts | Matches | `component/Chips.kt` |
| Card (`.card`) | Q8's ayah, Q9's ayah | Matches as a ground; what stands in it is below | `component/Containers.kt` |
| List, row, divider | Q1c's rows, Q3b's rows | Match | `component/Containers.kt` |
| Section head (`.sec`) | Q1c | Matches for «علاماتي» with «الكل». Its link has no icon, and «جديدة» is drawn with a plus | `component/Containers.kt` (`SectionHeader`) |
| Sheet and scrim (`.sheet`), the ⋮ menu | Q3b, the note, a collection's menu | Match | `component/Sheet.kt`, `component/MenuItem.kt` |
| Line of confirmation (`.toast`) | Q8L, Q8's saved line | Matches, icon and action included | `component/Containers.kt` |
| Empty state | E1 | Matches when given no icon | `component/Containers.kt` (`EmptyState`) |
| The 400 ms before grey blocks | every list | Matches | `component/Index.kt` (`rememberLoadingBlocksShown`) |
| Outlined button (`.btn2`) | E1, Q8's bottom row | Matches, one at a time | `component/ButtonKind.kt` |
| A field for a name | a new collection, renaming one | Matches | `component/NameField.kt` |
| Reader top bar (`.rtop`) | Q8, Q8L, Q2 | Another shape: back, an empty middle, search, ⋮. No room for a switch is given to the caller | `component/ReaderBars.kt` |
| Collection row (Q9's `.row`) | Q9 | Another shape: `ListRow` sets the title in `label` and the icon in `textMuted`; Q9 sets the name in `subhead` and the icon in the accent | `component/Containers.kt` |
| Verse card | Q9 | Another shape: `VerseCard` is an outline with an optional play button; Q9's is a filled card with the reference, a handle and the verse | `component/Verse.kt` |
| Ayah sheet of tiles | Q3b | Old look: replaced by a titled list of two rows | `component/Sheet.kt` (`AyahSheet`) |
| Verse style outside the page | Q8, Q9 | Stand-in font only | `AppTheme.kt` (`verse`), `component/Verse.kt` |
| Printed verse outside the page | Q8, Q8r, Q9, Q9r | Missing (stage 2's version 10): each word from its own page's font, gap 0.14, page 1 at 4/3, the end mark kept with the last word | none |
| A single printed word on a row | Q8's word rows | Missing | none |
| Switch on paper, and a segment with a lock | Q2, Q8, Q8L, K4 | Missing | none |
| The line with an arrow at each end | Q8 | Missing as a piece. H5's arrows between months are top bar actions (`TopBarAction.outlined`), not a line under a bar | none |
| A row of three buttons that share the width (`.tool3`) | Q8 | Missing; the board stacks them at large text | none |
| Collection card in a grid of two (`.gcard`, `.grid2`) | Q1c | Missing; the board makes the grid one column at large text | none |
| A row or card with a lock | Q3b, Q5, Q1c under Q8L | Missing, and not drawn | none |
| A field of several lines | the note | Missing, and not drawn: `NameField` is one line | none |
| Two verses side by side | «المتشابهة» | Missing, and not drawn | none |
| Moving a card by its handle | Q9 | Missing | none |
| Grey blocks for these lists | Q1c, Q8, Q9 | Missing: blocks exist for the index's rows only | `component/Index.kt` |
| Icons `pen-line`, `sprout`, a folder, six dots, the icon of «الآيات المتشابهة» | Q3b, Q8, Q1c, Q9 | Missing drawables; the last three are not in `ICONS.md` either (open point 20) | `icon/AppIcon.kt` |

Outside the design system: Q1c and Q9 say «اليوم», «أمس» and «الجمعة». `AppFormatter` (`core/localization`) has no words for a day; `feature/account` has its own «اليوم» and «أمس» for the update's row.

## 3. Left open, or where documents disagree

Nothing here is decided.

**The three levels, and the one source**

1. ~~**What a word's row may show.**~~ Q8's caption and brief §5 say "each word with its root, labelled «من اللغة»". ADR 0012 (S3) promises the root, the lemma, the number of occurrences and every occurrence; `WordMorphology` carries root, lemma and stem. No v10 document says whether the lemma, the stem or a count is shown. The guide (`copy-and-accessibility.md` §1) describes «من اللغة» as "what a word means in Arabic"; the app holds no meanings, only roots and forms. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): the word, its root and the root's places; with no root, the places of its own form.
2. ~~**A word with no root.**~~ The ayah's text on the board has six words and Q8 lists four; the two left out look like the ones without a root (I did not open the database to check). `SOURCES.md` counts 27,134 words without a root. No document says whether such a word has a row, what the row says, or whether it can be tapped. `QuranStudy.wordStudy` falls back to the lemma, then the stem, then the word alone. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): a row like the others, «بلا جذر», which opens its places.
3. **Where roots come from, and their terms.** `THIRD_PARTY.md`: QUL's morphology has "no written licence found", and "its root counts match the Quranic Arabic Corpus exactly, so it may derive from it (GPL v3)". ADR 0012 says the Corpus "is not used (GPL v3 with a no-modification clause)". The build changes the data: `MorphologyRepair` drops and fills links (`search-rules.md` §1), while `SOURCES.md` says every file is shipped as downloaded. ADR 0036 hides «الموضوعات» "until a source with a clear licence is named". The plan's release checklist still has the permission request unticked. No document says whether «دراسة» may show roots, as a named part of the app, before that answer comes. The search already uses them.
4. ~~**The person's note and the level «تأمّل».**~~ The guide's third level is "a reflection in the app's words". ADR 0012 (S1) and `Collections.sq` call the person's note «تأمّل» («تأمّلي (خاص بي)»). COPY.md calls it «ملاحظة» and «ملاحظاتي». No document says whether a note shown under a verse carries a label, or that the three levels are about the app's words only. **Settled, 25 December 2026** (owner's hand to engineering: "I don't know you decide. I will use and see if it's useful."; `design-requests.md`, "Decided, not asked", "Notes"; `screens.md`, "Notes"): a person's note is «ملاحظة», the design's word, and is theirs, not one of the app's three levels: those are about what the app says. Where its first line stands under a verse it carries the note's icon and nothing else, and a screen reader hears «ملاحظة» before it. The storage's old column, which called it «تأمّلي», is not used.
5. ~~**A word drawn alone.**~~ `CLAUDE.md`: "A quote appears only with its full verse." Q8 draws each word on its own row, in the Quran's lettering, under the whole ayah. No document says whether the ayah's card stays in sight while the rows scroll. And the guide sets a root or a lemma "in the app's font, never in the Quran's", while `Quran.sq` keeps lemmas "in the Mushaf's script": if point 1 shows a lemma, its font is not said. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): the ayah's card stays in sight over the words while it takes half the height or less; the words are in the page's letters.

**Similar verses**

6. ~~**What "similar" means.**~~ The board: "ayahs close in wording" (Q8), «آيات تتقارب ألفاظها» (Q1c). ADR 0012 (S4): "shared phrases computed from the text, and shared rarer roots". What is built is the first half only: runs of at least four words in a row, equal in the search's form, that stand in two or more ayahs (`SharedPhrases.MIN_WORDS` in `build-logic`; 2,181 phrases in 6,459 places, the longest 24 words, the commonest in 89 places, pinned by `QuranDatabaseBuilderTest`). Two ayahs alike but for a word in the middle, with fewer than four words in a row on each side, are not found; a four-word formula is. No rules page says what counts as close, and nothing checks the result against a second builder as the search is checked. **Settled, 1 January 2027** ([ADR 0072](../adr/0072-words-together-are-counted-when-asked-and-alike-means-four-words.md), [study.md](screens/study.md)): four words or more in a row, equal by letters, and the page says so. Proven by a second count ([search-rules §12](search-rules.md)).
7. ~~**"Side by side."**~~ Not drawn, for the part of Q8 or for the page of Q1c. The table of sizes (answers A.2) has no row for a similar verse. No document says what is lit: the shared words, or the words that differ. Each verse must be whole. **Settled, 1 January 2027** ([ADR 0072](../adr/0072-words-together-are-counted-when-asked-and-alike-means-four-words.md), [study.md](screens/study.md)): one under another, each whole, with the shared words lit.
8. ~~**The page «الآيات المتشابهة».**~~ Q1c's row and the tracking plan's screen `similar_verses` point at a page for the whole Quran. Its order and grouping are not said. `QuranStudy` gives the phrases of one ayah only; the query `allPhrasePlaces` is used by a test alone. **Settled, 1 January 2027** ([ADR 0072](../adr/0072-words-together-are-counted-when-asked-and-alike-means-four-words.md), [study.md](screens/study.md)): every run that ayahs share, the longest first, each in the ayah it first stands in.

**How a verse is drawn in a list**

9. ~~**ADR 0050 and this stage's lists.**~~ ADR 0050 lets a "list of search results" be plain text, plain by default, and keeps ADR 0036's printed shape for "a verse quoted on any other screen". ADR 0036 names "study, collections" as printed, and Q8r and Q9r draw them so. No document says which the list of a root's places is. If the tap opens the advanced search set to «الجذر», it is the search's own list and follows «نتائج البحث»; if it is a list of «دراسة», it is "another screen". The same holds for the similar verses, a collection's ayahs and the notes. The owner's reason in ADR 0050, an eye running down many verses to find one, fits a root's list too: `SOURCES.md` pins one root at 1,722 places. The table of sizes has no row for a root's place either. **Settled, 24 December 2026:** the owner chose one setting for every list of verses (ADR 0050): a root's places, the similar verses, a collection's ayahs and the notes list draw a verse in the form chosen in الإعدادات; a verse shown by itself stays printed. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): the list of a word's places follows the chosen form; the one ayah of Q8 and of the walk is printed.
10. **Q8r against its own picture.** The caption says that with the gap of 0.14 "this ayah stays on one line". The picture `board/real/Q8-360-100-L.png` shows it on two.

**Notes**

11. ~~**Where a note belongs.**~~ Q3b: «ملاحظة», "a note on the ayah". Q1c: «٧ ملاحظات على ٥ آيات». Q9 and brief §5: collections "with a note on each". The storage keeps one note for an ayah in a collection (`collection_verse.note`); `setNote` needs the ayah to be in that collection, and an ayah taken out and put back comes back without it (`CollectionsRepositoryTest`, `removing_and_adding_again_puts_the_verse_last_without_its_old_note`). No document says whether a note is the ayah's or the collection's, whether an ayah can have several, or what becomes of a note when its ayah leaves a collection or the collection is deleted. `screens.md` rules that a bookmark is apart from the collections, so a note kept in «العلامات» would set a bookmark. **Settled, 25 December 2026** (owner's hand to engineering: "I don't know you decide. I will use and see if it's useful."; `design-requests.md`, "Decided, not asked", "Notes"; `screens.md`, "Notes"): a note belongs to an ayah, or to a run of ayahs that follow each other in one surah, and to nothing else. One note for a place; an ayah inside a noted run has its own. It is kept in a table of its own (`note`, migration 1), so a collection deleted, or an ayah taken out of one, takes no note with it, and a note sets no bookmark. `collection_verse.note` and `setNote` stay, unused.
12. ~~**A note or a bookmark on several ayahs.**~~ Q3b keeps «ملاحظة» for a selection of several. Q1c draws one bookmark row for «الملك ١ إلى ٥». The storage is ayah by ayah: `MushafViewModel` calls `AyahActions.toggleSaved` for each, and nothing remembers that they were kept together. And the words differ: COPY.md writes «١ إلى ٥»; the guide §2 and `AppFormatter.range` write an en dash with no spaces. **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): for a bookmark. Storage stays ayah by ayah; neighbouring ayahs of one surah kept within two seconds of each other are shown as one row, in COPY.md's words (`BookmarkRuns`, `BookmarkRunsTest`). A note on several ayahs is still open, with notes. *Settled with notes, the same day: a note on several ayahs is one note on their run (point 11).*
13. ~~**Writing a note**~~ is not drawn: a sheet or a page, its limit, whether it is kept as typed or by a button. The quality bar asks that "nothing the user typed is ever lost: drafts survive rotation, process death and leaving the screen". **Settled, 25 December 2026** (owner's hand to engineering: "I don't know you decide. I will use and see if it's useful."; `design-requests.md`, "Decided, not asked", "Notes"; `screens.md`, "Notes"): a page of its own, with the ayahs whole over a field of several lines; plain text up to 2,000 characters; kept as typed, with no button, half a second after a key, at once when the app leaves the front, and when the page is closed.
14. **Deleting, renaming, taking out, sharing.** None is drawn and COPY.md has no words for them. ADR 0012 (S1) promised sharing a collection as plain text; the guide says a verse is shared as the verse and its reference "and nothing else". No v10 document speaks of sharing or exporting a collection or a note. **Settled for a note, 25 December 2026** (the same hand): deleting a note is in its page's ⋮, with its question and its words; a note is not shared or exported. Sharing a collection is still open.
15. ~~**A deleted note stays in the file.**~~ `removeVerse` and `deleteVersesOf` set `deleted = 1` and leave the row with its note; the head of `Collections.sq` says the flag is there "so Phase 7 can sync". No document says when such rows are cleared, or that v10 still plans a sync: `screens.md` §9 (history) describes one, `overview.md` and A9 say the shelf is on the phone. Version 1 of the cut left this as it is and tests it: after an update and after a killed process, a row marked deleted stays hidden and stays in the file (`KeptDataTest`). The point itself is still open. **Settled, 25 December 2026** (owner's hand to engineering: "I don't know you decide. I will use and see if it's useful."; `design-requests.md`, "Decided, not asked", "Notes"; `screens.md`, "Notes"): a deleted note is a deleted row, and its words are overwritten in the database's files (`Erasing`; `ErasingTest`, `KeptDataTest`). There is no flag on a note and no sync to keep one for. The rows of the old design that are marked deleted (a collection, an ayah taken out of one with its old note) stay as they are: no version since wrote a note there, and clearing them is not this piece.
16. **"On your phone only", and the phone's backup.** A9 and Q9 say the shelf stays on the phone. The manifest allows backup, and `backup_rules.xml` and `data_extraction_rules.xml` leave out `usage.xml` alone. As I read them, the person's database goes with Android's cloud backup and with a move to another phone; I did not try it. No document says whether that agrees with the words, or which the owner wants: notes that survive a lost phone, or notes that never leave it. **Settled, 24 December 2026:** the owner chose to keep the phone's backup and to make the words true. «ما نحفظه عنك» is to say the shelf is on the phone and in the phone's own backup when that is on, and never reaches us; built 25 December 2026.

**Bookmarks, collections, the shelf**

17. ~~**Two drawings of the collections, and what E1 is empty of.**~~ Q1c draws them as cards under «مجموعاتي للدراسة»; Q9 draws them as rows under «مجموعاتي». Nothing drawn on Q1c leads to Q9. E1 has Q9's bar, but its words speak of the whole shelf and answers D.24 call it "an empty المرجعيات". Where «افتح المصحف» opens is not said (brief §5: قُرآن "does not track reading"). **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): on the tab the collections are Q1c's cards, and a card opens that collection's page; Q9's list of rows waits for a way to it. E1 is the tab with nothing kept; «افتح المصحف» opens the reader where the reading was left, or on page 1.
18. ~~**The chips.**~~ Only «الكل» is drawn. What the other three show, and whether «الكل» beside «علاماتي» is a page or the chip «العلامات», is not said. **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): no chips, and no «الكل» beside «علاماتي», until there is a true set of filters.
19. ~~**Order and dates.**~~ Q1c and Q9 show a day beside a bookmark and a collection. No document gives the order of bookmarks (newest first, or the Mushaf's), or says whether Q9's handle moves ayahs, collections or both (`move` moves an ayah inside a collection). **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): bookmarks the last kept first, each with its day; collections the last made first; inside a collection the person's own order, changed one place at a time from a row's ⋮.
20. ~~**Icons.**~~ `ICONS.md` gives `layers` for "مجموعة, collections", and Q3d is built with it. Q1c and Q9 draw a folder. `ICONS.md` lists no folder, no six dots, and no icon for the row «الآيات المتشابهة», and leaves Q9 out of `plus`. **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): a collection keeps `layers`; no handle and no pulling, a ⋮ menu moves. The icon of «الآيات المتشابهة» is still open, with its row.
21. ~~**Which module holds the tab.**~~ `modules.md` gives Q1c and Q9 to `:feature:shelf` and forbids one feature depending on another. Q1c is a tab inside the index's screen, which is `:feature:quran`'s. A1's «مرجعياتي» opens "the same shelf" from `:feature:account`. No document says how one screen holds another feature's list, or what the shelf is when it is opened from حسابي with no index around it. **Settled, 25 December 2026** (owner's hand to engineering; `design-requests.md`, "Decided, not asked"; `screens.md`, "«المرجعيات»"): `:feature:shelf` gives its list as rows, and the app's shell hands them to the index's screen, which keeps the third tab for them (`modules.md`). From حسابي it will be the same list as a page of its own, when that row exists.

**«دراسة» as a place**

22. ~~**A mode of the reader, or a place of its own.**~~ Q8: "the same place in the Quran, one ayah at a time". `screens.md` ("One history") has Back walk out the way one came in. No document says whether the switch adds a step to the history, which ayah «دراسة» opens on when none is selected, or what the arrows do at a surah's end. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): a place of its own, one step of the history; it opens on the selected ayah, and the arrows go on over a surah's end.
23. ~~**Listening inside «دراسة».**~~ Q8's bottom row has no «استمع» and the frame shows no player bar. Answers A.1: on the Mushaf page the dock's slot is the player bar. No document says where a recitation that is under way shows in Q8, or whether Q8 follows the recited ayah. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): the dock shows under it, as under every page of قُرآن; the page does not follow the recitation.
24. ~~**«الدراسة مباشرة».**~~ With it chosen a tap on an ayah opens «دراسة». No document says how an ayah is then selected to listen, copy or share, or what a long press does. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): the tap selects the ayah and opens its page over the reader; a long press selects.
25. ~~**A control of three parts when one exists.**~~ Stage 2 ruled that tabs "are the ones whose lists exist" (`screens.md`, the index). If «الكلمات» is built before «المتشابهة», no document says whether Q8's control is drawn with fewer parts. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): no control while there is one part.

**The lock**

26. **What of ADR 0040 this stage builds.** The plan: "«دراسة» sits behind the access list of ADR 0040". The service that decides, accounts and O6 are stage 5, and until then it is "open for everyone". `docs/testing/README.md` asks for the access list "tested closed, open for one, open for all, and offline". No document says how much of that is this stage's, where the kept answer lives, or how the closed state is reached to be tried before a service exists.
27. **A lock and the rule of stage 2.** `screens.md` ("The reader's bars"): "a control whose place does not exist is not drawn, greyed or locked". Q8L: closed, «دراسة» "stays visible with a lock". The two meet if the switch is drawn only once «دراسة» exists; it is not written. And «قريبًا» is the word for a part that has not opened yet: no document gives the word for a part that was open and has been closed, or says what a person inside «دراسة» sees when it closes.
28. **`open_study` says "no" today.** `UsageCounts.kt` sets it so on every phone. ADR 0040 says «دراسة» is open for everyone until the owner's page exists, and the tracking plan reads «دراسة»'s line "among the counted people for whom it is open".

**Usage counts**

29. ~~**Names the tracking plan lacks.**~~ It has screens `study`, `similar_verses`, `collections` and `collection`, and the events `study_tab`, `study_follow`, `note_save`, `shelf_filter`, `shelf_open_item`. It has no screen for all notes, for all bookmarks, for a root's places or for writing a note, and no event for a note or a collection deleted or renamed. `study_follow`'s `root_places` does not say where it leads (point 9). **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): nothing of these pages is counted until the plan's owner gives them names.

**Proofs and bars**

30. ~~**What the exit's proof must prove.**~~ The plan: "every root shown is found by the search (proof)". There is a proof that every one of the 1,642 roots, however typed, finds all its words and nothing else (`ManualSearchProofs.kt`), and `MorphologyTest` pins a few counts both ways. No test starts from what «دراسة» shows, each word's root in each of the 6,236 ayahs, written as the board writes it («ذ ك ر»), and checks that the search finds that word there. And two counts exist: `rootUsage` counts the Mushaf's words, the search counts content words by the rules page. `search.md` lists no such proof. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): `WordStudyProof`, a second count from the source files: every form, every root against the search, every word of every ayah.
31. **When this stage needs the search proofs.** `search.md` names the engine, the oracle, their tests, the rules page, the sources and "the build of the database". A change to how similar verses are found changes that build. A screen that only reads is not named.
32. ~~**No number for these screens.**~~ `CLAUDE.md`: accuracy and performance "each has bars that are numbers". `docs/testing/README.md` and `quran.md` give numbers for the start, the search and a page turn. None is given for opening «دراسة», for a root's list or for the shelf. **Settled, 1 January 2027** ([ADR 0069](../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [study.md](screens/study.md)): half a second from the press to the page standing; 0.35 measured.
33. ~~**Which versions the kept data is tested from.**~~ `docs/testing/README.md`: "every stored-data change tested from each shipped version". Versions 0.1.0 to 0.10.0 are out, some only to early versions. `core/database` keeps no copy of any version's schema and has no migration file; its build file says every change after the first release adds one. No document says which versions count. **Settled, 24 December 2026:** every version that was ever published counts, the early ones too (owner). Versions 0.1.0 to 0.10.0 all made schema version 1: no table, column, index or default changed between them, only a comment inside `reading_position` at v0.9.0, which SQLite keeps. Both forms are kept under `core/database/src/commonMain/sqldelight/databases/`, and the steps are in [the testing page](../testing/README.md#changing-what-the-app-keeps).
34. ~~**A file from a newer version has no screen.**~~ **Settled, 31 December 2026,** by engineering: it has a page that says so and leads to the update ([errors.md](errors.md), version 6). As it was: Today's app refuses a database a newer version made and leaves it as it is (`NewerUserDatabaseException`); the app then stops, as it did before with the platform's own error. It can happen when an older version is put back over a newer one, or a newer version's backup is restored. No frame says what the person is told.
35. ~~**A file SQLite reports as damaged is deleted.**~~ **Settled, 31 December 2026,** by engineering: it is read back into a new file and set aside, and the person is told when something is missing (the same place). As it was: The platform's own answer to a damaged database is to delete the file and start empty, and the app has not changed it: a person would lose the shelf without a word. No document says whether the damaged file should be set aside instead, for how long, whether «ما نحفظه عنك» then names it, and what the person is told. Found while building version 1; not tried.

## 4. A proposed cut into versions

Before any of it, as plain changes with nothing to try:
- ~~**Make `:feature:shelf`** with its first code, and its line in `modules.md` (open point 21 says what it holds).~~ Made with version 3.
- **Split** `feature/mushaf/MushafScreen.kt` (699 lines): the sheet of «المزيد» into its own file, so the notes' row and «ادرس» do not meet there.

Four pieces of stage 2 are needed here and are not out: the printed verse outside the page (its version 10), reading settings (8), the advanced search on its own page (13) and «المزيد» (15).

The kept data first, then the shelf, then notes, then «دراسة», then the lock.

**1. The kept data cannot be lost** (no frame; the plan's exit). **Built, 24 December 2026.**
- ~~Needs first: open point 33.~~ Settled: every published version counts.
- ~~Adds: a kept copy of the schema that is out, the check of migrations, and tests over a real file: opened again, after a killed process, and from each shipped schema.~~ Done: the two forms of schema version 1 that v0.1.0 to v0.10.0 made, `verifyMigrations` in `check`, `KeptSchemaTest`, `KeptDataTest` and `KeptValuesTest` ([the testing page](../testing/README.md#changing-what-the-app-keeps)). It also added what the map had not asked for: a file from a newer version is refused and left as it is.
- Replaces: nothing. No migration was needed: no published version changed a table.
- Could break: opening `user.db` on a phone that has one.
- Guards: `KeptSchemaTest`, `KeptDataTest`, `KeptValuesTest`, with `CollectionsRepositoryTest` (in memory), `SearchHistoryRepositoryTest`, `PreferencesTest`.
- Left open: ~~points 34 and 35~~ (settled 31 December 2026); the iPhone's driver is not run against a kept file.
- Search: no.

**2. The answer to "is it open"** (ADR 0040; no frame yet)
- Needs first: open points 26 and 28.
- Adds: one place that says whether «دراسة» is open, kept on the phone, "open" until a service answers; `open_study` set from it.
- Could break: nothing a person sees. Guards: new tests, closed and open, the kept answer after a restart; `AnalyticsTest`.
- Search: no.

**3. «المرجعيات»: the tab, the bookmarks, the collections, the empty shelf** (Q1c in part, E1). **Built, 25 December 2026** (`screens.md`, "«المرجعيات»").
- ~~Needs first: the card in a grid, a list of bookmarks with their days, the words of a day. Open points 12, 17, 18, 19, 20, 21.~~ Done: `CollectionCard` and `CollectionCardLine`, `CollectionsRepository.kept`, `KeptDay`; the six points are settled above. Also «جديدة», which makes an empty collection.
- Left for later: the chips, the rows of «ادرس», «الكل» beside «علاماتي», the page from حسابي, and the iPhone's pictures (no iPhone run that night).
- Replaces: nothing; the index gains its third tab. Drawn without the rows whose places do not exist yet («الآيات المتشابهة», «ملاحظاتي»), and with «البحث المتقدّم» only once Q7 has a page.
- Could break: the index's first frame, the place each tab keeps. Guards: `QuranIndexViewModelTest`, `NavigationJourneyTest`, `ScreenViewsTest`, `CollectionsRepositoryTest`, the index's screenshots.
- Search: no.

**4. «مجموعاتي» and one collection** (Q9, Q9r). **Built in part, 25 December 2026:** one collection opened, with moving, taking out, renaming and deleting. Q9's list of the collections as rows is not built (point 17).
- ~~Needs first: the collection's row, the verse's card with its handle, the printed verse outside the page. Open points 9, 14, 17, 19.~~ A collection's ayah is a row of the list of verses (`ResultRow`, ADR 0050) with a ⋮, at Q9r's 0.85 P in the printed form. Of point 14, renaming, deleting and taking out have their questions and words; sharing a collection is still open.
- Replaces: nothing. Uses `rename`, `delete`, `move` and `verses` for the first time.
- Could break: a bookmark when a collection is deleted (they are apart: `screens.md`). Guards: `CollectionsRepositoryTest`, `CollectionNamesTest`, `KeepingTest`.
- **Search: only if it is the change that makes `core/quran`'s reader give each word its page;** then the proofs run, as stage 2's version 10 says. It was not: the reader gives an ayah with its page, which is what the row needs, and nothing of the search or of `core/quran` changed.

**5. Notes** (Q3b's «ملاحظة», the writing, «ملاحظاتي» in Q1c, the note on a collection's ayah). **Built, 25 December 2026** (`screens.md`, "Notes").
- ~~Needs first: version 1; a field of several lines; the `pen-line` icon. Open points 4, 11, 12, 13, 14, 15, 16.~~ Done: `NoteField`, `AppIcon.Note`, the table `note` by migration 1; the points are settled above (14 for a note only).
- Replaced: the tiles of «المزيد» by the board's titled list, with its first row. `AyahSheet`, `RangeSheet` and `RecitationRow` are gone: copy, share and «علامة» are on the ayah bar, and a surah's recitation is asked for in «التنزيلات».
- A note already in the old column is left where it is: no version that was handed out could write one.
- Guards: `ErasingTest`, `KeptDataTest`, `NotesRepositoryTest`, `NotesTest`, `NoteViewModelTest`, `NoteScreenTest`, `MoreSheetTest`, `MushafViewModelTest`, `NotesJourneyTest`, `NotesKilledJourneyTest`.
- Left for later: «ملاحظاتي» inside «دراسة» (version 9); the count of notes on a collection's card; a mark on a noted ayah of the Mushaf's page, which the board does not draw; the iPhone's pictures.
- Search: no.

**Since 1 January 2027 the order is [ADR 0067](../adr/0067-round-6-study-wallpapers-and-clips.md)'s,** four versions over the designer's sixth round. Three are built: 6, 7 and 10 below with the first, 8 with the third. 9 and 11 come with the fourth.

**6. «دراسة»: the place and «الكلمات»** (Q8, Q8r, Q2's switch, K4, «ادرس» in Q3b). **Built, 1 January 2027,** without the switch, which the design no longer has.
- Needs first: version 2; the switch on paper, the line with two arrows, the word's row, the row of three buttons, the printed verse and a single printed word, the `sprout` icon. Open points 1, 2, 3, 5, 10, 22, 23, 25.
- Replaces: the empty middle of `ReaderTopBar`. Keeps: `GetAyahStudy`, `AyahActions`.
- Could break: the top bar's hiding, the ways out of the reader, the selection. Guards: `GetAyahStudyTest`, `MorphologyTest`, `ReaderBarsTest`, `BarHidingTest`, `ReaderJourneyTest`, `NavigationJourneyTest`, `ScreenReaderTest`.
- Search: no, while it only reads.

**7. A root's places, and the exit's proof** (the tap on a word in Q8). **Built, 1 January 2027.**
- Needs first: version 6; open points 9 and 30. If it opens the advanced search, also Q7's own page and a key that carries the choice.
- Could break: nothing built; a wrong count would be the fault. Guards: `WordStudyTest`, `MorphologyTest`, the proof of every root.
- **Search: yes, run the proofs.** The new proof is a change to the search's tests.

**8. «المتشابهة»** (the part of Q8; Q1c's row and its page). **Built, 1 January 2027.**
- Needs first: version 6; two verses side by side. Open points 6, 7, 8, 9.
- Could break: nothing built. Guards: `SharedPhrasesTest`, `QuranDatabaseBuilderTest`.
- **Search: yes if point 6 changes what is found,** since that changes the build of the database. Built on today's phrases as they are: no.

**9. «ملاحظاتي» inside «دراسة»** (the third part of Q8). **Built, 2 January 2027,** as «في دراساتي» (Q8c), with the findings ([ADR 0073](../adr/0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md)).
- Needs first: versions 5 and 6.
- Guards: `GetAyahStudyTest` (`collections_and_notes_stay_live`).
- Search: no.

**10. «الدراسة مباشرة»** (Q5's first row). **Built, 1 January 2027.**
- Needs first: version 6 and stage 2's reading settings. Open point 24.
- Replaces: nothing; adds a kept setting to `ReaderSettings`.
- Could break: every tap on the page. Guards: `ReaderSettingsTest`, `MushafViewModelTest` (tap tests), `SelectionBarTest`, `BarHidingTest`.
- Search: no.

**11. The lock** (Q8L). **Built, 2 January 2027** ([study.md](screens/study.md), "The lock"). Points 26 and 27 are settled there: the service's last word is kept on the phone, and «قريبًا» is the one word for both.
- Needs first: version 2 for the answer, and versions 6, 8 and 10 for the four controls that take the lock. Open point 27.
- Adds: the segment and the rows with a lock, the line «قريبًا», `locked_tap` with `study`.
- Could break: «الدراسة مباشرة» when the part closes (answers, round 2: the tap then opens the ayah's tools). Guards: the tests of version 2, `HomeViewModelTest` for the pattern.
- Search: no.

At the edge of stage 5: the row «مرجعياتي» in حسابي (A1), which waits for open point 21.

Open points 29, 31 and 32 belong to every version: each says which events it adds, whether the proofs ran, and what it measured.

**In parallel**
- **The shelf:** 1, 3, 4, 5. Files: the new `feature/shelf`, `core/database` (`Collections.sq` and its migrations), `core/data/CollectionsRepository.kt`, new use cases beside `core/domain/AyahActions.kt`, the index's tab in `feature/quran` (`QuranIndexScreen.kt`, `QuranIndexContract.kt`, `QuranIndexViewModel.kt`).
- **«دراسة»:** 2, 6, 7, 8, 10, 11. Files: new files of `feature/mushaf`, with `MushafContract.kt`, `MushafViewModel.kt` and `ReadingSettingsSheet.kt`; `core/domain/GetAyahStudy.kt` and `ReaderSettings.kt`; `core/quran/QuranStudy.kt`; `component/ReaderBars.kt`; wherever the answer of version 2 lives.
- **Can start at once, side by side:** 1, 2 and 3. Version 6 can start beside them once open point 22 is answered; its final look, like version 4's, waits for the printed verse of stage 2.
- Inside a track: the design-system pieces of 6 beside 2; 7 beside 8.
- **Where the tracks still meet:** the sheet of «المزيد» (5 and 6 each add a row); Q8's part «ملاحظاتي» (version 9); Q1c's rows that lead to «دراسة» and their lock (3, 8, 11); `core/navigation/.../AppNavKey.kt`; `icon/AppIcon.kt`; `component/Containers.kt`, `component/Chips.kt` and `component/Verse.kt`; the strings file of `feature/mushaf`; `NavigationJourneyTest` and `ScreenViewsTest`; the tracking plan and `AnalyticsCodes.kt` if point 29 adds a name; `modules.md`, `screens.md`, `STATUS.md`.

**What the stage's exit asks for and the tree does not have**
- ~~A test that the shelf survives an app update: `core/database` has no migration file and no kept schema of a shipped version.~~ Version 1: `KeptSchemaTest`, `KeptDataTest`.
- ~~A test over a real file that is closed and opened again, and one after a killed process: every test of the shelf runs on a database kept in memory (`inMemoryUserDatabase`).~~ Version 1: `KeptDataTest`. The older tests of the shelf still run in memory.
- ~~Notes at all, beyond a column and `setNote`.~~ Version 5.
- The proof that every root shown is found by the search (open point 30).
- Behind the exit, from `docs/testing/README.md`: the tests of the access list; a journey of the shelf and of «دراسة» (the journeys in `app/shared` cover search, the reader's bars, navigation, the shapes of screen, the moon, the update and usage).
- The screenshots of Q8 and Q9 from the app, owed to the designer (`design-requests.md`, "Still owed").
