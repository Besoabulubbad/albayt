# Modules

Every Gradle module of the final version (design v10, [ADR 0036](../adr/0036-design-v10-final.md)): what it owns, what it may depend on, and whether it exists yet. A module's own `README.md` holds detail that changes often; this page holds the contract. **core-base** = `core:model`, `core:common`.

**Rules of the list**

- A module exists only when it holds code. An empty shell is removed, and a module is added by the PR that brings its first code.
- A module of the build that is not named here, a module with no code, and a module folder left out of the build each fail `ModulesTest`.
- "Stage" is the stage of [the plan](../plan.md) that builds it.

## Application

| Module | Owns | May depend on | State |
|---|---|---|---|
| `:app:android` | `MainActivity`, edge-to-edge, predictive back, the app icon and splash, widgets, shortcuts, the `direct` and `play` flavours. The `direct` flavour binds the session and the account on Firebase in place of "no service" (ADR 0057) | `:app:shared`, `:core:platform`, `:core:update`; `:core:accounts` in the `direct` flavour alone | Exists; the update in stage 1b, widgets and shortcuts in stage 6 |
| `:app:shared` | `App()`, Koin start, `NavDisplay`, the navigator, iOS `MainViewController()` | everything | Exists |
| `iosApp/` | The Xcode project, the widget extension, the Swift side of the voice library | the shared framework | Exists; the Swift side in stage 5, the extension in stage 6 |
| `:app:desktop` | The reciter's console for Mac and Windows (D1, D2) | `:app:shared` | After this version's mobile release |

## Features

All features share one contract: they may depend on `:core:ui`, `:core:designsystem`, `:core:localization`, `:core:navigation`, `:core:domain`, `:core:platform`, `:core:analytics` and core-base; **never** on a data, engine or network module directly, or on another feature. Each feature holds its routes, screens, ViewModels and strings.

**The service is the one exception, and only its seam.** A screen that shows an account, the schedule or a live is built over the interfaces of `:core:realtime` ([realtime.md](../specs/realtime.md)) and speaks the live's own words from `:core:live` (a role, a request, a refusal), so a feature may depend on those two. It is handed the one area it needs by Koin and never names what is behind it: the stand-in (`app.albayt.core.realtime.standin`) is named by tests only, and `ArchitectureTest` holds every other file to that. A use case of `:core:domain` stands between a screen and the seam only where it adds a rule of the app's own (what is counted, what is kept on the phone).

**One feature's list inside another's screen.** Where a screen of one feature shows a part that another feature owns, the screen keeps a place for it and takes that part as a parameter; the feature that owns the part gives it as something a screen can hold; and `:app:shared`, which sees both, hands one to the other. Neither feature learns of the other. The first is «المرجعيات», the third tab of قُرآن's index: `:feature:quran`'s index takes the tab's lines (`IndexShelf`), `:feature:shelf` gives them (`shelfList`), and the shell joins them where it lists the entries. The screen asks for the part only when it is to be shown, so a part that is not on screen costs it nothing.

The app uses a feature through its navigation entries and its Koin module; the app's journey tests also open a feature's routes and ViewModels directly, so those stay public. The dependency check is strict in every module, so a feature declares what it uses and nothing else: the convention gives it only what every feature uses in the same way, and `:core:common`, `:core:platform`, `:core:analytics` and the like are declared by the feature that calls them, as `api` when one of its public classes shows them.

| Module | Design screens (v10) | State |
|---|---|---|
| `:feature:home` | H1, H1b, H1c: the main page | Built: H1 and H1c, with two places, قُرآن and ذِكر (the owner, 25 December 2026). Its head follows the seam's session: a visitor's chip, the board's «دخول» in a build with a way in, a signed-in person's circle. The lines under its head come with what they tell |
| `:feature:moon` | H4 to H10: the Moon page; H4b the city, H4c the reminders | Built, all of it: H4 tonight, H4b the city, H4c the reminders with the switch on H6 and the bells on H10, H5 the month, H6 the next crescent, H7 where it is now, H8 the moon with the sun, H9 why it changes, H10 notable moments. On the iPhone the reminders wait for its leave to notify |
| `:feature:quran` | Q1, Q1b: the index, with the place of its third tab (Q1c). Q6, Q6b, Q6c: search. Q7: advanced search. Q10, Q10b: «التنزيلات» | Exists (named `:feature:quran-hub` until 24 December 2026) |
| `:feature:mushaf` | Q2, Q3, Q3b to Q3d, Q5: the reader. Q4, Q4b: the player and the dock. Q8: «دراسة» | Exists; «دراسة» in stage 3 |
| `:feature:shelf` | Q1c, Q9, E1: المرجعيات: bookmarks, notes, collections | Exists: the bookmarks, the collections and the notes as the index's third tab, the empty shelf, one collection opened, and the page a note is written on, which the reader's «المزيد» and a collection's page open by its key. The shelf as a page of its own from حسابي comes with its piece |
| `:feature:dhikr` | W2, W2b to W2e, S0: the ذِكر page. R1, R2, R3: the radio | Exists: the ذِكر page, which the main page's row opens, with the radio's card that plays in place; and the radio's own page (R1) with its dial, its three rows and its sleep timer. The stations' sheet (R2), the radio's settings (R3) and what is outside the app come with their versions of stage 4; the live's part in stage 5 |
| `:feature:live` | L, M and S screens: the listener, the moderator, the reciter on the phone | Stage 5 |
| `:feature:account` | A1 to A9: حسابي, أسئلتي, settings, sign-in, «رأيك» and «الآراء», «قواعد البيت», «عن البيت», «ما نحفظه عنك» with the usage switch, the owner's page (ADR 0040) | Built: حسابي as a visitor sees it, الإعدادات (appearance, text size, the update's row), «عن البيت», the sources, «ما نحفظه عنك». Over the seam and its stand-in, and shown by no published build yet: the sheet of the sign-in (A4), the name people see (A4b), حسابي signed in (A1, A1b) with «عدّل» and خروج, «صورتك» (A1c), «قواعد البيت» (A7), A9's «عندنا», and the first part of the owner's page (O1 to O5): the row on top of الإعدادات, «إدارة البيت», the accounts, a person's account and the record of changes. What an account holds, and the rest of the owner's page (O6 to O8), come after |

## Core

| Module | Owns | May depend on | State |
|---|---|---|---|
| `:core:model` | Domain types, pure Kotlin | kotlinx-datetime | Exists |
| `:core:common` | Dispatchers, clock, results and errors, logging. The corrected clock the radio reads (ADR 0052): the phone's clock, corrected by a server's time and held against a steady clock that does not stop while the phone sleeps | coroutines, Kermit | Exists |
| `:core:localization` | Arabic formatting: digits, plurals, bidi isolation, references, separators | core-base, Compose Resources | Exists |
| `:core:designsystem` | The tokens generated from `design/v10/tokens.json`, the profile pictures' shapes generated from `design/v10/brand/avatars`, the components' own measures read from the board, the theme, fonts, icons, every component. The only module that imports Material 3 | `:core:localization`, core-base | On the v10 tokens. The shared pieces follow the board; the pieces only قُرآن uses are redrawn in stage 2 |
| `:core:ui` | `ScreenState`, the ViewModel base, the scaffold that owns insets, preview and screenshot helpers | `:core:designsystem`, core-base | Exists |
| `:core:navigation` | Keys, serializers, the navigator interface, deep links | Navigation 3, core-base | One history with the main page at its bottom; a key joins with its screen |
| `:core:platform` | Location, the compass, haptics, share, reminders by the phone's alarm clock (ADR 0045), the leave to notify, reduced motion, the microphone permission, external apps | core-base | Exists |
| `:core:quran` | The text, normalisation, page layout and glyph data, quote placement, search, roots and forms, related verses | core-base, Compose Resources (the bundled `quran.db`), SQLDelight | Exists |
| `:core:astronomy` | The moon and the sun, the lunar-night rule, the city list | core-base, Compose Resources | Exists |
| `:core:audio` | The recitation player, ayah timing, repeat, speed, downloads; the radio's schedule and its player, with its own sleep timer and its counts; the app's stations (ADR 0052): a table made at build time from the reciter's timings (`albayt.radio.table`; the timings file is not in the app) and the one moment every loop began. The `recitation` function's answers hand their time to the corrected clock. `OneSound`, the one place that knows which sound has the engine | `:core:quran`, core-base | Exists |
| `:core:live` | The live's shared rules ([live-rules.md](../specs/live-rules.md)): its state, its events, and who may do what in each state; who gives and takes which role; the request to become a reciter; what an account's name, picture and number may be; who may ask what of the owner's page; what one phone is sent of a live; who is given the pass into its voice. Pure Kotlin with no network and no clock of its own: every event carries its moment. The same code decides where it is believed (ADR 0054), so beside Android and the iPhone it is built for the JVM, and for Node, where its tests run too: a Cloud Function is JavaScript ([the emulator trial](../research/accounts-on-firebase-emulator.md)) | core-base. Today it names no module and no library, and it stays so while `:core:model` is not built for the JVM | Exists: the rules and their tests, with no screen and no server yet (stage 5) |
| `:core:tracking` | Verse tracking: our rules for what listeners see, and the seam over the listening library, wherever it runs | `:core:quran`, core-base | Stage 5 |
| `:core:realtime` | The one seam everything that talks to a server goes through ([realtime.md](../specs/realtime.md)), by area: the session, the account, roles and the owner's page, the schedule, the request to become a reciter, a live, the pass into the voice. Each is a flow of state and requests that answer with a result, the rules' own refusal, or one of the nine causes. With it, the two things bound behind it today: nothing (`NoService`, the default, so a published build has no session at all) and the stand-in (`standin/`: in memory, deterministic, on a clock a test moves, asking the rules of `:core:live` for every answer), for tests and a developer's build. It names no network library and nothing of Firebase: a real service is bound behind it from the module that owns its library (ADR 0054), and the voice library behind the pass | `:core:live`, `:core:common`, coroutines, Koin | Exists: the interfaces, the default binding and the stand-in. The session and the account have a real side on Android, in `:core:accounts`; the other areas have none yet (stage 5) |
| `:core:database` | SQLDelight schema and migrations: the shelf, the notes, settings, downloads, search history; and `Erasing`, which makes words a person deleted leave the file | core-base | Exists |
| `:core:analytics` | The typed events of the tracking plan and the switch that gates them; it knows nothing of Firebase | core-base | Exists |
| `:core:update` | The handed-out app's own update, the whole cycle: finding a version, the notification, the download, checking the file and its signer, the install, a required update (ADR 0010, ADR 0041). Only the `direct` build contains it; its screens are in `:app:shared`, over the `AppUpdates` contract in `:core:platform` | `:core:platform`, `:core:localization`, core-base | Exists |
| `:core:firebase` | The one seam over Firebase (ADR 0048): usage counts and crash reports behind the switch, on Android. It holds no "on-air value" for the radio: what is on air is worked out on the phone (ADR 0052) | `:core:analytics`, core-base | Exists (usage, Android) |
| `:core:accounts` | The first real side of the seam, on Android ([realtime.md](../specs/realtime.md), "The Android side"; ADR 0054, ADR 0057): the session (Google's sign-in through Credential Manager and Firebase Authentication, kept across starts, signing out, deleting the account), the person's own account (the name, the picture, the number, the role), asked of the function `account` over the app's own HTTP client, roles with the owner's page (finding accounts, giving and taking a role, the record of changes, what is open) and the request to become a reciter (written on the phone, sent, talked over, answered, taken back), both asked of the function `house` the same way. Its rules are shared Kotlin over four narrow things and name no library; Android answers each. Everything else of the seam it answers as `NoService` does. It is a module of its own and not a part of `:core:firebase`, so that the module that knows who is signed in and the modules that count cannot see each other (`ArchitectureTest`). The iPhone has no side yet | `:core:realtime`, `:core:live`, `:core:common`, coroutines, Ktor, kotlinx-serialization, Koin; on Android `:core:platform`, Firebase Authentication, Credential Manager, Google's id library. **Never** `:core:firebase` or `:core:analytics` | Exists (the session, the account, the owner's page and the request to recite, Android). Bound by `:app:android`'s `direct` flavour alone, and named by no feature and not by `:core:domain` |
| `:core:data` | Repositories (Flow), offline first | `:core:database`, `:core:quran`, `:core:astronomy`, `:core:audio`, `:core:tracking`, `:core:realtime`, `:core:firebase`, core-base | Exists |
| `:core:domain` | Use cases and business rules. Of the service, only what is a rule of the app's own: `RoleHeld`, which keeps a person who holds a role from being counted, from the app's first moment and with no connection | `:core:data` interfaces, the engines' readers, the seam of `:core:realtime`, `:core:live`, core-base | Exists |
| `:core:testing` | Fixtures, fakes, screenshot runners, coroutine helpers; the contract of the seam to the service (`RealtimeContract`), which the module of every implementation runs, for the areas it has something real behind | test-scoped | Exists |

## The service

| Module | Owns | May depend on | State |
|---|---|---|---|
| `:server` | Our small service beside the voice server: accounts, roles and who may give them, the parts of the app opened for some people or for everyone, the schedule, questions, stations, and the pass that lets a person into a live | `:core:live`, `:core:model` | Stage 5 |
| `:firebase:rules` | The live's rules as the functions import them: `:core:live` compiled to JavaScript for Node behind a handful of exported functions that speak text and numbers (a role, a request and a refusal by their names in the rules; anything with parts as JSON). It decides nothing of its own. `./gradlew :firebase:rules:toFunctions` puts the built package in `firebase/functions/rules/`, which is not committed. [ADR 0055](../adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md) | `:core:live`, and no library | Exists. The functions that import it are deployed step by step, on the owner's word for each (`firebase/deploy-accounts.sh`) |

## Outside Gradle

| Path | Owns |
|---|---|
| `build-logic/` | Convention plugins, the token generator, the Quran database build, resource checks |
| `:tooling:detekt-rules`, `:tooling:konsist` | The custom lint rules; the tests of the architecture, of the module list and of the app's name. Both are modules of the build |
| `:tooling:benchmark` | The speed tests: Macrobenchmark drives the release build of the app from outside it. A module of the build |
| `:tooling:voice-client` | The second trial's phone ([the result](../research/voice-server.md); [ADR 0058](../adr/0058-the-voice-server-and-its-library.md), proposed): a developer's app that joins a room of the voice server with a pass, listens, and opens the microphone when the server lets it. The one place LiveKit's Android library is in the build. No module of the app names it and it names none; it has no release. It is the seed of the voice's own module (stage 5), which takes its client, its service and its manifest when it is built, and this one leaves then. A module of the build |
| `tooling/voice-trial` | The voice server's settings and its start on a Mac, and the tests from outside it: who is heard, leave given and taken, recording off, the pass from the function, the state's travel, the load, the trial on the emulator. Node, outside Gradle |
| `tooling/flows` | The scripted flows (Maestro), run against a phone or an emulator |
| `tooling/mushaf-check`, `tooling/recitation-check` | Measuring a page font against its layout; a reciter's timings against the audio |
| `tooling/tracking-check` | Scoring verse tracking on recorded recitation (stage 5) |
| `firebase/` | The functions (ADR 0007, ADR 0048, ADR 0049), and the database's rules and the functions of accounts and roles (ADR 0054; `firebase/README.md`). `firebase/rules` inside it is a module of the build: see "The service" |
| `design/` | `design/v10/`: the design handoff, verbatim and binding. `design/data/`: the content that came with the earlier designs and is still shipped (the doors, the slider, the hizbs, الضياء), read by the Quran database build |
| `docs/` | The plan, the ADRs, the specs, the testing strategy, the guides (the quality bar, the rules of copy and accessibility) |

## Removed

The empty shells of parts that design v10 ended or postponed were removed in stage 0: `:feature:admin`, `:feature:collections`, `:feature:community`, `:feature:diyaa`, `:feature:doors`, `:feature:hizb`, `:feature:live`, `:feature:moon`, `:feature:profile`, `:feature:settings`, `:core:firebase` and `:core:update`. Those in the tables above return with their first code, in the stage named there.

The content engines for the doors and الضياء in `:core:quran` stay: they are proven. ضِياء was to return after this version; its row left the main page by the owner's word on 25 December 2026, and whether and where it returns is his to say. Their content stays where the Quran database build reads it, `design/data`.

The code of what design v10 ended left on 24 December 2026, with the files of the earlier designs: the daily reading's saved place and the time with the Quran (`:core:data`) with their use cases (`:core:domain`), «مكية» and «مدنية» on a surah (`:feature:quran`, `:feature:mushaf`), the doors line in the ayah's sheet (`:feature:mushaf`, `:core:designsystem`), and the icons no screen uses and the design does not list (`:core:designsystem`). `:core:database` keeps the column and the table the first two used, since a table of a person's own data is not changed without a migration; nothing reads or writes them.
