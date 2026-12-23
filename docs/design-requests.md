# Requests to the designer

What engineering still needs from the design. **The open list is the first section: design v10.** Everything after it is the record of requests on designs v4 to v9, kept as history; a later design or [ADR 0036](adr/0036-design-v10-final.md) has answered or ended them.

## v10: answered twice, and what is still open (23 December 2026)

Rounds 1 and 2 were answered in [`design/v10/DESIGN-ANSWERS-v10.md`](../design/v10/DESIGN-ANSWERS-v10.md), and the board was redrawn to match (ADR [0038](adr/0038-design-v10-answers.md), [0041](adr/0041-round-2-and-the-apps-own-update.md)). Every "meanwhile" of those rounds has ended: build what that file says.

### Round 3, open (23 December 2026)

Points 1 to 3 come from two decisions the owner made after round 2 (ADR [0039](adr/0039-usage-data-v10.md), [0041](adr/0041-round-2-and-the-apps-own-update.md)). The same text was sent to the designer as a file. Until a point is answered, the app does what is written under "Meanwhile".

#### 1. Usage data is now on by default

**What the owner decided (23 December):** anonymous counts of what is used are collected from the first day. The switch «ساعدنا بتحسين البيت» stays, and now **turns it off**. Turning it off stops everything at once and deletes what that phone sent before.

Round 2's answer drew the opposite: a switch that is off, and a line (H1f) that says nothing is sent until it is turned on. So three things need new words.

**Please redraw:**

- **The line on the main page (H1f).** It now tells people that counting is on. Shown once, in the first week, not at first launch.
  - It says what is counted, in the switch's own words, and that it can be stopped.
  - Two actions: one opens the switch, the other closes the line («حسنًا» is a draft).
  - Closed, it never returns.
- **The switch in «ما نحفظه عنك» (A9).** Drawn on. Its words say it is on and what turning it off does.
  - A draft, for you to correct: «نعدّ ما يُستخدم في البيت بأعداد مجهولة ، لنحسّنه. أوقِف ذلك من هنا متى شئت ، ونحذف ما وصلنا من هاتفك.»
- **The words «لا موقع».** The app sends no place. But the tool that counts (Firebase) records the **country, and the region within it,** on its own, from the connection, and has no setting to stop that; the city is turned off. Please write words that are exactly true, for example «لا اسم ولا مدينة ولا ما تقرأ», with the country named on «ما نحفظه عنك».

**Also say, on «ما نحفظه عنك»:** people who hold a role (owner, moderator, reciter) are never counted.

*Meanwhile:* the line and the switch as drawn in round 2, with the draft words above.

---

#### 2. The update: the rest of its cycle

**What the owner decided (23 December):** the app handed out as a file must carry its whole update cycle from its first version. Round 2 drew the line on the main page, the download, the sheet before Android's question, the required update and the failure (U1 to U5). Two parts are not drawn.

**Please design:**

- **The notification** that a new version is ready, for a person who has not opened the app: its title, its line, and its one action.
  - A draft: «تحديث متوفر للبيت», then the version, with «حدّث».
  - Its channel's name in the phone's settings.
- **A row in الإعدادات for the update.** It shows the version in use and has a button to check now. Its states:
  - on the newest version;
  - checking;
  - a version is ready, with «حدّث»;
  - downloading, with the progress;
  - ready to install, with «ثبّت»;
  - it failed, with «أعد المحاولة».
  - Where it sits among the page's rows.

- **The required update when it stops (U4 with U5's reason).** The board draws U4 with its button and says the button becomes the progress; it does not draw the page when the download fails.
- **After the install.** Android closes the app and does not open it again. Should the notification say «تمّ التحديث ، افتح البيت», or is nothing better?

**No design is needed for** marking a version as required: that is done when it is published.

*Meanwhile:* the row sits at the end of الإعدادات in the pattern of its other rows, and the notification uses U1's words. On U4 a stop puts the reason in place of the page's line, with «أعد المحاولة». After the install, nothing is said.

---

#### 3. The real page fonts on the board

The board draws every verse with a stand-in font. Engineering sends, with this file, a small kit: the real page fonts for the pages the board's example verses are on, each verse's letters for that font, and one page that shows how to use them. With it the board can show Q6, Q8, Q9, L3a and L4a in the printed shape.

- The fonts are the King Fahd Complex's. They are for your screens only and are not to be published.

---

#### 4. Found while building the theme (decided, for you to confirm)

The theme now reads `design/v10/tokens.json`, and the shared components follow the board's styles. Where the files disagree or stop, engineering decided as below and built it. Nothing here waits: say so if a point should be otherwise.

**Where the token file and the board disagree, the board was followed** (the README says the board wins).

| What | Token file | Board, as built |
|---|---|---|
| Inside a card | `cardPadding` 16 | 12 (`.card`) |
| Between cards | `cardGap` 12 | 8 (`.card`), 12 between the main page's rows (`.hrow`) |
| Inside a sheet | `sheetPadding` 20 | 16 (`.sheet`) |
| The selection band on the dark Mushaf page | `surface2`, by the answers file | `#2C2C30` (`.D .page .sel`) |

- Please make the two files say the same.

**Values the board uses that the token file does not name.** They live inside the design system as the components' own measures; no screen types one.

- **Words at 14:** buttons, fields and the index tabs (`.btn`, `.field`, `.qtabs`), between `label` (13) and `body` (15). Chips and segments are 13 without the weight of `label`.
- **Outlines:** 1 for every line, 1.5 for what is on now or chosen. There is no token for a line's width.
- **Corners:** 2, 6, 8, 12, 14, 16 and 18, beside the five that have names.
- **The moon:** `#F1E9D2` lit and `#2B2A27` dark, in both themes.
- **The neutral band behind a selected ayah on the light page:** `#E8E4D8`.
- A name for each in the token file would let the generator carry them. Until then they stay as component measures.

**States the board does not draw.** Kept from the earlier design system, in the new colours.

- **Pressed:** a wash of `surface2` over the component, faded in over `fast`.
- **Focused** (a keyboard or a switch control): a ring of `accentInk`, 2 wide.
- **A disabled button:** a `surface` fill, a `lineSoft` outline and `textMuted` words, and it says «معطّل» to a screen reader.

**Shadows.** Each level is drawn from its values in the token file (how far it falls, how soft, its colour), and in the dark theme each also gets the `lineSoft` outline, as the answers file says. The segmented control's thumb has both its ring and the first shadow.

**The surah band inside the Mushaf page** keeps its drawn frame (the cartouche and the two medallions). It is part of the page, so it takes the page's colours: the frame in the page's ink over the neutral band. The board's two thin lines (`.band`) are used where a surah's name is shown outside the page.

**Not yet in the new shape.** The pieces that only قُرآن uses (the index rows, the search's lines and steps, the ayah sheet) carry the new colours and type now. They are redrawn to the board with their screens (plan, stage 2).

---

#### 5. The main page, as built (decided, for you to confirm)

- **The head's line without a city.** A night starts at sunset, so the night of the month cannot be counted before a city is chosen. Until then the line is the phase's name («تربيع أخير»). Round 1's answer 20 says the night needs no place; our astronomy says it does. Please say if another line is wanted.
- **ذِكر before its stage.** The board draws it open. Until ذِكر is built it is drawn like ضِياء and فُرقان, with the lock, and a tap says «قريبًا».
- **«قريبًا»** is shown as a line of confirmation at the foot of the page, for four seconds.
- **The dock for the recitation** has the next ayah at its end, as drawn in Q4b. Its second line is «علي جابر ، تلاوة».

#### 6. The player while it loads (the owner asked on 23 December)

Playing over the internet takes a moment, and nothing on the player says so. The owner wants it shown in قُرآن's player bar, in the dock and in the radio, from the tap until the first sound. It is not drawn.

**Please design:** the play button while the sound is being fetched, in the player bar (Q4), the dock (Q4b) and the radio (R1), and what it says to a screen reader.

*Meanwhile:* a ring turning around the play button, built with listening in stage 2.

#### 7. The launcher icon under a round mask

The Android icon is built from `brand/android/res` as delivered. Under a round mask (the Pixel launcher) the two ends of the threshold line reach the edge of the circle. Android keeps only the middle 66 of the 108 grid safe from every mask; the mark is about 58 wide and sits low, so its lowest corners fall outside that circle.

**Please redraw** `ic_launcher_foreground.xml` (and the monochrome layer) so the whole mark, the line's round ends included, sits inside a circle of 66 at the centre of the 108 grid.

*Meanwhile:* the files as delivered. A test keeps the app's copies the same as the design's files, so the fix arrives by replacing them there.

---

#### Still open from before

The moon page's redesign; the desktop console.

#### Still owed to the designer by engineering

The screenshots of round 1's point 2, from the app itself, as each screen is built.

---

# History: designs v4 to v9

## 1. «أوقات التسبيح» (waiting since v4)

The designer has not received the spec yet. It is [specs/screens.md → Home](specs/screens.md#1-home), section «أوقات التسبيح»: the windows, their verses, how each is computed, and the «من اللغة» honesty rule. Please design the day arc under the moon, each window with its full verse and the «من اللغة» label, and the sky tokens for night, dawn, day and dusk in both themes, with text contrast held on each.

## 2. Small fixes in DESIGN.md

- Five strings still use «·» next to numbers, against rule #22 and §8: «{range} · الصفحات a–b» (Hizb header), «الآية n · سورة» (AyahSheet title), «رد · مع آية» (answer overline), `[المقدّم] · {platform} · {how}` (LiveCard), «n آية · ص n» (surah rows). Replace with «،».

## Engineering notes on v5 (no action needed)

- Roots and lemmas: the source is QUL morphology (ADR 0012), credited and part of the permission request; the mockups' «بيانات مثال» counts will be computed from it.
- Motion tokens (`tokens.json → motion`) are generated into code with the rest of the tokens; detekt's `MotionTokensOnly` enforces them.

## 3. The Mushaf download and editions (ADR 0013, 2026-11-27)

- **First-launch download** of the exact Mushaf (≈94 MB), right after onboarding: what it is, size, progress, pause, the mobile-data question (shown once with the size), not-enough-space, and failure with retry. The rest of the app stays usable meanwhile.
- **Fallback note** on a Mushaf page drawn with Digital Khatt while its exact font downloads: «يُحمَّل المصحف المطابق للطبعة» (quiet, never blocking).
- **Settings → «شكل المصحف»:** editions (مصحف المدينة ١٤٢١ default; مصحف التجويد الملوّن ١٤٤١ optional download), each with size, status, download, delete. The tajweed edition has light, dark and sepia palettes.
- **Card font change:** Quran text on cards, the slider, the study panel and posts uses **Digital Khatt V2** (bundled, open licence) instead of KFGQPC HAFS Uthmanic Script, so cards never wait for a download.

## 4. Four quotes in الضياء have no verse reference (2026-11-27)

`design/data/diyaa-food.json`, station 9, block `compare`: the two items carry `quotes` without a `ref`, so the app cannot place them or show them with their full verse (DESIGN §1). One of them («من طيبات ما رزقناكم») occurs in four verses (2:57, 2:172, 7:160, 20:81). Please add the verse key to each quote, for example `{"key": "2:61", "quote": "…", "words": [a, b]}`.

Until then the build lists these four as known gaps (`ContentPlacementTest`), and the screen must not show them.

## 5. Search results «حسب الرسم» (owner, 2026-11-27)

Advanced search can group results by how the Mushaf writes the word (docs/specs/screens.md §13): for example «إِبْرَٰهِيمَ» 54 and «إِبْرَٰهِۦمَ» 15. Please design the switch between «حسب السورة» and «حسب الرسم» on SearchAdvanced and the shape group header (the Mushaf spelling in the Quran font, with its count). The engine is ready.

## 6. Align the v7 files with the owner's decisions (ADR 0018, 2026-11-28)

v7 is adopted as the UI. Where its files say otherwise on these points, the owner's decisions win; please update `DESIGN-SYSTEM.md`, `SCREENS.md`, `DECISIONS.md` and the affected screens:

1. **Fonts (ADR 0013/0016 stand):** verses outside the Mushaf use **Digital Khatt** (bundled), not KFGQPC HAFS. Mushaf page fonts are **downloaded once**, not bundled; while a page's font downloads, the page is drawn in Digital Khatt with the quiet note «يُحمَّل المصحف المطابق للطبعة» (not skeleton lines). Replaces v7 #14, #35 and DESIGN-SYSTEM's font section. A small screen for the download (size, Wi-Fi / mobile data, progress) is still needed (request §3).
2. **Word tap is off for now.** C3 is not built. Tapping anywhere on an ayah selects it and opens the AyahSheet as in C2. Word study and ayah study come back later, with their entry points designed together.
3. **«تلاوة» keeps the decided behaviour:** its own memory, «read from where you left», moving only when the reader reads (no daily schedule, no "behind"). The unit is the **hizb** (no ربع / نصف / جزء choice). Reminders are the two **sun-based** ones, morning «قبل طلوع الشمس» and evening «قبل الغروب», off by default, not a clock time. Please adjust A1 (the «٥:٣٠ ص» time), C4 and D2.
4. **Player:** v7's mini bar, plus **play scope** («استمع حتى»: end of the surah, hizb, quarter, or a chosen ayah) and the **sleep timer** as small options (a long press on the bar or a row in Settings, your choice).
5. **Search options:** six types: كلمة (forgiving, default), كلمة كاملة، عبارة، جذر، **لفظ**، مطابق.
6. **Spelling forms example:** «عباد = 12 (11 + 1)» does not reproduce. The standalone word gives 10 + 1 (الزخرف ١٩ with the small alif); with prefixes 20 + 1; v7 lists الفرقان ٦٣ («وَعِبَادُ», prefixed) among the 11. The app computes the real counts; only the sample needs fixing.
7. **Word ranges** in `data/*.json` count words in the **Tanzil simple text** (pause marks and the basmala prefix removed), as the build checks them, not in KFGQPC word order (DESIGN-SYSTEM §highlight). The app maps them onto the Mushaf's words.
8. **Name:** «مجتمع القرآن» is now the app's name (ADR 0019).

## 7. Notes on v8 (2026-12-02, ADR 0022)

1. **§6 still applies.** v8 has not taken in the alignment list: Digital Khatt for verses outside the Mushaf and as the page fallback (not KFGQPC HAFS, not skeletons); «تلاوة» with the hizb and the two sun-based reminders (D2 and A1 still show a clock time and amounts); play scope and the sleep timer on the player; word ranges in Tanzil order. Please update `DESIGN-SYSTEM.md` (fonts, highlight) and D2, A1, E3.
2. **SEARCH-ENGINE §6 test numbers:**
   - «عباد» is **14 places in 14 ayahs** on the matching text. 39:16 and 43:68 «يا عباد» are two words in the simple text; the 12 counts Mushaf words, where يَٰعِبَادِ is one.
   - «الصبر والصلاة» is 2 at step 1 and **2 at step 2** (the §3.3 affixes do not turn صبروا or واصبر into صبر), 2 at «كل الصيغ» (the noun صَبْر and the verb صَبَرَ are different word forms), and 7 by root. «adds 13:22, 31:17» happens only at the root step.
   - C6's «١٢ موضعًا في ١٢ آية» should read 14.
3. **#75 is answered:** roots and word forms come from QUL (ADR 0012); the Quranic Arabic Corpus is not used. «كل الصيغ» and «الجذر» need no flag.
4. **#52 is answered:** zero-result words with consent, unlinked (ADR 0020, tracking plan).
5. **Replies are full threads** (owner, ADR 0022), not one level: B6 needs nested replies that stop indenting at a set depth, then «ردّاً على [اسم]».
6. **Trust:** «مشارك فاعل» grants trust automatically (owner); H9's switch and H7's trust row show that. Moderators need **one-tap actions on any post, reply, comment or message**: on the item and on the author's profile, without leaving the place. Please design that menu.
7. **Live comments** are instant and moderated during the live (owner): signed-in only, slow mode, delete, mute 10 min, hide on reports.
8. **Collections** stay on the device without sign-in (ADR 0012), although they now sit under «حسابي». D1 must show مجموعاتي to signed-out people too.
9. **Starting roles** are عضو، مراجع، مشرف، مدير، المالك (ADR 0006); H10's «مشرف أول» is an example of a new role.

## 8. Search rules decided for SEARCH-ENGINE.md (2026-12-02, `docs/specs/search-rules.md`)

The spec's examples were produced by different rules (no single rule gives «عباد» 12, «الصابرين» 14 and «الصبر والصلاة» 2 together), so the rules are now written down exactly and tested on the whole Quran. Please align SEARCH-ENGINE.md, C5 and C6:

1. **Step 1, «كما كتبتها» (owner):** the typed word, with only attached و ف ب ك ل س in front (not the same letter twice; ل + ال written لل). No endings. So «الصابرين» = **15 ayahs** (adds للصابرين 16:126) and «عباد» = **15 ayahs** (adds وعباد 25:63; «للعباد» is ل + ال, not found as typed).
2. **The small alif is optional, not ا.** The simple text writes it in 3,330 places that people type without an alif («على» 428, «ذلك» 280, «هذا» 190, «الرحمن» 157). Turning it into ا (SEARCH-ENGINE §2.2) would make them unfindable as typed. Both «هذا» and «هاذا» find the word.
3. **Step 2 affixes:** the accusative alif (صبرا) is accepted as an ending, as the spec's own example needs. صبروا and فاصبر are not affix forms of صبر, so «الصبر والصلاة» is 2 at step 2; the spec's 4 (adding 13:22 and 31:17) comes at «كل الصيغ», where the counts are 2 / 2 / 4 / 7. «انهار جنه» at «كل الصيغ» is 42, as the design says.
4. **Drawings:** every drawing of a word finds it: the simple text, the Mushaf's own drawing (1,378 words such as الصلوة، الحيوة، اليل، إسرءيل), the small alif, and the open taa (16 nouns, 52 places; the verb «لعنت» 7:38 excluded). A one-letter search («ق») finds only the opening, not «فوق».

## 9. Component details the tokens do not give (Phase 5, 2026-12-02)

Found while building the components of DESIGN-SYSTEM §6. **Decided (owner, 2026-12-02):** the values below are final; the design is what we have, and the team picks the best value where it is silent. Each item says what the code does. The designer may still change any of them; that is a normal design change.

1. **Spoken labels.** Icon buttons, the clear button, the switch states, back: TalkBack and VoiceOver need words («رجوع», «امسح», «مفعّل» / «متوقف», «المزيد»…). COPY.md has none. The components take them from each screen, which writes them in the voice of COPY.md.
2. **The press overlay.** §6 says pressed is a `surfaceSunk` overlay but not how strong. The code uses 60% `surfaceSunk` over the component.
3. **The search field's active border** is 1.5 in §6, but the tokens have only `border.hairline` (1) and `border.focus` (2). The code uses `border.focus` (2).
4. **AyahSheet tiles are 56 high**, but no token says 56 for a tile; the code uses `size.settingsRowMin` (56). With large text the five tiles wrap to a second row rather than break a word (checked at 200 %).
5. **The sheet's grab handle** is `grab` (36) wide; its height is not given. The code uses `space.4`.
6. **RuleBox's start line is 3 dp**; the only 3 dp token is `size.progress`, which the code uses.
7. **MiniPlayer, repeat-surah colour.** The design draws it as `repeat` in `accent` on `inverse`. That contrast is 1.9:1 (light) and 1.7:1 (dark), below the 3:1 an icon needs. The code uses `accentSoft` (8.1 and 7.0).
8. **MiniPlayer with large text.** When the whole title doesn't fit beside the controls (for example 130 % on 320 dp), the code puts the title on its own line above the controls instead of cutting it to «البق…».
9. **The 6 dp measure.** The design gives 6 dp for the week bars and their gap, but no token holds it. The code uses 6 dp there, and also for the progress ring's stroke and the pager dots. With large text the ring grows so «٣/١٠» stays inside it.
10. **A section tile that isn't ready** has a dashed `lineStrong` border (dashes and gaps of `space.4`), quiet colours and no tap. It also shows «قريبًا» as its line, as §6 says; A1 shows the name only, but the word tells everyone, not only those who notice the dashes.
11. **ContinueCard** is in §6, but C1 says the القرآن tab has «no continue card», so it is not built. The تلاوة card's «أكمل من الصفحة n» carries reading on.
12. **Composer corners.** §6 says pill. The code uses `xl` (24), half the 48 dp field height: identical to a pill on one line, and a rounded box instead of an oval when the text grows or the text size is large. The placeholder keeps to one line and ends with «…».
13. **GradeBadge.** The dots after the level use `accentSoft`. The name comes first, then the dots, as in B2, B5 and B6.
14. **Sub-question numbers.** The `accentTint` circles are at least 24 and grow with the text, so the number stays inside at 200 %.
15. **The live dot on the `accent` card.** It uses the other theme's `live`: dark `live` on the light theme's navy card (as §6 says), and light `live` on the dark theme's pale card.
16. **SignInPrompt's icon circle** is 56 (`space.40 + space.16`); §6 gives no size (OnboardingStep's is 64).
17. **Checkbox (B8 picker).** The design draws none. The code uses an `iconM` square with `space.4` corners: a 2 dp `lineStrong` border when off, and `accent` with a white check when on (the Switch's colours), inside a 48 dp target.
18. **The search field's options icon** is set apart by a short `line` hairline, as C1 and C4 draw it.
19. **The index row's number** sits in a `surfaceSunk` circle at least `avatar` (32) wide that grows with the text (C1).
20. **DayPicker on a narrow phone.** Seven 48 dp targets need 336 dp; a 320 dp phone has 288. The days wrap to a second line there rather than shrink below 48. On a normal phone they stay in one row.
21. **A multi-line FormField** is at least 72 high, as §6 says; no token holds 72, so the code adds `button` (44) and `chip` (32) less `space.4`.
22. **A disabled button** («السابقة» on the first station, A6) is `surface` with a `lineStrong` border and `textFaint` text, and says «معطّل» to screen readers. §6 asks to avoid disabled states; this is the one the design draws.
23. **The danger button** («ارفض», H2) is the secondary button with `danger` text.
24. **The meta separator** is « ، » with a space on both sides, as the v8 text writes it throughout («مكية ، ٧ آيات»). The formatter now uses it everywhere.
25. **The week strip's «finished» colour** marks a day on which a hizb was completed (the reader records it); any time with the Quran marks a day «started». There are no minute targets. Before any time is counted, COPY.md's empty-state line shows under the strip.
26. **The تلاوة card without a reminder** shows no time: the two sun-based reminders are off by default (ADR 0018), and the time appears once one is on.
27. **The SmartLine at steps 3 and 4** says what it did without the examples in brackets («…بكل صيغها.»): the engine does not yet report which forms or roots matched. The chips carry the counts.
28. **Play on index rows and results** joins with the audio player (Phase 8). Until then the rows end with the chevron, so there is no button that does nothing.
29. **The link to the next step** reads «وسّع البحث» from step 1 to step 2 (the same words with their attached letters), «ابحث بكل الصيغ» to step 3 and «ابحث بالجذر» to step 4.
30. **Owner, 2026-12-03:**
    - **الذكر** starts at the search field: no title or day line. تذكرة is hidden for now and comes back later; its picking (`PickTadhkira`) stays built and tested.
    - **Search results** carry no ref at the top. Under the verse is one line: «السورة ١٢ ، يوسف ، الصفحة ٢٣٧ ، الجزء ١٢».
    - **The ayah's end** is the Mushaf's own mark from the text («۝١٨»), drawn in the Quran font as on the printed page, not «﴿١٨﴾» in the interface font.
    - **Opening search** focuses the field with the keyboard up.
31. **Word spacing in verses outside the Mushaf.** The Quran font's own space is drawn for a justified page and is very narrow in running text, so the words seemed to touch. Verse cards separate words with an en space.
32. **The reader (C2), first version.**
    - Pages are drawn in the bundled Digital Khatt, which follows the Madinah layout line by line (ADR 0013's fallback), until the exact page fonts are downloaded in a later step. The "exact page on its way" note is not shown yet: nothing is downloading.
    - Each page's type is the largest at which every line fits; full lines are justified, centred lines centred.
    - The surah band sits in its line of the page as one framed line, and wraps its details under the name with large text.
    - A jump (search, an index row) lands on the verse, highlighted in `accent`. Only pages the reader turns to move the Mushaf reading's place (docs/specs/screens.md §4).
33. **The ayah sheet (C3), first version.**
    - Tapping any word selects its whole ayah on `selection`, across lines.
    - The sheet shows احفظ / شارك / انسخ. «استمع» (the filled one) and «من هنا» join with the audio player, so no button does nothing meanwhile.
    - احفظ keeps the ayah in the default collection, «المحفوظات», and the tile turns into «محفوظة». Tapping it again takes the ayah out. The add-to sheet with checkmarks comes with the collections screens.
    - شارك and انسخ carry the ayah's words from the text, then «سورة البقرة ، الآية ٣».
    - The confirmation shows at the top while the sheet is open, so it is not hidden behind the sheet.
34. **The exact page fonts in the reader (ADR 0013, 0016), and §3's copy.**
    - The download starts on the first launch, on Wi-Fi, by itself; with onboarding it moves to its end.
    - On mobile data the reader is asked once, as a sheet: «نزّل خط المصحف الدقيق», the size, «نزّل الآن» or «على Wi-Fi فقط». The answer is remembered.
    - While the open page waits for its font, it is drawn in Digital Khatt, and a quiet caption under the page bar reads «يُنزَّل خط المصحف الدقيق ، ١٢٠ من ٦٠٤». It disappears once the page has its font.
    - The basmala and the surah bands stay in the bundled fonts: a page font holds only its own words' glyphs.
35. **The surah band in the reader, like the printed Mushaf's frame.** One line tall. It has a tinted band in a double `accent` frame, with a pointed cartouche on the page's paper in the middle. In the cartouche, «سورة» and the name are written in calligraphy: Quran Foundation's surah-name font, downloaded with the page fonts. Until that font arrives, «سورة المائدة» shows in the Quran font. A ringed medallion sits at each end, «ترتيبها ٥» at the start and «آياتها ١٢٠» at the end, with a small diamond between each medallion and the cartouche. Screen readers hear «سورة المائدة ، مدنية ، ١٢٠ آية ، ترتيبها في المصحف ٥». It is our own drawing in the tokens, not a copy of anyone's artwork. For the designer to refine.
36. **Exact page fonts on Android are drawn without hinting.** Android's FreeType ran the QPC fonts' hinting programs and mangled some glyphs (page 2's «هُدٗى» and «أُنزِلَ مِنۢ»). Android's TTFs now drop `fpgm`, `prep` and `cvt `. The outlines are then the printed ones, as on iOS.
37. **The reader's page, sizes pass (owner, 2026-12-03).**
    - Every surah's basmala is drawn with 1:1's glyphs in page 1's exact font, which is the printed basmala's calligraphy with the long «بِسۡـــمِ». It spans half the line. Until page 1's font is on the device, it shows in Digital Khatt.
    - Each line sits in an equal share of the page's height, as printed.
    - The page's side margin is `Space.s8`, so the text is larger.
    - The surah name stays inside its cartouche.
    - Words are never clipped, so marks and the basmala's sweep draw in full.
38. **«إعدادات القراءة» (ADR 0023).** Opened from a gear in the reader's top bar, between search and the index. It is a sheet with three segmented controls:
    - «خط المصحف»: «المطبوع» / «الأرق» / «التجويد». A line under it says what the style is and its size, for example «خط مصحف المدينة كما طُبع ، نحو ١٠٤ م.ب تُنزَّل مرة واحدة».
    - «الهوامش»: «ضيقة» / «عادية».
    - «لون الصفحة»: «كالتطبيق» / «فاتح» / «داكن».
    Every choice applies at once. While a new style downloads, each page switches as it arrives. Back closes any open sheet before the screen; this applies to every `ModalSheet`.
39. **Selecting ayahs in the reader, like Quran.com (owner, 2026-12-03).**
    - A tap selects the whole ayah and lights it as one band per line, from its first word to its last, gaps included (on `selection`).
    - The ayah's sheet opens without a scrim, so the page stays live. Tapping another ayah moves the selection and the sheet, and tapping between words clears it.
    - A long press marks an ayah. The sheet shows it with «اضغط مطولًا على آية أخرى لتحديد ما بينهما». A long press on another ayah, on any page, selects every ayah between the two in Mushaf order.
    - The range's sheet is titled «المائدة ١–٢», or «البقرة ٢٨٦ – آل عمران ٣» across surahs. It has شارك and انسخ, which carry every ayah's words from the text and then «سورة المائدة ، الآيات ١–٢». The confirmation reads «نُسخت الآيات».
    - A sheet takes every touch on it, so nothing falls through to the page.
40. **Listening in the reader (design v8 MushafPlay; ADR 0007, 0024).**
    - The ayah sheet has five actions: «استمع» (filled), «من هنا», احفظ, شارك, انسخ.
    - While a recitation is under way, the mini player sits above the page bar. Its title is «المائدة ، الآية ٢»; it has repeat (off / the ayah / the surah), previous, play/pause, next, and speed (١× → ١٫٢٥× → ١٫٥× → ٠٫٧٥×). Its long-press option stops the recitation until play scope and the sleep timer are designed.
    - The ayah being recited is lit in `accent`, and the reader turns to its page.
    - Until the recitation proxy is deployed, «استمع» says «الاستماع غير متاح بعد».
41. **Selecting ayahs and the ayah bar (owner, 2026-12-04; replaces items 33 and 39).**
    - A tap selects the whole ayah and lights it. A floating bar appears beside it: play (filled), احفظ, شارك, انسخ and «المزيد».
    - The bar sits above the selection, or below it near the page's top. It never covers the selected ayah.
    - Tapping the selected ayah again unselects it and the bar goes. A tap between words, or Back, does the same.
    - A long press on another ayah extends the selection from the tapped ayah to it, either direction, on any page.
    - **Play:**
      - with one ayah selected, the recitation plays from it onwards;
      - with several, it plays exactly those and stops after the last.
      - «من هنا» is gone.
    - **«المزيد»** opens the details. For one ayah: its doors and «اسأل عنها في المجتمع». For several: their title.
    - **Save** saves every selected ayah, or removes them all when they're all saved.
42. **Tajweed on dark pages (owner, 2026-12-04).** Tajweed in colour on a dark page uses the font's own dark palette (QPC V4's palette 1: white text, lighter rule colours), not the default palette's black text. Decided, no new token: the colours are the font's.
43. **«تنزيل الخط» in «إعدادات القراءة» (owner, 2026-12-06).** Closing the mobile-data question left no way to download later.
    - **Status line** under the style:
      - «الصفحات كلها على جهازك»;
      - «يُنزَّل الآن ، ٢٠ من ٦٠٤ صفحة»;
      - «٢٠ من ٦٠٤ صفحة ، يُكمل حين تتصل بشبكة Wi-Fi»;
      - «… ، يُكمل حين يعود الاتصال».
    - **Network choice** «Wi-Fi فقط / أي شبكة», changeable at any time. It is hidden once everything is downloaded.
    - **Closing the question without answering** remembers nothing, and it is asked again next time.
    - **The question's body** adds «ويمكنك تغيير ذلك من إعدادات القراءة».
44. **Design v9, release 1 (`design/v9/`, ADR 0032). Decided (owner and Claude, 2026-12-06):**
    - **Accent:** the yellow «أصفر البيت» (#90, owner).
    - **Verses outside the Mushaf:** Digital Khatt, not KFGQPC HAFS (owner, ADR 0013).
    - **تلاوة اليوم: two hizbs a day, no «كم تقرأ» (owner).**
      - The hizb in progress shows with its ring; when it is finished, the second appears.
      - When both are done, the screen shows «أتممت تلاوة اليوم».
      - Designer: please update T1, the widget and the main page's card.
    - **Matched words in verse cards** use the `searchHighlight` background, never yellow text: v9's rule forbids yellow text on white.
    - **Built screens follow what is built** (#86): Q3, Q5, P2, P3 and the Mushaf style names.
    - **«الموضوعات»** in Q4 and Q8 is hidden until the study room (R4).
    - **Previews in the repository:** three per screen. The board's preview fonts are not committed (their licences are not stated).
45. **The printed page in one size (owner, 2026-12-22: "text size are not" the printed Mushaf's). Decided:**
    - The page's own font has one letter size on every page, set by the printed line's width.
    - No space is added between words: the font carries the printed one. What is left over (about 3 %) is shared between the words, so full lines reach both edges.
    - Pages 1 and 2 keep that size too, so their short lines no longer fill the width.
    - Lines still share the screen's height equally.
46. **One printing, 1405H (owner, 2026-12-22, ADR 0033). Decided:**
    - The «خط المصحف» choice («المطبوع»، «الأرق»، «التجويد») leaves «إعدادات القراءة».
    - «تنزيل الخط» gives the size, «نحو ٥١ م.ب تُنزَّل مرة واحدة», until everything is on the device.
    - The surah's name in the band is sized from the band's height, the same for all 114 names.
    - Pages 1 and 2 have their own frame and letter size: see #47.
    - **Designer:** please take the Mushaf style out of Q5 (reading settings) and H2 (first launch), which then has one step.
47. **The illuminated frame of pages 1 and 2 (owner, 2026-12-22: "Yes I like it"). Decided:**
    - **What it is:** a wide band of lotuses and drops, a narrow band of buds, a blue panel with gold scrolls, the surah's name in a title, and the text in a scalloped oval. No other page has a frame: it would make the text about a quarter smaller.
    - **Whose it is:** our own drawing, made in code (`FrameArt.kt`). The King Fahd Complex's artwork, and other apps', are not copied.
    - **Its colours** (teal, blue, coral, gold; light and dark) are the frame's own (`FrameColors`), not tokens. **Designer:** please add them to the tokens, or adjust them.
    - **Text size:** about 80 % of the other pages', as the print also sets these two pages smaller.
    - **The medallions** «ترتيبها» and «آياتها» are not in the title; a screen reader still reads them with the name.
    - **Screens:** the frame gets taller or shorter with the screen. On a phone on its side it fills the width and is scrolled (#49).
48. **The ayah bar and page turns (owner, 2026-12-22). Decided:** the bar shows only on a page that holds part of the selection. It leaves when the page is turned, comes back with the page, and shows on another page once the selection is extended to it.
49. **The reader on a phone on its side (owner, 2026-12-22: "so it like this, scrollable"). Decided:**
    - The page fills the width, with a 32 dp margin on each side, and is scrolled down. Each line is 1.6 times its letters' height, about as in print. A swipe sideways still turns the page, and the next one starts at its top.
    - The top bar slides away while reading down. It comes back on scrolling up or turning the page. «الصفحة n من ٦٠٤» follows the page's last line.
    - A jump to a verse, and each ayah of a recitation, scrolls to its first line when that line is out of sight.
    - The same rule covers any screen wider than it is tall, tablets too.
50. **«التنزيلات» (design v9 P3; owner, 2026-12-22; ADR 0034). Decided:**
    - **The page** also has the Mushaf's pages («صفحات المصحف») and the choice of networks, above the recitation.
    - **«نزّل كل القرآن»** is above the surahs, not below all 114 of them. While surahs are on their way it reads «أوقف التنزيل».
    - **A row says** «١٢٠ م.ب», «يُنزَّل ، ٦٠٪», «في الانتظار», «ينتظر Wi-Fi», «ينتظر الاتصال», «ينتظر مساحة كافية», «على جهازك» or «تعذّر التنزيل».
    - **Deleting asks first.** On mobile data, a download says its size and offers «نزّل الآن» or «انتظر Wi-Fi».
    - **The card in القرآن** («استمع دون اتصال») is an invitation (owner, 2026-12-22): it is there only while nothing is downloaded or asked for, and × closes it for good. The way in that always stays is the download button beside the page's title.
    - **While something downloads and the phone's notifications are off for the app,** a row offers «أظهر التنزيل في الإشعارات».
    - **Ways in:** the button beside القرآن's title, a row in «إعدادات القراءة», and «نزّل تلاوة …» in «المزيد» on the selected ayahs. The المصحف wing's tile (W1) comes with the wings.
    - **The question about the page fonts** no longer shows without a connection, or when every page is on the device.
    - **An open sheet hides the ayah bar,** which used to float over it.
51. **Search: simple by default, one button for the rest (owner, 2026-12-22). Decided:**
    - **Simple:** results with every letter, with no pause. Two chips with their counts: «كما كتبتها ٤» and «وما اتصل بها ٥٢» (for several words, «الكلمات معًا»). The links to wider steps are gone.
    - **Quick jumps** («22:21», «بقرة ٤٠», «صفحة ٥٠», «جزء ٢٩», and a number alone, «٢٥٥», for its page) show a row that opens the place, and for one verse, the verse itself. The keyboard's search key opens it. They work in the advanced search too.
    - **«بحث متقدم»** is a button under the field (design v9 Q7's «خيارات»). It opens: صيغ الكلمة (كما كتبتها، كل الصيغ، الجذر), الكلمات (العبارة، كلها، أي منها), أين (كل القرآن، سورة، جزء، حزب), استبعد, and طابق التشكيل. «اعرض ٤٢ آية» counts as you choose. «البحث البسيط» leaves it.
    - **Q7's «بحث ذكي» switch is not used:** the button itself says which search is on.
    - **More results** load by themselves while scrolling; «اعرض المزيد» is gone.
    - **The advanced search as it is used (owner, 2026-12-22: "not functional… press OK, keyboard still visible"). Decided:**
        - **The keyboard's search key** closes the keyboard and the choices, and shows the results, from the main field and from «استبعد». Reading on (dragging the results) puts the keyboard away too, and «امسح» goes back to typing.
        - **Typing closes the choices,** since live results are under the field. «اعرض ٤٢ آية» stays in sight under the open choices, on every phone and text size.
        - **«لم نجد» is said only when typing rests,** never about a word that is not finished.
        - **No dead end:** when the choices find nothing, the screen offers what would find something, each a single change with its count: the nearest spelling, «دون مطابقة التشكيل», «دون الاستبعاد», «في كل القرآن», «الكلمات متفرقة في الآية», «أي من الكلمات», «بكل صيغ الكلمة», «بالجذر»; and when no single change helps, «دون أي شرط».
        - **Every condition in force is written** under «بحث متقدم» («الجذر ، سورة البقرة ، دون: الناس»), and the results of «الجذر» name the root they used («الجذر: ص ب ر»).
        - **What the choices mean** changed with it: docs/specs/search-rules.md §6. A switch's whole row turns it.
52. **Opening القرآن (owner, 2026-12-22: "slow why?"). Decided:** its data and the search's index are prepared after the first screen is drawn, and long lists build only the rows on screen (`CardRow`).
