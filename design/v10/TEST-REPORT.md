# البيت v10: test report

1 January 2027 (round 6, study, wallpapers, video), after 30 and 23 December. What was tested is the design board: every screen as it is drawn, by a script and then by eye. The app itself was not tested here.

## In one line

Every phone screen passes every check in all 24 looks (four widths, three text sizes, light and dark). **No finding is left.** 1 January added 38 frames, 31 of them phone screens; what the scripts found in them, and what was done, is in its own part below. Seven of the new frames are not phones (the widgets, the wallpapers, the clip designs, pictures from the app): the scripts do not measure those, and they were looked at by eye.

Since round 3, point 4, a second script checks the token file against the board: every value measured on the board has a name in `tokens.json`. It passes, and both scripts were run again on the final board of 1 January.

## What was run

| | |
|---|---|
| Screens | 376 phone screens on the board: every screen in light and in dark (the moon's seven, the alarm's page and two wallpaper pages are dark only). 60 more than on 30 December: the 31 phone frames of 1 January |
| Widths, inside the phone | 320, 360, 412 and 560 dp. 560 is the widest the column gets on a phone on its side and on a tablet |
| Text sizes | 100%, 130%, 200% |
| Looks | 4 widths by 3 sizes = 12, each in both themes. 4,512 screens drawn and measured, about 113,000 pieces of text |
| The frames of sizes | Z1 to Z10, each at its own size: a phone on its side (800 by 360), a tablet (800 by 1140), 200% text, a 320 dp screen |
| The token file | `tokens.json` against every app screen of the board, 371 by code and theme (all but the phone's own lock screen and notification shades): about 4,200 corners, 9,700 lines, 337 shadows, 7,300 text styles, 20,800 colours, 29,800 spacings and 47 fades, each looked up in the file. 80 named roles and measures compared with the board's own components. The generator's rules, and the 39 values its tests expect |
| The real page fonts | Q6, Q8, Q9, L3a, L4a and L4b, at 320, 360 and 412 wide, at 100% and 200%, light and dark: 72 pictures, made again on 30 December from the changed board |
| Against the last delivery | Every screen was compared with its picture in the last package, to catch anything the new rules moved by accident. One thing was caught and fixed (the desktop page's letters) |

## The checks the script makes

1. **Nothing leaves the screen sideways.** Every box and every word, against the screen's edges.
2. **No text is cut** by a box that is not meant to scroll or to cut.
3. **Nothing falls below a fixed screen,** and a sheet stays inside the screen.
4. **The ayah being recited is whole** inside the wheel.
5. **No two texts sit on each other,** and no pill, button or chip covers a text that is not its own.
6. **No text is squeezed into a sliver:** three lines or more, none wider than a third of the screen.
7. **What floats stays inside the screen:** the ayah bar, a confirmation line, the pill that returns to the reciter.
8. **Tap targets:** 48 by 48 dp, and two targets never share their 48.
9. **Contrast:** every text against what is behind it, 4.5 to 1 (3 to 1 for large text), in both themes.

For the real page fonts: no word leaves the screen, none is cut sideways, and the ayah being recited is whole.

## What it found, and what was done

**At the normal size (100%):**

| Found | Where | Done |
|---|---|---|
| Six controls 36 dp wide and 40 dp apart: every pair shared its 48 | The player bar, Q4 | Redrawn: a caption line, then six controls, each 48 dp. One row from 420 dp of width |
| Wrapped rows of chips 38 dp from line to line | Q6c, and Q7 and the moderator's tools when they wrap | 48 dp from line to line |
| The end-of-verse mark at 2.7 to 1 and 3.1 to 1 on dark surfaces | 29 dark screens: the wheel, the break, the search, the study card | Uses `textMuted` |
| Drawings wider than a 320 dp screen, by 30 dp | The moon's new drawings, H6, H8, H9 | They follow the width |

**At 130%:**

| Found | Where | Done |
|---|---|---|
| A row of chips cut at the screen's edge | Q1c, O3, at 320 | Rows of chips wrap |
| The moderator's tools left the screen | M1, M2, M2b, M3, M3b | The row wraps |
| The reciter's top bar left the screen | S3 to S7, at 320 | A bar without a title wraps to a second line |
| The ayah being recited cut by the wheel | L3d, L3e | The ayahs around it give way; it is never cut |
| Words squeezed beside two buttons | M5 | The two buttons move under the words |

**At 200%:**

| Found | Where | Done |
|---|---|---|
| The status pill sat on the title | 13 screens of the live, at 320 | The pill moves under the title |
| The ayah being recited cut by the wheel | 15 screens | As above, and the wheel grows |
| A sheet left the screen | Q5 | A sheet is at most nine tenths of the screen and scrolls inside |
| Words squeezed beside a button | A3 (the update row), M5, S5, S0, M3b, E2 | The button moves under the words |
| Two buttons side by side too narrow | M2b | Two buttons side by side stack, everywhere |
| Cards side by side too narrow | S0, H4 | One under the other |
| The Mushaf page grew with the text (seen by eye, not by the script) | Every reader screen | It follows the width only. The rule always said so; the board did not obey it |
| A field's hint wrapped out of its field | Q4b | One line, cut with an ellipsis |

**With the real page fonts:** four things, all in `DESIGN-ANSWERS-v10.md`, round 3, point 3: the gap between words, the line height, the scale of page 1, and the end-of-verse mark that started a line alone.

## The token file against the board (round 3, point 4)

Engineering found the token file and the board saying different things: a card's padding, a sheet's, the gap between cards, the band behind a selected ayah. They also listed values the board used that had no name. `tests/tokens_check.py` was written so that this cannot happen without being seen.

**What it does**

1. **Every value has a name.** It measures every phone on the board and looks each value up in `tokens.json`: a corner in `radius`, a line's width in `border`, a shadow in `elevation`, a text style in `type`, a colour in `color`, `colorFixed` or `mushafPage` of the same side, a spacing in the steps of `space`, a fade in `share`.
2. **Every name is true.** For 77 roles and measures it reads the component from the board and compares: `space.roles.cardPadding` with `.card`, `measure.button` with `.btn`, `elevation.2` with the ayah bar's shadow, and so on.
3. **The app's build can read the file.** It applies the rules of `DesignTokenCodegen.kt` and looks for the 25 values that the generator's own tests expect.

**What it found on its first run, and what was done**

| Found | Done |
|---|---|
| Four spacing roles and one colour that differed from the board | The token file follows the board |
| Text at 10, 11.5 and 12.5; five styles used widely with no name | The three odd sizes moved to 11, 12 and 13. Five names added |
| Corners of 2, 3, 13, 14 and 22 | Moved to the nearest of ten named corners; thin bars are fully round |
| Lines of 1.2, 1.25 and 2.5; a radio drawn at 1.5 when not chosen | Three widths: 1, 1.5, 2 |
| The token file gave three shadows; the board drew one of them, and not on the thumb, the line of confirmation, the player bar or a sheet | The board draws all three where the file says |
| Spacing off the steps in about forty places (1, 3, 5, 7, 9, 11, 18) | Moved to the steps. Two stay as named measures: a button's 18 and the 3 inside a segmented control. One change went too far and was caught by eye against the last package's pictures: the moderator's four tools no longer fitted one row. Their tighter chip is back, with a name |
| Icons at 10, 12, 15, 19, 24 and 40 | Six named sizes |
| A disabled button drawn as the yellow button at 40%, while the app builds it in grey | Redrawn as built, in four screens |
| A picture in the chat written as 28 dp in the answers, drawn at 32 | The answers follow the board |
| Three lines of small text that did not follow the text size | They follow it. Two of them then failed at 200% and were fixed: a line of confirmation stacks, an email breaks |
| Two fades, 0.35 and 0.55 | One, 0.55, named |

After these changes the first script was run again on everything: the same result as before, one finding, in T4. The five printed-shape pictures were made again from the changed board.

## Rounds 4 and 5 (30 December)

Both scripts were run on the new and the redrawn frames as they were made, and on the whole board at the end.

**What the first script found, and what was done**

| Found | Where | Done |
|---|---|---|
| Words squeezed beside the icon and the button, from 130% at 320 | S3e, the reciter's cut | The button moves under the words from 130% |
| The page taller than its screen by 25, at 560 and 200% | T5, the alarm's page | The drawing of the sun keeps to the phone's own width and gives way in height first |
| The pill «آخر الرسائل» sat on a message's words | L4i | It is a floating pill like the one that returns to the reciter, and stands over the list's end |
| A message's words squeezed to three short lines, at 360 and 200% | L3j, the chat as a sheet | From 150% the hand and the ⋮ stand under the words, and the words take the whole width. This is a rule for every chat now |

**What the token check found, and what was done**

| Found | Done |
|---|---|
| The rows of the names' list had their own padding, off the row's named measures | They are the app's list rows |
| The alarm's three answers are 56 high, and the buttons' measure is 44 | A name of their own, `measure.alarmButton`, and a pin |
| The picture inside an answer is 20, a size with no name | `measure.avatarMini`, and a pin |
| The soft ring that grows with a voice had no name | `measure.voiceRing`; the check knows a ring outside the speaker's ring up to that width |
| The alarm's clock is a text size with no name | `type.clock` |

**Looked at by eye:** every new and redrawn frame in light and in dark at 360 and 100%; L4a, L4h, L3j, S3e and T5 at 320 or 360 with 200%; the launcher icon under a round mask and under a rounded square, before and after.

**The launcher icon was measured, not judged:** drawn at ten pixels to the unit, the farthest ink of the old foreground was 37.9 from the centre of the 108 grid, and of the new one 32.0. The safe circle is 33.

## 1 January 2027: round 6, study, wallpapers, video

Both scripts were run on the new frames as they were made, and on the whole board at the end.

**What the first script found, and what was done**

| Found | Where | Done |
|---|---|---|
| Two buttons side by side left the screen at 200%, by up to 131 | C1, C1b, Q7, Q7b, Q7c | The new frames had marked the pair in a way that met an older rule and stopped them standing one over the other. They now use the board's one rule for two buttons |
| Words squeezed beside a button at 200% | P2, the wallpaper's bar | From 150% the button goes under the words |
| A control of three parts with long words, squeezed at 320 and 200% | Q7e | From 150% its parts stand one over the other |
| A fixed screen taller than itself, or a page that fell below its sheet | Q7b, Q9e, V6, F1, O8b | The page under a sheet is the part of it that shows; the two pages with no sheet grow with their words |
| A row of thumbnails, and the widgets drawn on a wallpaper, wider than a 320 screen | P1, P2, P3, V2, V6 | They follow the width. At large text the six designs stand in two rows |
| A long chip that could not wrap | C5, «السياق» | The chip says one word; what it shows is a line beside it |
| **The printed-page design of a clip took the dark page's ink on light paper,** 1.15 to 1 | V2, V6, dark | A clip's picture keeps its own inks whatever the app's look. Found by the contrast check |

A first whole run was made on a copy of the board that had lost its fonts. Its 331 findings, nearly all in old frames, came from wider stand-in letters and were thrown away; the runs that count were made with the fonts.

**What the token check found, and what was done**

| Found | Done |
|---|---|
| Six pins broken: new pieces had changed a row's and a list's own padding, corner and height | Those pieces have their own names (`or6`, `subr6`, `vm6` on the board) and no longer restyle a row or a list |
| Two spacings of 18, which has no name | 20 |
| A widget's drawing and a clip's picture, inside a phone, measured as if they were app screens | Skipped, as the older widget drawings always were: their sizes are parts of their own width (`share.widgetGrowMost`, `share.clipVerse` and the rest) |
| The check expected the old paper for `colorFixed.mushafPage` | It expects `#F8F3E7`. **Engineering's own test does the same and must follow:** `DesignTokenCodegenTest`, line 62 |

**Worked out, not judged:** every pair of word and ground in the two widget grounds and in the six clip designs holds 4.5 to 1. The least are the quiet words on the paper's pieces, 5.0, and on the lamp's yellow, 5.2.

**Counted from the repository's own data,** not typed: every number on the study frames (a root's forms, a form's places, its written shapes, its neighbours, two words compared, the verses like an ayah). A script checked each number in `STUDY.md` against that data. The build's repairs of the lemma links were not all applied, so the app's own counts may differ a little, and win.

**Looked at by eye:** every new and redrawn phone frame in light and in dark at 360 and 100%; C1, Q7c, Q7e and P2 at 320 with 200%; the twenty wallpapers together on one sheet; the six clip designs; the widgets at both rooms.

## What is left

Nothing from the scripts.

## What these tests do not cover

Said plainly, so nobody reads more into "passes" than is there.

- **What is not a phone screen.** The widgets (G5 to G7), the twenty wallpapers (P4) and the six clip designs (V3) are drawings of other surfaces. No script measures them. A clip was not made, a wallpaper was not set on a phone, and a widget was not put on a home screen.
- **The study's engine.** The board shows what each screen says. That the search can answer each question within its bar, and that every count equals the search's, is engineering's to prove (`STUDY.md`, section 5.7).
- **English.** No English word was set on the board.
- **The app.** These are the board's screens, drawn by a browser. Android and iOS set type a little differently. Every rule here should be checked again on the built screens.
- **A phone on its side:** five screens were drawn and looked at (Z1 to Z5). Every other screen is covered by a rule (it scrolls, pinned bars stay), and by the 560 dp run for its column, not by a drawing of its own.
- **Tablets:** one drawing (Z6) and the rule.
- **Words inside drawings** (the moon pages, the radio's dial) at large text: a rule, not drawn.
- **The keyboard:** only the screens that already show it.
- **Screen readers, focus order, switch access:** not tested.
- **Contrast** was measured for text. Icons, the yellow ring and the on-air dot were not measured. Text over the highlight band or over a wallpaper was looked at, not measured.
- **Motion and reduced motion:** not tested.
- **Pressed and focused** are drawn (K1, K2), not played. The colours in the answers were computed, and the contrast of words on a pressed fill with them.
- **The app's generator** was not run here. Its rules, and the 39 values its tests expect on 30 December, were copied into `tests/tokens_check.py` by reading `DesignTokenCodegen.kt` and its tests. Every group of the file is one the generator reads; the names added in round 5 are inside those groups.
- **Spacing between screens' own blocks** is checked to be on the steps, not to be the right step.
- **The real page fonts:** six pages (1, 7, 23, 24, 324, 365). Page 2 and the rest were not seen.
- **The moon's numbers** were computed for one city and one night with an astronomy library, not with the app's own engine. They are there to make the screens true to each other, not to test the engine.
- **The desktop console** (D1, D2): later, not tested.
- **The alarm:** its page is drawn and measured as a page. Ringing, the lock screen, the phone's own leaves and what each Android does with a full-screen page were not tried here.
- **The launcher icon** was measured as a drawing. It was not installed on a phone.
- **The new words** of rounds 4 and 5 were read by their writer and by nobody else: they are for the owner's eye.
- **Dark at large text** for the new frames is covered by the script, not looked at by eye.

## Running it again

`tests/run.py` is the script. It needs Python 3 with Playwright and its Chromium:

```
python3 tests/run.py board/index.html
```

It prints the findings for each look and writes them to `tests/findings.json`. A phone with the class `keep` is checked at its own size. Add `big` and `mid` to a phone to see its large-text layout; the script does that by itself from 150% and 130%.

The token file against the board:

```
python3 tests/tokens_check.py tokens.json board/index.html
```

It prints what it measured and every value that has no name, and ends with an error code when there is one. `tests/measure.py` is the part that measures; `tests/peek.py K1 Q3` saves pictures of the screens named, and takes `--w=320 --ts=2` for a width and a text size.
