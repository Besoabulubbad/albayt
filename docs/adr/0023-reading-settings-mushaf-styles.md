# 0023 — Reading settings: the Mushaf in QPC V2 or V4 (plain or tajweed), margins and page theme

- **Status:** accepted; see the correction of 2026-12-22 below; §1 superseded by [0033](0033-one-printing-1405.md)
- **Date:** 2026-12-04
- **Deciders:** Mohammad Abu Lubad ("Both please with settings where we can change font, sizes"), Claude
- **Tags:** quran, mushaf, settings, offline
- **Amends:** [0016](0016-mushaf-fonts-woff.md) (one edition becomes a choice of two; everything else stands)

## Context and problem statement

ADR 0013 and 0016 download one edition of the King Fahd Complex page fonts: QPC V2, as WOFF.

The owner compared the reader with Quran.com's Tajweed Mushaf. That Mushaf is drawn in QPC V4: the newer generation, with finer and more open letterforms, and tajweed colours in COLRv1. The owner asked for both editions, chosen in settings, with control over the page's size and look.

We checked the facts on 2026-12-03:
- **What the CDN serves:** V4 only as COLRv1 TTF (`hafs/v4/colrv1/ttf/pN.ttf`, about 250 KB a page) or WOFF2. Plain WOFF and a non-colour V4 return 404.
- **Same glyph codes:** V4 uses V2's glyph codes. Page 106's line 2, drawn with the layout's V2 codes, renders correctly in V4.
- **One colour:** with its `COLR` and `CPAL` tables removed, V4 draws its outlines in the text colour.
- **Android:** COLRv1 is drawn from Android 13 (API 33); the app supports API 26.

## Decision

A reading-settings sheet, «إعدادات القراءة», opened from the reader's top bar, offers three settings.

### 1. «خط المصحف»: three styles over two editions

| Style | Label | Edition | Drawn |
|---|---|---|---|
| Printed | «المطبوع» | V2 (WOFF, about 104 MB) | as now (ADR 0016) |
| Fine | «الأرق» | V4 (TTF, about 150 MB) | `COLR`/`CPAL` removed: one colour |
| Tajweed | «التجويد» | V4 | in colour where the platform draws COLRv1; one colour before Android 13 |

**Storage and download:**
- **Folders:** each edition has its own folder (`qpc-v2`, `qpc-v4`).
- **The choice:** kept beside the fonts, so the background download (WorkManager, iOS) reads it without the app's settings.
- **What downloads:** only the chosen edition, in the same order and under the same mobile-data rule as before.
- **The other edition:** removed once the chosen one is complete, so the space used is one edition.

**While the chosen edition downloads**, a page is drawn in the other edition if that page is on the device, and in Digital Khatt otherwise.

**Integrity:**
- V4 pages are verified as plain TrueType: header, table bounds, every table checksum.
- They must also map every glyph code the page uses, as V2's pages must.

**Drawing:** hinting is dropped on both editions on Android, which keeps the fix of PR #140.

### 2. «الهوامش»

«ضيقة» (`Space.s8`, the default) or «عادية» (`Layout.screenPadding`).

The page view's type is set by the width, so it cannot grow without breaking the printed lines. Narrow margins are the size control. A verse-by-verse mode with free sizes is a later, separate mode.

### 3. «لون الصفحة»

«كالتطبيق» / «فاتح» / «داكن», applied to the reader alone, with the existing light and dark palettes. No new colours.

## Consequences

- **Data:** about 150 MB for V4, about 104 MB for V2; one edition on the device once a download completes.
- **Tajweed colours** come from the font, not from the app. No interpretation is added: the colours are the KFGQPC tajweed rules as published. They do not show on Android 12 and older.
- **The arrival highlight:** with tajweed colours, the highlighted verse's colour applies only to the parts the font draws in the text colour.
- **Credits:** `THIRD_PARTY.md` lists V4 under the Quran Foundation terms. Like V2, it is never committed.

## Correction (2026-12-22)

**V4 does not share V2's lines.** This ADR checked that both fonts use the same glyph codes, which is true, and assumed the same line layout, which is not. There are three prints with three layouts: 1405H (QPC V1), 1421H (V2) and 1441H (V4). Measured with `tooling/mushaf-check` on all 604 pages:

| Font | On the 1421H lines (used so far) | On its own lines |
|---|---|---|
| V2 | full lines 14.8 to 16.2 ems | the same |
| V4 | full lines 12.9 to 22.2 ems | 99 % within 16.6 ems, median 16.1, widest 17.0 |

So «الأرق» and «التجويد» have been drawn with the wrong line breaks, and their type shrinks on pages with one long line. They need QUL's «KFGQPC V4 layout (1441H print)». Until it is in the database, the page still fits, at an uneven size.

**One type size.** The fonts carry the printed space between words, so the page's own font is now drawn in one size on every page, with no space added.
