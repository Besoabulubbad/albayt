# `:core:designsystem`

The design tokens, generated from `design/v10/tokens.json`; the theme, light and dark; the fonts, the icons and every component. The components are the project's own, drawn on Compose's foundation with no Material in them, and a rule keeps Material out of every other module (`ArchitectureTest`).

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).

## A voice that is seen

Four pieces show a voice, wherever one is heard: on a live's page, in «في البث», in a room where one person is heard, on a moderator's page, in a dock. A new screen uses them as they are and draws none of its own.

| The piece | Of whom | What it takes |
|---|---|---|
| `PersonCircle(voice = …)`, at 32, 40 and 52; `PersonRow`, `StageStrip` and `StageGrid` take the same `voice` | another person | `PersonVoice.Still`, `PersonVoice.Heard { loudness }` or `PersonVoice.Lost` (their connection dropped and they are waited for); `mic` for a microphone's mark |
| `OnAirBars(loudness = { … })` | whoever is heard, beside the words that say who | the loudness |
| `MicrophoneMark { loudness }`, and `MicrophoneLine` around it | the person holding the phone | the loudness of what they send; null for a closed microphone |
| `RowTrailing.Voice { loudness }`, the bar of a level at a row's end | the person holding the phone, before a live | the loudness of their microphone |

- **Give the loudness from 0 to 1, as it was measured, and nothing else.** It is a function, read where the piece draws: do not read it while composing, and do not smooth it. The smoothing, the rest in silence, reduced motion and how often it is drawn are inside (`easedVoice`), and all pieces of a page step in the same frame.
- **Where the app cannot measure a voice,** give `PersonVoice.Heard()` and `OnAirBars()`: they stand as the board draws them.
- **Collect the levels with the page's lifecycle** (`collectAsStateWithLifecycle`): they are measured only while somebody collects them.
- **Say it in words too.** The pieces tell a screen reader nothing of a voice: the line beside them does.
- **Leave the ring its room:** it reaches 8 outside the circle at its loudest, and what scrolls or clips cuts it.

The checks: `VoiceEaseTest` (the smoothing by numbers), `VoiceSeenTest` (one beat, nothing composed, rest), `OnAirBarsTest`, and the sheet of circles in both themes.

## Verses and screen readers

A verse is drawn as its font needs it and read out in its own letters. The page fonts reach each word through a code that is not the word's letters (ADR 0013), so what is drawn is never what a screen reader is given:

- **`PrintedWord`** holds both: `drawn` for the font, `spoken` from the verse data. `QuranWord.printed(font)` is the one place where a word of the verse data becomes one.
- **`PrintedPage`** gives nothing word by word. Each ayah is one stop (`PageStops`): its name, then its words, in the page's order, whatever lines it crosses. A stop says when its ayah is selected, and activating it does what a tap on the ayah does. The stops draw nothing and take no touch.
- **`spokenVerse`** is how a verse is read out wherever it is drawn: what names it, then its words.
- **A new component that draws a verse with a page font** takes `PrintedWord`s, as the page does, and gives a screen reader the `spoken` side only.

The checks are in [docs/testing/quran.md](../../docs/testing/quran.md), "Screen readers": `PageStopsTest` (the rules), `PageReadingTest` (the semantics tree), and `ScreenReaderTest` in `feature:mushaf` (every page of the Mushaf).
