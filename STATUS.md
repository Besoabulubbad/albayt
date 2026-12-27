# Where the work stands

**Updated 27 December 2026.** This page says what is being done now, what comes next, and what is left. It is changed with every version ([the working rhythm](docs/guides/working-rhythm.md)), so it is never more than one version behind. Why and in what order is in [the plan](docs/plan.md).

البيت is being built to its final version, design v10: قُرآن as a place to read and research, ذِكر with a Quran radio and one live room, the moon and حسابي, for Android and iPhone together.

## Now

**Version 0.19.1 is the newest version, for everyone** (27 December 2026; the owner: "yes let's send the new version when we are done"; 0.19.0 was tried and not offered, 0.19.1 holds it all). Before it was offered it updated itself on both of his phones: the one with Android 17 was open again by itself in three tenths of a second; the one with Android 16 stayed closed, its notice came 1.7 seconds later, and a press on it opened the app. One grave fault mended, an update that brings the app back, and what an owner sets:

- **A page of the Quran could be drawn in letters of no verse.** A person who read, searched from the page, and came back found the pages they had read in the phone's own font; so did one who read on for some thirty pages and turned back. The page fonts are kept ready for the newest pages only, and the file of an older page was deleted while a page still drew with it. It is in every version from 0.13.0 on. It was found on 27 December while the live's page was being mended, and the owner had met it: "I seen a page like that, in the app in other places, like searching and jumping to other verses." The steps are kept as a drive (`tooling/flows/long-sitting.yaml`): on 0.18.0 every page is wrong, on this version every page is right. Now a font that was given out stays for as long as the app runs, and a page whose font cannot be read is never drawn with its codes ([reader.md](docs/specs/screens/reader.md), "The page's letters"; [testing/quran.md](docs/testing/quran.md)).
- **After its update the app comes back, or says how** (the owner, of his two phones: "one of them close the app the other dose not. it's unpredictabhle"). Android ends every app it updates; Android 17 opens it again, and 10 to 16 leave it closed. There the notice that the update is done now comes up over the screen, without a sound, and the app says before it closes which of the two it will be. On Android 8 and 9 it opens itself. **A phone on Android 9 could never update itself** (every file was refused); from this version it can, after one update by hand.
- **What an owner sets** (0.18.0 had only the accounts and the record): what is open and for whom, with a switch for each person; the subjects a question is asked under; the announcement line, shown at the top of ذِكر to whoever is signed in; the stations; and the record's lines of parts. A role given or taken is said on the main page until «تمّ».
- **A disabled button says its words to a screen reader,** in every page: it did not.

**Behind it, in the project's Firebase** (27 December, with the owner's yes to the first four): the rule for the voice's program, its three secrets, the functions `voicePass` and `voiceProgram`, the leave to sign; and `account`, `house` and `tick` deployed again. No published version uses the voice's.

**Not verified, and only phones can:** the owner's new pages on the real service; and what 0.18.0 lists below.

**The first real live was held on 27 December,** between two of the owner's phones on his Wi-Fi, from «ابدأ البث» to its end, with a build made for his house: "voice was amazing, not late fast" ([what it showed](docs/research/voice-server.md#the-first-real-live-27-december-2026)). No published version has a live in it yet. What he asked for after it is being built: the Quran page never drawn before its font, a wheel that rolls with the finger, his microphone his to close and open, and a speaker who moves with the voice.

Before it, the same day, **version 0.18.0** (the owner, going to sleep: "I want to see a build when I wake up. Screens and rules of course."). For a signed-in person on early versions, ذِكر's live part is real:

- **The lives' schedule is the service's** (ADR 0054, amended). ذِكر shows the next live and the week's, on the phone's own clock; the schedule is asked again when the page comes on screen and with each minute.
- **«ذكّرني»** is kept with the account, and the phone is sent a notice ten minutes before the live's hour and again when it begins. The notice names the live and its reciter and no ayah. Where the phone does not let the app notify, the page asks first and says plainly when a reminder is kept but cannot reach this phone.
- **«بث جديد»: a «قارئ» and an owner set a live** from a line on ذِكر: what is recited (a hizb, a juz or a surah), a title, the day and hour on their own clock, and whether it repeats. They change it and cancel it. A button that is held repeats, so the last surah is seconds away. With «أيام محددة» the live's own day is always one of its days (engineering's ruling).
- **Nothing begins a live yet.** The page says so in one line: beginning one comes with its sound.
- **«ما نحفظه عنك» and [the public page](https://besoabulubbad.github.io/albayt/privacy/)** say what a reminder and a live that was set keep, and when each is deleted. The schedule is kept where only the service reads it; a person who is not signed in is sent nothing and sees no schedule.

**Behind it, in the project's Firebase:** the functions `account`, `house` and `tick` were deployed again (27 December); the database's rules and index did not change.

**Not verified, and only phones can:** a reminder arriving on a real phone; «بث جديد» on the real service (it was driven on an emulator over the stand-in, and against the emulator suite); and what 0.17.0 lists below.

**Not in the app, the same night:** the owner tried the voice server with his own phone and accepted its library for the app ([ADR 0058](docs/adr/0058-the-voice-server-and-its-library.md)); the first voice is for phones on his Wi-Fi ([ADR 0059](docs/adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The voice module, the tracking rules and the listener's page are being built.

Everyone was on 0.14.1 until 27 December 2026, so 0.19.1 brings them everything since, the live excepted: no published version has one.


**Version 0.14.1 was the newest version for everyone until 27 December** (0.14.0 with one mend, below) (26 December 2026; the owner: "Next release make it for everyone"). What a person sees:

- **The radio in the Mushaf** (the owner: "ayah on air lit in the reader"). With the radio playing, «افتح السورة التي تُتلى» opens the Mushaf with the ayah on air lit and the page turning with it, as it does for a recitation; the radio's bar sits where the player bar is. Nothing is lit while the radio's place is not known. «استمع» on an ayah starts a recitation, which stops the radio.
- **The radio's settings** (the owner: "Radio you can do settings"). A gear on the radio's page opens «إعدادات الإذاعة»: the sleep timer in one place, and «شغّلها عند فتح ذِكر». Two switches the design draws are not there because nothing would make them true yet: a lower quality on mobile data (the source has one file a surah), and the lock screen's switch (Android's own notification decides it).
- **الإعدادات is a short list** (the owner: "settings looks crowded. Let's rethink it ... you do it"). Four rows, each saying the present choice and opening a page of its own: «المظهر», «عرض الآيات وأسماء السور», «القمر», «الإذاعة»; the privacy row and the update are where they were. A place's settings also open from the place: the verses' form from قُرآن's menu, the month's count from the month's page, the radio's from its gear.

**Version 0.14.1 is the newest early version** (26 December 2026): one mend. With 0.14.0 on the owner's phone the radio played, its bar showed on the Mushaf page, and no ayah was lit. The light waited for two things a real phone does not always have: a clock that a server had corrected since the app was opened, and a sound within two seconds of the air. It now lights the ayah the phone is sounding, whenever sound is heard. **It could not be reproduced on the emulator,** where 0.14.0 lit the ayah on a first use and on a later one; so it was confirmed only when the owner saw it lit on his own phone, which he did on 26 December ("Yes it lights"). It goes to everyone on his word.

**Not verified for this version:** a real phone; the radio heard, and the lit ayah watched against the sound (every test runs over a sound that makes no noise); the iPhone beyond compiling (its pictures of the changed pages wait for the weekly check); TalkBack.

**Not in the app, the same days:** how the work is done was measured and changed ([the working rhythm](docs/guides/working-rhythm.md), "As far as the change reaches"); the live is mapped and its first decisions are made ([ADR 0054](docs/adr/0054-accounts-roles-and-live-reminders-on-firebase.md)): accounts, roles and the live's reminders in Firebase, sign-in by Google and Apple, the voice server on the owner's Mac, and a full request, with a conversation, to become a reciter.

**Earlier versions and stages:** [CHANGELOG.md](CHANGELOG.md) holds what each version brought, back to the first, and the dated list of what was done. This page keeps only the newest version.

## Next, one version each

From 24 December 2026 the work goes out in versions, often, each holding what belongs together ([the working rhythm](docs/guides/working-rhythm.md), ADR 0043 as the owner amended it that day: "give me more with each release"). The order:

1. **What is left of قُرآن, «دراسة» and the radio,** piece by piece (the table below), in the order the owner gives.


The stages' maps say what each piece is: [stage 2](docs/specs/stage-2-map.md), [stage 3](docs/specs/stage-3-map.md), [stage 4](docs/specs/stage-4-map.md), [stage 5](docs/specs/stage-5-map.md). What is left of each is in the table below.

## Owed

What a version left for a later one, by the working rhythm's rule (a screen's iPhone screenshots until the weekly check, its layout on a phone on its side until the version after).

- **From 0.11.0:** the page change felt on a real phone and by hand on the back gesture, on both platforms; a sleep timer run to its end on a phone with the screen off; an update from a published version over real bookmarks on a device (the proof runs on the host); picking an ayah for «استمع حتى», which waits for the ayah's own «المزيد»; a surah's name in the Mushaf's lettering outside the index, if the owner wants it there.
- **The app after its own update** (27 December, not in a version yet; [what it does](docs/specs/screens/shell.md)): it says before it closes whether this phone opens it again, and where it stays closed its notice comes up over the screen. Seen on emulators with Android 9, 13, 16 and 17. To see on the owner's two phones, with `tooling/release/follow-update.sh`: the notice over the screen of the Samsung with Android 16, and nothing over the app on the one with Android 17. Both say it only from the update after the one that brings it, since it is the old version that speaks before it closes.
- **The iPhone:** nothing is counted there yet, the moon's reminders are not built there, and the two new shapes of screen (on its side, the wide column) are not drawn in its pictures.
- **From 0.1.9 and 0.2.0:** TalkBack on the Moon pages; the pages looked at with the real engine far in the north and south of the equator.
- **From 0.3.0:** TalkBack on the two pages with large drawings, where each row of numbers and each bar is meant to be heard whole.
- **From the rules for sizes** (24 December, not in a version yet): the app turned on its side on a device, which no check here does, with the status bar, a camera cut-out and the keyboard as a phone has them; a real tablet; a top bar that scrolls away with its page on a short screen and comes back on the first pull down, which is not built; pictures on a phone on its side of the pages that have none yet (the index, the search, the downloads, حسابي, «عن البيت», the sources, «ما نحفظه عنك», the reader's sheets, the dock); the same pictures on the iPhone, where the two shapes are not drawn at all yet, and the 6 new iPhone pictures of the sheet with two answers.
- **From the last Moon version:** the reminders on the iPhone, which first needs its leave to notify (ADR 0045); a reminder seen arriving on a real phone at its own moment, days after it was set, and after a restart; the compass on a real phone, lying flat and held up, against a known direction; the iPhone compass run at all (it compiles); TalkBack on the ring's words and on the bells.
- **The picture check is exact on the recording Mac since 0.10.0;** on any other machine, and for the iPhone's pictures, it still lets half a percent pass. Before that: **the picture check let a small change pass** (half a percent of a picture's pixels, which is more than a changed line of words). Found on 24 December; until it is tightened, every change that could touch a picture is recorded, measured against the kept one and looked at.
- **From 0.7.0 (usage counts):** what leaves the phone read on the network, for any identifier of the device; a crash report seen arriving, with no words in it; the events seen in Firebase's own debug view in the console (they were read in the phone's log); usage counts on the iPhone; TalkBack on «ما نحفظه عنك» and the line; `permission_answer` and `screen_state` on the pages that do not send them yet; the line a person who holds a role sees, with accounts.

- Paid with the rules for sizes: the Moon pages on a phone on its side, owed since 0.1.9, 0.2.0 and 0.3.0. Each of the seven pages and tonight's two sheets is pictured in its column at 800 by 360, at 100, 130 and 200%, and on a tablet at 800 by 1140; the drawings keep the column's width and the pages scroll.
- Paid with 0.1.3: the iPhone screenshots of الإعدادات with the switch (42 changed, 6 new), and the scripted trial's step for Play Protect's scan, which ran with the 0.1.3 file.
- **The weekly iPhone check was run again on 25 December 2026, on the code of 0.12.0:** the iPhone app builds; 703 tests, and the only failures were five picture suites whose pictures had fallen behind or did not exist yet. They were recorded (456 new, 264 changed) and a sheet of them looked at: the shelf, a collection, the reading settings with the listening rows, the player bar, the radio's page. **It also found that the usage counts' iPhone tests had never been compiled:** three test names held a comma, which the iPhone's compiler refuses, so since 0.7.0 those ten tests ran on Android only. Renamed; they pass on the iPhone now. This pays the iPhone pictures owed from 0.10.0, 0.11.0 and 0.12.0.
- **The weekly iPhone check was run on 24 December 2026, on the code of 0.9.0:** the iPhone app builds; 435 tests, and the only failures were the six picture comparisons, whose pictures had fallen behind. They were recorded again and looked at: 132 new and 158 changed outside the Moon, and the Moon pages' 252, new. This pays what was owed since 0.1.4: the player bar, the Moon pages, the main page with the moon's light, الإعدادات, «ما نحفظه عنك», the line that says counting is on, and what the cleanup changed.

## What is left, stage by stage

| Stage | What | State |
|---|---|---|
| 0 | A clean start | Done |
| 1 | The theme and the main page | The theme, the main page, the icon, the whole Moon page (0.1.9 to 0.6.0) and the rules for sizes are in. The old design files and the code of what v10 ended have left |
| 1b | An app to hand out, with its whole update cycle | Done: version 0.14.0 is published for everyone (26 December 2026); early versions get each version as it is tried, are told of it at once, and say what it brings. Usage counts are in, on Android, and an install's counts are deleted when its switch is turned off |
| 2 | قُرآن: the index, search, the reader, listening, downloads, in the new look, every verse in its printed shape | Twelve of fifteen pieces are out (to 0.13.0). Left: the advanced search on its own page (Q7), what the search offers when nothing is found (E2), and picking the ayah for «استمع حتى». |
| 3 | «دراسة» and المرجعيات: words and roots, similar verses, notes, bookmarks, collections | The shelf, one collection and notes are out (0.12.0, 0.13.0). Left: the list of collections' own page (Q9), and all of «دراسة»: the words and their roots, a root's places, «المتشابهة», «ملاحظاتي» inside it, «الدراسة مباشرة», the lock. The roots' licence is an open question |
| 4 | ذِكر and the radio | The radio plays from one station, with its page, its card, its dock, its settings, Android's notification, and its ayah lit in the Mushaf (0.13.0, 0.14.0). Left: more stations (R2), the iPhone's player, and the stage's proof: the radio heard, and two phones side by side |
| 5 | The live: accounts and the owner's page, the listener, the reciter, the moderator, verse tracking | Accounts are real on Android (sign-in by Google on trial, the account, «احذف حسابي», 0.15.0); «إدارة البيت» O1 to O5 and the request to become a reciter are real (0.16.0); the rest of «إدارة البيت» is built over the same service (what is open and for whom, the question subjects, the announcement line on ذِكر) with the main page's line for a role given or taken, and waits for `house` to be deployed; the live's rules, the seam and its stand-in, and a person as drawn are built. The tracking's rules are built, by hand first, with the engine as an interface of events and no number set before the first trial ([what they are](docs/specs/tracking-rules.md)). The voice server was tried with the owner's own phone on 26 December ([what it showed](docs/research/voice-server.md#the-owners-hour-26-december-2026-what-it-showed)): joining and leave to speak hold on a real phone, and the owner accepted the library for the app with its own cleaning ([ADR 0058](docs/adr/0058-the-voice-server-and-its-library.md)); other phones are heard before anything stronger is tried. The first voice is for phones on the house's Wi-Fi, with the service's orders fetched by a program on the Mac ([ADR 0059](docs/adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The voice itself is built behind the seam on Android (`:core:voice`, with its foreground service; [realtime.md](docs/specs/realtime.md), "The voice") and proven on the emulator; only a build that is given the voice server's address carries the library, so no published build does. The listener's page of a live (entering, the wheel that follows the place, a break, the connection lost, the end) is built over the stand-in, and no published build has a live on air to enter; in a build that has the voice the live is heard from that page, with the screen off too, shown on the emulator and not yet on a phone ([what it does](docs/specs/screens/live.md)). The service's side of the voice is built and proven in the emulator with a voice server on this Mac: its orders, the program that carries them out ([realtime.md](docs/specs/realtime.md), "The service's orders to the voice server") and the pass for real; nothing of it is on the real project yet. A live itself is real on both sides since 27 December ([realtime.md](docs/specs/realtime.md), "A live, on Firebase"): begun, entered, followed, stopped for a break, ended and left, with drops and returns, proven in the emulator; nothing of it is on the real project yet. A reciter begins a live from ذِكر, recites from his Mushaf page, pauses and ends it, in a build that has the voice, proven over the stand-in and not yet over the real service or on a phone. Left: what an account holds beyond this (A2, A5, A6), Apple and the iPhone, listening from ذِكر's card with the live's dock, and everything else that stands on the voice (the rest of the reciter's page with the room and the questions, the moderator, the private room), tracking, and the three trials' written results |
| 6 | Widgets, shortcuts, notifications | Not started |
| 7 | Release: real hosting, the stores, a lawyer's reading of the usage-data decision, the checks on GitHub restored | Begun for Google Play (25 December): the owner opened the developer account, which is verifying his identity; the store build, the privacy policy and the store page are next. Nothing is uploaded |

Across the stages: **errors**, versions 3 to 10 of [the specification](docs/specs/errors.md) (listening held and taken up again when the connection is lost, saved data that is damaged or newer, each screen saying its cause); **the iPhone**, which builds and is pictured but does not count usage, remind, or play in the background yet; and **a real phone**, on which nothing of 0.5.0 to 0.13.0 has been verified by engineering.

Later, not in this version: the reciter's desktop console, the daily reading, ضِياء and فُرقان's content, TikTok, English.

## Waiting on

**The owner**

One list, the most pressing first. Each has what engineering would do, so several can be answered at once.

| What is yours to say or do | What engineering recommends | What waits for it |
|---|---|---|
| **Copy the signing key somewhere that survives this Mac** (the folder `albayt-signing` in the home folder, with its note) | Today. Without it no installed app can ever be updated again | Nothing waits; everything is lost if the Mac is |
| **Google Play: find at least 12 testers** once the account is verified (the exact rule is read from the console then) | Friends are enough; they need a Google account and an Android phone | The closed test, which must run before a public release |
| **A domain for the project, or none** | Decide before the first upload: the application id `app.albayt` can never change after it | The first store upload |
| **A lawyer reads** ADR 0039's risks (counting is on by default), and ADR 0053's contributor terms and `USING.md` | One reading for the three | The first store upload |
| **The live:** all nine decisions are answered (26 December; [ADR 0054](docs/adr/0054-accounts-roles-and-live-reminders-on-firebase.md)). Left for you: read the rewritten Arabic lines (`docs/design-requests.md`, "Three sets of words rewritten"), and your yes to each switch in the Google project (Authentication, Firestore, the rules and functions) when the accounts' trial reaches it | The lines stand as written unless you change them; things are switched on one at a time, each told to you first | The real sign-in |
| **Three Arabic lines:** the two new lines of «ما نحفظه عنك» and the main page's usage line, which now names «وتقارير الأعطال» | They stand as written unless you change them | Nothing |
| **«نزّل تلاوة …» left «المزيد»** when notes were built | Leave it out: «التنزيلات» holds it | Nothing |
| **When the next version goes to everyone** | 0.14.0 went on 26 December by your word. About once a week after that, the newest tried version; say the word for each | The promotion only |
| **Turn on «النسخ المبكرة»** on your phone (حسابي ← الإعدادات) | So you get every version without sending each to everyone | Nothing |
| **Try «استخدم موقعي التقريبي» on your phone** (القمر ← اختر مدينتك) | The emulator has no network location; a place that is found is held by tests alone | Knowing it works |
| **Connect your phone to this Mac once** (you allowed measuring page changes on it) | So the frames are measured where they matter | The speed bar of page changes |
| On GitHub: Settings → Emails → "Keep my email addresses private" | So merges stop showing a real mailbox | Nothing |
| The key file made on 24 December can be deleted in the Firebase console (Project settings, Service accounts) | It is not needed any more | Nothing |
| Later: the accounts of the other owners, and reciters for a test live (stage 5) | When the live's service is built | Stage 5 |

**The designer** (round 4, not sent yet)

- Where a person allows the update's notification
- The required update when its download stops
- The head's line before a city is chosen
- The player while it loads
- The launcher icon's mark inside the safe circle, so a round mask does not touch it
- What a screen reader is told of the ayah being recited, and of the marks inside the text
- Whether the update's notification takes a download up again when the person leaves the app in the middle of it
- The Mushaf page at large text on a short screen: the bars grow and the page's letters come out smaller
- The Moon page's words where the design is silent: the moon below the horizon, far in the north, a search that finds nothing, a location that cannot be had
- Later: the desktop console

## Done

Moved to [CHANGELOG.md](CHANGELOG.md), "Done, by date". A version's row is added there when it is published.

## What is true of the app today

- It runs on Android and builds for iPhone in the new look. It opens on the main page, with no tabs; the main page has two places, قُرآن and ذِكر, both open (ضِياء and فُرقان left it by the owner's word on 25 December 2026). حسابي leads to الإعدادات (the appearance, the text size, the update) and to «عن البيت».
- Reading the Mushaf, searching it (simple and advanced), listening with the recited ayah lit, changing speed, and downloading surahs all work.
- Version 0.4.0 is handed out as a file for Android, and updates itself from GitHub. It has the whole Moon page. Nothing is sent anywhere about its use. The iPhone app is built and not handed out.
- The checks on GitHub are off until stage 7; every change is checked on the developer's machine before it is merged, and every version is tried on the emulator before it becomes the newest.
