# 0065 — The widgets are plain Android views, their words drawn in the app's own font, kept true by events

- **Status:** accepted, amended by [0066](0066-each-widget-is-as-its-person-wants-it.md) (engineering's; the owner asked for the widgets on 31 December 2026)
- **Date:** 2026-12-31
- **Deciders:** engineering (Claude); the owner reads it
- **Tags:** android, widgets, design system, battery, privacy
- **Builds on:** [0036](0036-design-v10-final.md) (the design), [0052](0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md) (what is on air is worked out on the phone)

## Context and problem statement

Design v10 draws three widgets for the home screen (G1, G2; design answers, point 28): قُرآن, the radio and the moon. The home screen draws a widget, not the app: the app hands it a description (`RemoteViews`) and the home screen's own process puts it on the glass. Three questions follow. What are they written with? How do they keep the app's own letters? What tells them that what they say is no longer so?

## Decision drivers

- The design is the UI: IBM Plex Sans Arabic, the board's sizes and colours, light and dark.
- What a widget says must be true. A radio that names a surah which ended an hour ago is worse than one that names none.
- No timer (the board: "Widgets refresh on events, not on a timer"), and no phone woken for a picture nobody is looking at.
- A phone whose home screen has no widget of ours pays nothing.
- A screen reader hears each word and each door.

## Options considered

1. **Jetpack Glance**, Google's library for writing widgets the way Compose is written.
2. **`RemoteViews` with text views,** in the phone's own font.
3. **`RemoteViews` with our words drawn as pictures** in the app's font.

## Decision outcome

**Chosen: option 3,** inside `:core:designsystem` with the rest of the drawing.

- **A word is a picture of its shape alone** (`WidgetWords`, an `ALPHA_8` bitmap). The layout gives it its colour from the design's palettes, so the phone's change to dark needs no drawing from us. The word itself is given to the screen reader as the picture's description.
- **Text follows the phone's text size up to 1.3.** A widget's room is fixed. A word that would grow past its room is drawn as large as the room lets it, never under the board's size, and only then cut.
- **Each widget has a few forms, by the room it was given** (`WidgetForms`). Android 12 and later is handed all of them and chooses; an earlier phone is handed the one that fits.
- **Kept true by events** (`HomeWidgets`, in `:app:shared`). While the app's process lives, a widget is drawn again when what it says changes: the radio's state, the city, how the month is counted, the last searches. It is drawn too when it is placed or resized, when the clock or the time zone is changed by hand, and after the app's own update. `updatePeriodMillis` is 0.
- **One alarm for what changes with the clock.** Each widget that needs it waits for its next moment and no other: the next surah on air, moonrise, moonset, sunset, the end of «اليوم». The alarm is of the kind that wakes no phone (`RTC`). Where the person gave the leave for exact alarms (ADR 0062) it comes on the minute; else within ten minutes, the least window Android grants. No leave is asked for the widgets' sake.
- **A widget that is not on the home screen costs nothing:** nothing is read, followed or set.
- **The dial plays with the app closed.** The press reaches the app as a foreground broadcast, which holds until the sound has come or has failed, eight seconds at most. A press does what the dial *showed*: a widget left showing a sound whose process has ended is put right by a press, and does not begin one.

### Consequences

- **Good:** the home screen has the app's own letters, exactly as they are in the app, and a picture test holds each form to the pixel.
- **Good:** no new library.
- **Bad:** a word that changes is a picture made and sent again. They are small, and sent on events only.
- **Bad:** layouts in XML and colours in resources, beside the app's Compose. `WidgetPicturesTest` holds the colours to the generated palettes, so the two cannot part.
- **Bad:** without the leave for exact alarms the radio's widget can name the surah before for up to ten minutes. The sound itself is never wrong, and a press draws the widget again.
- **The iPhone's widgets** are written in SwiftUI in their own extension and come with the iPhone's turn. What they say (`LastSearches`, `GetOnAirNow`, `GetMoonChange`, `moonOutside`) is shared code already.

## How it is proven

- `WidgetPicturesTest` (`:core:designsystem`): every form at the board's size and at the least it is given, light, dark and at the largest text; read from the right; every part has its words and every door answers a press.
- `HomeWidgetsTest` (`:app:shared`), over the app's real graph, Quran and sky: what each says, that it says it anew when that changes, the one moment each waits for, and that a widget nobody placed costs nothing.
- `WidgetDoorsTest`: each door opens its own place, and is counted without a word of what was searched for or read.
- `LastSearchesTest`: the day of each search is the phone's own.
- On the emulator, 31 December 2026: every door pressed from the home screen; the radio begun and stopped with the app closed, and with no network; dark mode, the largest text, each widget resized, a city chosen, the clock moved a day on and back, the app updated under them.
- **Not tried yet:** a real phone, another maker's home screen, TalkBack.

## Pros and cons of the options

### Option 1, Glance

- Good: written like the rest of the UI.
- Bad: it cannot use a font the app brings ("custom fonts in apps aren't supported"), so our words would have to be pictures there too. It does not share a component with Compose, so nothing of the design system would be reused.
- Bad: one more library, with its own way to stay awake while it draws.

### Option 2, the phone's font

- Good: the least work.
- Bad: not the design. Each maker's Arabic font has its own heights and widths, and the board's rooms are measured for ours.

## Links

- Android: [Glance, build UI](https://developer.android.com/develop/ui/compose/glance/build-ui), [Advanced widgets](https://developer.android.com/develop/ui/views/appwidgets/advanced), [Flexible widget layouts](https://developer.android.com/develop/ui/views/appwidgets/layouts) (read on 31 December 2026).
- [The page of what stands outside the app](../specs/screens/outside.md)
