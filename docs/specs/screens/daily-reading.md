# Screens: «تلاوة اليوم», the daily reading

Part of [the screens' page](../screens.md). The owner's words and what was decided from them are in [ADR 0062](../../adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md). The board's T1 to T4 are an older idea of it ("later, not final") and wait for the designer's round 5; until then every piece here is one of the board's own. What engineering chose where nobody had spoken is in [design-requests.md](../../design-requests.md), "Decided, not asked".

## What it is

Three recitations a day, «الفجر», «الصباح» and «المساء», a hizb at each, from where the person stopped. The app fills their times from the sun and calls at each as the person asked: not at all, with a notification, or with an alarm like the clock's. It never counts a day that was missed.

## The rules (`:core:domain`, `DailyReading`)

### The recitations and their times

- **Three stand from the start:** «الفجر», «الصباح», «المساء». The person may add their own («تلاوة أخرى», with its time), six in all at most, and may turn any off or delete one they added. The three cannot be deleted, only turned off.
- **A time is the sun's or the person's.**
  - The sun's, over the city of the moon page, worked out for each day: الفجر when the dawn's first light begins (the sun 18° under the horizon; where a night has none, 90 minutes before sunrise); الصباح 20 minutes after sunrise; المساء at sunset. The row says «مع الشمس».
  - The person's: an hour and a minute they set. It stays until they press «عُد إلى وقت الشمس».
  - A time the person added is always their own.
- **With no city chosen** the three are 05:00, 06:30 and 18:00, the row does not say «مع الشمس», and the page has one card that opens the Moon page, where the city is chosen. **Where the sun does not rise or set that day** the same three stand for that day.
- **How it calls,** for each: «بلا تنبيه», «إشعار» (what a recitation has until the person chooses), «منبّه».
- **Nothing calls before the person has begun.** The first press on «ابدأ» is the beginning; until then the page is a description with its times, and no notification is set.

### The hizb and the place

- **One hizb at a recitation.** The reading goes in the Mushaf's order from the hizb in hand; after hizb 60 comes hizb 1.
- **A hizb's pages** are from the page its first ayah is on to the page its last ayah is on. A page two hizbs meet on belongs to both.
- **The place** is the hizb in hand and the furthest of its pages that was reached in the reading's mode. A page is counted when it is turned: on the third page of ten, two are read, and the app says «الصفحة ٣ من ١٠», the page the person is on. It says the page and never how many are left, so no line needs the plural's forms.
- **A hizb is finished** when the person turns the page after its last, or presses «أتممت الحزب» on its last page. The next hizb is then in hand: at the page turned to where it was a turn (that page is the next hizb's own), at its first page where it was the button. Reading on without stopping simply goes on into it. The Mushaf's last hizb has no page after it, so it is finished by its button alone. A jump to another part of the Mushaf changes nothing of the place.
- **«ابدأ من حزب آخر»** puts any hizb in hand, at its first page.
- **Today's recitations are ticked** by the hizbs finished today: each one ticks the recitation whose time was the last before it was finished (the first of the day if it was finished before any), or the next one not yet ticked. A hizb finished when all are ticked ticks nothing and is kept all the same in the place. Yesterday's are not kept: the first write of a new day drops them.
- **Two hizbs a day** is said once on the page: «حزبان في اليوم: تختم القرآن في شهر.» Nothing counts whether it was done.

### What calls, and when

- Calls are set for the **thirty days to come**, for every recitation that is on and has a call, and set again whenever the app is opened, a hizb is finished, the place is moved or a time is changed.
- **A recitation whose hizb was read is not called** that day: once today's ticks reach a recitation, its call of today is taken off.
- **What a call says:** its title is the recitation («تلاوة الفجر»), its line the hizb and where it begins or goes on («الحزب ٣ ، البقرة ، من الصفحة ٢٢»). It never holds a verse.
- A notification that is more than two hours late (the phone was off) is not said. An alarm that is more than fifteen minutes late does not ring: an alarm long after its time is a noise, not a call.

## The card on ذِكر

The card «تلاوة اليوم» is one button that opens the page. Under its title it says the hizb in hand («الحزب ٣») and one line: «الفجر ، الصباح ، المساء» before the beginning, «الصفحة ٤ من ١٠» after it; at its foot are the hizb's page marks. While the hizb is not read yet it holds its title alone.

## The page (`DailyReadingKey`, in `:feature:dhikr`)

The card opens it; Back returns to ذِكر. What is heard (the radio, a live) keeps its dock over it.

- **The top bar:** the way back and «تلاوة اليوم».
- **The hizb in hand:** «الحزب ٣»; a row of marks, one for each of its pages, the read ones filled; «الصفحة ٤ من ١٠»; where it is («البقرة ، من الصفحة ٢٢ إلى ٣١», or «من البقرة إلى آل عمران ، من الصفحة ٤٢ إلى ٥١» for a hizb that ends in another surah); and the one filled button: «ابدأ» before the beginning, «تابع من الصفحة ٢٥» after, «اقرأ الحزب ٤» when a hizb was just finished and none of the next is read.
- **«أوقات التلاوة»:** a row for each recitation, in the order of the day: its name, its time today and how it calls («٥:١٢ ص ، مع الشمس ، منبّه»), and at its end a tick if it was read today, or nothing. A recitation that is off says «متوقفة». A press opens its sheet. Under them «أضف وقتًا», while there are fewer than six.
- **The recommendation,** one muted line: «حزبان في اليوم: تختم القرآن في شهر.» and under it «لا نعدّ الأيام التي فاتتك.»
- **«الختمة»:** «الحزب ٣ من ٦٠», and the row «ابدأ من حزب آخر», which opens a sheet with a stepper from 1 to 60 and the hizb's first surah and page.
- **Cards that appear only when they have something to say,** over the times, each with a title, a line and one button:
  - no city: «الأوقات لا تتبع الشمس بعد», «اختر مدينتك في صفحة القمر لتتبع الأوقاتُ الشمس.», and «افتح صفحة القمر»;
  - the person has begun, a recitation calls and notifications are not allowed: «الإشعارات مغلقة», «اسمح بالإشعارات لتصلك أوقات التلاوة.», and «اسمح»;
  - a recitation has an alarm and the phone does not let the app set exact alarms: «المنبّه قد يتأخر دقائق», «اسمح بالمنبّهات ليرنّ المنبّه في دقيقته.», and «افتح الإعدادات», which opens that setting of the phone.
- **The phone is asked whether the app may notify** once, at the person's first «ابدأ»: from then the recitations call.
- **States:** loading (the page's frame with nothing in the hizb's place); the Mushaf's data unreadable (the app's one failure line, with «أعد المحاولة»); everything else is content. It needs no network, no account and no place.

### A recitation's sheet

- Its title («تلاوة الفجر»).
- **«مفعّلة»**, a switch.
- **«الوقت»:** two steppers. The first holds the whole time («٦:١٠ ص») and steps the hour; the second holds the minute («الدقيقة ١٠») and steps it by fives inside its hour. Under the title «مع الشمس» is said while the time is the sun's. Any change makes the time the person's own.
- **«عُد إلى وقت الشمس»**, only for the three while their time is the person's own and a city is chosen; the line over the steppers then says the sun's time today («وقت الشمس اليوم ٦:١٠ ص»).
- **«التنبيه»:** «بلا تنبيه», «إشعار», «منبّه», one chosen. A phone that has no alarm of the app's (the iPhone, today) is offered the first two, and a recitation kept as an alarm is shown there as what it is: a notification.
- **«احذف هذا الوقت»**, only for a time the person added.
- Every change is kept at once; there is no "save". Each is made on the time as it is kept at that moment, so two presses that follow each other at once are both kept.

## In the Mushaf (the reading's mode)

`MushafKey(daily = true)` opens the reader at the place. It is the reader, whole, with one thing more:

- **The reading's bar** stands where the player's bar stands, when no sound holds that place: «الحزب ٣ ، الصفحة ٤ من ١٠» with «تُحسب الصفحة حين تقلبها» under it, and «توقّف هنا» at its end, which closes the reader. On the hizb's last page it says «الحزب ٣ ، الصفحة الأخيرة» with «اضغط حين تتمّها ، أو اقلب الصفحة» under it, and its button is «أتممت الحزب».
- **Pages are counted** as they are turned, forward only. Going back to look at a page changes nothing.
- **After a hizb is finished** the bar says «أتممت الحزب ٣» with «التالي: الحزب ٤» under it for four seconds, and then counts the next.
- A recitation that is played, the radio or a live takes the bar's place while it is heard; the counting goes on.
- The Mushaf opened any other way has no bar and counts nothing.

## The alarm

- **Set as the phone's alarm** (`AlarmManager.setAlarmClock`): the phone shows it as its next alarm, and it rings in deep sleep.
- **When it rings:** the phone's own alarm sound, as an alarm, again and again; the screen lights; over a locked screen the alarm's page shows whole.
- **The alarm's page:** the sun against a line of horizon (under it for «الفجر», just over it for «الصباح», on it for «المساء», none for a time the person added); the recitation («تلاوة الفجر»); the time; the hizb's line. Three answers:
  - **«اقرأ الآن»** stops the sound and opens the Mushaf at the place, in the reading's mode, over the reading's page: Back from the Mushaf is that page (the phone asks to be unlocked first, as it does for anything);
  - **«بعد عشر دقائق»** stops it and rings once more ten minutes later;
  - **«ليس الآن»** stops it. Nothing is said or counted.
- **The notification** of a ringing alarm has the same three answers, for a phone that is in use.
- **Unanswered for five minutes,** it is quiet by itself and leaves one silent line («تلاوة الفجر ، الحزب ٣»), which opens the reading's page. The five minutes are exact where the phone lets the app set alarms at their minute; without that leave the phone may let it ring some minutes longer.
- **A notification** («إشعار») is one line at its time, with the phone's own notification sound and nothing over the screen; a press opens the reading's page. It is heard, unlike the moon's reminders, because a time to recite that passes unseen is of no use; the alarm stays the one that rings (found on the emulator, 30 December 2026: it came silent, into the phone's silent notifications).
- **After a restart of the phone, a change of its clock or an update of the app,** what was set is set again. After a restart that is when the phone is unlocked for the first time: Android starts nothing of an app before that. So a phone that restarted in the night and was left locked does not ring at dawn, where the phone's own clock would (found on the emulator, 30 December 2026). Owed: the alarm kept where the phone can read it before its first unlock ([STATUS.md](../../../STATUS.md), "Owed").
- **«اقرأ الآن» on a locked phone** asks for the phone's unlock; the alarm's page stays behind the question until it is answered, and the app then opens in the Mushaf at the place, whether the app was open, in the background or ended.

## What is kept, and where

On the phone alone, in the app's own small values: the recitations with their times and calls, the hizb in hand and its furthest page, and today's finished hizbs. «ما نحفظه عنك» says so under «على هاتفك»: «أوقات تلاوتك ، وأين وقفت فيها». Nothing is counted by the tracking plan: no event names the daily reading's hizb, page or time, and the page itself is not counted as a page seen (it has no row in the plan; a row there is the analytics review's to add).

## How it is tested

[docs/testing/README.md](../../testing/README.md), "The daily reading".
