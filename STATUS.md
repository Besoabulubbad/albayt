# Where the work stands

**Updated 25 December 2026.** This page says what is being done now, what comes next, and what is left. It is changed with every version ([the working rhythm](docs/guides/working-rhythm.md)), so it is never more than one version behind. Why and in what order is in [the plan](docs/plan.md).

البيت is being built to its final version, design v10: قُرآن as a place to read and research, ذِكر with a Quran radio and one live room, the moon and حسابي, for Android and iPhone together.

## Now

**Version 0.13.0 is the newest version, for everyone** (25 December 2026). The owner asked for one version with everything the day built ("Send me one version with everything we work on now") and for it to reach everyone ("I want those with the next build for everyone"); it is the first version for everyone since 0.4.1. What a person sees:

- **The Quran radio plays** (ADR 0052; the owner: "something that keep the radio verses moving and whenever someone want to listen, he will get which Surah and verse and reciter and will play it"). ذِكر opens from the main page. A station recites the Quran from its first surah to its last and begins again, and what is on air at any moment is worked out on the phone from the reciter's own timings and a corrected clock: no service runs and nobody is told who listens. The card and the radio's page show the surah on air and the next; «افتح السورة التي تُتلى» opens the Mushaf at the verse; its own sleep timer; only one sound plays at a time; it plays from downloaded surahs with no connection. Not built yet: more stations, the radio's settings, its notification.
- **Notes** (the owner: "you decide. I will use and see if it's useful"). A note belongs to an ayah, or to a run of ayahs selected together. It is written from the ayah's «المزيد» on a page of its own and is kept as it is typed, with no save button; «ملاحظاتي» is the shelf's third part; deleting a note overwrites its words in the phone's file. «المزيد» is now the board's titled list.
- **The moon has its surface** (the owner chose "natural with dark with it's surface showing" from a live preview): NASA's map of the near side, a soft edge between light and shadow, the unlit part showing its surface faintly in both looks, the same drawing at every size. The whole head of the main page opens the Moon page.
- **Problems are solved first and said truly** (the owner: "handle all errors ... whenever possible to solve we should solve it"; [the specification](docs/specs/errors.md), which lists 108 ways the app can fail). In this version: the nine causes and their lines in one set; a net so that what nothing foresaw says «حدث خلل لم نتوقعه.» in place of closing the app; the search, «التنزيلات» and a collection say their cause with «أعد المحاولة»; quiet tries and "when the connection is back" as tools for the rest. The other screens follow, area by area.
- **Problems that are not crashes are collected,** as the kind of problem and the part of the app, never an error's words; under the same switch, which now also survives a damaged database. «ما نحفظه عنك» and the main page's line say so.
- **The moon's surface is sharper** (NASA's 2k map; 19 KB more).
- **The main page has two places,** قُرآن and ذِكر (the owner: "remove فرقان و ضياء tabs please keep quran and ذكر"). Nothing on it is locked any more.
- **Mended:** the keyboard closed the moment the city's search was pressed (since 0.9.0, on phones of ordinary height; from the owner's phone); a recitation whose sound fails ends and says so (0.12.1).

**Not verified for this version:** a real phone; the radio HEARD (every test runs over a sound that makes no noise: the first sound's lateness, the gap at a surah's change and two phones side by side are unknown); a crash and a problem report watched arriving in Firebase's console; the iPhone beyond compiling and its simulator pictures; TalkBack.

**Not in the app, decided the same day:** the code's licence is now PolyForm Strict 1.0.0 (ADR 0053; `USING.md`): it may be read and run, and any other use is with the project's word. **Next:** Google Play (the owner: "Yes we will do that"): he opens the developer account and finds testers; the store build, the privacy policy and the store page are prepared here; a lawyer's reading, the permanent application id and the third parties' terms come before the first upload.

**Earlier versions and stages:** [CHANGELOG.md](CHANGELOG.md) holds what each version brought, back to the first, and the dated list of what was done. This page keeps only the newest version.

## Next, one version each

From 24 December 2026 the work goes out in versions, often, each holding what belongs together ([the working rhythm](docs/guides/working-rhythm.md), ADR 0043 as the owner amended it that day: "give me more with each release"). The order:

1. **What is left of قُرآن, «دراسة» and the radio,** piece by piece (the table below), in the order the owner gives.


The stages' maps say what each piece is: [stage 2](docs/specs/stage-2-map.md), [stage 3](docs/specs/stage-3-map.md), [stage 4](docs/specs/stage-4-map.md), [stage 5](docs/specs/stage-5-map.md). What is left of each is in the table below.

## Owed

What a version left for a later one, by the working rhythm's rule (a screen's iPhone screenshots until the weekly check, its layout on a phone on its side until the version after).

- **From 0.11.0:** the page change felt on a real phone and by hand on the back gesture, on both platforms; a sleep timer run to its end on a phone with the screen off; an update from a published version over real bookmarks on a device (the proof runs on the host); picking an ayah for «استمع حتى», which waits for the ayah's own «المزيد»; a surah's name in the Mushaf's lettering outside the index, if the owner wants it there.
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
| 1b | An app to hand out, with its whole update cycle | Done: version 0.13.0 is published for everyone (25 December 2026); early versions get each version as it is tried, are told of it at once, and say what it brings. Usage counts are in, on Android, and an install's counts are deleted when its switch is turned off |
| 2 | قُرآن: the index, search, the reader, listening, downloads, in the new look, every verse in its printed shape | Twelve of fifteen pieces are out (to 0.13.0). Left: the advanced search on its own page (Q7), what the search offers when nothing is found (E2), and picking the ayah for «استمع حتى». Also owed: the radio's ayah lit in the reader |
| 3 | «دراسة» and المرجعيات: words and roots, similar verses, notes, bookmarks, collections | The shelf, one collection and notes are out (0.12.0, 0.13.0). Left: the list of collections' own page (Q9), and all of «دراسة»: the words and their roots, a root's places, «المتشابهة», «ملاحظاتي» inside it, «الدراسة مباشرة», the lock. The roots' licence is an open question |
| 4 | ذِكر and the radio | The radio plays from one station, with its page, its card, its dock and Android's notification (0.13.0). Left: more stations (R2), the radio's settings (R3), the iPhone's player, and the stage's proof: the radio heard, and two phones side by side |
| 5 | The live: accounts and the owner's page, the listener, the reciter, the moderator, verse tracking | Mapped (26 December 2026): 89 frames, 53 open points, 18 versions, nine decisions for the owner, and three short trials that come first. Nothing is built. What needs no answer and no server can start: the live's rules as shared code, the pictures and the account's pieces, and the signed-in screens over a stand-in (not handed out until the service exists) |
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
| **The live: nine decisions** ([the map](docs/specs/stage-5-map.md), "What is the owner's to decide or do"): how people sign in; where accounts live; where the voice server runs; the first owners; what others see of a person; when a lawyer reads; a reciter and people for rehearsals; three lines to correct; reminders of a live | Each has engineering's recommendation there; the short form: Google and Apple only, everything on the MacBook for now, yourself as the only owner to begin, and a lawyer before the first invited outsider signs in | The real sign-in, the first role, the first rehearsal. Nothing that can be built now |
| **Three Arabic lines:** the two new lines of «ما نحفظه عنك» and the main page's usage line, which now names «وتقارير الأعطال» | They stand as written unless you change them | Nothing |
| **«نزّل تلاوة …» left «المزيد»** when notes were built | Leave it out: «التنزيلات» holds it | Nothing |
| **When the next version goes to everyone** | About once a week, the newest tried version; say the word for each | The promotion only |
| **Turn on «النسخ المبكرة»** on your phone (حسابي ← الإعدادات) | So you get every version without sending each to everyone | Nothing |
| **Try «استخدم موقعي التقريبي» on your phone** (القمر ← اختر مدينتك) | The emulator has no network location; a place that is found is held by tests alone | Knowing it works |
| **Connect your phone to this Mac once** (you allowed measuring page changes on it) | So the frames are measured where they matter | The speed bar of page changes |
| On GitHub: Settings → Emails → "Keep my email addresses private" | So merges stop showing a real mailbox | Nothing |
| The key file made on 24 December can be deleted in the Firebase console (Project settings, Service accounts) | It is not needed any more | Nothing |
| Later: the accounts of the other owners, and reciters for a test live (stage 5) | When the live's service is built | Stage 5 |

**The designer** (round 4, not sent yet)

- What the update's row promises when Android does not open the app again after the install (it stayed closed on the owner's phone)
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
