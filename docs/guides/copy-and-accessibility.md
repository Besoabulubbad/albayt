# The rules of the app's words and of its use by everyone

The rules of the Quran's text among other words, of direction, of copy, of accessibility and of motion that design v10 keeps from the designs before it.

**Where they come from.** They were written in the files of the earlier designs: `DESIGN.md` (v5), `DESIGN-SYSTEM.md`, `ICONS.md` and `DECISIONS.md` (v8). Those files left the tree on 24 December 2026 ([the plan](../plan.md), stage 1). Design v10 says the same rules in a few lines (`design/v10/BRIEF-v10.md` §2, the heads of `design/v10/COPY.md` and `design/v10/ICONS.md`, and "Sizes" in `design/v10/DESIGN-ANSWERS-v10.md`). This page says them in full, as the code, the linter and the tests hold them.

**What wins.** Design v10 and the ADRs win over this page ([ADR 0036](../adr/0036-design-v10-final.md)). A rule here that they change is changed here in the same PR.

**What is not here.** The look: colours, text styles, sizes, corners and durations are `design/v10/tokens.json` and the board, by name only (`CLAUDE.md`, "Tokens by name only"; [ADR 0001](../adr/0001-design-handoff-and-enforcement.md)). The words of each screen are `design/v10/COPY.md`. What a finished screen must meet is [the quality bar](quality-bar.md).

## For whom the work is

The work is for Allah. So the owner asked of whatever speaks for it, on 27 December 2026: "make it like it's for Allah not me not you". It holds for the main page of the repository, the public pages, a store's page and any word sent to people.

- **Nobody is praised, neither the app, nor its makers, nor a person.** A page says what a thing does and how, and not how good it is. No names, no counts put up to impress ("no counts"), no comparison with another app.
- **The voice is a business's and an engineer's:** what it is, whom it serves, how it is run, how it is built, where it stands. Plain words, true today.
- **The only ornament belongs to the Book.** The Mushaf's pages are shown whole, with nothing over them and nothing cut. What is ours is ink on the page: no blocks of colour, and no frame of a phone but around the two of a moving picture (below).
- **The app's own screens are shown as they are:** still, whole, photographed in the running app in its light and its dark look, with nothing drawn over them and no phone around them (`docs/face/app`). A page of the Mushaf on them is a whole page.
- **What a person does is shown moving, on two phones side by side:** the live, the search, listening and the moon (`docs/face`: `live`, `find`, `listen`, `moon`). The owner asked for no films on 27 December 2026 ("no films", "keep it simple calm as we are"). The next day they asked for the live's ("two phones beside each other guys with features movements to explain what we have in a nice way"), for the others ("I would love to show other features same way"), and for a small size ("So it show more. Now only the video taking whole space").
  - It is the app's own pages, moved by the app itself. The live's two are moved as a real live moves them (`TwoPhones.kt` in `feature/live`); in the others the whole app is opened and pressed as a person does it (`film/Films.kt` in `app/shared`). `tooling/face/film.sh` draws them all. Nothing is drawn by hand but the phones' edge, the touch of a finger, the names and the line under them.
  - One in a part of the page and never two, 440 wide and in the middle, with its names and its line large enough to be read at that size. One phone acts at a time.
  - It has no sound and is slow enough to be read. Between its end and its beginning each screen is blank for a moment: an ayah is never seen through another. Whoever asked their device for less movement is given one moment of it, still.
  - The people in it are made up, and their pictures are the app's own from nature. What they write is as short and as plain as what people write.
  - It shows what a published version does today, an early one's included, and is drawn again when those pages change.
- **Nobody is called an owner.** The role is «المشرف العام» ([ADR 0040](../adr/0040-roles-and-access.md), as amended).
- **An ayah stands in our documents where the page speaks of what the ayah speaks of,** and only there; few are better than many. The owner: "use verses in it's write place if needed. not neccery".
  - It is asked for by its place and drawn whole from the app's own data, in the printed page's letters (`tooling/face`). It is never typed, and its picture is described by its place alone.
  - It stands by itself, with its place under it. Nothing beside it explains it, says that it speaks of the app, or leans on it to praise the work.
  - Today: ص ٢٩ over the engine, الأعراف ٢٠٤ over the live and القمر ١٧ over ease, on the main page; التوبة ١٠٥ over [where the work stands](../../STATUS.md); الكهف ٢٣ إلى ٢٤ over [the plan](../plan.md); الحجر ٩ over [the testing strategy](../testing/README.md).
- **The name of Allah is written with care:** never cut at the end of a line, covered, struck through or made a decoration.
- **What is not asked for is not said.** That the Quran is the only source is a rule of the work (below) and is not a thing we say of ourselves: the owner does not want the project described by it.

## 1. The Quran is the only source, in three labelled levels

- **The Quran is the only source.** No hadith, no tafsir, and no person is cited as an authority.
- **A ruling or a reading is not the text.** The app does not give one as if it were. Two cases in the tree:
  - The metadata marks where the printed Mushaf has a prostration. Whether it is obligatory or recommended is a ruling, so it is not copied and not shown.
  - Counting the trees named in the text counts their names only. Deciding that another word means the tree would be interpretation ([station 6's counts](../content/station-6-counts.md)).
- **A verse is whole, and from the verse data.**
  - It is never typed, paraphrased or shortened: no ellipsis, no line limit on Quran text.
  - A quoted phrase is highlighted inside its complete verse. A quote that stands alone appears only with its full verse.
  - Every quote and highlight is placed by its word range, and a build-time test fails on one that does not sit in its verse.
- **A verse is shared and copied as plain text:** the full verse between the brackets a verse has in print, «﴿ … ﴾», then on its own line its reference in square ones, «[سورة البقرة ، الآية ٢٥٥]», and nothing else (the brackets: owner, 1 January 2027). Of several ayahs each ends with its number; one alone does not, since its place says it. No image, no app name, no link.
- **Or as a clip** ([ADR 0067](../adr/0067-round-6-study-wallpapers-and-clips.md), owner, 1 January 2027): the whole verse in its printed letters with its place, in a recitation's voice, and nothing of the design among its letters. It may end with the app's name, which the person can turn off ([the page](../specs/screens/clip.md)).
- **Three levels, each labelled, never two in one block of text:**
  1. **The text:** verses.
  2. **«من اللغة»:** what a word means in Arabic. A root or a lemma is of this level. It is set in the app's font, never in the Quran's.
  3. **«تأمّل»:** a reflection in the app's words. It says that it is a person's understanding and not the text.

## 2. Arabic, right to left

- **Start and end, never left and right.** Start is the right side. The linter refuses the left and right forms of a layout call (`StartEndOnly`).
- **Digits are Arabic-Indic** (٠١٢٣٤٥٦٧٨٩).
- **«،» separates the parts of one line of meta,** with a space on each side: «٧ آيات ، الصفحة ١». Never «·»: beside Arabic-Indic digits it reads as a zero.
- **A reference** reads «البقرة ١٧٢» or «سورة البقرة ١٧٢». A range has an en dash and no spaces: «١٤٣–١٤٤».
- **Every number, range, list and reference shown goes through `AppFormatter`** (`core:localization`), so these forms are written once. `AppFormatterTest` holds them.
- **Icons that point are drawn for Arabic:** back points right, and what opens the next place points left. They are mirrored in a left-to-right language. The icons of sound (play, pause), search and repeat are never mirrored. Previous and next keep their right-to-left order and are not mirrored. `AppIconTest` holds which icons mirror.
- **An icon is mirrored only by the icon component,** never by hand in a screen (`StartEndOnly` refuses `scaleX = -1f`).

## 3. Copy

- **Plain Arabic.** No exclamation marks and no emoji.
- **No guilt.** No streaks, no counting of missed days, and no words of urgency such as «لا تفوّت» or «سارع».
- **Nothing reminds a person who did not ask.** Each reminder is off until the person turns it on.
- **The words come from the design.** Each screen's words are in `design/v10/COPY.md`; where that file and the board differ, the board wins. A word the design does not give, such as what a screen reader says for a button with no text, is written in the same voice and noted in [design-requests.md](../design-requests.md).
- **Words live in the string resources,** never in code. The linter refuses text written in a screen (`NoTextLiterals`).
- **Words of the Quran are never in the strings or in code.** They come from the verse data (§1). The linter refuses Arabic with its marks in code (`NoQuranTextInCode`).

## 4. Accessibility

- **Contrast.** Every pair of colours the components put together passes WCAG AA, in both themes and on both sides of the Mushaf page: 4.5 to 1 for words, 3 to 1 for the outline of a control. `ContrastTest` holds the list, and a new pair joins it before it is used.
- **Nothing is told by colour alone.** What a colour marks is also said in words.
- **Tap targets are at least 48 by 48 dp,** and two targets never share their 48.
- **Text size.** The app's words follow the person's text size from 100% to 200%, and nothing is cut. The Mushaf page never follows it. A verse outside the page follows it to 150%. The rules for large text are "Sizes" in `design/v10/DESIGN-ANSWERS-v10.md`.
- **No main action is hidden behind a gesture.**
- **Every control with no words has a spoken name in Arabic,** for TalkBack and VoiceOver. An icon that only decorates has none.
- **A verse is read out as one block:** what names it, then its words in order, in their own letters from the verse data. The mark at a verse's end is read as the ayah's number, never as a symbol. That a verse is selected or highlighted is said.
- **What a screen reader needs of every page is checked where its picture is drawn** (`HeardRules` in `:core:testing`, since 1 January 2027): whatever can be pressed has a name, whatever is said to be chosen can be pressed, and a field keeps its name once it is written in. A new page is held to it without a test of its own.
- **A row that is only read is heard as one,** its title with the lines under it. The dimmed page beside a sheet is heard after the sheet, as «أغلق». The key to a drawing's colours is silent, as the drawing is.
- **A printed page is read ayah by ayah.** How, and how it is checked on all 604 pages, is "Screen readers" in [testing/quran.md](../testing/quran.md).
- **Widgets and notifications carry the same spoken names** as the screens they open.
- **Less motion is honoured** (§5).

## 5. Motion

- **Motion only explains where something went.** Its durations and curves are the motion tokens; the linter refuses a number of milliseconds in a screen (`MotionTokensOnly`).
- **When the person asked the phone for less motion, every duration is 0,** and what pulses or turns is still (`DESIGN-ANSWERS-v10.md`, §25). A sheet appears and goes; a highlight shows and hides. `MotionSettings` (`core:platform`) says whether it was asked. What hides by itself for the eye never hides from a screen reader: `ScreenReader` (`core:platform`) says whether one is on (the reader's top bar, [screens.md](../specs/screens.md)).

## 6. The names older lines use

Comments, ADRs and older documents cite the files that left. This is what each name means now.

| Cited as | It was | It is now |
|---|---|---|
| `DESIGN §0`, `§3`, `§4`, `§5` | Tokens by name, the text styles, the colours, shapes and sizes | `CLAUDE.md`, "Tokens by name only"; `design/v10/tokens.json`; the linter's `TokensOnly` and `NoAdHocTextStyle` |
| `DESIGN §1` | The principles | §1 here |
| `DESIGN §2` | Direction, digits, references, the screen's edges | §2 here. The system's edges belong to the components that own them (`InsetsOnlyInOwners`) |
| `DESIGN §6` | The components | `core:designsystem` and the v10 board |
| `DESIGN §7`, `ICONS.md` | The icons | `design/v10/ICONS.md`; which icons mirror is §2 here |
| `DESIGN §8`, `COPY.md` | Copy | §3 here; `design/v10/COPY.md` |
| `DESIGN §9` | Accessibility | §4 here |
| `DESIGN §11` | Motion | §5 here |
| `DESIGN-SYSTEM.md` | The v8 form of the same rules | This page and design v10 |
| `SCREENS.md`, `screens/` | The screens of v5 to v8 | The v10 board and `design/v10/BRIEF-v10.md` §11; what we decided is [specs/screens.md](../specs/screens.md) |
| `SEARCH-ENGINE.md` | The v8 search specification | [specs/search-rules.md](../specs/search-rules.md), which decides (its §5 is the old §3.2), and [testing/search.md](../testing/search.md) |
| `DECISIONS #n` | The designer's log of decisions, v5 to v8 | The ones still cited outside the older ADRs: #5 is `CLAUDE.md`, "Do not"; #6 is "How the month is counted" in [specs/screens.md](../specs/screens.md), with ADR 0046 and 0047; #13 is ADR 0004; #22 is §2 here; #26 and #33 are §1 here. The others belong to parts that design v10 ended, or are carried by the ADR that cites them |
| `design/data` | The content of the doors, the slider, the hizbs and الضياء | Still there, and still shipped: [`design/README.md`](../../design/README.md) |
| `design/illustrations` | The v5 drawings of الضياء, which were to be redrawn | Left with the rest. الضياء's data still names each drawing; they are drawn again when ضِياء returns |

The files themselves are in the repository's history. Every version up to the tag `v0.8.0` holds them: `git show v0.8.0:design/DESIGN-SYSTEM.md`, and `git show v0.8.0:design/archive/v5/DESIGN.md` for the v5 file whose section numbers most comments use.
