# 0067 — Design v10's round 6: the corrections, and three new parts of the app

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner (who asked the designer for the three parts, and agreed to the order and to the answers below), the designer, engineering
- **Tags:** design, widgets, study, search, wallpapers, video, sharing

## Context and problem statement

Round 6 went to the designer on 1 January 2027 with what was built since round 5. With it the owner asked the designer for three new things: the study of the Quran and its advanced search made again, wallpapers inside the app, and verses made into short videos. The package came back the same day and is `design/v10/` now. Engineering read it and proposed seven updates in an order, with an answer suggested to each of three questions. The owner answered: "Yes go on. Let's do them one by one."

## Decision outcome

**The package is adopted whole.** It is built in seven early versions, one after the other, each complete and checked:

| | What | Frames |
|---|---|---|
| 1 | The corrections of round 6 | G5 to G8, H4s, F1, O8b, T8, Q4d |
| 2 | Wallpapers | P1 to P4, the rows in A3b and G8 |
| 3 | Study: a word and its places; the shelf's collections become studies | Q8, C1, C1b, C5, Q1c |
| 4 | Study: the new advanced search | Q7 to Q7c, C2 |
| 5 | Study: words together | C3, Q7e, Q8b |
| 6 | Study: findings, and its lock | Q9 to Q9e, C4, Q8c, Q8L |
| 7 | Verses as a video | V1 to V6 |

### What the owner agreed to

1. **A verse may leave the app as a video.** The rule was that a verse is shared as plain text and nothing else: no image, no app name. It stands for text. A clip is the second way, it holds the whole verse, and it may end with the app's name, which the person can turn off. The rule's page changes in the update that builds the clips. The sound and the times of its words come from mp3quran.net, whose terms allow it, and not from Quran Foundation.
2. **Study is for early versions** until there is written leave to hand out the data of the words' roots (QUL). Nothing of it goes to everyone before.
3. **The designer's picks of this round** ("Still open", 9 to 14): the name «دراسة»; no old dictionaries for now; «البيت» at a clip's end, on, and turned off at will; a study can be taken out as text; the ayah before and the ayah after stand around a place from the start; the widgets take the wallpaper's colour unless told not to.

### Where the app keeps its own

- **The hamza that stands over no letter is kept** when the shape of a word is compared. `STUDY.md` 5.2 takes off every combining mark, and the combining hamza is one of them; taken off, 16,020 words would lose a letter.
- **Nothing of a clip's design stands among the letters.** In the drawings of «ليل» stars, and in «الباب» the line of the arch, cross the verse. Both keep clear of it, as the moon's stars keep clear of its words.
- **The reciter of the radio's widget** is chosen as it was built. There is one station, and a row that opens a list of one leads nowhere.

## Consequences

- **Good:** nothing is open with the designer.
- **Cost:** «مجموعاتي» becomes studies, so what people have kept moves to a new form. It is tested from every version handed out, and nothing of it may be lost.
- **Cost:** the search grows five new kinds of question. Each is proven over the whole Quran by a second count that shares no code with the first ([search.md](../testing/search.md)).
- **Risk:** the leave for the roots' data may not come. The places and the shapes of a word do not need it; its root does.

## More information

- `design/v10/DESIGN-ANSWERS-v10.md`, "Round 6: answers"; `design/v10/STUDY.md`.
- [ADR 0063](0063-design-v10-rounds-4-and-5.md), the package before this one; [ADR 0066](0066-each-widget-is-as-its-person-wants-it.md), the widgets.
