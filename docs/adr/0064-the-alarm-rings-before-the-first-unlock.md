# 0064 — The alarm of «تلاوة اليوم» rings before the phone's first unlock after a restart, from a process of its own

- **Status:** accepted (engineering's; the owner asked for "alarm like real clock alarm", and a clock's alarm rings on a phone that restarted in the night)
- **Date:** 2026-12-31
- **Deciders:** engineering (Claude); the owner reads it
- **Tags:** android, daily reading, notifications, privacy, storage
- **Amends:** [0062](0062-the-daily-reading-three-times-a-day-with-an-alarm.md) (where the alarm's small file is kept, and which process rings)

## Context and problem statement

The trial of 30 December 2026 found one way the alarm of «تلاوة اليوم» is not a clock's: a phone that restarted in the night (an update of Android, an empty battery charged again) and was left locked does not ring at dawn. Android forgets every alarm at a restart, and until the phone is unlocked once it starts nothing of an app that has not said it can run then ("Direct Boot"). The app's files cannot be read before that unlock either.

A clock's alarm rings then. So must this one.

Two things stand in the way:

1. **The alarm's file** (the alarms to come, their words, the one that rings) was among the app's kept choices, which the phone can read only after the unlock.
2. **The app's start.** Whatever part of the app Android starts, the app's `Application` starts first, and ours starts everything: the app's graph, the settings, the service's client. All of it reads files that cannot be read before the unlock. A part that may run before the unlock, in the same process, would start all of that and fail.

## Decision drivers

- An alarm a person set must ring at its minute (ADR 0062).
- Nothing else of the app may be made to run before the unlock: every other part reads what cannot be read then, and a mistake there is a crash at dawn.
- Privacy: as little as can be kept where the phone reads before the unlock, and nothing that is not on the locked screen anyway.
- A person's alarms are kept across the update that brings this.
- No new library, no new leave.

## Options considered

1. **Leave it.** Say in the page that a restarted phone must be unlocked once.
2. **Make the whole app able to run before the unlock** (`directBootAware` on the application) and guard every part that reads a file.
3. **The alarm in a process of its own.** The receiver and the alarm's page are marked able to run before the unlock and live in a second process, in which the app's start does nothing. The alarm's file moves to the storage the phone reads before the unlock.

## Decision outcome

**Chosen: option 3.**

### What is decided

- **A process of its own, `:alarm`.** `AlarmReceiver` (`:core:platform`) and `AlarmActivity` (`:app:android`) are `android:directBootAware="true"` and `android:process=":alarm"`. The receiver also hears `LOCKED_BOOT_COMPLETED` (it needs no leave beyond `RECEIVE_BOOT_COMPLETED`, which the app has). In that process `AlbaytApplication.onCreate` returns at once (`inAlarmProcess()`): no graph, no settings, no crash handler of ours, no service. The process is alive for the instant of a broadcast and while an alarm's page is on screen.
- **The alarm's process rings; the app's own process sets.** The app's own process writes the alarms to come (`AndroidAlarms(afar = true)`). It has no ringing alarm of its own to show, and an answer given there («ليس الآن», «بعد عشر دقائق», and the quiet that «اقرأ الآن» brings once the app is open) is handed to the alarm's process by a broadcast, after stopping the sound at once.
- **The file moves to device-protected storage** (`createDeviceProtectedStorageContext().filesDir`, `alarms.json`). It is one document, written whole and swapped in (`android.util.AtomicFile`), read fresh at each use, and every change that reads before it writes is made under a file lock that holds across both processes. `SharedPreferences` is not used: Android does not support it across processes.
- **What is kept there, and nothing more:** the alarms to come (their minute and the words the alarm shows: the recitation's name, its time, the hizb and where it begins), the words of the three answers and of the alarm's kind, the alarm that rings, and the size of text the alarm's page is drawn at. All of it but the size is what the alarm shows over a locked screen, by a notification that is public by decision (ADR 0062). The person's place in the reading, their settings, their notes and everything else stay where they were.
- **The size of text** is told to the alarm by the app each time it is known (`Alarms.pageTextScale`), since the alarm's page cannot read the person's settings. Until the app has run once after this version, the page is at the phone's own size.
- **The alarm's page asks the app for nothing.** `AlarmScreen` is given its alarms, the size of text and whether motion is reduced. The page's words and fonts are the app's bundled resources; Compose's resources find the phone through a provider that Android makes only in the app's first process, so the alarm's window tells them by hand (`setResourceReaderAndroidContext`, the library's own provision for this, marked experimental by its makers).
- **What a version before this kept is brought once.** The first time the file is made while the phone is unlocked (the update itself tells the receiver, `MY_PACKAGE_REPLACED`), the old file is read into the new place and taken away. On a locked phone it waits.
- **«اقرأ الآن» before the first unlock** asks for the phone's unlock as it always did, and opens the app after it. Android does not name the app's opening before the unlock when asked the usual way; it is asked for among what runs after the unlock too.
- **A notification («إشعار») is not changed.** It waits for the unlock, as every app's notifications do. Only an alarm is a promise to ring.

### Consequences

- Good: the alarm rings at dawn on a phone that restarted in the night.
- Good: nothing else of the app can be started before the unlock by this: the second process starts nothing.
- Bad: a second process, which costs memory while it lives. Mitigated: it lives for a broadcast's instant and while an alarm rings.
- Bad: a fault in the alarm's process is not in the crash reports, since the reports' start is the app's own process's. Accepted: the process holds one small page; and nothing of a person's can be in a report that is never made.
- Bad: the alarm's words (which hizb, which page) are kept where the phone's lock does not guard them as strongly as the rest. Accepted: they are shown on the locked screen by the alarm itself, and Android's own rule for this storage ("only for information that must be accessible during Direct Boot mode") is kept to the letter.
- Neutral: one experimental call of the resources library. If its makers change it, the build fails, and the page's test with it.

### Confirmation

- `AlarmBeforeFirstUnlockTest` (`:core:platform`, Robolectric): where the file is, set again and ringing on a locked phone, the manifest's two marks on the receiver, the old file brought once and waiting on a locked phone, a file that cannot be read, the two processes each with its part, the size of text.
- `AndroidAlarmsTest` stays as it was, over the new file.
- On the emulator, before a version carries it ([docs/testing/README.md](../testing/README.md), "The daily reading"): a PIN set, an alarm set, the phone restarted and left locked; the alarm rings over the lock at its minute, each answer does what it says, and «اقرأ الآن» opens the Mushaf after the unlock. And an update from the published version with an alarm set: it still rings.

## Pros and cons of the options

### Option 1, leave it

- Good: nothing to build.
- Bad: not a clock's alarm; the person learns it at the dawn it did not ring.

### Option 2, the whole app before the unlock

- Good: one process.
- Bad: every part of the app that reads a file at its start would have to know of the locked phone, now and in every change to come. One miss is a crash at the minute the alarm should ring.

### Option 3, a process of its own

- Good: what may run before the unlock is small enough to read in one sitting, and cannot grow by accident.
- Bad: two processes over one file, which needs care (above).

## Links

- Android: [Support Direct Boot mode](https://developer.android.com/training/articles/direct-boot) (read on 31 December 2026: the mark is per part of the app; `LOCKED_BOOT_COMPLETED`; device-protected storage and what may be kept there; an alarm clock is its own example).
- [ADR 0062](0062-the-daily-reading-three-times-a-day-with-an-alarm.md) · [the page](../specs/screens/daily-reading.md)
