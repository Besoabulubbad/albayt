# البيت v10

Updated 1 January 2027: round 6, and three new things asked by the general supervisor: the study of the Quran redrawn, wallpapers inside the app, verses as a short video. Rounds 4 and 5 are as delivered on 30 December; rounds 1 to 3, the moon page, sizes and profile pictures as on 23 December.

**New in this package:** `STUDY.md`, the brief of study: one ayah, one word (its places, its written shapes, what stands beside it), place by place, the advanced search, studies and findings, and what the engine must give them. The answers to round 6. On the board: 38 new frames and 7 redrawn; a note that begins with **1 Jan.** or **Round 6.** marks each. `brand/wallpapers`: the twenty wallpapers. In `tokens.json`: the supervisor's paper, and 27 new names in groups that were already there. **One test of the app must follow the paper:** `DesignTokenCodegenTest`, line 62.

Start with **`BRIEF-v10.md`, section 0** (what to build now, what is later, what was removed), then **`DESIGN-ANSWERS-v10.md`**, whose newest part is "Round 6: answers". For study, read **`STUDY.md`**.

- `DESIGN-ANSWERS-v10.md`: the answers to every point of `docs/design-requests.md`, with the exact rules and words. Round 1 (29 points), round 2, round 3 (point 4 is the theme: tokens, states, shadows, the surah band), round 5, round 4, what engineering decided without asking, then "The moon page", "Sizes, the phone on its side, tablets and large text", and "Profile pictures". The brief and the board match it.
- `BRIEF-v10.md`: what the app is and what every part must do.
- `STUDY.md`: the study of the Quran and the advanced search, redrawn on 1 January: the screens, the engine's new work with its rules and proofs, what is kept, and an order to build in.
- `TEST-REPORT.md`: what was tested on the board, what it found, what changed, and what it does not cover.
- `board/index.html`: every screen in flow order, light and dark, with its code, its Arabic name and notes. Open in a browser (fonts are in `board/fonts`, pictures in `board/real`). Each screen has a tag: **Build now**, or **Later, not final** (those screens are faded).
- `previews/`: each screen as an image, numbered in flow order: `NN-CODE-light.png` and `NN-CODE-dark.png`. Screens that are not final have `LATER` in the name. Desktop screens are D1 and D2.
  - `previews/real-fonts/`: five screens drawn with the real page fonts, and one sheet for each with every size that was checked.
  - `previews/overview/`: nine sheets that show the work at a glance. `study.png` and `round6.png` are this round; `round5.png` is 30 December; `measures.png` is round 3, point 4.
  - A frame that is not a phone (the widgets, all the wallpapers, the clip designs, pictures from the app) is one image, `NN-CODE.png`.
- `tokens.json`: every value the board uses, by name: colours for both themes (with the profile pictures' tones and the moon's colours), thirteen text styles, corners, sizes, line widths (`border`), the components' measures (`measure`), spacing, the Mushaf page's eight colours for each side, motion, the three shadows, verse sizes, shares (`share`), the chat's and the live's numbers. It keeps to the rules of the app's token generator; `border`, `measure` and `share` are new groups the generator has to learn (DESIGN-ANSWERS, round 3, point 4).
- `ICONS.md`: every icon, its meaning, its screens, the nearest Lucide name; the sun's three marks for «تلاوة اليوم», with their paths; then the profile pictures.
- `COPY.md`: the Arabic words on each screen, read from the board, and at its end the words of rounds 4 and 5 and of 1 January that stand on no drawn screen. Words of the Quran are left out.
- `brand/`: the logo (the lit door) and icons as SVG, Android resources, iOS 1024 icons, the Play icon, splash images.
  - `brand/wallpapers/`: the twenty wallpapers, each as an SVG of 1080 × 2400, which is the drawing, and a PNG of it to look at. Draw them in code from the SVG's numbers.
  - `brand/avatars/`: the 36 profile pictures, `light/` and `dark/`, with `avatars.json`.
- `tests/run.py`: the script behind the test report. `tests/findings.json` is its last result.
- `tests/tokens_check.py`: the token file against the board, and against the generator's rules. `tests/measure.py` measures for it. `tests/peek.py` saves pictures of the screens you name.

Status in short:

- **Build now:** the main page, of two places; the moon page (H4 to H10, with the sky as built, H4s); قُرآن: index, search, reader, and **study as redrawn** (Q8, C1 to C5, Q7, Q9: `STUDY.md`); ذِكر, the radio and «تلاوة اليوم» (T0 to T8); the live for the listener, the moderator and the reciter on the phone; حسابي with profile pictures; the owner's page; the update from start to end; the language question (F1); the logo, the three widgets as built with their settings (G5 to G8), notifications; the wallpapers (P1 to P4).
- **Build once the owner has settled two things:** verses as a short video (V1 to V6). The two things are the house's rule of sharing and the recitation's terms; they are in `DESIGN-ANSWERS-v10.md`, "Still open".
- **Rules, not screens:** Z1 to Z10 show how every screen behaves on a phone on its side, on a tablet, at large text and at 320 dp. K1 to K7 show the states, the shadows, the lines, the corners, the Mushaf page's colours, the text styles, the chat's pieces and the voice that is seen.
- **Pictures, not screens:** Q6r, Q8r, Q9r, L3ar and L4ar show five screens with the real page fonts; Q8r and Q9r show the layout of 23 December. H4s, G7 and F2 are pictures from the app itself.
- **Later:** the books of the language (C4b); the reciter's desktop console (D1, D2); H1d, until a part is closed again; ضِياء and فُرقان; first launch past its one page.
- **For the owner:** fourteen choices, six of them new, each drawn with a pick so nothing waits. They are in `DESIGN-ANSWERS-v10.md`, "Still open".
- **For now** the live's server runs on the team's MacBook (brief, 7.12).

Fonts on the board: IBM Plex Sans Arabic (`px4.woff2`, `px5.woff2`) and Amiri Quran (`aq.woff2`), both under the SIL Open Font License 1.1, so they may be committed with the licence text. Amiri Quran is a stand-in on the board only.

**The King Fahd Complex's page fonts are not in this package.** `board/real` and `previews/real-fonts` hold pictures made with them, nothing else.

If the board and another file disagree, the board and the brief win. If something is not covered, ask; do not guess.
