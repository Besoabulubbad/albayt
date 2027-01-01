# Screens: «تلاوة اليوم», the daily reading

Part of [the screens' page](../screens.md). The owner's words and what was decided from them are in [ADR 0062](../../adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md). The screens are the board's T0 to T7 and the card's states on W2c (round 5, 30 December 2026; [ADR 0063](../../adr/0063-design-v10-rounds-4-and-5.md)); the words are `design/v10/COPY.md`'s. What engineering chose where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

## What it is

Three recitations a day, «الفجر», «الصباح» and «المساء», a hizb at each, from where the person stopped. The app fills their times from the sun and calls at each as the person asked: with a notification, with an alarm like the clock's, or not at all. It never counts a day that was missed, and never says that a recitation was not read.

## The rules (`:core:domain`, `DailyReading`)

### The recitations and their times

- **Three stand from the start:** «الفجر», «الصباح», «المساء». The person may add their own («أضف تلاوة»), six in all at most, and may turn any off or delete one they added. The three cannot be deleted, only turned off; one that is off keeps its time.
- **A time is the sun's or the person's.**
  - The sun's, over the city of the moon page, worked out for each day: الفجر when the dawn's first light begins (the sun 18° under the horizon; where a night has none, 90 minutes before sunrise); الصباح 20 minutes after sunrise; المساء at sunset.
  - The person's («وقت أختاره»): an hour and a minute they set. It stays until they press «عُد إلى وقت الشمس».
  - A recitation the person added is always at their own time, and is named by it: «تلاوة ١٠:٠٠ م».
- **With no city chosen** the three are 05:00, 07:00 and 18:00, and the row of the city offers to choose one. **Where the sun does not rise or set that day** the same three stand for that day.
- **How it calls,** for each: «إشعار» (what each of the three has until the person chooses), «منبّه», «بلا تذكير». A recitation the person adds begins as «بلا تذكير».
- **Nothing calls before the person has begun.** «ابدأ» on the first opening is the beginning.

### The hizb and the place

- **One hizb at a recitation.** The reading goes in the Mushaf's order from the hizb in hand; after hizb 60 comes hizb 1.
- **A hizb's pages** are from the page its first ayah is on to the page its last ayah is on. A page two hizbs meet on belongs to both.
- **The place** is the hizb in hand and the furthest of its pages that was reached in the reading's mode. A page is counted when it is turned: on the third page of ten, two are read.
- **A hizb is finished** when the person turns the page after its last, or presses «أتممت الحزب» on its last page. The next hizb is then in hand: at the page turned to where it was a turn (that page is the next hizb's own), at its first page where it was the button. The Mushaf's last hizb has no page after it, so it is finished by its button alone. A jump to another part of the Mushaf changes nothing of the place.
- **«ابدأ من حزب آخر»** puts any hizb in hand, at its first page, after one question.
- **Today's recitations are marked** by the hizbs finished today: each one marks the recitation whose time was the last before it was finished (the first of the day if it was finished before any), or the next one not yet marked, and that recitation says which hizb («✓ الحزب ٢»). A hizb finished when all are marked marks nothing and is kept all the same in the place. Yesterday's are not kept: the first write of a new day drops them.
- **What comes next** is today's next recitation that is on and not read; after the day's last, the first of the day after, at that day's own time («الفجر ، غدًا ٦:٠٨ ص»). With every recitation off, nothing comes next.
- **The recitation a reading belongs to** is the last one that is on whose time has come; before the day's first, the day's first. The reader's bar names it.

### What calls, and when

- Calls are set for the **thirty days to come**, for every recitation that is on and has a call, and set again whenever the app is opened, a hizb is finished, the place is moved or a time is changed.
- **A recitation whose hizb was read is not called** that day.
- **What a call says:** «تلاوة اليوم ، المساء» (an alarm adds its time: «تلاوة اليوم ، الفجر ، ٦:٠٨ ص»; a recitation the person added is «تلاوة اليوم ، ١٠:٠٠ م»), and one line with the hizb and where the person goes on («الحزب ٣ ، البقرة ، من الصفحة ٢٥»). It never holds a verse, and never says «تلاوة الفجر» alone: a live can carry that very title.
- **One quiet line at a time.** The next one takes the place of the one before it. A line leaves the phone when the person reads on, when it is pressed, and at the next recitation's time (whether or not that one calls); one the phone would show only after that time is not shown.
- A notification that is more than two hours late (the phone was off) is not said. An alarm that is more than fifteen minutes late does not ring.

## The card on ذِكر (W2c)

One button, beside the radio's card, in five states. It always has the same size.

- **Before the beginning:** «ثلاث تلاوات في اليوم ، حزب في كل تلاوة.» and «ابدأ». A press opens the first opening.
- **After it,** three things in the same places: the hizb in hand («الحزب ٣»); how far, in words («١٠ صفحات» while none is read, then «٣ من ١٠ صفحات») and as one mark for each page; and what comes next with its mark and time («الفجر ، ٦:٠٨ ص», «الفجر ، غدًا ٦:٠٨ ص»).
- **With every recitation off** the foot is empty and keeps its height.
- **A press** opens the reading's page. While a hizb is being read (a page of it is turned) it opens the Mushaf at the place, over the reading's page: Back from the Mushaf is that page.
- **To a screen reader** it is one sentence: «تلاوة اليوم ، الحزب ٣ ، ٣ من ١٠ صفحات ، التلاوة القادمة الفجر ، ٦:٠٨ ص».

## The first opening (T0; `DailyReadingKey` before the beginning)

- «ثلاث تلاوات في اليوم ، حزب في كل تلاوة ، من حيث وقفت.»
- **A row for each of the three:** its mark, its name, its time today and what it follows («٦:١٠ ص ، مع أول الضوء», «بعد الشروق بقليل», «مع الغروب»; with no city the time alone). A press opens its sheet. At its end a chip says how it calls, and a press on the chip changes it, round and round: «إشعار», «منبّه», «بلا تذكير» (a phone with no alarm of the app's is not offered «منبّه»). A screen reader hears «تذكير الفجر: إشعار».
- **The city's row:** its name over «الأوقات من شمسها ، وتتبعها يومًا بيوم»; with none, «اختر مدينتك» over «حتى ذلك: ٥:٠٠ ص ، ٧:٠٠ ص ، ٦:٠٠ م». A press opens the page where the city is chosen.
- **The one sentence that recommends,** said here and nowhere else: «نوصي بتلاوتين في اليوم على الأقل: حزبان جزء ، وجزء كل يوم ختمة كل شهر.»
- **«ابدأ»,** pinned at the foot over «تغيّر كل هذا متى شئت من أوقات التلاوة.» It begins the reading and the page becomes the day's. Where a recitation calls and the phone does not let the app notify, the sheet that asks comes first (below).
- Back leaves with nothing begun, and the card keeps its first state. Changes made to a row are kept.

## The day (T1; `DailyReadingKey`)

- **The top bar:** the way back, «تلاوة اليوم», and the sliders that open «أوقات التلاوة».
- **The ring:** one mark for each page of the hizb, the read ones filled, around «الحزب ٣» and «٣ من ١٠ صفحات» («١٠ صفحات» while none is read). Under it where the hizb is: «البقرة ، من الصفحة ٢٢ إلى ٣١», or «من البقرة إلى آل عمران ، من الصفحة ٤٢ إلى ٥١».
- **The one filled button:** «ابدأ الحزب ٣», or «تابع من الصفحة ٢٥» once a page is read. It opens the Mushaf at the place, in the reading's mode.
- **«تلاوات اليوم»:** a row for each recitation that is on (and any that was read today), in the day's order: its mark, its name and its time, and at its end what it is: «✓ الحزب ٢» if it was read; else a bell for «إشعار», an alarm clock for «منبّه», nothing for «بلا تذكير»; and «بلا إذن الإشعارات» in place of the bell or the clock while the phone does not let the app notify. A press opens its sheet.
- **«الختمة»:** «الحزب ٣ من ٦٠» over a line that fills with the hizbs behind the one in hand, and «لا نعدّ الأيام التي فاتتك.»
- **States:** loading (the bar alone); the Mushaf's parts unreadable («تعذّرت قراءة أحزاب المصحف» with «أعد المحاولة», and no sliders); everything else is content. It needs no network, no account and no place.

## A hizb finished (T3)

Shown once, when the person comes back from the Mushaf after a hizb was finished there (by its last page's turn or by «أتممت الحزب»): the reader closes by itself onto it.

- The ring, full, around the hizb that was finished; «أتممت الحزب ٣»; and its ayahs («البقرة ١٤٢ إلى ٢٠٢», or «البقرة ٢٥٣ إلى آل عمران ١٤»).
- **«التلاوة القادمة»** with its mark and time, and the hizb it begins with: «الحزب ٤» over «من الصفحة ٣٢ ، مع التلاوة القادمة» (the page alone when no recitation is on).
- **«اقرأ من الحزب ٤ الآن»,** outlined: it reads on at once. The measure stays one hizb at a recitation.
- No praise and no count. A press on the button, another hizb taken in hand or the page left ends it: the page is then the day's.

## «أوقات التلاوة» (T4; `DailyTimesKey`)

One press from the day (the sliders), and the row «تلاوة اليوم» in الإعدادات, whose line names the recitations that are on («الفجر ، الصباح ، المساء»; «كل التلاوات متوقفة»).

- **The line about the alarm's leave,** only while a recitation is set to «منبّه» and the phone does not let the app set exact alarms: «المنبّه يحتاج إذنًا من إعدادات الهاتف», «إذن «المنبّهات والتذكيرات» ، ليرنّ في وقته تمامًا. حتى ذلك يصلك إشعار.», and «افتح الإعدادات», which opens that page of the phone. It goes by itself when the leave is given.
- **«التلاوات»:** each recitation with its mark, its name and one line («٦:١٠ ص ، مع الشمس ، إشعار»; «متوقفة» for one that is off; «بلا إذن الإشعارات» in place of how it calls), and a switch that turns it off without losing its time. A press on the row opens its sheet. «أضف تلاوة», while there are fewer than six, adds one and opens the phone's clock for its time.
- **«المنبّه»** (a phone with an alarm of the app's): «صوت المنبّه» over «صوت منبّه الهاتف», which opens the phone's own page for the alarm's kind, where its sound is chosen; and the switch «بعد عشر دقائق» over «زر في صفحة المنبّه يعيده بعد عشر دقائق».
- **«الموضع»:** «الحزب ٣ من ٦٠» over the surah and the page, and «ابدأ من حزب آخر», which opens the page of the sixty hizbs.
- **«المدينة»:** the city's name over «أوقات التلاوة من شمسها», or «اختر مدينتك». It is the moon page's city: changing it here changes it there.

### «ابدأ من حزب آخر» (T8; `DailyHizbsKey`)

The Mushaf's sixty hizbs by the rows of its index: the band of each juz over its two hizbs, each with its number in an outlined circle, the surah and the ayah it begins at, and its page. The hizb in hand is among them: its circle alone is filled, and «أنت هنا» stands after its title. The page opens at its juz.

- **A press asks once** before the place moves: «تبدأ من الحزب ٧؟» over «من آل عمران ، الصفحة ٦٢. موضعك الآن الحزب ٣ ، الصفحة ٢٥.», with «ابدأ من هنا», which moves the place and closes the page, and «ليس الآن», which leaves everything as it was. The hizb whose first page is the place already asks nothing: the page closes.
- **States:** the bar alone while the hizbs are read; the same failure as the day's page, with «أعد المحاولة»; content. It needs no connection and no account.

### A recitation's sheet (T4b)

Opened by a press on a recitation's row, on the first opening, the day and «أوقات التلاوة». Its title is the recitation's («تلاوة الفجر», «تلاوة ١٠:٠٠ م»).

- **«الوقت»,** for the three: «مع الشمس» or «وقت أختاره».
  - «مع الشمس» says today's time and what it follows: «٦:١٠ ص اليوم ، مع أول الضوء. يتبع الشمس يومًا بيوم.»
  - «وقت أختاره» opens the phone's own clock; the time then stands as a row that opens the clock again, with «عُد إلى وقت الشمس» under it.
  - A recitation the person added has its time's row alone.
  - A phone with no clock of its own to open (the iPhone, today) steps the time: the hour, and the minute by fives.
- **«التذكير»:** one of three, each with what it does: «إشعار» («سطر هادئ بين إشعاراتك.»), «منبّه» («يرنّ كمنبّه الساعة حتى تجيب ، ويضيء الشاشة.»), «بلا تذكير» («تجد التلاوة في مكانها حين تفتح البيت.»). A phone with no alarm of the app's is not offered «منبّه». Under them the line about the alarm's leave, while «منبّه» is chosen and the leave is missing.
- **«احذف هذه التلاوة»,** only for a recitation the person added.
- Every change is kept at once; there is no "save". Each is made on the time as it is kept at that moment, so two presses that follow each other at once are both kept.

### The leave to notify (T7)

A sheet before the phone's own question: «نذكّرك بتلاوتك», «نحتاج إذن الإشعارات لنذكّرك في أوقات تلاوتك.», «اسمح» and «ليس الآن». It comes up on «ابدأ» where a recitation calls, and when a recitation is set to «إشعار» or «منبّه» after the beginning, only where the phone does not let the app notify yet, and once in a visit at most. After «ليس الآن» the recitations stay, silent, and each row says «بلا إذن الإشعارات».

## In the Mushaf (T2, the reading's mode)

`MushafKey(daily = true)` opens the reader at the place, with the reading's two bars in the place of the reader's own.

- **On top:** the way back; which recitation and the page of the hizb the person is on («تلاوة الصباح ، ٢ من ١٠»; «تلاوة ١٠:٠٠ م ، ٢ من ١٠»; «تلاوة اليوم ، ٢ من ١٠» with every recitation off) over one mark for each page, the turned ones filled; and the ⋮, «المصحف كاملًا», which opens the whole reader at the same page. This bar does not hide by itself: its marks are how the hizb is seen to move.
- **At the foot,** in the player bar's slot while no sound holds it: how much is left («الحزب ٣ ، بقي ٨ صفحات بعد هذه»; «بقيت صفحتان بعد هذه»; «بقيت صفحة بعد هذه») over «تُحسب الصفحة حين تقلبها», and «توقّف هنا», which closes the reader with the place kept. On the hizb's last page: «الحزب ٣ ، الصفحة الأخيرة» over «اضغط حين تتمّها ، أو اقلب الصفحة», the button «أتممت الحزب», and one line under the top bar, «نهاية الحزب ٣».
- **Pages are counted** as they are turned, forward only. Going back to look at a page changes nothing.
- **When a hizb is finished** the reader closes, and the reading's page says «أتممت الحزب ٣».
- The search and the reader's settings are not in this mode; they are in the whole reader. An ayah is still selected by a press, with its bar.
- A recitation that is played, the radio or a live takes the foot's place while it is heard; the counting goes on.
- The Mushaf opened any other way has neither bar and counts nothing.

## The calls on the phone (T5, T6)

### The quiet one («إشعار»)

One line on the kind «تلاوة اليوم», with the phone's own notification sound and nothing over the screen. Under it one press, «اقرأ الآن». A press on either opens the Mushaf at the place in the reading's mode, over the reading's page, and the line leaves.

### The alarm («منبّه»)

- **Set as the phone's alarm** (`AlarmManager.setAlarmClock`): the phone shows it as its next alarm, and it rings in deep sleep.
- **When it rings:** the phone's own alarm sound (the one the person chose for the kind «منبّه التلاوة» in the phone's settings), as an alarm, again and again; the screen lights; over a locked screen the alarm's page shows whole.
- **The alarm's page** is always dark, whatever look the person keeps. Four things: «تلاوة اليوم» over the recitation's name («الفجر»; «تلاوة ١٠:٠٠ م»); the time, in the clock's own style; the sun against a line of horizon (under it and outlined for «الفجر», whole over it for «الصباح», half over and half under for «المساء», the line alone for a recitation the person added); and the hizb with where the person goes on («الحزب ٣» over «البقرة ، من الصفحة ٢٢»). Nothing moves on it. Three answers, each 56 high:
  - **«اقرأ الآن»** stops the sound and opens the Mushaf at the place, in the reading's mode, over the reading's page (the phone asks to be unlocked first, as it does for anything);
  - **«بعد عشر دقائق»** stops it and rings once more ten minutes later; it is not there while its switch in «أوقات التلاوة» is off;
  - **«ليس الآن»** stops it. Nothing is said or counted. Back is «ليس الآن».
  - From 150% the two lower answers stand one over the other. To a screen reader the page is one sentence, «تلاوة اليوم ، الفجر ، ٦:٠٨ ص ، الحزب ٣ ، البقرة ، من الصفحة ٢٢», then the buttons.
- **The notification** of a ringing alarm has the same answers in the same order, for a phone that is in use, and cannot be swiped away while it rings.
- **Unanswered for five minutes,** it is quiet by itself and leaves one silent line, which opens as the quiet one does. The five minutes are exact where the phone lets the app set alarms at their minute.
- **After a restart of the phone, a change of its clock or an update of the app,** what was set is set again.
- **A phone that restarted and was not unlocked yet rings too,** as the phone's own clock does ([ADR 0064](../../adr/0064-the-alarm-rings-before-the-first-unlock.md)). Android starts nothing of an app before the first unlock unless the app says it may, and nothing of the app's files can be read then. So the alarm lives apart from the rest of the app:
  - its receiver and its page run in a process of their own, in which nothing else of the app is started;
  - what it needs is kept where the phone reads before the unlock, and nothing more: the alarms to come with the words they show, the words of the answers, the alarm that rings, and the size of text of its page;
  - the page is at the size of text the app last told the alarm (the phone's own size until the app has run once after the update that brought this);
  - **«اقرأ الآن»** asks for the unlock, as always, and the app opens after it;
  - what a version before kept is brought to the new place the first time the phone is unlocked after the update, and the update itself sets the alarms again.
- **A notification («إشعار») waits for the unlock,** as every app's does.
- **«اقرأ الآن» on a locked phone** asks for the phone's unlock; the alarm's page stays behind the question until it is answered, and the app then opens in the Mushaf at the place, whether the app was open, in the background or ended.
- **An alarm set by a version before this one** rings with that version's words (its title and one line) on the new page.

## What is kept, and where

On the phone alone, in the app's own small values: the recitations with their times and calls, the hizb in hand and its furthest page, today's finished hizbs, and whether the alarm offers «بعد عشر دقائق». «ما نحفظه عنك» says so under «على هاتفك»: «أوقات تلاوتك ، وأين وقفت فيها». Nothing is counted by the tracking plan: no event names the daily reading's hizb, page or time, and the page itself is not counted as a page seen (it has no row in the plan; a row there is the analytics review's to add).

The alarms that are set, with the words each shows, are kept apart from those values, in the part of the app's storage the phone can read before its first unlock after a restart ([ADR 0064](../../adr/0064-the-alarm-rings-before-the-first-unlock.md)), with the words of the answers and the size of text of the alarm's page. Nothing else is there: the place in the reading, the times and every other choice stay where the phone reads only once it is unlocked. What is there is what the alarm shows over a locked screen.

## How it is tested

[docs/testing/README.md](../../testing/README.md), "The daily reading".
