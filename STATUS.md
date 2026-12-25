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

Before it, **version 0.12.1** (25 December 2026): three mends, found the morning after 0.12.0 by reading and by the weekly check, none by a person using the app.

- **A recitation whose sound fails now ends and says so.** On Android the app took the player's wish to play for sound: when a file failed mid-surah, or a call silenced it, the app still believed it was reciting. Found by the analysis agent while reading how listening is counted (the silent time was being counted as listening, and a failure was never an error). Now only sound is sound: a file the player gives up on ends the recitation with the reader's own line «الاستماع غير متاح بعد», and silent time is not counted. A call still silences the recitation and Media3 plays on after it, as before.
- **«قريبًا» goes with the page it was said on.** A tap on a closed place, then leaving the main page within four seconds, brought the line back for its whole time on return.
- **The usage counts' plan is v3.7,** read whole by its reviewer: no privacy fault in the night's events; a search's opened result is no longer sent without its search; the shelf's dead ends (cannot be read, empty) are counted; the form of Quran text is also a property, so its share can be read after the tables' two months.

Also in it, not reachable yet: **the ذِكر page's frame** (stage 4), with «تلاوة اليوم» and the radio's card, both saying «قريبًا». The main page's row stays closed until the radio can play.

**Owed from it:** a call, music from another app and a connection cut mid-surah, each watched on a real phone (`docs/testing/quran.md`); the iPhone engine was compiled with the same meaning and not heard.

Before it, **version 0.12.0** (25 December 2026). The shelf, and three things the owner asked for on 24 December, built while he slept:

- **The shelf, «المرجعيات»** (Q1c, E1, and one collection of Q9): the index's third tab. The person's collections as cards, with «جديدة»; their bookmarks, newest first, each with its page and its day, and ayahs marked together shown as one row; the empty shelf with «افتح المصحف». A collection opens on its own page: its ayahs in the form the person chose for verses in lists, each with a menu to move it up or down or take it out, and the page's menu to rename or delete the collection. Deleting a collection never removes a bookmark. Not in it yet: notes, dragging, the chips, and a way in from حسابي. Decided by engineering that night, all logged under "Decided, not asked".

- **The player** (ADR 0051; his words: "player design is not the best, with the x button. Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel"). The reader's bar has five controls around play, and close sits small in its corner. The small player outside the reader has close in place of the next ayah. It shows on the main page and inside قُرآن only; on the Moon pages, حسابي and الإعدادات the sound goes on without it. **The cost:** the reader's bar is 98 dp tall on a phone where it was 75, since close has a whole target of its own; on the smallest phones the page's letters are about 6% smaller while a recitation plays. The shape is engineering's, and his to turn back.
- **A page arrives lighter** ("this app must be very wise for performance and feel"). What each page costs when it arrives is now measured on the developer's machine, frame by frame, and three faults were removed: a downloaded font was read from its file again on every arrival; the reader composed three pages in one frame where one is seen; a reader's page was laid out twice, first in the stand-in font. Whether a phone still drops a frame is not known: it needs a phone.
- **A sheet's dimming reaches behind the status bar,** on every page.

**Tried before it was sent** (25 December, the published file on the emulator, light look): an older build updated itself to it; the smoke flow passed; the empty shelf's «افتح المصحف» opened the Mushaf; an ayah was marked and found on the shelf; a recitation was started from an ayah and went on to the next ones, with the bar's five controls and its close; the small player was there on the shelf and on the main page, not on حسابي, and its close ended the recitation.

**Measured again, the same way as 0.11.0** (emulator, published build, nothing else running; main page into قُرآن and back, twenty times, twice): 14.0% and 13.6% of frames slower than a frame, median 20 and 18 ms, 99th percentile 46 and 38 ms; scrolling the index 3.7%. **No better than 0.11.0 for this pair of pages:** what was removed weighed on the reader and on the font, and what is left here is the arriving page's own first composition, its data's frame, and the taking down of the page that left. The bar "no dropped frames" is still not met on the emulator, and a phone has not been measured.

Under the hood: **the radio's player** (stage 4): it joins a station where the air is, follows it from surah to surah and around the loop, and **only one sound plays at a time**. Nothing in the app starts the radio yet.

Before it, **version 0.11.0** (25 December 2026, early morning), built through the night of 24 December while the owner slept ("you decide what to do ... I wake tomorrow with results"). It is the largest so far. What a person sees:

- **The search's results, easier to read** (ADR 0050): flat rows from side to side, the count said once, one short line under each verse saying where it is. **One setting in الإعدادات, «عرض الآيات وأسماء السور»,** chooses how a verse in a list and a surah's name in the index are drawn: «رسم المصحف» (where it starts, the owner's choice of that evening), «نص مشكول», or «نص بلا تشكيل». Proven over the whole Quran: the form without marks hides marks and nothing else, and the search itself is unchanged (the whole-Quran proofs, 0 problems).
- **The search before anything is typed** (Q6c, Q6b): the recent searches, and a typed place («٢:٢٥٥», a surah's name) opens at once.
- **The reader:** the top bar leaves by itself after 4 seconds and on a page turn; **«إعدادات القراءة»** as the board draws it (Q5), with «لون الصفحة» changing the page alone, «أبقِ الشاشة مضيئة», and **«استمع حتى» and «مؤقت النوم»**: a recitation stops by itself at the surah's end, the hizb's or the quarter's, or when the timer ends, never inside an ayah.
- **«علامة»** on an ayah, its line of confirmation, and **«أضف إلى مجموعة»** with a new collection's name (Q3, Q3c, Q3d).
- **One page gives way to the next in the design's own time** (the owner, 24 December: "I don't like exit screen motion, does not feel that it blends"). The app had never set this motion: on Android two pages faded through each other for 0.7 seconds. Now the page that leaves goes first and quickly and the next settles in, 0.32 seconds in all, the same on both phones, and still for a person who turned motion off. Five smaller movements that ignored that setting now honour it.
- **«ما نحفظه عنك» says the truth about the phone's backup:** «على هاتفك», not «على هاتفك فقط», with one line saying that these things never reach us and that the phone's own backup takes them along.

What a person does not see:

- **What the app keeps cannot be lost by an update, and that is now proven, not assumed.** Every published version's stored shape is kept in the tree; a database made by each of them, filled with bookmarks, collections, notes, searches and settings, is opened by today's code and read back whole, also after the app is killed mid-write. All 21 published versions turned out to share one shape, so nobody lost anything; from now on a change to it without its upgrade step fails the build.
- **The check reads the test results itself.** A failed test's result could be reused from the build's cache while the build said it had passed. Found by a helper; closed the same hour.
- **Usage counts, tidied** (tracking plan v3.2 and v3.3): a selection is counted once, a download where it is asked and where it ends, listening when it starts and why it stops.
- **The radio's first pieces** (stage 4, nothing a person can open yet): the schedule that says what is on air at any moment, proven over the real table of 114 recitations (a loop of 25 hours and 25 minutes), and the dial and the cards of the ذِكر page.
- **Stage 3 and stage 4 are mapped** ([study and the shelf](docs/specs/stage-3-map.md), [ذِكر and the radio](docs/specs/stage-4-map.md)).

**Decided by engineering that night, for the owner to turn back if he wishes:** the player closes from a small control in its corner, the dock outside the reader can be closed, and the dock shows only on the main page and inside قُرآن (ADR 0051; built on 25 December, after this version: the bar is 98 dp tall on a phone where it was 75, since close has a whole target of its own). A surah's name is drawn in the Mushaf's lettering where it stands by itself, as in the index, and stays in ordinary letters inside a line of words (ADR 0050).

**Measured for this version, on the emulator, with the published build and nothing else running:** going from the main page into قُرآن and back, twenty times, twice: 13.7% and 13.9% of frames slower than a frame (about three a change), median 19 ms, 99th percentile 44 and 40 ms. Scrolling the index: 3.1%, median 17 ms. So the bar "no dropped frames while a page changes" is not met on the emulator; nothing is known for a phone. It is being worked on.

**Not verified for this version:** a real phone; the iPhone (its tests were not run and its pictures of every screen changed here are stale); TalkBack; dropped frames while a page changes, on a phone.

Before it, **version 0.10.0** (24 December 2026): **قُرآن begins to take its final look.** Three pieces, built side by side and each read before it landed:

- **The index** (Q1, Q1b): two tabs, سورة and الجزء. Flat rows with the surah's name in the Mushaf's own lettering, a band where each juz begins, and each juz with its two hizbs in quarters, drawn as small pies. The ⋮ opens «التنزيلات».
- **The reader's bars** (Q2): back, search and ⋮ at the top; the surah, the juz and the hizb over the page; the page's number under it. The page keeps its letters' size on ordinary phones.
- **«التنزيلات»** (Q10, Q10b): the pages and the recitation in the board's rows, every state drawn, and the question on mobile data in the board's words.

With them, the picture check became exact on the Mac that records the pictures: no changed line of words passes unseen any more.

Six of the stage's fifteen pieces were out with it (the player's two, and these: the index's two, the reader's bars, the downloads).

Before it, **version 0.9.0** (24 December 2026). **The app fits every shape of screen:** on a phone turned on its side the main page shows قُرآن beside its three rows, so the first screen is whole; on wide screens every page keeps the phone's layout in a column in the middle; and a sheet never takes more than nine tenths of the screen, with its buttons staying in place. The files of the earlier designs, and the code of what the final design ended, left with it.

**قُرآن in the new look is built by helpers side by side** (owner, 24 December: "work in parallel", "run more agents"). Each works in its own copy and opens a pull request; nothing lands before it is read, its pictures looked at, and its whole check run again on top of what landed before it.

Before it, **version 0.8.0** (24 December 2026). Two things the owner asked for:

- **A phone is told at once when a version is published** (ADR 0049). When a version is made the newest, a small function of ours, `announceUpdate`, tells the phones that listen; the phone asks for the version itself and shows the update's notification, without the app being opened. The function is live. No key is kept anywhere for it.
- **The app says what a version brings:** one line, the release's own words, under the update's line on the main page, in الإعدادات («في هذا الإصدار») and in the notification when opened out.

Also live since this version: `forgetInstall`, which deletes what an install sent when its usage switch is turned off. **Proven on 24 December 2026:** the owner added the function's account to the Analytics property; a deletion was then accepted by Google, and in the published 0.10.0 on the emulator the switch turned off sent the request and had it answered. The requests to the function are kept out of Google's log, so no record of a phone's address stays. **So a counting version may now go to everyone, on the owner's word.**

Before it, **version 0.7.0** (24 December 2026): **the app counts how it is used**, as the owner decided on 23 December (ADR 0039), now that he has registered it with Firebase (ADR 0048). On Android only.

- **What is counted:** which screens are opened and through which door, a tap on a locked place, how the city was chosen (never which), and which setting was changed. And crashes, without any of an error's words. Nothing of what is read or heard, no name, no city.
- **People are told:** from the second time the app is opened, a line under the main page's head says counting is on, with «افتح الإعداد» and «حسنًا».
- **«ما نحفظه عنك»** is a new page, reached from that line, from الإعدادات («الخصوصية») and from «عن البيت», with the switch «ساعدنا بتحسين البيت». Off, the counting stops at once, and the phone forgets.
- **Nothing for advertising:** the app file asks for no advertising permission, and that is checked on every release.
- **What held a counting version back from everyone, and is finished since 24 December:** deleting what a phone sent before needed the function `forgetInstall` to be given the Analytics property's number and leave to delete. It has both and is live (seen again on 25 December before 0.13.0 went to everyone).

**Version 0.6.0 is the newest early version** (24 December 2026). Two things, both the owner's: **the moon's months are named by their order in the year** (ADR 0047), so December's month is ذو الحجة every year and tonight reads «الليلة ١٥ من ذو الحجة»; and **the month can be counted from the full moon** (ADR 0046), as a choice in الإعدادات, «بداية الشهر», beside the count from the crescent. The names are the same by either count. The owner chose this naming after being told it does not match the Islamic calendar; the month's page and الإعدادات each say so in one line. It waits for his word to go to everyone. (Early version 0.5.0, an hour before, named the count from the full moon by ديسمبر; 0.6.0 replaces that.)

**Version 0.4.1 is the newest version for everyone** (24 December 2026, sent by the owner's word the same hour): two things the owner saw on his phone with 0.4.0, mended. **The moon blends between pages:** opening another page while the moon was over the top bar cut it at the bar for a moment; it now goes out whole with the page and comes back whole. **«دلّني» keeps its compass while the moon is below the horizon,** pointing to where it will rise; without it the page read as a compass that did not work.

Before it, **version 0.4.0** (24 December 2026), by the owner's word that day: "finish the moon then give it to everyone". **The Moon page is whole.** This version brings:

- **«دلّني»:** a compass that turns with the phone, its arrow at the moon, and how high to look, in degrees and in words.
- **«نبّهني»:** three reminders, each off until turned on: the first night of a month, the night of the full moon, an eclipse seen from the city. The crescent's page has its switch, every notable moment has a bell, and الإعدادات has the row «القمر». They are kept on the phone and set by its own alarm clock; nothing is sent anywhere (ADR 0045).
- **The moon passes over the top bar** when tonight's page is pushed up, where the bar used to cut it (the owner, from his phone).

**Asked for next, by the owner the same day: a second way to count the month,** chosen in الإعدادات. The default stays what the app has (night 1 is the first evening the moon sets after the sun). In the other, the month begins from the full moon: day 1 is the first night in which the moon is already waning, right after its fullest. The owner asked that it be studied first, to know exactly which night that is; the numbers of the sky (rise, set, how much is lit, eclipses) do not change with the count. **The study is done and he has decided** (the same day): day 1 begins at the first sunset after the moment the moon is fullest; the month shows a name and a number; the name, after three changes of mind in an hour, is by the month's order in the year in both counts (ADR 0047): December's month is ذو الحجة, every year. This is the owner's choice, made after he was told that it does not match the Islamic calendar; the pages say so in one line. Over 64 full moons in seven cities such a month always has 29 or 30 nights. **It is built** (ADR 0046, #236): «بداية الشهر» in الإعدادات, with «من الهلال» as it was and «من البدر»; every page that counts nights follows it, and nothing the sky gives changes.

The version before, 0.3.0, brought **two more Moon pages, the ones with the large drawings.** From tonight's page two new doors open. **«القمر والشمس»** reads the moon against the sun: one line of a day with the hours each is up, the sky from above with the moon's path beside the sun's and the summer sun's, their numbers side by side, and how many minutes later the moon rises each night, this week and in the week of the autumn full moon. **«لماذا يتغيّر»** is for the person who wants to understand: the sun's light, the earth and the moon seen from above at tonight's angle, and the road the two travel among the stars, with the group each is in and the bright star nearest the moon. Every drawing is made from the night's real positions, and at the board's own evening every number on both pages is the board's.

Before it, 0.2.1 was made the newest for everyone by the owner's word the same day ("send it to everyone"): the mend of the cut word, the Moon pages up to the notable moments, and the fix to «ثبّت».

The version before, 0.2.1, was a fix the owner asked for: **from the press on «ثبّت» the app says «يُثبَّت التحديث»,** with a turning ring where the button was, until Android's installer is done. On his phone the installer took a while to show and the app gave no sign it had heard the press. Measured, the app's own part is a tenth of a second; the wait is Android's, and the app now covers it. The owner then said where the wait is: after his press on Android's own «تحديث», before Android's progress shows. That part is inside Android's installer. Asking Android to skip its own question for an app that updates itself would remove one step; it reverses a decision of ADR 0041, and the owner keeps it for later ("might do it").

The version before it, 0.2.0, brought **three more Moon pages, together.** From tonight's page three doors open: **the month night by night** (every night with its moon, tonight ringed, a card for the night you tap, arrows to other months), **the next crescent** (the western horizon at sunset drawn to scale, six facts, and an honest line about seeing it), and **the notable moments** of the coming year (named full moons, the moon near a planet, eclipses). It is the first release to hold more than one thing, by the owner's word that day ("give me more with each release"). It also drops the seconds of every time, as the board does, where 0.1.9 rounded them.

The version before it, 0.1.9, brought **the Moon page, tonight, with its city.** A tap on the moon in the main page's head opens it: the moon at its exact lit part, the night of the month with the month's name, where the moon is at this moment, and when it rises, is highest and sets, for the city the person chooses from a list kept in the app. The head of the main page then names the night too. By the owner's word the same day, the moon has light around its lit part, and the city list names «فلسطين» and no «إسرائيل». The day's earlier version, 0.1.8, made every line of a Mushaf page fit its page, so no word is cut. That was a real fault: on a phone 360 dp wide, before the page fonts arrive, the last word of a line of page 1 was cut, which is what the owner once saw; in the printed fonts, lines on 21 pages were a few pixels too wide. **It is recommended for everyone at once, and waits for the owner's word** (see "Waiting on"). The same day, 0.1.7 made the app ask once for leave to notify of its updates and say when an update is done, 0.1.6 made the update's notification follow the update through its states, with a «حدّث» that fetches the file without opening the app, 0.1.5 gave a screen reader each ayah's own words on the Mushaf page, 0.1.4 brought the reader's player bar in the new look, with × to stop, and 0.1.3 made the player say that it is loading until the sound starts. All six reach whoever turned on «النسخ المبكرة» (حسابي ← الإعدادات). **Version 0.1.2 is the newest for everyone** (24 December 2026); it brought that switch. 0.1.0 and 0.1.1 went out on 23 December. [The page to send](https://github.com/Besoabulubbad/albayt/releases/latest), and the link that always gives the newest file, `https://github.com/Besoabulubbad/albayt/releases/latest/download/albayt.apk`. From here every finished piece reaches people as an update.

**Stage 1b, an app to hand out** ([#187](https://github.com/Besoabulubbad/albayt/issues/187)). Published and updating itself; its open lines below each come as a small version.

- [x] The cycle inside the app: it learns of a version when it opens and in the background, shows the line on the main page (U1, U2, U5) and a notification, fetches the file and resumes a cut download, checks its size, checksum and signer, hands it to Android's installer with the sheet before its question (U3), and locks the app when the update is required (U4)
- [x] The store build cannot update itself: a check on every `play` build fails if it contains the update's code or asks to install packages
- [x] The designer's final package is in the tree, and the theme follows it: every size by its name in the token file, the pressed and focused states, the corners, the update notification's words (#199)
- [x] حسابي as a visitor sees it; الإعدادات with the appearance, the text size and the update's row in its six states; «عن البيت» and «مصادر النص والصوت» (A1, A3, A8, U7, U8) (#200)
- [x] Two paces of versions (owner, 24 Dec; ADR 0043): the switch «النسخ المبكرة» in الإعدادات and the second, earlier place the app asks; every tried version goes there, and about weekly the newest becomes the newest for everyone. **Version 0.1.2** (#206). Tried on the emulator before anyone was offered it: with the switch off nothing was offered, turned on the version showed at once, turned off with no connection it was taken back, and the update went through to 0.1.2; then the published 0.1.1 found 0.1.2 by itself and updated
- [x] The trial of a candidate runs by itself, in a minute and a half where it took five to eight by hand (#207)
- [x] The notification's other states and its «حدّث» (U6): downloading, ready and stopped, in place, fetched by a foreground service the press itself starts (ADR 0044). **Version 0.1.6** (#215). Tried on the emulator with the app closed: found by the background check, downloaded from the notification, installed from its «ثبّت», the no-connection state and «أعد المحاولة» from a killed process. That trial found and fixed a fault the tests could not: the "ready" notification went when its service stopped
- [x] Found on the owner's phone with the first update: the app asks for leave to show notifications (none showed), and says when an update is done, since the app stayed closed after the install. **Version 0.1.7** (#218). Tried on the emulator: the sheet at the first «حدّث» and Android's question after it; the notification «اكتمل تحديث البيت» after the app was replaced while closed. On the emulator's Android 17 the app reopens after its own update, so that notification will first be seen on the owner's phone
- [x] A push when a version is published, so the phone learns of it at once (owner, 23 Dec; ADR 0049), and what the version brings said in the app (owner, 24 Dec): **version 0.8.0**
- [x] Publishing: the version taken from the tag, the signing key (in GitHub's secrets, and with the owner), and the release workflow that makes the signed file and the small file beside it, as a candidate that is tried before it becomes the newest ([how](docs/guides/release.md)) (#201)
- [x] On the emulator, with two builds signed by the real key and a temporary pre-release as the published place: an older version found the newer one, fetched it, checked it and installed it, both as a required update and as an ordinary one; the background check told of it with its notification. On Android 17 the system opened the app again by itself (#201)
- [x] The first version through the workflow itself: the tag `v0.1.0`, the candidate, its trial on the emulator (found by «افحص الآن», fetched, checked, installed, opened again), its promotion; then installed fresh from the public link
- [x] The tester's page: how to install the first time. It is the page of every release (#201)
- [x] The file goes to the owner: **version 0.1.0**
- [x] Usage counts, on by default, with their switch and the line that tells people (A8, A9, H1f), on Android: **version 0.7.0**. Left: the server function that deletes an install's counts is deployed and proven; the iPhone side

**Stage 1, the theme and the main page** ([#177](https://github.com/Besoabulubbad/albayt/issues/177)). The theme, the main page, the Moon page, the rules for sizes on what is built and the cleanup are in.

- [x] The v10 colours, type, spacing, motion and shadows, read from `design/v10/tokens.json`, in both themes; the shared components redrawn to the board; every screenshot re-recorded and looked at (#195)
- [x] The lit-door icon, the splash and the notification icon, on Android and iPhone, from the design's own files (#197)
- [x] One history with no tab bar, and the one dock, which shows the recitation outside the Mushaf page (#196)
- [x] The main page: H1 and H1c, as a visitor sees it (#196). The row that is on air (H1b) is drawn and waits for the live; the lines H1d to H1f come with what they tell (stages 1b and 5)
- [x] The Moon page, in full: H4 to H10, the city (H4b) and the reminders (H4c). Seven pages since the final package
  - [x] Tonight (H4) and the city (H4b); the head of the main page names the night and the month; the moon has light (#224, version 0.1.9)
  - [x] The month night by night (H5), the next crescent (H6) and the notable moments (H10), with their doors on tonight's page (#226, version 0.2.0)
  - [x] The moon with the sun (H8) and why it changes (H9): the pages with the large drawings, together, with their two doors on tonight's page (#230, version 0.3.0)
  - [x] Where the moon is now (H7), with the phone's compass on both platforms and «دلّني» on tonight's page; and the reminders (H4c) with the bell on tonight's page, the switch on the crescent's, the bell on each moment and the row «القمر» in الإعدادات (#232). On the iPhone the reminders wait for its leave to notify. By the owner's word from his phone the same day, the moon on tonight's page now passes over the top bar when the page is pushed up, where the bar used to cut it
- [x] The rules for sizes on what is built: the main page on a phone on its side (Z1), the 560 column for every page but the reader, sheets at most nine tenths of the screen and 560 wide with their main button kept at the bottom (Z5); the pictures gain a phone on its side (800 by 360) and a tablet (800 by 1140), 110 new on Android, none of the kept ones changed ([what was decided](docs/specs/screens.md)). Left: a top bar that scrolls away on a short screen, and what "Owed" lists
- [x] The v8 design files leave the tree, with the rules v10 keeps moved to where they are read; and the code of what v10 ended leaves with them (the daily reading's saved progress and its use cases, «مكية» and «مدنية», the doors line in the reader's sheet, icons no screen uses)
  - The files of every design before v10 are gone (495 files, about 53 MB); the rules v10 keeps from them are [the rules of copy and accessibility](docs/guides/copy-and-accessibility.md), which also says what each old name means now
  - `design/data` stays: it is the content the app still ships (the doors, the slider, the hizbs, الضياء), and the Quran database build reads it there. Moving it changes that build, so it waits for a change that runs the search proofs
  - The reader's own database keeps the column and the table the daily reading used; no handed-out version ever wrote to them
  - 84 Android pictures changed and were looked at: the index's rows and the surah band without the label, the ayah's sheet without the doors line, the sheet of icons

**Stage 0, a clean start** ([#176](https://github.com/Besoabulubbad/albayt/issues/176)) is done.

- [x] One name: the app, the repository and the code are «البيت» and `albayt`
- [x] One toolchain: Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4
- [x] The documents say what the app is: the plan, the decisions, the testing strategy, the design with all its answers
- [x] The tracking plan and its typed events (#190)
- [x] The twelve empty modules of ended or postponed parts are removed, and the build fails on a module the list does not name or that holds no code (#192)
- [x] The dependency check is strict in every module: each one declares what it uses and nothing else (#194)
- [x] Test foundations: the speed tests' module with the cold start measured, and the scripted flows with their runner (#193). The two-phone setup for a reciter and a listener moves to the live's first trial

## Next, one version each

From 24 December 2026 the work goes out in versions, often, each holding what belongs together ([the working rhythm](docs/guides/working-rhythm.md), ADR 0043 as the owner amended it that day: "give me more with each release"). The order:

1. **قُرآن in the new look,** piece by piece (the map below).


Stage 2, قُرآن, is mapped: every board frame against today's code, what is open, and a proposed cut into fifteen small versions ([the map](docs/specs/stage-2-map.md)). Two of them are out: the player saying that it is loading (0.1.3) and the player bar in the new look (0.1.4).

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
| 2 | قُرآن: the index, search, the reader, listening, downloads, in the new look, every verse in its printed shape | Six of fifteen pieces are out (0.1.3, 0.1.4, 0.10.0): the player's two, the index's two, the reader's bars, «التنزيلات». Three are being built. Left after them: reading settings and its two listening rows, the search's results in the printed shape, nothing found, the advanced search on its own page, «المزيد». [The map](docs/specs/stage-2-map.md) |
| 3 | «دراسة» and المرجعيات: words and roots, similar verses, notes, bookmarks, collections | Not started. The data behind them is built |
| 4 | ذِكر and the radio | Not started |
| 5 | The live: accounts and the owner's page, the listener, the reciter, the moderator, verse tracking | Not started. Three short trials come first |
| 6 | Widgets, shortcuts, notifications | Not started |
| 7 | Release: real hosting, the stores, a lawyer's reading of the usage-data decision, the checks on GitHub restored | Begun for Google Play (25 December): the owner opened the developer account, which is verifying his identity; the store build, the privacy policy and the store page are next. Nothing is uploaded |

Later, not in this version: the reciter's desktop console, the daily reading, ضِياء and فُرقان's content, TikTok, English.

## Waiting on

**The owner**

- **Google Play:** when the account is verified, find at least 12 testers for the closed test (the exact rule is read from the console then); say whether the project has or will have a domain, because the application id `app.albayt` cannot change after the first upload; a lawyer reads ADR 0039's risks and ADR 0053's contributor terms and `USING.md` before the first upload.
- **Three Arabic lines wait for your eye:** the two new lines of «ما نحفظه عنك» and the main page's usage line, which now names «وتقارير الأعطال».
- **Turn on «النسخ المبكرة»** on your phone once it is on 0.1.2 (حسابي ← الإعدادات), to be offered every version from here on
- ~~Say whether a counting version goes to everyone.~~ Said on 25 December: 0.13.0 went to everyone by your word.
- The key file made on 24 December is not needed any more and can be deleted in the Firebase console (Project settings, Service accounts).
- **Say when the next version goes to everyone.** 0.13.0 went on 25 December by your word. Turning on «النسخ المبكرة» on your own phone brings you every version at once, without sending each to everyone.
- **Try «استخدم موقعي التقريبي» on your phone** (القمر ← اختر مدينتك). The emulator has no network location, so only a refusal and a place that cannot be found were seen on a device; a place that is found is held by tests alone
- Send the designer round 4 of the requests, ten points ([design-requests.md](docs/design-requests.md))
- The accounts of the other owners, when the live's service is built
- Reciters for a test live (stage 5)
- A domain, before the first store upload, so the application id can be made final
- On GitHub: Settings → Emails → "Keep my email addresses private", so merges stop showing a real mailbox
- **Copy the signing key somewhere that survives this Mac.** It is in the folder `albayt-signing` in the home folder, with a note that says what it is. Without it no installed app can ever be updated again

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

Newest first.

| When | What | Pull request |
|---|---|---|
| 25 Dec 2026 | **Version 0.13.0 published and made the newest for everyone,** by the owner's word ("I want those with the next build for everyone"): the radio, notes, the moon's surface, problems solved first and reported, the main page of two places | tag `v0.13.0` |
| 25 Dec 2026 | The licence is PolyForm Strict 1.0.0: the work may be read and run, and any other use is with the project's word (ADR 0053) | #298 |
| 24 Dec 2026 | The rules for sizes on what is built: every page but the reader in a column of 560, the main page with قُرآن beside its rows on a phone on its side (Z1), sheets no taller than nine tenths and no wider than 560 with their main button kept at the bottom (Z5); pictures on a phone on its side and on a tablet, 110 new, none of the kept ones changed | #245 |
| 24 Dec 2026 | **Version 0.6.0 published** to early versions, after the version's check, its scripted trial and the smoke flows; on the file itself tonight reads «الليلة ١٥ من ذو الحجة» | tag `v0.6.0` |
| 24 Dec 2026 | The moon's months are named by their order in the year, in both counts: ذو الحجة for December (the owner; ADR 0047). The pages say this is not the Hijri calendar | #239 |
| 24 Dec 2026 | **Version 0.5.0 published** to early versions, after the version's check, its scripted trial and the smoke flows; on the file itself the choice in الإعدادات renames tonight «الليلة ٢٩ من ديسمبر» | tag `v0.5.0` |
| 24 Dec 2026 | **Version 0.4.1 made the newest for everyone,** by the owner's word | tag `v0.4.1` |
| 24 Dec 2026 | The month can be counted from the full moon, as a choice in الإعدادات beside the app's own count, after a study over 64 full moons in seven cities (the owner; ADR 0046) | #236 |
| 24 Dec 2026 | **Version 0.4.1 published** to early versions, after its scripted trial; on the file itself the compass shows with the moon down | tag `v0.4.1` |
| 24 Dec 2026 | The moon fades whole with its page when another page opens, and «دلّني» keeps its compass while the moon is below the horizon (the owner, from his phone) | #234 |
| 24 Dec 2026 | **Version 0.4.0 published and made the newest for everyone,** by the owner's word, after its scripted trial and the smoke flows; on the file itself the compass page opens and Android holds the alarm of a reminder turned on | tag `v0.4.0` |
| 24 Dec 2026 | Where the moon is now (H7) with the phone's compass, and the moon's reminders (H4c) with the crescent's switch, the moments' bells and the row in الإعدادات; reminders are kept on the phone and set by its alarm clock (ADR 0045). The Moon page is whole | #232 |
| 24 Dec 2026 | **Version 0.3.0 published** to early versions, after its scripted trial; on the file itself the two pages open from their doors | tag `v0.3.0` |
| 24 Dec 2026 | **Version 0.2.1 made the newest for everyone,** by the owner's word; the public file names 0.2.1 and its checksum is the tried file's | tag `v0.2.1` |
| 24 Dec 2026 | The moon with the sun (H8) and why it changes (H9), with their doors on tonight's page: six drawings made from the night's real positions, every number as the board has it; the sources page names the star catalogue | #230 |
| 24 Dec 2026 | **Version 0.2.1 published** to early versions, after its scripted trial | tag `v0.2.1` |
| 24 Dec 2026 | From «ثبّت» until Android's installer is done the app says «يُثبَّت التحديث»; the wait also ends when Android ends the install without telling the app (owner's report) | #228 |
| 24 Dec 2026 | **Version 0.2.0 published** to early versions, after its scripted trial; on the file itself the three pages open from their doors, with the bars dark over each | tag `v0.2.0` |
| 24 Dec 2026 | The moon's month night by night (H5), the next crescent (H6) and the notable moments (H10), with their doors; times drop their seconds; the shell is dark around every moon page; a release holds what belongs together (ADR 0043 amended) | #226 |
| 24 Dec 2026 | **Version 0.1.9 published** to early versions, after its scripted trial; on the file itself the Moon page opens, lists the cities and shows Amman's sky | tag `v0.1.9` |
| 24 Dec 2026 | The Moon page, tonight (H4) and the city (H4b); the head names the night and the month; the moon has light; the city list names «فلسطين» (owner) | #224 |
| 24 Dec 2026 | **Version 0.1.8 published** to early versions, after its scripted trial; on the file itself, at the owner's screen size with no page fonts, the line of page 1 shows its last word whole | tag `v0.1.8` |
| 24 Dec 2026 | No line of a Mushaf page is wider than its page, and no word is cut; the page's letters no longer take the text size | #222 |
| 24 Dec 2026 | The page check: all 604 pages laid out on the real reader, on five screens, in both fonts, at three text sizes. The testing page promised it and the tree had none | #221 |
| 24 Dec 2026 | The scripted trial leaves permissions as a phone has them, so it meets the sheet for leave to notify | #219 |
| 24 Dec 2026 | **Version 0.1.7 published** to early versions, after its scripted trial | tag `v0.1.7` |
| 24 Dec 2026 | The app asks once for leave to notify of its updates, and says when an update is done | #218 |
| 24 Dec 2026 | What the Moon pages need from the engine (paths, a night's moon, the next crescent, the road among the stars, the month), each held to published tables; the map of the Moon pages | #217 |
| 24 Dec 2026 | **Version 0.1.6 published** to early versions, after its scripted trial | tag `v0.1.6` |
| 24 Dec 2026 | The update's notification in all its states (U6), with a download that runs with the app closed; ADR 0044 | #215 |
| 24 Dec 2026 | **Version 0.1.5 published** to early versions, after its scripted trial | tag `v0.1.5` |
| 24 Dec 2026 | A screen reader is given the page ayah by ayah, in the ayahs' own words; before, with the page fonts on the device, it was given the fonts' codes | #213 |
| 24 Dec 2026 | **Version 0.1.4 published** to early versions, after its scripted trial | tag `v0.1.4` |
| 24 Dec 2026 | The reader's player bar as the board draws it (Q4): a caption, six whole controls, × to stop, one row on a phone on its side | #211 |
| 24 Dec 2026 | **Version 0.1.3 published** to early versions: the published 0.1.2 was offered nothing until «النسخ المبكرة» was turned on, then updated to it | tag `v0.1.3` |
| 24 Dec 2026 | The player says it is loading until the sound starts, in the reader's bar and in the dock; the formatting step of the check now really corrects | #209 |
| 24 Dec 2026 | The trial of a candidate runs by itself | #207 |
| 24 Dec 2026 | **Version 0.1.2 published**, with early versions: for everyone, and in the earlier place | tag `v0.1.2` |
| 24 Dec 2026 | Early versions: the switch «النسخ المبكرة», the earlier place, and the rule that an offer only moves forward | #206 |
| 24 Dec 2026 | The working rhythm: checks by change, by version and by week; two search proofs that ran on every check by mistake return to the proof run | #205 |
| 23 Dec 2026 | **Version 0.1.1 published**, the first update: a phone on the real 0.1.0 found it and installed it by itself | tag `v0.1.1` |
| 23 Dec 2026 | Downloads set to «Wi-Fi فقط» go on behind a VPN that runs over Wi-Fi | #203 |
| 23 Dec 2026 | **Version 0.1.0 published**, after its trial on the emulator | tag `v0.1.0` |
| 23 Dec 2026 | Publishing: the version from the tag, signing, the release workflow, the trial of a candidate | #201 |
| 23 Dec 2026 | حسابي, الإعدادات with the update's row, «عن البيت» and the sources | #200 |
| 23 Dec 2026 | The designer's final package; the theme follows its token file | #199 |
| 23 Dec 2026 | The update cycle inside the app, and the check that the store build has none of it | #198 |
| 23 Dec 2026 | The lit-door icon, the splash, and the mark on notifications | #197 |
| 23 Dec 2026 | The main page, one history with no tabs, and the dock | #196 |
| 23 Dec 2026 | The v10 theme: the tokens, the shared components, every screenshot | #195 |
| 23 Dec 2026 | The dependency check strict in every module | #194 |
| 23 Dec 2026 | Test foundations: the speed tests' module and the scripted flows | #193 |
| 23 Dec 2026 | The twelve empty modules removed; a test keeps the build and the module list in step | #192 |
| 23 Dec 2026 | Round 2 of the designer's answers; the app's own update decided from start to end; this page | #191 |
| 23 Dec 2026 | The tracking plan for design v10 and its events; usage counts on by default | #190 |
| 23 Dec 2026 | Roles, opened features, round 2 of the requests | #189 |
| 23 Dec 2026 | The fourth house rule's words | #188 |
| 23 Dec 2026 | The designer's answers to all 29 points; the strict testing of the search; how we build | #186 |
| 23 Dec 2026 | One name: `albayt` in the repository, the code and the app | #185 |
| 23 Dec 2026 | Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4, AGP 9.5.3 | #184 |
| 23 Dec 2026 | Design v10 adopted; the plan, the module list and the testing strategy | #175 |
| 22 Dec 2026 | A voice that does not tremble at other speeds | #174 |
| 22 Dec 2026 | Downloads: a notification, going on after a restart | #173 |
| 22 Dec 2026 | Advanced search that works as a reader uses it; every root and every word proven | #172 |
| Before | The Quran engine, the search and its proofs, the reader of the 1405H Mushaf, listening, astronomy | #1 to #171 |

## What is true of the app today

- It runs on Android and builds for iPhone in the new look. It opens on the main page, with no tabs; the main page has two places, قُرآن and ذِكر, both open (ضِياء and فُرقان left it by the owner's word on 25 December 2026). حسابي leads to الإعدادات (the appearance, the text size, the update) and to «عن البيت».
- Reading the Mushaf, searching it (simple and advanced), listening with the recited ayah lit, changing speed, and downloading surahs all work.
- Version 0.4.0 is handed out as a file for Android, and updates itself from GitHub. It has the whole Moon page. Nothing is sent anywhere about its use. The iPhone app is built and not handed out.
- The checks on GitHub are off until stage 7; every change is checked on the developer's machine before it is merged, and every version is tried on the emulator before it becomes the newest.
