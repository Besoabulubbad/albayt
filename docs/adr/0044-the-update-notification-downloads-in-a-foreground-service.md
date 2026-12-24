# 0044 — «حدّث» on the update's notification downloads in a foreground service

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** engineering
- **Tags:** update, android, background work

## Context and problem statement

Design v10's U6 gives the update one notification that changes in place: found, downloading with its progress, ready, stopped. Its «حدّث» "starts the download without opening the app". So a download of about eight megabytes has to start from a press on a notification, while the app is not on screen and perhaps while its process does not exist, and has to keep going until it ends.

Android limits what may start from the background, and the limits differ by version. The app runs on Android 8 to 17 (`minSdk` 26, `targetSdk` 37).

This concerns only the app that is handed out as a file. The store build has no update code at all (ADR 0010).

## Decision drivers

- The press must work on every Android the app runs on, also from a process that has just started.
- The download must not be cut because the app is not on screen.
- The person sees how far it is, and how it ended, in the one notification.
- Nothing is offered to the installer that did not pass the file's checks (ADR 0041). The mechanism only starts and keeps the download; it checks nothing itself.

## Options considered

1. **A foreground service of the kind `dataSync`,** started by the press itself (`PendingIntent.getForegroundService`).
2. **A user-initiated data transfer job,** as the recitation's downloads use from Android 14 (ADR 0034).
3. **WorkManager,** expedited or with a foreground worker.
4. **The press opens the app,** and the download runs there.

## Decision outcome

**Chosen: option 1.**

- A press on a notification is one of the moments Android lets a foreground service start while the app is in the background, from Android 12 on; before that there is no limit. One path serves Android 8 to 17.
- **Option 2 was not taken** because such a job may only be scheduled while the app is visible, or when it could open a screen from the background, and a press on a notification's button gives neither since Android 12. The recitation's downloads start from the app's own screen, which is why the job serves them.
- **Option 3 was not taken** because a foreground worker is under the same limits as a foreground service, and nothing says the leave a press gives reaches work that starts later; expedited work has a short time allowance, and an update on a slow connection can pass it.
- **Option 4 was not taken** because U6 says the app is not opened.

How it is built (`:core:update`, so the `direct` build only):

- `UpdateDownloadService` goes to the foreground at once with the notification itself, asks for the newest version if its process knows nothing, calls the cycle's own `download()`, shows the percent at most once a second, and at the end leaves the end state in the same notification and stops.
- Two permissions join the `direct` build: `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_DATA_SYNC` (asked for from Android 14). The `play` build has neither, and the store-build check still passes.
- «ثبّت» on the notification opens the app, and the app's own screens install, with the sheet before Android's question the first time (U3). For that the contract `AppUpdates` gains `installAsked` and `installTaken()`; a build that does not update itself answers them with nothing.

### Consequences

- **Good:** the press works with the app closed and from a killed process, on one code path for every Android version.
- **Good:** the progress is Android's own running notification, which a person cannot lose by accident while the file comes.
- **Bad:** Android gives `dataSync` work six hours a day from Android 15 and stops it when they are used up. An update needs minutes, so this is far away; when it happens the service leaves at once and what is here of the file is kept.
- **Bad:** if Android ends the process while the file comes, the notification goes with it and nothing tells the person until they open the app. The part that was fetched is kept, and «حدّث» goes on from it.
- **Bad:** Google has said the `dataSync` kind may be withdrawn one day. If it is, option 2 or 3 must be made to work from a notification, or U6's «حدّث» opens the app.
- **Neutral:** a second pattern for background transfers stands beside the recitation's (ADR 0034). The two differ in where they start from, and each uses what Android prescribes for its start.

### Confirmation

- Host tests of every state of the notification, each button, the rule about the app being in front, notifications not allowed, a failed download tried again, and a press in a process that has just started (`core:update`, 104 tests).
- **On the emulator** (Pixel 10, Android 17, 24 December 2026), with a signed build one version older: the background check posted «تحديث متوفر للبيت»; «حدّث» with the app closed ran the service in the foreground, showed «يُنزَّل تحديث البيت» with its percent, and ended as «تحديث البيت جاهز»; «ثبّت» opened the app, showed the sheet by itself and installed; with no connection it said «تعذّر تحديث البيت» and «لا اتصال الآن.»; «أعد المحاولة» from a killed process fetched the file. Android's log held no refused start.
- **That trial found a fault the host tests could not:** Android destroys the service the moment it asks to stop, while its work is still winding up, and the service's own clean-up then removed the notification that said the file was ready. Fixed, with a test that runs in a phone's order.
- **Not confirmed:** any Android before 17; a download long enough to watch its progress or to open the app in the middle of (the emulator fetched the file in two seconds).

## Links

- ADR [0041](0041-round-2-and-the-apps-own-update.md) (the cycle), [0010](0010-self-updating-apk.md) (only the handed-out app updates itself), [0034](0034-recitation-downloads.md) (the recitation's transfers)
- `core/update/README.md`, "Why a foreground service"; [screens.md](../specs/screens.md), the update's notification
