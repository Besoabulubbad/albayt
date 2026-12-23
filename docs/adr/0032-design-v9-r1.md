# 0032 — Design v9 for release 1 is adopted: the yellow accent, two hizbs a day, Digital Khatt on cards

- **Status:** accepted; amended by [0033](0033-one-printing-1405.md) and [0036](0036-design-v10-final.md)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** design, tilawa, fonts
- **Amends:** [0031](0031-v9-main-page-radio-moon.md) (the accent), the تلاوة rule from design v7 (one hizb a day)

## Context and problem statement

The designer delivered release 1 in full: about 55 screens with previews, `DESIGN-SYSTEM.md`, `SCREENS.md`, `ICONS.md`, `COPY.md`, the assets, and tokens complete for R1 (`design/v9/`). It adds decisions #86–90. Three points in it differed from what was decided, and the owner settled them on 6 December 2026.

## Decision outcome

**Design v9 is the UI for release 1**, under the rule of ADR 0018: the design is the UI, and decided product behaviour stands.

**The owner's answers on the three differences:**
- **The accent is yellow «أصفر البيت»** (#90): `#F2B705` in light and `#FFD43B` in dark, always with black on it. The app icon is a black mark on yellow. In light mode yellow is a fill only; text and thin lines use `accentInk`. This replaces #83's green.
- **Verses outside the Mushaf stay in Digital Khatt** (ADR 0013): cards, search results and posts. It is bundled under an open licence; the design's KFGQPC HAFS would need the King Fahd Complex's permission. The `quranCard` sizes of v9 apply to Digital Khatt.
- **تلاوة اليوم is two hizbs a day.** There is no «كم تقرأ» choice.
  - **The screen** shows the hizb in progress with its ring, as designed.
  - **The next one:** when the first hizb is finished, the second appears.
  - **When both are done,** the screen shows «أتممت تلاوة اليوم».
  - **The rest stays:** its own place, moving only when read (v7 rule), with the reminders after sunrise and after sunset.
  - **The widget and the main page's card** show the current hizb the same way.
  - Two hizbs a day complete the Quran in about 30 days.

**Decided by Claude where the design leaves a gap** (logged in `docs/design-requests.md` §44):
- **Matched words** in verse cards are marked with the `searchHighlight` background, not yellow text. Yellow text on white fails contrast, and v9's own rule forbids it.
- **Screens already built** follow what is built (#86): the ayah bar, reading settings, the full player, downloads, and the three Mushaf style names.
- **«الموضوعات» links** in Q4 and Q8 stay hidden until the study room exists (R4).
- **Committed previews:** `light-100-412`, `dark-100-412` and `light-200-412` per screen. The full set (46 MB) stays with the owner and the designer.
- **The board's preview fonts** are not committed; their licences are not stated.

### Consequences

- **Good:** R1 can be built screen by screen from a complete design.
- **Bad:** the v9 tokens are restructured: 17 colour roles in place of v8's 30, renamed and regrouped. Moving the theme and the components is a migration over several PRs, not a regeneration. Until it lands, the generator keeps reading `design/tokens.json` (v8).
- **Neutral:** the designer is asked to update T1 for two hizbs a day, and the verse font in their files to Digital Khatt.

### Confirmation

- After the migration, the token generator reads `design/v9/tokens.json`; a test fails on any role the code uses that v9 does not define.
- The تلاوة tests cover finishing the first hizb, showing the second, and both done.
