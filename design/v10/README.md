# البيت v10

Updated 30 December 2026: rounds 4 and 5. Rounds 1, 2 and 3, the moon page, sizes and the tests, and profile pictures are as delivered on 23 December.

**New in this package:** the answers to round 5 (the chat's reply, names and likes; the live's page; «تلاوة اليوم», drawn whole) and to round 4's ten points. On the board: 18 new frames and about 30 redrawn; a note that begins with **Round 5.** or **Round 4** marks each. In `brand/android/res/drawable/`: the launcher's foreground and monochrome layers and the splash mark, redrawn inside the safe circle. Start with `DESIGN-ANSWERS-v10.md`, "Round 5: answers", which opens with the changes in short.

Start with **`BRIEF-v10.md`, section 0** (what to build now, what is later, what was removed), then **`DESIGN-ANSWERS-v10.md`**.

- `DESIGN-ANSWERS-v10.md`: the answers to every point of `docs/design-requests.md`, with the exact rules and words. Round 1 (29 points), round 2, round 3 (point 4 is the theme: tokens, states, shadows, the surah band), round 5, round 4, what engineering decided without asking, then "The moon page", "Sizes, the phone on its side, tablets and large text", and "Profile pictures". The brief and the board match it.
- `BRIEF-v10.md`: what the app is and what every part must do.
- `TEST-REPORT.md`: what was tested on the board, what it found, what changed, and what it does not cover.
- `board/index.html`: every screen in flow order, light and dark, with its code, its Arabic name and notes. Open in a browser (fonts are in `board/fonts`, pictures in `board/real`). Each screen has a tag: **Build now**, or **Later, not final** (those screens are faded).
- `previews/`: each screen as an image, numbered in flow order: `NN-CODE-light.png` and `NN-CODE-dark.png`. Screens that are not final have `LATER` in the name. Desktop screens are D1 and D2.
  - `previews/real-fonts/`: five screens drawn with the real page fonts, and one sheet for each with every size that was checked.
  - `previews/overview/`: seven sheets that show the work at a glance. `round5.png` is this round; `measures.png` is round 3, point 4.
- `tokens.json`: every value the board uses, by name: colours for both themes (with the profile pictures' tones and the moon's colours), thirteen text styles, corners, sizes, line widths (`border`), the components' measures (`measure`), spacing, the Mushaf page's eight colours for each side, motion, the three shadows, verse sizes, shares (`share`), the chat's and the live's numbers. It keeps to the rules of the app's token generator; `border`, `measure` and `share` are new groups the generator has to learn (DESIGN-ANSWERS, round 3, point 4).
- `ICONS.md`: every icon, its meaning, its screens, the nearest Lucide name; the sun's three marks for «تلاوة اليوم», with their paths; then the profile pictures.
- `COPY.md`: the Arabic words on each screen, read from the board, and at its end the words of rounds 4 and 5 that stand on no drawn screen. Words of the Quran are left out.
- `brand/`: the logo (the lit door) and icons as SVG, Android resources, iOS 1024 icons, the Play icon, splash images.
  - `brand/avatars/`: the 36 profile pictures, `light/` and `dark/`, with `avatars.json`.
- `tests/run.py`: the script behind the test report. `tests/findings.json` is its last result.
- `tests/tokens_check.py`: the token file against the board, and against the generator's rules. `tests/measure.py` measures for it. `tests/peek.py` saves pictures of the screens you name.

Status in short:

- **Build now:** the main page, of two places; the moon page (H4 to H10); قُرآن (index, search, reader, study, advanced search, collections); ذِكر, the radio and «تلاوة اليوم» (T0 to T7); the live for the listener, the moderator and the reciter on the phone; حسابي with profile pictures; the owner's page; the update from start to end; the logo, widgets and notifications.
- **Rules, not screens:** Z1 to Z10 show how every screen behaves on a phone on its side, on a tablet, at large text and at 320 dp. K1 to K7 show the states, the shadows, the lines, the corners, the Mushaf page's colours, the text styles, the chat's pieces and the voice that is seen.
- **Pictures, not screens:** Q6r, Q8r, Q9r, L3ar and L4ar show five screens with the real page fonts.
- **Later:** the «تلاوة اليوم» widget and shortcut; the reciter's desktop console (D1, D2); H1d, until a part is closed again; ضِياء and فُرقان; first launch.
- **For the owner:** eight choices of round 5, each drawn with a pick so nothing waits. They are in `DESIGN-ANSWERS-v10.md`, "Still open".
- **For now** the live's server runs on the team's MacBook (brief, 7.12).

Fonts on the board: IBM Plex Sans Arabic (`px4.woff2`, `px5.woff2`) and Amiri Quran (`aq.woff2`), both under the SIL Open Font License 1.1, so they may be committed with the licence text. Amiri Quran is a stand-in on the board only.

**The King Fahd Complex's page fonts are not in this package.** `board/real` and `previews/real-fonts` hold pictures made with them, nothing else.

If the board and another file disagree, the board and the brief win. If something is not covered, ask; do not guess.
