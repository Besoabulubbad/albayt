# 0068 — The app sets the phone's wallpaper, and draws it itself

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner, who asked for wallpapers that go with the widgets and agreed to the designer's answer ("Yes go on", ADR 0067); the designer (P1 to P4); how it is made is engineering's (Claude)
- **Tags:** android, ios, wallpapers, widgets, permissions, privacy
- **Extends:** [0066](0066-each-widget-is-as-its-person-wants-it.md), [0067](0067-round-6-study-wallpapers-and-clips.md)

## Context and problem statement

The widgets have their own colours, and on the owner's phone they stood over a picture that had nothing to do with them. Round 6 draws twenty wallpapers on the widgets' own four grounds. They must fit any screen, be set from inside the app, and colour the widgets with them.

## Decision drivers

- One ground with the widgets, to the last digit, or a widget shows as a patch.
- Any shape of screen: a phone, a folded one and its inside, a tablet.
- As little asked of the phone, and as little added to the download, as can be.
- The person's own wallpaper is changed only by their press, and only where they said.

## Considered options

1. The designer's twenty PNG files in the app.
2. The designer's SVG files, drawn by a library.
3. Drawn by our own code, from the SVG files' numbers.

## Decision outcome

**Option 3.** `WallpaperPainter` in `:core:designsystem` gives a wallpaper row by row, at whatever size the phone has, in code both phones share. The files are fitted to one shape of screen and would be cut or stretched on another; they would add to every download; and light that thins out over a dark ground shows steps in eight bits, which the painter breaks up as it draws. A test holds each of the twenty to the designer's own file.

- **`PhoneWallpaper` in `:core:platform`** is the one way to the phone: how large its screen is, set this picture there, is that one still up, save it among the person's pictures.
- **Android asks for `SET_WALLPAPER`.** It is granted with the app and is asked of nobody, and it lets the app change the wallpaper, not see the person's own. The app never asks to read it.
- **A phone that lets no app change its wallpaper** (one kept by a company or a school, and every iPhone) gets «احفظها في الصور». Android 10 and later needs no permission for it. Earlier, where it would need one, the phone's own wallpaper is set or the failure is said.
- **The iPhone asks for leave to add a picture, and only to add** (`NSPhotoLibraryAddUsageDescription`): the app cannot see one.
- **What is kept:** which wallpaper was put up, where, and the phone's number for it, in the app's preferences on the phone. The number tells whether it is still up, without looking at the picture.
- **The widgets are coloured by `WidgetsOutside`,** which the app's shell gives to `:feature:account`; that module knows neither the widgets nor Android.

### Consequences

- **Good:** the same picture on every screen, sharp, with nothing added to the download but the code.
- **Good:** no library, and no permission anybody is asked for on Android.
- **Bad:** a change of a drawing is a change of code. The test against the designer's file says when the two part.
- **Bad:** a fold opened after the wallpaper was set shows what the phone makes of it, until it is set again there.

## How it is proven

- `WallpaperPainterTest`: each of the twenty beside the designer's file, the quiet upper part on six shapes of screen, and the grounds the widgets' own.
- `AndroidPhoneWallpaperTest`, `WallpapersViewModelTest`, `HomeWidgetsTest`, `WidgetSettingsTest`, and the pictures of every state.
- On the emulator, 1 January 2027: «الباب ، داكن» set on the home screen with قُرآن's widget, which took its colour; the shelf marked it.
- **Not tried yet:** a real phone, a phone kept by a company, an iPhone.

## Links

- Frames P1 to P4, G8 and A3b in `design/v10/`; [what is where](../specs/screens/account.md), [the widgets](../specs/screens/outside.md)
