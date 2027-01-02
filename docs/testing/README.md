# Testing strategy

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../face/ayah-015-009-dark.webp">
  <img src="../face/ayah-015-009.webp" alt="سورة الحجر ، الآية ٩">
</picture>

What is tested here is our own work: that no letter is shown wrong by it, and no ayah out of its place.

البيت is used to read the Quran and to listen to it with other people. A wrong word, a verse shown that is not the one recited, a microphone that opens when it must not, or a lost note each cost a person's trust. This page names the parts where a mistake is not acceptable, and how each is proven before it ships.

- [The Quran: reader and listening](quran.md)
- [The search](search.md)
- [Automatic verse tracking](verse-tracking.md)
- [The live](live.md)
- [The reciters' times and files](recitation.md)
- [A clip of ayahs](clips.md)
- [The quality bar for every screen](../guides/quality-bar.md)

## The rules

1. **A bug becomes a test first.** It is reproduced in the lowest layer that can show it, then fixed. The PR names the test.
2. **Check what the person perceives, not what the code believes.** Compare timings with the sound, lay the pages out, record what a listener's device hears.
3. **Prove over everything where everything is finite.** The Quran has 6,236 ayahs and 604 pages: test them all, not a sample.
4. **Test it as it is used.** Drive the real screen over the real data, on a device, before saying done.
5. **A bar is a number.** It is set from a first measured run and is never loosened without an ADR.

## The critical parts

| Part | What must never happen | How it is proven | Where |
|---|---|---|---|
| The Quran's text | A wrong, cut or retyped verse | Every quote and highlight is placed by word range and checked at build time | `core:quran` tests |
| The page | A word that overlaps, a line outside the page, a page unlike the printed one | All 604 pages laid out by the real reader on five screens at three text sizes, with and without the player, in the pages' own fonts and the fallback; the faults it has found stay listed until mended; screenshots | [quran.md](quran.md#the-page-check) |
| Search | A missed ayah, one that does not belong, or a wrong highlight | Two builders compared over the whole Quran, with 0 problems | [search.md](search.md) |
| Listening | The lit ayah drifting from the voice | Timings checked against the audio itself, and for the reciters with a table, every bound of every ayah held to the sound twice | `tooling/recitation-check`; [recitation.md](recitation.md) |
| The radio | Two people hearing different moments | A station's place is arithmetic over three things it is given: its table of lengths, the moment its loop began, and a moment in time. That arithmetic is tested by property over many made-up tables and moments, and over the reciter's real timings. Where the three come from is ADR 0052's: the table is in the app, made at build time from the reciter's timings by the ADR's rule (a surah is on air from its file's beginning to its last ayah's end), and a test holds the app's table to those timings surah by surah, with the loop's whole length to the millisecond (91,497,314 ms); the loop began at one fixed moment, 1 January 2026, 00:00 UTC; and the moment is the phone's clock, corrected by the time of the `recitation` function's answers and held against a clock that does not jump, nor stop while the phone sleeps. The corrected clock is tested with a steady clock the test moves: an answer corrects it; the phone's clock changed afterwards does not move it; with no answer it is the phone's clock as it is; two phones an hour apart, taught by the same answer, agree within the answer's one second, and their players are then at the same millisecond of the same surah; a time before 2026 or from 2100 on is ignored. A station's player is tested over a made-up engine whose sound runs with the test's clock: two players started at different moments are at the same millisecond of the same surah; a file that opens late is joined where the air is by then; a surah's end, the loop's end, a stop and a new start, a sound behind or ahead of the air, a failed source and a lost connection; and, over the reciter's real lengths, fifteen changes in a row with the loop's end among them, checked second by second. Eighteen faults planted in the player, one at a time, were each caught by a test, and with the versions that made it play (25 December 2026) six more, across the table, the clock, the pages and the dock. A listening is counted once at its start and once at its end, with only sound counted as sounding and a file that fails said as such (`RadioListeningTest`); its own sleep timer stops it at the end of the ayah on air; and the ayah on air is worked out for the one control that opens the Mushaf there. In the real shell, over the app's own table and loop, a journey plays the radio from the main page on, stops it, plays it again, and opens the Mushaf at the ayah the test's clock puts on air (`RadioJourneyTest`); the dock is walked over every page of the app for each sound (`DockJourneyTest`). That the radio and a recitation never sound together is tested with both players over one engine, in each order (`OneSoundTest`, and `RadioTest` in `core:domain` with the counts). Not yet tried: two phones against each other on real sound, and how far a real engine's first sound falls behind the air (the stage's proof) | `core:audio` tests (`RadioScheduleTest`, `RadioRealTableTest`, `OnAirStationsTest`, `RadioPlayerTest`, `RadioListeningTest`, `RadioRealStationTest`, `OneSoundTest`, `ServerTimeTest`), `CorrectedClockTest` in `core:common`, `RadioTest` in `core:domain`, `RadioJourneyTest` and `DockJourneyTest` in `app:shared` |
| Verse tracking | Listeners shown an ayah the reciter is not reading | Six layers, from a word-by-word proof to rehearsals | [verse-tracking.md](verse-tracking.md) |
| A clip of ayahs | A word missing, cut or lit when another is heard; an ayah cut in the middle of a voice; a film that stands still | The table of times against every word of the Quran; every ayah set in every shape; each picture of a film read back as it is made, and films measured on an emulator | [clips.md](clips.md) |
| The live's rules | A voice heard during the recitation; a role taken without being given | Rules tested for every sequence, then attacked from outside | [live.md](live.md) |
| Privacy | A recording, a kept message, a name beside a question, usage data sent after the person turned it off or about what they read | Checks on the service, the logs and the network | [live.md](live.md), [verse-tracking.md](verse-tracking.md) |
| Roles and opened features | A role held without being given; a closed part shown to someone it is not open for; an open part lost because the network went | Rule tests on the service; the access list tested closed, open for one, open for all, and offline | [live.md](live.md), ADR 0040 |
| A person's own shelf | A lost bookmark, note or collection; a note's words left on the phone after it was deleted; words typed and not kept | Every schema a published version made is kept in the tree and never altered; each is made into a real file with a person's rows, opened by today's app and read back through today's repositories, after an update, after a killed process and after a kill in the middle of a migration; a file from a newer version is refused, left as it is and said; a damaged file is read back and set aside; a write with no room is refused whole and said; a deleted note's words are looked for in the bytes of the database's files, in every way SQLite keeps a journal; a note being typed is walked through a turned phone and a killed app | [Changing what the app keeps](#changing-what-the-app-keeps); `KeptSchemaTest`, `ErasingTest`, `DamagedFileTest` and `FullPhoneTest` in `core:database`, `KeptDataTest` in `core:data`, `KeptValuesTest` in `core:domain`, `NotesJourneyTest`, `NotesKilledJourneyTest` and `WhatIsKeptJourneyTest` in `app:shared` |
| The app's own update | A file we did not sign installed; a broken version left running; an update that cannot finish; an early version offered to a person who did not choose it, or kept on offer after they left | The file's checksum and its signer checked before it is offered; a required update that cannot be passed; the two places tested in every order of answers; the whole cycle run end to end on the emulator before each release | ADR 0041; `core:update` tests (the cycle, the file, the signer, the installer, the background check, the notification in each state and the download behind its button), `UpdateJourneyTest` in `app:shared`, `check…StoreRules` on every `play` build, and the trial of each candidate on the emulator before it is promoted ([the release guide](../guides/release.md)) |
| The store's version | It holds what it must not: an updater, the live, a sign-in; it asks a phone for more than Google was told; it takes the place of GitHub's and loses what a person kept, or takes the live from an early version | What the build is made of, its permissions one by one, its number between the two on GitHub and its signer are checked as the file is made; the file itself is served to an emulator as the store would, over the version everyone has | ADR 0061; `check…StoreRules` on every `play` build, `tooling/store/build.sh` and `tooling/store/trial.sh` for each file that is uploaded ([its guide](../guides/google-play.md)), `StoreCopyTest` and `PrivacyPageRowTest` in `feature:account` |
| Secrets | A key in the repository or the app | Secret scanning on push; a search of the built app | CI, release checks |

## The net, and a failure a test expects

Since 25 December 2026 ([errors.md](../specs/errors.md), version 1) an exception that nothing caught no longer closes the app. It stops in a net: under every screen's work (`ScreenViewModel.launch`, the only way a ViewModel starts work; Konsist holds that `viewModelScope` is used nowhere else), under the shell's own work, and under the scopes of the recitation's player, the radio's player and the app's own update. What the net takes is handed to one place (`Problems` in `core:common`), which writes a line in the phone's log under the tag `albayt` with the kind of error and never its words, and the work's owner says that it failed: a screen in its own state, a player or the update in theirs.

That must never hide a fault from a test. So:

- **The net is spread by the running app, never by a test.** `initKoin` spreads it; a test starts Koin by itself, or builds a ViewModel by hand, and has no net. In a test an exception that nothing caught fails the test exactly as it did before the net existed. `ScreenNetTest` holds this: a test whose ViewModel throws fails with that fault.
- **A test that plants a failure on purpose says so** with `expectingFailure { failures -> … }` (`core:testing`). Inside it the net is spread as in the running app, and what it takes is in `failures.seen`. The planted work must run to its end inside the block. The claim is checked: if nothing reached the net, the test fails. A test of what the net does when it has nothing to hand on (the app mended the failure by itself) spreads it with `underTheNet { … }`, which claims nothing.
- **Nothing the net takes is silent.** A failure in a ViewModel that has no words of its own for it is said by the app's shell, in a line over the page in front; one in a ViewModel that says its own shows no second line. `ScreenNetTest` holds the hand-over, and `UnansweredLineJourneyTest` walks both in the real shell: a press in الإعدادات whose work throws shows «حدث خلل لم نتوقعه.» once, a second failure takes the line's place, and the line goes by itself; a search that fails shows only the search's own words.
- **A try the app mended is no problem.** Where a caller says its work may be done twice, a first failure that the second try mends is handed to nobody, said nowhere and counted nowhere (`ProblemsTest`, `ScreenNetTest`, `DownloadsViewModelTest`).
- **What the net never holds back,** each with its test (`ProblemsTest`, `ScreenNetTest`): a cancellation, so a cancelled job stays cancelled and is neither said nor tried again; and what is not an `Exception` (a failed assertion, the phone out of memory), which goes on to where it went before.
- **A cause is never guessed, and the words are one set.** `CauseTest` holds that each kind of failure has exactly one of the nine causes, with no `else`. `ProblemWordsTest` reads the app's own resources: each cause has its line and its button in each of the three forms a failure is shown in (being solved by the app, the person's to solve, not solvable from this page), letter for letter as the owner accepted them, in every language the app has.
- **Trying again by itself is tested on the test's own clock** (`SolvingTest`): how many tries, how long each wait, the causes it gives up on at once, a service never asked sooner than its refusal allows, and work done again with no press when the connection is back.
- **Problems are counted as the tracking plan says** ("When a problem is counted"), and each of its sentences has its test in `ProblemCountingTest`: the three codes and no other parameter; once for each different report in a run, with no cap; the report without words once for each place and five in a run; nothing sent, reported or kept with the switch off or for a person who holds a role; what waits from behind the pages is codes, said once at the next opening and never from a worker's run. `FirebaseSinkTest` and `CrashWordsTest` hold that a caught error reaches crash reporting with none of its words, its causes' or a suppressed error's; the architecture tests hold that one function hands Crashlytics such an error and that a `problem` cannot be built outside the wrapper. `UsageStoreTest` and `UsageSwitchKeptTest` hold that a person who turned counting off stays off when their database is lost.
- **When a count of tests is compared across a change to the net,** the number of tests and of failures on main and on the branch are both said in the PR: a test that began to pass because an exception was hidden would show there.

## When each check runs

Three rhythms (ADR 0043, [the working rhythm](../guides/working-rhythm.md)): every change passes the checks that protect the app people have today (`tooling/check/change.sh`); every version passes them again on its tagged commit and is tried before it becomes the newest; the iPhone side runs weekly (`tooling/check/weekly.sh`). In the table below, "every change" means the first of these.

**The check reads the results itself** (24 December 2026). When every module's tests run together, a test that fails does not fail its own task, and its kept result can be reused later with the failure inside while the build says BUILD SUCCESSFUL. So `tooling/check/change.sh` and `weekly.sh` end by reading every result file (`tooling/check/failed-tests.sh`) and fail on any failure, whatever Gradle said. A one-off failure is cleared only by running that module's tests again for real inside the check itself (`tooling/check/change.sh --no-format :<module>:testAndroidHostTest --rerun`); run alone, the task's new result does not replace the one the whole check keeps.

## The layers

| Layer | What it covers | When |
|---|---|---|
| Unit and property | Rules with no screen and no network: the engines, the live's rules, tracking rules, the radio's schedule | Every change |
| Whole-Quran proofs | Search, word alignment, page layout | Every change to what they cover |
| ViewModel | Every interaction of a screen | Every change |
| Compose UI | Real taps on real components, read from the semantics tree | Every UI change |
| Journeys | The real app over the real data, used as a person uses it | Every change |
| Screenshots | On Android: light and dark, 100/130/200% text, 320 and 390 dp. On the iPhone: each state once, light at 100%, and the design system's parts also dark at 200% ([why](../guides/working-rhythm.md#pictures-in-the-repository)). On Android, a page whose layout answers to the shape of the screen is also drawn whole, in its column: a phone on its side (800 by 360, at the three text sizes) and a tablet upright (800 by 1140). An Android picture must match its kept one in every pixel on the Mac where the pictures are recorded; on another machine, and for the iPhone pictures, up to 0.5% of its pixels may differ, since thin strokes are drawn a little differently there | Android with every visual change, iPhone weekly; new baselines only when reviewed |
| From outside | The service and the voice server tried by a client that breaks the rules | Every change to the live |
| On devices | The new thing on the emulator as a person uses it, and the update's trial; then real phones: one flagship, one mid-range Android, one iPhone | The emulator with every version; real phones before each stage is called done |
| Load and time | A full, long live; a long recitation | Before rehearsals and before release |
| Rehearsals | Real people, with a checklist | Before the live ships |

- **A journey's wait lets the app go on.** In a journey the app's main thread turns only when the test turns it. A wait for something on the screen turns it by reading the screen; a wait for anything else (a player's state, what was counted, what is kept) goes through the journeys' shared `until` (`app/shared/src/androidHostTest/kotlin/app/albayt/app/shared/Waits.kt`), never through Compose's `waitUntil` alone, which turns nothing: work that comes back from another thread after the last look at the screen would then never run, and the wait would run out on a busy machine however long it is.

## How the device tests are run

| What | Command | Needs |
|---|---|---|
| Speed tests | `./gradlew :tooling:benchmark:connectedBenchmarkAndroidTest` | A phone, with the app's `benchmark` build. On an emulator add `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR`; those numbers only show that the tests run |
| Scripted flows | `./gradlew :app:android:installDirectDebug`, then `tooling/flows/run.sh` | A phone or an emulator, and Maestro. An emulator is started with `-no-audio`: `run.sh` runs on no other, and on none that holds this Mac's microphone or speaker (`tooling/flows/quiet.sh`) |

- A bar is read only from a real phone, in the middle of the range, with the release build.
- Each stage adds the measurements and the flows of its own screens; a flow that follows a screen is rewritten when that screen is.
- The two-device setup for a reciter and a listener is built with the live's first trial (plan, stage 5).

## Speed on the developer's machine

Three tests time the app on the machine that runs the check, with every change. They guard against a change that quietly makes something slower or heavier. None is a phone's bar: a phone's is read from a phone.

- **`SearchSpeedTest`** (`app:shared`): a search's first page of results ([search.md](search.md), "Speed").
- **`ArrivingPageSpeedTest`** (`app:shared`): **the arriving page,** what a page costs as it takes the place of another ([screens.md](../specs/screens.md), "One page gives way to the next").
  - **What it does.** The real shell over the real Quran, with the clock held. A page is asked for, and the frames are then run one by one until the page is there and nothing changes any more: the main page → قُرآن's index, back to the main page, the index → the search, the index → the reader at a page, the main page → the Moon page, the main page → حسابي, حسابي → الإعدادات. Each is walked three times unread and ten times read.
  - **What it reads, frame by frame:** how long the main thread worked; whether the screen was composed again; how many statements SQLite ran, in the Quran's database and the person's own; how many resource files were read. And once per arrival, what drawing the arrived page costs when its drawing commands are only listed.
  - **Held on every machine:** in how many frames an arrival is composed, and how many statements it runs (arriving at the index, the main page and حسابي runs none).
  - **Held on the machine it was measured on** (a Mac with Apple's chip): the fastest of the ten runs, at about four times what it took there on 25 December 2026 while the machine was busy with other work. A run is slowed by whatever else the machine does and never made faster.
  - **With the Mushaf's own fonts** (`SURAH_NAMES_WOFF` naming the surah-names font and `QPC_WOFF_DIR` the pages' folder, neither ever in the repository) it times the arrivals as most people have them, and prints them; the check has no surah-names font, so those are held to no bar.
  - **What it cannot say:**
    - **Whether a phone drops a frame.** A frame here is composing, measuring and laying out on a JVM. Nothing is drawn to a screen and no graphics processor works; the machine is several times faster than a phone; and the motion's own cost (two pages, each fading in its own layer) is not in it at all.
    - **Fonts read from files** are not counted: Android's font code gives no place to count from. The one such fault found (below, in screens.md) was found by sampling the main thread's stack during the heavy frames.
    - **The statements** are counted from inside the test's own Android, which a phone does not allow.
  - **On a phone,** the same arrivals are read from the phone's own frame times, with the release build (`adb shell dumpsys gfxinfo <package> framestats`, or the benchmark's frame timing), which also say which frame of a change was late.

- **`MoonPicturesTest`** (`core:designsystem`): **what a moon costs** ([screens.md](../specs/screens.md), "The Moon page").
  - **What it prints,** the fastest of twenty: the small pictures a month's thirty moons are first drawn from, which is all the main thread ever pays for a moon; and shading a picture at the head's size, a night's, the Moon page's, and the Moon page's on the densest screen, which is done off the main thread. On 25 December 2026: 0.16 ms for the thirty; 0.06, 0.04, 0.82 and 1.46 ms for the four pictures.
  - **Held on the machine it was measured on:** the thirty in under 1 ms.
  - **Held on every machine:** what is kept stays under its bound of 4 MB; a picture that arrives draws the moon again and composes nothing; a moon's first frame is its small picture and never empty.
  - **What it cannot say:** a phone's times, which are several times these; and what drawing the kept picture costs a phone's graphics processor.

## Changing what the app keeps

A phone that has the app holds a file a published version made: `user.db`, with the shelf (bookmarks, collections, notes), the place in the Mushaf, the recent searches and the small settings. The next version does not get a new file. It opens that one, and everything in it must still be there. Every version that was ever published counts, the early versions too (owner, 24 December 2026).

**What is kept in the tree.** `core/database/src/commonMain/sqldelight/databases/` holds every schema a published version made, written by SQLDelight from that version's own sources and never by hand. A file is named by the schema's version; a folder holds a second form of the same version.

| File | Made by | What it is |
|---|---|---|
| `1.db` | v0.1.0 to v0.8.0 | Schema version 1: `collection`, `collection_verse` and its index, `preference`, `reading_position`, `recent_page`, `reading_time`, `search_history` |
| `as-v0.9.0-made-it/1.db` | v0.9.0, v0.10.0 | The same tables, columns, defaults and index. One comment inside `reading_position` was reworded, and SQLite keeps a table's comments, so both forms are on phones |
| `2.db` | the version that brings notes (25 December 2026) | Schema version 2: version 1 and the table `note`, a person's notes, with its key's own index |
| `3.db` | the version that brings a study's words (1 January 2027) | Schema version 3: version 2 and the table `study_word`, the words of a study, their order, and where each walk stopped |
| `4.db` | the version that brings findings (2 January 2027) | Schema version 4: version 3 and eight tables for what a person makes of a study: `study_question`, `study_tie`, `study_section`, `section_ayah`, `finding`, `finding_ayah`, `finding_wording`, and `root_note` |

Versions 0.1.0 to 0.12.1 all made schema version 1: none of them changed a table, a column, an index or a default. A phone that was updated holds the form its first version made.

**The migrations**

| File | Carries | What it does to what is kept |
|---|---|---|
| `migrations/1.sqm` | 1 to 2 | Adds the empty table `note`. No row of any other table is moved or changed. The old column `collection_verse.note` stays, unused: a column is not dropped |
| `migrations/2.sqm` | 2 to 3 | Adds the empty table `study_word`. A collection is a study from then on, in the same row with the same id: no row of any table is moved or changed |
| `migrations/3.sqm` | 3 to 4 | Adds the eight empty tables. No row of any other table is moved or changed |

Each table is made with the same words by its migration and by its `.sq` file (`Notes.sq`, `StudyWords.sq`, `StudyParts.sq`, `Findings.sq`, `RootNotes.sq`), with no comment inside them, so a phone that was updated and one that began with this version hold one form of the schema (`KeptSchemaTest`).

**What guards it**, with every change:

- `verifyCommonMainUserDatabaseMigration`, part of `check`: SQLDelight carries each kept schema forward by the migrations and compares the result with what the `.sq` files describe.
- `KeptSchemaTest` (`core:database`): each kept file is opened by the app's own driver, over a real file with Android's SQLite, and must end with today's tables; the kept files are the ones in its register, unchanged byte for byte; every version of the schema has its kept file; a database already at today's schema opens with not a byte written; a file from a newer version is refused. It also tries its own comparison on seventeen kinds of change, so that it is known to see each.
- `KeptDataTest` (`core:data`): each kept schema becomes a phone's file under the app's own name, with a person's rows in every table as the published versions wrote them. The app is wired as it is today and every row is read back through today's repositories: at once, after more is kept, after the process is killed with nothing closed, and after a kill in the middle of a write. A row marked deleted by the old design stays hidden and stays in the file.
  - **Migration 1:** a phone at schema 1, in each of its two kept forms, opens with every old row as it was, row for row, an empty table of notes and the file marked as schema 2; a note written from then on is kept through a kill. A phone at schema 2 has its notes.
  - **A kill in the middle of the migration:** the app's own opening of a schema 1 file is stopped where the table of notes is made and the file is not yet marked, with its journal beside the file as a phone keeps one. The next start finds that disk, and opens with every row as it was, the file whole (`integrity_check`), and the migration done.
  - **A deleted note:** written, changed and deleted through today's repositories, its words are then looked for in the bytes of every file of the database, and are in none; nor after the next start.
- `ErasingTest` (`core:database`): what makes a deleted note's words leave the files ("A deleted note leaves the file", below), over a real file in every journal SQLite has.
- `KeptValuesTest` (`core:domain`): the words a setting was kept as are still read as the same choice.

**To change a table, a column, an index or a default:**

1. Write the change as a migration, `core/database/src/commonMain/sqldelight/migrations/<n>.sqm`, where `n` is the version it leaves (the first is `1.sqm`). It carries every row forward. A table that holds a person's things is never dropped and made again.
2. Change the `.sq` file to describe the same result, with the columns in the order the migration leaves them.
3. Keep the new schema: `./gradlew :core:database:generateCommonMainUserDatabaseSchema` writes `databases/<n+1>.db`. Commit it and add its line to the register in `KeptSchemaTest`. A file that is already there is never edited, regenerated or removed.
4. In `KeptDataTest`, say what each old row becomes after the migration, and give the new table or column its rows.
5. Run the check. The pull request says which kept schemas it was tested from.

Editing a table in a `.sq` file alone fails the build (`verifyCommonMainUserDatabaseMigration`) and fails `KeptSchemaTest`, whose message gives these steps. A query added or changed in a `.sq` file is not a change of schema and needs none of this. A comment inside a `CREATE TABLE` is best left as it is: SQLite keeps it in the file, so a reworded one makes one more form of the same schema on new phones.

**A deleted note leaves the file** (25 December 2026; the stage-3 map, point 15). A note is a person's own words, so deleting one is not hiding it.

- **The row is deleted,** not marked. There is no flag on a note.
- **What SQLite does by itself.** It takes the row out of its table and lists the room it had as free. The bytes stay where they were, on the page or on a page set free, until something is written over them. And the pages as they were before the change stand beside the file for a while: in the change's journal, which is cut at each commit on Android as it is shipped (`TRUNCATE`) and kept after it where a phone's maker chose so (`PERSIST`), or in a log of recent writes (`-wal`) until that log is next reset.
- **What the app asks for** (`Erasing` in `core:database`), in the transaction that deletes a note or changes its words:
  - `secure_delete`: what a row leaves is overwritten with zeros, on its page and on any page it sets free. Android's own SQLite does this by default (the test's does, and says so); the app asks all the same, each time, and is tested from a SQLite that does not.
  - `journal_size_limit = 0`: a journal kept after a commit is cut to nothing at that commit.
  - After a delete, outside the transaction, `wal_checkpoint(TRUNCATE)`: a log of writes is written into the file and cut to nothing.
- **A `VACUUM` is not used.** It writes the whole database anew and needs as much free room again; and what it leaves behind is a file the phone no longer lists, not bytes written over.
- **What it costs.** The pages a deleted note sets free are written with zeros, where they would only have been listed as free: a page or two. One writing of the log into the file and one sync, at the moment a note is deleted. From then on, on that connection, a kept journal is cut at each commit, which is what Android's own setting does anyway.
- **Proven** by reading the bytes of every file SQLite keeps for the database (`ErasingTest`), in each of its six journals and as the app's own driver opens it: the words of a note that was written, changed and deleted are in none of them. The same reading first finds them where nothing erases them, so that finding none means something. `KeptDataTest` reads the same through the app's own wiring.
- **Out of reach:** what the phone's storage does with a block that a file no longer uses; and a copy of the file in the phone's own backup, until its next backup.
- **Words taken out of a note that is kept** leave the file at once, and may stay in a log of writes until that log is next reset. Only a delete empties it.
- **Not proven:** on a phone (which journal a given phone keeps was read in Android's sources, not looked at on one), and on the iPhone, where the same statements are asked through the same code and no test reads a file.

**A value kept in a new form is the same kind of change**, though no table changes: a setting's key, the word a choice is kept as (the name of an `enum` is such a word), the form of a recent search. A phone holds the old form. Either the app goes on reading it, or a migration rewrites it; and the old form joins the rows of `KeptDataTest` and `KeptValuesTest`.

**A file from a newer version** (an older version put back over a newer one, or a newer version's backup restored) is refused: `NewerUserDatabaseException`, before anything is read, and the file is left as it is for the newer version to read again. Since 31 December 2026 the app then has one page, which says so and leads to the update ([errors.md](../specs/errors.md), version 6).

**A damaged file** is set aside, and every row that still reads is brought into a new one. `DamagedFileTest` overwrites a page in the middle of a file with a thousand notes, at the opening and in the middle of a run: the notes on both sides of it come back whole, a note deleted since does not, and a file that was read back whole is not spoken of. `FullPhoneTest` tells SQLite that its file may not grow: the write is refused whole, no transaction is left behind, and with room again the same write is kept and the pages are told. `WhatIsKeptJourneyTest` walks all of it through the running app.

**Not proven yet**

- The iPhone's driver. The schema and the migrations are the same code, and its driver also refuses a newer file without deleting it (read in its source, SQLiter 1.3.3), but no test opens a kept file on an iPhone.
- A kill in the very middle of a migration's commit. Android runs a migration inside one transaction; `KeptDataTest` kills it before the commit, with the journal on the disk. A kill between the commit's own writes is SQLite's to mend from its journal, and is not made here: it needs a phone, or a file system that can be stopped between two writes.
- A phone whose storage is truly failing, or truly full. Both are made here by hand: a page of the file overwritten, and SQLite told that there is no more room.

## Outside the app

The widgets and the icon's shortcuts ([their page](../specs/screens/outside.md), [ADR 0065](../adr/0065-widgets-in-the-apps-own-letters.md), [ADR 0066](../adr/0066-each-widget-is-as-its-person-wants-it.md)). The stage's gate is that each opens the right place.

| What | Where | How |
|---|---|---|
| Each widget's look in seven rooms: light, dark, the largest text, each ground and its words' contrast, a clear ground, an older phone; read from the right; colours held to the palettes; every part's words and every door's press | `WidgetPicturesTest` (`:core:designsystem`) | the views as a home screen lays them out, exact to the pixel |
| What each widget says, that it says it anew when that changes, the one moment each waits for, a widget nobody placed, a press on a dial left behind, each widget's own choice kept, forgotten and carried over | `HomeWidgetsTest` (`:app:shared`) | the app's own graph, Quran and sky; Robolectric's home screen and alarms |
| A widget's settings: what each offers, what a press chooses, the least phone at twice the text, and as a screen reader meets it | `WidgetSettingsTest` (`:app:shared`) | the page itself, in Compose |
| Each door and each shortcut: its place, the pages behind it, its count without a word of what was read | `WidgetDoorsTest`, `AskedFromOutsideTest` | the shell's own entry |
| The day of a search | `LastSearchesTest` (`:core:domain`) | a clock across midnight |

**By hand on the emulator, for a change to them:** every door from the home screen; the dial with the app closed (`adb shell am kill app.albayt`), and with no network; dark mode; `font_scale` 1.8; each widget resized; each choice of its settings, by the gear and by a long press; a city chosen; the clock moved a day on (`adb shell cmd alarm set-time`).

## The daily reading

«تلاوة اليوم» (ADR 0062; [its page](../specs/screens/daily-reading.md)) keeps a person's place in the Quran and wakes them for it, so its rules and its alarm are tested as the critical parts are.

| What | Where | How |
|---|---|---|
| The rules: the sun's times and the fixed ones, a page counted, a hizb finished by a turn and by its button, the sixtieth then the first, the marks of a day and the hizb each names, what comes next today and tomorrow, the recitation a reading belongs to, a finished hizb said once, the alarm's ten minutes, a month of calls each with the time it ends at, a call taken off once its hizb is read | `DailyReadingTest` (`:core:domain`) | over a made-up Mushaf, a made-up sun and a clock the test holds |
| What a later version reads of what this one kept | `KeptValuesTest` (`:core:domain`) | the `daily.*` values as 0.24.1 writes them, and every stored word of a choice |
| The alarm on Android: set as the phone's alarm, exact or not by its leave, the ring, «بعد عشر دقائق» and an alarm that has none, the quiet after five minutes at its minute, late by more than fifteen, set again after a restart, the kind made before the first ring and its page in the phone's settings | `AndroidAlarmsTest` (`:core:platform`) | Robolectric's alarm manager and notifications |
| The alarm before the phone's first unlock (ADR 0064): the file where the phone reads before the unlock, set again and ringing on a locked phone, the receiver's two marks in the manifest, what a version before kept brought once and waiting on a locked phone, a file that cannot be read, the app's own process setting and the alarm's ringing, an answer handed from one to the other, the page's size of text | `AlarmBeforeFirstUnlockTest` (`:core:platform`) | the same, with a user that is locked and unlocked |
| The quiet call on Android: one at a time with its press, taken away, gone at the time it ends at and never shown after it | `AndroidRemindersTest` (`:core:platform`) | the same |
| The calls kept in step: nothing before the beginning, notifications and alarms each on their own, a phone with no alarm, the line that goes when the person reads on, what a call's press opens | `DailyCallSyncTest` (`:feature:dhikr`) | the real rules over reminders and alarms that only keep what they are given |
| The pages' model: each press, two changes at once both kept, the leave asked once, a finished hizb, the hizb's sheet, the failure | `DailyViewModelTest` | the real rules |
| The pages as a screen reader and a finger meet them: the first opening, the day, a finished hizb, «أوقات التلاوة», every sheet | `DailyScreenTest`, `DailyTimesScreenTest`, `DhikrScreenTest`, `DailyReadingPiecesTest` (`:core:designsystem`) | laid out for real |
| The reading's mode in the Mushaf: the bars' words, a page counted, the bar that stays, the reader closed by a finished hizb, the whole reader | `DailyOnPageModelTest` (`:feature:mushaf`) | the reader's own model over the real rules |
| The row in الإعدادات | `SettingsViewModelTest` (`:feature:account`) | the real store |
| The whole way in the real app over the real Quran: the card, the first opening, «ابدأ», the day, the Mushaf with its bars, a page turned, the way back, a hizb finished, «أوقات التلاوة» from the day and from الإعدادات, a sheet's change, a call that opens the Mushaf, the card's press mid-hizb | `DailyReadingJourneyTest` (`:app:shared`) | the real shell |
| Every state at every size | `daily_*`, `dhikr_daily*`, `reader_daily*`, `settings_daily_off`, and the design system's `pageMarks`, `hizbRing`, `readingTopBar`, `readingDock`, `dailyRows`, `dailyCardStates`, `warningNote`, `sunHorizon`, `alarmPage*` | pictures |

**What no test here can show, and is tried by hand on a phone or an emulator before a version that changes the alarm.** On an emulator with a PIN, its sound off, its clock moved to a few seconds before each time (`adb shell cmd alarm set-time`):

- the phone asleep and locked: the alarm's page lights over the lock at its minute and sounds as an alarm (`dumpsys audio` shows `USAGE_ALARM` playing);
- each answer there: «بعد عشر دقائق» rings again ten minutes on; «ليس الآن» leaves the phone locked and quiet; «اقرأ الآن» asks for the PIN and then opens the Mushaf at the place, with the app open, in the background, and ended (`am kill`);
- the phone in use: the notification on top with the same three answers;
- nobody answers: quiet at five minutes, one silent line left;
- found late: twenty minutes late it does not ring, five minutes late it does;
- a notification («إشعار») on the sleeping phone, heard;
- nothing set before «ابدأ»; the alarms still set after an update of the app, and after a restart once the phone is unlocked;
- **a restart left locked** (ADR 0064): a PIN set, an alarm set a few minutes ahead, `adb reboot`, the phone not unlocked. The alarm's page lights over the lock at its minute and the notification rings; «ليس الآن» leaves it locked and quiet; «بعد عشر دقائق» rings again; «اقرأ الآن» asks for the PIN and opens the Mushaf at the place. `adb shell ps -A | grep albayt` shows the process `app.albayt:alarm` alone before the unlock;
- **an update from the published version with an alarm set:** it still rings at its minute, and after a restart left locked.

Two things the trial of 30 December 2026 taught about the trial itself. The phone does not go into Doze while an alarm of the clock's kind is near, and moving the clock wakes it, so "in Doze" is tried as a sleeping, unplugged phone left alone for its last minute. And the phone's own recorder (`adb shell screenrecord`) writes an empty file when it starts on a dark screen: a sleeping phone is filmed with the emulator's recorder (`adb emu screenrecord start`). The films are looked at, and the version's block in STATUS.md says it was done. The iPhone has no alarm of the app's yet.

## The gate of each stage

A stage of [the plan](../plan.md) is done when:

- its tests pass in every layer that applies;
- the local gate passes: `check buildHealth`, the app builds for Android, and `xcodebuild` builds for iPhone;
- the whole-Quran proofs pass with 0 problems when the stage touches what they cover;
- its bars are met, with the measured numbers in the PR;
- it was tried on a device, and what was tried is written in the PR;
- nothing was skipped silently: a check that could not run is named.

## What is not automated

- **The ear and the eye.** A person listens to the voice at other speeds, and compares pages with the printed Mushaf.
- **Real voices.** Reciters record for the tracking tests, with their consent.
- **Rehearsals.** A live with real people before it is offered to anyone.
