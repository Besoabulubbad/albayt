# مجتمع القرآن: design handoff v8

> **Design v10 is the final and binding design: [v10/](v10/) (ADR [0036](../docs/adr/0036-design-v10-final.md), [0038](../docs/adr/0038-design-v10-answers.md), [0042](../docs/adr/0042-design-v10-final-package.md)).** It holds the final package of 23 December: rounds 1 to 3, the moon page, sizes, profile pictures, and the theme's measures. Start with `v10/BRIEF-v10.md`, section 0, then `v10/DESIGN-ANSWERS-v10.md`. Everything below describes v8, and `v9/` holds v9. They stay only until the theme reads v10's tokens (plan, stage 1): the token generator still reads this folder's `tokens.json`.

This package replaces v7, v6 and the v5 package (المفلحون). v8 applies the owner review of 2 December 2026 and restores the moderator suite. v7 is the full system: four tabs (الذكر، المجتمع، القرآن، الإعدادات), a mini player everywhere, the Quran engine with spelling-aware search, daily تلاوة, home-screen widgets, the notification player and notifications. It is built to grow and measured after release.

## Read in this order

1. **`DESIGN-SYSTEM.md`**: the strict rules, colours, type, spacing, components and patterns. Everything visual comes from here.
2. **`tokens.json`** and **`code/AppTokens.kt`**: the values. No raw values in screens.
   **`ICONS.md`**: every icon by place. **`brand/`**: the mark ق, app icons, splash, notification icon, store graphics (rules in DESIGN-SYSTEM §11).
3. **`SCREENS.md`**: every screen, by code, with its content and behaviour, including the moderator suite (H1–H13).
   **`SEARCH-ENGINE.md`**: exactly how search works (smart and manual), the data it needs, and the tests it must pass.
4. **`screens/*.png`**: one image per screen code (A–D tabs, H moderators, E outside the app, G identity, F first launch). `board/index.html` shows them all with notes.
5. **`UX-STRATEGY.md`**: core tasks and targets, the four uncertain places, and **the plan to keep improving after release**. Analytics, flags and experiment slots in it must be built from day one.
6. **`DECISIONS.md`**: v5 decisions (data, Firebase, fonts, licences, sign-in, analytics) still stand; v6 #37–52, v7 #53–66 and v8 #67–77 override anything about look and navigation; the latest wins. Open for the owner: #52 (zero-result queries) and #75 (root/lemma data licence).

## Content data (unchanged from v5)

`data/`:
- `abwab-4.json`: doors, with word ranges.
- `dhikr-slider.json`: تذكرة, 14 items.
- `hizb-60.json`
- `diyaa-food.json` and its source.

`illustrations/` holds the v5 drawings for الضياء; they will be redrawn in the v7 palette.

## Rules that matter most

- Every verse is shown in full. Quotes are highlighted by word ranges, never cut.
- Tanzil simple text is the search base and stays untouched; normalisation runs on a copy.
- KFGQPC text and font for verses outside the Mushaf. QPC page fonts for Mushaf pages. All fonts bundled.
- Sample content is marked «بيانات مثال». Unknown values show «لا نعرف».
- The mini player is the only in-app player; the system notification player mirrors it. The ayah sheet is the same everywhere.
- Four tabs only. New things go inside a tab.

## What is real in the screens

**Real:**
- The verse texts.
- The page 23 layout, hizb 3 (pages 22–31), and hizb 4 starting at 2:203 on page 32.
- Surah ayah counts and start pages.
- The search counts:
  - «يا ايها الذين امنوا»: 89 ayahs in 20 surahs
  - «يا أيها الناس»: 20
  - «يا أيها النبي»: 13
  - «الصابرين»: 14
  - «عباد»: 12 places in 12 ayahs
  - «الصبر والصلاة»: 2 ayahs as a phrase, 4 with both words
  - «انهار جنه»: 0 as a phrase, 6 with both words as typed, 42 in 28 surahs with all forms
- The door counts and their word ranges.
- The moon phase, calculated on the day of viewing.

**Examples:** names, posts, lives, videos, times and collection counts.
