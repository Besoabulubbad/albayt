# 0045 — Reminders are kept on the phone and set by its alarm clock

- **Status:** accepted, amended by [0054](0054-accounts-roles-and-live-reminders-on-firebase.md)
- **Date:** 2026-12-24
- **Deciders:** engineering
- **Tags:** reminders, android, background work, privacy

## Context and problem statement

Design v10's H4c gives the moon three reminders (the first night of a month, the night of the full moon, an eclipse seen from the city), and H10 gives every notable moment a bell. Each is a quiet notification at a moment that only the phone can work out: a sunset at the person's city, weeks or months ahead. The app is usually closed at that moment.

The live will later need the same thing («ذكّرني» before a live), so the answer should serve more than the moon.

Nothing about a person's city, or what they asked to be reminded of, may leave the phone (CLAUDE.md, Privacy).

## Decision drivers

- The reminder must be said while the app is closed, on Android 8 to 17.
- It must survive the phone being restarted, its clock being changed, and the app being updated.
- No server, no account, nothing sent.
- No leave that Android guards more closely than the reminder deserves: a few minutes late is fine for "tonight".
- A reminder that is long past must not be said: "tonight" would be untrue the next morning.

## Options considered

1. **The phone's alarm clock, inexact, allowed while idle** (`AlarmManager.setAndAllowWhileIdle`), with the list of what is to come kept in a file of the app's own.
2. **Exact alarms** (`setExactAndAllowWhileIdle`), which need `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`.
3. **WorkManager** with a delay.
4. **A push from a server** at the moment.

## Decision outcome

**Option 1.**

- `core:platform` has a seam, `Reminders`: `replace(channel, reminders)` sets everything to come for one kind of reminder in the place of what was set before. A reminder is an id, a moment, a title and a line. The caller works out the moments and the words; the seam knows nothing of the moon.
- On Android, what is to come is kept in a small file of the app's own (`SharedPreferences`). One alarm is set for the nearest moment. When it rings, a receiver shows what is due, removes it, and sets the alarm for what comes next.
- The same receiver hears `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET` and `TIMEZONE_CHANGED`, which are the times Android forgets or misplaces an alarm, and sets it again from the file. This adds one permission, `RECEIVE_BOOT_COMPLETED`, which asks the person nothing.
- A reminder more than two hours past its moment is dropped unsaid.
- Each kind has its own notification channel, by its drawn name («القمر»), at low importance: no sound, and the person can turn that kind off in the phone's settings.
- `feature:moon` works out the coming year's reminders whenever a choice or the city changes, and each time the app opens, so the year moves on with the person. A person who does not open the app for a year stops being reminded; that is accepted.
- A press on a reminder opens the app on the page of its kind.

**Why not the others.** Exact alarms need a leave that Android shows the person as "alarms and reminders" and that stores review; a sunset reminder does not need the minute. WorkManager may hold delayed work for hours while the phone sleeps. A push needs a server that knows the person's city and choices, which the privacy rule forbids, and costs a connection for something the phone can do alone.

## Consequences

- **Good:** nothing leaves the phone; no account; works offline; one small seam serves the moon now and the live's «ذكّرني» later.
- **Good:** the whole of it is tested on the host with Android's own alarm and notification managers (`AndroidRemindersTest`).
- **Bad:** Android may ring up to some minutes late while the phone sleeps. The reminders say "tonight" and "today", never "now".
- **Bad:** a phone that is off at the moment says nothing, by the two-hour rule.
- **Bad:** some makers' battery savers stop alarms of apps the person has not opened for long. Nothing the app may do without asking for more leave changes that.
- **Not built:** the iPhone app. It has no leave to notify yet (`rememberNotificationPermission` asks nothing there), so its `Reminders` says it cannot remind, and no bell or switch is drawn. It needs `UNUserNotificationCenter` and that leave; it is listed in STATUS.md under "Owed".

## Links

- Design v10: H4c, H6, H10; `DESIGN-ANSWERS-v10.md`, "What the reminders send" and section 21 (permissions).
- ADR 0044 (the update's notification), ADR 0036 (the app's rules of privacy).
- `core/platform/src/androidMain/kotlin/app/albayt/core/platform/AndroidReminders.kt`
