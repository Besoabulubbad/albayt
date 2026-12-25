# 0048 — Firebase in the Android app: usage counts and crash reports, and how an install is forgotten

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner (Firebase and its settings), Claude (how it is built)
- **Tags:** analytics, privacy, firebase, build

## Context and problem statement

ADR 0039 decided what is counted and that counting is on until the person turns it off; the tracking plan lists every event. Nothing was sent, because the app was not registered with Firebase. On 24 December 2026 the owner registered it in the project `quran-community-380a5` (Android and iPhone, both as `app.albayt`), turned Analytics on and set its privacy switches as the plan asks. This record says how Firebase is put into the app, what keeps the promises of ADR 0039 in the build itself, and how "we delete what your phone sent" is kept, which Firebase does only when asked from a server.

## Decision

- **One module touches Firebase: `:core:firebase`.** It gives the `AnalyticsSink` that `core:analytics` sends through. An architecture test holds that no other module imports Firebase's counting libraries.
- **On Android, Firebase's own libraries** (Analytics and Crashlytics, at the versions its list of versions holds together), with Google's two build plugins. They were tried with this project's build tools before anything was written. The earlier note in the technical stack named a wrapper library for shared code; with the iPhone app not handed out, the Android side is built first and directly, and the iPhone side is chosen when it is built.
- **On the iPhone nothing is counted yet.** Its Firebase file is kept with the owner's other files. The app there does not say that it counts.
- **The app's Firebase settings file is not in the repository.** A release takes it from the repository's secrets (`GOOGLE_SERVICES_JSON`) and fails without it; a trial takes the owner's copy. A build without it works, and counts nothing.
- **A developer's build counts nothing,** with or without the file.
- **Off until the app has read its own switch.** Analytics and Crashlytics are both off in the manifest; the app turns them on when it starts, after reading what the person chose, and off the moment the switch is turned off. So nothing is collected before the switch is known, and a person who turned it off is never counted again by accident.
- **Nothing for advertising.** No advertising ID, no ad personalisation, consent for ad storage and ad data refused in code, and the permissions that Firebase's libraries add for advertising and for the store's install referrer are taken out of the app. This is checked on the built file.
- **Screens are named by the app,** never by Firebase's automatic tracking, and never with what a screen was opened with.
- **Forgetting an install.** When the switch is turned off:
  1. the phone stops both collections, deletes crash reports not yet sent, reads the install's random number once, and resets Firebase's data on the phone (the number is then gone from Firebase's side of the phone);
  2. the phone sends that number, and nothing else, to our Cloud Function `forgetInstall`;
  3. the function asks Firebase to delete that install's data (the Analytics Admin API's `submitUserDeletion`), and keeps and logs nothing;
  4. if the function cannot be reached, the number waits on the phone, is sent at the next start, and is dropped once the request is answered.
- **Crash reports are held to the same switch, and carry no words.** A crash kept on the phone while the switch was off is deleted, never sent later. In a build that reports crashes, an error that stops the app is handed on as its kind and its place in the code, with its message taken out at every depth, since a message can name a page or a verse (tracking plan, rule 12).
- **The install's Firebase number is deleted too** when the switch is turned off. Firebase then removes what its services hold under it, crash reports among them, and gives the install a new one.
- **The waiting number is left out of the phone's backups.**
- **The app says only what is true of its build.** Where nothing is counted (a developer's build, a build without the settings, the iPhone for now) there is no line on the main page and no «ما نعدّه» on the page.

**Amended (25 December 2026): errors that are caught.** Besides crashes, the app hands Crashlytics an error it caught and did not expect (`problem` with the kind `unexpected`; tracking plan, "When a problem is counted"). No library is added. It is under the same switch and the same rule for people who hold a role: `Analytics` is asked, and only `:core:firebase` makes the report, through the one function in the app that calls Crashlytics for it, which takes an error already made wordless and no other. What goes is the kind of error and its place in the code, the same for its causes to a depth of eight. No message at any depth, no suppressed error, no key, no log line, no user id. Not for the other eight causes, and never for work that was cancelled. One for each different place in a run and five in a run at most; from work not in front, one for each different place until the app is next opened, so such a report bears the time it happened and there is at most one. Crashlytics sends it when the app next starts; if the switch is turned off before then it is deleted with the crash reports that wait. Crashlytics adds to it what it adds to a crash report, as the plan lists. The release build keeps the names of error classes and the lines, so a report can be read. Confirmation: `CrashWordsTest` for the caught path, with a suppressed error; an architecture test that `recordException` has one caller, which takes only the wordless type, and that no key, log or user id is set; `AnalyticsTest` that nothing reaches the report with the switch off or for a role.

**Owed, and not yet true:** "Seen on (date), in the console, from a release build: a planted crash and a planted caught error, each read whole, with none of the error's words; then the switch off and both planted again, nothing arriving." Nobody has watched it on a phone. Until someone has, and writes the date here, "Owed: crash reports seen arriving" stands; it is struck by that sentence and not before.

**What the amendment came with, the same day** (tracking plan v3.10):

- **The switch is kept in two places.** It was kept only in the person's database, and Android deletes a database it finds damaged: a person who had turned counting off was counted again from the next start, without a word. "Off" is now also kept in the preferences file `usage`, apart from the database and left out of the phone's backup (the iPhone: its user defaults), written there first and read from there first. Either place saying "off" is off; a place that cannot be read is off; a database that cannot be read is off unless the file says, in so many words, that counting is on. `kept`, the problem of that very database, is sent only when the switch was read as on from the file.
- **Turning the switch off stops both collections before the choice is kept,** so a phone too full to keep it still stops, and nothing is sent about the switch.
- **An install Firebase could not name stays owed.** Step 1 of "Forgetting an install" read the number once and reset Firebase's data whether or not the number was given, so a phone on which Firebase could not say it never asked for its deletion, while the page said it would. Now the data is reset only once the number is in hand; until then the forgetting stays owed and is tried at each start. Collection is off meanwhile, so nothing more is sent under that number.
- **A problem met behind the pages waits in the same file,** as its codes, until the app is next opened; the places already reported from there wait as numbers that say nothing. Both are dropped when the switch is turned off.
- **The names in the tests above:** the limits and the switch are held by `ProblemCountingTest` (in `:core:analytics`, beside `AnalyticsTest`), the wordless report for the caught path by `FirebaseSinkTest` and `CrashWordsTest`, the two places of the switch by `UsageStoreTest` and `UsageSwitchKeptTest`, and the one caller of `recordException` by the architecture tests.

## Consequences

- Good: every promise of ADR 0039 that can be kept in the build is kept there, not by remembering to call something.
- Good: other developers and the checks on GitHub build without any secret.
- Bad: the app file grows by Firebase's libraries.
- Bad: deleting needs a server piece, `forgetInstall`. If it cannot be reached, a phone that turns the switch off stops counting at once and its request waits on the phone until it can.
- Bad: reading the install's number once is an exception to "we never read it". It is written into the plan's rule 2.
- The request to delete reaches our function from the phone's address, as any request does. Google's log of requests to the function would keep that address and the time for 30 days; since 24 December 2026 those requests are excluded from the log (`forget-install-requests`, in the project's logging), so nothing records who turned counting off, as ADR 0039 says.
- Bad: crash reports in the phone's own log lose the error's words in a release build. A developer's build keeps them.
- Owed: the iPhone side; crash reports seen arriving; `search_zero`'s separate place.

## Confirmation

- `FirebaseSinkTest`: what waits is dropped and the install asked for once; a request that fails, or that the function refuses, is asked again at the next start; a forgetting cut short is finished; only an install's number is ever kept or sent; the request holds that number and nothing else; a crash kept while the switch was off is deleted before collection is turned on.
- `CrashWordsTest`: a crash is handed on without any of the error's words.
- The plan was read by the analysis agent before it was built on (24 December 2026); its six required changes are in this version.
- `UsageCountingTest`, `UsageStoreTest`, `WhatWeKeepViewModelTest`, `UsageJourneyTest`: on from the first opening; the line from the second, until answered; the switch stops the counting, forgets the phone once and stays off at the next start; a build that counts nothing never says that it counts.
- `ScreenViewsTest`: each screen by its name and its door, never its arguments; a screen added without a name does not compile.
- `TrackingPlanTest`: code and plan agree in both directions.
- `firebase/functions/test/forget.test.ts`: only an install's number is accepted; the request to Firebase holds it and nothing else.
- On the built release file: the advertising permissions are absent.
- **Seen on 24 December 2026:** the events in the phone's own Firebase log from a release build; a deletion request for a made-up number accepted by Google through the deployed function; and, in the published 0.10.0 on the emulator, the switch turned off sending its request and having it answered. What Firebase needed for it: the Analytics Admin API enabled in the project, and the function's account added to the Analytics property as Editor (the project's own Editor role does not reach the property for an account that is not a person).

## Links

- ADR [0039](0039-usage-data-v10.md), [0008](0008-analytics-and-crash-reporting.md), [0005](0005-firebase-blaze-push-notifications.md); [the tracking plan](../analytics/tracking-plan.md)
- [Firebase: configure Analytics data collection (Android)](https://firebase.google.com/docs/analytics/android/configure-data-collection); [Crashlytics: enable opt-in reporting](https://firebase.google.com/docs/crashlytics/android/customize-crash-reports); [Analytics Admin API: submitUserDeletion](https://developers.google.com/analytics/devguides/config/admin/v1/rest/v1alpha/properties/submitUserDeletion)
