# 0042 — Design v10's final package: round 3, the moon page, sizes, profile pictures, and the theme's measures

- **Status:** accepted
- **Date:** 2026-12-23
- **Deciders:** the owner, the designer, engineering
- **Tags:** design, theme, update, moon, accessibility

## Context and problem statement

On 23 December the designer delivered the final package of design v10. It answers round 3 of our requests, and it brings four things that were not asked as points: the moon page in full (H4 to H10), rules for every size of screen and text (Z1 to Z10) with a test report, profile pictures, and the measures and states of the theme (K1 to K5), written after he read our code. The package is now `design/v10/`. This record says what it changes in the app and in the plan, and where the app does not follow it and why.

The package left three choices to the owner. The owner handed them to engineering the same day ("you decide"), so they are decided here.

## Decision drivers

- The documents are the source of truth: the design that is in the tree is the design the code follows.
- A value in the app comes from the token file by name. What the token file names is not typed by hand anywhere.
- A sentence shown to a person is true on their phone.
- The first handed-out version is not held back by what can arrive as an update.

## Decision outcome

**The package is adopted whole.** The rest of this record is what follows from it.

### The theme follows the token file, with nothing hand-written beside it

- The token file now names the widths of a line (`border`), the sizes of the shared components (`measure`) and the shares (`share`). The generator reads them. `Border` and `Measure` are generated and visible to the design system only: a screen composes components and never sizes one.
- The Mushaf page has eight colours for each side (`mushafPage`): paper, ink, the quiet words, the hairline, and the bands behind a selected ayah, the recited ayah and the ayah shown to the listeners with its ring. The page takes them from its own side whatever the app's theme.
- The corners have ten names. The three text styles we had added by hand (`button`, `field`, `chip`) are roles of the file, with `metaStrong` and `captionStrong`.
- A size the token file does not name is read from the board's styles, as the brief says, and kept in one small object, `BoardMeasure`.
- **The five changes he asked for are made:**
  1. Pressed is a wash of a tenth of the ink that sits on the component's fill, so every fill keeps its colour and its contrast.
  2. The focus ring is outside the component, 2 away from it. A row inside a list draws it just inside its own edge.
  3. The ayah bar's buttons, the bands on the Mushaf page and the band behind a matched word take their named corners.
  4. A button of words only is `label`; disabled, it is its words alone.
  5. In dark, nothing gets an outline of our own: each component has the line the board draws for it.
- The old thin line of progress is gone. The app has one bar of progress, the board's.
- **From large text (150%) the action of a line goes under its words.** Built for the line under the main page's head and the line of confirmation. The other rules for large text are applied with each screen (see "Sizes").

### The update, the rest of its cycle (amends ADR 0041)

ADR 0041 said the notification and the row in الإعدادات were not drawn yet. They are (U6, U7, U8).

- **The notification:** «تحديث متوفر للبيت», then the version and its size, on the channel «تحديثات البيت», with no sound and no vibration. It is one notification that changes in place: while the file downloads (with a bar, and it cannot be swiped away), when it is ready («ثبّت»), and when it stops (the reason, «أعد المحاولة»). «حدّث» on it starts the download without opening the app. It goes away when the app is opened or updated.
- **The row in الإعدادات:** a group of its own, «التحديث», last on the page, with six states and «افحص الآن».
- **Every channel by its name:** «بدء البث», «آية سألتَ عنها», «القمر», «تحديثات البيت», «إعلانات البيت», «التشغيل». *Added 27 December 2026: «اكتمال تحديث البيت», for the notice that brings a person back after an update; it comes up over the screen, without a sound.*

### Usage data, the words (amends ADR 0039's screens, not its rules)

- The line on the main page (H1f) and the group «ما نعدّه» on «ما نحفظه عنك» (A9) take the designer's words. The line appears from the second time the app is opened and stays until one of its two buttons is pressed.
- **Usage counts come in the version after the first.** They need the app registered with Firebase. Nothing is counted in the first version, and the second reaches people through the update itself. This changes the order inside stage 1b only.

### The moon page (H4 to H10)

- Seven pages, always dark: tonight (H4), the city (H4b), reminders (H4c), the month night by night (H5), the next crescent (H6), where the moon is now (H7), the moon with the sun (H8), why it changes (H9), notable moments (H10).
- The month has its known name and no year. The head of the main page names it: «الليلة ١٥ من رجب».
- The app shows the sky, not a ruling. It never says a month has or has not begun for worship.
- Three reminders, each off until turned on, on the channel «القمر».
- The engine gains: the paths of the sun and the moon through a day and a night, the star group each is in, the bright star nearest the moon, the nightly delay of moonrise for a week, and the week of the autumn full moon.

### Sizes

- Screens from 320 dp wide. Every screen but the reader keeps to a column at most 560 wide. Nothing is locked to one direction.
- A screen under 480 dp of height uses its short form: it scrolls, or its pinned bars stay and the middle gives way. The main page puts قُرآن beside its rows.
- A sheet is at most nine tenths of the screen and scrolls inside.
- The app's words follow the text size from 100% to 200%. The Mushaf page never does. Verses outside the page follow it up to 150%.
- Tap targets are 48 by 48 dp, and two targets never share their 48. This replaces the 44 of the quality bar.
- **How it reaches the app:** every screen built from now on is built to these rules. The screens built before get them when they are next redrawn (the main page in stage 1, قُرآن in stage 2). The screenshot sizes gain a phone on its side and the 560 column with that work.

### The printed shape, four rules (stage 2)

- The gap between two words is 0.14 of the letter size; the line height is 1.9.
- A verse from page 1 drawn outside the page is drawn at 4/3; page 2 is measured before it is assumed.
- The end-of-verse mark stays with the verse's last word.
- A word's drawing is taken from its place in its verse, never by its letters.

### Profile pictures (stage 5)

- A person chooses one of 36 pictures drawn for the app, in four groups. No photos, no uploads. Until they choose, their letter shows.
- The picture is kept with the account by its id, never as an image.
- The set welcomes everyone and takes no side. No picture is a symbol of a cause, a country or a group, and this holds for any picture added later.

### Decided for the owner

- **The pictures are drawn without eyes or mouths.**
- **The moon page's sentences** are the designer's drafts.
- **«قد لا تراه العين»** is said when the crescent is under 5° at sunset or stays under 40 minutes.

### Where the app does not follow the package

- **«يُغلق البيت ويفتح من جديد».** Android does not let an app open itself after it replaces itself. The words shown are the ones that are true for the way the app installs, decided by trying both ways on the emulator before the first version (requests, round 4, point 1). *Amended 27 December 2026: some phones do open it again, by themselves (Android 17) or by the new version (Android 8 and 9), and there the board's words are shown; the others have their own ([shell.md](../specs/screens/shell.md), "What the person is told before the app closes").*
- **How often the app asks for a newer version.** The package says at most once a day when it opens. The app asks each time it comes to the front, at most once in fifteen minutes, and about twice a day in the background (ADR 0041). The file it asks for is a few hundred bytes, and a required update should be learned of soon.
- **The night of the month without a city.** The package shows it; the engine cannot count it without a place. The head shows the phase's name until a city is chosen (requests, round 4, point 3).

### Consequences

- **Good:** the token file and the board cannot drift: the designer's own check measures the board against the file, and our generator fails on a group it does not know.
- **Good:** the states of every component are drawn and have their contrast tested, pressed fills included.
- **Good:** the rules for sizes exist before most screens are built.
- **Bad:** the moon page is seven pages, not one. It comes after the first handed-out version.
- **Bad:** the screens built before the rules for sizes do not follow all of them yet.
- **Neutral:** `tests/tokens_check.py` is the designer's and needs a browser; it is not part of our build. Our generator's tests read the same file.

### Confirmation

- The generator's tests read the real token file: the new groups, the page's eight colours, and a file whose two page sides differ is refused.
- The contrast test covers the page's colours on both sides, every pressed fill with its words, and the focus ring on the page.
- Every screenshot the changes move was recorded again and looked at, on Android and on iPhone.
- A test keeps the app's brand files the same as the design's.

## Links

- [`design/v10/DESIGN-ANSWERS-v10.md`](../../design/v10/DESIGN-ANSWERS-v10.md), [`design/v10/TEST-REPORT.md`](../../design/v10/TEST-REPORT.md)
- ADR [0036](0036-design-v10-final.md), [0038](0038-design-v10-answers.md), [0039](0039-usage-data-v10.md), [0041](0041-round-2-and-the-apps-own-update.md)
- [docs/design-requests.md](../design-requests.md), round 4
