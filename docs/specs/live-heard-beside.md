# A live heard beside the rest of the app

*Written 28 December 2026, engineering's, before it was built. Built since, the same day: the card on ذِكر ([dhikr.md](screens/dhikr.md), "ذِكر's live part"), the way between it and the live's page, and the dock. Still to come: what is outside the app, and «الصوت مكتوم» with it. Each part says so on its page's own spec once it is there.*

The board: W2d (ذِكر, listening without entering), W2e (elsewhere in the app), L7 (outside the app). The answers: point 1, "One dock, one sound", and point 15. The rules: [live-rules.md](live-rules.md), "A phone listening from the card". The last piece of version 11 of [the map](stage-5-map.md).

## What a person gets

- **«استمع» on ذِكر plays the live where they are.** No wheel, no chat, no hand. They read, look at the moon, leave the app or turn the screen off, and it goes on.
- **«افتح البث» opens its page, and Back returns, without a gap in the sound.**
- **One control for it, wherever they are:** the card on ذِكر, the dock on the main page, the phone's own player outside the app.

They count as a listener, as somebody inside does. They are not on the stage and cannot ask to be.

## One rule under all of it

**A live is heard in one of two ways: inside, which is its page, or beside, which is everywhere else.** It is one connection to the service that changes its way (`Way.Inside`, `Way.Card`) and one sound that does not notice. Nothing outside the live's page and one holder for the app, called *the live beside* here, asks a live anything.

## The card on ذِكر (W2d)

In a build with a sound for a live. In one without it the card is as it is today.

| The sound on this phone | The card's line | The outlined button | The main one | Under them |
|---|---|---|---|---|
| not asked for | what was announced, as today | «استمع» | «ادخل البث» | |
| on its way | «جارٍ وصل الصوت» | «أوقف» | «افتح البث» | |
| heard, and he recites | «تستمع الآن ، البقرة ١٥٢», with the four bars of a sound; with no place, «تستمع الآن» | «أوقف» | «افتح البث» | |
| heard, in a break | «تستمع الآن ، استراحة», with the bars | «أوقف» | «افتح البث» | |
| the reciter is away | «انقطع اتصال القارئ ، ننتظر عودته» | «أوقف» | «افتح البث» | |
| this phone's connection dropped | «انقطع الاتصال ، نعيد المحاولة.» | «أوقف» | «افتح البث» | |
| silenced from outside the app (with L7, below) | «الصوت مكتوم» | «أعد الصوت» | «افتح البث» | |
| failed, or not back after thirty seconds | what was announced | «أعد المحاولة» | «ادخل البث» | «تعذّر وصل الصوت ، » and the cause's own line |
| the voice server closed the room | what was announced | «أعد المحاولة» | «ادخل البث» | «توقّف صوت البث.» |
| heard on another phone of theirs | what was announced | «استمع» | «ادخل البث» | «يُسمع هذا البث من هاتف آخر لك.» |
| the phone may not reach the devices of its network | what was announced; the sheet of the live's page first | «اسمح» | «ادخل البث» | put off or refused: «لا يصل صوت البث إلا بإذن «الأجهزة المجاورة» في هاتفك.» |
| removed from this live | what was announced | none | none | «أُخرجت من هذا البث» |

- **The place is the one the service sent,** a person's or the reciter's own, and never one that was found by the phone. It is an address and no verse.
- **A button keeps its place under the finger.** The card keeps the room of the tallest line it may have. Why a live is not heard comes under the buttons, not in the line's place, and a screen reader says it by itself; no other line of the card is said by itself, since it would be spoken over the recitation.
- **The sheet about the phone's network is for a press on this page.** A live that was asked for elsewhere says it there.
- **«ادخل البث» and not «انضم للبث»,** which the board writes. The owner's rule of 27 December 2026: to join is to ask for one of the nine places. The live's page asks for that with «اطلب الانضمام», so the way in cannot be called by the same word.

## The dock (W2e)

- **Where** ([ADR 0051](../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)): the main page; «مواعيد البث»; the radio's own page, with its settings; and the reader, which draws it itself in the slot of its player bar, as it draws the radio's. A person who hears a live with their own Mushaf open is who this is for. Not on ذِكر, whose card has the control, nor on the live's page or the reciter's.
- **What:** the radio's frame (`OnAirDock`). The live's title («البث المباشر» until it is known); under it the dot and «مباشر ، تلاوة ، البقرة ١٥٢», «مباشر ، تلاوة», «مباشر ، استراحة», or without the dot «انقطع اتصال القارئ», «جارٍ وصل الصوت», «انقطع الاتصال ، نعيد المحاولة.», «الصوت مكتوم».
- **Its one control, at its end,** as the radio's: the square, «أوقف البث». W2e draws the square at the dock's start and a chevron at its end; what ends the sound is at the end of every dock (ADR 0051), so that a hand finds it in one place whichever sound plays. While silenced it is «أعد الصوت» in the same place, since a person who comes back to a silent live wants to hear it.
- **A press on the words** opens the live's page. **It goes** when the live ends, when it is stopped, and when it fails; the card on ذِكر then says why. **In the reader a sound that stopped by itself is also said,** in the line at the page's foot: «توقّف صوت البث.» Whoever reads does not see a dock go. One that the reciter ended, or the person, is not said.
- **The reader is the person's own page.** The ayah that is recited is neither lit on it nor turned to, as the radio's is: that is what the live's own page is for, with its wheel, and somebody who reads beside a live may be reading elsewhere.

## Back from the live's page

| What there is as it closes | What follows |
|---|---|
| The live is heard, or on its way, or returning | It goes on beside. Whatever microphone of theirs was open is closed first |
| They have a seat on the stage | Back asks, with the seat's own sheet: «تغادر المنصة؟». Yes: down from the stage, and heard beside. A seat is one of nine, and is not lost to a press by mistake |
| Their hand is up | It goes on beside, and the hand is let go, as it is today |
| Words typed and not sent | They wait in the chat's field, as today |
| The live is not heard: failed, stopped, over, removed, no sound in this build | They leave it, as today |

Every other sound of the app goes on after its page, so this one does too. The way to leave wholly is one press more, and it is under the finger: «أوقف» on the card, or the dock's square.

## Outside the app (L7)

- **The phone's own player** in the shade and on the lock screen, one at a time with the radio and the recitation. Title: the live's. Line: as the dock's.
- **Two buttons: «اكتم الصوت», then «أعد الصوت»; and «غادر».**
  - **Silenced,** nothing is heard on this phone, and the person is still in the live and counted. It lasts until they give the sound back, here or in the app, or leave. The live's page says it at its foot, in the card's own words: «الصوت مكتوم», with «أعد الصوت».
  - **«غادر»** leaves the live. A live's page that stood open closes.
- **The button of a headset or a car** silences and gives back. It never leaves a live.
- **A headset pulled out** silences it: a live does not come out of the phone's own speaker by itself. **A call** silences it while it lasts, and gives back what it silenced; never what the person had silenced. Another app's sound that stays silences it; a direction read aloud only lowers it.
- **The reciter's own** says the live's title and «ميكروفونك مفتوح» or «ميكروفونك مغلق», with no button. A press on a lock screen must not take a reciter off the air.
- **The app swiped away** is silent within a second and leaves the live. Whoever else is in it sees them gone within three.

## One sound

As on the live's page: «استمع» stops a recitation or the radio, stopped and not paused, and nothing it stopped comes back by itself. When a recitation or the radio is started while a live is heard beside, the live is **left**: a person who hears something else is not a listener, and is not counted as one. (On the live's page they stay in it, as today, because they are looking at it.)

## How it is built

- **`LiveSound` with its state and `VoiceLiveSound` move from `:feature:live` to `:core:domain`,** where the radio and the recitation have theirs. Three places ask them now, and no feature knows another (ADR 0011).
- **The live beside** is one for the app, in `:core:domain`, over `Lives`, `LiveSound` and `Schedule`. It says one state, whole: none, or which live, its title, its phase, its place, how this phone is linked to it, and its sound. It is asked four things: listen, stop, *the page takes it*, *the page gives it*. `LiveLeaving` becomes part of it.
- **Who asks the service.** Beside, it alone. Inside, the page. Between the two, one after the other and never both: a page that opens asks for `Inside` only once what the holder asked is answered, and the other way round. *The case to hold by a test:* Back and «استمع», or «افتح البث» and Back, pressed within a tenth of a second; the last press is what stands.
- **To go beside is to change the way and not to leave and enter.** An answer that does not come leaves the phone inside as the service knows it, which is a listener all the same; the next asking says it again.
- **`Voice` learns to be silent:** `silence(on)`, and the state says so. Nothing is played; the room is not left. It ends with the room.
- **`VoiceService` is told what to show,** a title, a line, and which buttons, by a port of `:core:voice`. The module still knows no live and no place. On Android it is a media session of its own, active only while a live is heard, so the phone never shows two.
- **The dock** has its lines in `dockShowsOn(Sound.Live, …)`, one for each page: the shell's `SoundDock` draws it, and the reader's `LiveDock` on the Mushaf page.

## Decided, not asked

That Back goes on beside; that a seat asks first; «ادخل البث»; the dock in the reader, with nothing lit there; the square at the dock's end; what each of the phone's own events does to the sound; the reciter's notice without buttons; that starting another sound beside leaves the live. With their reasons in [design-requests.md](../design-requests.md), "Listening to a live without entering".

## Not in it

The iPhone's side (kept for later by the owner); any count of it, until the tracking plan has the live's events; the place found by the program that hears the reciter (ADR 0060); a visitor, whom the real service sends no live today.

## How it is proven

**The bars,** each measured on the drive with two sides, and later on two phones:

| | Bar |
|---|---|
| From «استمع» to the first sound | Under 3 seconds |
| «افتح البث» and Back, twenty times in a row | No gap: every tenth of a second of the sound is there |
| «أوقف», «اكتم الصوت», «غادر» to silence | Under 0.3 seconds |
| The count the reciter sees, after «استمع» and after «أوقف» | Right within the time it follows today; never the same person twice |

- **By tests:** every row of the two tables, on the page as it is laid out and read, also at 320 dp at the largest text; the holder over the stand-in's real rules, with each way in and out and the quick presses above; one sound, in every order of the three; the dock on every page; the notice for each state, for whoever listens and for the reciter; what a call, a pulled headset and another app do.
- **By a journey in the real shell:** ذِكر, «استمع», the main page, the dock's words, the live's page, Back, the reader, the dock's square.
- **Coming and going** ([testing/live.md](../testing/live.md#coming-and-going)) gets its rows for a person who listens beside: the network gone for 5, 20 and 120 seconds, the screen off for ten minutes, another app in front, the app swiped away, the reciter gone and back, and the live's end with the app in the background.
- **Pictures** of the card, the dock and the page's foot in every state, in light and dark at 100, 130 and 200%.
- *Only phones show:* the lock screen, a headset, a car, a call.
