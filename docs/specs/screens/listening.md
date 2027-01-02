# Screens: Listening: the dock, the player bar, the radio's sound

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The dock (Q4b)

Changed 25 December 2026 (ADR [0051](../../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)). The owner, from his phone, 24 December 2026: "Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel. I'm not sure about this." The board's Q4b is no longer what is drawn.

- **It has play or pause, the words, and close at its end.** The words are the ayah being recited with the reciter under it; a tap on them opens the Mushaf at that ayah. The next ayah is no longer here: it is one tap away, in the reader, with every other control.
- **Close stops the recitation, and the dock goes,** whether the recitation was playing or paused. It is the same act as the close of the reader's player bar, and is counted the same: one `audio_stop` with the reason `user`. Its drawing is small and quiet (the × at 16, in `textMuted`), its target a whole 48, and a screen reader hears «أغلق المشغّل».
- **It shows on the main page and on every page of قُرآن:** the index with the shelf as its third tab, the search, «التنزيلات», a collection's own page, the page a note is written on, and the study pages when they come. On the Mushaf page the reader's own player bar takes that slot, so the two never stack. While the radio plays, the slot on the Mushaf page is the radio's dock's, drawn by the reader ([the reader](reader.md), "The radio on the Mushaf page").
- **It shows nowhere else:** not on the Moon's pages, حسابي, الإعدادات, «ما نحفظه عنك», «عن البيت», the sources, or the page of a required update. **The sound goes on there.** The nearest control is then one Back away, on the main page; on Android the phone's notification and lock screen hold play, pause and stop as well. This is the part the owner was unsure of, and the first thing to look at if he turns it back.
- **One function says where it shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app: a page added without one does not compile. Turning the decision back is a change to that function alone.
- It shows while a recitation is under way, playing or paused, and takes the app's look.
- **While the sound is being fetched** (owner, 23 December 2026), here and in the reader's player bar: from the tap until the first sound, a ring turns around the play button, and again whenever the sound stops to fetch more, or the next surah's file is on its way. The button is the pause for as long as the wish is to play, so a press while it loads pauses: what was being fetched stays ready and does not start by itself. A screen reader hears «يُحمَّل الصوت» as the button's state. With reduced motion the ring is still. A recitation that cannot be fetched says why ("A sound that fails", below), and the ring goes.
- **A sound that fails ends the recitation where it stopped, and the dock or the player bar says why** (25 December 2026; the cause's line since 31 December 2026, the design's answers of 30 December, "A failure in the dock and in the player bar"; [errors.md](../errors.md), version 3). It fails when its surah cannot be fetched, and when the phone's player gives up on the file, at its opening or in its middle: the connection lost while it is fetched, or a file that cannot be played. A connection is waited for first ("A connection that is lost is waited for", below); every other failure ends the recitation, once: the ring goes, and the button is play again.
  - **The second line says why, for as long as the dock or the bar stays.** In the dock the cause's sentence stands in the place of «علي جابر ، تلاوة»; in the reader's player bar it stands under the title, in the reciter's place. It is the cause's one sentence, the same as everywhere else in the app:

    | What happened | The line |
    |---|---|
    | No connection when the surah was asked for, or when its file was to be opened | «لا اتصال الآن.» |
    | The connection was lost after the recitation had begun | «انقطع الاتصال ، فتوقفت التلاوة.» |
    | The service that says where a surah's sound is, or the sound's host, answered with an error | «الخدمة لا تستجيب الآن ، حاول بعد قليل.» |
    | The surah's sound is no longer at its source | «لم تعد هذه التلاوة متاحة من مصدرها.» |
    | A surah kept on the phone whose file cannot be played | «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.» |
    | Anything the phone cannot tell apart | «حدث خلل لم نتوقعه.» |

  - **A connection that is lost is waited for** (31 December 2026; [errors.md](../errors.md), "Solve it first").
    - **It is held, not ended.** With no connection, the dock or the bar stays with the pause and its ring, and its line is «انقطع الاتصال ، تُكمل وحدها حين يعود» (Q4d); for a recitation that was asked for with no connection it is «يُكمل وحده حين يعود الاتصال». Both are the design's own words. The ayah stays lit. When the connection is back the recitation goes on with no press, from the start of the ayah where the sound stopped.
    - **For five minutes at most,** by the clock and not by the wait, so that a phone that slept through them does not begin to recite in a quiet room later. Then the recitation is over and the line is the table's. The number is engineering's ([design requests](../../design-requests.md)).
    - **A pause, the close, or the sleep timer** ends the waiting. After a pause or the timer, play asks again.
    - **When the phone says that it has a connection** and the sound's place was not reached, it is tried twice more, after two seconds and after four, with only the ring to show it. Then it is said.
    - **It is one recitation** for the counts, and the silence is not counted as listening.
    - **Android keeps the player's service in front while it waits,** so that this holds with the screen off and the app behind another.
    - Only a connection is waited for. A service that answered with an error is said at once.
  - **A file on the phone that does not play gives way to the network.** With a connection the recitation goes on from there, from the start of its ayah, and nothing is said over it; without one the table's line is said. Either way the surah's row in «التنزيلات» says «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.», with the trash, until the person deletes it: the file is theirs, and the app does not delete it. A decoder of the phone that does not start says nothing of the file, and marks none.
  - **A file on the phone whose record does not read** (where each ayah begins) has the record fetched again and kept, and plays from the phone. It took the whole sound from the network before, without a word.
  - **The dock is never without its control.** When the surah's name cannot be read, its number stands in the name's place.
  - **The sentence is whole.** It takes as many lines as it needs, and the dock or the bar is taller by them; nothing ends in an ellipsis. Around a Mushaf page fitted to its height the bar keeps its height as far as the words allow ([the reader](reader.md), "Large text around the page"). No colour changes: the line is in the muted ink of the line it replaces.
  - **Play tries again,** from the ayah where the sound stopped, with the file fetched anew. Of a selection it plays what was left, not the selection from its start. The cause's line goes with the press. The try is a recitation of its own for the counts.
  - **A press on the dock's words** opens the Mushaf at that ayah, as always; the bar there says the same line.
  - **Close** ends it, as it ends any recitation.
  - **A screen reader** is told the line once, when it comes.
  - **The ayah where it stopped stays lit** in the reader, as a paused recitation's does.
  - **A cause is never guessed.** The player takes it from the service's own answer, or from the phone's player (on Android, Media3's own code for the error; on the iPhone, whether the error is the connection's). A connection that fails before any of the recitation was heard is «لا اتصال الآن.»; after, it was lost. A file that cannot be played is said only of one kept on the phone, where deleting it mends it.
  - **A file that cannot be opened fails at the ayah that was asked for,** and the phone's player is asked for nothing more (31 December 2026, a fault of version 0.25.3 mended). Tried on an emulator with its network cut, that version said «لا اتصال الآن.» and went to the surah's first ayah, on a first play and on a play pressed again after the connection was lost, and the next play began from there. The player had given up on the file while it opened and was still told to play; Media3 behind its session then opens the file again from its start, and that place was taken for the recitation's. Now what the player says after opening is read first. Tried again on the emulator: the stop at البقرة ٢٢ said «انقطع الاتصال ، فتوقفت التلاوة.», play with no network said «لا اتصال الآن.» at the same ayah within three seconds, and play with the network back went on from it.
  - **A file that is slow to open is waited for, at the ayah that was asked for** (31 December 2026). On Android the wait for a file to open ended after twenty seconds whatever the phone's player said. Tried on an emulator with its connection slowed: twenty-three seconds after «استمع» on البقرة ٤ the page went to the surah's first ayah, since the player was sent to its place before the file could be moved in, and the file's start was taken for the place. Now the file is waited for as long as Media3 says it is fetching it; the ring turns, and anything the person presses ends the wait. Tried again: the place stayed at ayah 4 for the fifty seconds until Media3 gave up, and the line said «لا اتصال الآن.» there. **Not seen:** a file that opens after such a wait and then plays, since the emulator's slowed connection delivered nothing in the end. **The iPhone's player** still waits twenty seconds at most; it was not tried.
  - **Before 31 December 2026** the reader said «الاستماع غير متاح بعد» for four seconds and its player bar went; outside the reader the dock stayed with play and said nothing. That line is gone from the app.
  - **Before 25 December 2026,** a file lost in its middle left the button as the pause and the recitation under way, silent, without end: the phone's player keeps its wish to play after an error, and the app took the wish for the sound.
  - **Not yet:** the `problem` of `listen` is still sent by nothing ([the tracking plan](../../analytics/tracking-plan.md), "When a problem is counted"). None of it was heard on a real phone with its connection cut.
- **A call, or another app's sound, ends nothing** (25 December 2026; what the app did already, written down). The sound is the phone's to take. On Android the player is told the recitation is speech and is left to follow the phone's rules itself (`PlaybackService`; Media3's handling of audio focus):
  - **A call, or any sound that takes the phone for a time,** silences the recitation. The wish to play stands, so the button stays the pause, with no ring: nothing is being fetched. The recitation goes on by itself when the call is over.
  - **A sound that only asks others to lower theirs** (a spoken direction, a chime) silences it in the same way for that moment: a recitation is not played under another sound.
  - **Another app that takes the sound for good** (music started elsewhere) pauses it: the button is play, and it goes on when the person presses it. So does a headset pulled out.
  - **On the iPhone** a call pauses it (AVPlayer pauses itself). The app adds nothing when the call is over: if AVPlayer plays on by itself the recitation goes on, and if not it stands paused until the person plays on. Which of the two it does is to be heard on an iPhone.
  - None of these is an end, and none is counted as one. The silent time is not counted as listening.
  - Read in Media3's documents and source for the version in use, and in Apple's; not yet watched on a phone.
- The radio takes the same slot with its own dock ("The radio's dock" below). **A page that holds the sound's own control shows no dock** (ADR 0051): the reader for the recitation, ذِكر and the radio's page for the radio, and the reader for the radio too, where the radio's dock is the reader's own, in its player bar's slot. A live will take the slot with its stage. Only one sound plays at a time ("One sound" below), so the two docks never show together.

### The player bar in the reader (Q4)

Built 24 December 2026 as the board draws it; changed 25 December 2026 (ADR [0051](../../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)). The owner, from his phone, 24 December 2026: "Also player design is not the best, with the x button." The board's Q4 is no longer what is drawn.

- A caption says what is playing: the surah and the ayah («البقرة ١٥٢») and the reciter who is heard («علي جابر», «محمد أيوب»).
- **The caption is the way to another reciter** (built 2 January 2027, version 0.45.1; the owner, the same day: "I want an easy way to change it in Quran when trying to play"). A small arrow down follows the name. A press anywhere on the caption opens «القارئ» straight over the page; a choice closes it, and the recitation goes on in the new voice from the start of the same ayah. The caption is a whole 48 tall and ends before the close. A screen reader hears the two words and «غيّر القارئ». While the caption says why a sound failed, it is words alone.
- **Under it are five controls, the recitation's alone,** each a whole 48 target, spread over the bar with play in the middle: repeat (off, the ayah, the surah), previous, play or pause, next, the speed (١×، ١٫٢٥×، ١٫٥×، ٠٫٧٥×). On the narrowest phone (320 dp) 13 lie between each two.
- **Close is not in the row.** It sits at the end of the caption's line, in the bar's corner: the × drawn small and quiet (16, in `textMuted`), in a whole 48 target that shares its room with no other. It stops the recitation and closes the bar, as × did. A screen reader hears «أغلق المشغّل».
- **The caption's line is 48 tall,** as tall as the close's target: a target of 48 in the corner cannot lie over the speed's target under it. So the bar is 98 tall at every text size (measured on its pictures); it was 75 at 100%, 82 at 130% and 93 at 200%. The page over it has that much less height while a recitation is under way. Measured at 100% ([quran.md](../../testing/quran.md), "The page check"): on the two ordinary phones the page's own letters keep their size and its lines stand closer; on the narrowest phone (320 by 568) they are 6% smaller than under the bar before; a tablet and a phone on its side have the one-row bar, which is as tall as it was.
- **The caption never runs under the close.** A title too long for its line ends in an ellipsis before it; a screen reader still hears it whole.
- **What is heard comes before who is heard** (0.46.1). Where the surah and the ayah do not fit beside a long name, the name ends in an ellipsis: six tenths of the line are always the title's. Only the largest text on a narrow phone comes to this.
- Where the bar is 420 dp wide or more (a phone on its side, a tablet) the caption sits beside the controls on one row, and close is the last thing on that row.
- **Nothing in the reader's player exists only as a long press** (brief, "Removed"): close is a control of its own.
- **No gesture closes the player.** A pull on the bar would sit beside the page's own swipes, and a recitation ended by a slip of the thumb is worse than one more button.
- The speed's text follows the text size only as far as its target holds it, so it never takes the room of the control beside it.
- **It takes the page's side** (25 December 2026): where «لون الصفحة» sets the page apart from the app, the bar is dark on a dark page and light on a light one, like everything else that stands on the paper («إعدادات القراءة», below). The dock keeps the app's look.

### The reciter: what the player does ([ADR 0076](../../adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md))

Built 2 January 2027 (version 0.44.1). The reciters are علي جابر, محمد أيوب and, since 0.46.1, محمود خليل الحصري, and since 0.47.1, سعد الغامدي; one more comes with each version.

- **علي جابر is heard until the person chooses:** in the player bar, in an ayah's «المزيد» before anything plays, in «إعدادات القراءة» or in «التنزيلات». The choice is one for the whole app and is kept on the phone.
- **Changed while a recitation plays, it goes on with the other reciter** from the start of the ayah being recited, with its end and its timer as they were. It is the same recitation for the counts.
- **Changed while one is paused, nothing sounds.** Play goes on from that ayah with the other reciter. After one that ended by itself, play goes on from the next ayah, as always.
- **The reciter's name** stands in the dock («محمد أيوب ، تلاوة»), in the reader's player bar, and on the lock screen.
- **A surah that does not come is asked of its other place at once,** where the reciter has one and the phone has a connection: from the start of the ayah where the sound stopped, with only the ring to show it, and once for a surah. What is said of a sound that fails ("A sound that fails", above) is said when neither answers.
- **An ayah the reciter says twice in a row is one ayah.** It is lit for both sayings, «السابقة» and «التالية» step over both, and one ayah heard alone or repeated is heard with both. محمود خليل الحصري says الصافات ١٥١ twice. He joins it to ١٥٢ without a pause, so heard alone it ends where his voice goes on. سعد الغامدي says ten ayahs twice, and joins about 250 ayahs to the next, most of them in الصافات and the short surahs.
- **What is on the phone is played from the phone,** as before, each reciter's own.
- **The radio does not follow the choice:** its station is chosen on its own page ([dhikr.md](dhikr.md), "The stations (R2)"). A clip is made with علي جابر's voice.

### «استمع حتى» and «مؤقت النوم»: what the player does (Q5's two listening rows)

The player's part is built, 24 December 2026. The two rows are in the sheet of reading settings since 25 December 2026 («إعدادات القراءة», "The three listening rows", below); until the person chooses there, both settings hold what the design gives them.

- **«استمع حتى» says where a recitation that runs on stops by itself:** القرآن كله ، ويتكرر (until the person chooses), نهاية السورة, نهاية الحزب, نهاية الربع, or آية أختارها. The surah, the hizb or the quarter is the one the ayah being recited is in. Before this, «استمع» on one ayah ran on from surah to surah, to the end of the Mushaf.
  - **«القرآن كله ، ويتكرر» has no end** (the owner, 2 January 2027, version 0.46: "Must be by default full quran and repeating, unless the user chose Surah, Hizb, ...etc"). The recitation runs on from surah to surah, and after سورة الناس it goes on from الفاتحة, until the person or «مؤقت النوم» stops it. «التالي» on the last ayah goes to the first. The design's own start was «نهاية السورة», which is now a choice like the others. Nothing had been kept for it, so a phone that never chose, and one that chose it again, both take the new start.
  - **It governs the recitation of one selected ayah,** which runs on from it. Several selected ayahs are recited exactly, and end with their last one, whatever the setting says.
  - **The stop is after the last word of the last ayah,** never inside an ayah. The player looks at the sound ten times a second, and looks again at the moment an ayah ends, so the next ayah does not begin.
  - **A hizb or a quarter that ends in the next surah is followed there:** the recitation crosses the surah's end, the next surah's sound is fetched as before, and it stops inside that surah.
  - **Where a part ends is the Mushaf's own data:** the surahs' lengths and the hizbs' quarters that the index lists. A part ends at the ayah before the next one begins. If that data cannot be read, the recitation ends with its surah.
  - **After the stop the player stays,** and says that the recitation finished: it did not fail, and nobody stopped it. Play then goes on from the next ayah, to the next end of the same kind (the next surah's end, the next quarter's). After the Mushaf's last ayah, play recites that ayah again; only «القرآن كله» goes round.
  - **Changed while a recitation plays, it holds for that recitation** from the ayah being recited.
  - **«التالي» past the limit** takes the limit of the place it lands in, and so does a place reached from the lock screen: a recitation never runs on because its limit fell behind it.
  - **Play pressed outside the app after a stop** (the lock screen, the notification, a headset) is taken as the app's own play: it goes on from the next ayah, with its limit, its timer and its count. Sound is never left running with nobody following it.
  - **«التالي» on the Mushaf's last ayah stays on it,** unless «القرآن كله» holds. It used to end the app.
  - **A repeat was asked for on the player and comes first.** A repeated ayah never reaches the limit. A repeated surah starts over at its end, also when the limit is that end; a limit that falls before the surah's end still stops there.
- **«آية أختارها»** is the last ayah recited. It can be in a later surah.
  - **An ayah before the one being recited is refused,** and the screen is told which ayah is being recited, so it can say so. The ayah being recited itself can be chosen: the recitation stops at its end. An address that is not an ayah of the Mushaf is refused too. A refusal changes nothing.
  - **It is for one listening.** Once a recitation has reached it, or starts past it, the choice is given up and the setting is «القرآن كله» again, so the row always says what the recitation will do.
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
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When listening is counted"): `audio_play` when a recitation starts and `audio_stop` when it is over, with `finished`, `sleep_timer`, `user`, `other_sound` or `error` and the time it sounded. That time is what the phone's player itself says was heard: never a pause, the wait for the sound, a silence a call made, or anything after a file failed ("A sound that fails" and "A call" above). The two `setting_change` events are sent by the rows.

**Not built yet**

- **Choosing the ayah** for «آية أختارها». The player takes any ayah; no screen offers one yet. An ayah is best picked on the page itself: it will be chosen from the ayah's own «المزيد», in a later version.
- **`other_sound`** is built on the player's side ("One sound" below); no phone sends it until a page can start the radio.

### The radio: what its player does (the sound under R1, W2c and the dock)

Built 25 December 2026, and since the same day started by the radio's card, its own page and stopped by its dock ("ذِكر", "The radio's own page" and "The radio's dock" below). Where "on air now" comes from is ADR [0052](../../adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md)'s: it is worked out on the phone.

- **A station is a table and a start.** The table says, for each surah, which part of its file is on air: where it begins in the file and how long it lasts. The start is a moment at which the first surah began. From these two and the clock, every phone works out the same surah and the same place in it. Both are the same for every phone: a place on air is never worked out from the timings one phone happens to hold.
  - **There is a station for each reciter** ([ADR 0077](../../adr/0077-a-station-for-each-reciter.md), 2 January 2027). Each plays its own reciter's sound, from the phone or from either of its two places.
  - **The table is in the app** (ADR 0052). Of a reciter added since 0.44.1 it is the times their recitation is followed by. علي جابر's is made when the app is built, from the reciter's own timings, the ones the `recitation` function answers with; the timings file itself is not in the app. A test holds the app's table to those timings surah by surah, so the two cannot part.
  - **A surah is on air from the beginning of its file to the end of its last ayah.** What is recited before the first ayah is on air too. The three surahs whose first ayah the timings start a little below zero (19, 23 and 30) are on air from zero, like the others.
  - **One whole loop is 25 hours, 24 minutes and 57.314 seconds** (91,497,314 ms) for علي جابر, and 32 hours, 25 minutes and 11.038 seconds (116,711,038 ms) for محمد أيوب, and 42 hours, 43 minutes and 32.930 seconds (153,812,930 ms) for محمود خليل الحصري, and 24 hours, 44 minutes and 40.352 seconds (89,080,352 ms) for سعد الغامدي.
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
- **A start nobody pressed** (26 December 2026; [ذِكر and the radio](dhikr.md), "The radio's settings (R3)": «شغّلها عند فتح ذِكر»). The ذِكر page's opening may ask for the radio. Such an ask is answered only when the radio is not under way, no other sound has the player ("One sound" below: it stops nothing), and the source answers for the surah on air, from the phone or over a connection. Otherwise nothing starts and the player's state does not change. A listening begun this way that fails before any of it is heard ends off, not failed; once it has been heard it is a listening like any other, and so is one a press has joined.
- **What it says:**
  - **off;**
  - **loading,** from the tap until the first sound, and again whenever no sound comes: the sound stopped to fetch more, or the next surah's file is on its way. It names the surah on air as soon as the station is known;
  - **playing,** with the surah on air and the one after it. It is said once sound is heard: the engine no longer waits and its place moves;
  - **failed,** when the station or a surah's sound cannot be fetched;
  - **no connection,** when that is why. It is known only when a request fails: nothing tells the app beforehand that there is no connection. A connection lost while a file plays is said as loading.
  - **Never the ayah.** What it says holds nothing finer than the surah. The ayah is said apart, to the Mushaf page alone ("The ayah that is heard", below).
- **The ayah on air** is worked out when it is asked for, for «افتح السورة التي تُتلى» alone ("The radio's own page" below): the place the schedule gives, read against the timings the surah's file comes with, the same ones the reader's recitation follows.
  - What is recited before a surah's first ayah counts as its first ayah.
  - When those timings are not on the phone and cannot be fetched, it is the first ayah of the surah on air.
  - It is the air's ayah, not this phone's sound's, which may be a moment off it; and it is worked out whether or not the radio plays.
  - It is never shown as a number on the radio's screens, and never sent.
- **The ayah that is heard** is said while the radio plays, for the Mushaf page alone, which lights it and turns with it ([the reader](reader.md), "The radio on the Mushaf page"; built 26 December 2026).
  - **It is the ayah this phone's sound is in,** by the timings the surah's file came with, looked at ten times a second with the sound. What is recited before a surah's first ayah counts as its first ayah.
  - **It is said while sound is heard,** and it is what this phone sounds: it does not wait for the clock to be corrected or for the phone to be on the air to the second (changed in 0.14.1; [the reader](reader.md), "The radio on the Mushaf page"). With no sound none is said: an ayah is never guessed.
  - **So it can differ from the ayah «افتح السورة التي تُتلى» opens at,** which is the air's own ayah, worked out from the schedule whether or not the radio plays. The two are the same ayah while this phone is on the air, which it is kept within 2 seconds of; a phone left off the air until a surah's end lights what it sounds.
  - It is never shown as a number, and never sent.
- **A file lost in its middle is opened anew by itself, once** (the owner, 25 December 2026: "whenever possible to solve we should solve it"; [errors.md](../errors.md), row L2). When the phone's player gives up on a file while it sounds, the radio says that it loads, opens the file again, from its other place where it has one, and joins the present: the listening goes on, and what was on air meanwhile is not heard. It is tried once for each loss: after sound has been heard again, a later loss is mended the same way.
- **A sound that cannot be had ends the radio, and says so.** That is: a surah that cannot be fetched; a file the phone's player cannot open, from either of its places; and a file that was lost, opened anew, and gave up again before any sound came. Then the radio is over, once: nothing sounds and nothing more is tried until the person asks. It says «no connection» when that is what the source said, and «failed» otherwise: the phone's player does not say why it gave up on a file, so that is said to be the connection only when the phone itself says that it has none.
- **«مؤقت النوم», the radio's own.** It is another choice than the recitation's, kept apart on the phone; neither changes the other ("One sound" below).
  - **Its time counts from the start of a listening,** or from the moment it is chosen while the radio plays. The same time chosen again starts it over; «مطفأ» ends the count.
  - **When the time is up the ayah on air is heard to its end,** by the timings the surah's file came with, and the radio stops there. With no sound at that moment (its file is on its way) it stops at once, and so it does at a surah's end.
  - **It is counted on the phone's steady clock,** so a correction of the radio's clock in the middle does not move it.
  - **Nothing starts the radio again but the person.** The choice is kept, and counts anew with the next start.
- **Downloaded surahs are used first,** with or without a connection: the radio takes its sound from the same source as the recitation (ADR 0034), which gives the phone's own file when it has one.
- **It plays at the reciter's own speed,** whatever the recitation's speed was last set to.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When the radio is counted"): a listening begins when the radio is asked for while it is not under way, and is over when the person stops it, its timer runs out, another sound begins or it fails. `radio_play` is sent once when it begins, with the control that asked (`dhikr`, `radio`), and `radio_stop` once when it is over, with `user`, `sleep_timer`, `other_sound` or `error` and the time it sounded. That time is what the phone's player itself says was heard: never the wait for the sound, a silence a call made, or anything after a file failed. A play asked for while it plays is the same listening. Nothing of the surah, the ayah or the station is sent.

**Not built yet, for the radio's sound**

- **A play that comes from outside the app after a stop,** and what the notification and the lock screen offer (version 9).
- **Deleting a downloaded surah while the radio plays it.**

### One sound: the recitation, the radio and a live never play together (ADR 0038)

Built 25 December 2026 on the players' side, and met by a person since the version in which the radio plays, the same day.

- **One place knows which sound plays:** none, the recitation, the radio, or a live.
- **Starting one stops the other.** The one that was playing is stopped, not paused: nothing of it is left, as when the person stops it.
  - **The radio started over a recitation:** the recitation's player bar and its dock go, at the tap. A recitation that was paused, or had ended and still showed, goes the same way.
  - **A recitation started over the radio:** the radio is off, at the tap.
  - **The sound that gives way falls silent at the tap,** not when the new sound is ready: the player is emptied before the new sound is fetched.
- **A live is the third** (27 December 2026; [live.md](live.md), "The sound of a live"), in a build that has a sound for one. Its sound comes from the voice server and not from the player, so it only takes its turn: entering a live stops a recitation or the radio, and empties the player, before the live is joined; starting either in a live ends the live's sound at the tap, and the live's page says so. A radio that starts by itself with ذِكر does not start over a live.
- **Nothing returns by itself.** When the sound that took over ends or is stopped, the one it stopped does not come back (the map of stage 4, point 19, is not decided). The person starts it again; the radio then joins the present.
- **The recitation's speed is its own.** The radio always plays at the reciter's speed. The speed the person chose is kept while the radio plays, also when it is changed meanwhile, and the next recitation has it.
- **«استمع حتى» and «مؤقت النوم» are the recitation's own.** The count of the timer ends with the recitation the radio stopped, and never stops the radio.
- **Each sound has its own «مؤقت النوم»** (decided 25 December 2026; the map of stage 4, point 34). The recitation's is chosen in «إعدادات القراءة», the radio's on its own page, and each is kept apart on the phone: a person who falls asleep to the radio and reads with a recitation by day does not find one cutting the other short. The radio's stops the radio at the end of the ayah on air, as the recitation's stops a recitation at the end of its ayah.
- **A stopped recitation's controls touch nothing:** play, pause, the speed and close do not reach the radio's sound.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When listening is counted" and "When the radio is counted"): a recitation the radio stopped sends its one `audio_stop` with `other_sound`, and a radio a recitation stopped sends its one `radio_stop` with `other_sound`. Neither is also counted as the person's stop.
- **Where a dock shows** is ADR 0051's rule for each sound ("The radio's dock" below). Whichever sound takes over, the other's dock goes at the tap.

### Outside the app: the phone's own player

What Android shows of a recitation or the radio among its notifications and on the lock screen. Found wanting and mended on 29 December 2026, while the film for the store was taken.

- **It shows the surah, the reciter's name and the app's mark, and no picture.**
- **Nothing that a sound file says of itself is shown.** Quran Foundation's files carry a photograph and words of their own, and Android laid the photograph over the whole card, in every version up to 0.22.1. Nobody here had chosen it, the design draws none, and the right to show it is not ours. The files are now read without it (`recitationExtractors` in `PlaybackService.kt`, held by `FileTagsTest`); a downloaded surah keeps its file as it came, and shows no more of it.
- **No picture of ours takes its place** ([design-requests.md](../../design-requests.md), "Decided, not asked").
- On the iPhone the app gives the lock screen nothing yet, so nothing of the file is shown there either.

### The three listening rows (Q5)

Built 25 December 2026; «القارئ» was put first on 2 January 2027 ([ADR 0076](../../adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md)). What the player does with the two settings is in "«استمع حتى» and «مؤقت النوم»: what the player does", above; this is the rows. The board draws each as a row that ends in an arrow, and does not draw where the choice is made: what was chosen is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The rows** stand first in the sheet's list, as the board orders them: the row's name, under it what is chosen in the row's quiet second line, and the arrow at the row's end. A long value goes onto a second line of its own; the name is never cut and the arrow keeps its place.
  - They say what the player holds, read from its own settings, not what was last pressed. Until those are read the three rows are not drawn.
  - A screen reader hears the row's name, then what is chosen, and that it is a button whose press is «تغيير الاختيار».
- **A press opens the row's choices in a sheet that takes the place of «إعدادات القراءة».** It is the sheet of «أضف إلى مجموعة»: the row's name as its head, one list, and a still check on the choice that holds, which a screen reader hears as selected.
  - **A press on a choice** chooses it and comes back to «إعدادات القراءة», where the row says it.
  - **Back, or a tap beside the sheet,** comes back to «إعدادات القراءة» with nothing changed. So does a press on the choice that already holds, so there is always a way back on the sheet itself. One more Back closes the settings.
  - With reduced motion the two sheets change places at once, as every sheet does.
- **«القارئ» offers** the reciters by their names alone, in the order they came into the app, and علي جابر holds until the person chooses. «التنزيلات» opens the same list. What a change does to what is heard is in "The reciter: what the player does", above.
- **«استمع حتى» offers** القرآن كله ، ويتكرر (until the person chooses), نهاية السورة, نهاية الحزب and نهاية الربع: the ends that need no picking. None of them can be refused by the player, whatever it is doing, so the sheet has no error to show.
  - **«آية أختارها» is not offered here.** An ayah is best picked on the page itself: it will be chosen from the ayah's own «المزيد», in a later version.
  - **If the player holds a chosen ayah all the same** (it can, and nothing in the app sets one yet), the row says it by its name, «آل عمران ، الآية ٢٠٠», and the sheet shows it as a fourth choice, «آية أختارها» with that name and the check. A press on it only goes back. Any of the three ends takes its place.
- **«مؤقت النوم» offers** متوقف (until the person chooses), ١٥ دقيقة, ٣٠ دقيقة and ٦٠ دقيقة.
  - **While a timer counts, the row says the time left** in place of what is chosen: «بقيت ١٢ دقيقة», in whole minutes, the minute under way counted («بقيت دقيقة واحدة» for the last sixty seconds). Once the time is up and the ayah being recited is heard to its end, it says «حتى نهاية الآية». The sheet says nothing else of the timer.
  - The row changes once a minute, never every second, and is not announced by a screen reader as it changes.
  - When the count ends (the timer stopped the recitation, the person stopped it, or the timer was turned off), the row says what is chosen again.
  - **The time chosen again while it counts starts its time again,** as any change of the timer counts from the moment of the choice. It is not a change of the setting.
- **Other states.** All three settings are on the phone: nothing loads, nothing needs a connection or an account, and there is nothing to be empty.

**Not built yet**

- **«الضغط على آية يفتح»** (أدوات الآية، الدراسة مباشرة): its second choice is «دراسة» (stage 3), and a choice of one is not a choice. Until then a tap on an ayah opens its tools, and `tap_opens` is not sent.
- **Picking an ayah for «استمع حتى»** («آية أختارها»): from the ayah's own «المزيد» on the page, in a later version. `chosen_ayah` is not sent until then.
- **The row in the index's ⋮ menu** (the brief gives that menu «إعدادات القراءة» too). The sheet is in the reader's part of the app.
- **The iPhone's status bar in the reader** keeps the app's side when «لون الصفحة» sets the page apart: its icons can be dark on a dark page. The iPhone gives the app the side of its whole window, not of its bars alone, and turning the window would turn the app's look with it.
- **The reader's question on mobile data in Q10b's look** (the two buttons as the board draws them), and the line of progress under the top bar: only its words changed here.
