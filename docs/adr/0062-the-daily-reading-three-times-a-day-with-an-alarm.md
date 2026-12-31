# 0062 — «تلاوة اليوم» is built: three times a day, by hizbs, with an alarm like the clock's

- **Status:** accepted, 30 December 2026, by the owner's own words (below). How it is built is engineering's, and each choice the owner did not make is written under "Decided, not asked" in [design-requests.md](../design-requests.md).
- **Date:** 2026-12-30
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** product, dhikr, reader, android, privacy, notifications
- **Amended by:** [0064](0064-the-alarm-rings-before-the-first-unlock.md) (the alarm rings before the phone's first unlock after a restart: where its file is kept, and which process rings)
- **Amends:** [0036](0036-design-v10-final.md) (design v10 said of T1 to T4 "do not build this yet" and "do not store reading progress, do not schedule its reminders"; the owner's word ends that for the daily reading). The older "two hizbs a day" of 6 December 2026 (design-requests, history) is kept as a recommendation.

## Context and problem statement

Design v10 kept the daily reading for later: its card on ذِكر said «قريبًا», and the brief forbade storing a place or setting a reminder for it. On 30 December 2026 the owner said to build it, and said what it is:

> "For تلاوة اليوم. We will have 3 تلاوة: الفجر، الصباح، المساء. And when the user open it it can setup it's times, surly we will fill recommened time. الفجر before the light. الصباح when light come or a bit after. النساء sunset time. التلاوة تكون على احزاب. And we need to try to convince the user to read at least two sizes daily and can setup more times if they need. For all of them we want notification and/or alarm like real clock alarm. We need to find a way to know where the users left so he can complete the reading if they want. We want a dedicated more for this one, and an easy way to adjust the settings when they want."

Read as (engineering, told to the owner): «النساء» is «المساء»; "two sizes" is two hizbs; "a dedicated more" is a dedicated mode.

Three things in it are new to the app and need a decision: a place in the reading that is kept, an alarm that rings like the phone's clock, and the leaves Android asks for such an alarm.

## Decision drivers

- The owner's words, as said.
- The copy rules: no guilt, no streaks, nothing that counts what a person missed.
- Privacy: nothing about what is read leaves the phone (CLAUDE.md, "Privacy").
- An alarm a person set must ring at its minute, on a phone that sleeps, or it is not an alarm.
- No new library, no new SDK, no server.

## Options considered

1. **A notification only, by the reminders the moon already has.** No new leave. It may come some minutes late on a sleeping phone, makes one quiet sound, and is not "like real clock alarm".
2. **Hand the alarm to the phone's own clock app** (`AlarmClock.ACTION_SET_ALARM`). No leave of ours. The alarm then belongs to another app: it cannot follow the sun day by day, cannot say which hizb, and opens the clock and not the Mushaf.
3. **The app's own alarm, with Android's alarm clock** (`AlarmManager.setAlarmClock`), a ringing notification on the alarm's own sound, and a page of the app over the locked screen. It needs the leave for exact alarms and the leave to show a page over the lock screen.

## Decision outcome

**Chosen: option 3 for a recitation the person asks an alarm for, and option 1 for one they ask a notification for.** Each recitation is nothing, a notification, or an alarm, by the person's own choice; a notification is what a new recitation has until they choose.

### What is decided

- **Three recitations a day,** «الفجر», «الصباح», «المساء»; the person may add times of their own (six in all at most) and turn any off.
- **The recommended times follow the sun** over the person's city (the city of the moon page; nothing new is asked): الفجر at the first light of dawn (the sun 18° under the horizon; where a night has no such moment, an hour and a half before sunrise), الصباح twenty minutes after sunrise, المساء at sunset. They are worked out for each day. A time set by hand stays as set until the person returns it to the sun's. With no city, 05:00, 06:30 and 18:00 stand, and the page offers the city.
- **One hizb at each recitation,** from the place kept, in the Mushaf's order; after the sixtieth, the first again. **Two hizbs a day is recommended** in one sentence; nothing follows from not doing it.
- **The place is kept on the phone alone,** with the person's other small values (`PreferencesRepository`): the hizb in hand, the furthest page of it that was reached, the times and how each calls, and the hizbs finished **today** (to tick today's recitations; yesterday's are dropped with the first write of a new day, so no history exists to count). Nothing of it is sent, counted or logged; the tracking plan gains no event.
- **A mode of its own in the reader:** the Mushaf opened from the daily reading counts the pages turned and shows the reading's bar. The Mushaf opened any other way counts nothing.
- **The alarm** is set with `AlarmManager.setAlarmClock`, so the phone shows it as its next alarm and rings it at its minute in deep sleep. When it rings: a notification of the alarm kind on a channel whose sound is the phone's own alarm sound, played as an alarm and again and again; the page of the alarm over a locked screen; three answers («اقرأ الآن», «بعد عشر دقائق», «ليس الآن»). Unanswered, it is quiet after five minutes and leaves one silent line. No sound of ours is added and no recitation is played by it.
- **A month ahead.** Alarms and notifications are set for the thirty days to come, and set again each time the app is opened, a recitation is read or a time is changed. A person who has not opened the app for a month is called no more.
- **The leaves, Android only.** `SCHEDULE_EXACT_ALARM` (the person gives it in the phone's settings; without it the alarm is set the inexact way and the page says so with the way to the setting) and `USE_FULL_SCREEN_INTENT` (without it the alarm is a ringing notification with no page over the lock). `POST_NOTIFICATIONS` as before. Both builds (`direct` and `play`) carry them; **before the app goes to Google Play the two are declared in the console, and if Google refuses either, the `play` build falls back to option 1** and says so in the store's notes.
- **The iPhone** has notifications only for now; an alarm of its own (AlarmKit) is decided when the iPhone's turn comes.
- **Settled while it was built (30 December 2026):** an alarm more than fifteen minutes late does not ring (a notification is dropped after two hours, as the moon's are); «اقرأ الآن» opens the Mushaf at the place over the reading's page, so Back is that page; the page is not counted as a page seen, since the tracking plan has no row for it and a row there is the analytics review's to add; the page says the page the person is on («الصفحة ٤ من ١٠») and never how many are left. **Found on the emulator the same day, with a real alarm on a locked and sleeping phone, and mended:** the alarm's page closed itself under the phone's unlock question, so «اقرأ الآن» opened nothing; a press that reached the app while its process was ended was lost, and the main page opened; the notification («إشعار») came silent, and is now heard with the phone's own notification sound, since a time that passes unseen is of no use; the end of an unanswered alarm was set loosely and could come minutes late, and is now set at its minute. **Found and not mended yet:** after a restart the alarms are set again only when the phone is first unlocked.

- **As drawn, since 31 December 2026** (round 5, [ADR 0063](0063-design-v10-rounds-4-and-5.md); the board's T0 to T7). The decision above stands; these are what the drawing changed or settled:
  - With no city the three are 05:00, **07:00** and 18:00, as T0 writes them.
  - The reader in the reading's mode has the reading's own two bars, and **closes when a hizb is finished**: the reading's page says «أتممت الحزب» once. That it was just finished is held in memory only, never kept.
  - **The quiet call is one line at a time** on its kind, with «اقرأ الآن» under it; it leaves when the person reads on, when it is pressed and at the next recitation's time. Its press opens the Mushaf at the place, as the alarm's «اقرأ الآن» does.
  - **A fifth small value is kept,** `daily.snooze`: whether the alarm's page offers «بعد عشر دقائق» (on until the person turns it off). A call carries it, so the page of an alarm that rings knows.
  - **The alarm's sound is chosen in the phone's own settings,** on the kind «منبّه التلاوة», which the app opens. The kind is made when an alarm is first set, so it is there to open before the first ring.
  - **The alarm's page is always dark,** and Back on it is «ليس الآن».
  - **A recitation's time is set on the phone's own clock** (`android.app.TimePickerDialog`, behind the seam `ClockPicker` in `:core:platform`). It is the platform's dialog, not Material's and not the app's: the designer asked for "the phone's own clock picker" (T4b). No library is added. The iPhone has none yet and steps the time.

### Consequences

- Good: an alarm that is one, with the hizb in its words, and a press that lands in the Mushaf at the place.
- Good: no history of reading exists, so nothing can be turned into a streak later without a new decision.
- Bad: two more leaves in the manifest, one of which a person must give by hand on Android 14 and later. Mitigated: the app works without either, and says what is missing in one line.
- Bad: an alarm is the loudest thing the app does. Mitigated: it is never the default, it is quiet by itself after five minutes, and it never repeats a recitation that was read.
- Neutral: the design's T1 to T4 are redrawn by the designer (round 5); until then the page is built from the board's pieces.

### Confirmation

- The rules (`core:domain`, `DailyReading`) are proven by unit tests: the sun's three times against known days, the place across every hizb's end and the Mushaf's end, today's ticks, the month of calls.
- `AndroidAlarms` is tested on Robolectric: what is set, what rings, the three answers, a restart of the phone.
- A real alarm is fired on the emulator over a locked screen, on a sleeping phone and after a restart, before a version carries it ([docs/testing/README.md](../testing/README.md), "The daily reading").

## Pros and cons of the options

### Option 1, a notification only

- Good: nothing new to allow.
- Bad: not what was asked; late on a sleeping phone.

### Option 2, the phone's clock app

- Good: the most trusted alarm on the phone, with no leave.
- Bad: one fixed time, set by the person again in another app; it knows nothing of the hizb or the sun.

### Option 3, the app's own alarm

- Good: exact, follows the sun, names the hizb, opens the place.
- Bad: two leaves, and Google Play's review of them.

## Links

- Android: [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms), [`AlarmManager.setAlarmClock`](https://developer.android.com/reference/android/app/AlarmManager#setAlarmClock(android.app.AlarmManager.AlarmClockInfo,%20android.app.PendingIntent)), [full-screen intents](https://developer.android.com/develop/ui/views/notifications/build-notification#urgent-message)
- [The page](../specs/screens/daily-reading.md) · [ADR 0036](0036-design-v10-final.md) · round 5 for the designer in [design-requests.md](../design-requests.md)
