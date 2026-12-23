# 0034 — Recitation downloads: a queue of surahs, run as a user-initiated transfer

- **Status:** accepted
- **Date:** 2026-12-22
- **Deciders:** Mohammad Abu Lubad (owner: "do the download manager for the listening and verses"), Claude
- **Tags:** audio, android, ios, offline, dependencies
- **Builds on:** [0007](0007-recitation-audio-quran-foundation.md) (what may be downloaded, and how it is kept fresh), [0013](0013-mushaf-fonts-download.md) (the choice of networks), [0024](0024-recitation-playback-media3.md)

## Context and problem statement

The owner asked for one place to download the recitation and the Mushaf's pages. The page fonts already download by themselves (51 MB). The recitation is larger: 114 files of 0.7 to 120 MB, 1.4 GB in all. A download must survive a lost connection and leaving the app, and a surah on the device must play and follow its ayahs offline.

Quran Foundation's terms allow downloads a person asks for, kept in the app's private storage. The records (where a file is, and the ayahs' timings) must be refreshed at least every 7 days when online.

## Options considered

How the transfer runs on Android:

1. **WorkManager, with a foreground service** on every version. Android's guidance now warns that such work can use up the app's job quota from Android 16, and Android 15 limits this kind of service to 6 hours a day.
2. **A user-initiated data transfer job** from Android 14, and WorkManager before it. This is what Android's documentation advises for downloads a person starts.
3. **Media3's download service.** It fetches by its own index and cache. We need plain files with our own records, and it covers Android only.

## Decision outcome

**Chosen: option 2.** The queue itself is common code.

- **`RecitationDownloader`** (`core:audio`, common) works through a queue, one surah at a time. It asks the recitation function for the surah's record, then fetches the file, and carries on from the bytes already here (`Range`). A file counts only when it has the length the server gave.
- **`RecitationStore`** keeps, per surah, the file and the function's answer, so the timings are there offline. The queue is kept too, and goes on when the app is next opened.
- **`DeviceFirstRecitationSource`** gives the player the device's file when there is one, else the stream.
- **Android 14 and later:** `RecitationTransferService`, a `JobService` with `setUserInitiated(true)`. WorkManager's job numbers start at 1,000, so the two never meet.
- **Android 8 to 13:** `RecitationDownloadWorker`, in the foreground.
- **iOS:** the queue runs while the app is open, like the page fonts. A background `URLSession` comes before iOS is distributed.
- **After a restart of the phone or an update of the app,** which end a transfer: a small WorkManager job looks in every 15 minutes while something is still asked for, and goes on with it. It ends itself with the queue. (Closing the app, or Android ending it, does not end a transfer: the system starts it again.)
- **The notification** (owner, 2026-12-22): the surah, how far it is and how many wait, with «أوقف التنزيل»; then how it ended: done, some surahs missing, or what it waits for. Nothing when the reader stopped it. It is silent, and a tap opens «التنزيلات». Permission is asked for with the first download, never before; without it the download runs all the same, and «التنزيلات» offers to turn it on.
- **Networks:** one choice, «Wi-Fi فقط» or «أي شبكة», covers the page fonts and the recitation.
  - **What «Wi-Fi فقط» means** (added 23 December 2026, after the owner's phone downloaded nothing behind a VPN): the connection does not spend mobile data. Android calls a VPN "metered" unless the VPN's own app says otherwise, whatever carries it, so a phone on Wi-Fi behind a VPN looked as if it were on mobile data. A VPN now counts as what it runs over: Wi-Fi behind a VPN is Wi-Fi, a VPN over mobile data is mobile data.
  - The system is asked to wait for Wi-Fi or a cable, a VPN over them included, and stops the download when that network goes. Before it fetches, the download itself refuses a Wi-Fi that spends mobile data all the same (a phone's hotspot). On Android 8 the system cannot be asked that, and waits for what it calls unmetered.
  - «أي شبكة» is any network, a VPN included. A plain request left VPNs out altogether.
- **Freshness:** at the app's start, if a week has passed, each record is compared with the source. New timings replace the old, a file that moved is fetched again, and one that was withdrawn is deleted.
- **New direct dependency:** `kotlinx-io-core`, for files in common code. Ktor already brings it.

### Consequences

- **Good:** one engine and one set of tests for both platforms and every Android version.
- **Good:** 50 MB is always left free on the device.
- **Bad:** a single ayah cannot be downloaded alone: a surah is one file.
- **Neutral:** the sizes shown before downloading are a table measured on 2026-12-22. A download itself trusts only the server.
- **Neutral:** the download's notification shows only if the reader allows the app's notifications. The download runs either way.
- **Neutral:** after a restart of the phone, a download may take up to 15 minutes to go on by itself; opening the app goes on at once.

### Confirmation

- **`RecitationDownloaderTest`:** order, resuming, a file cut short, a refusal, cancelling, deleting, a full device, the kept queue, and the weekly check.
- **`DownloadNotificationsTest`:** what the notification says on the way, and at each ending.
- **On the emulator** (Android 17, 2026-12-22): closing the app from the recent apps, ending its process, and restarting the phone in the middle of «نزّل كل القرآن»; stopping from the notification with the app closed.
- **On the emulators** (Android 17 and 13): downloading after leaving the app. On Android 17 also: losing and regaining the network, and playing offline.
