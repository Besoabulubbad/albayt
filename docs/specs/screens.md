# Screen walkthrough: what we agreed per screen

> **Design v10 (ADR 0036) replaces the screens these decisions were written for.** What still stands: the Moon's rules (§2), the reader's places, and anything about the Quran's text. The home of v8, «تذكرة», the hizb, the community and the admin suite are ended or postponed; their sections stay as history until each v10 screen is built and its decisions are written here. The code of what ended left on 24 December 2026: the hizb reading's own place and the time with the Quran (neither was ever written by a handed-out version), «مكية» and «مدنية», and the doors line in the ayah's sheet.

The owner and Claude go through every screen to agree what it shows, where its data comes from, its states, and where each action leads. The design, `design/v10/`, is the visual source of truth; this page records the decisions on top of it. Open design questions go to [design-requests.md](../design-requests.md).

> **Design v8 (2026-12-02, ADR 0022)** replaces v7 as the UI; the v7 note below still holds where v8 does not change it.
>
> **Design v7 (2026-11-28, ADR 0018).** The UI now follows `design/` v7: four tabs, the mini player, and the v7 screens. The behaviour agreed below still stands; where v7 differs on fonts, word tap, «تلاوة», the player options, the search types, the first-APK features, the name or analytics, ADR 0018–0020 record the owner's decisions. Screen names below are the v5 ones.

## Design v10: the screens as built

Each v10 screen's decisions are written here when it is built. The sections after this one are the history of earlier designs. They cite the design files of their time (`design/SCREENS.md`, `DESIGN §n`, `DECISIONS #n`), which left the tree on 24 December 2026; what each name means now is in [the rules of copy and accessibility](../guides/copy-and-accessibility.md), §6.

### The main page (H1, H1c) and the app's one history

Built 23 December 2026. The board draws it; these are the decisions on top of the board.

- **The app opens on the main page,** and it is the bottom of the app's one history. Back there closes the app. There is no tab bar.
- **The head's line** is the night of the month with the month's known name («الليلة ١٥ من رجب») once a city is chosen on the Moon page, and it follows a new choice at once. Without a city it is the phase's name («تربيع أخير»): a night starts at sunset, so it cannot be counted without a place. The board shows the night always; the data wins.
- **The moon in the head is the moon of its own page, small:** its surface, the soft edge of its light, and on the dark look the light around it (owner, 24 and 25 December 2026): see "The Moon page" below. On the light look it has no light around it. South of the equator it is drawn turned round, once the city says so.
- **The whole head opens the Moon page** (owner, 25 December 2026: "currently on main screen I have to tap on moon to open moon page, make it when we tap on the whole bar"). The moon, the app's name and the line under it are one target with one pressed look. The way to the account keeps its own target, 8 from it, and the two share no room at any text size.
  - **A screen reader is told one thing for the three:** the name, the phase, the night where it is known, and what the button does («البيت ، القمر: بدر ، الليلة ١٥ من ذو الحجة ، افتح صفحة القمر»; without a city «البيت ، القمر: بدر ، افتح صفحة القمر»). The app's name is still the page's heading.
  - **Until the moon is known** (a moment after the app starts) the head opens nothing.
  - **While the head is on screen the Moon page's own moon is made ready,** so the page a press opens has its moon in its first frame.
- **The moon is read again** each time the page comes back on screen, since a night may have passed.
- **The head is the visitor's (H1c)** until accounts exist (stage 5). Its chip says «حسابي» and opens حسابي; the board's «دخول» returns with sign-in.
- **ذِكر is open** (25 December 2026, with the version in which the radio plays), as the board's H1 draws it: its icon in its circle, its name in the colour of the page's words, and nothing at the row's end. A tap opens the ذِكر page (W2c). It was closed, with a lock, until then. Nothing is drawn on the row while the radio plays: no frame gives it a mark for that, and the radio's dock is on this page.
- **The main page has two places: قُرآن, its square, and ذِكر, its row** (the owner, 25 December 2026: "Also remove فرقان و ضياء tabs please keep quran and ذكر"). The board's other two rows, ضِياء and فُرقان, were drawn closed, with a lock, until that day; they left the main page and are not in the app. Whether and where they return is the owner's to say.
- **Nothing on the main page is closed,** so nothing on it says «قريبًا»: the line of confirmation that answered a tap on a closed place left with the closed rows, and so did the count of such a tap (`locked_tap`; tracking plan v3.11). ذِكر's own page keeps its «قريبًا» for «تلاوة اليوم».
- **Upright, the page is the head, the square, then the row,** by the board's own gaps; the room under the row is empty.
- **At 200% text** قُرآن's square lies down as a row like the other, as the board draws it: two rows.
- **On a phone on its side** قُرآن stands beside ذِكر, each in its own size, so the first screen is whole (Z1): see "Every shape of screen" below.
- **A place whose screen is not built yet** says so, with the way back. No place leads to a dead end. (Every place the main page opens today is built.)

**One history**

- Every place opens on top of the one before it, and Back walks out the way you came in.
- **From the reader,** «ابحث» opens the search on top of the page, and Back returns to the page. The reader's bar has no way to the index of its own (Q2): Back leaves the reader the way it was entered, to the index, to the search's results, or to wherever the dock was tapped.
- **A notification** opens its page over the main page, so Back from it walks home.

**The dock (Q4b)**

Changed 25 December 2026 (ADR [0051](../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)). The owner, from his phone, 24 December 2026: "Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel. I'm not sure about this." The board's Q4b is no longer what is drawn.

- **It has play or pause, the words, and close at its end.** The words are the ayah being recited with the reciter under it; a tap on them opens the Mushaf at that ayah. The next ayah is no longer here: it is one tap away, in the reader, with every other control.
- **Close stops the recitation, and the dock goes,** whether the recitation was playing or paused. It is the same act as the close of the reader's player bar, and is counted the same: one `audio_stop` with the reason `user`. Its drawing is small and quiet (the × at 16, in `textMuted`), its target a whole 48, and a screen reader hears «أغلق المشغّل».
- **It shows on the main page and on every page of قُرآن:** the index with the shelf as its third tab, the search, «التنزيلات», a collection's own page, the page a note is written on, and the study pages when they come. On the Mushaf page the reader's own player bar takes that slot, so the two never stack.
- **It shows nowhere else:** not on the Moon's pages, حسابي, الإعدادات, «ما نحفظه عنك», «عن البيت», the sources, or the page of a required update. **The sound goes on there.** The nearest control is then one Back away, on the main page; on Android the phone's notification and lock screen hold play, pause and stop as well. This is the part the owner was unsure of, and the first thing to look at if he turns it back.
- **One function says where it shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app: a page added without one does not compile. Turning the decision back is a change to that function alone.
- It shows while a recitation is under way, playing or paused, and takes the app's look.
- **While the sound is being fetched** (owner, 23 December 2026), here and in the reader's player bar: from the tap until the first sound, a ring turns around the play button, and again whenever the sound stops to fetch more, or the next surah's file is on its way. The button is the pause for as long as the wish is to play, so a press while it loads pauses: what was being fetched stays ready and does not start by itself. A screen reader hears «يُحمَّل الصوت» as the button's state. With reduced motion the ring is still. A recitation that cannot be fetched says so as before, and the ring goes.
- **A sound that fails ends the recitation, and says so** (25 December 2026). It fails when its surah cannot be fetched, and when the phone's player gives up on the file, at its opening or in its middle: the connection lost while it is fetched, or a file that cannot be played. Either way the recitation is over, once: the ring goes, the button is play again, and nothing is tried again by itself.
  - **In the reader** the line «الاستماع غير متاح بعد» says so and the player bar goes, as it did for a surah that cannot be fetched. No new words.
  - **Outside the reader** the dock stays with play, where the recitation failed. Play starts it again from that ayah, with the file fetched anew. The dock has no words of its own for a failure ([design-requests.md](../design-requests.md), "Decided, not asked").
  - **Before this,** a file lost in its middle left the button as the pause and the recitation under way, silent, without end: the phone's player keeps its wish to play after an error, and the app took the wish for the sound.
- **A call, or another app's sound, ends nothing** (25 December 2026; what the app did already, written down). The sound is the phone's to take. On Android the player is told the recitation is speech and is left to follow the phone's rules itself (`PlaybackService`; Media3's handling of audio focus):
  - **A call, or any sound that takes the phone for a time,** silences the recitation. The wish to play stands, so the button stays the pause, with no ring: nothing is being fetched. The recitation goes on by itself when the call is over.
  - **A sound that only asks others to lower theirs** (a spoken direction, a chime) silences it in the same way for that moment: a recitation is not played under another sound.
  - **Another app that takes the sound for good** (music started elsewhere) pauses it: the button is play, and it goes on when the person presses it. So does a headset pulled out.
  - **On the iPhone** a call pauses it (AVPlayer pauses itself). The app adds nothing when the call is over: if AVPlayer plays on by itself the recitation goes on, and if not it stands paused until the person plays on. Which of the two it does is to be heard on an iPhone.
  - None of these is an end, and none is counted as one. The silent time is not counted as listening.
  - Read in Media3's documents and source for the version in use, and in Apple's; not yet watched on a phone.
- The radio takes the same slot with its own dock ("The radio's dock" below). **A page that holds the sound's own control shows no dock** (ADR 0051): the reader for the recitation, ذِكر and the radio's page for the radio. A live will take the slot with its stage. Only one sound plays at a time ("One sound" below), so the two docks never show together.

**The player bar in the reader (Q4)**

Built 24 December 2026 as the board draws it; changed 25 December 2026 (ADR [0051](../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)). The owner, from his phone, 24 December 2026: "Also player design is not the best, with the x button." The board's Q4 is no longer what is drawn.

- A caption says what is playing: the surah and the ayah («البقرة ١٥٢») and the reciter («علي جابر»).
- **Under it are five controls, the recitation's alone,** each a whole 48 target, spread over the bar with play in the middle: repeat (off, the ayah, the surah), previous, play or pause, next, the speed (١×، ١٫٢٥×، ١٫٥×، ٠٫٧٥×). On the narrowest phone (320 dp) 13 lie between each two.
- **Close is not in the row.** It sits at the end of the caption's line, in the bar's corner: the × drawn small and quiet (16, in `textMuted`), in a whole 48 target that shares its room with no other. It stops the recitation and closes the bar, as × did. A screen reader hears «أغلق المشغّل».
- **The caption's line is 48 tall,** as tall as the close's target: a target of 48 in the corner cannot lie over the speed's target under it. So the bar is 98 tall at every text size (measured on its pictures); it was 75 at 100%, 82 at 130% and 93 at 200%. The page over it has that much less height while a recitation is under way. Measured at 100% ([quran.md](../testing/quran.md), "The page check"): on the two ordinary phones the page's own letters keep their size and its lines stand closer; on the narrowest phone (320 by 568) they are 6% smaller than under the bar before; a tablet and a phone on its side have the one-row bar, which is as tall as it was.
- **The caption never runs under the close.** A title too long for its line ends in an ellipsis before it; a screen reader still hears it whole.
- Where the bar is 420 dp wide or more (a phone on its side, a tablet) the caption sits beside the controls on one row, and close is the last thing on that row.
- **Nothing in the reader's player exists only as a long press** (brief, "Removed"): close is a control of its own.
- **No gesture closes the player.** A pull on the bar would sit beside the page's own swipes, and a recitation ended by a slip of the thumb is worse than one more button.
- The speed's text follows the text size only as far as its target holds it, so it never takes the room of the control beside it.
- **It takes the page's side** (25 December 2026): where «لون الصفحة» sets the page apart from the app, the bar is dark on a dark page and light on a light one, like everything else that stands on the paper («إعدادات القراءة», below). The dock keeps the app's look.

**«استمع حتى» and «مؤقت النوم»: what the player does (Q5's two listening rows)**

The player's part is built, 24 December 2026. The two rows are in the sheet of reading settings since 25 December 2026 («إعدادات القراءة», "The two listening rows", below); until the person chooses there, both settings hold what the design gives them.

- **«استمع حتى» says where a recitation that runs on stops by itself:** نهاية السورة (until the person chooses), نهاية الحزب, نهاية الربع, or آية أختارها. The surah, the hizb or the quarter is the one the ayah being recited is in. Before this, «استمع» on one ayah ran on from surah to surah, to the end of the Mushaf.
  - **It governs the recitation of one selected ayah,** which runs on from it. Several selected ayahs are recited exactly, and end with their last one, whatever the setting says.
  - **The stop is after the last word of the last ayah,** never inside an ayah. The player looks at the sound ten times a second, and looks again at the moment an ayah ends, so the next ayah does not begin.
  - **A hizb or a quarter that ends in the next surah is followed there:** the recitation crosses the surah's end, the next surah's sound is fetched as before, and it stops inside that surah.
  - **Where a part ends is the Mushaf's own data:** the surahs' lengths and the hizbs' quarters that the index lists. A part ends at the ayah before the next one begins. If that data cannot be read, the recitation ends with its surah.
  - **After the stop the player stays,** and says that the recitation finished: it did not fail, and nobody stopped it. Play then goes on from the next ayah, to the next end of the same kind (the next surah's end, the next quarter's). After the Mushaf's last ayah, play recites that ayah again.
  - **Changed while a recitation plays, it holds for that recitation** from the ayah being recited.
  - **«التالي» past the limit** takes the limit of the place it lands in, and so does a place reached from the lock screen: a recitation never runs on because its limit fell behind it.
  - **Play pressed outside the app after a stop** (the lock screen, the notification, a headset) is taken as the app's own play: it goes on from the next ayah, with its limit, its timer and its count. Sound is never left running with nobody following it.
  - **«التالي» on the Mushaf's last ayah stays on it.** It used to end the app.
  - **A repeat was asked for on the player and comes first.** A repeated ayah never reaches the limit. A repeated surah starts over at its end, also when the limit is that end; a limit that falls before the surah's end still stops there.
- **«آية أختارها»** is the last ayah recited. It can be in a later surah.
  - **An ayah before the one being recited is refused,** and the screen is told which ayah is being recited, so it can say so. The ayah being recited itself can be chosen: the recitation stops at its end. An address that is not an ayah of the Mushaf is refused too. A refusal changes nothing.
  - **It is for one listening.** Once a recitation has reached it, or starts past it, the choice is given up and the setting is «نهاية السورة» again, so the row always says what the recitation will do.
  - While nothing is recited, or a selection is, any ayah can be chosen: it holds for the next recitation that runs on.
- **«مؤقت النوم»:** متوقف (until the person chooses), ١٥, ٣٠ or ٦٠ دقيقة. What is chosen is kept, and holds for every recitation.
  - **The count starts when a recitation starts,** and is a moment on the clock. It holds while the app is in the background or the screen is off, and it goes on while the recitation is paused.
  - **When the time is up the ayah being recited is heard to its end,** and the recitation stops there. The player says that the timer stopped it. This holds for every recitation: one that runs on, a selection, a repeated ayah.
  - **Nothing starts it again but the person.** Play then goes on from the next ayah, and the count starts anew.
  - **Stopping the recitation ends the count,** and so does the recitation's own end. «التالي», «السابق» and a pause do not start it again. «استمع» on another ayah while one plays is a new recitation, with a new count.
  - **A time that runs out over a paused recitation** ends quietly: there is no sound to stop. Play after it starts a new count, so a person who presses play is not cut off at the first ayah's end.
  - **Changed while a recitation plays,** the new time counts from the moment of the choice, and «متوقف» ends the count.
  - **The time left** can be read for the row, in whole seconds. It is zero while the last ayah is heard out, and there is none while no timer counts.
- **Both are kept on the phone only.**
- **Counted** ([tracking plan](../analytics/tracking-plan.md), "When listening is counted"): `audio_play` when a recitation starts and `audio_stop` when it is over, with `finished`, `sleep_timer`, `user`, `other_sound` or `error` and the time it sounded. That time is what the phone's player itself says was heard: never a pause, the wait for the sound, a silence a call made, or anything after a file failed ("A sound that fails" and "A call" above). The two `setting_change` events are sent by the rows.

**Not built yet**

- **Choosing the ayah** for «آية أختارها». The player takes any ayah; no screen offers one yet. An ayah is best picked on the page itself: it will be chosen from the ayah's own «المزيد», in a later version.
- **`other_sound`** is built on the player's side ("One sound" below); no phone sends it until a page can start the radio.

**The radio: what its player does (the sound under R1, W2c and the dock)**

Built 25 December 2026, and since the same day started by the radio's card, its own page and stopped by its dock ("ذِكر", "The radio's own page" and "The radio's dock" below). Where "on air now" comes from is ADR [0052](../adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md)'s: it is worked out on the phone.

- **A station is a table and a start.** The table says, for each surah, which part of its file is on air: where it begins in the file and how long it lasts. The start is a moment at which the first surah began. From these two and the clock, every phone works out the same surah and the same place in it. Both are the same for every phone: a place on air is never worked out from the timings one phone happens to hold.
  - **The table is in the app** (ADR 0052). It is made when the app is built, from the reciter's own timings, the ones the `recitation` function answers with; the timings file itself is not in the app. A test holds the app's table to those timings surah by surah, so the two cannot part.
  - **A surah is on air from the beginning of its file to the end of its last ayah.** What is recited before the first ayah is on air too. The three surahs whose first ayah the timings start a little below zero (19, 23 and 30) are on air from zero, like the others.
  - **One whole loop is 25 hours, 24 minutes and 57.314 seconds** (91,497,314 ms) for the one station there is, علي جابر.
  - **Every loop began on 1 January 2026 at 00:00 UTC.** That moment is one number in the app. Changing it, or a station's table, changes what every phone plays at the moment its update is installed; neither is changed without saying so in the version's notes.
  - **Nothing is asked of anyone to know what is on air,** so a station is known with no connection, and no server learns who listens.
- **Whose clock.** The phone's, corrected (ADR 0052).
  - **Whenever the `recitation` function answers,** the answer's own time is read (its `Date` header, whole seconds), at the moment the answer's head arrives, and the radio's clock is that time from then on, counted on the phone's steady clock: the one that does not jump when the person changes the phone's time, and does not stand still while the phone sleeps. Any answer of the function teaches it, also one that refuses.
  - **With no answer yet** (every surah downloaded, or no connection) the phone's own clock is used as it is. A phone whose clock is wrong then plays another moment than its neighbours, without knowing; it is right again with the first answer.
  - **An answer's time is a moment the true time had surely reached:** it is cut to the second and was on its way for a moment. So a later answer is taken when it says a later time than the radio's clock does by then, and left alone when it says an earlier one; and what was learned more than an hour ago gives way to the next answer whatever it says.
  - **An absurd time is ignored:** one before 1 January 2026 or from 1 January 2100 on, and a header that is missing or not written as a server writes it. It is not compared with the phone's clock: a phone whose clock is days wrong is the phone this is for.
  - **It lasts as long as the app runs.** Nothing of it is kept on the phone. Only the radio reads this clock: the recitation's timer, the moon and everything else stay on the phone's own.
  - **A phone that is corrected while it plays** finds itself off the air at its next look, and joins the present ("Staying on the air" below).
- **Joining.** From the tap: the station is asked for, then the surah on air, then its file is opened. Only then is the place asked for again, so a file that opens late is joined where the air is by then, not where it was at the tap. If the air has gone on to the next surah meanwhile, that surah is opened.
  - A seek that itself takes time is aimed that far ahead, and the sound starts when the air arrives there.
  - **What is not taken off:** the wait between the seek and the first sound, when the file is fetched over the internet. It has not been measured on a phone. The stage's proof (version 14) measures it.
- **A surah's end.** The schedule decides when a surah is over, not the file. The player looks at the very moment of the change and goes on into the next surah; after the last surah comes the first.
  - **A sound that is a little behind the air** still has some of the surah left at the change. It is heard to the end of the surah's time in the file, so the last ayah is not cut, and the next surah begins that much later, joined where the air is. This holds up to 2 seconds behind. Further behind than that, the schedule wins and the rest is cut: a phone that far off the air has already been brought back once and could not be (below).
  - **A sound that is a little ahead of the air** reaches the surah's end before the change. It falls silent there, the next surah's file is opened in that silence, and it starts at the change, at its start.
  - **What a file holds after the surah's time is never heard.** With the reciter's timings as they are, some long surahs' files run 3 to 5 seconds past the last ayah's end.
  - **The gap at a change is the time the next file takes to open.** The engine holds one file at a time, so the next cannot be opened while the present one sounds. The next surah is joined where the air is once its file is open, and what was on air meanwhile is not heard on that phone. For a downloaded surah that is a moment; over the internet it is not yet measured. The source's answer for the next surah is asked for half a minute ahead, so only the file itself is waited for.
  - **Whether that gap touches an ayah depends on the table.** If a surah's time on air begins with what its file holds before the first ayah, the opening passes inside that part and no ayah is touched: 96 of the 114 surahs have 2 seconds or more there (5.4 seconds at the middle). The other 18 (surahs 16, 17, 19, 21, 23 to 27 and 29 to 37) have nothing before their first ayah in the timings, so there the first ayah's first moment is lost whatever the table says. If a surah's time begins with its first ayah, that is so for every surah. Hiding the gap altogether needs an engine that can hold the next file ready while one plays; ours cannot yet.
- **Staying on the air.** A sound that stopped to fetch more comes back behind the air by as long as it stopped.
  - **More than 2 seconds from the air, behind or ahead, the phone joins the present again.** What was on air meanwhile is not heard, as on any radio. The same holds when the phone's clock is moved.
  - **It is tried once.** If the phone is still off the air afterwards (a connection too slow to hold the present), it is left where it is until the surah's end, where it joins the air anyway. A phone is never made to jump again and again.
  - **Within 2 seconds nothing is corrected:** a jump is heard, a second is not. The number is ours until the owner sets one (the map's point 10).
- **Stop means stop.** There is no pause. Stop ends the sound and empties the player. A new start always joins the present, never the place where it stopped. A start while it plays joins the present again.
  - **A pause from outside the app** (the notification, a headset, another app's sound) is taken as a stop. Nothing brings the radio back by itself (the map's point 12 is open).
- **What it says:**
  - **off;**
  - **loading,** from the tap until the first sound, and again whenever no sound comes: the sound stopped to fetch more, or the next surah's file is on its way. It names the surah on air as soon as the station is known;
  - **playing,** with the surah on air and the one after it. It is said once sound is heard: the engine no longer waits and its place moves;
  - **failed,** when the station or a surah's sound cannot be fetched;
  - **no connection,** when that is why. It is known only when a request fails: nothing tells the app beforehand that there is no connection. A connection lost while a file plays is said as loading.
  - **Never the ayah.** What it says holds nothing finer than the surah.
- **The ayah on air** is worked out when it is asked for, for «افتح السورة التي تُتلى» alone ("The radio's own page" below): the place the schedule gives, read against the timings the surah's file comes with, the same ones the reader's recitation follows.
  - What is recited before a surah's first ayah counts as its first ayah.
  - When those timings are not on the phone and cannot be fetched, it is the first ayah of the surah on air.
  - It is the air's ayah, not this phone's sound's, which may be a moment off it; and it is worked out whether or not the radio plays.
  - It is never shown as a number on the radio's screens, and never sent.
- **A file lost in its middle is opened anew by itself, once** (the owner, 25 December 2026: "whenever possible to solve we should solve it"; [errors.md](errors.md), row L2). When the phone's player gives up on a file while it sounds, the radio says that it loads, opens the file again and joins the present: the listening goes on, and what was on air meanwhile is not heard. It is tried once for each loss: after sound has been heard again, a later loss is mended the same way.
- **A sound that cannot be had ends the radio, and says so.** That is: a surah that cannot be fetched; a file the phone's player cannot open; and a file that was lost, opened anew, and gave up again before any sound came. Then the radio is over, once: nothing sounds and nothing more is tried until the person asks. It says «no connection» when that is what the source said, and «failed» otherwise: the phone's player does not say why it gave up on a file, so that is never said to be the connection.
- **«مؤقت النوم», the radio's own.** It is another choice than the recitation's, kept apart on the phone; neither changes the other ("One sound" below).
  - **Its time counts from the start of a listening,** or from the moment it is chosen while the radio plays. The same time chosen again starts it over; «مطفأ» ends the count.
  - **When the time is up the ayah on air is heard to its end,** by the timings the surah's file came with, and the radio stops there. With no sound at that moment (its file is on its way) it stops at once, and so it does at a surah's end.
  - **It is counted on the phone's steady clock,** so a correction of the radio's clock in the middle does not move it.
  - **Nothing starts the radio again but the person.** The choice is kept, and counts anew with the next start.
- **Downloaded surahs are used first,** with or without a connection: the radio takes its sound from the same source as the recitation (ADR 0034), which gives the phone's own file when it has one.
- **It plays at the reciter's own speed,** whatever the recitation's speed was last set to.
- **Counted** ([tracking plan](../analytics/tracking-plan.md), "When the radio is counted"): a listening begins when the radio is asked for while it is not under way, and is over when the person stops it, its timer runs out, another sound begins or it fails. `radio_play` is sent once when it begins, with the control that asked (`dhikr`, `radio`), and `radio_stop` once when it is over, with `user`, `sleep_timer`, `other_sound` or `error` and the time it sounded. That time is what the phone's player itself says was heard: never the wait for the sound, a silence a call made, or anything after a file failed. A play asked for while it plays is the same listening. Nothing of the surah, the ayah or the station is sent.

**Not built yet, for the radio's sound**

- **A play that comes from outside the app after a stop,** and what the notification and the lock screen offer (version 9).
- **A second station.** A station is a release for now (ADR 0052): a second reciter's table joins the app when his timings are studied.
- **Deleting a downloaded surah while the radio plays it.**

**One sound: the recitation and the radio never play together (ADR 0038)**

Built 25 December 2026 on the players' side, and met by a person since the version in which the radio plays, the same day.

- **One place knows which sound has the player:** none, the recitation, or the radio. A live joins them with its stage.
- **Starting one stops the other.** The one that was playing is stopped, not paused: nothing of it is left, as when the person stops it.
  - **The radio started over a recitation:** the recitation's player bar and its dock go, at the tap. A recitation that was paused, or had ended and still showed, goes the same way.
  - **A recitation started over the radio:** the radio is off, at the tap.
  - **The sound that gives way falls silent at the tap,** not when the new sound is ready: the player is emptied before the new sound is fetched.
- **Nothing returns by itself.** When the sound that took over ends or is stopped, the one it stopped does not come back (the map of stage 4, point 19, is not decided). The person starts it again; the radio then joins the present.
- **The recitation's speed is its own.** The radio always plays at the reciter's speed. The speed the person chose is kept while the radio plays, also when it is changed meanwhile, and the next recitation has it.
- **«استمع حتى» and «مؤقت النوم» are the recitation's own.** The count of the timer ends with the recitation the radio stopped, and never stops the radio.
- **Each sound has its own «مؤقت النوم»** (decided 25 December 2026; the map of stage 4, point 34). The recitation's is chosen in «إعدادات القراءة», the radio's on its own page, and each is kept apart on the phone: a person who falls asleep to the radio and reads with a recitation by day does not find one cutting the other short. The radio's stops the radio at the end of the ayah on air, as the recitation's stops a recitation at the end of its ayah.
- **A stopped recitation's controls touch nothing:** play, pause, the speed and close do not reach the radio's sound.
- **Counted** ([tracking plan](../analytics/tracking-plan.md), "When listening is counted" and "When the radio is counted"): a recitation the radio stopped sends its one `audio_stop` with `other_sound`, and a radio a recitation stopped sends its one `radio_stop` with `other_sound`. Neither is also counted as the person's stop.
- **Where a dock shows** is ADR 0051's rule for each sound ("The radio's dock" below). Whichever sound takes over, the other's dock goes at the tap.

**The reader's bars (Q2)**

Built 24 December 2026, as the board draws them. They replace the bar that held the surah's name, the gear and «الفهرس», and the page number in one piece.

- **The top bar** is on the page's paper: back at its start, search and ⋮ at its end. Each is a whole 48 target around the board's circle of 44, and stands where the board draws it.
- **The ⋮ opens «إعدادات القراءة»** (Q5), and that is the name a screen reader hears for it.
- **The switch «قراءة ، دراسة» is not drawn yet.** It joins with «دراسة» (stage 3): a control whose place does not exist is not drawn, greyed or locked. Until then the middle of the bar is paper.
- **There is no «الفهرس» in the bar,** and the surah's name is no longer a button. Back leaves the reader the way it was entered ("One history" above).
- **The line over the page** says the surah open at the top of the page at its start («سورة البقرة») and the place at its end («الجزء ٢ ، الحزب ٣»). The quarter is no longer said: the board's line has none.
  - It belongs to the page, not to the bars: each page carries its own line, which turns with it.
  - A page that is not there yet keeps the room of its line, so nothing moves when the page comes.
  - The surah is a heading for a screen reader.
- **The page bar** has «الصفحة ٢٣» at its start and «من ٦٠٤» at its end.
- **Both lines** are in `caption`, in the page's quiet colour (`mushafPage.muted`).
  - They stand in line with the verse: at the page's own margin, the narrow one or the wider one of «الهوامش».
  - They follow the text size, as all the app's words do. On the narrowest phone at the largest text, with the wider margin, the longest places do not fit beside the surah: the place then goes under it, still at the line's end. Nothing is cut or broken in its middle.
- **The paper around the page** is the board's: 6 above the line over the page, the page's first line straight under that line, and 6 under its last line. It was 8 above and below the page.
- **On a phone on its side (Z2)** the form is as before: the top bar lies over the top of the page, which is scrolled. The line over the page is the head of what is scrolled, under the bar's room, and the page bar follows the last line. Both stand at that form's margin of 32. How the bar leaves is in the next part.
- **The room left to the page.** The top bar no longer grows with the text, since it holds no words. On a screen where the page is fitted to its height, what the bars and lines take is in "The page check" of [the Quran's testing page](../testing/quran.md).
- **Not in this version:** the fonts' progress line moving under the top bar (Q10b, with «التنزيلات»). «لون الصفحة» changes the page's colours alone since «إعدادات القراءة» was built (below).

**The reader's bars hide by themselves (Q2, Z2)**

Built 24 December 2026, by point B.6 of the design's answers. Where that point is silent, what was chosen is in [design-requests.md](../design-requests.md), "Decided, not asked".

- **The top bar is the one that leaves:** back, search and the ⋮. The line over the page and the page bar belong to the page and always stay. The recitation's player bar is not the page's bar and stays too.
- **When it leaves:**
  - 4 seconds after the last touch on the screen. Every touch starts the 4 seconds again, whatever it touched, and they do not run while a finger is on the screen.
  - When a page is turned, by a swipe or by the recitation moving on to the next page.
- **A tap outside the words:**
  - With an ayah selected, it clears the selection, as before, and leaves the bar as it is.
  - With none selected, it hides the bar if it shows, and shows it if it is hidden.
  - Outside the words is the paper around the words and between them, the line over the page, the page bar, and the top bar's own room, between its controls and when it is hidden. The player bar is not: a tap on it between its controls does nothing.
  - A tap is a finger that came down and went up in one place. A finger that moved is not one, also where nothing scrolls.
- **A tap on an ayah** selects it, and brings the bar back if it was hidden.
- **What holds the bar.** While any of these lasts the bar does not leave, by the wait, by a page turn or by a tap:
  - an ayah is selected;
  - a sheet is open;
  - a line of confirmation shows;
  - the page on screen is loading or could not be opened;
  - TalkBack or VoiceOver is on.

  Each of them also brings a hidden bar back. When the last of them ends the bar is still there, and the 4 seconds start again.
- **The page never moves.** A hidden bar keeps its room: the page is fitted once, with that room counted, and its letters and lines are the same with the bar and without it. The bar fades out and in, in `motion.base`; with reduced motion it goes and comes at once.
- **Hidden is hidden at once,** for a finger, a keyboard and whatever reads the screen: from the moment the bar starts to fade its controls cannot be pressed, focused or read.
- **With a screen reader the bar never hides.** A person who cannot see where the paper is cannot tap it to bring the bar back. The app asks the phone (`ScreenReader` in `core:platform`: TalkBack's touch exploration on Android, VoiceOver on iPhone) and follows the answer while the reader is open: turned on while the bar is hidden, it brings the bar back.
- **Back leaves the reader in one press,** whether the bar shows or not. A selection or an open sheet still takes Back first, as before.
- **On a phone on its side (Z2)** the rule is the same. Until this version the bar left while reading down and came back on scrolling up or on a page turn. Now scrolling does neither, and a page turn hides it. The bar lies over the top of the scrolled page: while it is hidden its place is the page's, and the words under it can be tapped.
- **«أخفِ الأشرطة وحدها»** is kept with the reading settings (`ReaderSettings.hideBars`), on until the person turns it off. Its switch is in «إعدادات القراءة» (Q5, below). Off, neither the 4 seconds nor a page turn hides the bar; a tap outside the words still does.
- **Nothing is counted here.** `setting_change` with `hide_bars` is sent by the switch.

**«إعدادات القراءة» (Q5)**

Built 24 December 2026, as the board draws it; its two listening rows on 25 December 2026. Where the board is silent, what was chosen is in [design-requests.md](../design-requests.md), "Decided, not asked".

- **The reader's ⋮ opens it,** and nothing else does in this version: it is the reader's own sheet, and the index's menu does not hold it.
- **What it holds, in order:** the title; «لون الصفحة» (كالتطبيق، فاتح، داكن); «الهوامش» (ضيقة، عادية); then one list of five rows: «استمع حتى» and «مؤقت النوم», each with what is chosen under its name and an arrow ("The two listening rows", below); «أبقِ الشاشة مضيئة» with its switch; «أخفِ الأشرطة وحدها» with «بعد ٤ ثوانٍ» and its switch; and «التنزيلات» with one line that says where the Mushaf's pages are, and an arrow.
  - «الهوامش» is not on the board. It is built, so it stays (design answers, "One printing"), right after «لون الصفحة», with the page's other look.
  - A switch is its whole row. A screen reader hears the row's name and «مفعّل» or «مغلق»; each label over a choice is a heading, and the chosen part says that it is chosen.
- **Every change applies at once and is kept on the device** (`ReaderSettings`; the two listening rows in the player's own settings, `ListeningSettings`). Choosing does not close the sheet.
- **The look is read before the reader draws anything:** its page never opens in one look and jumps to another. The page's colour is read before the app draws at all, with the app's own look.
- **«لون الصفحة» changes the Mushaf page's own colours, and nothing of the app's look.** «كالتطبيق» is the default: the page is light in a light app and dark in a dark one. «فاتح» and «داكن» give the page its light or dark set whatever the app's look (`mushafPage`, eight colours a side).
  - **With the page:** its paper and ink, the bands behind a selected and a recited ayah, the surah band, the frame of pages 1 and 2, the line over the page, the page bar, the line of the fonts' progress, and the top bar's icons, which are drawn on the paper.
  - **On the page's side too,** since they stand on the paper: the words and the button of a page that could not be opened, the focus ring of the top bar's controls, the ayah bar and the line of confirmation, which are filled with the ink of the ground under them, and the reader's player bar, which stands in the page's own column between the page and its page bar. On a dark page in a light app they look as they do in a dark app: a dark page does not carry a white player bar.
  - **The app's look, as everywhere:** every sheet, «إعدادات القراءة» itself included. A sheet comes over the scrim, not on the paper. The dock is the app's too.
  - **Behind the phone's own bars,** in the reader, the ground is the page's paper in that colour, and the bars' icons are light on a dark page and dark on a light one. Outside the reader both are the app's, as before. On the iPhone the icons do not follow the page yet (below).
- **«أبقِ الشاشة مضيئة» is on until the person turns it off.** While it is on, the phone does not dim or lock by itself as long as the reader is the screen in front.
  - It is let go the moment the reader is left (Back, or another page opened over it, such as the search or «التنزيلات»), the moment the app goes to the background, and the moment the switch is turned off. It is held again when the reader comes back to the front.
  - An open sheet of the reader does not let go: the reader is still the screen in front.
  - A recitation that goes on outside the reader does not hold the screen.
  - The app asks the phone through `ScreenAwake` in `core:platform`: the keep-screen-on flag of the app's window on Android, which asks for no permission and which Android drops with the window; the idle timer on the iPhone.
- **«أخفِ الأشرطة وحدها»** is the switch of what "The reader's bars hide by themselves" describes: on until the person turns it off. Off, neither the 4 seconds nor a page turn hides the top bar; a tap outside the words still does. Turned on again, the bar waits its 4 seconds once the sheet is closed.
- **«التنزيلات»** closes the sheet and opens that page over the reader; Back returns to the page. Its line says, in the words of the pages' row there: «الصفحات كلها على جهازك»; «يُنزَّل ، ١٢٠ من ٦٠٤»; «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤»; or «ينتظر الاتصال ، ١٢٠ من ٦٠٤». Until the phone has said how many pages it holds, the row has no line. It says nothing of the recitation.
- **What left the sheet:** «تنزيل الخط» with its line, its size and the choice «Wi-Fi فقط» or «أي شبكة». They are in «التنزيلات», which holds the app's one choice of networks. The reader's one question on mobile data now says so, in the words of Q10b: «نزّل صفحات المصحف», «نحو ٥١ م.ب تُنزَّل مرة واحدة ، لترى الصفحة كما طُبعت. ويمكنك تغيير ذلك من التنزيلات.»
- **Its size.** The sheet is as tall as what it holds and never more than nine tenths of the screen; on a short screen or at large text its content scrolls inside it (Z5). It has no main button, so nothing is pinned.
- **Other states.** Everything here is on the phone: nothing loads, nothing needs a connection or an account, and there is no empty form. A choice cannot fail in a way a person could act on.
- **Counted** (tracking plan, `setting_change`): `page_colour` (`app`, `light`, `dark`), `keep_screen_on` and `hide_bars` (`on`, `off`), `listen_until` (`surah_end`, `hizb_end`, `quarter_end`) and `sleep_timer` (`off`, `15`, `30`, `60`), once each time the setting changes. A choice made again is no change and sends nothing. «الهوامش» is not in the plan and sends nothing.

**The two listening rows (Q5)**

Built 25 December 2026. What the player does with the two settings is in "«استمع حتى» and «مؤقت النوم»: what the player does", above; this is the rows. The board draws each as a row that ends in an arrow, and does not draw where the choice is made: what was chosen is in [design-requests.md](../design-requests.md), "Decided, not asked".

- **The rows** stand first in the sheet's list, as the board orders them: the row's name, under it what is chosen in the row's quiet second line, and the arrow at the row's end. A long value goes onto a second line of its own; the name is never cut and the arrow keeps its place.
  - They say what the player holds, read from its own settings, not what was last pressed. Until those are read the two rows are not drawn.
  - A screen reader hears the row's name, then what is chosen, and that it is a button whose press is «تغيير الاختيار».
- **A press opens the row's choices in a sheet that takes the place of «إعدادات القراءة».** It is the sheet of «أضف إلى مجموعة»: the row's name as its head, one list, and a still check on the choice that holds, which a screen reader hears as selected.
  - **A press on a choice** chooses it and comes back to «إعدادات القراءة», where the row says it.
  - **Back, or a tap beside the sheet,** comes back to «إعدادات القراءة» with nothing changed. So does a press on the choice that already holds, so there is always a way back on the sheet itself. One more Back closes the settings.
  - With reduced motion the two sheets change places at once, as every sheet does.
- **«استمع حتى» offers** نهاية السورة (until the person chooses), نهاية الحزب and نهاية الربع: the ends that need no picking. None of them can be refused by the player, whatever it is doing, so the sheet has no error to show.
  - **«آية أختارها» is not offered here.** An ayah is best picked on the page itself: it will be chosen from the ayah's own «المزيد», in a later version.
  - **If the player holds a chosen ayah all the same** (it can, and nothing in the app sets one yet), the row says it by its name, «آل عمران ، الآية ٢٠٠», and the sheet shows it as a fourth choice, «آية أختارها» with that name and the check. A press on it only goes back. Any of the three ends takes its place.
- **«مؤقت النوم» offers** متوقف (until the person chooses), ١٥ دقيقة, ٣٠ دقيقة and ٦٠ دقيقة.
  - **While a timer counts, the row says the time left** in place of what is chosen: «بقيت ١٢ دقيقة», in whole minutes, the minute under way counted («بقيت دقيقة واحدة» for the last sixty seconds). Once the time is up and the ayah being recited is heard to its end, it says «حتى نهاية الآية». The sheet says nothing else of the timer.
  - The row changes once a minute, never every second, and is not announced by a screen reader as it changes.
  - When the count ends (the timer stopped the recitation, the person stopped it, or the timer was turned off), the row says what is chosen again.
  - **The time chosen again while it counts starts its time again,** as any change of the timer counts from the moment of the choice. It is not a change of the setting.
- **Other states.** Both settings are on the phone: nothing loads, nothing needs a connection or an account, and there is nothing to be empty.

**Not built yet**

- **«الضغط على آية يفتح»** (أدوات الآية، الدراسة مباشرة): its second choice is «دراسة» (stage 3), and a choice of one is not a choice. Until then a tap on an ayah opens its tools, and `tap_opens` is not sent.
- **Picking an ayah for «استمع حتى»** («آية أختارها»): from the ayah's own «المزيد» on the page, in a later version. `chosen_ayah` is not sent until then.
- **The row in the index's ⋮ menu** (the brief gives that menu «إعدادات القراءة» too). The sheet is in the reader's part of the app.
- **The iPhone's status bar in the reader** keeps the app's side when «لون الصفحة» sets the page apart: its icons can be dark on a dark page. The iPhone gives the app the side of its whole window, not of its bars alone, and turning the window would turn the app's look with it.
- **The reader's question on mobile data in Q10b's look** (the two buttons as the board draws them), and the line of progress under the top bar: only its words changed here.

### The index, سورة and الجزء (Q1, Q1b)

Built 24 December 2026, as the board draws it. These are the decisions on top of the board.

- **قُرآن opens here.** The top bar has back, «قُرآن» and ⋮. Under it are the search field, the tabs, and the list of the chosen tab.
- **The field is a way in, not a field:** a tap opens the search with the keyboard up. Its words are the search's own, «ابحث ، أو اكتب سورة وآية», on one line, cut with «…» where the screen is too narrow for them.
- **The tabs are the ones whose lists exist:** «سورة», «الجزء», and since 25 December 2026 «المرجعيات» ("«المرجعيات»" below). The chosen tab has the line under it; a screen reader hears which one is chosen. Each list keeps the place it was scrolled to while another one shows.
- **«سورة»** lists the 114 surahs in order, with a band where each juz starts: over the surah a juz opens with, and after the surah a juz starts inside (so «الجزء ٢» and «الجزء ٣» follow البقرة). A band says the juz and its first page. It is a heading, not a button: a juz is opened from its own tab, by the first row under its band.
- **A row** has the surah's number in a circle, its name, its number of ayahs, and its first page at the end. The whole row is one button and opens the Mushaf at that page. There is no «مكية» or «مدنية», no arrow and no play button.
- **«الجزء»** lists the thirty juz, each under its own band (the juz and its first page), with its two hizbs in quarters: eight rows. A row has a pie, where the quarter begins, and its first page; it opens the Mushaf at that page. Where a hizb starts the pie is a whole circle with the hizb's number; then a quarter, a half and three quarters, filled clockwise from the top. The lists «الأجزاء» and «الأحزاب» of the old index are this one list.
- **A quarter says where it begins by reference,** «الأنفال ، الآية ٤١», in the app's font. The board draws the quarter's opening words, cut with «…»; a verse is never cut, so they are not shown.
- **A screen reader hears a quarter as** «ربع الحزب ١٩ ، الأنفال ، الآية ٦١ ، الصفحة ١٨٤»: the pie is a drawing, so its words are said in its place («الحزب ١٩», «ربع الحزب ١٩», «نصف الحزب ١٩», «ثلاثة أرباع الحزب ١٩»).
- **The name is written as the Mushaf writes it,** in the font of the reader's surah band, once that font is on the device; until then it is in the app's own font, on the same line, so nothing moves when the font comes. The font is read once, behind the app's first screen, so the index's first frame already has it. A screen reader is always given the name's letters.
- **A screen reader hears a row as** «الفاتحة ، ٧ آيات ، الصفحة ١». The number in the circle is not read; the name says which surah it is.
- **The ⋮ menu** is a sheet with one list, as the board draws a menu (L4e). It holds what exists: «التنزيلات». «إعدادات القراءة» belongs to the reader, which is another part of the app: it is reached from the reader's ⋮ only («إعدادات القراءة», above). The download button beside the title and the card «استمع دون اتصال» are gone.
- **While the index loads** the screen shows grey blocks in the shape of a band and its rows, but only once the wait has lasted 400 ms: the index is made ready behind the app's first screen, so they are rarely seen. They stand still.
- **If the index cannot be read** the list says «تعذّر فتح الفهرس.» with «أعد المحاولة». The index comes from the app's own data, so it has no empty form and never speaks of a connection.
- **On a phone on its side** (under 480 dp of height) the top bar stays; the field leads the list and scrolls away with it; the tabs stop under the top bar. Upright and on a tablet the top bar, the field and the tabs all stay and the list scrolls under them.
- **At large text** nothing is cut: a name wraps and its row grows, a tab's words wrap inside their part. A name in calligraphy is one shape and cannot wrap: where it is wider than its room it is drawn smaller, whole.
- **Counted** (the tracking plan): the tab a person chooses, `index_tab`, once per choice; and an index that cannot be read, `screen_state`, once per visit. Nothing about which surah is opened.

**«المرجعيات»: the shelf's tab, and one collection opened (Q1c, Q9, E1)**

Built 25 December 2026 (stage 3, versions 3 and 4 of [its map](stage-3-map.md)). The board draws the tab (Q1c) and the empty shelf (E1); it draws no page for one collection, so that page is ours. Notes joined the same day ("Notes", below). These are the decisions on top of the board; the ones the documents left open are logged in [design-requests.md](../design-requests.md), "Decided, not asked".

- **The shelf is the index's third tab,** «المرجعيات». Its list is `:feature:shelf`'s and the index is `:feature:quran`'s; a feature never depends on another, so the app's shell hands the shelf's list to the index ([modules.md](../architecture/modules.md)).
  - **Nothing of the shelf is made, read or drawn until its tab is chosen,** so the index opens exactly as it did. Once chosen, it is followed live: a bookmark set in the reader is on the shelf when the person comes back.
  - The index's head, field and tabs stay the index's. On a phone on its side the shelf's lines scroll under the tabs like the other two lists.
- **What it lists, in this order:**
  1. **«مجموعاتي للدراسة»,** with «جديدة» and its plus at the heading's end. The collections the person named are cards, two to a line: the collection's icon, its name, how many ayahs it holds («١٢ آية»). The last made comes first. «العلامات» is not one of them.
  2. **«علاماتي»,** the bookmarks, as one list: a bookmark icon, the reference, «الصفحة ٢٣ ، اليوم», an arrow. The last kept comes first.
  3. **«ملاحظاتي»,** the notes, as one list ("Notes", below).
- **A card opens that collection's page. A bookmark's row opens the Mushaf at its ayah,** lit, as a result of the search does.
- **Ayahs kept together are one row.** A bookmark is kept ayah by ayah, and nothing remembers that five were kept with one press. So it is read from what is kept: ayahs are one row, «الملك ١ إلى ٥» as the board writes it, when they follow each other in one surah with none missing and were all kept within two seconds of each other, which is what selecting several and pressing «علامة» does.
  - Ayahs kept one by one, some time apart, are a row each, also when they follow each other.
  - A run does not go past its surah's end: the ayahs of the next surah are a row of their own.
  - A bookmark taken off in the middle of a run leaves two rows.
  - The row opens at its first ayah, says the page of its first ayah, and the day its last ayah was kept.
- **A bookmark's day** is «اليوم», «أمس», then the weekday alone for two to six days ago («الجمعة»), then the day and its month («٣ أكتوبر»), with the year once that is more than half a year ago («٢٣ ديسمبر ٢٠٢٥»). A day is the calendar's, on the phone's own clock. A card says no day: Q1c draws none on a card.
- **What is on the board and not drawn,** each because its place does not exist yet (a control whose place does not exist is not drawn):
  - **The chips** «الكل», «العلامات», «المجموعات», «الملاحظات». Only «الكل» is drawn as chosen and no document says what the others show; nothing is drawn until there is a true set of filters.
  - **The rows of «ادرس»:** «البحث المتقدّم» (it has no page of its own yet) and «الآيات المتشابهة». Its third row, «ملاحظاتي», led to a page of the notes: the notes are on the shelf itself, as its third part.
  - **«الكل» beside «علاماتي».** The tab lists every bookmark itself.
  - **The count of notes on a card** («٣ ملاحظات»).
  - **Q9's list of the collections as rows, under the head «مجموعاتي»,** with its line «على هذا الجهاز ، بلا تسجيل دخول.»: nothing on Q1c leads to it. It waits for a way to it; the cards are the collections until then.
- **The empty shelf (E1)** is the tab's content while there is no bookmark, no collection and no note: «لا شيء هنا بعد», «علّم آية أو اكتب ملاحظة ، فتجدها هنا.», the board's whole sentence since a note can be written, and «افتح المصحف», which opens the Mushaf where the reading was left, or on its first page.
- **A part with nothing in it while another has** keeps its heading, with one line under it in place of its list: «اجمع آيات تدرسها في مجموعة ، فتجدها هنا.» under «مجموعاتي للدراسة», whose «جديدة» is the way; «علّم آية في المصحف ، فتجدها هنا.» under «علاماتي»; «اكتب ملاحظة على آية في المصحف ، فتجدها هنا.» under «ملاحظاتي».
- **«جديدة» asks for a name** in the same sheet as «مجموعة جديدة» in the reader, with the same rules ("The ayah bar, «علامة» and «أضف إلى مجموعة»" below): «اسم المجموعة», at most 40 characters, no two collections with one name, «أضف». The collection is made empty and its card comes first. Leaving the sheet makes nothing.
- **One collection opened** is a page of its own, over the index; Back returns to the shelf.
  - **The top bar** has back, the collection's name with how many ayahs it holds under it, and ⋮.
  - **Its ayahs are a list of verses** (ADR 0050): each whole, never cut, in the form chosen in الإعدادات, «عرض الآيات وأسماء السور», with one line under it that says where it is, «السورة ١ ، الفاتحة ٢ ، الصفحة ١», drawn as a result of the search is drawn, with nothing lit. In «رسم المصحف» the verse is at 0.85 of the page's letter, the size the design gives a collection's ayah (Q9r), where a result of the search is at 0.75. They keep the person's own order. A tap opens the Mushaf at the ayah.
  - **An ayah that has a note of its own** shows the note's first line under the line that says where it is ("Notes", below).
  - **The ⋮ at the end of an ayah's line** opens its menu: «ملاحظة», which opens the ayah's note; «حرّك لأعلى» unless it is the first, «حرّك لأسفل» unless it is the last; and «أزل من المجموعة». A move is one place. There is no pulling a row by a handle: the design's icons have no handle, and a menu works the same for a finger and a screen reader.
  - **The page's ⋮** has «أعد التسمية» and «احذف المجموعة». Both menus are words alone: the design's icons have none for renaming, so no row of these menus has one.
  - **«أعد التسمية»** opens the name's sheet with the name it has, and «احفظ». The rules are a new name's; the collection's own name is not "taken".
  - **«احذف المجموعة» asks first,** in a sheet: «حذف «آيات الصبر»», «تُحذف هذه المجموعة من جهازك ولا تعود. علاماتك تبقى كما هي.», «احذف» over «أبقِها». Deleted, its page closes and the shelf is there without it.
  - **«أزل من المجموعة» asks first:** «إزالة الفاتحة ٥ من المجموعة», «تخرج الآية من هذه المجموعة وحدها. علامتها ومجموعاتها الأخرى تبقى كما هي.», «أزل» over «أبقِها».
  - **Neither takes a bookmark off:** a bookmark and a collection are apart.
  - **A collection with no ayah** says «لا شيء هنا بعد», «أضف إليها آيات من المصحف ، فتجدها هنا.» and «افتح المصحف». It is still a collection: its ⋮ is there.
  - **A collection that is no longer there** (deleted, then the page restored after the app was killed) closes its page.
- **Other states.** Everything here is on the phone, so nothing speaks of a connection or an account.
  - **While the shelf or a collection is read,** grey blocks in the shape of what is coming, only once the wait has lasted 400 ms. They are rarely seen.
  - **If the shelf cannot be read** the tab says «تعذّر فتح المرجعيات.» with «أعد المحاولة»; a collection, «تعذّر فتح المجموعة.».
  - **A collection that cannot be read says why** (25 December 2026, [errors.md](errors.md), version 1): under «تعذّر فتح المجموعة.» stands the cause's own line from the app's one set of failure words, today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» after it once trying again has failed; then «أعد المحاولة». Work of the page that throws what nothing caught (an ayah that cannot be moved, a name that cannot be kept) is said the same way and does not close the app. Telling a person's own data that does not read from the Quran's, and keeping the sheet with what was typed, are version 6's. The shelf's tab gains its second line with the same version.
- **Shapes.** In the column of 560 like every page. From large text (150%) the cards stand one over the other; a long name wraps and its card grows. A collection's name in the top bar is one line, cut with «…» where it is too long for it, as every top bar's title is; the name is whole in the question that deletes it and in the sheet that renames it.
- **A screen reader** hears a bookmark as «البقرة ١٥٣ ، الصفحة ٢٣ ، اليوم» and a card as its name and its count, each one button; an ayah of a collection as where it is and then the verse's own words with their marks, whichever form is drawn; its ⋮ as «خيارات الفاتحة ٢», a button of its own; the page's ⋮ as «خيارات المجموعة».
- **The dock** shows under the shelf and under a collection's page: they are قُرآن's pages (ADR 0051).
- **Counted** (tracking plan, Q2, Q6, Q13): the tab chosen (`index_tab` `shelf`), a bookmark, a collection or a note opened from the shelf (`shelf_open_item`), a collection made there (`collection_create`), the collection's page as a screen (`collection`), and the dead ends, each once in a visit (`screen_state`): a shelf that cannot be read and one with nothing on it (`shelf`), a collection that cannot be read and one that shows with no ayah in it (`collection`). A visit of the shelf lasts until the index is closed; another tab chosen, or a bookmark or a collection opened, and back, is the same visit. Never which ayah or surah, and never a collection's name. Renaming, deleting, moving and taking out are not counted: no question of the plan asks for them.

**Notes (Q3b's «ملاحظة», Q1c's «ملاحظاتي», E1)**

Built 25 December 2026 (stage 3, version 5 of [its map](stage-3-map.md)). The owner, asked whether a note belongs to an ayah or to an ayah inside a collection: "I don't know you decide. I will use and see if it's useful." So the shape is engineering's, kept simple, and to be judged by use. The board draws the row «ملاحظة» of «المزيد» and the row «ملاحظاتي»; it draws no page to write one on. What was decided is logged in [design-requests.md](../design-requests.md), "Decided, not asked".

- **A note belongs to an ayah, or to a run of ayahs that follow each other in one surah.** Not to a collection, and it is not a bookmark.
  - **One note for a place.** «ملاحظة» on an ayah, or on the same run, that has a note opens that note to go on writing.
  - **An ayah inside a noted run is a place of its own,** with its own note or none. So seven notes can stand on five ayahs.
  - **Ayahs of two surahs have no note.** A selection across a surah's end has no «المزيد».
  - A note stays when its ayah leaves a collection, when a collection is deleted, and when a bookmark is taken off.
- **Plain text, up to 2,000 characters,** counted as a collection's name is. No formatting, no links.
  - It is kept without the empty lines at its two ends, and otherwise as typed.
  - **A note in which nothing shows is no note:** a field emptied deletes it.
  - A note is not shared or exported.
- **«المزيد» (Q3b)** is a sheet titled with the selection's place, «البقرة ١٥٢», or «الملك ١ إلى ٥» for a run, over one list.
  - **Its row is «ملاحظة»,** with the pen and an arrow. Under its name: «اكتب ملاحظة على هذه الآية» (for a run, «اكتب ملاحظة على هذه الآيات») while the place has no note; once it has, the note's first line, on one line, cut with «…».
  - A press closes the sheet and opens the note's page over the reader. The ayahs stay selected, so Back returns to them.
  - **«ادرس» is not drawn:** its place does not exist.
  - **What left the sheet:** علامة، شارك and انسخ, which the ayah bar has; and «نزّل تلاوة …», since a surah's recitation is asked for in «التنزيلات», which the index's ⋮ and «إعدادات القراءة» open.
- **The note's page** is a page of its own, not a sheet: a keyboard and a long text need the room.
  - **The top bar:** back; the place, «البقرة ١٥٢» or «الملك ١ إلى ٥»; and ⋮ once the place has a note.
  - **The ayahs,** each whole and never cut, in the form chosen in الإعدادات (ADR 0050), drawn as a collection's ayah is, with the line that says where each is. They are not buttons here.
  - **The field,** of several lines, under them: the board's tall field (A5). It grows with what is typed.
  - The ayahs and the field are one scrolled page: a long run scrolls, and the field follows it.
  - **On a place with no note yet the field is in use,** with the keyboard up, as soon as the page shows, and is brought into sight under ayahs longer than the screen. A note that is there is shown at rest; a press in the field goes on writing, from its end.
  - **The keyboard.** The page ends above it, as every page does, and the field in use stays in sight when the room shrinks around it.
- **Kept as typed.** There is no save button.
  - What is typed is on the phone **half a second after its key.** A key that comes while a keeping waits is kept with it, so typing on without a pause is never left unkept.
  - It is kept **at once when the app leaves the front,** since a phone may end an app it no longer shows; and **when the page is closed,** whichever way.
  - **A turned phone** keeps the page as it is. **An app ended by the phone** comes back to the note's page with what was typed.
  - **An app killed in front** (a crash, the power) keeps all but the keys of its last half second.
  - A page that only showed a note writes nothing, and one that could not be read deletes nothing.
- **The limit.** Far from it nothing is counted on the screen. From 1,800 characters the count stands under the field's end, «١٨٥٠ / ٢٠٠٠». At 2,000 the field takes no more, and the line under it says «حتى ٢٠٠٠ حرفًا.», which a screen reader hears as the field's fault.
- **Deleting** is «احذف الملاحظة» in the page's ⋮. It asks first, in a sheet: «حذف الملاحظة», «تُحذف هذه الملاحظة من جهازك ولا تعود.», «احذف» over «أبقِها». Deleted, its page closes.
  - **Its words leave the phone's file,** not only the list: the row is deleted, not marked, and what it leaves is overwritten ([the testing page](../testing/README.md#changing-what-the-app-keeps)).
  - A copy the phone's own backup made before stays there until the phone's next backup.
- **On the shelf, «ملاحظاتي»** is the third part, under the bookmarks.
  - **One line under its heading** says how many notes stand on how many ayahs, in the board's words: «٧ ملاحظات على ٥ آيات ، لك وحدك». An ayah under two notes is counted once.
  - **A note's row:** the pen, the place, the note's first line on one line, under it the day it last changed, and an arrow. The last changed comes first. A press opens the note's page.
  - A day is said as a bookmark's is.
- **On a collection's page** an ayah that has a note of its own shows the note's first line under the line that says where it is, with the pen, on one line. A press on it opens the note, not the Mushaf.
  - «ملاحظة», the first row of the ayah's ⋮, opens the same page, also for an ayah with no note yet.
  - A note on a run that holds the ayah is the run's, and is not shown on the ayah.
- **On the page of the Mushaf nothing marks a noted ayah.** The board draws no mark.
- **Other states.** Everything here is on the phone: nothing speaks of a connection or an account.
  - **While a note's page is read,** grey blocks in the shape of a verse's row, only once the wait has lasted 400 ms.
  - **If it cannot be read** the page says «تعذّر فتح الملاحظة.», under it the cause's own line from the app's one set of failure words ([errors.md](errors.md), row H5; today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» with it once trying again has failed too), and «أعد المحاولة». It has no field and no ⋮.
  - **A failure never takes a page whose field shows** ([errors.md](errors.md), rows H6 to H8): the page holds what the person typed. A keeping or a deleting that failed is the row under the field; anything else that fails then is written down and the page stays as it is.
  - **If what is typed cannot be kept** the line «تعذّر حفظ الملاحظة.» stands under the field with «أعد المحاولة». The words stay in the field, and the next key tries again. A note that cannot be deleted says «تعذّر حذف الملاحظة.» the same way.
  - A note's page has no empty form: a place with no note opens ready to write one.
- **Shapes.** In the column of 560 like every page. On a phone on its side the ayahs and the field scroll under the top bar. At large text nothing is cut: the place in the top bar is one line, as every top bar's title is.
- **A screen reader** hears the place as the page's heading; each ayah as where it is and then its own words, whichever form is drawn; the field by what it asks for; the ⋮ as «خيارات الملاحظة»; a note's row on the shelf as its place, its first line and its day, one button; and a note's line under an ayah as «ملاحظة» and then the line, a button of its own.
- **The dock** shows under a note's page: it is one of قُرآن's (ADR 0051).
- **Where it is kept.** In the person's database, in a table of its own, on the phone and in the phone's own backup when that is on, as «ما نحفظه عنك» says of notes. It never reaches us.
- **Counted** (tracking plan, Q4, Q6, Q13): «ملاحظة» pressed in «المزيد» (`ayah_action` `note`); a note's row opened from the shelf (`shelf_open_item` `note`); the page as a screen (`note`); a note written or changed, once in a visit of its page, with whether the place had none before (`note_save`); and a page that cannot be read (`screen_state`). Never a note's words, their length, or the ayahs it is on. Deleting is not counted.

**Not built yet, for notes**

- **«ملاحظاتي» inside «دراسة»** (Q8's third part) comes with «دراسة».
- **The count of notes on a collection's card** («١٢ آية ، ٣ ملاحظات»). A note is the ayah's; whether a card counts the notes of its ayahs is to be seen in use.
- **A page of all notes, and the chip «الملاحظات».** The shelf lists every note itself.
- **A mark on a noted ayah of the Mushaf's page.**
- **The words removed from a note that is kept** leave the database's file at once, and may stay in the database's own log of recent writes, where a phone keeps one, until that log is next reset. Deleting the note empties it.
- **Not seen on a phone:** all of this was built and tested on the developer's machine. The keyboard over the field, a real kill, and the iPhone are still to be looked at.
- **The iPhone's pictures** of these screens.

**Not built yet, for the shelf**

- **The page behind «حسابي»'s «مرجعياتي»** (A1, stage 5): the same list as a page of its own with a top bar. The row is not on حسابي yet, so the page has no way to it and is not made.
- **Putting an ayah in a collection from the shelf.** A collection is filled from the reader, by «أضف إلى مجموعة».
- **A bar that is a number:** how long the shelf, a collection and a note's page take to show was not measured (the map of stage 3, point 32).
- **A run of bookmarks is read from their times.** Five ayahs kept one by one within two seconds would also be one row; no finger is that fast, and nothing is lost if one were.

**The ayah bar, «علامة» and «أضف إلى مجموعة» (Q3, Q3c, Q3d)**

Built 24 December 2026, as the board draws them. Selecting is as before: a tap selects an ayah, a long press on another extends the selection, a tap on it again or Back clears it.

- **The bar** has, from its start: «استمع», «انسخ», «شارك», «علامة», «المزيد». It replaces the order استمع، احفظ، شارك، انسخ، المزيد and the word «احفظ».
  - There is no «مجموعة» button on the bar (Q3c says so). The way to the collections is the line that follows «علامة».
  - «المزيد» opens the board's sheet (Q3b) with «ملاحظة» since notes were built ("Notes", above). «ادرس» joins with «دراسة». It is on the bar while the selected ayahs are of one surah: a note is written on ayahs of one surah, and the sheet holds nothing else.
  - **The bar follows «حجم النص»** like every other word. It is a window of its own, and on Android it used to take the phone's text size only. At large text it wraps to two rows, as Q3 says, and it is never wider than the page less 8 at each side.
- **«علامة» saves at once** and the button says «محفوظة», with its mark filled. A second tap takes the bookmark off. With several ayahs selected it sets the bookmark on all of them, and says «محفوظة» once they all have it.
- **A bookmark is apart from the collections.** «علامة» puts the ayah in «العلامات» and nowhere else; taking it off leaves the ayah in every collection it is in. A collection's check does not make an ayah «محفوظة». Ayahs saved by earlier versions are bookmarks.
- **The line of confirmation is at the foot of the page,** 14 from its sides and 12 over what stands under the page (the page bar, or the player bar while a recitation is under way). It was at the top.
  - «حُفظت في العلامات.» carries «أضف إلى مجموعة» and stays five seconds. From large text the action goes under the words.
  - Every other line stays four seconds and has nothing to press: «أُزيلت من العلامات.», «نُسخت الآية», «نُسخت الآيات», and the lines about listening and downloads.
  - It is on the page, so a sheet covers it: it waits for the sheet to close, and its time starts then.
  - The saved line is about the selected ayahs: it goes when the selection changes or is cleared, so its action never has nothing to act on.
  - The ayah bar keeps clear of it: where the bar would stand at the page's foot (a selection that fills the page), it stands over the line.
  - A tap on the line does not reach the ayah under it, and a screen reader is told the line when it comes.
- **«أضف إلى مجموعة» (Q3d)** is a sheet over the selected ayahs, which stay lit under it. The ayah bar is hidden while it is open.
  - It lists the collections the person named, in the order they were made, each with the `layers` icon and how many ayahs it holds («٤ آيات»). «العلامات» is not one of them.
  - A collection that holds every selected ayah has a still check at its row's end; a screen reader hears that the row is selected. A tap puts the selected ayahs in, or, when it holds them all, takes them out. Nothing else of theirs changes.
  - The last row is «مجموعة جديدة». Before the person has any collection it is the only row.
  - The list is taller than its sheet's nine tenths only with many collections; then it scrolls inside the sheet like any other.
- **«مجموعة جديدة» asks for a name** in a sheet of its own, which takes the list's place. The board says it asks and does not draw it.
  - The sheet has the head «مجموعة جديدة», one field («اسم المجموعة») that is in use with the keyboard up as soon as it opens, a line under it, and the button «أضف», which stays at the sheet's bottom.
  - **A name** has at least one character that shows, once the spaces around it are left out, and at most 40 characters. The field takes no more than 40. Several spaces in a row are kept as one.
  - **No two collections share a name.** While the name typed is one the person already has, the line under the field says «لديك مجموعة بهذا الاسم.» and «أضف» cannot be pressed. Otherwise the line says «حتى ٤٠ حرفًا.»
  - «أضف», or the keyboard's done key, makes the collection and puts the selected ayahs in it. The list comes back with the new collection in it, checked.
  - Closing the sheet (Back, or a tap beside it) comes back to the list without making anything. What was typed is still in the field if «مجموعة جديدة» is pressed again, until the list itself is closed.
  - The sheet stands over the keyboard, as every page of the app ends above it.
- **Other states.** Everything here is on the phone: there is no loading to wait for, nothing to be offline for and no account. Until the collections are read (at once), the sheet shows its one fixed row.
- **Counted** (tracking plan, Q4 and Q6): that an ayah was selected (`ayah_select`), which action of the bar was used (`ayah_action`), a bookmark set or taken off (`bookmark_set`), a collection made (`collection_create`) and ayahs put in one (`collection_add`). Never which ayah or surah, and never a collection's name.

**Not built yet**

- **The way to put an ayah in a collection is only the saved line,** as on the board. For an ayah that is already «محفوظة», that means taking the bookmark off and setting it again. (The shelf lists the bookmarks and the collections, and renames, deletes and reorders a collection, since 25 December 2026: "«المرجعيات»" above. It does not put an ayah in one.)
- ~~**A note on an ayah in a collection** comes with notes.~~ Built: "Notes", above.
- **Nothing in Q3, Q3c or Q3d only opens the shelf or a collection's page,** so no control was left out for that reason. Left out for theirs: «ادرس», and the switch «قراءة ، دراسة» of the top bar.
- **What is typed for a name does not outlive the app being killed** while the sheet is open: it is kept with the screen's state, as the selection is, and not in what the phone saves for a killed app.

### A failure no page answers: the shell's line

Built 25 December 2026 ([errors.md](errors.md), "Nothing the net takes is silent"). The board has no frame for it; it is the board's line of confirmation, used as it is.

- **When.** A press on a page starts work, the work throws what nothing caught, and the page has no words of its own for it. The app does not close (errors.md, version 1); and so that the press is not met with silence, the shell says the cause's line over whatever page is in front: «حدث خلل لم نتوقعه.» for what nothing foresaw.
- **How.** The design system's `Toast`, at the bottom of the page's column, above the dock, with the page's own 16 at its sides. No icon and no button: the shell cannot do the page's work again, and the page under it is as it was, so the person presses again there.
- **How long.** The line's usual four seconds, then it goes by itself.
- **One at a time.** A failure that comes while a line stands takes its place, and its time starts over: three that fail at once are one line.
- **For a screen reader** it is a polite live region: said once, when it appears.
- **Never a second line.** A page that says its own failure (today «التنزيلات», a collection, and the search while words are in its field) is not answered for. The search with an empty field shows its recent searches and has no place for a failure's words, so there the shell says it.
- **Not for work behind the pages:** what the app does by itself at its start or while it is open (the downloads' start, making القرآن ready, the check for a newer version) is written down and never shown.
- **Counted** ([tracking plan](../analytics/tracking-plan.md), "When a problem is counted"): `problem` with the cause and the part `app`, once in a run for each different cause.

### One page gives way to the next

Built 24 December 2026. The owner, that day: "our motion in app was designed before the shape of the [app's] idea. I think we need to reset it, I don't like exit screen motion, does not feel that it blends. This app must be very wise for performance and feel." He was shown what the app did and three other ways, side by side, and took the first: "all cool for the new motion implement it."

- **What it was.** The app had never set this motion. It was the navigation library's own: on Android both pages faded through each other for 700 ms, so that two half-clear pages were seen at once; on the iPhone the same step was a 500 ms slide. Neither used the design's times, and neither stood still for a person who turned motion off.
- **Going in:** the page that leaves fades out first, in `motion.fast` with the `leaving` easing. The page that arrives then fades in over `motion.base` with the `standard` easing, moving a short step into its place. The two are never seen through each other. The whole change takes `motion.slow`, the design's time for "a page sliding".
- **Coming back** is the same, turned round: the page on top fades out with the same short step, and the page before fades in, still.
- **Which way.** A deeper page lies towards the end of the line: to the left in Arabic. It comes from there and goes back there.
- **Back under the finger** (Android's back gesture, the iPhone's swipe from the edge): the page before is there at once, underneath, and the page on top goes evenly as the finger moves, over `motion.slow`. A person sees where they are going and can change their mind.
- **Reduced motion:** the page changes at once. Nothing fades and nothing moves.
- **The same on Android and the iPhone,** in every place of the app: there is one history (above), so there is one motion.
- It lives in the design system (`PageChange`), and the shell hands it to the navigation's display. A screen never sets it.

**The other movements, read again the same day.** Sheets, the reader's bars, the turning ring and the on-air dot already took the design's times and stood still with reduced motion. Five did not stand still, and now do: a switch's thumb, a chip filling, the wash of a press, the reader turning by itself to the page being recited, and a scrolled page bringing the recited line into view. The last two also take `motion.slow` in place of the library's own spring. The theme hands the answer down (`LocalReducedMotion`), so a small movement inside a component needs no screen to pass it along.

**What a page costs as it arrives** (measured and worked on, 25 December 2026). The bar is `docs/guides/quality-bar.md`'s: "any screen transition: no dropped frames".

- **On the emulator** (version 0.11.0, the published build, nothing else running; the emulator's numbers, not a phone's): from the main page into قُرآن and back, twenty times, twice. 13.7% and 13.9% of frames took longer than a frame, about three at each change; median 19 ms, 90th percentile 30 ms, 99th 44 and 40 ms. Scrolling the index: 3.1%, median 17 ms, 99th 26 ms. The second round was no better than the first, so each change does real work in its first frames.
- **On the developer's machine,** `ArrivingPageSpeedTest` now reads seven arrivals frame by frame ([testing/README.md](../testing/README.md), "Speed on the developer's machine"). Its times are that machine's main thread composing, measuring and laying out; nothing is drawn. They compare before with after and show which frames are heavy. They are not a phone's times.
- **Every arrival has one shape.** The press; a frame in which the history changes; **the frame in which the arriving page is composed and laid out, which is the heavy one,** and falls inside the leaving page's fade; a frame in which what the page read arrives; then about twenty frames in which only the motion runs (a tenth of a millisecond to one, each); and, when the change is over, a frame in which the page that left is taken down (2 to 5 ms there).
- **What an arrival asks for:** the index, the main page and حسابي run no statement and read no file as they arrive: the index is kept from the first time it is built, and the words of the screens are kept once read. The search runs 2 statements, the Moon page 3, الإعدادات 6, the reader 26; none on the main thread.

**Found and removed**

- **A downloaded font was read from its file again by every screen that drew with it,** on the main thread, as the screen was composed: the surahs' names in the index, and in the reader each page's own font, the first page's (for the basmala) and the surahs' names, once for each of its three pages. A font's file is now read once and the family kept (`KeptFamilies`, Android): the surahs' names for as long as the app runs, and the eight pages asked for last, about a megabyte of files held open. In the index's heavy frame the reading alone was a fifteenth of the main thread's samples; none are left.
- **The reader laid out three pages where one is seen.** The pages beside the open one are kept ready for a swipe, and were laid out in the same frame as the open page. The reader now arrives with its open page alone; the two beside it follow once it has arrived, after the time a page takes to arrive and each in a frame of its own, the next one first. A page that is moved before that, by a finger or by the recitation, has them at once, so a swipe never meets an empty page.
- **The reader laid a page out twice when its font was on the phone:** first in Digital Khatt, then, a moment later, in its own font. A page is now shown together with the first word about its font, so it is laid out once, in the font it keeps, and never changes its letters after it is seen.

**The numbers, before and after** (that machine, busy with other work; before and after run in turn, twice; each number is the middle of ten arrivals, in milliseconds; with the Mushaf's own fonts on the device, as most people have them)

| Arrival | All its frames, before | Its heaviest frame, before | All its frames, after | Its heaviest frame, after |
|---|---|---|---|---|
| main page → قُرآن's index | 23.9, 21.2 | 8.7, 6.6 | 19.4, 16.4 | 5.2, 4.7 |
| قُرآن → main page (back) | 22.3, 21.7 | 7.2, 6.9 | 21.5, 20.6 | 6.3, 5.4 |
| the index → the search | 24.6, 20.1 | 6.5, 6.0 | 32.4, 30.7 | 9.4, 6.8 |
| the index → the reader at a page | 51.1, 53.7 | 15.6, 18.9 | 54.8, 45.4 | 11.4, 9.8 |
| main page → the Moon page | 17.2, 16.5 | 3.1, 2.7 | 17.9, 19.6 | 3.3, 3.2 |
| main page → حسابي | 19.6, 19.4 | 3.8, 4.8 | 22.4, 21.9 | 5.2, 4.4 |
| حسابي → الإعدادات | 25.6, 24.5 | 5.9, 5.8 | 26.0, 24.2 | 6.1, 5.5 |

- **What these show.** Two runs of the same code differ by up to a third on a busy machine: the search, which nothing here changed, read 20 to 32 ms. So only two differences are ones the measure can show. The reader's heavy work no longer falls in the leaving page's fade: before, two frames in a row there took 15 to 19 ms and 9 to 12 ms; after, one takes 6 to 9 ms, and the two pages beside follow after the change in frames of 6 to 11 ms each. Without the Mushaf's fonts, where three pages in Digital Khatt were fitted in one frame, the reader's heaviest frame went from 23.4 and 22.8 ms to 15.4 and 13.9 ms. The index's heavy frame is lighter by about a third. The same machine at rest reads about half of every number here.
- **The reader does the same work in all as before, in more frames:** it is composed in 8 frames where it was 7, and none is as heavy as its heaviest was.

**The moon's new drawing** (25 December 2026; "The Moon page" below says how it is made). The moon is now a picture shaded from its surface, in the head of the main page and on the Moon page, the two pages this measure walks. What it must not do is make either arrive heavier.

- **What an arrival does for its moon:** it finds the kept picture, and draws it. From the main page the Moon page's picture is made ahead, off the main thread, so the Moon page finds it. A moon whose picture is not kept draws a small picture made at once: 0.02 ms for the Moon page's, 0.16 ms for a month's thirty together, on that machine. Shading a picture takes 0.06 ms at the head's size and 0.8 ms at the Moon page's there, off the main thread (`MoonPicturesTest` prints them).
- **Held, and unchanged:** each of the two is composed in 5 frames, as before; the Moon page runs 3 statements and the main page none; neither reads a file as it arrives. The picture's arrival composes nothing.
- **The times, before and after in turn, twice** (that machine, busier than on the morning of the table above, with other builds waiting their turn; the middle of ten arrivals, in milliseconds; each cell is without the Mushaf's fonts, then with them):

| Arrival | All its frames, before | Its heaviest frame, before | All its frames, after | Its heaviest frame, after |
|---|---|---|---|---|
| main page → the Moon page, first round | 16.6, 23.9 | 3.4, 5.0 | 21.6, 23.8 | 4.4, 4.0 |
| main page → the Moon page, second round | 23.0, 20.9 | 4.6, 3.8 | 22.4, 28.0 | 4.7, 7.2 |
| قُرآن → main page (back), first round | 13.2, 29.4 | 3.5, 8.8 | 40.9, 24.6 | 12.7, 8.7 |
| قُرآن → main page (back), second round | 34.4, 23.2 | 10.4, 8.3 | 35.3, 25.4 | 11.5, 8.9 |
| main page → قُرآن's index, which nothing here changed, first round | 14.1, 33.0 | 5.3, 14.6 | 33.4, 29.8 | 9.2, 11.2 |
| the same, second round | 30.9, 32.8 | 7.9, 12.9 | 33.4, 26.1 | 9.7, 11.3 |

- **What these show.** The very first walk met a quiet machine: the index, which this change does not touch, read 14.1 ms there and 30.9 to 33.4 ms in the three walks after it. Past that walk no arrival differs by more than the index does. The fastest of each ten, which other work can only slow: the Moon page 12.1, 11.7, 16.0 and 13.7 ms before, 11.2, 11.5, 15.8 and 16.3 ms after. The measure shows no cost. It could not show one under a millisecond.

**Found and left**

- **The arriving page's own first composition** is what is left of the heavy frame: the index's is a dozen rows and some forty-five pieces of text, composed and laid out in one frame. Nothing in it was found to be done twice or without need. Making it lighter means composing a page before it is asked for or over several frames, which is a change to how pages are built, not a repair.
- **The page that left is taken down in one frame** after the change. It is the navigation's own work.
- **Settings are read from the database at each arrival** (الإعدادات, the reader's look, the Moon page), off the main thread, and arrive a frame after the page. Keeping them in memory would put that frame's work into the heavy frame, not remove it, so they are left.
- **The reader fits a page by measuring each of its words** on the main thread, about 150 on a full page: two fifths of the frame in which a page is laid out. A cheaper measure that gives the same widths is possible; it is the page's own fitting, which the whole-Mushaf page check guards, and is a change of its own.
- **Each reader reads the basmala's words again** (up to 6 of its 26 statements), off the main thread.

**Not known until it is measured on a phone:** whether a frame is dropped. The developer's machine draws nothing: what the two pages cost the graphics processor while each fades in a layer of its own, and what the arriving page's first drawing costs when it becomes visible, are in none of the numbers above. On a real phone, in the middle of the range, with the release build: the same seven arrivals, twenty times each, read from the phone's own frame times, and which frame of a change is late (the one the page is composed in, the first one it is seen in, or the one the page that left is taken down in).

### Every shape of screen: the column, the phone on its side, sheets (Z1, Z5, Z6)

Built 24 December 2026, on what the app has today. The rules are the design's (the answers file, "Sizes"); these are the decisions on top of them. Their numbers are the token file's: `size.columnMaxWidth` and `size.sheetMaxWidth` (560), `size.shortHeightBelow` (480), `share.sheetMaxHeight` (nine tenths).

**The column**

- **Every page but the reader keeps the phone layout, in a column in the middle, at most 560 dp wide.** The sides stay empty. The app's shell does it for every page, in one place, so a new page is in its column without doing anything. On a phone held upright the column is the whole screen and nothing changes.
- **The reader fills the width,** as before: its page says so to the shell.
- **The sides show the ground of the page:** the app's own, and the Moon pages' dark under a Moon page, where they come and go with the page.
- **The dock keeps to the column** under every page that has it (Z6: the bottom bar stays at the bottom of the column). The page of a required update (U4) is in the column too.
- **No screen is locked to one direction.**

**A short screen: under 480 dp of height**

- **The height that counts is the room a page has:** under the status bar, over the dock and over the keyboard. So a phone upright with its keyboard open is short too, as the design says.
- **The main page puts قُرآن beside ذِكر (Z1, for the page of two places; 25 December 2026):** the square at the start in its own size, 164 by 164; the row 12 from it, as high as a row is anywhere (72 at least), in the middle of the square's height; 6 under the head. Neither is stretched to the other: the board's Z1 has three rows that share the height of a square 190 wide, and one row as tall as that would be a second square (design-requests.md, "The main page of two places"). With the head, all of it fits a phone on its side without scrolling. Nothing else is rearranged.
- **It needs width as well as shortness:** the square stands beside its row only where the row keeps at least the width a 320 dp phone gives it, which is from 496 dp. A room that is short and narrow (a small split window) keeps the upright layout and scrolls.
- **At large text the square stays beside its row** on a short screen; it does not lie down as a row there. It is 164 at least and grows to what its name needs, so a name is never cut.
- **With a line under the head** (an update, the word about counting) the page may be taller than a phone on its side, and then it scrolls.
- **No other page has a short form of its own yet:** each keeps its layout in the column and scrolls under its top bar. الإعدادات and the Moon pages are pictured that way; the search, the downloads, حسابي, «عن البيت», the sources and «ما نحفظه عنك» are in the column by the same rule and have no picture on a phone on its side yet. The index has its short form: see "The index, سورة and الجزء" above.

**Sheets**

- **A sheet is never taller than nine tenths of its room,** so the page under it always shows.
- **What is taller scrolls inside the sheet, and the sheet's main button stays at its bottom (Z5).** This holds for every sheet without its doing anything: the sheet's content scrolls by itself. The sheets with answers keep them in place: before Android's question on installing (U3), before the phone's question on notifications (the update's and the moon's), the question on mobile data (the reader's and the downloads'), and deleting a surah's recitation.
- **A sheet whose content is a list that scrolls by itself** (the cities, the places of the advanced search) keeps its head in place over the list. **On a short screen the city sheet lets all of it scroll,** the row for the phone's place, the search and the cities together under the title, so the cities are not left a sliver.
- **A sheet is at most 560 dp wide, in the middle,** over the reader as well. **Its scrim covers the whole width,** the empty sides of the column too, and a tap anywhere on it closes the sheet.
- **Its scrim reaches the top of the screen,** behind the phone's status bar (25 December 2026). In version 0.11.0 the strip behind the status bar stayed light over a dimmed page, seen with «إعدادات القراءة» open on the emulator: the shell keeps a page under the status bar, a sheet is part of its page, and its scrim was as tall as the page. The shell now tells a page how tall that strip is, and the scrim covers it, on every page. A page that reaches the top itself (the Moon page) had it right. Under the sheet nothing changed: the sheet stands over the dock and over the strip behind the phone's navigation bar, which are not dimmed.

**Checked by**

- Tests that lay the real components out and read where everything is: the main page on five shapes of screen, a sheet's height, width, scrolling and pinned button, a tap on the scrim beside the column, the scrim's own bounds under a strip the height of a status bar; and the real shell on a phone on its side, where the pages keep to the column, a sheet is 560 in the middle and the reader fills the width. The real shell on a phone with a status bar (`SheetScrimJourneyTest`): the test's phone has none, so the window is told of one as Android tells it, the page is first seen to stand under it, and then the scrim of a sheet of the index and of «إعدادات القراءة» begins at the very top. The pictures have no status bar, so none of them shows the strip and none changed.
- Pictures on Android, as the board draws the two shapes: a phone on its side at 800 by 360 (light and dark, at 100, 130 and 200%) and a tablet upright at 800 by 1140 (light and dark). They are drawn for the pages whose layout answers to the shape: the main page (alone, and with a line under its head), الإعدادات, each Moon page, the Moon page's two sheets, and a sheet with two answers.

**Not built yet**

- **A page's top bar does not scroll away on a short screen.** The design lets the top bar of a page with nothing pinned leave with the page and come back on the first pull down. Today every top bar stays, as it does upright.
- The short forms of the live (Z3, Z4) come with the live. The reader on its side (Z2) is as built before.

### The app's own update (U1 to U6)

Built 23 December 2026, for the app handed out as a file (ADR 0041); the notification's states on 24 December. The store build and the iPhone app show none of it.

- **The line under the main page's head** carries the update: «تحديث متوفر» with «حدّث» (U1), «يُنزَّل التحديث ، ٤٠٪» with its bar (U2), «التحديث جاهز» with «ثبّت», and «تعذّر التحديث» with its reason and «أعد المحاولة» (U5). It is on the main page only, stays until the person updates, and never blocks the page.
- **A fourth reason** (25 December 2026, [errors.md](errors.md), version 1): when the update's own work throws what nothing caught, the app does not close; the line, the row in الإعدادات and the notification say «تعذّر التحديث» with «حدث خلل لم نتوقعه.» and «أعد المحاولة», which goes on from what is already on the phone. It is never said for a cause one of U5's three names.
- **The app asks for the latest version** each time it comes to the front, at most once in fifteen minutes, and in the background about twice a day.
- **«ثبّت» the first time** opens the sheet before Android's question (U3). «تابع» opens Android's screen; back from it, the install goes on by itself if the person allowed it. «ليس الآن» keeps the fetched file and its line.
- **From «ثبّت» until Android's installer is done** (owner, 24 December 2026: on his phone the installer took a while to show, and the app gave no sign it had heard the press). The line, the row in الإعدادات and the required update's page say «يُثبَّت التحديث» at once, with a turning ring where the button was, and keep saying it through Android's own question and its installing. If the person closes Android's question, or the install stops, «ثبّت» is back; if Android ends the install without telling the app, the app notices that too and does the same. The app's own part of the hand-over was measured on the emulator at a tenth of a second (an 8 MB file copied in 10 ms, Android's question on screen 80 ms after); what a phone adds to that is Android's.
- **A required update (U4)** takes the whole app: no screen, no dock, and Back opens nothing. While it downloads, the button becomes the bar with «يُنزَّل التحديث ، ٤٠٪» under it. When it stops, the reason takes the place of the page's line and the button says «أعد المحاولة»; the board does not draw this state.
- **The notification (U6)** is for a person who is not in the app. It is one notification, on its own channel «تحديثات البيت», with no sound and no vibration, and each state takes the place of the one before:

  | State | Title | Line | Button |
  |---|---|---|---|
  | A version the background check found | «تحديث متوفر للبيت»; a required update takes U4's «حدّث البيت لتكمل» | The version and its size: «الإصدار ٠٫١٫١ ، ٨٫٤ م.ب» | «حدّث» |
  | The file is coming | «يُنزَّل تحديث البيت» | The percent, «٤٠٪», and a bar | None |
  | The file is here and passed its checks | «تحديث البيت جاهز» | «الإصدار ٠٫١٫١. يُغلق البيت أثناء التثبيت.» | «ثبّت» |
  | It stopped | «تعذّر تحديث البيت» | The reason, one of U5's three | «أعد المحاولة» |

  - **It is told once for each version,** by the background check that found it, and only while the app is not on screen. A version the app learned of while it was open is not told.
  - **«حدّث» and «أعد المحاولة» fetch the file without opening the app.** The download runs as a foreground service, so it goes on while the app is not on screen; the notification shows its percent, at most once a second, and then how it ended. Pressed in a process that has just started, it first asks for the latest version, which brings back what was found before.
  - **While the file comes** Android is asked not to let the notification be swiped away. Up to Android 13 it stays; from Android 14 a person may swipe it, and it comes back with the next percent.
  - **«ثبّت» opens the app, which installs** as its own «ثبّت» does: the sheet before Android's question the first time (U3), then Android's own question. Nothing is installed from the notification itself.
  - **A tap on the notification itself** opens the app, in every state, as the person left it. That is the main page unless they left the app on another screen. U6 asks for the main page always; that is not built.
  - **It goes when the app comes to the front,** in every state. A download under way goes on, and the line on the main page carries it from there. It also goes when a check finds that nothing newer is left: the app was updated.
  - **Nothing is shown** while the app is on screen, to a person who does not allow the app's notifications, or once they turned «تحديثات البيت» off. The app asks for that leave once, the first time «حدّث» is pressed in the app (below).
  - **A download that is under way when the person leaves the app** is not taken up by the notification: it goes on only as long as Android keeps the app alive, and its end is told by the line the next time the app is opened (requests, round 4, point 8).
  - **If Android ends the app while the file comes,** the notification goes with it. What was fetched is kept, and the next «حدّث» goes on from there.
- **At large text (from 150%)** the line's button goes under its words, at the line's end.
- **After the install** Android closes the app. On some phones it opens again by itself, and on others it stays closed (the owner's Samsung). So the new version says that the update is done, in the update's notification: «اكتمل تحديث البيت», «الإصدار ٠٫١٫٧ ، اضغط لتفتح البيت.»; a tap opens the app. Not shown while the app is on screen, or to a person who does not allow notifications.
- **Leave to notify** (24 December 2026). From Android 13 an app's notifications are off until the person allows them. The first time «حدّث» is pressed in the app, on the main page's line or in الإعدادات, and that leave is missing, the download starts and a sheet comes up: «نخبرك بتحديثات البيت», «نحتاج إذن الإشعارات لنخبرك حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.», «اسمح» and «ليس الآن». «اسمح» opens the phone's own question. The app asks by itself once: after «ليس الآن», the leave is the person's to give in the phone's settings. The page of a required update does not ask.

### حسابي, الإعدادات, «عن البيت» and the sources (A1, A3, A8, U7, U8)

Built 23 December 2026, as a visitor sees them: accounts come with the live (stage 5).

- **The way in** is the chip in the main page's head. It says «حسابي», not the board's «دخول»: until sign-in exists, nothing signs in, and a chip that says so would not be true. «دخول» returns with accounts.
- **حسابي** has the rows whose pages exist: الإعدادات and «عن البيت». The person's name and picture, أسئلتي, مرجعياتي, «قواعد البيت», «رأيك» and خروج join with what they need.
- **الإعدادات** has the groups whose part of the app exists:
  - **المظهر:** حسب الجهاز, فاتح, داكن. The whole app follows at once, and so do the phone's own bars. The choice is kept on the device.
  - **حجم الخط:** six steps, 100, 115, 130, 150, 175 and 200%, added on top of the phone's own size; the two together never pass 200%. When the phone is already at 200% the slider stays at its first step and says «حجم الخط في هاتفك كبير بالفعل». The Mushaf page never follows it.
  - **التحديث**, last: the row of U7 with its six states (U8). «افحص الآن» asks at once. A check that cannot reach the place is not a failed update: the row stays «البيت محدَّث» and says «تعذّر الفحص ، لا اتصال الآن.» where the last check was. «ثبّت» installs the same way as the line on the main page, with the sheet before Android's question the first time. A copy that its store updates (the store build, the iPhone app) shows its version only.
  - **«النسخ المبكرة»**, a switch under the update's row, off until turned on (ADR 0043). Its second line says what it costs: «تصلك كل نسخة قبل الجميع ، فتكثر التحديثات.» On, the app also asks the earlier place, where every tried version goes before it becomes the newest for everyone. Either change asks at once: turned on, a version waiting there shows right away; turned off, a version heard of only there is taken back, with its download and its file, also with no connection. A version everyone is offered stays. A copy that its store updates has no such switch.
  - **الخصوصية:** one row, «ما نحفظه عنك», which opens that page. Its second line is «ما على هاتفك ، وما نعدّه» until accounts exist; the board's «اسمك ، وأسئلتك ، وما نعدّه» returns with them. «المحجوبون» and «احذف حسابي» join with accounts.
  - The other notifications join with what they switch.
- **The app opens in the look that was chosen:** nothing is drawn before it is read from the device, and Android keeps its splash until then.
- **«عن البيت»:** the mark, the name, the version in use, the one paragraph, «مصادر النص والصوت» and «ما نحفظه عنك». «قواعد البيت» joins with the live.
- **«ما نحفظه عنك» (A9)**, built 24 December 2026 with what exists today:
  - **«على هاتفك»**, the board's two rows, with one line under them: «تبقى على هاتفك ولا تصل إلينا. إن كان النسخ الاحتياطي في هاتفك يعمل ، حُفظت معه لتجدها في هاتفك الجديد.» The board's heading says «على هاتفك فقط». The owner was told on 24 December 2026 that the phone's own backup takes the shelf, the recent searches and the city with it (the app allows backup, and its rules leave out only the install's number), and chose to keep the backup and make the words true.
  - **«ما نعدّه»**, the designer's five rows and closing line (answers, round 3). The switch «ساعدنا بتحسين البيت» is on until the person turns it off. Its second line says which it is now: the board's words while on, and «… متوقف الآن ، وتشغّله من هنا متى شئت.» while off.
  - Turning it off stops the counting at once and forgets what the phone sent before (ADR 0048). Turning it on counts again.
  - **Since problems are counted too** (25 December 2026, tracking plan v3.10), the first row of «ما نعدّه» reads «الشاشات والأزرار ، وتقارير الأعطال وما يتعذّر», and under it «أيّها يُستخدم وكم ، وفي أيّ جزء من البيت يتعذّر شيء ولماذا ، كانقطاع الاتصال أو قلّة المساحة. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.» The lines are the analysis agent's; the owner is asked to confirm them ([design-requests.md](../design-requests.md)). The other rows hold as they were.
  - **The switch is kept in two places** (the same day): in the person's database and in a small file apart from it, outside the phone's backup. Either saying "off" is off, so a database that is lost or cannot be read never turns the counting on again. Turning it off stops the counting before the choice is written, so a phone too full to write it still stops; turning it on counts only once the choice is kept.
  - Nothing of the switch is drawn before it is read from the device.
  - **«عندنا», «لا نحفظه أبدًا» and «احذف حسابي»** speak of an account and of the live, and join with them (stage 5). So does the line a person who holds a role sees in place of the switch.
  - **«ليصلك خبر التحديث»** (ADR 0049), in the app that updates itself: one row, «رقم عشوائي لهذا التثبيت», with «عند خدمة الإشعارات ، ليبلغ هاتفك خبر النسخة الجديدة فور نشرها. لا اسم ولا رقم هاتف.» It stands between «على هاتفك فقط» and «ما نعدّه», and does not depend on the switch.
  - **A build that counts nothing** (a developer's build, the iPhone app for now) shows no «ما نعدّه»: the page never says the app counts when it does not.
- **The line that says counting is on (H1f)**, built the same day: the designer's words and two equal buttons under the main page's head. Since 25 December 2026 its sentence names the crash reports too: «أعداد مجهولة ، وتقارير الأعطال ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» (the board's has no «وتقارير الأعطال ،»; [design-requests.md](../design-requests.md)). Never the first time the app is opened; from the second time, until one of the two buttons is pressed; then never again. «افتح الإعداد» opens «ما نحفظه عنك»; «حسنًا» closes the line. Neither changes the switch. The update's line comes before it. It is not shown once counting is off, or in a build that counts nothing. From large text (150%) the two buttons stand one over the other.
- **«مصادر النص والصوت»** lists what the app holds from others, as `THIRD_PARTY.md` does: what it is, whose it is, and on what terms. A name in Latin letters keeps its place in its line.
- **What a version brings** (owner, 24 December 2026: "can we write what's in the update in the app after it finds there's a newer version?"). The words are the release's own, one line, written when the version is tagged. They show wherever a found version waits for the person: under the update's line on the main page while it says «حدّث» or «ثبّت»; in الإعدادات as a row «في هذا الإصدار» under the update's row; and in the update's notification when it is opened out. A version that says nothing shows nothing more.
- **The ready update's words** are «الإصدار ١٫١. يُغلق البيت أثناء التثبيت.», not the board's «ويفتح من جديد», until the install is tried on the emulator (requests, round 4, point 1).

### The search before typing, and a typed place (Q6c, Q6b)

Built 24 December 2026, in v10's look. How a text is searched, and which texts are places, is as before ([search-rules.md](search-rules.md), §8); this is what the screen draws before anything is typed and for a place.

- **Before anything is typed** the screen shows the person's recent searches under the line «آخر ما بحثت عنه»: the newest first, twenty at most, as slim rows that run from one side of the screen to the other.
  - **A tap on a row** searches for its words again, and they lead the list from then on.
  - **× at a row's end takes that one search out of the list,** at once and without a question. The others keep their order. A screen reader hears «امسح الصبر والصلاة».
  - **«امسح» at the line's end** takes them all.
  - **With none kept, nothing is drawn under the field:** no line and no words in their place. The field's own words invite.
  - They are kept on the phone only.
- **«افتح سريعًا» and its chips are not drawn.** The board's six are example data, and the app has no list of its own to fill them with: it does not keep what a person reads (brief, §5). See [design-requests.md](../design-requests.md), "Decided, not asked".
- **«بحث متقدم» ends the screen's first line,** under the field, before typing as after: see "The results of a search" below.
- **A text that is a place** shows one slim row that opens it. The keyboard's search key opens it too, except a surah's name, which may also be a word.
  - **Its words:** «افتح الرحمن ٥٢», «افتح البقرة ٢١٩–٢٢٠», «افتح سورة الرحمن», «افتح الصفحة ٢٥٥», «افتح الجزء ٢٩», «افتح الحزب ٥٧».
  - **At its end, where the place is,** as the index has it: an ayah says «الآية ٥٢ من ٧٨»; a run of ayahs, «الآيات ٢١٩–٢٢٠ من ٢٨٦»; a surah, a juz and a hizb say the page they open at, «الصفحة ٥٣١». A page has said its number, and says nothing more. From 150% text this goes under the row's words, in line with them.
  - **«اكتب سورة وآية لتفتحها مباشرة.»** stands under the row while the place is all the text finds. Over results (a surah's name that is also a word of the Quran) it is not shown.
  - **The ayah is not drawn under its row,** as the board does not draw it: the row opens its page with the ayah lit. Before v10 a typed ayah was also shown in a card.
  - **A number alone is a page** (search-rules, §8), where the board's caption says "that page or juz".
- **Other states.** The recent searches are read from the phone, so there is nothing to wait for and nothing that can fail on the screen; a kept search that can no longer be read is left out. Nothing here needs a connection. If the index cannot be read, a place's row says its words alone.
- **Shapes.** The page is in the column of 560 like every page and has no short form: it scrolls under its field.
- **Counted:** with the results, below.

**Not built yet**

- **The quick chips,** until the app has a true list for them.

### The results of a search (Q6, Q6r, the results of Q7)

Built 24 December 2026. What a search finds, in what order and how it is counted are the rules' ([search-rules.md](search-rules.md)) and did not change; this is how the results are drawn. The owner's change of that day is ADR [0050](../adr/0050-search-results-in-three-forms.md).

- **The first line,** under the field, says what was found, once: «٥٧ موضعًا في ٥٦ آية» for one word, «٤٢ آية» otherwise. «بحث متقدم» ends it, and stays there whatever is typed. From large text the chip goes under the count.
- **Each result is a flat row** from one side of the screen to the other, with a hairline under it and no card: the whole verse, then one short line that says where it is, «السورة ٢ ، البقرة ١٥٣ ، الصفحة ٢٣». A tap opens the Mushaf at that ayah, lit, as before.
- **The verse is whole in every row,** however long (البقرة ٢٨٢ is taller than the screen), from the verse data, never typed and never cut. The words the search matched are lit: in the light look a band behind the whole word, in the dark look the word itself in the accent. A phrase is one band.
- **A row shows its verse in the form chosen in الإعدادات, «عرض الآيات وأسماء السور»:**
  1. **«رسم المصحف»,** the form the app starts with: each word as its page prints it, in the page's own font; the end mark stays with the last word. While a page's font is not on the phone, Digital Khatt draws the verse by the same rules, and the page's own takes its place the moment it arrives.
  2. **«نص مشكول»:** the verse's ordinary text (Tanzil's simple text, as the app holds it), its vowel marks and its pause marks too.
  3. **«نص بلا تشكيل»:** the same text with its marks hidden. Only marks are hidden; no letter changes ([testing/search.md](../testing/search.md), "Drawing").
  - Neither text form shows the basmala that the text's file writes before a surah's first ayah: it is not of that ayah.
  - The two text forms are in the app's own text font and follow the text size; the printed shape is three quarters of the page's letter and stops growing at 150%.
- **A screen reader** hears a row once: where it is, then the verse's own words with their marks, in every form.
- **Under the last result** stands «تتابع النتائج بترتيب المصحف». The list loads twenty results at a time as it is read.
- **The setting** is a group of its own in الإعدادات, «عرض الآيات وأسماء السور», with the three choices as rows, the chosen one checked, and one line under them: «كيف تُعرض أسماء السور، والآيات في نتائج البحث وفي القوائم. صفحة المصحف تبقى كما طُبعت.». It is kept on the phone, and a search that is open changes its form at once.
  - **It is one setting for all Quran text outside the page** (the owner, 24 December 2026): the search's results; a collection's verses, a root's places and similar verses when they are built; and a surah's name.
  - **A surah's name follows it in the index:** in «رسم المصحف» in the Mushaf's hand, as before; in the two text forms in ordinary letters, in the app's own font. A screen reader hears the same name. The app's theme carries the choice, so the index's screen was not changed. The band at a surah's head on the Mushaf's page is the page, and stays as printed.
  - **Elsewhere a surah is named in ordinary letters in every form** (the search's rows and places, «التنزيلات», the player's bar, the reader's bars), as before. Whether those are drawn in the Mushaf's hand in «رسم المصحف» is put to the owner ([design-requests.md](../design-requests.md)).
- **Asking for a result's font does not disturb the reader's.** The page a person is reading keeps the front of the download; a result's font comes when the download reaches its page.
- **The advanced search** draws its results the same way. While it is in use, its conditions and «البحث البسيط» stand under the first line.
- **Other states.** Before the first results: nothing is drawn under the first line (the search answers in milliseconds). Nothing found: as before. Nothing here needs a connection.
- **A search that could not be run** (25 December 2026, [errors.md](errors.md), version 1) says three things, in the shape of the board's U5: «تعذّر البحث.» (without «الآن», which promised that waiting helps); then the cause's own line from the app's one set of failure words, which today is «حدث خلل لم نتوقعه.»; then «أعد المحاولة», which searches again. When trying again fails once more the second line adds «إن تكرّر ، أغلق البيت وافتحه من جديد.». Work of the page that throws what nothing caught is said the same way, and does not close the app. «حاول مجددًا» is no longer said anywhere.
- **Shapes.** In the column of 560 like every page; a verse is sized by the column's width.
- **Counted** (tracking plan, "When a search is counted"): `search` once for a query the person is done with, `search_open_result` for each result opened, `search_option` with an advanced search, and the screen's `screen_state` when a search cannot be run. A result opened is never counted without its search. Never the words, the verse, the surah or the page. `setting_change` when the form is changed.

**Not built yet**

- **The search without its two chips, and what it offers when nothing is found (E2).** «كما كتبتها» and «وما اتصل بها» stay until then.
- **The advanced search on its own page (Q7).**

### «التنزيلات» (Q10, Q10b)

Built 24 December 2026, in v10's look. What downloads, and how, is as before (ADR 0034); this is the page.

- **«صفحات المصحف»**, one list of two rows.
  - **«٦٠٤ صفحات»** says where the pages are: «الصفحات كلها على جهازك ، ٥١ م.ب» with a check; «يُنزَّل ، ١٢٠ من ٦٠٤» with a bar; «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤» or «ينتظر الاتصال ، ١٢٠ من ٦٠٤» with a button that asks for them now. The size is the app's own number, not the board's example. Until the phone has said how many pages it holds, the row turns a ring.
  - **«التنزيل عبر»**, «Wi-Fi فقط» or «أي شبكة»: the app's one choice of networks, for the pages and the recitation. It stands at the row's end where it fits beside its name, and under the name, as wide as the row, where it does not (large text, a narrow phone).
- **«التلاوة»**, with «علي جابر» at the head's end.
  - **«المساحة المستخدمة»** says how much of the recitation is on the phone and how much all of it is, «٨٨ م.ب من ١٫٤ غ.ب», with a bar of the same share.
  - **When the phone is full,** a row under it says «لا توجد مساحة كافية على جهازك» and «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.», and each waiting surah says «ينتظر مساحة كافية».
  - **«أظهر التنزيل في الإشعارات»** is a row in the same list while something is asked for and the phone's notifications are off for the app.
  - **«نزّل كل القرآن»** asks for every surah that is not here. While surahs are asked for it is «أوقف التنزيل», which takes them all out of the queue. Once every surah is here there is no button.
  - **A row for each surah** says one of the board's eight things and has one thing to do: its size, with the button that asks for it; «يُنزَّل ، ٦٠٪», with a bar and × ; «في الانتظار», «ينتظر Wi-Fi», «ينتظر الاتصال» or «ينتظر مساحة كافية», with × ; «على جهازك», with the bin; «تعذّر التنزيل», with the button that asks again. The downloader does not say why a surah failed, so the row does not either.
- **Deleting asks first:** «حذف تلاوة البقرة», how much leaves the phone, «احذف» and «أبقِها».
- **On mobile data, asking for something that only Wi-Fi may bring opens one sheet.** What was asked for is in the queue already, waiting for Wi-Fi.
  - **For the pages it is the sheet of Q10b,** word for word: «نزّل صفحات المصحف», «نحو ٥١ م.ب تُنزَّل مرة واحدة ، لترى الصفحة كما طُبعت. ويمكنك تغيير ذلك من التنزيلات.»
  - **For the recitation** it says «أنت على بيانات الهاتف» and the size of what was asked for.
  - **«نزّل الآن»** allows every network from then on; **«على Wi-Fi فقط»** keeps to Wi-Fi. They are the two choices of «التنزيل عبر».
  - **Closing the sheet without an answer remembers nothing,** as Q10b says: the choice stays as it was, and the reader's own first question is still to come.
- **Other states.** While the list of surahs is read from the phone, nothing is drawn under the recitation's first list; if it cannot be read, the page says «تعذّر عرض السور.», then the cause's own line from the app's one set of failure words (today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» after it once trying again has failed), with «أعد المحاولة» ([errors.md](errors.md), version 1). Work of the page that throws what nothing caught is said the same way and does not close the app; «أعد المحاولة» then starts the whole page anew, the list and what it follows. The page never speaks of being offline apart from what a row waits for: nothing on it needs a connection to be shown.
- **Shapes.** The page is in the column of 560 like every page and has no short form: it scrolls under its top bar. It is pictured on a phone on its side and on a tablet.
- **Counted** (tracking plan, `download`): what is asked for here and what is stopped here. How a download ends is not counted yet.

**Not built yet**

- **The line of progress under the reader's top bar** (Q10b), and the reader's own sheet in the board's words: they are the reader's, and come with its bars.
- ~~**The two ways in of the design,** the ⋮ menu of the index and the row in reading settings with its status line.~~ Both are built: the index's menu, and the row of «إعدادات القراءة» with its line.
- **Grey blocks while the list is read** (design answers, point 24) come when the component exists.

### The Moon page, tonight, and the city (H4, H4b)

Built 24 December 2026, as the board draws it, with what is written here on top. It is the first of the Moon pages. The month (H5), the next crescent (H6) and the notable moments (H10) followed the same day, then the moon with the sun (H8) and why it changes (H9), then where the moon is now (H7) and the reminders (H4c); each is written under it. With those the Moon page is whole.

- **Always dark,** whatever look the person chose: the page and the phone's own bars over it. No dock shows under the Moon's pages (ADR 0051; "The dock", above).
- **Every number is computed on the phone** for the chosen city, and read again each minute while the page is on screen, since the moon moves.
- **The moon is drawn as it is seen in the sky** (owner, 25 December 2026: "add the more details on moon surface to make it look more realistic … when it's dark, details must make it clear not a block of black"; shown a preview with choices: "natural with dark with its surface showing"). The same drawing serves every place a moon at its phase stands: the head of the main page (36), this page (150) and the nights of the month (30).
  - **Its surface** is NASA's map of the near side, north up (`THIRD_PARTY.md`). The lit part is `moonLit`, darker in the seas (by up to 37%) and as the design gives it on the highlands.
  - **The unlit part keeps its surface:** `moonDark` lifted by a half, darker in the seas, in the light look as in the dark one. It is never one flat colour.
  - **The edge between light and shadow is soft,** as on the real moon. So a moon a night past full already differs from a full one, also at the head's size. (With a hard edge, a 97% moon's unlit part was a sliver one dp wide in the head: the owner saw the Moon page's moon change and the head's stand still, though one reading fed both.)
  - **How much is lit** is drawn to a thousandth, the number this page says («مضيء ٩٩٫٧٪»). The rule for a point of the disc is in `Moon.kt` and `MoonShade.kt`, and `MoonShadeTest` holds it to numbers worked out by hand.
  - **Its outline** is `line` at about half its strength.
  - **South of the equator** the whole picture is turned by half a turn, surface and light together.
  - **It has light** (owner, 24 December 2026): a soft light of its own colour around its lit part only, outside the disc, stronger the more of it is lit, none at new moon. It is drawn on dark grounds: this page always, the head on the dark look. On the light look's ground there is none.
  - **The same on Android and the iPhone:** one rule shades each pixel on both, from the same file.
  - **How it is made.** A moon's picture is shaded once, off the main thread, for its size in pixels, its lit part to a thousandth, whether it grows, and the half of the world; then it is kept, and drawing the moon is drawing that picture. Nothing is worked out as a frame is drawn. The pictures asked for last are kept, 4 MB of them at most: on the densest screen tonight's moon is 1.4 MB, the head's 0.1 MB and a month's thirty 1.7 MB together; on most phones about half of that. Beside them the surface itself, under 1 MB.
  - **A moon's first frame is never empty.** If its picture is kept, that is drawn. If not, the same moon is drawn from a small picture, a quarter the size, made at once (the same phase and tones, less detail), and the picture follows as soon as it is made, without the page being composed again. While this page is open and the lit part moves on a step, the last picture stays until the next is made. For the first moon after the app starts, before the surface's file has been read, the small picture has the phase and the tones on an even ground.
  - **The small moons inside the pages' drawings** (the crescent over the horizon, the earth and the moon from above) stay signs, in the design's two flat colours.
- **The moon passes over the top bar** when the page is pushed up (owner, 24 December 2026: "can't we make it overlay the top bar … literally go over it"). It is not cut by the bar: it rides over it and out of the top of the screen, while everything else on the page still ends at the bar. The back arrow and the bell stand beyond the moon's edge and are never covered; the page's name is, for the moment the moon passes it.
- **Opening another page while the moon is over the bar** (owner, 24 December 2026: "animate this thing and make it blend in"): the moon goes out whole and evenly with its page, before the next one comes in, and comes back whole on the way back ("One page gives way to the next", above). For that the Moon page reaches the top of the screen, behind the status bar, and each of the other moon pages brings the dark strip behind the status bar with it.
- **Under it:** the night of the month with the month's known name («الليلة ١٥ من رجب»), then the phase in a word, how much is lit to one decimal, and how far it is to the nearest hundred kilometres («بدر ، مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم»). The engine's distance is good to about 50 km, so the page does not tell it to the kilometre as the board does.
- **«القمر الآن»:** its direction in one of eight names and its height («القمر الآن في الشرق», «ارتفاعه ٥٥° فوق الأفق»). Below the horizon: «القمر تحت الأفق الآن», and under it its next rise, «يشرق ٤:٤٩ م من الشمال الشرقي».
- **The card of three:** when it rises, is highest and sets, each with its direction and degrees or its height. They are those of the passage the moon is on, or of the next one while it is down. From large text (150%) the three lie under each other.
- **Times** are told as a clock shows them at that moment, their seconds dropped, in the city's own time, whatever the phone's. (The first version rounded to the nearest minute; the board drops the seconds in all but one of its times, and so does the app from 0.2.0.)
- **The city's row** at the foot names the city, with «غيّر المدينة», and opens the sheet.
- **The doors** to the moon's other pages, in the board's order, each with one line of what it holds:
  - «القمر والشمس», with tonight's moonrise against the sunset («أشرق قبل غروب الشمس بـ ٤٨ دقيقة»). A moon still to rise «يشرق»; one that rises after the sunset says «بعد غروب الشمس». From an hour on the span is told in hours and minutes («بـ ١ س و٢٨ د»). A night with no moonrise has no line.
  - «الشهر» («رجب ، ٣٠ ليلة»).
  - «الهلال القادم» («شعبان ، مساء الجمعة ٨ يناير»).
  - «لماذا يتغيّر» («القمر بين الشمس والنجوم»).
  - «لحظات مميزة», with the nearest of them («بدر الشتاء الليلة ، وأقرب بدر في السنة»).

  A door whose page has nothing for the city is not shown. They are read when the page comes on screen, not each minute.
- **«دلّني»** on the card of where the moon is now opens the page that points at it (H7), also while the moon is below the horizon.
- **The bell** in the top bar opens the sheet «نبّهني» (H4c). It is not drawn in a build that cannot remind (the iPhone app, for now).

**Without a city**

- The page shows the moon, the phase's name as its title, how much is lit and how far it is.
- Everything that needs a place, the night of the month included, is replaced by the one row «اختر مدينتك لترى الشروق والغروب», which opens the sheet.

**The sheet «مدينتك» (H4b)**

- **Before anything is typed** it lists the largest cities of the phone's own time zone, which says roughly where the person is and asks for nothing; where the list has none there, its largest cities.
- **Typing** searches the whole list kept in the app (every place of 15,000 people or more), in Arabic or Latin letters. Two cities of one name are told apart by their region. A name the list does not have says «لم نجد مدينة بهذا الاسم».
- **«استخدم موقعي التقريبي»** asks the phone for its approximate place, only then, takes the nearest city of the list, and closes the sheet. A ring turns while the phone looks. If leave is refused or the phone has no place to give, the row says «الموقع غير متاح ، اختر مدينتك من القائمة», and the list is still there.
- **The list names no «إسرائيل»** (owner, 24 December 2026). The cities its source files under that name are listed under «فلسطين», as the cities of the West Bank and Gaza are, and the region the source calls "Judea and Samaria Area" is «الضفة الغربية». A test holds it over the whole list.
- **What is kept** is the city's number in the app's own list, on the phone only. The person's position is not kept at all, and nothing is sent anywhere.
- The sheet keeps one height while a name is typed, never more than nine tenths of the screen, and its list scrolls inside it.

**Far in the north or the south**

- Where the sun does not set or rise for days, no night can be counted: the title is the phase's name, as without a city.
- A moon that stays up for days: its rise is «—» and its set is «لا يغرب».
- A moon that does not come up within two days: «القمر تحت الأفق الآن», «لا يشرق اليوم», and no card of three.
- Where nights cannot be counted, the doors to the moon with the sun, to the month and to the next crescent are not shown; why it changes and the notable moments still are.
- **The keyboard does not take the search away** (mended 25 December 2026, from the owner's phone). A keyboard that opens leaves an upright phone as little room as a phone on its side, so the sheet «مدينتك» turns to its short form the moment its search is pressed. The search keeps its place through that change, with its cursor and what was typed. From 0.9.0 to 0.12.1 it was made anew at that moment, the keyboard closed at once, and on a phone of ordinary height no city's name could be typed. A rule for every sheet and page: a field a person types in never changes its place in the page's make-up when the room changes.

### How a month is named

By the owner's word of 24 December 2026 (ADR 0047), which replaces the board's month names.

- **The twelve Arabic names go by their order in the year:** محرم is January's, رمضان September's, ذو الحجة December's, every year.
- **A month of the moon takes the name of the calendar month most of its nights fall in,** whichever way the month is counted. So 23 December 2026 in Amman is «الليلة ١٥ من ذو الحجة», where the board, by the Islamic calendar, has «من رجب».
- **This is not the Islamic calendar,** whose months move through the seasons, and the app says so: the month's page ends «واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.», and الإعدادات has «اسم الشهر بترتيبه في السنة: الشهر الثاني عشر ذو الحجة. وليس هذا التقويم الهجري.»
- **Now and then** two months in a row carry one name, or a name is passed over, since a year has twelve or thirteen months of the moon.
- Wherever this page still writes رجب or شعبان for the board's evening, the app now shows ذو الحجة and محرم.

### How the month is counted («بداية الشهر», in الإعدادات)

Built 24 December 2026 (ADR 0046), at the owner's word. The board has no such choice.

- **Two ways,** chosen in الإعدادات under «بداية الشهر»: «من الهلال», the app's own and the default, or «من البدر».
- **«من الهلال»:** night 1 is the first evening the moon sets after the sun. The line under the choice says so.
- **«من البدر»:** night 1 begins at the first sunset after the moment the moon is fullest, so the moon wanes through all of night 1 and the fullest moon is in the month's last night. The month is named as every month is here, by its order in the year. The line says «الليلة ١ أول ليلة بعد اكتمال القمر.»
- **Either way the line ends** «أوقات القمر نفسها لا تتغير ، العدّ وحده يتغير.»
- **What follows the choice:** the night and the month's name in the head of the main page and on tonight's page; the month's page (its nights, its length, which night is named for the crescent, the quarters, the full moon and the dark moon, and its line about the count: «العدّ من البدر في عمّان: الليلة ١ أول ليلة بعد اكتمال القمر. واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.»); the numbers under the week of moonrises; and the reminders.
- **What does not:** every time, place and percentage of the sky; the crescent's page, whose evening is the same and whose last line then reads «الهلال أول مساء يغرب فيه القمر بعد الشمس.»; the notable moments.
- **The crescent's reminder** is titled «هلال محرم الليلة» when the month is counted from the full moon, since that evening is then not night 1.
- **A month from the full moon has 29 or 30 nights** wherever the sun sets every day, also far in the north.

### The moon's reminders (H4c)

Built 24 December 2026, as the board draws it. How they are kept and set is ADR 0045.

- **The sheet «نبّهني»** has three reminders, each off until the person turns it on, and the line «كلها متوقفة حتى تشغّلها.» It opens from the bell on tonight's page, and from الإعدادات, the row «القمر» under «التنبيهات», which opens the Moon page with the sheet over it.
- **What each sends,** quietly, on the channel «القمر», in the city's own time:
  - «ليلة الهلال», at the sunset of the first night of each month: «الليلة ١ من شعبان», then «يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.»
  - «البدر», at the sunset of the night the moon is full in, which is the night the month's page names «البدر»: «الليلة بدر», then «أشرق القمر ٤:٤٩ م من الشمال الشرقي.» A moon still to rise at that sunset «يشرق».
  - «الخسوف والكسوف», an hour before it begins, only what can be seen from the city: «كسوف الشمس اليوم», then «جزئي من عمّان. يبدأ ١١:٤٢ ص ، وذروته ١:٠١ م.» An eclipse of the moon: «خسوف القمر الليلة», then «جزئي. يبدأ ٦:٤٣ ص ، وذروته ٧:١٣ ص.»
- **The crescent's page (H6)** ends in the switch «نبّهني ليلة الهلال», «عند غروب ذلك المساء». It is the same reminder as «ليلة الهلال»: turning one turns the other.
- **Each notable moment (H10)** has a bell at its row's end; the whole row is its switch. Its reminder says the row's own words («القمر قرب المشتري», then «الأحد ٢٧ ديسمبر ، ٩:٤٩ م ، بينهما ٢٫٩°»): an eclipse an hour before it begins, anything else at the sunset that begins its night. A moment whose reminder time has passed (a moment of the night that has begun) has no bell.
- **A year ahead.** The reminders of the three kinds are worked out for the coming year, again each time the app opens and whenever a choice or the city changes.
- **Another city** turns the moments' bells off, since their times and words were the first city's; the three kinds stay on and follow the new city.
- **Without a city** the switches can be turned on, and a line says «تصلك بعد أن تختار مدينتك.»
- **Leave to notify.** The first time something is turned on while the app may not notify, a small sheet comes before the phone's own question: «ننبّهك في وقته», «نحتاج إذن الإشعارات لنرسل لك التنبيه في وقته.», with «اسمح» and «ليس الآن». «ليس الآن» leaves the reminder off and asks nothing. When something is on and the phone does not let the app notify, the sheet «نبّهني» says «الإشعارات متوقفة في إعدادات الهاتف.» and offers «افتح الإعدادات».
- **A press on a reminder** opens the app on the Moon page.
- **Late or missed.** Android may show a reminder some minutes late. One that is more than two hours past its moment (the phone was off) is not shown.
- **Nothing leaves the phone:** the choices, the city and the reminders are kept on it, and no server knows of them.

### Where the moon is now (H7)

Built 24 December 2026, as the board draws it.

- **The bar** says «أين القمر الآن», with the time in the city and the city's name («٩:٤١ م ، عمّان»).
- **Which way:** a ring that is a compass. Its top is where the top of the phone points; the ticks and the four names turn against the phone, so «شمال» stays over the real north. A yellow arrow from the middle points at the moon, which stands on the ring there. When the arrow points up, the moon is straight ahead.
- **Under the ring:** the direction in one of eight names with its degrees («في الشرق ، ٨٧°»), and «استدر حتى يصير السهم أمامك». Within ten degrees of straight ahead it reads «القمر أمامك الآن», and a screen reader says the change.
- **True north.** On Android the compass is corrected from magnetic north to true north for the city's part of the earth, by Android's own model of the earth's field. On the iPhone it is true north when the phone knows where it is, and magnetic north otherwise.
- **Held up,** as when looking for the moon, the compass reads where the back of the phone faces; lying flat, where its top points.
- **How high:** a dial from the horizon to the point overhead, «ارتفاعه ٥٥°», and one sentence without degrees: «انظر قرب الأفق.» under 10°; «ارفع نظرك أقل من نصف المسافة بين الأفق وما فوق رأسك.» to 40°; «… نحو نصف المسافة …» to 50°; «… أكثر من نصف المسافة …» to 75° (the designer's, at 55°); «انظر فوق رأسك تقريبًا.» above.
- **Below the horizon:** «تحت الأفق الآن», and «يشرق ٤:٤٩ م من الشمال الشرقي». The compass stays, and its arrow points to where the moon will rise («السهم يشير إلى حيث يشرق.»); there is no dial, since there is no height to give. (The first version hid the compass while the moon was down; on the owner's phone that read as a compass that did not work.)
- **A phone with no compass** has no ring: the direction is given in words only, as the line at the foot says.
- The moon's place is read again each minute; the compass is followed for as long as the page is open. It needs no permission, and nothing it reads is kept.

### The moon's month, night by night (H5)

Built 24 December 2026, as the board draws it.

- **The bar** names the month by its known name, with no year, and how many nights it has. Two arrows go to the month before and the month after; in Arabic the one that points right goes back in time. An arrow towards a month that cannot be counted is drawn quiet and does nothing.
- **The grid** has every night with its moon at the sunset the night begins at: six in a row, four from large text. Night 1 is at the start. Tonight has the accent outline. The moons are drawn as tonight's is ("The Moon page" above), with their surface and the soft edge, and without their light here, which would run into the numbers.
- **Five nights have a name:** night 1 is «الهلال»; the nights the moon is half lit are «التربيع»; the night it is full is «البدر»; the night of the next conjunction is «المحاق». Each is the night its moment falls in, so they are not always nights 8, 15, 22 and 30.
- **A tap on a night** fills the card under the grid: «الليلة ١٥ ، البدر»; the evening it begins on («بدأت مع غروب الأربعاء ٢٣ ديسمبر ، ٥:٣٧ م», and «تبدأ» for a night still to come); its moonrise and moonset; how much is lit as it begins, in whole percent.
- **A night's rise and set** are those of the moon seen in its dark hours. On a night the moon is never up in the dark the card says «لا يُرى القمر هذه الليلة».
- The page opens on tonight. Another month opens on its first night.
- **One line under the card** says how the count is made and that it can differ by a day from the official calendar, naming the city.

### The next crescent (H6)

Built 24 December 2026, as the board draws it; its reminder joined with the reminders (H4c, above).

- **The bar** names the crescent («هلال شعبان») and says which evening and how many nights away, counting tonight («مساء الجمعة ٨ يناير ، بعد ١٦ ليلة»).
- **The drawing** is the western horizon at sunset, to scale: one degree is the same length up and along. The sun is half down at the point it sets at; the crescent stands at its real height and its real place beside that point, turned the way its lit edge will face. Dashed lines mark every 5°, to 10° at least and as far up as the crescent needs. The crescent is drawn thicker than it is, to be seen at that size. Seen from the south the crescent stands to the right of the sunset point, and the drawing shows it so.
- **Six facts:** when the sun sets, when the moon sets, how long it stays after the sun, its height at sunset, how far to the left or the right of the sunset point, and how much is lit with its age in hours.
- **One line about seeing it:** under 5° at sunset, or less than 40 minutes after the sun, it reads «هلال رقيق ومنخفض ، قد لا تراه العين هذا المساء.» (the designer's limits, the owner's to set). The line then gives the evening after: how long the moon stays and how high it is. Above those limits only the evening after is given.
- **The evening before:** where the moon set before the sun that evening, a line says so and by how many minutes; the rule is said always: «الليلة ١ عندنا أول مساء يغرب فيه القمر بعد الشمس.»
- The app shows the sky, not a ruling: it never says a month has or has not begun for worship.

### The moon with the sun (H8)

Built 24 December 2026, as the board draws it. Three drawings, each with one sentence under it, and the numbers side by side.

- **«متى يظهر كلٌّ منهما»** is one line of a day, read from the right: from the noon before tonight's sunset to the noon after. The sun's hours above the horizon are yellow, the moon's a cream bar over them, with their moments named and a tick each quarter.
- **Its sentence** sets tonight's moonrise against the sunset: «أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله. ليلة الغد يشرق بعد الغروب بـ ٢٤ دقيقة.» A moon still to rise «يشرق». «ويبقى الليل كله» is said when the moon is up from the sunset to the sunrise after. A night with no moonrise has no sentence.
- **«من أين يأتيان وإلى أين»** is the sky from above: the circle is the horizon, its middle is overhead, north at the top and east at the right, as on a map. Three paths cross it: the moon's of tonight, the sun's of the day beside it, and the sun's on the longest day, dashed, to compare. Each path's highest point says its height.
- **Its sentence:** on the night of the winter full moon, north of the equator, with the moon at 75° or more, the designer's: «بدر الشتاء يمشي في طريق شمس الصيف: يشرق من الشمال الشرقي ويمرّ فوق رأسك. وشمس اليوم تبقى منخفضة في الجنوب.» On every other night: «يبلغ القمر الليلة ٨٥° ، والشمس ٣٥° في نهارها.»
- **Side by side,** the moon and the sun: where each rises, how high it gets, where it sets, and how steeply it climbs from the horizon, in whole degrees. What does not happen that day is «—».
- **«كل ليلة يتأخر شروقه»** has a bar for each of seven nights, as tall as the minutes its moonrise came after the one before, with tonight's in yellow: the two nights before tonight, tonight, and the four after. A week that crosses two months names both.
- **Under it, the week of the autumn full moon** on the same scale, around the evening of its date, and what autumn does: «في الخريف يتأخر ٢٦ دقيقة فقط ، فيشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية. مساء الخميس ١٦ سبتمبر ٢٠٢٧ يشرق ٦:٤٣ م ، بعد الغروب بدقيقتين.» "Near sunset" is within 40 minutes of it, before or after; the nights counted are the longest run of them; the evening named is the one whose moonrise is nearest its sunset.
- **To a screen reader** the drawings say nothing and their sentences say it; each row of numbers and each bar is read whole («يشرق من ، القمر ٥٧° ، الشمس ١١٧°», «الليلة ١٥ ، ٦٤ دقيقة»).
- **At large text** the day's line grows taller with its words, and words that would meet are moved apart.
- **By day** the page stays on the night that began at the last sunset, as the head of the main page does: its line of a day, its moonrise and its moon's path are that night's, until the next sunset.
- Where nights cannot be counted the page has nothing to read, and its door is not shown.

### Why the moon changes (H9)

Built 24 December 2026, as the board draws it. Both drawings are made from tonight's real positions, so they change every night.

- **«كما يُرى من فوق»:** the sun's light comes from one side; the earth is in the middle with the moon on its circle, at tonight's angle from the sun, each with its lit half towards the sun.
- **Its sentence:** «نصف القمر مضيء دائمًا ، وهو الذي يواجه الشمس.», then one by tonight's phase. Four are the designer's: full «الليلة القمر مقابل الشمس ، فنرى نصفه المضيء كله.»; a quarter «الليلة القمر على جنب الشمس ، فنرى نصف وجهه المضيء.»; a crescent «الليلة القمر قريب من الشمس ، فنرى من وجهه المضيء حافة رقيقة.»; the dark moon «الليلة القمر بيننا وبين الشمس ، فوجهه المضيء بعيد عنا.» Between a quarter and full, ours: «الليلة القمر بين جنب الشمس ومقابلتها ، فنرى أكثر وجهه المضيء.»
- **«طريقه بين النجوم»** is one strip for the whole road the sun and the moon travel, east at the left. Thirteen stretches are named by the star group each crosses (الحمل، الثور، الجوزاء، السرطان، الأسد، العذراء، الميزان، العقرب، الحوّاء، القوس، الجدي، الدلو، الحوت), nine bright stars near the road are dots, and the sun and the moon stand where they are tonight, with a bracket that says the angle between them.
- **Its sentence** names the group the moon is over, the bright star nearest it with how far, and the group the sun is in: «القمر الليلة في الثور ، قرب نجم قرن الثور (٦°). والشمس في القوس. كلما ابتعد القمر عن الشمس على هذا الطريق رأينا منه أكثر.»
- **The moon's group** is the stretch of the road it stands over, as the strip draws it, also on the nights it strays into a neighbouring group or one outside the thirteen.
- **The nine stars** by the names Arabic has for them: الثريا، الدبران، قرن الثور، الهنعة، رأس التوأم المقدم، رأس التوأم المؤخر، قلب الأسد، السماك الأعزل، قلب العقرب.
- **Four facts** close the page: the moon goes «١٣° نحو الشرق» each day (its mean), so its rise comes later each night by tonight's own delay («١ س و٤ د الليلة», «—» with no moonrise to compare), it returns to the sun every «٢٩ أو ٣٠ ليلة», and the sun takes a year.
- **One line under them** says what the dots are and whose names and borders these are.
- **At large text** the strip grows taller: a group's name with no room beside the one before it goes a line further from the strip.
- The page needs only a city, so it opens also where nights cannot be counted; its bar then names no night.

### The moon's notable moments (H10)

Built 24 December 2026, as the board draws it; the bell on each row joined with the reminders (H4c, above).

- **What is listed,** in time order: the full moons that have a name («بدر الشتاء», «بدر الحصاد»), each year's closest and farthest full moon, the moon near a planet, and eclipses of the sun and the moon. Only what can be seen from the city.
- **How far ahead:** the coming twelve months, and always the next eclipse of each kind even when it is later.
- **Each month's dark moon and crescent are not listed** (section 2 below listed them, in November). The month's page and the crescent's page tell them now, and the board's list has neither: twenty-four rows a year would bury what is rare.
- **One full moon with two names is one row:** «بدر الشتاء ، وأقرب بدر في السنة».
- **A moment in the night now** is said to be «الليلة» («الليلة ، يكتمل ٤:٢٨ ص»). Any other is given by its weekday and date, with its year when it is more than half a year away.
- **Eclipses** say their kind, the hour of their peak and their span. An eclipse of the sun says how much of the disc is covered, from the city. An eclipse of the moon says «والقمر يغرب» when the moon is within 2° of the horizon and sinking as the partial phase ends, and «والقمر يشرق» when it is that low and climbing as it begins.
- Distances are told to the nearest hundred kilometres, as on tonight's page.

### ذِكر (W2c), with the radio's card that plays in place

Built 25 December 2026 in `:feature:dhikr`: first as a frame (stage 4, version 5 of [its map](stage-4-map.md)), and the same day with the radio playing (version 7). The choices made where the documents are silent are in [design-requests.md](../design-requests.md), "Decided, not asked".

- **The main page's row «ذِكر» opens it.** Back returns to the main page.
- **The top bar** has the way back and «الذكر», the page's own title on the board; the main page's row is «ذِكر».
- **Two cards, side by side,** «تلاوة اليوم» at the start and the radio at the end, as W2c draws them. From large text (150%) they stand one over the other. Whatever does not fit scrolls under the top bar, which stays: on a phone on its side that is from large text on.
- **«تلاوة اليوم»** is its title, its icon and «قريبًا». A tap does nothing, so it is not a button, and a screen reader hears the two lines as one. It is the only «قريبًا» on the page: nothing here answers a press with it any more.
- **The radio's card plays in place.** It shows «القرآن» with the radio's icon, the dial, the station's name, «علي جابر», and one line under it. Its dial's button starts the radio and stops it; the rest of the card opens the radio's own page (R1). The two are two targets, the dial's a whole 48.

  | The radio | The dial | The card's line | Dot and outline |
  |---|---|---|---|
  | stopped | the play | «اضغط للاستماع» (W2b) | none |
  | its sound on its way | the two bars, with a ring turning around the button | «يُحمَّل الصوت» | none |
  | on air | the two bars | «الآن: سورة الكهف» (W2c) | the on-air dot before «القرآن», and the card's outline |
  | no connection for the surah on air | the play | «تحتاج اتصالًا» (E3) | none |
  | failed | the play | «تعذّر تشغيل الإذاعة» | none |

  - **A radio has no pause.** The two bars stop it: the sound ends and nothing is kept of where it was. The next press joins the present. A press while the sound is still on its way stops it too.
  - **The card says the surah on air, never the ayah,** and only while it is heard. The line follows the air into the next surah by itself.
  - **After a failure the dial is the play again,** and a press tries again. E3 draws the dial faded and off; that is a page that knows it has no connection. This page learns it only from a try that failed, and cannot know that the next one will: a dial that did nothing would leave the person with no way on but the radio's own page.
  - **The line «لا اتصال الآن» under the top bar (E3) is not drawn.** The page does not watch the connection; the card says what its own try found. With downloaded surahs the radio plays with no connection at all (ADR 0052).
  - **When the surah's name cannot be read** from the bundled text, the line says «على الهواء» alone. It never guesses a name.
- **A screen reader hears** the way back as «رجوع»; «تلاوة اليوم ، قريبًا» as one thing that is not a button; the radio's card as one button with its title, the station and its line («القرآن ، علي جابر ، الآن: سورة الكهف»); and the dial's button apart from it: «شغّل الإذاعة», or «أوقف الإذاعة» while it plays or loads, with «يُحمَّل الصوت» as its state while it loads. What is on air is not announced by itself as it changes: it would be spoken over the recitation.
- **Reduced motion:** the on-air dot does not pulse and the ring does not turn. The dial has no other movement.
- **No dock shows here,** the radio's or the recitation's (ADR [0051](../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md); "The radio's dock" below). The page holds the radio's own control, the dial of its card, as the reader holds the recitation's bar: one control stops the radio here, not two. A recitation that is playing goes on while the person is here, with no control on the screen, as on the Moon's pages; pressing the dial ends it ("One sound" above).
- **In the column** like every page but the reader: on a tablet the two cards share the column's 560, not the screen's width.
- **Counted** ([tracking plan](../analytics/tracking-plan.md)): `screen_view` of `dhikr`; a start from the card is `radio_play` with `dhikr`. Nothing is sent for a press on the card's words but the `screen_view` of the page it opens.

**Not built yet, and why**

- **Everything under the two cards:** the live's part with «البث المباشر», the live's card, «القادم», and «ذكّرني» with its sheet (X1) come with the live (stage 5). No frame draws the page with nothing scheduled, so until then nothing stands there, and no heading is drawn over an empty place (the map's point 31).
- **The reciter's line (S0) and the announcement line (O8)** come with stage 5.
- **«شغّلها عند فتح ذِكر»** is a switch of the radio's settings (R3), which are not built: opening the page starts nothing.

**Checked by**

- `DhikrScreenTest`, which lays the real page out and reads it as a screen reader and a finger do: what the card says and what its dial is in each of the five states, which part asks for what, that «قريبًا» is said by «تلاوة اليوم» alone, the cards at 200%, and the radio's card reached by scrolling on a phone on its side at 200%.
- `DhikrViewModelTest`, over the radio's real player and a sound that makes no noise: the dial starts and stops, a new start joins the present, the line follows the air, each failure and the next try, and what is counted.
- In the real shell: `RadioJourneyTest` (the main page's row opens the page, the card plays in place), `NavigationJourneyTest` (the row, the page, the radio's page, and Back step by step), `DockJourneyTest`, `ScreenViewsTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped and on air also at 320 dp, on a phone on its side at the three sizes, and on a tablet.
- Not seen or heard on a phone or an emulator.

### The radio's own page (R1), «إذاعة القرآن»

Built 25 December 2026 (stage 4, version 7 of [its map](stage-4-map.md)), in `:feature:dhikr`. The board draws it on air; the other states are ours, from the words the answers give ([design-requests.md](../design-requests.md), "Decided, not asked").

- **Opened from** the words of the radio's card on the ذِكر page, and from the words of the radio's dock on the main page. Back walks out the way it was entered.
- **No dock shows here** (ADR 0051): the page holds the radio's own control, its dial.
- **The top bar** has the way back and «إذاعة القرآن». **The gear is not drawn:** the radio's settings (R3) are not built, and a control whose place does not exist is not drawn.
- **The head** is the dial, the reciter's name, «علي جابر», one line under it, and under that what comes next:

  | The radio | The dial | The line | Under it |
  |---|---|---|---|
  | stopped | the play | «اضغط للاستماع» | nothing |
  | its sound on its way: from the tap to the first sound, and whenever it waits for more | the two bars, with a ring turning around the button | «يُحمَّل الصوت» | nothing |
  | on air | the two bars | the on-air dot, then «على الهواء ، الآن: سورة الكهف» | «بعدها: سورة مريم» |
  | no connection for the surah on air | off: faded, and it cannot be pressed | «الإذاعة تحتاج اتصالًا» | «أعد المحاولة» |
  | failed | the play | «تعذّر تشغيل الإذاعة» | «أعد المحاولة» |

  - **A radio has no pause.** The two bars stop it, and the next start joins the present ("The radio: what its player does" above).
  - **«الإذاعة تحتاج اتصالًا» is said only when the surah on air is not on the phone and could not be fetched** (ADR 0052). With that surah downloaded the radio plays with no connection, and says nothing of one.
  - **«أعد المحاولة» is a start like the dial's.** After a failure that is not the connection the dial is the play too, and either tries again.
  - **Stopped, the page says «اضغط للاستماع» and no surah.** The app could work out what is on air without playing, but a line that names a surah beside a silent dial reads as if it were playing; and the surah would have to be kept moving on a page where nothing sounds.
  - **When a surah's name cannot be read** from the bundled text, the line says «على الهواء» alone, and nothing is said of what comes next.
- **Three rows,** the same in every state:
  - **«المحطة»** with «علي جابر ، حفص عن عاصم». There is one station, so the row says which and opens nothing: it has no arrow and is not a button. The list of stations (R2) comes with a second station.
  - **«مؤقت النوم»,** the radio's own ("One sound" above). The row says what is chosen in the radio's own words, «مطفأ», «١٥ د», «٣٠ د» or «ساعة», and while a timer counts the time left, in whole minutes with the one under way counted («بقيت ١٢ دقيقة»), then «حتى نهاية الآية» while the ayah on air is heard out. A press opens the choices in a sheet, the same kind the reading settings use for theirs: the row's name as its head, the four choices, and a check on the one that holds. A press on a choice chooses it and closes the sheet; so does a press on the one that holds, which starts the time of a timer that counts over. It is not drawn until the kept choice is read.
  - **«افتح السورة التي تُتلى»** with «في المصحف ، لتتابع بعينك». It opens the Mushaf at the ayah on air at that moment, over this page; Back returns here. **The radio is not touched:** it plays on in the reader, or stays off. The reader starts no recitation by being opened, and shows no bar and no dock for the radio in this version (the map's point 20 stays open): the page does not light the ayah or turn with the air. «استمع» there starts a recitation, which ends the radio ("One sound"). It works while the radio is stopped too: the air goes on whether or not anyone listens.
- **Under the rows:** «كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.»
- **Never an ayah's number** on this page, in any state.
- **A screen reader hears** the dial's button as on the card («شغّل الإذاعة», «أوقف الإذاعة», its state «يُحمَّل الصوت» or «تحتاج اتصالًا»); the lines as they are written; «المحطة ، علي جابر ، حفص عن عاصم» as one thing that is not a button; the timer's row with what a press does, «تغيير الاختيار»; in the sheet its head as a heading, the choice that holds as selected, and «١٥ د» as «١٥ دقيقة». The words that say the radio could not be had are said by themselves when they come. What is on air, and the time left, are not: they would be spoken over the recitation.
- **Reduced motion:** the dot does not pulse, the ring does not turn, and the sheet comes without sliding.
- **Whatever does not fit scrolls under the top bar,** which stays. In the column like every page but the reader.
- **Counted** ([tracking plan](../analytics/tracking-plan.md), "When the radio is counted"): `screen_view` of `radio`; a start from here, by the dial or by «أعد المحاولة», is `radio_play` with `radio`; «افتح السورة التي تُتلى» is `radio_open_surah`, once for each time the Mushaf is opened. Choosing the timer sends nothing.

**Not built yet**

- **The stations' sheet (R2)** and **the radio's settings (R3)** with their gear.
- **The radio in the reader:** its dock in the reader's slot, the ayah on air lit and the page turning with it (the map's point 20).
- **Outside the app:** the notification, the lock screen and the headset's buttons as N1 and G3 draw them (versions 9 and 13).

**Checked by**

- `RadioScreenTest`, which lays the real page out and reads it: the head in each of the five states, the three rows, the timer's sheet, what a screen reader is told, every target's size, the page at 320 dp at the largest text, and every row reached by scrolling on a phone on its side at 200%.
- `RadioViewModelTest`, over the radio's real player: every state, the timer chosen, kept, counting and stopping the radio at the ayah's end, the Mushaf opened at the ayah on air with the radio playing and stopped and without timings, and what is counted.
- In the real shell, over the app's own table and loop: `RadioJourneyTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped, on air, without a connection and the timer's sheet also at 320 dp; on air also on a phone on its side and on a tablet.
- Not seen or heard on a phone or an emulator.

### The radio's dock

Built 25 December 2026 (stage 4, version 8 of [its map](stage-4-map.md)). The design gives it in words alone ("the station, the surah on air, «على الهواء», and stop"); its drawing is ours ([design-requests.md](../design-requests.md), "Decided, not asked").

- **It shows while the radio plays:** on air, and while its sound is on its way. A radio that is stopped, or that failed, has no dock: there is nothing to stop, and its page says what happened.
- **It shows on the main page, and today nowhere else** (ADR 0051; decided 25 December 2026, after the first build drew it on ذِكر's pages too).
  - **A page that holds the sound's own control shows no dock:** the reader for the recitation, ذِكر and the radio's page for the radio. On ذِكر the card's dial stops the radio, on the radio's page its own dial does; a dock under either was a second control for the same thing, and a screen reader met «أوقف الإذاعة» twice.
  - ذِكر's pages are still the radio's own place: a page of ذِكر with no dial of its own, when one is built, shows the dock.
  - It does not show on قُرآن's pages, the Moon's, حسابي, الإعدادات and the pages under them.
- **In the reader the radio plays on with no bar of its own** in this version. The design answers put the radio's dock in the reader's slot; what the page does then is still open (the map's point 20).
- **The two docks never show together.** Only one sound plays at a time; the shell asks for the dock of the one that plays, and of no other.
- **Its words are at its start:** the station, by its reciter's name, «علي جابر», over the line the radio's own page has, «على الهواء ، الآن: سورة الكهف», with the on-air dot before it. While the sound is on its way the line is «يُحمَّل الصوت» and there is no dot. Each is one line, cut with «…».
- **A tap on the words opens the radio's own page,** where the dock is not.
- **Stop is at its end,** where the recitation's dock has close: what ends the sound and takes the dock away is at the dock's end in both. It is the dock's round button with the two bars, and its only control. It stops the radio, as the dial does, and the dock goes. A screen reader hears «أوقف الإذاعة», and «يُحمَّل الصوت» as its state while the sound is on its way.
- **It never says an ayah.**
- **One function says where each sound's dock shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app for each sound: a page added without them does not compile.
- **Counted:** its stop is the listening's one `radio_stop`, with `user`. The page it opens is counted as reached through the dock (`screen_view` of `radio` from `dock`). It cannot start the radio, so no `radio_play` comes from it.

**Checked by**

- `OnAirDockTest` (the words and stop as two whole targets at every text size at 320 dp, the words heard whole, one control, the same frame as the recitation's dock); `DockJourneyTest`, which walks every page of the app for each sound and reads on each whether that sound's dock is there, and that never more than one control on a page stops the radio; it stops the radio from its dock on the main page, and starts each sound over the other; `RadioJourneyTest` (no dock on ذِكر or on the radio's page; on the main page the dock opens the radio's page and stops the radio).
- Pictures of the dock on air, loading and with a long name, in light and dark at the three sizes and at 320 dp.
- Not seen on a phone or an emulator.

## 1. Home

**Agreed 2026-11-26.**

- **Night sky.** The app name, and a button that opens Settings. The moon is drawn at tonight's exact phase, computed on the device (not 30 images), so it is exact and works in both themes. Below it: the lunar night in words, the phase, the lit fraction, a strip of the month's nights, and three cards (moonrise, moonset, days until المحاق). Tapping the moon opens Moon.
- **No Gregorian date** anywhere on Home.
- **All values** are computed on the device from the location or the chosen city. Home works fully offline.

**«دليل اليوم»**

- **Pool:** every entry marked `home: true` in `design/data/abwab-4.json` (266), from visible and hidden doors alike.
- **Pick (revised by the owner, 2026-11-26):** a new random verse **each time the user opens the app**. A "visit" starts at launch, or on returning after 30 minutes or more in the background, so a quick switch to another app does not change it. Within a visit, Home and الأبواب show the same verse. A per-device shuffle bag avoids repeats until all 266 have been shown. (The earlier "same for everyone, changes at sunset" rule is withdrawn.)
- **Tap on Home:** opens the Mushaf at that verse, scrolled to it and highlighted (selection state). On الأبواب, see §6.
- **Badge:** the door's name from the data, including hidden doors.

**«أوقات التسبيح» (owner chose all three parts, 2026-11-26)**

The Quran names times for tasbih that are set by the sun and the stars. The app computes them for the user's location, offline, with the same astronomy engine as the moon.

| Window | Verses (text always from the verse data) | Computed as |
|---|---|---|
| إدبار النجوم | الطور ٤٩ | stars fading: from astronomical dawn to nautical dawn |
| قبل طلوع الشمس، بكرة، الإبكار، حين تصبحون | طه ١٣٠، ق ٣٩، الإنسان ٢٥، آل عمران ٤١، الروم ١٧ | dawn to early morning |
| حين تظهرون | الروم ١٨ | around solar noon |
| العشي، الأصيل، قبل الغروب | الروم ١٨، الأحزاب ٤٢، ق ٣٩ | late afternoon to sunset |
| حين تمسون | الروم ١٧ | after sunset |
| آناء الليل، ومن الليل | طه ١٣٠، ق ٤٠، الإنسان ٢٦ | night |

1. **The arc on Home.** Under the moon, a day arc shows today's windows. The current window is marked and its verse is shown in full. Tapping a verse opens it in the Mushaf.
2. **A sky that follows the sun.** The Home hero moves between night, dawn, day and dusk with the sun's real altitude. This needs sky tokens from the designer; reduced motion switches without animation.
3. **Sun-based reminders.** The morning and evening reminders fire at «قبل طلوع الشمس» and «قبل الغروب» for the user's location, not at a fixed clock time. Still off by default; no guilt copy.

**Honesty.** Mapping a word such as الأصيل to a clock time is a reading of the Arabic, not a time stated in the text. Each window carries the «من اللغة» label (DESIGN §1, three levels). The exact boundaries are to be confirmed by the content owners before release.

## 2. Moon

**Agreed 2026-11-26.** The page as built is in "The Moon page, tonight, and the city" above; where the two differ, that section holds.

- Every value is computed on the device for the user's location (or chosen city): phase, lit fraction, distance, sun and moon rise, set, highest point and azimuths, the nightly rise delay, the month's phases, and the notable moments.
- The engine is Astronomy Engine (MIT) or a port of its maths to common code if its Kotlin build is JVM-only (to verify).
- The explanatory sentences («في الشتاء تمشي الشمس منخفضة…») are a small set of Arabic templates with conditions, stored as data and approved by the content owners. No prose is hard-coded.
- Without a location or city, phase and lit fraction still show. What needs a place is replaced by the one row «اختر مدينتك لترى الشروق والغروب» (design v10; it was «لا نعرف»).

**«لحظات مميزة» (owner chose the full set):**

| Moment | Notes |
|---|---|
| بدر الشتاء | the full moon nearest the winter solstice of the place's hemisphere (December in the north, June in the south) |
| بدر الحصاد | the full moon nearest the autumn equinox of the place's hemisphere |
| ليلة المحاق | the new-moon night |
| ليلة الهلال | night 1 of our lunar-month rule, with «يسألونك عن الأهلة…» (البقرة ١٨٩) |
| خسوف القمر، كسوف الشمس | only when visible from the user's location; start, peak and end times; «وخسف القمر» (القيامة ٨). **Lunar: partial and total only** (no penumbral), with the moon above the horizon at some minute of the partial phase; **solar: partial, annular or total**, with the sun above the horizon at a contact or the peak (owner, 2026-12-02) |
| أقرب بدر، أبعد بدر | the year's closest and farthest full moons |
| اقتران القمر بكوكب | Venus, Jupiter, Mars, Saturn or Mercury **within 3°** of the moon (seen from the place), **both above the horizon with the sun at least 6° below it**, sampled every 10 minutes through the night; the closest such moment is shown (owner, 2026-12-02). Mercury qualifies only when it is that far from the sun |

Each moment can raise an optional local notification («نبّهني باللحظات المميزة»), off by default.

## 3. الذكر (hub)

**Agreed 2026-11-26.**

1. **Header:** title; the gear opens Settings.
2. **Slider:** the 14 items of `dhikr-slider.json` in `order`. Quote large, full verse below with the quote highlighted, door chip, «n من ١٤». Swipe or previous/next. Tapping a page opens its door. Reduced motion turns off the pager animation.
3. **«حزبك»:** the current hizb (1 → 60 in order), its range, a progress bar, «وصلت إلى…», and «أكمل الحزب», which opens Hizb at the saved position. The position (page and ayah) is stored on the device.
4. **Tiles:** المصحف والاستماع → Mushaf at the last read page; الأبواب; المجتمع; المحفوظات.
5. **البثوث:** live and upcoming streams from Firestore, «الكل» → Live. Offline: the last loaded list, marked as possibly out of date.
6. **وقتك مع القرآن** (owner chose A):
   - Counts time while a screen showing Quran text is in the foreground and in use (Mushaf, Hizb, doors, الضياء stations, the slider), and while recitation audio plays, including with the screen off.
   - Reading while listening counts once.
   - Stops after 2 minutes with no touch and no audio.
   - Stored only on the device. No goals, no streaks, no guilt copy. The week runs Sunday to Saturday, as in the mockup.
   - The «بيانات مثال» caption is mockup-only and never shown with real data.
7. **«لماذا تقرأ القرآن»:** hidden until its content exists (pending the designer's confirmation).

## 4. Mushaf, listening, index, Hizb (in progress)

- **Mushaf and Hizb are separate readings, each with its own memory** (owner, 2026-11-26). The Mushaf remembers its last page and ayah; Hizb remembers its own hizb, page and ayah. Opening one never moves the other.
- Reciter for the first APK: **علي جابر** only; محمد أيوب later (not on quran.com, needs another source). Audio and timings come from the Quran Foundation API through our backend ([ADR 0007](../adr/0007-recitation-audio-quran-foundation.md)).
- «استمع للكلمة» stays hidden unless a licensed word-audio source is cleared (DECISIONS #21).

### Hizb (agreed 2026-11-26)

- The printed pages of one hizb (from `design/data/hizb-60.json` and the layout's page map). Ayahs outside the hizb on its first and last page use `quran.played`; «۞ الحزب n» marks the start.
- Header: «الحزب n من ٦٠», range, pages, and «صفحة i من N» with a progress bar.
- «استماع الحزب كاملاً» plays from the hizb's first ayah to its last, crossing surah files, then stops.
- **«حزبك» moves only when the user moves** (owner chose A). Reaching the end offers «الحزب التالي»; nothing advances by date; no "behind" state. The hub's «حزبك» reflects the Hizb screen's own saved position.

## 6. الأبواب

**Agreed 2026-11-26.**

- **Only the 7 visible doors are shown, to everyone** (owner, 2026-11-26). Hidden doors stay in the data and are released with later updates, once designed.
- **«دليل اليوم» at the top** is the same verse as Home's for the current visit (§1). Its main button:
  - the verse's door is visible to this user → «افتح الباب», which opens the door scrolled to that entry and highlights it;
  - otherwise → opens the Mushaf at the verse and highlights it.
- «احفظ» saves the verse to المحفوظات. «شارك» opens the system share sheet with **plain text: the full verse, then its reference** (e.g. «سورة النحل ٩٠»), nothing else (owner, 2026-11-26). The same everywhere in the app; «انسخ» copies the same text.
- The paper sheet lists the doors as DoorTiles: number and name only, no verse (owner). Tapping one opens the door.

**Name change (owner, 2026-11-26):** «دليل اليوم» becomes **«تذكرة»** on Home and on الأبواب, because the verse now changes on every visit. «تذكرة» is the Quran's own word for itself and the word the data's `meta.home` already uses («تذكرة اليوم»). The designer may refine it.

## 7. Door pages, «كل الآيات», الحكمة

As in `design/SCREENS.md` and the data, no extra decisions: sections in order; each item is the quote, the full verse with the quote highlighted, and the reference; الإنفاق starts with «قل العفو» and its 2:261 item has the illustration; every door ends with «كل الآيات» (all verses in Mushaf order, optional note); الحكمة is a chain of passages opening into HikmaPassage.

## 8. الضياء

**Agreed 2026-11-26** (owner raised no objection to these defaults).

- Hub and 11 stations exactly as `design/SCREENS.md` and DESIGN §6 (13 block types).
- The app remembers the last opened station; the hub button becomes «أكمل من المحطة n».
- Visited stations get a quiet mark on the map; no completion celebration, no streaks.
- The 20 illustrations are converted to vectors once and used only at `illustrationS/M/L`.
- Station 6's tree counts (النخل ٢٠ / ١٩، الأعناب ١١ / ١٠): **the owner delegated the check to engineering** (2026-11-26). Once Tanzil's text is in the repo, the counts are recomputed from the text with a written definition of what counts, the verse lists are published in `docs/content/station-6-counts.md`, and the data is set to the verified numbers. More broadly, a build-time test checks that every verse key in the app's data exists and every quote and highlight sits in its verse (ADR 0001 confirmation).

## 9. المحفوظات → Collections («مجموعات»)

**Superseded in part by ADR 0012 (2026-11-26):** the flat Saved list becomes named collections (S1). The sync rules below still apply, per collection.

**Agreed 2026-11-26** (owner chose B).

- Ayahs saved from the Mushaf and quotes saved from doors, with the type filter; each item opens its source.
- **Stored on the device, and synced to Firestore when the user is signed in.** Path `users/{uid}/saved/{itemId}`, readable and writable only by that user (rules). On sign-in, device and cloud items are merged (union, newest wins on the same item). On sign-out the device copy stays. Deleting the account deletes the synced items (ADR 0005's deletion function).
- Without an account it works fully, device only.

## 10. البثوث (Live) and videos

**Agreed 2026-11-26.**

- **Lives are on TikTok.** TikTok has no official way to play a LIVE inside another app (official embeds cover single videos and profile cards only; no public LIVE API; checked 2026-11-26, to re-check on TikTok's developer site before building). A live card's «افتح في تيك توك» opens the presenter's LIVE in the TikTok app, or the browser if TikTok is not installed.
- Lives keep the filter (الكل / تلاوة / أسئلة / تدبّر), «ذكّرني» (local notification) and the «مباشر الآن» push (ADR 0005).
- **A separate section of videos (owner):** YouTube videos whose links moderators add in Admin, played **inside the app** with YouTube's official embedded (IFrame) player. Android uses a maintained wrapper of the IFrame player; iOS a web view with the same player later. No YouTube API key is needed to embed; YouTube's branding and controls stay as YouTube requires.
- Anyone can watch, without an account. Moderators (`streams.manage`) add, edit and remove lives and videos.

**Live schedules (owner, 2026-11-26).**

- A live show is a **weekly schedule**, not a one-off: days of the week, a time window and the time zone it is set in (e.g. daily 17:00–19:00, or Sunday and Thursday 20:00–21:00, `Asia/Amman`). Stored with an IANA zone so daylight saving is handled.
- Each user sees the times **in their own local time**.
- **Status comes from the schedule (owner chose A):** inside a window the card shows «مباشر الآن» and the «مباشر الآن» push is sent at the window's start by a scheduled Cloud Function; outside, the card shows the next occurrence.
- Moderators can **cancel one occurrence** or **add a one-off** live outside the schedule.
- «ذكّرني» reminds before **every** occurrence of that show until the user turns it off (local notifications, rescheduled when the schedule changes).
- New YouTube videos send **no push** for now (no answer given; can be added later as its own Settings switch).

## 11. Mushaf index (الفهرس)

**Agreed 2026-11-26.** Tabs السور (ayah count, start page), الأحزاب (60, the user's own marked), الأجزاء (30); tapping opens the Mushaf there.

**Search (owner chose A), fully offline:**
- surah names and numbers; jumps typed as «٢:٢٥٥», «البقرة ٢٥٥» or «صفحة ٥٠»;
- words of the Quran, matched on the Tanzil simple text with diacritics removed and letter forms unified (the same letter skeleton as the quote matcher, README), so «الصابرين» finds every ayah containing it;
- results show the full ayah (in the card font) with the match highlighted; tapping opens the Mushaf at that ayah, highlighted.

## 12. Settings

**Agreed 2026-11-26.** Groups in order: المظهر; التذكير (sun-based, off by default); الإشعارات (a switch per push category, all on; new); الموقع والقمر; الاستماع (علي جابر only for now; downloaded surahs; the mushaf is bundled); حسابي في المجتمع; **الخصوصية** (new: the analytics and crash-report switch, a link to what is collected, «رأيك» feedback); عن التطبيق («من نحن وكيف نفهم ديننا» is **hidden in the first APK** (owner: not needed now); sources and licences; version and update check).

- **Location (owner chose A).** Only Android's approximate location (about 1–3 km), never precise; it is enough for sun and moon times. Without permission the user picks a city from an **offline list in the APK** from GeoNames (cities above 15,000 people, Arabic names where available, coordinates and time zone; about 2 MB; credited, CC BY 4.0).
- Location is used for: moonrise and moonset, rise and set directions, sun times, «أوقات التسبيح» and the sun-based reminders, night 1 of the lunar month, and which eclipses are visible. Moon phase works without it.
- **Analytics (ADR 0008):** off until the user agrees in a one-time prompt; the switch in الخصوصية turns it off at any time.

**App update in Settings (owner, 2026-11-26).** عن التطبيق always has a «تحديث التطبيق» row with the installed version. When an update is available and not installed, a red dot (`status.danger`) shows on the Settings gear on Home and the الذكر hub and on that row, which is highlighted, until the update is installed. Dismissing the banner does not clear the dot.

## 13. The study engine (ADR 0012)

**Agreed 2026-11-26.** البيت is a study app. Collections (S1), advanced search by word, root, lemma and phrase with combinations and scope (S2), word study (S3), related verses (S4), the ayah study panel (S5), the surah overview (S6), plus copy of the real text (P2), play scope (P5), recent pages (P6) and a sleep timer (P8). All offline. Tapping a word in the Mushaf opens word study. Screens wait for the designer ([design-requests.md §6](../design-requests.md)).

**Results by how the Mushaf writes them (owner, 2026-11-27).** The Mushaf spells some words differently in different places («إِبْرَٰهِيمَ» / «إِبْرَٰهِۦمَ», «عِبَادِ» in al-Furqan 63 / «عِبَٰدَ» in az-Zukhruf 19), and the letters searched for can belong to different words («عباد» inside «عِبَادَة»). Advanced search results can therefore be shown **«حسب الرسم»** as well as «حسب السورة»: one group per spelling, labelled with the Mushaf's own spelling of the word's stem (prefixes such as «و» left out), most frequent first, each listing only the matches written that way. The reader sees the difference before opening a verse.
