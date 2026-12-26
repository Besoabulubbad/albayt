# Screens: The live

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board. The live's own screens (the listener's, the reciter's, the moderator's) join this page as they are built; its rules are in [live-rules.md](../live-rules.md), and its part of ذِكر is in [dhikr.md](dhikr.md).

### The live's pieces, as drawn

Built 26 December 2026 in `core:designsystem` (stage 5, version 9 of [its map](../stage-5-map.md), in part), as looks only: each piece shows what it is given and decides nothing. Who is on air, who is on the stage, whose microphone is open and what a press does are the screen's to pass on, and the service's behind it. What was decided where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

**Built, each with its pictures in every state**

| Piece (board style) | Frames | What it is |
|---|---|---|
| The live's card, `LiveCard` (`.lcard`) | W2, W2c, W2d | Who recites and how many listen, the title, one line, and under a hairline up to two buttons: the outlined one at its own width, the main one taking the rest. From 130% the two stand one over the other. With no way in it draws no button, and a line of words stands in their place. W2d's form («تستمع الآن», «أوقف», «افتح البث») is the same card with other words and the four bars of a sound after its line |
| A live to come, `ComingLiveCard` | W2b, S0 | The title, when and who, and the caller's one choice under them |
| A button that holds a choice, `ChoiceButton` | W2b's «ذكّرني» | Off, the outlined button with its icon. On, a `text` fill with a check, as the board draws what is chosen: never by colour alone. Busy, the disabled look. Its words are the caller's |
| A schedule's row | W2, W2b | `ListRow` with its title in `subhead` and a bell at its end, in the accent while it is on. The row is the bell's switch, whole |
| A section's head with the pill at its end | W2 | `SectionHeader` with «مباشر الآن» |
| The pill that is off, `OnAirPill` (`.livepill.off`) | L6a | A `surface2` fill, its word in `textMuted`, and no dot |
| The answers of a sheet that asks, `SheetAnswers` | X1 | The main button over the outlined one, each as wide as the sheet |
| The schedule's loading blocks, `LiveBlocks` | | Grey blocks in the part's shape |
| The stage as a strip, `StageStrip` (`.stg`, `.avs`, `.more`) | L3a, L6b, L4b, Z7 | Who is heard, with the ring and the four bars of a sound; up to four others as circles of 32 that overlap by 8; «+٤». The others are drawn muted while only the reciter is heard. From 150% they go under the speaker. In one outlined line with the keyboard up. The strip is one button that opens everyone |
| The stage as a grid, `StageGrid` (`.sg`, `.sgi`, `.mc`) | L3c | Three in a row, up to nine: a circle of 52 with the mark of the microphone, the name, and the role in its own word |
| The round button, `RoundAct` (`.hb`, `.hb.on`, `.hb.mic`, `.hbk`) | L3a, L3g, L4c | A circle of 48 in three looks (plain, raised, microphone open), with a check or a count at its corner. Its state is said in words |
| The bottom row, `LiveBottomRow` (`.bb`) | L and M frames | The round button and the wide one; from 150% the wide one stands over the other |
| A warning in a line, `WarningLine` (`.warnl`) | L6b, M8 | An `accentTint` line with the warning's mark |
| The reciter's line, `ReciterStrip` (`.strip`) | S0 | An outlined box with one button at its end; from 150% the button goes under the words |
| A stepper, `Stepper` (`.stp`) | S1 | A value between a minus and a plus, in an outlined box of radius 16 with 8 inside: the value in `title`, a line under it in `meta` where there is one. Each button is a circle of 44 with a hairline, inside a whole target; one that has nowhere to go is muted and off. A press moves the value by one; a button that is held repeats, after 400 ms and then faster (160 ms, each wait 85% of the one before, down to 40 ms), until the finger lifts or leaves or the value reaches its end. A screen reader's activation moves by one. The waits are `BoardTimes`' own ([design requests](../../design-requests.md), "Decided, not asked"). Built 26 December 2026 with the page that sets a live |
| Icons | | `hand`, `square` and `ear` joined, from the same Lucide version as the rest; `users` gained the meaning "how many are listening" |

- **A person is drawn by `PersonCircle`** in the strip and in the grid ([account.md](account.md), "A person, as drawn"): nothing of a person's look is drawn twice.
- **The sound's mark is the four bars** the radio's stations already have (`OnAirBars`): the board draws the same drawing for a station that is chosen, a reciter who is heard and a line that is listened to.
- **A role under a name in the grid is the role's own word** for everyone who holds it («مشرف», never «مشرفة»), as its tag is.
- **The stepper is checked by** `LivePiecesTest` (its two buttons named, its value said as one thing, off at its ends, a whole target; one press and one activation each move one; held, it repeats and quickens to twenty-five a second, reaches the 114th in under six seconds and stops there; it stops when the finger lifts or leaves; a button that is off does nothing) and 12 pictures, which holding does not change.
- **Checked by** `LivePiecesTest` (what a screen reader meets on the card and on the stage; each thing's size to touch; where the card's two buttons and the bottom row's two stand at each text size; a card with no way in draws no button), `AppIconTest`, and 132 pictures in light and dark at 100, 130 and 200%, also at 320 dp. The sheet of every icon changed with the three that joined (12 pictures); no other picture of the design system did.

**Not built, and where each comes**

- **The verse wheel** (`.lv`), with its head, its three states of a word, the «القارئ هنا» mark and the return pill; and **the fixed ayah's card** (`.vs`). They draw verses, so they stand on the engine that draws a verse outside the page (`PrintedVerse`), and the wheel's look by hand is an open point of the map (47). They come with entering and listening (version 11) and the chat (version 13).
- **A message, the composer** and the menu's titled form: with the chat (version 13).
- **The reciter's foot, the card over it** and the grid of five: with the reciter (version 14). The stepper is built (above).
- **The moderator's tool row, a candidate, a reported message**: with the moderator (version 15) and automatic tracking (version 17).
- **Z3, Z4, Z7 and Z8 as named cases** come with the screens they are forms of. The pieces that exist are pictured at 320 dp and at the three text sizes.
