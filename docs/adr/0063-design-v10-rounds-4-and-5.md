# 0063 — Design v10's rounds 4 and 5: the package of 30 December, what the app takes from it, and what it keeps

- **Status:** accepted
- **Date:** 2026-12-31
- **Deciders:** the owner (who carried round 5 to the designer and brought the answers back), the designer, engineering
- **Tags:** design, theme, live, chat, daily reading, accessibility

## Context and problem statement

On 30 December the owner asked for "a file for the designer for everything we did that we don't have screen for it", and said of the chat's reply that it "is not nice and obvious and hard. It should be long press". The file was round 5. With it went round 4's ten points, never sent before. The designer answered both the same night, and the owner put the package in front of engineering with "the designer files in the downloads, please take a look".

The package is `design/v10/` now. This record says what follows from it.

## Decision drivers

- The documents are the source of truth, and the design is the UI: what is drawn is built, and what was built before it was drawn gives way.
- The owner's own words win over the design: a thing the owner said is not undone by a drawing.
- A value comes from the token file by name.
- Nothing waits: where the designer left a choice to the owner, the drawn pick is built.

## Decision outcome

**The package is adopted whole.** `docs/design-requests.md` lists, at its head, what the answers change that the app does not do yet; a line leaves that list in the change that builds it. The order is the owner's order of the day before: «تلاوة اليوم» first, then the chat's reply, then the rest of the live's page, then round 4.

### What arrives with the package itself

- **The token file.** `type.clock`; `measure.avatarMini`, `alarmButton`, `sunDisc`, `voiceRing`, `voiceBar`, `voiceBarRest`; `chat.answeredShownMs`, `answeredFadeMs`, `namesShown`, `namesOffered`, `namesInMessage`; `live.voiceBeatMs`. All are inside groups the generator already reads, so they are generated with no change to it. A number of ours that one of them now names is taken from the file when its screen is rebuilt.
- **The launcher icon and the splash mark** are redrawn inside the circle Android keeps safe from every mask (round 4, point 5). The app's copies are the design's files, as a test already requires.
- **Three marks of the sun** (`sun-dawn`, `sun-morning`, `sun-evening`) and six icons from Lucide (`reply`, `thumbs-up`, `thumbs-down`, `message-square-off`, `alarm-clock`, `volume-2`) are named in `ICONS.md`; each enters the app with the screen that shows it.

### Where the app keeps its own

- **«الصباح» stays twenty minutes after sunrise** (ADR 0062). The board's example assumes fifteen, and the designer says the number is engineering's.
- **The Mushaf's light paper stays the owner's cream, `#F8F3E7`.** The package's `mushafPage.light.paper` is still the paler one; the owner's word of 30 December stands until a package takes it.
- **A recitation's «إشعار» is heard,** on a channel of the phone's default importance, as found on the emulator on 30 December. The board agrees: "no sound of its own beyond the phone's notification sound".

### The eight choices left to the owner

The designer drew each with a pick "so nothing waits". The app is built to the pick; none of them is recorded as the owner's decision until the owner says so.

1. A long press and the ⋮ both open a message's menu.
2. How many said «لم يعجبني» is shown to those who run the live alone.
3. One hizb at each recitation, and «اقرأ من الحزب ٤ الآن» when one is done.
4. The line that tied the day's hizb to the live is gone.
5. The reading's settings are «أوقات التلاوة».
6. All three recitations begin as «إشعار».
7. The alarm's page is always dark.
8. The main page's pair stands a little above the middle.

## Consequences

- **Good:** every screen the owner asked about has a drawing, and the reply the owner found hard is replaced by the one drawn for it.
- **Good:** nothing is open with the designer.
- **Cost:** three places built days ago are built again: the chat's rows and menu, «في البث», and «تلاوة اليوم» whole. Their pictures are recorded again and looked at.
- **Risk:** the designer did not read every entry of "Decided, not asked" in full. An entry he did not name stays as built and stays listed there.

## More information

- `design/v10/DESIGN-ANSWERS-v10.md`: "Round 5: answers", "Round 4: answers", "What engineering decided without asking", "Still open".
- `design/v10/TEST-REPORT.md`: what the designer tested on the board in this round.
- [ADR 0042](0042-design-v10-final-package.md), the package before this one; [ADR 0062](0062-the-daily-reading-three-times-a-day-with-an-alarm.md), «تلاوة اليوم».
