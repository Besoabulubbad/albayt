# 0033 — One printing: the Mushaf is مصحف المدينة 1405H, with its own fonts and lines

- **Status:** accepted
- **Date:** 2026-12-22
- **Deciders:** Mohammad Abu Lubad (owner: "I only want the 1405H in the app"), Claude
- **Tags:** mushaf, fonts, quran-data
- **Supersedes:** [0023](0023-reading-settings-mushaf-styles.md) §1 (the three styles)
- **Amends:** [0013](0013-mushaf-fonts-download.md) and [0016](0016-mushaf-fonts-woff.md) (the edition), [0032](0032-design-v9-r1.md) (the Mushaf style in Q5 and H2)

## Context and problem statement

The owner compared the reader with another app and found different line breaks and letter sizes. مصحف المدينة has three printings, each with its own fonts and its own lines:

| Printing | Fonts | Pages whose lines equal 1405H's |
|---|---|---|
| 1405H | QPC V1 | all |
| 1421H (what the app followed) | QPC V2 | 39 of 604 |
| 1441H (the tajweed colours) | QPC V4 | 16 of 604 |

The app also drew V4 on 1421H's lines, which are not its own.

## Decision drivers

- The page must match the printed Mushaf line by line.
- One page number means one page: the index, search and the hizbs read it from the layout.

## Options considered

1. **1405H only.**
2. **1421H,** as before.
3. **All three, chosen in the settings.** Each needs its own fonts and layout, and 36 to 39 pages hold different words, so page numbers would depend on the setting.

## Decision outcome

**Chosen: option 1**, by the owner.

- **Lines:** QUL's «KFGQPC V1 layout (1405H print)».
- **Letters:** QPC V1, one WOFF a page, from the same CDN and under the same terms as before (ADR 0016). About 51 MB in place of 104.
- **The styles go:** «المطبوع», «الأرق» and «التجويد» leave the settings. Tajweed colours exist only for the 1441H printing, so the app has none.
- **Fonts of the other printings** already on a phone are deleted when the new download starts. Until a page arrives it is drawn in Digital Khatt, on the same 1405H lines.
- **One letter size:** a full line is 14.7 ems. The fonts of pages 1 and 2 are cut at three quarters, because the print sets them inside a frame; so does the app (design-requests #47).

### One correction to the source

On page 254 QUL's glyph file counts «بَعْدَ مَا» (13:37) as two glyphs where the font holds one, so every later word on the page would show its neighbour. The build corrects it and fails if QUL ever ships that word differently (`PageGlyphs.corrected`). Three things agree on the correction: the font's own drawing, Quran.com's data, and the lines' widths.

### Consequences

- **Good:** the page is the printed page, and the download is half the size.
- **Good:** one printing removes the edition and style code.
- **Bad:** no tajweed colours, unless a 1405H font with them appears.
- **Neutral:** 39 pages hold slightly different words than before, so a kept reading place may open a few words away.

### Confirmation

- **The build** fails unless every page uses its font's codes once each, in order, and the layout covers every word once.
- **`QpcCorpusTest`,** with the real fonts (`QPC_WOFF_DIR`), fails if a page's full lines differ in width by more than 6 %. A font on another printing's lines fails it.
- **`tooling/mushaf-check`** prints the measurements.
