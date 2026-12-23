# `:core:update`

The handed-out app's own update, the whole cycle (ADR 0010, ADR 0041). Only the `direct` build contains this module; a check on every `play` build fails if it does (`check…StoreRules`).

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).

## How it is put together

- **`SelfUpdates`** (shared code) is the cycle. It carries out `AppUpdates`, the contract in `:core:platform` that the app's screens read. It works over its ports, so every rule is tested without a phone:
  - `ReleaseFeed`: asks a published place for the small file, `latest.json`;
  - `EarlyPlace`: the earlier place and whether the person chose it (ADR 0043). It is asked too, only while they have;
  - `UpdateMemory`: what the app remembers of the last version it learned of;
  - `AppFile`: the app file on the phone: fetching it, checking it, deleting it;
  - `Installer`: Android's own installer.
- **`ReleaseFile`** reads and writes the small file. A file that is not whole and well formed is no file.
- **The Android side** carries out the ports: `HttpReleaseFeed`, `FileUpdateMemory`, `PhoneAppFile` (a download that resumes; size, SHA-256 and signer checked), `PackageSigner`, `AndroidInstaller`; and `UpdateCheckWorker` with `UpdateNotifications` for the check in the background.
- **The screens** (the line on the main page, the sheet before Android's question, the page of a required update) are in `:app:shared`, since the store build and the iPhone app share them and show nothing.

## What must stay true

- Nothing is offered to the installer that did not pass `AppFile.check`: the published size, the published SHA-256, and the same signer as the running app.
- The app file is fetched over HTTPS only.
- What is on offer only moves forward. An answer that names an older version than the one on offer changes nothing, so a place that answers late takes nothing back. One thing does: the person turns «النسخ المبكرة» off, and the version on offer was heard of only in the earlier place. That is remembered with the version, so it holds after a restart and with no connection.
- A person who chose early versions is never behind everyone: both places are asked, the newer answer is taken, and a version made required in either place is required.
- A version already on a phone cannot learn new rules. A change to the small file's shape must keep every handed-out version working: add fields, never change or remove one.

## Trying it against another place

The place the app asks is a build setting: `-Palbayt.updateFeed=https://…/latest.json`. The earlier place is another: `-Palbayt.updateFeedEarly=https://…/latest.json`.
