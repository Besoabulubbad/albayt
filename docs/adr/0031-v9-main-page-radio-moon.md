# 0031 — Design v9 assets: the main page, «إذاعة القرآن», and the moon in release 1

- **Status:** accepted, amended by [0032](0032-design-v9-r1.md) and [0036](0036-design-v10-final.md) and [0038](0038-design-v10-answers.md)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** design, navigation, audio, astronomy
- **Amends:** [0026](0026-albayt-courtyard-releases.md) (the courtyard's layout; the moon's release)

## Context and problem statement

The designer delivered the v9 assets package after the brief (`design/BRIEF-v9.md` (it left the tree with the v9 design; the history holds it)). It holds the mark, app icons, splash, widgets, shortcuts, the notification player, notifications, store assets and the colour and type tokens. It also records decisions #78–85 (`design/v9/DECISIONS-v9.md`), several of which change ADR 0026. The owner confirmed them all on 6 December 2026, and added that the moon is on the main page in release 1. The R1 screens, `DESIGN-SYSTEM.md`, `SCREENS.md`, `ICONS.md` and the complete tokens come in the next delivery.

## Decision drivers

- The main page must be simple and useful at a glance.
- Listening to the Quran should take one tap, without choosing a surah.
- The design wins on look; product behaviour stays decided in ADRs (ADR 0018).

## Decision outcome

**Chosen: decisions #78–85, as confirmed by the owner:**

| # | Decision |
|---|---|
| 78 | **The main page:** the name and حسابي; the moon in its own row; تلاوة اليوم and إذاعة القرآن side by side; three arched doors (المصحف، الذكر، المجتمع). Moderators get a fourth door, «الإشراف», laid out as two rows of two. R3 and R4 add doors in the same pattern. This replaces the "centre for what matters now" of ADR 0026. |
| 79 | **No search on the main page.** Search lives in المصحف, the widget and the shortcuts. |
| 80 | **The moon is on the main page in R1**, and its row opens the Moon page (the engine is built, ADR 0017). «أوقات التسبيح» stays for later. |
| 81 | **Numbers use the normal UI font** with Arabic-Indic digits; no dot-matrix style. |
| 82 | **«إذاعة القرآن»,** a radio on the main page, apart from the Mushaf player:
- one station per reciter;
- the Quran from start to end on a loop, and everyone hears the same moment;
- play or stop, and change station.

The full Quran player stays in المصحف. |
| 83 | **The accent «أخضر البيت»:** `#17704E` in light, `#4CC38A` in dark. |
| 84 | **The mark** is an arched door with its threshold, the shape of the main page's doors. |
| 85 | **Widgets:** تلاوة اليوم 2×2, إذاعة القرآن 2×2, المصحف 4×2, and a live widget 4×2 in R2. The iOS lock screen gets the ring, the radio and search. Shortcuts add «شغّل الإذاعة». |

**How the radio works, without a server:**
- **Everyone hears the same moment** because every phone works out the same position from the clock: the time since a fixed start, modulo the length of all 114 surah files of the station's reciter. The file lengths come from the timings we already serve (ADR 0025). Playback reuses `RecitationPlayer` and its engine (ADR 0024).
- **One source at a time:** the radio and the Mushaf recitation share one media session, and starting one stops the other.
- **Stations:** one per licensed reciter. At first that is علي جابر alone (ADR 0007).

**The assets in the repository:**
- **Where:** the package is in `design/v9/` (moved there with the R1 delivery, ADR 0032). Its board's preview fonts are left out, because their licences are not stated.
- **The tokens:** `tokens.json` there is marked "assets only" and lacks roles the app uses (the selection colour, the Mushaf background). The theme keeps generating from `design/tokens.json` (v8) until the complete v9 tokens arrive with the screens.

### Consequences

- **Good:** listening to the Quran becomes one tap from the main page, at almost no running cost.
- **Good:** the Moon engine, already built, gets its screen in R1.
- **Bad:** R1 grows by the radio, the Moon page and two widgets.
- **Neutral:** the brief and `docs/plan.md` are updated to match. The designer's next delivery is the screens, the design documents and the complete tokens.

### Confirmation

- **A radio test:** two players started at different times report the same position for the same clock time.
- **The theme generator** still reads `design/tokens.json` until the complete v9 tokens are merged.
