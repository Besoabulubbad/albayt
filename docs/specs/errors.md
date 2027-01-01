# Every way the app fails today, and what it must say and collect

**What this page is.** A reading of the tree as it stood on 25 December 2026 (commit `eecd5e2d`, the tree just after version 0.12.1): every place where something can go wrong, what the person is shown there and what is recorded; then the words the app should say, how problems that are not crashes can be collected inside the privacy rules, and an order of work. It was written by an agent that changed, built and ran nothing. Engineering has not yet checked it line by line.

**Why.** The owner used the app and was shown that a recitation whose connection is cut in the middle of a surah ends with «الاستماع غير متاح بعد», the old line for a recitation that cannot be fetched. Asked whether he wants a clearer line, he wrote on 25 December 2026: "Yes please handle all errors. Not only for playing but also for everything we work. And also I want to collect error problems and crashes." So two things are wanted everywhere: every failure tells the person truly what happened and what they can do, in its own clear line; and problems that are not crashes are collected too, beside the crashes Crashlytics collects since version 0.7.0, inside the app's privacy rules.

**Where the work stands.** Version 1 of part 4, "The causes, the words and the net", is built (25 December 2026), and so is version 2, "The typed report", to the decisions of the tracking plan's owner, which replace part 3 wherever they differ. Of version 3, "Listening", what a person is told is built (31 December 2026): the player carries the cause, and the dock and the reader's player bar say it; a connection that is lost is waited for, and a damaged file is said in its row of «التنزيلات»; its report is not. Between the two, the shell was made to say what the net takes and no page answers. What each mended and what it only prepared is written under it; the rows mended are struck in part 1.

**How to use it.** Part 1 is a finding. Parts 2, 3 and 4 are proposals, not decisions: the plan, the ADRs, [the tracking plan](../analytics/tracking-plan.md), the design and [screens.md](screens.md) win wherever they differ. Every Arabic line marked *proposed* is the owner's to confirm, and is logged in [design-requests.md](../design-requests.md) in the version that builds it. Part 3 becomes a version of the tracking plan and an amendment to ADR 0048 only after the tracking plan's owner has read it. A row of part 1 is struck when it is mended; when the last one is, part 1 is deleted and parts 2 and 3 stay as the rule.

**What this rests on**
- **Read:** `CLAUDE.md`; `docs/guides/quality-bar.md` and `copy-and-accessibility.md`; `design/v10/COPY.md` (U1 to U8, E1 to E4, Q10, Q10b, L6, L6a, L6b, S2c, X1, A9, R1) and `DESIGN-ANSWERS-v10.md` (§13, §20, §21, §24; round 2, point 4; round 3, points 1 and 2; "Also decided on 23 December"); `docs/specs/screens.md`, `stage-3-map.md` (points 34 and 35), `docs/design-requests.md` where it speaks of failures; the tracking plan v3.7; ADR 0039, 0048 and 0052; `STATUS.md`; the commit of pull request #286; and every file of the main source sets of `app/android`, `app/shared`, `core/common`, `core/ui`, `core/audio`, `core/quran`, `core/data`, `core/database`, `core/update`, `core/platform`, `core/firebase`, `core/analytics`, the use cases of `core/domain`, and the view models, routes and string resources of every `feature/*`. `firebase/functions/src/index.ts` and `recitation.ts` were read for the answers the app can be given.
- **Read in part:** `core/astronomy` (where it catches, and the city list), `core/designsystem` (the components named in part 4), the screens of `feature/moon`.
- **Inferred, not run:** every "the app closes" below. It means an exception that no `catch` takes, thrown in a coroutine whose scope has no handler; no such case was produced. What WorkManager does with a worker that throws, what Android does with a damaged database, and what Media3 tries by itself before it gives up are taken from those platforms' known behaviour and were not read in the documents of the pinned versions.
- **Not checked:** the timeouts Ktor 3.6.3's OkHttp and Darwin engines apply when the app sets none; whether Crashlytics reports an app that stops answering; anything on a real phone or on an iPhone.

**How files are named.** By module and file, as the other maps do: `core/audio/RecitationPlayer.kt` is under that module's `src/commonMain/kotlin/app/albayt/…`. A platform's file says so (`androidMain`, `iosMain`).

---

## Part 1. Every way the app can fail today

### What holds everywhere

Six things were found that are not one row but the ground under most of them.

1. **A failure's kind is known and then thrown away.** `AppError` (`core/common/AppResult.kt`) has six kinds: `Offline`, `Remote(code)`, `NotFound`, `PermissionDenied`, `Validation`, `Unexpected(cause)`. Where each is made today: `Offline` and `Remote` only in `FunctionRecitationSource.record`; `NotFound` in `SqlQuranReader`, `SqlQuranStudy` and `GetAyahStudy`; `PermissionDenied` only in the two location providers; `Validation` only in `PageFontStore`; `Unexpected` everywhere else, through `runCatchingApp`. Then `ScreenState.fromError` (`core/ui/ScreenState.kt`) keeps one distinction, offline or not, and every screen draws both with the same words (`MushafScreen.kt` `Pages`, `QuranIndexScreen.kt`, `DownloadsScreen.kt`, `ShelfList.kt`, `CollectionScreen.kt`: `is ScreenState.Error, is ScreenState.Offline ->`). `RecitationPlayer.fail()` keeps nothing at all: `PlaybackState.failed` is a yes or no.
2. **Nothing is logged.** *(Version 1: a cause that is caught as `AppError.Unexpected`, and one that a net takes, is now handed to one place, `Problems` in `core/common`, which writes a line in the phone's log under the tag `albayt` with the kind of error and never its words. The owner still learns nothing from the phones until version 2.)* The comment on `AppError.Unexpected` says "the cause is logged, never shown". No code logs it. The whole app has two log lines, both in `core/firebase` (`KeptInstalls`, tag `albayt`: "usage: an install waits to be forgotten", "usage: an install was forgotten"). A cause that is caught is seen by nobody: not the person, not the owner, not a developer reading the phone's log.
3. **What is not caught closes the app.** *(Version 1: no longer, in a screen's work, in the shell's effects, and in the scopes of the recitation's player, the radio's player and the update. Still true of `RecitationTransferService`, `StopDownloadsReceiver`, `UpdateDownloadService`, `UpdatePush.follow`, the two iPhone schedulers, a route's own `rememberCoroutineScope` in `feature/moon`, and the first reads of `App.kt`: see "What version 1 mended".)* No `CoroutineExceptionHandler` is set anywhere in the main sources. An exception in any `viewModelScope.launch`, in the shell's `LaunchedEffect`s (`AppScaffold.kt`), in the player's scope (`AudioModule.kt`: `SupervisorJob() + Dispatchers.Main`), in the updater's scope (`UpdateModule.kt`), in `RecitationTransferService`, `StopDownloadsReceiver`, `UpdatePush.follow`, or the two iPhone schedulers ends the process. In a build that counts, `WithoutWords` (`core/firebase/androidMain/CrashWords.kt`) hands it to Crashlytics as a crash.
4. **No write to the person's database is caught.** `LocalCollectionsRepository.write`, `LocalReadingRepository.write`, `LocalPreferencesRepository.put` and `remove`, and `LocalSearchHistoryRepository.record`, `remove` and `clear` (`core/data`) run a transaction and return. Every caller is a bare `launch`. On a phone with no room, SQLite's own refusal becomes point 3.
5. ~~**Two words for one button.** The design's «أعد المحاولة» is on the index, the downloads, the shelf, a collection and the update. The reader and the search say «حاول مجددًا» (`reader_retry`, `quran_retry`); `design-requests.md` already notes it ("until their versions").~~ Mended in version 1: «أعد المحاولة» is the only word.
6. **What is counted today.** `screen_state` is sent by the index, the search, «التنزيلات», the shelf and a collection, once in a visit. `audio_stop` carries `error`. `download` carries `failed`, which the code can seldom know (row C13). `audio_error` and `permission_answer` are typed in `core/analytics/AnalyticsEvent.kt` and sent by nothing. The reader, the Moon pages, الإعدادات and the update count no failure at all.

### The network calls

| Call | Made by | Timeout | Tries |
|---|---|---|---|
| The `recitation` function, a POST with the surah's number | `FunctionRecitationSource.record` (`core/audio`), over the one `HttpClient()` of `AudioModule.kt` | None set by the app | One for listening. For a download, three (`RecitationDownloader.fetch`, 2 s then 4 s apart), only when the answer was bad; no connection ends the run |
| A surah's sound, played from its address | Media3 inside `PlaybackService` (`androidMain`); AVPlayer in `AvEngine` (`iosMain`) | The player's own. `Media3Engine.load` and `AvEngine.load` wait 20 s (`OPEN_MAX_MS`) for the file to open | The player's own; the app tries nothing again |
| A surah's file, downloaded | `RecitationDownloader.fetchFile`, same client, going on from the bytes already here (HTTP range) | None set | Three for a bad answer. A lost connection hands the run back to the system: WorkManager's growing wait from 30 s before Android 14, the transfer job's own rescheduling from 14, and a 15-minute job that looks in (`AndroidRecitationScheduler`) |
| The weekly check of kept records | `RecitationDownloader.refresh`, one surah a second | None set | One a surah; the first failure ends the check until the next start |
| A page's font, 604 files and the surahs' names | `AndroidFontFetcher.get` (`HttpURLConnection`); `IosFontFetcher` (`NSURLSession`) | Android: 30 s to connect, 30 s to read. iPhone: the session's own | Three a page (2 s, 4 s), then the whole run again up to five times (`FontDownloadWorker.MAX_RUNS`) |
| The update's small file | `HttpReleaseFeed.latest` (`core/update/androidMain`), `HttpClient(OkHttp)` of `UpdateModule.kt` | None set | One. In the background `Result.retry()`; six looks when the phone was told of a version |
| The update's app file | `PhoneAppFile.fetch`, going on from the bytes already here | None set | One for each press of «حدّث» or «أعد المحاولة» |
| `forgetInstall` | `InstallForgetter` (`core/firebase`), over the audio module's client | None set | One at each start of the app until it is answered |
| The word of a new version, the counts, the crash reports | Firebase's own libraries | Theirs | Theirs |

### The marks

- **S** swallowed: the person is told nothing and nothing is recorded.
- **Q** quiet: the person is told nothing, though something is recorded.
- **G** one generic sentence stands for causes that differ; the causes are named in the row.
- **U** the sentence is untrue for the cause.
- **N** no way to try again from where the person stands, or the way offered cannot work.
- **L** it can lose what the person made or chose.
- **C** the app closes.

A row with no mark is a place where something can go wrong and the app already answers truly.

### A. The app's start and its shell

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| A1 | `core/database/androidMain/DatabaseModule.android.kt` `UserDatabaseCallback.onDowngrade`; first read in `app/shared/App.kt` `App` (`settings.look`), `core/data/UsageStore.kt` `turnedOff` (a `runBlocking`), `app/android/src/direct/…/UpdatePush.kt` `follow` | The person's database was made by a newer version (an older version put back, or a newer backup restored). `NewerUserDatabaseException` is thrown at the first read. Nothing catches it; only `KeptSchemaTest` names it | The app closes at its splash, at every start. The file is kept whole. The app that updates itself cannot be opened to update itself: the newer file must be fetched by hand (stage-3 map, point 34) | None | A crash report, only if an earlier start of this install had turned reporting on: Crashlytics is off in the manifest until the app has read its switch, and this fails before that | C N |
| A2 | The same driver: `AndroidSqliteDriver(UserDatabase.Schema, context, name, callback)`; the callback does not change what Android does with a damaged file | SQLite reports the person's database as damaged. Android's own answer is to delete the file and start empty (stage-3 map, point 35: "found while building version 1; not tried") | An empty shelf, the settings back at their start, no city, no recent searches. No word | None: what was kept is gone | Nothing | S L N |
| A3 | `core/data/PreferencesRepository.kt` `put`, first called by `UsageStore.opened` from `app/shared/UsageCounts.kt` `usageLine` | The phone has no room when the database is first made or first written | The app closes soon after it opens (point 3 above) | Opening it again, after making room; nothing says so | A crash report | C |
| A4 | `app/shared/AppScaffold.kt` `LaunchedEffect(downloads) { downloads.begin() }`; `core/domain/Downloads.kt` `DeviceDownloads.begin`; `core/audio/download/RecitationStore.kt` `read`, `present`, `queue` | A file of the recitation's folder cannot be read at the start (the read throws). The weekly check's network failures are caught inside `refresh`; a file's are not | The app closes soon after its first screen | Opening it again | A crash report | C |
| A5 | `core/domain/QuranHub.kt` `PrepareQuran.invoke`; `core/quran/QuranSearch.kt` `prepare` | القرآن cannot be made ready behind the first screen. `index()` answers a failure that is dropped; `prepare` wraps its own in `runCatchingApp` and drops it | Nothing here. The same failure is said when the index is opened (E1) | There | Nothing here | |
| A6 | `app/shared/AppScaffold.kt` `comingSoon`, the fallback of `entryProvider` | The history holds a key no feature draws. No key reaches it today | «قريبًا», «هذه الصفحة قيد البناء، وتصل في تحديث قريب.», «رجوع» (`shell_soon_title`, `shell_soon_body`, `shell_soon_action`): untrue of a place that left the app | Back | Nothing | U |
| A7 | `app/shared/AppScaffold.kt` `RecitationDock`; `core/domain/Listening.kt` `surahName` | The surah's name cannot be read while a recitation sounds (`as? AppResult.Success`, then `?: return`) | No dock: the sound goes on with nothing on the page to pause or close it | The phone's own media controls | Nothing | S |

### B. Listening

~~In the reader a failed sound is one line of confirmation, «الاستماع غير متاح بعد» (`reader_listening_unavailable`, drawn by `feature/mushaf/Keeping.kt` for four seconds, with no button), and the player bar goes (`MushafViewModel.played`). To hear again the person selects the ayah and presses «استمع». Every row marked G below ends in that same line.~~ Mended on 31 December 2026 (version 3, in part): the player bar and the dock stay where the sound stopped and say the cause's own line, and play goes on from that ayah ([listening.md](screens/listening.md), "A sound that fails"). The rows struck below say what each is told now.

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| ~~B1~~ | ~~`core/audio/FunctionRecitationSource.kt` `record`; `RecitationPlayer.load` and `fail`~~ | ~~No connection when a surah that is not on the phone is asked for: an `IOException` becomes `AppError.Offline`, and `load` drops the kind~~ | ~~«الاستماع غير متاح بعد»: "not available yet" for a phone that is offline~~ | ~~Select the ayah, «استمع»~~ | ~~`audio_stop`, reason `error`~~ | Mended on 31 December 2026: «لا اتصال الآن.» in the bar or the dock, and play tries again |
| ~~B2~~ | ~~The same~~ | ~~The function refuses or is unwell. `firebase/functions/src/index.ts` answers `invalid-argument`, `not-found`, `resource-exhausted` (its own limit on how often it is asked; "at most 60 questions a minute" by the comment in `RecitationDownloader.kt`), `internal` or `unavailable`, which reach the app as 400, 404, 429, 500 or 503 and become `AppError.Remote(code)`, dropped in `load`~~ | ~~The same line~~ | ~~The same~~ | ~~The same~~ | Mended on 31 December 2026: «الخدمة لا تستجيب الآن ، حاول بعد قليل.», and a surah that is not there «لم تعد هذه التلاوة متاحة من مصدرها.» |
| ~~B3~~ | ~~`FunctionRecitationSource.parse`, called inside `record`~~ | ~~The answer is not a recitation and `parse` throws an `IllegalArgumentException` (not JSON, no `result`, a number that is no number): caught, `AppError.Unexpected`~~ | ~~The same line~~ | ~~The same~~ | ~~The same~~ | Mended on 31 December 2026 in what is said: «حدث خلل لم نتوقعه.», with play to try again |
| B4 | The same `parse` | The answer lacks a field (`JsonObject.getValue` throws `NoSuchElementException`), or a `key` or a `words` entry is short (`IndexOutOfBoundsException`). `record` catches neither | The app closes (the player's scope has no handler) | Opening the app again | A crash report | C |
| ~~B5~~ | ~~`RecitationPlayer.start`: `surah.timing(play.start) ?: return@launch fail()`~~ | ~~The surah's timings do not hold the ayah asked for~~ | ~~The same line~~ | ~~The same; it fails again~~ | ~~`audio_stop` `error`~~ | Mended on 31 December 2026 in what is said: «حدث خلل لم نتوقعه.»; it still fails again |
| ~~B6~~ | ~~`core/audio/androidMain/Media3Engine.kt` `load` and `enginePosition` (`failed = playerError != null`); `RecitationPlayer.follow` and `broke`~~ | ~~The sound's file cannot be opened: its host cannot be reached, it is not there, or the phone cannot play it. Media3's error code is never read~~ | ~~The ring turns («يُحمَّل الصوت», `reader_loading`), then the same line~~ | ~~The same~~ | ~~`audio_stop` `error`~~ | Mended on 31 December 2026: Media3's code is read. No connection, the service, or, for a surah kept on the phone, its file, each in its line; a file fetched as it plays that cannot be played is «حدث خلل لم نتوقعه.» |
| ~~B7~~ | ~~The same~~ | ~~**The connection is cut in the middle of a surah.** Media3 waits for data (`waiting`), then gives up; `follow` sees `failed` and calls `broke`~~ | ~~The ring, then «الاستماع غير متاح بعد». This is the line the owner was shown. Not yet watched on a real phone (`STATUS.md`, owed from 0.12.1)~~ | ~~Select the ayah again. Nothing plays on from where it stopped~~ | ~~`audio_stop` `error`, with the minutes that sounded~~ | Mended on 31 December 2026: «انقطع الاتصال ، فتوقفت التلاوة.», and play goes on from the ayah where it stopped. Still not watched on a real phone |
| ~~B8~~ | ~~`RecitationPlayer.nextSurah`: `load(ended.surah + 1) ?: return null`~~ | ~~The next surah cannot be had when one ends (any of B1 to B6)~~ | ~~The same line, at a surah's end~~ | ~~The same~~ | ~~`audio_stop` `error`~~ | Mended on 31 December 2026: the cause's line, at the surah's end |
| ~~B9~~ | ~~`feature/mushaf/MushafViewModel.kt` `played` is the only place that says a sound failed; `app/shared/AppScaffold.kt` `RecitationDock`~~ | ~~A sound fails while the reader is not open: on the main page, in the index, on a page with no dock, with the screen off, or with the app behind another~~ | ~~Nothing. The dock stays with play; the phone's media notification says nothing. `design-requests.md` ("Decided, not asked") has put it to the owner~~ | ~~Play on the dock starts again from that ayah~~ | ~~`audio_stop` `error`~~ | Mended on 31 December 2026: the dock says the cause's line for as long as it stays. On a page with no dock, with the screen off or with the app behind another, the line is there when the person next stands where a dock or the bar is; the phone's media notification still says nothing |
| B10 | `Media3Engine.connect`: `resumeWithException`; `pause`, `stop`, `setSpeed` each call `controller()` in a bare `scope.launch` | The media session cannot be reached | The app closes | Opening the app again | A crash report | C |
| B11 | `core/audio/download/RecitationStore.kt` `savedRecord` (`runCatching { parse }.getOrNull()`), `recitation`, `present` | A downloaded surah's kept record no longer reads. `recitation` answers null and `DeviceFirstRecitationSource` asks the network without a word; `present` asks only that the record's file exists | With a connection: it plays, spending data. Without: «الاستماع غير متاح بعد», while «التنزيلات» says «على جهازك» (`downloads_here`) | Nothing mends it but deleting the surah and downloading it again, which nothing says | Nothing of the damage; offline, `audio_stop` `error` | S U |
| ~~B12~~ | ~~`RecitationStore.recitation` gives the file's own address; `Media3Engine`~~ | ~~A downloaded surah's sound file is damaged or cut short~~ | ~~The same line, each time~~ | ~~Trying again fails again; deleting and downloading again is not said~~ | ~~`audio_stop` `error`~~ | Mended on 31 December 2026 in what is said while it is played: «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.». Its row in «التنزيلات» still says «على جهازك» |
| B13 | `core/audio/androidMain/PlaybackService.kt` (`setAudioAttributes(attributes, true)`, `setHandleAudioBecomingNoisy(true)`); `EnginePosition.sounding`, pull request #286 | A call or another app takes the sound. Not a failure: the recitation is silenced and plays on after a call, and stands paused when another app took the sound for good or a headset was pulled out (`screens.md`) | The pause button with no ring during a call; play when it was paused | Play | Nothing, and the silent time is not counted | |
| B14 | `Media3Engine.load` (gives up waiting after 20 s without an error); `RecitationPlayer.seek` (goes on after 3 s, `SETTLE_MAX_MS`) | A connection too slow for the file to open or for a seek to land in time: the player goes on all the same | Not known: the sound may begin elsewhere than the ayah that is lit (read, not tried) | None offered | Nothing | S |
| B15 | `core/domain/ListeningSettings.kt` (`as? AppResult.Success` in `parts`); `RecitationPlayer.limitAt`, `armSleep`; `Listening.pageOf` | «استمع حتى» cannot be worked out, or the recited ayah's page cannot be read | The recitation ends with the surah, whatever was chosen; or the reader does not turn with the recitation. No word | None | Nothing | S |
| B16 | `RecitationPlayer` lives in the process; `PlaybackService.onTaskRemoved` | The phone ends the app while a recitation is under way | Silence. On return nothing says a recitation was under way, and nothing of it is kept | Starting it again by hand | Nothing: no `audio_stop` (the tracking plan says so: "A start can have no end") | S |
| B17 | `core/audio/iosMain/AvEngine.kt` `load` | On the iPhone: an address that is no address (`checkNotNull`), or the sound session refused (`error = null`, not looked at). The iPhone app is not handed out | The app closes, or no sound | None | Nothing: the iPhone counts nothing | C |

### C. The recitation's downloads

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| C1 | `core/audio/download/RecitationDownloader.kt` `fetchOnce`, `fetchFile`; `androidMain` `RecitationDownloadWorker`, `RecitationTransferService`, `DownloadNotifications` | No connection, or it is lost while a file comes: `Fetched.NoConnection`, the run ends as `NoConnection` and the system runs it again | The row «ينتظر الاتصال» or «ينتظر Wi-Fi» (`downloads_waiting_connection`, `downloads_waiting_wifi`); the notification «توقّف التنزيل», «يُكمل وحده حين يعود الاتصال» | By itself, from the bytes already here | Nothing: waiting is not an end | |
| C2 | `RecitationDownloader.fetchOnce`, `fetch` | The function refuses, is unwell, or answers what is no recitation: `Fetched.Failed`, three tries | The row «تعذّر التنزيل» (`downloads_failed`); the notification «لم يكتمل التنزيل», «بقيت سور لم تُنزَّل ، حاول مرة أخرى من «التنزيلات»» | The row's download button | `download` `failed`, seldom (C13) | G |
| C3 | `RecitationDownloader.fetchFile`, `receive` | The file's host answers neither 200 nor 206 (not found, unwell, a range it cannot give), or gives no length: the part is deleted, `Fetched.Failed` | The same row and notification | The same | The same | G |
| C4 | `RecitationDownloader.fetchFile` (`store.freeBytes() < … + MARGIN_BYTES`, 50 MB) | Not enough room before a file starts: `Fetched.NoSpace`, the run ends | The row «ينتظر مساحة كافية» (`downloads_waiting_space`); on the page «لا توجد مساحة كافية على جهازك», «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.»; the notification «توقّف التنزيل», «لا توجد مساحة كافية على جهازك». True, in other words than the design's «لا مساحة كافية على هاتفك.» | Asking again, after making room. The row says it waits, and nothing goes on by itself | Nothing | |
| C5 | `RecitationDownloader.deviceWrite` | A write of the file fails in its middle. Every failed write is taken as a full phone (`DeviceFullException`) | As C4 | As C4 | Nothing | G |
| C6 | `RecitationDownloader.receive`: `store.openPartial(…).use { }` stands outside `deviceWrite` | The file in progress cannot be opened or closed: an `IOException`, caught in `fetchFile` as `NoConnection` | «ينتظر الاتصال», and «يُكمل وحده حين يعود الاتصال»: untrue, the connection is there | By itself, and it fails again | Nothing | U |
| C7 | `RecitationDownloader.remember` (`saveRecord`), `kept` (`RecitationStore.keep`: `atomicMove`, `checkNotNull`), `change` (`saveQueue`) | Writing the record, the queue or the finished file fails. `run` catches none of it | Before Android 14 the work is marked failed and does not run again by itself. From 14 the transfer service's coroutine dies: the app's process ends in the background and `jobFinished` is never called. The row stays «يُنزَّل» or goes back to waiting | Asking again | A crash report from Android 14; nothing before | C |
| C8 | `core/audio/androidMain/download/AndroidRecitationScheduler.kt` `startTransfer`: the answer of `JobScheduler.schedule` is not read | Android refuses the transfer job | The row says «ينتظر الاتصال» or «ينتظر Wi-Fi»; the 15-minute job may pick it up | Asking again | Nothing | S U |
| C9 | `feature/quran/DownloadsViewModel.kt` `RecitationDownloads.status` | Why a surah waits is worked out, not known: «ينتظر الاتصال» is said whenever something is asked for, nothing runs and mobile data is allowed; «ينتظر Wi-Fi» otherwise. It is also said while the system holds the work back after a failure, with a connection there | A reason that may not be the reason | The row's button | Nothing | U |
| ~~C10~~ | ~~`feature/quran/DownloadsRoute.kt` (`notifications.request()` at the first download); `RecitationDownloadWorker.show` (`runCatching { setForeground(…) }`)~~ | ~~The person refuses notifications, or Android refuses the foreground. The first is asked by the phone's own question with no sheet before it (the design answers, §21, ask for a sheet)~~ | ~~The page's row «أظهر التنزيل في الإشعارات», «لترى أين وصل بعد إغلاق التطبيق», which opens the phone's settings. Before Android 14 a long file may be cut off without the foreground, and goes on later~~ | ~~The row~~ | ~~Nothing: `permission_answer` is owed (the tracking plan, "Not yet")~~ | Mended on 31 December 2026: a sheet first, once, at the first download; the row stays the way after it. `permission_answer` is still owed |
| C11 | `RecitationDownloader.refresh` | The weekly check finds a kept surah withdrawn at its source (404 or 410): it is deleted from the phone, as Quran Foundation's terms ask (ADR 0007). One whose file moved is deleted and asked for again | «على جهازك» is gone from the row, with no word; or a surah downloads again | Downloading it again, if it is still served | Nothing | S L |
| C12 | `core/audio/iosMain/download/IosRecitationDownloads.kt` `IosRecitationScheduler.start` | On the iPhone the run's outcome is dropped: after a lost connection nothing runs again until the app is next started. `freeBytes` answers "no limit" when it cannot ask | The row says «ينتظر الاتصال» and nothing waits | Asking again, or opening the app again | Nothing | S U |
| C13 | `RecitationDownloader.state` (`failed` is kept in memory; `RecitationStore` writes the queue, the records and the check's day only); `core/domain/DownloadAsks.kt` `settle` | The app's process ends after a surah failed. The failure is forgotten: at the next start `settle` cannot see it | The row is back to its size, as if never asked | The row's button | `download` `failed` is sent only when the process that saw the failure is still alive at the app's next start. Otherwise the ask never ends in the counts. The tracking plan says `failed` is sent "when the app is next started" | S |
| C14 | `core/audio/download/RecitationStore.kt` (a file in progress has another name; whole files are moved into place); `RecitationStore.queue` | The app is ended in the middle of a download | The row resumes from the bytes already here when the system runs the queue again | By itself | Nothing | |

### D. The Mushaf's pages (the fonts)

In the reader a page whose font is not here is drawn in Digital Khatt, and the line «يُنزَّل خط المصحف الدقيق ، ١٢٠ من ٦٠٤» (`reader_fonts_progress`) shows only while a download runs (`MushafScreen.kt` `FontsLine`). Everything else about the pages is said by one row, in «التنزيلات» (`DownloadsScreen.kt` `PagesRow`) and in «إعدادات القراءة» (`reader_pages_*`): all here, coming, or, **whenever the download is neither done nor running**, «ينتظر الاتصال ، ١٢٠ من ٦٠٤» when mobile data is allowed and «ينتظر Wi-Fi ، …» when not.

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| D1 | `core/quran/androidMain/font/AndroidFontFetcher.kt` `get`, `isConnectionLoss`; `FontDownloadWorker.doWork` | No connection (no name, refused, no route, 30 s passed): `FetchResult.NoConnection`, `Result.retry()` | The waiting row. True | By itself | Nothing | |
| D2 | The same `get`; `core/quran/font/FontDownload.kt` `PageFontDownloader.tryOnce`, `fetchAndKeep`; `FontDownloadWorker` (`MAX_RUNS` 5) | The host answers other than 200, the connection breaks in the middle of a file, the answer is over 4 MB, or a secure connection cannot be made: `FetchResult.Failed`. Three tries a page, five runs, then the work ends as done with those pages left out | Those pages stay in Digital Khatt, with no line in the reader. The row says «ينتظر الاتصال ، ٥٩٠ من ٦٠٤»: untrue, nothing waits | The row's download button; or the next start of the app | Nothing. `download` `pages` has `done`; `settle` never says `failed` for the pages | U |
| D3 | `core/quran/font/PageFontStore.kt` `save`, `verify`; `Woff.decode`, `Cmap.missing` | A font arrives damaged: not a whole WOFF, a wrong checksum, or without a glyph the page needs. `InvalidFontException` becomes `AppError.Validation("page n: …")`, read by nobody. A network that answers every address with its own sign-in page ends here too | As D2 | As D2 | Nothing | S U |
| D4 | `core/quran/androidMain/font/AndroidPageFonts.kt` `AndroidFontFiles.write` (`writeBytes`, `error("Could not store …")`); `WorkManagerFontScheduler.start` (`setRequiresStorageNotLow(true)`); `core/quran/font/FontDownload.kt` `DownloadPolicy.gate` | The phone has no room. The write's failure is not an `InvalidFontException`, so it leaves `downloadAll` and the work fails for good until the app next starts; or the system holds the work back while storage is low. `DownloadPolicy.gate`, which knows `NotEnoughSpace`, is called by nothing but its tests | The waiting row, «ينتظر الاتصال» or «ينتظر Wi-Fi». The person is never told there is no room | The row's button, which fails the same way | Nothing | S U |
| D5 | `PageFontStore.decoded` (`runCatching { Woff.decode }`, then `delete`); `AndroidPageFontCache.surahNamesTtf` | A font kept on the phone is damaged later: it is deleted and the page goes back to Digital Khatt | The fallback, until the next run fetches the page again | By itself | Nothing | S |
| D6 | `AndroidPageFontCache.ttf` (`partial.writeBytes`; the answer of `renameTo` is not read), inside the flow of `StorePageFontProvider.font`, collected by `MushafViewModel.followFont` | The phone's cache cannot take the page's font in the form Android draws | The app closes when the page is opened | Opening the app again | A crash report | C |
| D7 | `feature/mushaf/MushafViewModel.kt` `askAboutMobileData`; `core/domain/MushafFonts.kt` `answer`; `core/common/androidMain/Connections.kt` `metered` | The person is on mobile data and has not said whether the pages may use it. Not a failure: one sheet asks, in the board's words (Q10b), and «على Wi-Fi فقط» waits | «نزّل صفحات المصحف», «نزّل الآن», «على Wi-Fi فقط»; then the waiting row. True | «التنزيل عبر» in «التنزيلات» | Nothing | |
| D8 | `PageFontDownloader.fetchSurahNames` | The font of the surahs' names cannot be fetched or does not pass its check | The names in the app's font, in the index and on the bands | The next run | Nothing | S |
| D9 | `core/quran/iosMain/font/IosFontScheduler.kt` `start`; `IosFontFiles.write` (`check(…)`) | On the iPhone the run's outcome is dropped, and a write that fails is caught by nothing | Pages stay in the fallback until the app is next started; or the app closes | Opening the app again | Nothing | S C |
| D10 | `AndroidFontFiles.write` (a part, then a rename); `PageFontStore.present` | The app is ended in the middle of the download | Each page is whole or absent; the next run fetches what is missing | By itself | Nothing | |

### E. The Quran's own data

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| E1 | `core/quran/QuranDatabaseProvider.kt` `get`; `androidMain/AndroidQuranStorage.kt` `install` (`writeBytes`, `check(renameTo)`); `QuranReader.kt` `SqlQuranReader.page`, `ayah`, `readSurahs` (`runCatchingApp`) | At the first start the bundled Quran database, about 6 MB, cannot be copied into place: no room. `AppError.Unexpected(cause)` | Each page its own sentence: «تعذّر فتح الفهرس.», «تعذّر فتح الصفحة.», «تعذّر البحث الآن.», «تعذّر عرض السور.», «تعذّر فتح المرجعيات.». None says the phone has no room | Each page's button, which tries the copy again | `screen_state` `error` from the index, the search, «التنزيلات», the shelf, a collection; nothing from the reader | G |
| E2 | `SqlQuranReader.position`: `provider.get()` stands outside `runCatchingApp` | The same failure, met by the one function that does not wrap it. Its callers: `ReadMushaf.start` (the reader opened at an ayah), `Listening.pageOf`, `GetQuranIndex.build`, `Shelf.rows` | The app closes | Opening the app again | A crash report | C |
| E3 | `AndroidQuranStorage.openDriver` (no callback of its own) | The installed Quran database is damaged later. Android deletes it; the next start installs it again, since `installedVersion` asks that the file exists. What the same run does after the deletion was not read | The sentences of E1 for the rest of that run (read, not tried) | Opening the app again | As E1 | G |
| E4 | `core/domain/Reader.kt` `ReadMushaf.start`; `feature/mushaf/MushafViewModel.kt` `open` (`failed = true`), `handle(Retry)`; `MushafScreen.kt` | The reader is opened at an ayah the data does not have (`AppError.NotFound`), or cannot read its place | «تعذّر فتح الصفحة.» (`reader_error`) with «حاول مجددًا» (`reader_retry`). The button loads a page, but the reader has no opening page and `open` is not run again: nothing changes | The button cannot work. Back | Nothing | G N |
| E5 | `core/domain/Shelf.kt` `drawn`, `rows` (`orReturn`) | One ayah of a collection, or one bookmark's page, cannot be read | The whole collection says «تعذّر فتح المجموعة.» (`shelf_collection_error`); the whole shelf «تعذّر فتح المرجعيات.» (`shelf_error`) | «أعد المحاولة», which fails again | `screen_state` `error` | G |
| E6 | `core/quran/QuranSearch.kt` `IndexedQuranSearch.engine`, `smart`, `manual`; `QuranTextIndex.build`; `ContentReader.kt` `BundledContentReader.load` | The search's index cannot be built, or a bundled file of the app's content does not read. Running out of memory is not an `Exception` and is caught by nothing | «تعذّر البحث الآن.» (`search_error`), or the index's sentence | «حاول مجددًا» | `screen_state` `error`, once in a visit | G |
| E7 | `core/data/SearchHistoryRepository.kt` `decode` (`runCatching { … }.getOrNull()`) | A kept search no longer reads (an older form) | It is left out of «آخر ما بحثت عنه», by design ("skipped, never a crash") | None | Nothing | S |
| E8 | `core/common/AppResult.kt` `AppError.Unexpected(cause)` | Every failure of this group carries its cause, and the cause is read by nothing (point 2 above) | | | Nothing | S |

### F. The reader

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| F1 | `feature/mushaf/MushafViewModel.kt` `load`; `MushafScreen.kt` `Failed` | A page cannot be read (E1, E3) | «تعذّر فتح الصفحة.» with «حاول مجددًا», on the paper | The button | Nothing: the reader sends no `screen_state` | G |
| F2 | `MushafViewModel.select` (`actions.about … as? AppResult.Success`), `selectSpan` (`?: return@launch`) | The selected ayah's facts or words cannot be read | The bar with no «انسخ» and no «شارك»; «علامة» does nothing; the sheet of «المزيد» has no title | None | Nothing | S |
| F3 | `MushafViewModel.toggleSave`, `inCollection`, `nameDone`, `choose`, `shown` (`reader.read`); `core/domain/AyahActions.kt`; point 4 above | A write fails: a bookmark, an ayah put in a collection, a new collection, a reading setting, the reading's place | The app closes. The line «حُفظت في العلامات.» is said only after the write, so it is never said falsely; a name being typed for a new collection is lost with its sheet | Opening the app again | A crash report | C L |
| F4 | `MushafViewModel.downloadRecitation` | «نزّل تلاوة …» is answered at once with «تُنزَّل التلاوة الآن ، تابعها في التنزيلات» (`reader_notice_downloading`) or «تُنزَّل التلاوة حين تتصل بشبكة Wi-Fi ، غيّر ذلك من التنزيلات», before anything is known | A line that is untrue when the phone is full or the download fails; the truth is on «التنزيلات» only | There | `download` `started` | U |

### G. The index, the search and «التنزيلات»

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| G1 | `feature/quran/QuranIndexViewModel.kt` `load`, `countDeadEnd`; `QuranIndexScreen.kt` | The index cannot be read (E1, E3, E6) | «تعذّر فتح الفهرس.» (`quran_error`) with «أعد المحاولة» (`quran_index_retry`) | The button | `screen_state` `index` `error`, once in a visit | G |
| ~~G2~~ | ~~`feature/quran/SearchViewModel.kt` `fail`; `SearchScreen.kt` `Failed`~~ | ~~A search cannot be run, or its results cannot be drawn~~ | ~~«تعذّر البحث الآن.» with «حاول مجددًا» (`quran_retry`). «الآن» says that waiting helps, which is not known~~ | ~~The button runs the search again~~ | ~~`screen_state` `search` `error`, once in a visit~~ | Mended in version 1: «تعذّر البحث.», the cause's line, «أعد المحاولة» |
| G3 | `SearchViewModel.showFirst`: `(show(rest) as? AppResult.Success)?.let { … }` | The rows under the first screenful cannot be drawn | A list shorter than its count, with no word | Scrolling on asks for more, and that failure is said (G2) | Nothing | S |
| G4 | `core/domain/AdvancedSearch.kt` `way`: `(search.manual(…) as? AppResult.Success)?.value?.ayahs.orEmpty()` | A wider way of searching cannot be counted: it reads as a way that finds nothing | That way is not offered | None | Nothing | S |
| ~~G5~~ | ~~`feature/quran/DownloadsViewModel.kt` `load`; `DownloadsScreen.kt`~~ | ~~The list of surahs cannot be read~~ | ~~«تعذّر عرض السور.» (`downloads_error`) with «أعد المحاولة»~~ | ~~The button~~ | ~~`screen_state` `downloads` `error`~~ | Mended in version 1: the page's first line, the cause's line, «أعد المحاولة» |
| G6 | `SearchViewModel.pageOf`: `(getIndex() as? AppResult.Success)?.…`, then `?: return@launch` | A typed juz or hizb whose page cannot be found | The tap on its row does nothing | None | Nothing | S N |
| G7 | `SearchViewModel` (`search.remember`, `search.forget`); `LocalSearchHistoryRepository.record`, `remove`, `clear` | Keeping or forgetting a recent search fails (point 4) *(27 December 2026: when only keeping it fails, what was found stands, and the shell says «حدث خلل لم نتوقعه.» over it. After version 1 the page said «تعذّر البحث.» or showed the results, whichever ended last.)* | The app closes in the middle of a search | Opening the app again | A crash report | C |

### H. The shelf

Notes are built (25 December 2026; [screens](screens.md), "Notes"), and their rows are H5 to H8. The note's page is the first field in which words being typed could be lost, and the quality bar's line "nothing the user typed is ever lost" is tested there: what is typed is kept as it is typed, a keeping that fails leaves the words in the field and says so, and a failure never takes a page whose field shows. The names of collections are the other words a person types into the shelf.

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| H1 | `core/domain/Shelf.kt` `content` (`.catch { emit(AppResult.Failure(AppError.Unexpected(it))) }`); `feature/shelf/ShelfViewModel.kt` `read` | The shelf cannot be read. Two causes that could not be further apart for the person: their own database does not read (what they kept may be at risk), or the Quran's data does not (what they kept is safe) | «تعذّر فتح المرجعيات.» (`shelf_error`) with «أعد المحاولة» (`shelf_retry`) | The button | `screen_state` `shelf` `error`, once in a visit | G |
| H2 | `Shelf.collection`; `feature/shelf/CollectionViewModel.kt` `read` | A collection cannot be read: the same two causes | «تعذّر فتح المجموعة.» with «أعد المحاولة» | The button | `screen_state` `collection` `error` | G |
| H3 | `CollectionViewModel.show(null)`; `Shelf.opened` | The collection is no longer there: deleted, or the history was brought back after the app was ended and its collection had gone | The page closes by itself, with no word | None; there is nothing to open | Nothing | S |
| H4 | `ShelfViewModel.nameDone`; `CollectionViewModel` (`shelf.move`, `shelf.remove`, `shelf.rename`, `shelf.delete`); point 4 | A write fails: a new collection, a new name, a move, an ayah taken out, a collection deleted | The app closes; the name being typed is lost with its sheet | Opening the app again | A crash report | C L |
| H5 | `core/domain/Notes.kt` `open` (`runCatchingApp`); `feature/shelf/NoteViewModel.kt` `read`, `failed` | The note's page cannot be read: the same two causes as H1, or work of the page throws what nothing caught before its field shows | «تعذّر فتح الملاحظة.», then the cause's line, today «حدث خلل لم نتوقعه.» for both causes, with «أعد المحاولة»; no field and no ⋮ | The button, which reads the page anew | `screen_state` `note` `error`, once in a visit; the cause is handed to the one place | G |
| H6 | `Notes.keep` (`runCatchingApp`); `NoteViewModel.keep` | What was typed cannot be kept: no room on the phone, or the person's database does not write | A row under the field: «تعذّر حفظ الملاحظة.» with «أعد المحاولة». The words stay in the field, and the next key tries again by itself | The button, and every key | The cause is handed to the one place; nothing is counted | G |
| H7 | `Notes.delete`; `NoteViewModel.answerDelete` | The note cannot be deleted | The same row: «تعذّر حذف الملاحظة.» with «أعد المحاولة»; the note and its page stay | The button | The same | G |
| H8 | `Notes.keepAfterLeaving`, from `NoteViewModel.onCleared` | The page was closed and its last keeping, which outlives it, fails | Nothing: there is no page left to say it on. What was typed since the last keeping that succeeded is not on the phone; the note as it was last kept stays | None | The cause is handed to the one place | Q L |

### I. The Moon and the city

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| ~~I1~~ | ~~`feature/moon/MoonViewModel.kt` `useLocation`, `noLocation`; `MoonNavigation.kt` (`rememberLocationPermissionRequester`); `core/platform/androidMain/AndroidLocationProvider.kt`~~ | ~~The person refuses the approximate location at the phone's question. No sheet comes before the question, and nothing leads to the phone's settings after it~~ | ~~The row's second line: «الموقع غير متاح ، اختر مدينتك من القائمة» (`moon_cities_location_none`)~~ | ~~A tap asks again while Android still asks; after that it says the same line and nothing can change it from here~~ | ~~Nothing. `permission_answer` has no value for the location~~ | Mended on 31 December 2026: a sheet first; after a refusal «إذن الموقع متوقف في إعدادات الهاتف.» with «افتح الإعدادات» |
| ~~I2~~ | ~~`AndroidLocationProvider.currentApproximate`: no provider that is on, `AppError.Unexpected()`~~ | ~~Location is turned off on the phone~~ | ~~The same line~~ | ~~A tap, which fails again until location is turned on; nothing says so~~ | ~~Nothing~~ | Mended on 31 December 2026: «خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.» |
| ~~I3~~ | ~~The same: a null fix, `AppError.Unexpected()`; `iosMain/Location.ios.kt` `OneShotDelegate`~~ | ~~The phone has no place to give now~~ | ~~The same line~~ | ~~A tap~~ | ~~Nothing~~ | Mended on 31 December 2026: the same line, now for this cause alone |
| I4 | `core/domain/Moon.kt` `CityChoice.city`: `kept?.toLongOrNull()?.let { cities.byId(it) }` | The kept city is no longer in the app's list (a list changed by an update) | The Moon page goes back to «اختر مدينتك لترى الشروق والغروب» (`moon_city_choose`), the main page's head to the phase's name, and the reminders are set for no city. No word | Choosing a city again | Nothing | S L |
| ~~I5~~ | ~~`core/astronomy/Cities.kt` `rows`, `f[TIME_ZONE].toInt()`; `MoonViewModel.find`~~ | ~~The bundled list of cities does not read~~ | ~~The app closes when the city sheet opens~~ | ~~None~~ | ~~A crash report~~ | Mended on 31 December 2026: «حدث خلل لم نتوقعه.» in the list's place; the cause is handed to the one place |
| I6 | `core/platform/androidMain/AndroidCompass.kt` `available`; `feature/moon/MoonNowViewModel.kt` | The phone has no compass. Not a failure of the app | No ring; the direction in words, and «السهم يتبع بوصلة هاتفك. إن لم تكن فيه بوصلة ، نكتفي بالاتجاه بالكلمات.» (`moon_where_compass`) | | Nothing | |
| I7 | `AndroidCompass.headings` (`onAccuracyChanged` does nothing) | The compass is there and reads wrong: not calibrated, or beside metal | An arrow that points wrong, with nothing to say so. Not tried on a real phone (`STATUS.md`, owed) | None | Nothing | S |
| I8 | `core/common/AppClock.kt` `SystemAppClock`; `core/domain/Moon.kt` `City.zone` (falls back to the phone's zone) | The phone's clock or date is wrong, or the city's time zone is one the phone does not know. Nothing on the phone can tell | Every time on the Moon pages, the night's number and the reminders' moments are wrong, with no word | None the app can offer | Nothing | S N |
| ~~I9~~ | ~~`core/astronomy/Sky.kt` (`LunarRule.NoSunset` caught, null); the Moon pages' `unavailable` (`MoonMonthViewModel`, `MoonCrescentViewModel`, `MoonNowViewModel`)~~ | ~~A Moon page is reached with no city, or for a city where nights cannot be counted. By `screens.md` the page's door is not shown then; a history brought back after the city changed still reaches it~~ | ~~The page's top bar and nothing under it~~ | ~~Back~~ | ~~Nothing~~ | Mended on 31 December 2026: without a city the page says so, with «اختر مدينتك»; without nights it said so already |
| I10 | `feature/moon/RemindersSheet.kt` `ReminderLeave`, `NotifyLeave`; `core/platform/androidMain/AndroidNotificationPermission.kt` | The app may not notify when a reminder is turned on. The model of a refused leave: a sheet before the phone's question, and after a refusal the truth and the way | «ننبّهك في وقته», «نحتاج إذن الإشعارات لنرسل لك التنبيه في وقته.», «اسمح», «ليس الآن»; then «الإشعارات متوقفة في إعدادات الهاتف.» with «افتح الإعدادات» (`moon_remind_blocked`, `moon_remind_open_settings`) | «افتح الإعدادات» | Nothing: `permission_answer` is owed | |
| ~~I11~~ | ~~`core/platform/androidMain/AndroidReminders.kt` `show` (`if (!manager.areNotificationsEnabled()) return`)~~ | ~~Notifications are turned off after a reminder was set~~ | ~~The reminder does not come. It is said only when the sheet «نبّهني» is next opened~~ | ~~There~~ | ~~Nothing~~ | Mended on 31 December 2026: the main page's line, once |
| I12 | `AndroidReminders.arm` (`setAndAllowWhileIdle`: no leave for exact alarms is asked, so none can be refused), `ring` (`STALE` 2 hours; `getJSONArray` not guarded), `read` (`runCatching { JSONObject(it) }.getOrNull()`) | The alarm rings late; the phone was off at the moment; or the small file of what is to come does not read | A reminder some minutes late; one more than two hours late is dropped unsaid; a file that does not read loses its reminders until the app is next opened, or ends the app's process in the background. Not seen on a real phone (`STATUS.md`, owed) | The app works the year's reminders out again each time it opens (`MoonReminderSync.keep`) | Nothing, or a crash report | S C *Since 31 December 2026 a file that does not read is taken away and ends nothing.* |

### J. The app's own update

The update is the one part of the app that already names its causes: `UpdateFailure` (`core/platform/AppUpdates.kt`) has `NoConnection`, `NoSpace` and `BadFile`, said in the design's own words (U5) on the main page's line (`app/shared/UpdateUi.kt`), on the row in الإعدادات (`feature/account/SettingsScreen.kt`) and in the notification (`core/update/androidMain/UpdateNotifications.kt`): «تعذّر التحديث» with «لا اتصال الآن.», «لا مساحة كافية على هاتفك.» or «الملف لم يجتز الفحص ، سننزّله من جديد.», and «أعد المحاولة». Its faults are in which cause is named. Since 31 December 2026 it has `Service` and `Blocked` too (version 8, in part), and the rows struck out below say what each became.

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| J1 | `core/update/androidMain/HttpReleaseFeed.kt` `latest` (`catch (_: IOException)`); `SelfUpdates.check` | The check cannot reach the place | In الإعدادات: «تعذّر الفحص ، لا اتصال الآن.» (`update_unreachable`) with «افحص الآن». True | «افحص الآن»; in the background by itself | Nothing | |
| ~~J2~~ | ~~`HttpReleaseFeed.latest`, `small`; `core/update/ReleaseFile.kt` `parse` (`runCatching { … }.getOrNull()`)~~ | ~~The place answers other than 200, with more than 16 KB, or with a file that lacks a field or has one in a wrong form. All become null, which is "could not be reached"~~ | ~~The same «تعذّر الفحص ، لا اتصال الآن.», on every phone at once, for a file we published wrongly~~ | ~~«افحص الآن», which fails again~~ | ~~Nothing: the owner would not learn of it from the phones~~ | Mended on 31 December 2026: told apart: «تعذّر الفحص ، الخدمة لا تستجيب الآن.» The owner still does not learn of it from the phones (`problem` of `update` is owed) |
| J3 | `core/update/androidMain/FileUpdateMemory.kt` `remember` (`writeText`, `check(renameTo)`), called inside `SelfUpdates.check` | The small file of what is known cannot be kept: no room | The app closes when it comes to the front (the shell's check) or on «افحص الآن»; in the background the work is marked failed | Opening the app again | A crash report | C |
| J4 | `core/update/androidMain/PhoneAppFile.kt` `fetch` (`catch (_: IOException)`), `receive` | No connection, or it is lost while the app file comes | «تعذّر التحديث», «لا اتصال الآن.», «أعد المحاولة». True | The button goes on from the bytes already here | Nothing | |
| ~~J5~~ | ~~`PhoneAppFile.fetch`: any status but 200 and 206 deletes the part and answers `Fetched.NoConnection`~~ | ~~The place answers that the file is not there, that it is unwell, or that it cannot give the range~~ | ~~«لا اتصال الآن.»: untrue~~ | ~~The button, which fails again~~ | ~~Nothing~~ | Mended on 31 December 2026: «الخدمة لا تستجيب الآن ، حاول بعد قليل.» (`UpdateFailure.Service`). What is here of the file stays. A part the place cannot go on from (416) is deleted and the file asked for whole, once, without a word |
| ~~J6~~ | ~~`PhoneAppFile.receive`: `written > release.size` ends as `Fetched.NoConnection`~~ | ~~More bytes arrive than were published~~ | ~~«لا اتصال الآن.»: untrue, the file is not the published one~~ | ~~The button~~ | ~~Nothing~~ | Mended on 31 December 2026: «الملف لم يجتز الفحص ، سننزّله من جديد.», and what came is deleted |
| J7 | `PhoneAppFile.fetch` (`free() < release.size - have + MARGIN_BYTES`, 8 MB) | Not enough room before the file starts | «لا مساحة كافية على هاتفك.» True | The button, after making room | Nothing | |
| ~~J8~~ | ~~`PhoneAppFile.fetch`: `catch (_: IOException) { if (free() < MARGIN_BYTES) Fetched.NoSpace else Fetched.NoConnection }`~~ | ~~A write fails in the file's middle. The cause is guessed from the room left~~ | ~~«لا مساحة كافية على هاتفك.» or «لا اتصال الآن.», whichever the guess gives~~ | ~~The button~~ | ~~Nothing~~ | Mended on 31 December 2026: a read that fails is the connection, a write that fails is the phone, each caught where it happens. A write that fails on a full phone says «لا مساحة كافية على هاتفك.»; on a phone with room, «حدث خلل لم نتوقعه.» |
| J9 | `PhoneAppFile.check`; `PackageSigner.signed`; `SelfUpdates.fetched` | The fetched file is not the published size, not the published SHA-256, or not signed by the key of the running app | «الملف لم يجتز الفحص ، سننزّله من جديد.» True for the person. For the owner the three differ: a cut file, a wrongly published file, and a file someone else signed | The button fetches it anew; a wrongly published file fails each time | Nothing | G |
| J10 | `PhoneAppFile.check` (`check(part.renameTo(…))`, `sha256` reads the file), inside `SelfUpdates.download`'s `scope.launch` | The checked file cannot be kept, or cannot be read to be checked | The app closes; had it not, the line would stay at «يُنزَّل التحديث» | Opening the app again | A crash report | C |
| J11 | `core/update/androidMain/AndroidInstaller.kt` `allowed`, `openPermission`; `app/shared/UpdateUi.kt` `InstallLeaveSheet`; `AppScaffold.kt` (`askLeave`, `leaveAsked`) | Android does not yet let the app install. Not a failure: the sheet of U3 comes before Android's own screen | «اسمح للبيت بتثبيت التحديث», «تابع», «ليس الآن». Back without the leave, the line stays «التحديث جاهز» with «ثبّت», which asks again. A phone with no such settings screen would close the app (`startActivity`, not guarded; not known to exist) | «ثبّت» | Nothing | |
| ~~J12~~ | ~~`AndroidInstaller.end`: every status but four becomes `InstallEnd.Declined`; `SelfUpdates.install` does nothing with it~~ | ~~Android does not install: the person said no, or the phone's own rules stopped it (a managed phone, a protection service), or Android gave up~~ | ~~Nothing: the line goes back to «التحديث جاهز» with «ثبّت». Right for a person's own no; for a phone that will never allow it, a button that cannot work with no word~~ | ~~«ثبّت»~~ | ~~Nothing~~ | Mended on 31 December 2026 for the answer Android gives when it blocked the install (`STATUS_FAILURE_BLOCKED`): «لم يسمح هاتفك بتثبيت التحديث.» with «ثبّت». A person's own no, and an end Android does not explain, say nothing, as before |
| ~~J13~~ | ~~`AndroidInstaller.install` (`catch (_: IOException)` around `createSession` and `handOver`); `STATUS_FAILURE_STORAGE`~~ | ~~The phone has no room to install; and any other failure to hand the file over is taken as that~~ | ~~«تعذّر التحديث», «لا مساحة كافية على هاتفك.», «أعد المحاولة»~~ | ~~The button, then «ثبّت»~~ | ~~Nothing~~ | Mended on 31 December 2026: no room only on a phone with less room than the file takes; else «حدث خلل لم نتوقعه.», and the checked file stays |
| ~~J14~~ | ~~`AndroidInstaller.end` (`STATUS_FAILURE_INVALID`, `_CONFLICT`, `_INCOMPATIBLE` become `Refused`); `SelfUpdates.install` deletes the file~~ | ~~Android will not put this file in the app's place: it conflicts with what is installed, or does not fit the phone~~ | ~~«الملف لم يجتز الفحص ، سننزّله من جديد.»: untrue. The file passed our check; fetching it again cannot help~~ | ~~The button fetches the same file and ends the same way~~ | ~~Nothing~~ | Mended on 31 December 2026: «حدث خلل لم نتوقعه.»; the checked file stays, so «أعد المحاولة» leads to «ثبّت» with nothing fetched |
| J15 | `app/shared/UpdateUi.kt` `RequiredUpdate`; `SelfUpdates.required` | A required update (U4) cannot be had: any row above. By ADR 0041 it holds offline too | The update's page alone, with the reason and «أعد المحاولة». Nothing else of the app opens, the Mushaf included, until the update succeeds | The button | Nothing | |
| ~~J16~~ | ~~`app/shared/UpdateUi.kt` `UpdateFetch.press`, `NotifyLeaveSheet`; `UpdateNotifications.show` (`!allowed()`)~~ | ~~The app may not notify of its updates. Asked once, by a sheet, at the first «حدّث»; after «ليس الآن» or a refusal nothing asks again and nothing says where to turn it on~~ | ~~«نخبرك بتحديثات البيت», «اسمح», «ليس الآن»; then no notification. The main page's line carries the update~~ | ~~The phone's settings, which nothing points to~~ | ~~Nothing: `permission_answer` is owed~~ | Mended with round 4, point 6: the switch «تحديثات البيت» in الإعدادات says that the phone refuses, with «افتح الإعدادات». `permission_answer` is still owed |
| J17 | `core/update/androidMain/UpdateDownloadService.kt` `foreground` (`catch (_: IllegalStateException)`), `onTimeout` | «حدّث» on the notification: Android will not put the download in the foreground, or its time for such work is used up | The download starts without Android's promise to keep it; it may stop with no word. What is here of the file is kept | «حدّث» again | Nothing | S |
| J18 | `app/android/src/direct/…/UpdatePush.kt` `listen` (the tasks' answers are not read) | The phone cannot be set to hear the word of a new version | Nothing; the check about twice a day is the net under it (ADR 0049) | By itself | Nothing | S |

### K. حسابي, الإعدادات and the usage counts

Sign-in, the name people see, the picture, signing out and «احذف حسابي» are built over the seam to the service (26 December 2026; rows K5 to K8 and K13), and so is the owner's page (rows K9 to K12, K14 and K15). On Android the first five are bound to the real service for a person who chose the app's early versions ([realtime.md](realtime.md), "The Android side", whose table "What each ending is" says how each failure of the real sign-in is told as one of the causes); nobody else is shown them, and no published build shows the owner's page. «رأيك», «أسئلتي» and the blocked list are not built; their failures are written when their pages are (stage 5). What those pages will be handed is fixed since 26 December 2026 by the seam to the service ([realtime.md](realtime.md)): every request answers as done, as refused with the rules' own reason, or as failed with one of the nine causes, so a refusal is never said in a failure's words and a cause is never guessed. A service that does not answer is `service`; a phone with no connection is `offline`; a request the app should not have sent is `unexpected`.

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| K1 | `feature/account/SettingsViewModel.kt` `handle` (`settings.setAppearance`, `setTextScale`, `setTextForm`, `month.choose`, `setEarlyVersions`); point 4 | A setting cannot be kept | The app closes. The controls follow what is kept, so none shows a choice that was not kept | Opening the app again | A crash report | C |
| K2 | `core/domain/UsageCounting.kt` `set`: `store.setTurnedOff(!on)` comes first | The switch «ساعدنا بتحسين البيت» is turned off and the choice cannot be kept | The app closes before counting is stopped; at the next start counting is still on | Turning it off again | A crash report, from a person who was turning reporting off | C |
| K3 | `core/firebase/androidMain/FirebaseCounting.kt` `forget`: `taken(if (asked.isSuccessful) asked.result else null)`; `FirebaseSink.forget` | The switch is turned off and Firebase cannot give the install's number. Nothing is kept to ask the deletion with | The page still says «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك.» (`keep_if_off`). The counting does stop; the deletion of what was sent before is never asked for | None | Nothing | S U |
| K4 | `core/firebase/InstallForgetter.kt` `invoke` (a catch of everything, false); `FirebaseSink.askForWaiting` | `forgetInstall` cannot be reached, or refuses | Nothing, by design: the number waits on the phone and is sent at each start until it is answered (ADR 0048). A function that always refuses is asked without end | By itself | The two log lines with tag `albayt` | |
| K5 | `feature/account/AccountViewModel.kt` `signIn`: `Session.signIn` answers `Failed` with its cause | A sign-in cannot be made: no connection (`offline`), a connection cut in the middle (`lost`), the service or the provider does not answer or refuses (`service`), the pass cannot be kept on the phone (`storage`), or anything the code did not foresee (`unexpected`; also a way in the sheet drew and the service does not offer). The other causes are said in their own lines if the seam ever gives them | The sheet «الدخول» stays, with «تعذّر الدخول» and the cause's line over its buttons: «تعذّر الدخول ، لا اتصال الآن.» A sheet the person closed at the provider says nothing | «أعد المحاولة», the same way again; or the other way's button. It does not try by itself when the connection returns: a provider's sheet would open over whatever the person is doing | `sign_in_result` `error`, and `screen_state` of `sign_in` (`offline` or `error`) once in a visit; no `problem` (no `part` for an account) | |
| K6 | `AccountViewModel.kt` `saveName`: `OwnAccount.setName` | The name people see cannot be kept, after a first sign-in or from «عدّل»: any of the causes of K5 | The name's sheet stays with what was typed, and under the field «تعذّر الحفظ» with the cause's line. A name the service does not take is a refusal, not a failure: it is said as the field's fault | «أعد المحاولة», or the sheet's own button | Nothing | |
| K7 | `feature/account/PictureViewModel.kt` `choose`: `OwnAccount.setPicture` | A chosen picture cannot be kept | The ring returns to the picture the account keeps, and a line at the page's foot says «تعذّر الحفظ» with the cause's line | «أعد المحاولة», the same picture again; or another press | Nothing | |
| K8 | `AccountViewModel.kt` `answerLeave`: `Session.signOut` | The phone cannot sign out | The question stays, with «تعذّر الخروج» and the cause's line; the person is still signed in | «أعد المحاولة», or «خروج» again | Nothing | |
| K9 | `feature/account/HouseViewModel.kt` `count`: `House.everyone` | The accounts cannot be counted for the row «الحسابات والأدوار» of «إدارة البيت»: any of the causes of K5 | The row says «تعذّر العدّ» with the cause's line; a count that was known before stays. The row still opens the accounts (K10) | By itself, each time the page comes back to the front; and the accounts' own «أعد المحاولة» | Nothing: a person who holds a role is never counted | |
| K10 | `feature/account/AccountsViewModel.kt` `ask`: `House.everyone`, `House.find` | The list of everyone, or a search for a person, cannot be asked | «تعذّر عرض الحسابات» with the cause's line, and what was typed stays in the field. A list that was only being asked again stays as it was, and nothing is said | «أعد المحاولة», the same words again | Nothing | |
| K11 | `feature/account/PersonViewModel.kt` `load`: `House.find` | A person's page cannot ask who its person is | «تعذّر فتح الحساب» with the cause's line. An account that is no longer there is not a failure: «لم يعد هذا الحساب موجودًا», with the way back | «أعد المحاولة» | Nothing | |
| K12 | `PersonViewModel.kt` `give`, `answer`: `House.setRole` | A role cannot be given or taken | The role shown stays the service's. «تعذّر الحفظ» with the cause's line: under the options for a role given, in the question for one taken, which stays open. A refusal is not a failure: it is said in the rules' own sentence, and a role that is none (a fault of the app) as the unexpected cause | «أعد المحاولة», the same role again; in the question, its own button | Nothing | |
| K13 | `feature/account/AccountViewModel.kt` `answerDelete`: `Session.deleteAccount` | The account cannot be deleted: any of the causes of K5 but `storage` | The question before «احذف حسابي» stays, with «تعذّر الحذف» and the cause's line; the account is still there. A refusal is not a failure: an owner's account is said in the question's own line, «حساب المشرف العام لا يُحذف من هنا.» | «أعد المحاولة», or «احذف حسابي» again | Nothing | |
| K14 | `feature/account/OwnerSetsViewModel.kt` `ask`: `House.refresh`, `House.chosen` | What an owner sets (O6 to O8), or the people of a part, cannot be asked for | With something known: it stays, under «لا اتصال الآن. هذا آخر ما عُرف.», in the cause's own words. With nothing known: «تعذّر عرض هذه الصفحة» with the cause's line. On «إدارة البيت», a row with nothing known says «لم يُعرف بعد» | «أعد المحاولة»; and by itself each time the page comes to the front | Nothing: a person who holds a role is never counted | |
| K15 | `PartsViewModel.kt`, `SubjectsViewModel.kt`, `AirViewModel.kt`, and `PersonViewModel.kt` `switchPart`: `House.setPart`, `setPartFor`, `setSubjects`, `setAnnouncement` | A part, a person's switch, the subjects or the announcement line cannot be changed | What is shown stays the service's. «تعذّر الحفظ» with the cause's line where it was asked, in the sheet if it was asked there, which stays open with the words typed in it. A refusal is not a failure: it is said in the rules' own sentence | «أعد المحاولة», the same again | Nothing | |
| K16 | `feature/account/WallpapersViewModels.kt` `put`: `PhoneWallpaper.set`, `save`; `AndroidPhoneWallpaper.kt`, `IosPhoneWallpaper.kt` | A wallpaper cannot be put up, or saved among the pictures: the phone refuses, its storage is full, or the picture cannot be made | Over the foot: «تعذّر تغيير الخلفية.», or «تعذّر حفظ الخلفية.», with the cause's line; on an iPhone that refused, «إذن إضافة الصور متوقف في إعدادات الهاتف.» The wallpaper and the widgets are as they were | «أعد المحاولة» | Nothing | |

### L. ذِكر, the radio and the live

| # | Where | What fails, and how the code learns of it | The person sees today | Try again | Recorded today | Marks |
|---|---|---|---|---|---|---|
| L1 | `feature/dhikr/DhikrViewModel.kt`, `RadioViewModel.kt` | Since the radio plays (stage 4, versions 6 to 8): the card and the radio's own page show the player's two failures. No connection for the surah on air: «تحتاج اتصالًا» on the card, «الإذاعة تحتاج اتصالًا» with «أعد المحاولة» on R1. Any other: «تعذّر تشغيل الإذاعة» (ours, logged in design-requests.md), with «أعد المحاولة» on R1. The surahs' names that cannot be read leave the line at «على الهواء» | The lines named | The card's dial, which is the play again; R1's «أعد المحاولة» | `radio_stop` `error`, once | G: «تعذّر تشغيل الإذاعة» stands for a service that refuses, a file that cannot be played and a file lost and not had again |
| L2 | `core/audio/radio/RadioPlayer.kt` `fail`, `follow`, `askAhead`; `core/domain/Radio.kt` | *Mended with the version in which the radio plays (25 December 2026): `follow` reads `EnginePosition.failed`; a file lost in its middle is opened anew once and the present joined, and only when that brings no sound does the radio say that it failed, once, with its `radio_stop` `error`. The clock is corrected by the function's first answer (`CorrectedClock`). What is left of this row: the engine's failure has no cause, so a lost connection in a file's middle is said as «تعذّر تشغيل الإذاعة», not as the connection.* As it was read: the radio's player knows two failures, `RadioState.NoConnection` and `RadioState.Failed`, at its start and at a surah's change. `follow` never reads `EnginePosition.failed`: a sound that gives up in the middle of a surah leaves the radio at `Loading`, without end. A phone whose clock is wrong plays another moment than its neighbours until the function's first answer (ADR 0052) | Nothing yet. When the page lands: a ring that never ends | Stopping and starting | Nothing yet (`radio_stop` is typed) | S N |
| L3 | No live code is in the tree | The design already has the live's lines (COPY.md L6, L6a, L6b, S2c; design answers §13): «جارٍ الدخول», «تعذّر الدخول», «انقطع الاتصال ، نعيد المحاولة.», «عدت إلى البث», «تعذّر الاتصال» with «أعد المحاولة» and «اخرج», «انقطع اتصال القارئ ، ننتظر عودته», «لا نستطيع فتح الميكروفون» with «افتح الإعدادات», «تعذّر تنزيل ملف التتبّع» | | | | |

### What part 1 adds up to

Counted from the tables above: **112 places**. Of them **33 are swallowed** (S), and one more is quiet (B9: recorded, and the person told nothing). **43 say one generic or untrue sentence** (G or U: 27 generic, 24 untrue, 8 both). **8 have no way to try again** (N). **5 can lose what the person made or chose** (L). **19 close the app** (C). 24 carry no mark: the app already answers them truly, or nothing can fail there.

The five worst, by what they cost a person:

1. **A2.** A damaged database is deleted by Android and the app starts empty: the shelf is lost without a word and without a record (`core/database/androidMain/DatabaseModule.android.kt`).
2. **A1.** A database from a newer version closes the app at every start, so the app that updates itself can never be opened to update itself (`DatabaseModule.android.kt` `onDowngrade`, first read in `app/shared/App.kt`).
3. **Point 4, rows F3, H4, K1, K2, G7, A3.** On a phone with no room, every bookmark, collection, setting and recent search closes the app instead of saying there is no room (`core/data/CollectionsRepository.kt` `write`, and its like).
4. **B1 to B9.** Every failed sound, from no connection to a damaged file, says «الاستماع غير متاح بعد» for four seconds in the reader and nothing at all outside it (`core/audio/RecitationPlayer.kt` `fail`, `feature/mushaf/MushafViewModel.kt` `played`).
5. **J2 with J5.** A wrongly published update file tells every phone «لا اتصال الآن», and no phone tells the owner (`core/update/androidMain/HttpReleaseFeed.kt` `latest`, `PhoneAppFile.kt` `fetch`).

---

## Part 2. The words

### The shape of a failure's words

The design already has the shape, in U5 and U8: **what could not be done**, then **why, with what the person can do**, then **one button**.

- «تعذّر التحديث», then «لا اتصال الآن.», then «أعد المحاولة».

Every failure in the app is said in that shape. The first line is the task's own («تعذّر فتح الفهرس.»). The second comes from a fixed set of nine causes, below, so one cause is said in one sentence everywhere. The button is one of four: «أعد المحاولة», «افتح الإعدادات», «حدّث», or the way back.

- **«أعد المحاولة» is the only word for trying again.** «حاول مجددًا» (`reader_retry`, `quran_retry`) leaves the reader and the search.
- **A cause is never guessed.** Where the code cannot tell two causes apart, it is mended until it can, or it says the ninth cause; it never says «لا اتصال الآن» for anything but a connection.
- **No sentence promises what is not known:** «بعد» in «الاستماع غير متاح بعد» and «الآن» in «تعذّر البحث الآن.» both say that waiting helps.
- **Offline is said only where a connection is needed** (design answers, §24): قُرآن and المرجعيات never mention it, and a downloaded surah never does.
- **No blame, no exclamation mark, no emoji, and no verse or hadith** in any line (`copy-and-accessibility.md` §3).
- **A failure in the middle of a page does not take the page.** A sound that fails keeps its player with the reason in it; a save that fails keeps the sheet and what was typed.

### Solve it first, say it only when it cannot be solved

The owner, 25 December 2026, on reading the list of causes: **"For the problems. Whenever possible to solve we should solve it."** So saying a failure well is the second thing, not the first. For every row of part 1 the order is:

1. **The app solves it by itself, and says nothing,** when that is quick and sure: it tries again, fetches the file again, goes on from where it stopped.
2. **If solving takes time, it says that it is being solved,** in the design's own words («انقطع الاتصال ، نعيد المحاولة.», «يُكمل وحده حين يعود الاتصال»), keeps the person's place, and goes on by itself when it can. Nothing is ended while it can still be solved.
3. **Only when it cannot be solved by the app** does it say the cause's line and what the person can do, with the button.

What solving means, cause by cause. Each version of part 4 builds this for its rows, and its tests prove the solving before the saying (the failure planted, then lifted, and the work goes on with no press):

| Cause | What the app does by itself | When it stops trying and says so |
|---|---|---|
| `offline` | Waits for the connection and then does what was asked, with no second press: a search, a page's fonts, a recitation about to start, the update's question. What is on the phone is used first | At once on a page that can do nothing without a connection, with «أعد المحاولة»; and still goes on by itself when the connection is back |
| `lost` | Keeps the place (the start of the ayah, the bytes of a download) and goes on from it when the connection is back. A recitation is held, not ended: the bar stays, with «انقطع الاتصال ، تُكمل وحدها حين يعود» (Q4d) | When the person stops it, or after a wait long enough that going on by itself would surprise them (a recitation: five minutes); then «انقطع الاتصال ، فتوقفت التلاوة.» with «أعد المحاولة», which goes on from the same ayah |
| `service` | Tries again a few times, each wait longer than the last, quietly. Uses what it holds already (a surah's address fetched before, an older answer that is still true) | After the tries; and never tries faster than the service allows (`429`) |
| `storage` | Clears what it may clear without asking: its own temporary files and a half-fetched file that will be fetched again. Never deletes what the person downloaded or made | At once, for the rest: only the person can make room |
| `file` | Deletes the damaged file and fetches it again, once, without a word. A file already kept on the phone that turns out damaged is fetched again by itself when a connection is there | When the second copy is damaged too: then the fault is at the source, and waiting or trying again is said truthfully |
| `permission` | Nothing: a leave is the person's. It offers the way that needs no leave where there is one (the city from the list in place of the phone's place) | At once, with the way to the phone's settings |
| `unexpected` | Tries the same work once more, where doing it twice can do no harm | When the second try fails; and it is reported (part 3) |
| `gone` | Goes to the nearest thing that is still there (the shelf in place of a deleted collection; the list of cities) and says in one line why | Always says it, once, since the person asked for something by name |
| `kept` | A damaged database: the app tries to read what can still be read into a new one before anything else, sets the damaged file aside and never deletes it. A newer version's file: nothing is touched | When rows could not be saved, it says how much was brought over and that the old file is kept aside. A newer version's file: at once, with «حدّث» |

**What follows for the saved data (stage-3 map, points 34 and 35), decided the same day by engineering:** a damaged database is never deleted; it is set aside under a dated name, what can be read is carried into a new one, and the person is told. A newer version's file locks nothing but itself: the app opens on a page that says so with «حدّث», and does not close. A write that fails closes nothing: the thing stays on screen with «تعذّر الحفظ» and its cause.

### The nine causes

| Cause, and its code | When | The line | From | The button |
|---|---|---|---|---|
| **No connection** `offline` | The phone has no connection when one is needed | «لا اتصال الآن.» On a page that needs a connection to be of use: «تحتاج اتصالًا», «الإذاعة تحتاج اتصالًا» | Design: U5, E3, answers §24 | «أعد المحاولة». Downloads need none: they wait, and say «يُكمل وحده حين يعود الاتصال» (built, `recitation_download_waiting`) |
| **The connection was lost while working** `lost` | Something under way was cut | Where the app goes on by itself: «انقطع الاتصال ، نعيد المحاولة.», and of a recitation «انقطع الاتصال ، تُكمل وحدها حين يعود» Where it does not, the thing is named: «انقطع الاتصال ، فتوقفت التلاوة.» | The first two are the design's (L6a, Q4d). The last is *proposed* | «أعد المحاولة», which goes on from where it stopped: the ayah, the bytes |
| **The service did not answer or refused** `service` | Our function, or a host we fetch from, answers with a refusal or an error | «الخدمة لا تستجيب الآن ، حاول بعد قليل.» | *Proposed* | «أعد المحاولة» |
| **Not enough room on the phone** `storage` | A file or the person's own things cannot be written | «لا مساحة كافية على هاتفك.» With what to do, where there is room for a second line: «أفرغ مساحة ، ثم أعد المحاولة.» «التنزيلات» keeps its own second line, «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.» | The first is the design's (U5). The second is *proposed*. The third is built (`downloads_no_space_details`); the built «لا توجد مساحة كافية على جهازك» becomes the design's sentence | «أعد المحاولة» |
| **A file that arrived damaged** `file` | A fetched file does not pass its check | «الملف لم يجتز الفحص ، سننزّله من جديد.» For a file already kept on the phone: «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.» | The first is the design's (U5). The second is *proposed* | The first: «أعد المحاولة», or none where the app fetches again by itself. The second: the way to «التنزيلات» |
| **The phone refused a leave** `permission` | The person, or the phone's rules, did not allow what the task needs | The design's rule (answers, §21): the leave is said to be off in the phone's settings. «الإشعارات متوقفة في إعدادات الهاتف.» «إذن الموقع متوقف في إعدادات الهاتف.» «خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.» «لم يسمح هاتفك بتثبيت التحديث.» | The first is built (`moon_remind_blocked`, ours). The other three are *proposed* | «افتح الإعدادات». Never «أعد المحاولة»: trying again cannot change a leave |
| **Something the app did not expect** `unexpected` | Any failure the code did not foresee | «حدث خلل لم نتوقعه.» When trying again fails once more: «إن تكرّر ، أغلق البيت وافتحه من جديد.» | *Proposed* | «أعد المحاولة» |
| **A thing that is no longer there** `gone` | A page is opened for something deleted or dropped | «لم يعد هذا موجودًا.» Of a collection: «هذه المجموعة لم تعد موجودة.» Of the city: «مدينتك لم تعد في القائمة ، اختر مدينة أخرى.» | *Proposed* | The way back, or the way to choose again |
| **What the phone keeps cannot be opened** `kept` | The person's own database was made by a newer version, or is damaged | Newer: «ما على هاتفك حفظته نسخة أحدث من البيت.», «لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.» Damaged: «تلف الملف الذي يحفظ مرجعياتك وإعداداتك.», with what became of it, in a sheet of its own (version 6) | *Proposed*; the second is engineering's | «حدّث» where the app updates itself; else no button |

**The new first lines,** all *proposed*, in the form of the built ones: «تعذّر الاستماع» (in place of «الاستماع غير متاح بعد»); «تعذّر الحفظ» (a bookmark, a collection, a setting that could not be kept); «تعذّر تحديد موقعك»; «تعذّر تنزيل بعض الصفحات.» (pages of the Mushaf left out after every try); «تعذّر البحث.» (without «الآن»). «تعذّر الفحص» is the design's, and takes each cause's line after its comma as «تعذّر الفحص ، لا اتصال الآن.» does.

**Not a cause, and not said as one:** a call or another app taking the sound (the phone's own doing: the pause button says it); a phone with no compass (the page's own words say it, I6); a city where nights cannot be counted (`screens.md`); a wrong clock (the phone cannot know: part 3, "What cannot be collected").

**One line the design is asked for** (already in `design-requests.md`, "Decided, not asked"): the dock has no place for a failure. *Proposed:* its second line, where «علي جابر ، تلاوة» stands, says the cause's line until play is pressed again.

### Every row, with the cause it should name and the line it should say

"Mend" means the code must first be able to tell the cause; the line follows from the cause it finds.

| Rows | The cause | What it should say |
|---|---|---|
| A1 | `kept` | A page of its own, in the place of the splash: «ما على هاتفك حفظته نسخة أحدث من البيت.», «لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.», «حدّث». The update must be reachable without the database |
| A2 | `kept` | Mended, 31 December 2026 (version 6): read back into a new file, the damaged one set aside, and said once when something in it did not read |
| A3, F3, G7, H4, K1, K2 | `storage`, else `unexpected` | The sheet or page stays with what was typed or chosen: «تعذّر الحفظ», «لا مساحة كافية على هاتفك.», «أفرغ مساحة ، ثم أعد المحاولة.» For K2 the counting stops at once whether or not the choice could be kept |
| A4, B4, B10, C7, D6, E2, I5, J3, J10 | `unexpected`, or `storage` where the write says so | Mend: nothing closes the app. On a page: «حدث خلل لم نتوقعه.» with «أعد المحاولة». In the background: nothing is shown, and the problem is reported (part 3) |
| A5 | none | Nothing; E1 says it |
| A6 | `gone` | «لم يعد هذا موجودًا.» with the way back. «قريبًا» stays for places that are coming |
| A7 | none | Mend: the dock shows with the surah's number when its name cannot be read; a sound is never without its control |
| B1 | `offline` | «تعذّر الاستماع», «لا اتصال الآن.», «أعد المحاولة» |
| B2 | `service` | «تعذّر الاستماع», «الخدمة لا تستجيب الآن ، حاول بعد قليل.», «أعد المحاولة» |
| B3, B5 | `unexpected` | «تعذّر الاستماع», «حدث خلل لم نتوقعه.», «أعد المحاولة» |
| B6 | `offline`, `service` or `file`, by Media3's own code | Mend: the engine says why it gave up. Then the cause's line |
| B7, B8 | `lost` | «انقطع الاتصال ، فتوقفت التلاوة.», «أعد المحاولة», which plays on from the ayah where it stopped. The player stays |
| B9 | the cause found | The same lines on the dock (the design's answer is owed), and in the phone's media notification where it has room |
| B11 | `file` | Mend: a surah whose record does not read is not «على جهازك». Its row says «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.» |
| B12 | `file` | «تعذّر الاستماع», «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.», with the way to «التنزيلات» |
| B13 | none | Nothing, as today |
| B14 | `lost` | Mend: a file that does not open in time, or a seek that does not land, is a failure and not a start. Then B7's line |
| B15, B16, B17 | none, or `unexpected` | Mend. B15: a limit that cannot be read is reported, and the recitation still ends with the surah. B16: nothing is said; whether a recitation is offered again on return is the owner's to decide. B17: with the iPhone's turn |
| C1, C14, D1, D7, D10, J1, J4, J7 | as today | The built words. C1 and D1 say «ينتظر الاتصال» only when no connection is known to be there (C9) |
| C2 | `service` | The row: «تعذّر التنزيل», then «الخدمة لا تستجيب الآن ، حاول بعد قليل.»; the notification the same |
| C3 | `service`, or `file` for a range that does not fit | The same, or «الملف لم يجتز الفحص ، سننزّله من جديد.» |
| C4, C5 | `storage` | «لا مساحة كافية على هاتفك.», «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.» The row says «توقّف التنزيل», not that it waits, since nothing goes on by itself. C5: mend, so that only a full phone is called full |
| C6 | `unexpected` | Mend. «تعذّر التنزيل», «حدث خلل لم نتوقعه.», «أعد المحاولة» |
| C8, C9, C12 | the cause found | Mend: a job that was refused is known, and the row says what is true: waiting for Wi-Fi, waiting for a connection, held back for some minutes, or stopped |
| C10, I10, J11, J16 | `permission` | The design's rule (§21): a sheet before the phone's question, then «… متوقفة في إعدادات الهاتف.» with «افتح الإعدادات». C10 and J16 gain what I10 has |
| C11 | `gone` | The row: «لم تعد هذه التلاوة متاحة من مصدرها.» (*proposed*), once, then the row as for a surah not on the phone |
| C13 | none | Mend: a failure outlives the process, in the row and in the counts |
| D2 | `service` or `lost` | The row: «تعذّر تنزيل بعض الصفحات.», «أعد المحاولة» |
| D3 | `file` | Nothing while the app fetches it again by itself; when it gives up, D2's row |
| D4 | `storage` | The row: «توقّف التنزيل», «لا مساحة كافية على هاتفك.»; the reader's quiet line the same while the open page waits for its font |
| D5, D8 | none | Nothing: the app mends it by itself. Reported once (part 3) |
| D9 | with the iPhone's turn | As D2 and D4 |
| E1 | `storage` | Each page's own first line, then «لا مساحة كافية على هاتفك.», «أفرغ مساحة ، ثم أعد المحاولة.» |
| E3, E5, E6, F1, G1, G2, G5 | `unexpected` | The page's own first line, then «حدث خلل لم نتوقعه.», «أعد المحاولة». G2 loses «الآن». E5: mend, so that one ayah that cannot be read does not take the collection |
| E4 | `gone` | «لم يعد هذا موجودًا.» with the way back, or the page the reading was left on. The button is never one that cannot work |
| E7 | none | Nothing, as today. Reported once |
| E8 | none | Mend: the cause is reported (part 3) |
| F2, G3, G4, G6 | `unexpected` | Mend: a part that cannot be read says so where it stands, «حدث خلل لم نتوقعه.» with «أعد المحاولة», and is never drawn as absent |
| F4 | none | The line says only what is known: «طُلب تنزيل التلاوة ، تابعها في التنزيلات» (*proposed*) |
| H1, H2 | `kept` when the person's database does not read; `unexpected` when the Quran's data does not | Two sentences for two causes. For the first, the page says that what was kept has not been changed |
| H3 | `gone` | «هذه المجموعة لم تعد موجودة.», as a line of confirmation on the page it returns to |
| I1 | `permission` | A sheet before the phone's question, as for notifications; after a refusal: «إذن الموقع متوقف في إعدادات الهاتف.» with «افتح الإعدادات», and the list still there |
| I2 | `permission` | «خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.» |
| I3 | `unexpected` | The built «الموقع غير متاح ، اختر مدينتك من القائمة», now for this cause alone |
| I4 | `gone` | «مدينتك لم تعد في القائمة ، اختر مدينة أخرى.», once, on the Moon page |
| I6 | none | The built words |
| I7, I8 | none | Nothing can be said truly. I7: whether the page asks the person to move the phone in a figure of eight when the sensor reports low accuracy is a question for the design |
| I9 | none | The page says why it is empty, in `screens.md`'s terms: the row «اختر مدينتك لترى الشروق والغروب», or back |
| I11 | `permission` | The main page's line, once: «الإشعارات متوقفة في إعدادات الهاتف.» with «افتح الإعدادات», when a reminder is set and cannot be shown. Its turn among the lines under the head is the designer's |
| I12 | none | Mend: a file that does not read never ends the process. Nothing is said of a late reminder |
| J2 | `service` | «تعذّر الفحص ، الخدمة لا تستجيب الآن.» |
| J5 | `service` | «تعذّر التحديث», «الخدمة لا تستجيب الآن ، حاول بعد قليل.», «أعد المحاولة» |
| J6, J9 | `file` | The design's «الملف لم يجتز الفحص ، سننزّله من جديد.» J9 is reported with which of the three checks failed |
| J8 | `storage` or `lost`, known and not guessed | Mend, then the cause's line |
| J12 | `permission`, when Android says it was blocked | «لم يسمح هاتفك بتثبيت التحديث.» A person's own no says nothing, as today |
| J13 | `storage`, else `unexpected` | Mend, then the cause's line |
| J14 | `unexpected` | «تعذّر التحديث», «حدث خلل لم نتوقعه.» The file is not fetched again for nothing |
| J15 | the cause found | As today. Whether a person who cannot update may still read is ADR 0041's, not this page's |
| J17, J18 | none | Nothing. Reported once |
| K3 | none | Mend: the number is asked for again at the next start, so the page's sentence stays true |
| K4 | none | Nothing, as today |
| L1, L3 | as designed | The design's own lines |
| L2 | `offline`, `lost`, `service` | R1's «الإذاعة تحتاج اتصالًا» with «أعد المحاولة»; a sound that gives up in a surah's middle joins the present again once, then says the cause's line |

---

## Part 3. Collecting problems and crashes, inside the rules

**Decided since, and built (25 December 2026).** The tracking plan's owner read this part and decided it with seven changes; [the tracking plan](../analytics/tracking-plan.md) v3.10 ("When a problem is counted", rule 12) and ADR 0048's amendment now say what is collected, and win over this part wherever they differ. The differences: `problem` has no `screen_name`; `part` has `app` and no `usage`; the cap of ten events is gone, and the five reports stay; a report is "different" for Crashlytics by the error's class and first line of code; `kept` is sent only when the switch was read from another place than the database; and the lines of «ما نحفظه عنك» are the analysis agent's, not the two proposed below. What follows is the proposal as it was written.

### What is collected today

- **Crashes, on Android, in a build that counts.** Crashlytics is in the app since version 0.7.0 (ADR 0048). It is off in the manifest (`firebase_crashlytics_collection_enabled` false) and turned on by `FirebaseCounting.setEnabled` only after the app has read its own switch.
- **Without words.** `keepWordsOutOfCrashReports` (`core/firebase/androidMain/CrashWords.kt`) is the first thing `AlbaytApplication.onCreate` does. It puts `WithoutWords` in front of Firebase's own handler: an error that stops the app is handed on as `Wordless(error.javaClass.name)`, with the same stack and the same treatment of its causes to a depth of eight. No message at any depth, since a message can name a page, a verse or something typed (tracking plan, rule 12). `CrashWordsTest` holds it. The app sets no key and writes no log line into a report.
- **Under the switch.** «ساعدنا بتحسين البيت» covers counts and crash reports together (`Analytics.setConsent`, `FirebaseSink.setCollectionEnabled`). Turned off, the reports that wait are deleted (`dropCrashReports`), the install's Firebase number is deleted, and a crash that happens while it is off is deleted at the next start, never sent (`FirebaseSinkTest`).
- **Never for a person who holds a role** (`Analytics.setHoldsRole`). Nobody signs in yet, so nobody is known to hold one: until accounts exist the owner's own phone is counted like any other.
- **Not in a developer's build, not in a build without the Firebase settings, not on the iPhone** (`countsUsage`; `FirebaseModule.ios.kt`).
- **Dead ends and ends:** `screen_state`, `audio_stop` `error` and `download` `failed`, as point 6 of part 1 says.

**What has never been seen arriving.** `STATUS.md` ("Owed", from 0.7.0) still lists: a crash report seen arriving, with no words in it; the events seen in Firebase's own debug view in the console; what leaves the phone read on the network. So today the crash reports are a thing the code does and a test holds, and nobody has yet looked at one in the console. Also not known: whether a crash before the switch is read is ever sent (row A1); whether an app that stops answering is reported at all.

**What is not collected at all today:** anything that is caught. Every row of part 1 marked S, every cause inside `AppError.Unexpected`, every refusal of the function, every font that failed its check.

### The proposal: one typed report

For the tracking plan's owner to read first, and then for a version of the plan and an amendment to ADR 0048. Nothing below is built.

**One event, `problem`.** Sent through the typed `Analytics` (`core/analytics`), so the switch, the role rule and `TrackingPlanTest` hold for it as for every event.

| Parameter | Values | Why it is needed |
|---|---|---|
| `kind` | `offline`, `lost`, `service`, `storage`, `file`, `permission`, `kept`, `gone`, `unexpected` | The nine causes of part 2, one code each: which kind of mending is owed |
| `part` | `listen`, `recitation_download`, `pages`, `quran_data`, `search`, `shelf`, `settings`, `moon`, `update`, `usage` | Whose work failed. A problem in the background has no screen, and one screen holds several parts (the reader listens, draws pages and keeps bookmarks) |
| `screen_name` | Any `screen_name` of the plan; left out when no screen was in front | Where the person met it, read beside `screen_state` |
| `status` | `4xx`, `429`, `5xx`; only with `kind` `service` | Ours to mend (a request the service refuses), too many requests (the function's own limit), or the service's own trouble |

**For `unexpected` only, a report to Crashlytics that is not a crash:** the caught error, made wordless by the same `wordless()` the crash reports use, so that it carries the kind of error and its place in the code and nothing else. It goes through `:core:firebase`, the one module that may touch Firebase, behind a new function of `AnalyticsSink`; `Analytics` gives it the same gate as an event. The other eight kinds need no stack: their place is their `part`.

**Never in either:** the error's message, a URL or a host's name, a file's path or name, a surah, an ayah, a page, a juz, the words of a search, a city, a collection's name, anything typed, an HTTP body, a number of bytes, a time of our own. `kind`, `part`, `status` and `screen_name` are closed lists of codes; a test holds that `problem` has no other parameter and that no value is free text, as the plan's other tests do.

**What each report lets the owner decide**

| What the numbers show | The decision |
|---|---|
| `offline` and `lost` under `listen`, beside how few people download | Whether to offer the download at the moment the sound fails, and whether to keep a few minutes of sound ahead |
| `service` with `429` | Raise the function's limit, or ask it less (the weekly check, the radio's asking ahead) |
| `service` with `5xx` under `listen` or `recitation_download` | Quran Foundation's side is unwell: nothing to mend in the app; a fallback or patience |
| `service` with `4xx` | Our request is wrong, or a published address is: mend at once |
| `storage` under `pages`, `recitation_download`, `shelf`, `update` | Whether the first download should say its size sooner, and how much room the app needs to be of use |
| `file` under `pages` or `update` | A wrongly published file, or a network that rewrites files: look at what was published |
| `permission`, read with `permission_answer` | Whether a sheet before the phone's question is worth its place, and where people are lost |
| `kept` | How many people meet a database they cannot open: whether putting an older version back must be made impossible |
| `gone` | A page that leads to something deleted: a door to close |
| `unexpected`, with its report | A fault to find and mend, by its place in the code |

**How it sits beside what exists**

- `screen_state` stays what it is: a dead end met on a screen, once in a visit (Q13). A page that says a failure sends `screen_state` as today and `problem` once; the first says where people stop, the second says why.
- `audio_stop` `error` stays: it ends a recitation's count. The cause goes in `problem` with `part` `listen`.
- `audio_error` is typed and never sent, and its kinds (`network`, `source`, `timing`, `storage`, `other`) are another list for the same thing. *Proposed:* it is struck from the plan and from `AnalyticsEvent.kt`, so one failure is one event.
- `download` `failed` stays, and row C13 is put to the plan's owner: either a failure is kept on the phone until it is said, as the open asks are, or "When a download is counted" says that an ask whose app was ended may never end.

**How often one may be sent.** A storm of the same failure must not send a thousand.

- **Once for each different report in a run of the app.** A report is its four values together. The second of the same, in the same run, is dropped. The memory of what was sent is held in the running app only; nothing is written for it.
- **At most ten `problem` events and five Crashlytics reports in a run,** whatever they are. Past that, nothing more is sent until the app starts again.
- **From the background, at the app's next start in front, never at the moment.** A worker can run every fifteen minutes for days (`AndroidRecitationScheduler.keepResuming`), each time in a run of its own. So a problem met in the background is kept as its codes, in the small table the open download asks are kept in (`DownloadAsks`), and said once when the app is next opened: the time between a failure and its report then says nothing of the person's day. At most one of each different report is kept.
- The numbers are a start, to be set once from the first month, in a PR, as the plan's bars are.

**What is kept on the phone when counting is off: nothing.** `Analytics.collecting` is asked before a background problem is kept; turning the switch off drops what waits, with the open asks (`UsageCounting.set`). A problem met while the switch is off is not kept and not sent later, as a crash is not.

**The iPhone** collects nothing until its own Firebase side is built (ADR 0048, owed). The typed report is shared code, so it needs no second design.

### What «ما نحفظه عنك» must say

The page's lines today (`feature/account`, composeResources `strings.xml`):

- `keep_screens`: «الشاشات والأزرار ، وتقارير الأعطال»
- `keep_screens_text`: «أيّها يُستخدم وكم. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.»
- `keep_tool_text`: «رقم عشوائي لهذا التثبيت ، ونوع هاتفك ولغته ، وبلدك ومنطقتك من اتصالك. المدينة متوقفة.»
- `keep_if_off`: «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك. كلمات البحث لا رابط لها بهاتفك ، فتُحذف وحدها بعد ستة أشهر.»

*Proposed,* so that the page stays true once problems are collected:

- `keep_screens`: «الشاشات والأزرار ، والأعطال والمشكلات»
- `keep_screens_text`: «أيّها يُستخدم وكم ، وأين يتعذّر شيء ونوع ما تعذّر. لا اسم ولا مدينة ولا ما تقرأ أو تسمع أو تكتب.»

The other two hold as they are: a report that is not a crash carries what a crash report carries (the tracking plan, "With a crash report"), which the fourth row already says; and what was counted is deleted in the same way. The main page's line (H1f, `shell_usage_text`) says «أعداد مجهولة», which a count of problems is; whether it should name them is the designer's. Row K3 must be mended in the same version, or `keep_if_off` is not true on every phone.

### What cannot be collected without breaking a rule, and is left out

- **The error's own words.** They can name a page, a verse or something typed (rule 12). So some faults will be known only by their place in the code.
- **Which surah, page or file failed** (rule 3). A single damaged file at its source cannot be found from the phones; it is found by checking the source itself (`tooling/recitation-check`, and a check of the 604 fonts that does not exist yet).
- **The address that failed, or its host** (a URL is free text, rule 5, and names what is being read). `part` says which of our few services it was.
- **The words of a search that made the search fail** (rule 5; the one exception is a search that found nothing, and it has its own unlinked place).
- **The city, or anything of the place** (rule 4). A Moon page's problem says `moon` and no more.
- **Who it happened to,** to write back to them (rule 2). «رأيك» is the way a person tells us, when it is built.
- **A person who holds a role** (rule 6): the reciter's and the moderators' problems are learned by asking them.
- **A wrong clock on the phone.** Firebase itself records how far the phone's clock is from world time; the app does not read it and sends nothing of its own about it.
- **A full log of what led to a failure.** The app writes none, and Crashlytics is given none.
- **Anything from a phone whose switch is off,** also the fact that a problem happened.

---

## Part 4. The order of work

Small versions that separate people could build, by [the working rhythm](../guides/working-rhythm.md). Versions 1 and 2 are the ground; 3 to 9 stand on them and are independent of one another; 10 waits for its screens. Each names the rows of part 1 it mends, the tests that prove it, one planted failure a row, and what must be watched on a real phone.

### What exists in the design system

- **A page that failed:** `EmptyState(title, body, action, onAction)` (`core/designsystem/component/Containers.kt`) draws a first line, a second, and one outlined button. It is the board's E1, whose caption gives the same pattern to an error. Every failed page today passes `body = null`. It has no second button.
- **A line over a page:** `Toast(text, icon, action, onAction)` (the same file), the board's line of confirmation, already takes an action. The reader shows it for four seconds.
- **A line under the main page's head:** `HeadLine` (`component/MainPage.kt`), which the update's failure uses.
- **A row:** `ListRow` with a subtitle and `RowTrailing.Button`, which the update's row uses.
- **Missing:** nothing that turns a cause into its words, so each feature writes its own; a place for a failure in the dock (`Dock`) and in the reader's player bar; a rule for how long a line with a button stays; a second button on a failed page («افتح الإعدادات» beside the way back).

### Version 1. The causes, the words and the net

**Built, 25 December 2026.** What follows is the proposal as it was written; "What version 1 mended" after it says what was built and what was not.

- **Builds:** the nine causes as a type beside `AppError` (`core/common`), with one function from an `AppError` or a caught exception to its cause; the nine lines and the four buttons in one set of string resources, so no feature writes a cause's line of its own; one function that gives a cause its line and its button, drawn by `EmptyState`, `Toast`, `HeadLine` and `ListRow` as they are; in `ScreenViewModel` (`core/ui`) one guarded `launch` that turns what nothing caught into the `unexpected` state of its screen, in place of each view model's own (`DownloadsViewModel.launch`, `CollectionViewModel.launch`, `SearchViewModel.launch`); the same net under the shell's effects and the player's and the updater's scopes. «حاول مجددًا» becomes «أعد المحاولة».
- **Mends:** the shape under every row marked C; point 5 of part 1.
- **Tests:** each `AppError` and each caught kind maps to exactly one cause, with no `else`; each cause has a line and a button in Arabic and in every language the app has; a Konsist rule that no `viewModelScope.launch` stands outside the base class; a planted exception in a view model's work shows the `unexpected` words and does not end the test's process; screenshots of `EmptyState` with a second line and of `Toast` with «أعد المحاولة», at 100, 130 and 200% and at 320 dp.
- **On a real phone:** nothing new to watch.
- **The tracking plan's owner:** not needed.
- **The owner:** the proposed lines of part 2, before they are written into the resources.

#### What version 1 mended

**What was built**

- **The causes** (`core/common/Cause.kt`): `Cause`, nine of them, each with its code; `causeOf(AppError)`, a `when` with no `else`; `Caught`, the three things a `catch` of everything can hold (a cancellation, a failure whose thrower said its kind with `AppFailure`, anything else), with `causeOf(Caught)`, also with no `else`. `AppError.Validation` is a file that did not pass its check: its one maker is the store of the page fonts.
- **A failure as a screen shows it** (`Problem`, in the same file), in the three forms of "Solve it first": `BeingSolved`, `NeedsPerson` (which knows whether trying again has already failed once more) and `NotHere`.
- **The words** (`core/ui`, `composeResources/values/strings.xml` and `ProblemWords.kt`): 25 strings, which are the nine causes' lines with their second lines, the line for waiting on a connection, eight lines that name what they are about, and the four buttons; `Problem.lines()`, total over the three forms and the nine causes, and `NamedLine` for the screen that knows its subject. Arabic is the app's only language; a test holds that any other that is added has every line.
- **The net** (`core/common/Problems.kt`): `underNet` for a screen's work and the shell's, `net` for a scope that outlives the screens, and the one place they hand to, `ProblemReport`, with a form that says nothing and one that writes the log line. The app spreads the net as it starts (`initKoin`). `ScreenViewModel.launch` is the only way a ViewModel starts work, in every feature; a screen answers through `failed(cause)`.
- **The two tools of "Solve it first"** (`core/common/Solving.kt`): `tryAgain` and `whenConnectionIsBack`. To know when the connection is back, `NetworkInfo` (`core/platform`) gained `connected`, on Android from `ConnectivityManager`'s network callback and on the iPhone from the system's path monitor.
- **A failed page never stands without its words.** A screen given a failed `ScreenState` and no more reads the problem from the state itself (`ScreenState.problem()`), so the cause's line and the button are there also when a ViewModel has not been swept yet.
- **For tests** (`core/testing`): `expectingFailure`, by which a test says that a failure is planted, and `FakeNetworkInfo`, a connection a test turns on and off.
- **Who says what** when the net takes something: `DownloadsViewModel`, `CollectionViewModel` and `SearchViewModel` put the `unexpected` problem in their own state, drawn by `EmptyState` with the page's first line, the cause's line and «أعد المحاولة»; the update's state becomes failed with a fourth reason, `UpdateFailure.Unexpected`, said on the main page's line, in الإعدادات and in the notification; the recitation's `PlaybackState.failed` and the radio's `RadioState.Failed` say it for the two players. The shell's own work is behind the pages: it is written down and nothing is shown.

**Rows mended** (struck in part 1): point 5 of "What holds everywhere"; **G2** and **G5**, which now say their first line, the cause's line and «أعد المحاولة», and more when trying again fails once more.

**Rows where the app no longer closes, and nothing else is mended yet.** The mark C is lifted; what the row should say is its own version's. Until then the failure is written in the phone's log and, unless said otherwise below, the screen shows nothing.

| Rows | What happens now | Whose it is |
|---|---|---|
| A3, A4 | The shell goes on; nothing is shown | Versions 6 and 4 |
| B4, B10; B17 on the iPhone | The recitation ends as failed, with today's line «الاستماع غير متاح بعد» in the reader | Version 3 |
| D6, E2 | The reader goes on; the page that could not be drawn or found is not said | Versions 4 and 5 |
| F3, K1, K2, I5 | The press does nothing, and nothing is said. For F3 and K1 that is a bookmark or a setting that was not kept, unsaid. *Since the same day the shell says «حدث خلل لم نتوقعه.» over the page: see "Nothing the net takes is silent"* | Versions 6 and 7 |
| G7 | The search says «تعذّر البحث.» with «حدث خلل لم نتوقعه.» while words are in the field; with an empty field nothing is said. *Since the same day, with an empty field the shell says the line* | Version 6 |
| H4 | A collection's page says «تعذّر فتح المجموعة.» with «حدث خلل لم نتوقعه.» and «أعد المحاولة», which reads it anew; the sheet and what was typed are not yet kept with «تعذّر الحفظ». The shelf's own tab says nothing | Version 6 |
| J3 | From the app in front the check ends unsaid; in the background the work is still marked failed. *Since the same day «افحص الآن» is answered by the shell's line; the app's own check at its start stays unsaid, since nobody asked for it* | Version 8 |
| J10 | The update says «تعذّر التحديث», «حدث خلل لم نتوقعه.», «أعد المحاولة», and no longer stays at «يُنزَّل التحديث». Whether it was a full phone is not yet told | Version 8 |

**Rows only prepared.** The type, the words and the function exist; the row itself is untouched.

- **E8** and point 2: the cause is handed to the one place and logged by its kind; the report is version 2.
- **H2**: the collection says the `unexpected` line for both of its causes; telling the person's own data from the Quran's is version 6.
- Point 1: a failure's kind reaches a cause through `causeOf`; the screens that still throw the kind away are swept in versions 3 to 10.
- **Every row marked G or U** has its line in the one set; none but G2 and G5 says it yet.

**Rows not touched, though they close the app:** **A1** (waits for version 6, by the owner's ruling on points 34 and 35), **C7** (the download's worker and transfer service), **D9** (the iPhone's font scheduler) and **I12** (the reminders' receiver): none of them runs in a scope this version nets.

**What was not built of the proposal, and why**

- **The owner did not read the lines before they were written.** He handed the wording to engineering and is shown the list; a line is changed in the one file.
- **`HeadLine`, `ListRow` and `Toast` draw no failure from the shared words in a screen yet.** Their first users are versions 3 (the reader's line and the dock), 4 (the downloads' rows) and 8 (the update's line and row). The pictures of the shape are in the design system (`failure`).
- **The update's three older reasons, the Moon's line for notifications and the downloads' words for a full phone** are still written where they were; each joins the one set with its own version.

**What was true of every screen when version 1 landed.** An exception in a ViewModel's work that nothing caught left the screen as it was, and a line in the phone's log. That is better than a closed app and worse than a sentence: until a screen had its own answer (`failed`), such a failure was swallowed for the person. Three screens had their answer. It was mended the same day: see "Nothing the net takes is silent", below.

**Decided here, where the specification left room**

- **Only an `Exception` stops in the net.** A cancellation is thrown on. What is not an `Exception` (the phone out of memory, a failed assertion) still ends the app and is still a crash report: nothing can safely go on after it.
- **In a test the net is not spread,** so an exception that nothing caught fails the test as before; a test that plants one says so (`expectingFailure`; [testing](../testing/README.md), "The net").
- **A screen that fails takes its page,** for these three first users: the list, the collection or the results give way to the failure's words, and «أعد المحاولة» starts the page's work anew. "A failure in the middle of a page does not take the page" is built with each row's own mending.
- **The numbers of `tryAgain`,** named in the code: three tries for a connection or a service, 2 seconds then 4 apart; one more try at once for a damaged file or what nothing foresaw; none for a refused leave, a full phone, a thing that is gone or kept data that cannot be opened; after "too many requests" no sooner than the service said, or a minute when it did not say; and a caller that will not wait that long is answered at once.

**Not seen on a phone or an emulator:** any of it. It was built and tested on the Mac; the iPhone side was compiled, not run.

### Nothing the net takes is silent

**Built, 25 December 2026, between versions 1 and 2.** Version 1 traded a crash the owner would have been told of for a silence nobody was told of: on a screen with no answer of its own, a press whose work threw did nothing. Now the shell answers for every such screen.

- **What it does.** A failure that reaches the net under a screen's work, and that the screen does not answer (`ScreenViewModel.failed`, whose default now hands it on), is said by the app's shell over whatever page is in front: the cause's own line, «حدث خلل لم نتوقعه.» for what nothing foresaw, as the design system's dark line (`Toast`) with the mark of a failure, for six seconds (since 31 December 2026, by the designer's answer; four and no mark until then), a polite live region. One line at a time: a newer failure takes its place. `docs/specs/screens.md`, "A failure no page answers", has the whole of it.
- **No second line.** A screen that says its own failure («التنزيلات», a collection, the search while words are in its field) hands nothing on.
- **Not for work behind the pages:** the shell's own effects at the start are written down and never shown, as part 2 asks.
- **Rows it changes.** F3, K1, K2, I5, the shelf's own tab in H4, G7 with an empty field, and «افحص الآن» in J3 are no longer swallowed: the person is told that something the app did not expect happened, and the page is as it was. None of them is mended: what they should say («تعذّر الحفظ» with its cause, the sheet kept with what was typed) is still their own versions'.
- **Tests:** `ScreenNetTest` (a screen with no answer hands the failure on, one with an answer does not, a mended try and a cancellation hand on nothing); `ProblemsTest` (of three at once only the newest waits; with nobody listening nothing waits); `UnansweredLineJourneyTest`, in the real shell.

### A write outlives its page

**Built, 26 December 2026.** Found while hunting journeys that failed on a busy machine: a page wrote what the person asked from its own scope, with `launch`, on another thread. Closing the page ends that scope. A write that had not yet begun on its thread went with it, and the mark, the collection's change or the setting was lost with nothing said. A person can hardly press Back that fast on a phone that is not struggling; a struggling phone is where it would have happened.

- **The rule.** What a person asked the app to keep is kept though they leave the page at once. Closing a page ends what the page reads, never what it was asked to write.
- **Where it lives: one place.** `ScreenViewModel.write` (`core/ui`), beside `launch`. A screen's ViewModel starts every piece of work that changes what the person keeps with it: a mark, a collection and what is in it (made, renamed, an ayah moved or taken out, deleted), a setting of the app, the reader, the recitation, the radio or the Moon, the city, a reminder, the place read, the usage switch, what was asked to be downloaded or stopped, a search remembered or forgotten; and, since the request to recite (26 December 2026), what a person types in its fields, kept from each key through the seam (`RecitingRequestViewModel`: one writing at a time, the newest words last).
  - **It outlives the page.** It begins where the press is handled and is done to its end, also when the page closes before it has begun on its own thread.
  - **It is done once.** It is never tried a second time by itself: `twiceIsSafe` is `launch`'s alone.
  - **Its failure is told to whoever is there to hear it:** to its own page while the page stands (`failed`, as for `launch`); and once the page is gone, by the shell over the page in front ("Nothing the net takes is silent"), so that row H8's silence is not repeated for these.
- **What still ends with its page:** every read, every search, the wait for the phone's place before a city is chosen, and a question put to the service (a name, a picture, a role, signing in or out): those are `launch`'s.
- **A note keeps its own promise, as it did from its first day:** `Notes.keep` and `Notes.delete` do their work under `NonCancellable`, and what is in the field when the page closes is kept by `Notes.keepAfterLeaving` (rows H6 to H8). Its page was not changed.
- **A new screen cannot bring the fault back.** `KeptWritesTest` (`tooling:konsist`) reads what a write is from the code: the statements of `core:database` that change the person's database, and every `suspend` function that reaches one. A ViewModel that reaches one outside `write { }` fails the check. A write that changes no table of the person's database (a file of its own) is not seen by it, and is held by this section alone.
- **Tests:** `ScreenWriteTest` (a write is done though its page closed before it began, and a read is not; a failure is told to the page that stands, and by the shell when it is gone; never twice); `KeptThoughThePageClosedTest` (`app:shared`): the app's own parts with background threads made late on purpose, a press, the page closed in the same breath, and what the device then holds, for each of 31 writes. With pages that wrote with `launch`, 29 of the 31 failed; the two that passed were the note's.

### Version 2. The typed report

**Built, 25 December 2026, to the decisions of the tracking plan's owner** (the analysis agent's review of part 3, the same day). What follows first is the proposal as it was written; "What version 2 built" after it says what was built, decision by decision.

- **Builds:** `AnalyticsEvent.Problem` and its codes (`core/analytics`); the limit; the keeping of a background problem beside the open asks (`core/domain`); the report that is not a crash, through `AnalyticsSink` and `:core:firebase`, wordless; the net of version 1 reports what it catches; the tracking plan's next version, the amendment to ADR 0048, and the two lines of «ما نحفظه عنك».
- **Mends:** E8; K3; point 2 of part 1. It gives every later version its way to record.
- **Tests:** `TrackingPlanTest` in both directions; `problem` has four parameters and no value outside its lists; a thousand of the same report send one, and eleven different ones send ten; nothing is sent or kept with the switch off or for a person who holds a role, and what waited is dropped when the switch is turned off; a planted exception whose message holds a verse's key reaches the sink with no message at any depth (`CrashWordsTest`'s case, for the caught path); the architecture test still finds Firebase in one module.
- **On a real phone, and in the console:** a planted crash and a planted caught problem, each seen arriving in Firebase's console from a release build, with no words in it; the `problem` event seen in the debug view; then the switch turned off and the same two planted again, with nothing arriving. This pays what `STATUS.md` owes since 0.7.0.
- **The tracking plan's owner reads first:** all of part 3.

#### What version 2 built

Each decision of the review, and what was done with it.

| Decision | Built |
|---|---|
| 1. The event `problem` (`kind`, `part`, `status`), without `screen_name` | Built. `AnalyticsEvent.Problem` takes the nine causes (`Cause`), `ProblemPart` (ten codes: `app` in, `usage` out) and `ProblemStatus`, only with `service`. The plan's texts are pasted as written: "In the way", Q14, Q7 without `audio_error`, the three rows of values, and "When a problem is counted" |
| 2. The limit | Built. Once for each different report in a run, no cap. Five reports to Crashlytics in a run; "different" there is the error's class and the first line of code it names. From work not in front, one for each different place until the app is next opened |
| 3. What stays, what goes | Built. `audio_error` is out of the code and the plan. `audio_stop` `error` and `screen_state` stay and are never summed with `problem`; a failed page sends both. `download` `failed`: the plan now says it is a lower bound. **Not built:** keeping a download's failure across the app's end (row C13), which is version 4's; the sentence in the plan names no app version until then |
| 4. The report to Crashlytics | Built: one function (`FirebaseCounting.record`), which takes only `Wordless`; no message at any depth, no suppressed error, no key, no log line, no user id; rule 12's new text; "With a crash report" lists what Crashlytics attaches by itself. The release build keeps the names of error classes and `SourceFile,LineNumberTable`. **Not seen:** the thread's name and the attached events on a real report, which only a phone can show; they are in the list of what is owed |
| 5. «ما نحفظه عنك» | Built: the two lines as decided. K3 is mended with them (an install Firebase could not name stays owed and is asked for again), so `keep_if_off` holds. The owner has not confirmed the lines |
| 6. What must be proven | Every test of "Tests must pin" is written (the table below). What is to be watched on a real phone is **not done** and is owed, word for word, in the pull request and in ADR 0048's amendment |
| 7.1 `part` `usage` out; K2 | Built. Turning the switch off stops the counting before the choice is written; nothing is sent about the switch |
| 7.2 The switch outside the database | Built. `UsageStore` keeps "off" also in the place apart (`KeptApart`: the preferences file `usage` on Android, outside the backup; the user defaults on the iPhone), written first and read first; either place saying "off" is off; a place that cannot be read is off. `kept` is sent only when the switch was read as on from the place apart. Nothing sends `kept` yet |
| 7.3 No `screen_name` | Built |
| 7.4 No cap of ten; the background's reports bounded | Built |
| 7.5 "When it is sent" | Built: sent when a cause's line is shown, or when work behind the pages gives up. A wait sends nothing; a first try that the second mended sends nothing and is reported to nobody; a cancellation is never reported. **One gap, left open on purpose:** a failure that code typed as unexpected is handed to the report where it is made, so work that `tryAgain` mends at its second try would still have had its first failure reported once. Nothing uses `tryAgain` yet; its first user (version 3) closes this |
| 7.6 No words in the phone's log | Built in version 1 (class names only), and held by `ProblemsTest` |
| 7.7 Breadcrumbs, the unreadable kind, the thread's name, suppressed errors | The plan lists the breadcrumbs; the kind is kept readable by the R8 rules; suppressed errors are pinned by `CrashWordsTest` and `FirebaseSinkTest`. The thread's name can only be looked at on a planted report: owed |

**Who sends a `problem` today.** The three pages that say a cause's line: «التنزيلات» (`quran_data` when its list cannot be read, `recitation_download` when its own work fails), a collection (`shelf`), the search (`search`); and the shell's line (`app`). Every other page and every worker sends its own with its version. So the waiting place for the background is built and tested, and nothing writes to it yet.

**What the one place is now.** `Problems` hands a failure nobody foresaw to `ReportedProblems`: a line in the phone's log with the error's class name, and `Analytics.unexpected`, which in a build that counts makes the report without words. A developer's build, a build without the Firebase settings and the iPhone report nothing, as they count nothing.

**The tests of "Tests must pin", and where each is**

| What must be pinned | Where |
|---|---|
| The plan and the code agree in both directions, with `audio_error` gone | `TrackingPlanTest` |
| `problem` built from enums only, no text; `status` only with `service`; not reachable around the limit | `ProblemCountingTest`; the architecture test "a problem is built only by the wrapper, from closed lists" |
| A thousand of one report send one; every different report once; a new run says it again | `ProblemCountingTest` |
| The same place twice is one report; two places in one part are two reports and one event; five at most | `ProblemCountingTest` |
| Switch off, and a role whatever the switch: no event, no report, nothing written to wait | `ProblemCountingTest` |
| Turning the switch off drops what waited | `ProblemCountingTest` |
| Switch unreadable: nothing sent | `UsageStoreTest` (unreadable means off), `UsageSwitchKeptTest` (the real database deleted), `ProblemCountingTest` (`kept` only when read apart) |
| Background: what waits matches the codes and nothing else; said once, in front, never from a worker's run | `ProblemCountingTest`, `UsageCountingTest` |
| A caught error whose message, cause and suppressed error hold a verse's key reaches the sink with none of it | `FirebaseSinkTest`, `CrashWordsTest` |
| A cancelled piece of work sends nothing | `ProblemCountingTest`, `ProblemsTest`, `ScreenNetTest` |
| The same tests on the iPhone | All of the above but `CrashWordsTest`, `TrackingPlanTest`, `UsageSwitchKeptTest` and the architecture tests are shared code, and were compiled for the iPhone; they run there with the weekly check. `CrashWordsTest` is about Android's own crash handler |
| `recordException` has one caller, which takes only the wordless type; no key, log or user id | The architecture test "one function hands crashlytics a caught error, and only a wordless one" |

**Rows mended:** **K3**; **E8** and point 2 of part 1, as far as an error the code caught is now reported, by its kind and its place, to where the owner reads it. **K2** is mended in what it does (the counting stops first), not in what it says.

**Not seen on a phone or in the console:** any of it. Nobody has watched a `problem` or a report arrive.

### Version 3. Listening

**Built in part, 31 December 2026,** once the designer said where the line goes (the answers of 30 December 2026, "A failure in the dock and in the player bar": the second line, for as long as the dock or the bar stays; the button is play; a press on the words opens the sound's page). What follows is the proposal as it was written; this is what was built of it, and what was not.

- **Built:** `PlaybackState.failure` in place of `failed: Boolean` (`SoundFailure`, in `core:model`: no connection, a connection lost, the service with how it answered, the file, gone, not known); `RecitationPlayer` takes the cause from the source's answer and from the engine; `Media3Engine` reads Media3's own error code (`whyOf`), and `AvEngine` tells an error of the connection from the rest; the reader's player bar and the dock stay and say the cause's line, and play goes on from the ayah where the sound stopped, also inside a selection; «الاستماع غير متاح بعد» is gone. Mends B1 to B3 and B5 to B9, and B12 in what is said while it plays.
- **Differs from the proposal:** the button is play, not «أعد المحاولة» (the designer). A connection that fails before any of the recitation was heard is said as no connection, and after as lost: the phone's player cannot tell the two, and the app's player can. A file that cannot be played is said only of one kept on the phone.
- **Tests:** `WhyASoundFailedTest` (one planted failure a row: each answer of the source, the engine at a file's opening and in its middle with each word it may say, what the net takes, play after a failure inside a selection); `Media3PositionTest` (each of Media3's codes); `FailedSoundTest` and `MushafViewModelTest` in the reader; the dock's journey (`DockJourneyTest`) through the running app; the design system's `DockTest` and `PlayerBarTest` for the line itself, whole at every text size.
- **Built after it, the same evening:** a connection that is lost is waited for, five minutes at most, and the recitation goes on by itself (`RecitationPlayer`, `PlaybackState.held`); a damaged file on the phone gives way to the network and is said in its row of «التنزيلات» (B12); a record that does not read is fetched again (B11: mended by itself, where the proposal had it said in the row); the dock has the surah's number where its name cannot be read (A7). The whole of it is in [listening](screens/listening.md), "A sound that fails".
- **Mended by version 1, and nothing more to build:** B4 and B10 (the net under the player's scope ends the recitation as failed), and B15 (a read that fails is reported where it is read, `failureOf`; the recitation ends with the surah). B14 is mended on Android with the wait for a slow file.
- **Not built:** the `problem` of `listen` is still sent by nothing, so `audio_stop` `error` is the only count of a failed sound; B16 is the owner's to decide; the iPhone's engine is compiled and not run.
- **Tests of the waiting:** `HeldForAConnectionTest` (the connection cut in an ayah's middle and before the start, back in time and too late, a phone that slept, a pause, a close, the sleep timer, a damaged file with and without a connection); `RecitationDownloaderTest` (the mark, and the record fetched again); `DockJourneyTest` through the running app.
- **Tried on an emulator,** 31 December 2026, with its Wi-Fi and its mobile data switched off while البقرة was recited:
  - What was fetched already plays on: a cut of eighty-five seconds was not heard at all.
  - Past what was fetched, the bar waited with its ring; with the app behind and the screen off the player's service stayed in front, and the recitation went on within four seconds of the network's return.
  - After five minutes the wait ended with «انقطع الاتصال ، فتوقفت التلاوة.», and nothing began when the network came back later.
  - الفاتحة was downloaded and its file spoiled: it played from the network from the same ayah, and its row said that the file is damaged.
- **Not on a real phone:** nothing of the list below.

- **Mends:** B1 to B12, B14 to B16, A7; B17 with the iPhone's turn.
- **Builds:** `PlaybackState` carries the cause in place of `failed: Boolean`; `Media3Engine` reads Media3's own error code into a cause (and `AvEngine` AVPlayer's); `FunctionRecitationSource.parse` fails as one kind, caught; the reader's player bar and the dock stay with the cause's line and «أعد المحاولة», which plays on from the ayah where the sound stopped; a downloaded surah whose record or file does not read is said so in its row.
- **Tests, one planted failure a row:** in `RecitationPlayerTest`, a source that answers `Offline`, `Remote(429)`, `Remote(503)`, an answer with a field missing, an engine that fails at its opening with each kind of code, an engine that fails in a surah's middle, a next surah that cannot be had, a file that never opens, a kept record that does not read: each ends the recitation once with its own cause, and none ends the process. In `MushafViewModelTest` and the dock's journey test, each cause shows its own line and its button, in the reader and outside it. `RecitationUsageTest`: one `audio_stop` and one `problem` for one failure.
- **On a real phone:** the connection cut in the middle of a surah, by flight mode and by walking out of Wi-Fi, with the screen on, with it off, and with the app behind another; a call; music from another app (all three owed from 0.12.1, `docs/testing/quran.md`); then «أعد المحاولة» heard to go on from the ayah where it stopped.
- **The tracking plan's owner reads first:** that `audio_error` is struck, and how `audio_stop` `error` reads beside `problem`.
- **The owner:** the dock's line.

### Version 4. The Mushaf's pages and the downloads

- **Mends:** C2 to C13, D2 to D6, D8, F4; D9 and C12 with the iPhone's turn.
- **Builds:** the pages' row says what is true (waiting for Wi-Fi, waiting for a connection, no room, some pages left out, held back); `DownloadPolicy.gate` is asked before a run, so a full phone is said; a write that fails is told apart from a connection that fails; a failed surah outlives the process; a refused job is known; a surah withdrawn at its source says so once.
- **Tests:** `PageFontDownloader` and `RecitationDownloader` over a fetcher and a file system that are made to fail: a host that answers 404, 500, a cut in a file's middle, a font with a wrong checksum, a write that throws, a full phone before and during, a part that cannot be opened, a job that is refused; for each, the outcome, the row's words in `DownloadsViewModelTest`, and the notification's words. A process ended after a failure still shows the failure. `DownloadAsksTest`: `failed` is said once.
- **On a real phone:** the first download of the pages with the phone nearly full; a surah downloaded across a lost connection; the notification of each end.
- **The tracking plan's owner reads first:** row C13 and "When a download is counted".

### Version 5. The Quran's data, the reader, the index and the search

- **Mends:** E1 to E7, F1, F2, G1 to G6, A5, A6.
- **Builds:** `SqlQuranReader.position` wrapped as its neighbours are; an install that fails for want of room says `storage`; the reader's opening can be tried again or leads back; a part that cannot be read is said where it stands and never drawn as absent; the reader sends `screen_state`.
- **Tests:** a `QuranStorage` whose install throws for want of room, and one whose driver throws on a read: the index, the reader, the search, «التنزيلات» and the shelf each say their first line with the cause's second; a `QuranReader` that answers `NotFound` for the opening ayah; a search whose second page fails. The whole-Quran search proofs are run and say 0 problems if anything under `core/quran` changes (`CLAUDE.md`).
- **On a real phone:** the app installed on a phone with less room than the database needs.
- **The tracking plan's owner:** only that the reader gains `screen_state`.

### Version 6. What a person keeps

**Built, 31 December 2026,** on the owner's word that day to go on with what is left. The answers to the stage-3 map's points 34 and 35 are engineering's, as they were decided on 25 December (part 2, "What follows for the saved data"); the owner is told of them with the version. What follows this is the proposal as it was written; this is what was built.

- **A newer version's file (A1).** `UserDatabaseFile` refuses it as before and leaves it byte for byte as it is. The app then runs over an empty database in memory, so that nothing that reads at the start fails, and draws one page in the place of everything: the two lines of part 2 with «حدّث». The page looks for the update by itself: first where everyone's version is, and, when nothing newer is there, in the place of the early versions, since the setting that says which the person chose lies in the file that cannot be read. With nothing found it says «لم نجد التحديث بعد ، أعد المحاولة بعد قليل.» In a build a store updates there is no button.
- **A damaged file (A2).** It is set aside, a new file is made, and every row that still reads is brought into it, table by table, past the pages that do not read: a row comes whole or not at all. When every row was read back, nothing is missing: nothing is said, and the damaged file goes. When something could not be read, the person is told once, over the main page: «تلف الملف الذي يحفظ مرجعياتك وإعداداتك.», with what became of it, and that the damaged file is still on the phone. It stays under a dated name. This happens at the opening and also in the middle of a run: the same question is asked again of the new file.
  - **It is deleted in one case: when the person deletes a note.** The damaged file may hold that note's words, nothing can take them out of a file that does not open, and a deleted note's words leave the phone ([the testing page](../testing/README.md)). That promise was given first.
  - **How many rows were brought over is not said,** which part 2 had asked for: "everything that could be read" is what the person can act on.
  - **«ما نحفظه عنك» has no row for it:** it holds nothing that page does not already name, and the sheet says it is there.
- **A full phone (A3, F3, G7, H4, K1).** SQLite's own word that there is no room is the cause `storage` wherever it is met (`AppError.NoRoom`); what only might be that is not taken for it. At the first start the app stops at a page that says so, with «أعد المحاولة». A new collection, in the shelf and in the reader, and a collection's new name stay in their sheet with what was typed and «تعذّر الحفظ. لا مساحة كافية على هاتفك. أفرغ مساحة ، ثم أعد المحاولة.» under the field. Every other write leaves its page as it is, and the shell says the cause over it.
  - **WorkManager is under the net too** (`NetExecutor`). On an emulator whose storage was filled, the app closed by itself: the library writes its own books on a thread of its own, and what it threw there nothing caught. Its executor and its handler for a failed start are now the app's.
  - **Found on the way:** after a write that failed for want of room, SQLDelight's driver went on believing that a transaction was open on that thread: what was written there next was outside any, and no page was told of it. `UserDatabaseDriver` ends a transaction when it ended, however it ended.
- **The shelf's own page says why (H1),** as a collection's did. Which data did not read, the person's or the Quran's, is no longer told apart by a sentence of its own: the person's own file, when it does not read, is mended or has its page before the shelf is ever asked for.
- **A collection that is gone (H3)** closes its page, and «هذه المجموعة لم تعد موجودة.» stands over the page it returns to. Whoever deleted it there is told nothing.
- **A note (H5 to H8):** the row under the field says that the phone is full, when it is; and what a closed page could not keep is said by the shell.
- **A city that is gone (I4):** the row that asks for a city says «مدينتك لم تعد في القائمة ، اختر مدينة أخرى.» until one is chosen, and not only once.
- **The usage switch (K2)** was mended before. Now an empty or mended file's silence is not taken for "on": with no word in the place apart from it, nothing is counted.
- **Tests:** `DamagedFileTest`, `FullPhoneTest` and `KeptSchemaTest` over real files with Android's own SQLite; `WhatIsKeptJourneyTest` through the running app (the newer file, the damaged one, no room at the start and at a press, a collection that is gone); `NetExecutorTest`; the sheets and the pages in `ShelfViewModelTest`, `CollectionViewModelTest`, `NoteViewModelTest`, `MushafViewModelTest`, `NotesTest`, `MoonTest`, `UsageStoreTest`.
- **Not built:** the iPhone. Its driver refuses a newer file without deleting it; what it does with a damaged one is as it was, a newer file has no page there, and a full phone is said as something the app did not expect.
- **Tried on an emulator,** 31 December 2026, with its storage filled to the last byte and its file changed by hand: a note that could not be kept, its words still in the field; the shell's line after it; a start with no room; a damaged page of notes, found when the shelf was opened; a file with nothing left to read; a newer version's file, unchanged byte for byte.
  - **The first start with no room** stood on the splash for some sixteen seconds, and then gave the wrong reason. Each of the app's first questions tried the file again, half a second and more a try; now one try answers all who wait for it. And with no room even for its folder, SQLite says that there is no such file: the app looks at the room left, and says that. The page now comes within three seconds.
- **Not on a real phone:** the two lines of the list below.


- **Mends:** A1 to A3, F3, G7, H1 to H4, K1, K2, I4; and of the note's page (H5 to H8, built after this was written): the cause's own line in the row under the field, so that a full phone is told from the rest, and a last keeping that failed after its page closed said where the person next stands.
- **Builds:** every write to the person's database answers a result; a full phone keeps the sheet and what was typed and says «تعذّر الحفظ»; a database from a newer version has its page, with the update reachable from it; a collection or a city that is gone says so.
- **Before it is built, the owner answers** the stage-3 map's points 34 and 35: what a person is told of a newer version's file, and whether a damaged file is set aside and for how long. *(Decided by engineering; above.)*
- **Tests:** `KeptSchemaTest`'s newer file, now opened by the app's shell: the page and its words, not an end of the process; a driver that refuses every write: each write of the reader, the shelf, the search's history and الإعدادات keeps its sheet and says the line; a damaged file is not deleted without its word; `KeptDataTest` still reads every published version's file whole.
- **On a real phone:** an older published version installed over a newer one's data; a bookmark set with the phone full.
- **The tracking plan's owner:** not needed beyond `problem`.

### Version 7. The Moon and the city

**Built, 31 December 2026,** on the owner's word that evening. What follows is the proposal as it was written; this is what was built.

- **The place** answers one of four things (`LocationAnswer`): here, not allowed, turned off, no place now. Each has its own line in the row «استخدم موقعي التقريبي» ([the Moon](screens/moon.md), "The sheet «مدينتك»"), and a sheet comes before the phone's question. The leave is the one shape every other leave has (`PhonePermission`).
- **A leave changed in the phone's settings is seen on coming back,** for this one, the notifications, the microphone and the network: each is read again whenever the screen comes to the front. Until then a page went on showing what was true when it was opened.
- **A Moon page with no city says so,** and leads back to where one is chosen (I9).
- **Reminders that cannot be shown** are said on the main page, once (I11).
- **The kept reminders** never end the process (I12): the file that does not read is taken away, a reminder that lacks a part is left out, and the rest are said.
- **Tests:** `MoonViewModelTest` (each of the three reasons); `MoonJourneyTest` through the running app (the main page's line said once, taken back, and said again; the sheet before the question); `AndroidRemindersTest` (a file cut in half, of another shape, and a reminder with nothing in it); the pages and the sheet as pictures.
- **Not built:** I7 (a compass that reads wrong) and I8 (a phone whose clock is wrong), which nothing on the phone can tell surely. The answer to the location's question is not counted: the tracking plan has no value for it, and its owner reads that first.
- **Not on a real phone:** the three lines of the list below, and the compass.

- **Mends:** I1 to I3, I5, I9, I11, I12.
- **Builds:** a sheet before the phone's question about the location; after a refusal the truth and «افتح الإعدادات»; location turned off told apart from no place to give; a Moon page that cannot be worked out says why; a reminder that cannot be shown is said on the main page.
- **Tests:** `MoonViewModelTest` over a `LocationProvider` that answers each of the three failures; a kept reminders' file that does not read; a history brought back onto a Moon page with no city.
- **On a real phone:** the location refused once, refused for good, and turned off; a reminder set and notifications then turned off; the compass against a known direction (owed).
- **The tracking plan's owner reads first:** `location` as a value of `permission_answer`'s `permission`.

### Version 8. The app's own update

**Built in part, 31 December 2026:** what the person is told when the file cannot be fetched or Android will not install it. What follows is the proposal as it was written; this is what was built of it, and what was not.

- **Built:** `UpdateFailure` gains `Service` and `Blocked`. `PhoneAppFile.fetch` says how it ended (`Fetched`): the place answered with a refusal or an error (`Service`), more bytes came than were published (`NotTheFile`), or a write failed on a phone with room (`NotWritten`); a read that fails and a write that fails are each caught where they happen. `AndroidInstaller` tells Android's "blocked" from a person's no (`InstallEnd.Blocked`), and a file Android will not put in the app's place is kept. Mends J5, J6, J8, J12 and J14.
- **Differs from the proposal:**
  - A write that fails on a phone that has room is said as «حدث خلل لم نتوقعه.», not as no room: the phone is not full, and saying so would be untrue.
  - An install the phone blocked has «ثبّت» for its button, on the main page's line, the row, the required update's page and the notification. Part 2 gives a refused leave «افتح الإعدادات», and here there is no one settings page to open: what blocked it may be a device's policy or a service that checks app files. «أعد المحاولة» would fetch nothing and is not offered.
  - A part the place cannot go on from is mended without a word (part 2, "Solve it first"): it is deleted and the file is asked for whole, once.
- **Tests:** `PhoneAppFileTest` (a place that answers 403, 404, 429, 500 or 503, with what was here kept and gone on from afterwards; a part that does not fit; a place that refuses even the whole file, asked twice and no more; more bytes than were published; a write that fails with room and without); `SelfUpdatesTest` (each end of a fetch as its own cause; a blocked install said, installed again from, and never fetched for; a refused file kept); `AndroidInstallerTest` (each of Android's answers); `UpdateNotificationsTest` (the words, and «ثبّت» on a blocked install); `UpdateJourneyTest` through the running app (the main page's line, the row in الإعدادات and the required update's page).
- **Built the same evening:** J2 (`FeedAnswer`: the version, no connection, or not the file; `CheckOutcome.Unwell`), in الإعدادات and on the page of a newer version's file; and J13 (`InstallEnd.NotHandedOver`). `HttpReleaseFeedTest`, `SelfUpdatesTest`, `AndroidInstallerTest`, `SettingsViewModelTest`. A network that answers every address with its own page (a hotel's Wi-Fi before its sign-in) is said as the service's silence too: from the phone the two look the same.
- **Not built:** J3 and J10 beyond what version 1 mended; J9's three checks told apart for the owner; J17; and the `problem` of `update`, which is still sent by nothing (the tracking plan's owner reads it first).
- **Not on a real phone, and not on the emulator:** none of these ends was produced on a device. The published place does not refuse its files, and nothing on the emulator blocks an install.

- **Mends:** J2, J3, J5, J6, J8 to J10, J12 to J14, J17.
- **Builds:** `UpdateFailure` gains the causes it lacks (the place refused; Android will not take the file; the phone's rules stopped it); the check tells "could not be reached" from "answered what is no file"; a write's failure is known, not guessed; a failed check is reported with which check failed.
- **Tests:** `core:update`'s cycle over ports that are made to fail, one for each row: a feed that answers 404, 500, a file with a field missing, 17 KB; an app file that answers 404, a range refused, too many bytes; a memory that cannot write; an installer that answers each of Android's statuses. The whole cycle is run end to end on the emulator before release, as the testing page asks.
- **On a real phone:** an update with flight mode turned on in its middle; with the phone nearly full; the leave to install refused.
- **The tracking plan's owner:** not needed beyond `problem`; the plan removed its `update_*` events and none returns.

### Version 9. حسابي and الإعدادات

**Built, 31 December 2026,** but for the count: the sheet before the first download's question (C10; «نُريك أين وصل التنزيل», «نحتاج إذن الإشعارات لتراه بعد إغلاق التطبيق. والتنزيل بدأ ، ولا ينتظر جوابك.», «اسمح», «ليس الآن»), asked once. J16 was mended before, with the switch «تحديثات البيت». `DownloadsLeaveTest`. **Not built:** `permission_answer`: what the phone's own question was answered cannot be read from Android today (the tracking plan, "Still owed"), and counting the sheet alone would say half. The failures of sign-in and of the account's pages came with those pages (stage 5).

- **Mends:** C10 and J16 (the leave to notify, asked and answered as I10 does); `permission_answer` sent wherever a leave is asked, which the plan already owes. With stage 5: the failures of sign-in, «رأيك», «أسئلتي» and «احذف حسابي», each written as rows here before its page is built.
- **Tests:** a planted refusal at each step (`sheet`, `system`); the page's row after it.
- **On a real phone:** notifications refused at the first download and at the first «حدّث».
- **The tracking plan's owner:** not needed; the event is in the plan.

### Version 10. The radio and the live, as they land

- **Mends:** L2, with stage 4's version that lets the radio play; the live's own states with stage 5, in the design's own words (L3).
- **Tests:** `RadioPlayerTest`: an engine that gives up in a surah's middle, a station that cannot be had with and without a connection, a clock an hour wrong before and after the function's first answer. The live follows [testing/live.md](../testing/live.md).
- **On a real phone:** the radio across a lost connection; two phones side by side after it returns.
- **The tracking plan's owner reads first:** `radio_stop` `error` beside `problem`.

### Which versions wait for a reader

| Version | The tracking plan's owner | The owner |
|---|---|---|
| 1 | | The proposed lines |
| 2 | All of part 3, before anything is built | The two lines of «ما نحفظه عنك» |
| 3 | `audio_error` struck | The dock's line |
| 4 | "When a download is counted" (C13) | |
| 5 | The reader's `screen_state` | |
| 6 | | None: points 34 and 35 were decided by engineering, and version 6 is built |
| 7 | `location` in `permission_answer` | |
| 8, 9 | | |
| 10 | `radio_stop` `error` | |
