# `:core:designsystem`

Generated design tokens, the theme (night and paper grounds × light and dark), fonts, icons and every component. The only module that imports Material 3.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). Skeleton since Phase 1; code arrives in the phase named in [docs/plan.md](../../docs/plan.md).

## Verses and screen readers

A verse is drawn as its font needs it and read out in its own letters. The page fonts reach each word through a code that is not the word's letters (ADR 0013), so what is drawn is never what a screen reader is given:

- **`PrintedWord`** holds both: `drawn` for the font, `spoken` from the verse data. `QuranWord.printed(font)` is the one place where a word of the verse data becomes one.
- **`PrintedPage`** gives nothing word by word. Each ayah is one stop (`PageStops`): its name, then its words, in the page's order, whatever lines it crosses. A stop says when its ayah is selected, and activating it does what a tap on the ayah does. The stops draw nothing and take no touch.
- **`spokenVerse`** is how a verse is read out wherever it is drawn: what names it, then its words.
- **A new component that draws a verse with a page font** takes `PrintedWord`s, as the page does, and gives a screen reader the `spoken` side only.

The checks are in [docs/testing/quran.md](../../docs/testing/quran.md), "Screen readers": `PageStopsTest` (the rules), `PageReadingTest` (the semantics tree), and `ScreenReaderTest` in `feature:mushaf` (every page of the Mushaf).
