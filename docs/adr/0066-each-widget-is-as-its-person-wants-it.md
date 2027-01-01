# 0066 — Each widget is drawn for its exact room, and as its person wants it

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner, who asked for larger words, a smaller play button, a way from the radio's widget to its reciter, the new moon, the daily reading, and a widget's own colour and transparency; the rest is engineering's (Claude)
- **Tags:** android, widgets, design system, battery, privacy
- **Amends:** [0065](0065-widgets-in-the-apps-own-letters.md): a few forms become one drawing for each room, and the moon's widget has a moment of its own every half hour while the moon is up. The rest of it stands

## Context and problem statement

On the owner's phone the widgets looked poor and their words small. That phone's home screen lays a widget out in about 400 by 206 dp and then shows it at some 78 percent of its size; and ours chose among a few forms, each drawn at the board's size, so the room left over stayed empty. The owner also asked that a widget be made one's own.

## Decision drivers

- Words that are read at arm's length, on any maker's home screen.
- A press that does what is expected: the radio's page was hard to open beside a large play button.
- A phone with no widget of ours still pays nothing.
- What a person sets stays on the phone.

## Decision outcome

- **One drawing for each room.** Android 12 and later says the exact rooms a widget stands in, and is handed a drawing for each; an earlier phone is handed one for its least width and most height. `WidgetScale` grows the parts (0.8 to 1.3 of the board's) and the words with the room.
- **A widget's look is its own:** a ground's colour, how clear it is, and the size of its words (`WidgetLook`), with one thing that can be hidden. It is kept by the widget's number in the app's preferences (`WidgetChoices`), forgotten when the widget leaves, and carried over when Android gives it another number.
- **A settings page of one window** (`WidgetSettingsActivity`), declared as the widget's own settings. Android opens it from the home screen in the app's name, so it is not exported. It is optional: a widget is placed without a question. It shows the same drawing the home screen gets, over the phone's wallpaper, and takes no press on it.
- **The colours are resources,** so a widget that follows the phone turns dark with no drawing from us, and one that follows the wallpaper uses the system's own palette (Android 12).
- **The dial is drawn in layers,** each of one colour. Its button alone plays.
- **The moon's sky is a picture** made by the code that draws the Moon page. It is held to under a third of a screen's pixels, far inside what Android lets a widget carry.
- **The moon is drawn again every half hour while it is up.** In that time it turns by a few degrees. The alarm is still of the kind that wakes no phone, and there is none while the moon is down.

### Left out

- **A live compass on the moon's widget.** A widget is a picture the home screen holds: a needle that follows the phone would need the app awake behind it, reading the sensor and sending pictures many times a second. The app's own page has it. The owner asked about it, and left it out.
- **Any colour at all** in place of a few. Each ground offered is held to a contrast of 4.5 for its words.

### Consequences

- **Good:** the words are as large as the room lets them be, on every home screen.
- **Good:** no new library and no new permission.
- **Bad:** with a clear ground the words stand on the person's own picture, and no test can promise they are read. The settings show it as it will be before it is kept. Eased on 1 January 2027 (round 6): the pieces keep six tenths of their ground, and words on the ground itself take the colour the phone gives its own labels, from 60 up.
- **Bad:** before Android 12 a home screen has no way to the settings of a widget already placed but the radio's gear. The others take theirs when they are placed.

## How it is proven

- `WidgetPicturesTest`: each widget in seven rooms from 110 by 110 to 400 by 206 and 324 by 338; each ground; clear by 40, 60 and 100; the largest words; an older phone; the contrast of each ground.
- `HomeWidgetsTest`: each widget has its own choice, kept, forgotten and carried over; the day's reading; the moon's half hour.
- `WidgetSettingsTest`: what each widget offers, and that the least phone at twice the text reaches everything.
- On the emulator, 1 January 2027: the three placed, the gear, a colour, the largest words, a clear ground, the dial's ring and the button, the day's card, the moon's settings by a long press.
- **Not tried yet:** a real phone, another maker's home screen, TalkBack.
