# البيت v10

Updated 23 December 2026. Final: every answer to Claude Code's 29 points is drawn on the board and written into the brief.

Start with **`BRIEF-v10.md`, section 0** (what to build now, what is later, what was removed), then **`DESIGN-ANSWERS-v10.md`**.

- `DESIGN-ANSWERS-v10.md`: the answers to the 29 points of `docs/design-requests.md`, with the exact rules and words. The brief and the board match it.
- `BRIEF-v10.md`: what the app is and what every part must do.
- `board/index.html`: every screen in flow order, light and dark, with its code, its Arabic name and notes. Open in a browser (fonts are in `board/fonts`). Each screen has a tag: **Build now**, or **Later, not final** (those screens are faded).
- `previews/`: each screen as an image, numbered in flow order: `NN-CODE-light.png` and `NN-CODE-dark.png`. Screens that are not final have `LATER` in the name. Desktop screens are D1 and D2.
- `tokens.json`: colours for both themes, type, radius, sizes, the live's timings. Read from the board.
- `ICONS.md`: every icon, its meaning, its screens, and the nearest Lucide name.
- `COPY.md`: the Arabic words on each screen, read from the board. Words of the Quran are left out.
- `brand/`: the logo (the lit door) and icons as SVG, Android resources (adaptive icon, splash, notification icon, colours), iOS 1024 icons, the Play icon, splash images.

Status in short:

- **Build now:** the main page and the moon; قُرآن (index, search, reader, study, advanced search, collections); ذِكر and the radio; the live for the listener, the moderator and the reciter on the phone; حسابي; the logo, widgets and notifications.
- **Later:** the daily reading (T1 to T4) and everything that hangs on it; the reciter's desktop console (D1, D2); ضِياء and فُرقان; the admin page; first launch.
- **For now** the live's server runs on the team's MacBook (brief, 7.12).

Fonts on the board: IBM Plex Sans Arabic (`px4.woff2`, `px5.woff2`) and Amiri Quran (`aq.woff2`), both under the SIL Open Font License 1.1, so they may be committed with the licence text. Amiri Quran is a stand-in on the board only.

If the board and another file disagree, the board and the brief win. If something is not covered, ask; do not guess.
