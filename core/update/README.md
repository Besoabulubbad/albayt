# `:core:update`

The handed-out app's own update, the whole cycle (ADR 0010, ADR 0041), with the notification that downloads without the app on screen (ADR 0044). Only the `direct` build contains this module; a check on every `play` build fails if it does (`check…StoreRules`).

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).

## How it is put together

- **`SelfUpdates`** (shared code) is the cycle. It carries out `AppUpdates`, the contract in `:core:platform` that the app's screens read. It works over its ports, so every rule is tested without a phone:
  - `ReleaseFeed`: asks a published place for the small file, `latest.json`;
  - `EarlyPlace`: the earlier place and whether the person chose it (ADR 0043). It is asked too, only while they have;
  - `UpdateMemory`: what the app remembers of the last version it learned of;
  - `AppFile`: the app file on the phone: fetching it, checking it, deleting it;
  - `Installer`: Android's own installer.
- **`ReleaseFile`** reads and writes the small file. A file that is not whole and well formed is no file.
- **The Android side** carries out the ports: `HttpReleaseFeed`, `FileUpdateMemory`, `PhoneAppFile` (a download that resumes; size, SHA-256 and signer checked), `PackageSigner`, `AndroidInstaller`.
- **Outside the app's screens** (design v10 U6), all set going by `UpdateSchedule.start()` when the app starts:
  - `UpdateCheckWorker`: the check in the background, about twice a day. It tells of a version it found, once.
  - `UpdateNotifications`: the one notification, in each of its states, and the rule of when it may show.
  - `UpdateDownloadService`: «حدّث» and «أعد المحاولة» on the notification. A foreground service that starts the cycle's own download, keeps the process alive while the file comes, and shows the progress and how it ended.
  - `AppScreens`: whether the app is on screen, and whether it was «ثبّت» on the notification that opened it. That is passed to the app's screens through `AppUpdates.installAsked`, so they install as their own «ثبّت» does.
- **The screens** (the line on the main page, the sheet before Android's question, the page of a required update) are in `:app:shared`, since the store build and the iPhone app share them and show nothing.

## What must stay true

- Nothing is offered to the installer that did not pass `AppFile.check`: the published size, the published SHA-256, and the same signer as the running app.
- The app file is fetched over HTTPS only.
- After Android replaces the app, the new version says that the update is done (`UpdatedReceiver`, in the update's notification), since on some phones the app stays closed. Only a build that updates itself says so. That notice stays until the person taps it, swipes it away or opens the app: a check that finds nothing newer takes away what the notification said of a version on offer, and never this. Android itself takes away every notification of an app it replaces, sometimes after the new version has spoken, so `UpdatedReceiver` looks once more three seconds on and puts the notice back.
- What is on offer only moves forward. An answer that names an older version than the one on offer changes nothing, so a place that answers late takes nothing back. One thing does: the person turns «النسخ المبكرة» off, and the version on offer was heard of only in the earlier place. That is remembered with the version, so it holds after a restart and with no connection.
- A person who chose early versions is never behind everyone: both places are asked, the newer answer is taken, and a version made required in either place is required.
- A version already on a phone cannot learn new rules. A change to the small file's shape must keep every handed-out version working: add fields, never change or remove one.
- The notification is for a person who is not in the app. It is one notification (one id) that changes in place; it is never posted while the app is on screen, goes when the app comes to the front, and is not posted for a person who does not allow it.
- The notification's buttons do nothing the app's own buttons do not. «حدّث» calls the same `download()`, so the file passes the same checks. «ثبّت» only opens the app: the install, and the sheet before Android's question, stay with the app's screens.

## Why a foreground service

A download that a person starts from a notification has to begin while the app is not on screen, and go on there.

- **A press on a notification is one of the moments Android lets a foreground service start from the background,** on every version from Android 12, which first limited it; before that there was no limit. So one way serves Android 8 to 17.
- **A user-initiated transfer job,** which the recitation uses (ADR 0034), may only be asked for while the app is on screen, or while it could open a screen by itself. Android's pages say outright that those conditions are not the ones for a foreground service. As we read them, a press on a notification's button is not among them: since Android 12 an app may not open a screen from the service or receiver that such a press starts. This was read, not tried on a phone.
- **Work under WorkManager** is meant for transfers that may be put off or cut. Kept in the foreground it is held to the same limits as a service, and Android's pages do not say that a press's leave reaches work that starts after it.
- The service is of the kind `dataSync`. Android gives that kind six hours a day while the app is not on screen, and tells the service when they are used up (`onTimeout`); the service then goes at once. An app file is a few megabytes.
- If Android ends the process while the file comes, the service is not started again (`START_NOT_STICKY`): a service brought back that way may not go to the foreground. What was fetched is kept, and the next «حدّث» goes on from it.

Android's pages: [starting a foreground service from the background](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), [user-initiated transfers](https://developer.android.com/develop/background-work/background-tasks/uidt), [the choices for moving data](https://developer.android.com/develop/background-work/background-tasks/data-transfer-options), [the time a service may run](https://developer.android.com/develop/background-work/services/fgs/timeout), [what a press on a notification may start](https://developer.android.com/about/versions/12/behavior-changes-12#notification-trampolines).

## Trying it against another place

The place the app asks is a build setting: `-Palbayt.updateFeed=https://…/latest.json`. The earlier place is another: `-Palbayt.updateFeedEarly=https://…/latest.json`.
