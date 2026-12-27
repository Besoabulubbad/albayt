# Trial 3, first half: accounts and roles in the Firebase emulator

- **Date:** 2026-12-26
- **What this is:** the result of the first half of the third trial of stage 5: everything of [the plan](accounts-on-firebase.md) that an emulator can prove, built and run on this Mac. It is not the trial's whole result. The second half is the real project, after the owner's yes, and the trial's decision follows that.
- **For the owner:** "In one page", "What the yes is asked for", and, now that the yes is given, "The real project, step by step".
- **Since it was written** (26 December 2026, later the same day): the owner's yes to every line of the list reached engineering through the main session, with line 10 struck for now, and his answer to question 3 (the full name is kept). The change that followed lifts the guards for three functions, keeps the full name with the account, and adds the script and the steps of the last part. **Nothing has been deployed by it:** each step is run by the main session, on its own word.
- **Since the real sign-in** (26 December 2026, with the app's side of the owner's page; [realtime.md](../specs/realtime.md), "The owner's page"): `house` gained two things, both in its tests here (`emulator/house.test.ts`, still 52 in all). Each line of `record` carries the two people's pictures (`byPicture`, `ofPicture`) beside their names, and nobody's for the service itself. And `open` answers any signed-in person the parts open for them: those open for everyone, and those opened for them by name; it names nobody. **Neither is deployed by that change:** the functions go out by the step `functions` below, on the main session's word. (Deployed since, the same day: "What was done", below.)
- **Since a phone is told** (26 December 2026, with the app's side of it; [realtime.md](../specs/realtime.md), "A phone is told"): the functions' words to one phone say what happened by kind (`role-given` with the role, `role-taken`, `request-accepted`, `request-declined`, `request-message`, `requests-new`, `requests-message`, `requests-taken-back`) where they said `role` or `request`; an accepted request is one message and not two; the room's opening and closing are told to no phone until the room is built; a word waits a day and not an hour; the two quiet kinds are not sent as urgent. An address is one account's at a time, by a note `addresses/{address}` that no phone reads and no rule names, and it goes with its phone at a sign-out, a deletion, the sweep and when the sender calls it dead. **The sender outside the emulator had one fault, found by reading the pinned library:** an install's id that is no longer registered is refused with `messaging/installation-id-not-registered`, and the function looked only for the older `messaging/registration-token-not-registered`, so a dead address would never have been taken off; it now knows both (`sender.ts`, `test/sender.test.ts`). `emulator/` is 58 tests and `npm test` 38. **Not deployed by that change:** `account`, `house` and `tick` go out by the step `functions`, on the main session's word; no rule and no index changed. Nothing was sent anywhere: Cloud Messaging has no emulator.
- **Since the lives' schedule** (26 December 2026, with its app's side; [realtime.md](../specs/realtime.md), "The schedule, on Firebase"): `house` gained eight asks, all in `functions/src/accounts/lives.ts`: `schedule`, `setLive`, `changeLive`, `cancelLive`, `remind`, `everyLive`, and `beginLive` and `endLive`, which no screen asks until a live has its sound. Each asks the shared rules through four new functions of `:firebase:rules` (`Lives.kt`: a live set, what time does to it, a live asked by its reciter, a live changed or cancelled; a plan's fault; who may be reminded). `tick` now moves what the clock moves for the lives (`passTime`): a live ten minutes from its hour is near and those who asked are reminded; one nobody began an hour past its hour is over; one that repeats is set again. **A reminder goes to each phone of each person who asked,** by its address, as an account's word does: the two subjects a phone could have joined by itself (`live-{id}`, `lives`) and the marks under `told/` are gone, since nothing was ever sent to them. Kept: `plans/{id}` with the reciter's time zone and `plans/{id}/reminded/{account}`, which no rule names and so nobody reads, and `everyLive` on an account's record. **Nothing is written to `lives/`,** which the rules let anyone read, signed out too: the schedule is for a person who is signed in, so no card is kept where anyone could read it, and a test holds the collection empty. The rule for `lives/` should close when the rules are next deployed. A deleted account takes the lives its person set and never began, and its reminders. `emulator/` is 66 tests (13 of them `lives.test.ts`; the rules' 1,048 tries from outside, with `plans` among what nobody reads) and `npm test` 38; `:firebase:rules` has 6 tests more on Node. **Not deployed by that change:** `house` and `tick` go out by the step `functions`, on the main session's word, and `account` with them since deleting an account changed. **What a tick reads is as it was while no live waits:** two queries a minute (the lives that have not begun; the accounts whose claim is owed); for each live that waits it also reads who asked to be reminded, and the live once more inside its own transaction. **No rule and no index changed:** the queries are on one field each (`plans` by `phase`, `accounts` by `everyLive`), which the database indexes by itself; `firestore.rules` is as it was. Nothing was sent anywhere: Cloud Messaging has no emulator.
- **Nothing real was touched.** No command reached the project, nothing was deployed or switched on, no secret was read or written but a made-up one, and no address of a real person is in any file. How that was held is in "How nothing real was touched".

## In one page

- **The Kotlin rules run inside a function.** `:core:live` is compiled to JavaScript and a Cloud Function asks it. A change of role is refused by the function with the reason the Kotlin rule gave; no rule was written again in JavaScript. It adds 293 KB to a function and a few milliseconds to its first load. It needed no new library and no new plugin, but it does make the build fetch a second toolchain (Node, Yarn, a test runner). Proposed as [ADR 0055](../adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md).
- **The database's rules refuse every write from every phone,** and let each reading through exactly where the plan says: 978 tries from outside, as seven kinds of person, and no line of the rules left unreached.
- **The functions `account`, `house`, `voicePass` and `tick` work in the emulator** as the plan describes them: 51 tests from outside, over plain HTTP, by a program that is not the app and names no Firebase library.
- **Deleting an account leaves nothing behind:** every collection and every sign-in is read afterwards.
- **The way out works as far as an emulator shows it:** what the emulators hold was exported and read by a script with no Firebase code, and the test person was found by Google's own id alone.
- **Three things the emulator cannot show** and the real project must: that an expired token is refused (the emulator accepts one); that a message arrives; what a first answer costs in time on Google's servers.
- **The plan was wrong in five places,** none of which changes its direction. They are listed below.
- **Not built in this half, by instruction:** anything in the app. So the sign-in's sheet on Android, what a phone is told with no connection, and the seam's contract over the emulator are not proven here.

## What was built

All of it is in `firebase/`, beside what was there, and none of it can be deployed as it stands.

| What | Where |
|---|---|
| The rules of the database | `firebase/firestore.rules`, and the one index the daily sweep needs, `firebase/firestore.indexes.json` |
| The four functions | `firebase/functions/src/accounts/`: `account.ts`, `owners.ts` (the function `house`), `requests.ts` (the request to recite, asked through `house`), `voice.ts` and `token.ts` (`voicePass`), `tick.ts`; wired in `functions.ts` |
| The live's rules as the functions import them | The module `:firebase:rules` (`firebase/rules/`), and `rules.ts`, which gives their text answers a type |
| The emulators' settings | `firebase/emulator.json`. `firebase.json`, which a deploy reads, is unchanged |
| The run | `firebase/emulator.sh` |
| The test program | `firebase/functions/emulator/`: `world.ts` and eight test files |
| The way out | `firebase/functions/scripts/way-out.ts` |

**Three guards kept it in the emulator** until the owner's yes:

1. `firebase.json` named neither the database's rules nor the index.
2. `npm run build`, which a deploy runs, left `src/accounts` out.
3. `index.ts` made the functions only inside the emulator suite.

**Lifted with the yes, for `account`, `house` and `tick`** (the change after this half). `voicePass` and the emulator's own clock are still made inside the emulator only: a function that names a secret cannot be deployed before the secret exists, and line 10 is struck for now. `test/guard.test.ts` now holds the other side: built as a deploy builds them and loaded as Google's servers would, the functions are today's three, where and as they were, and those three in Belgium, and nothing names the voice server's secrets.

## What passed

Run on 26 December 2026, on this Mac, with `firebase-tools` 15.38.1, `firebase-functions` 7.4.0, `firebase-admin` 14.5.1, Node 22.17.0, JDK 27.0.1, Kotlin 2.5.0. The emulators' whole run takes about a minute.

### Step 1. The shared rules inside a function

| What | Result |
|---|---|
| Every test of `:core:live` on Node | 87 of 87, the same 87 that run on the JVM, the table of 3,920 answers among them. On the Node the Kotlin plugin fetched (24.22.1), and again on the functions' own Node 22.17.0 |
| The edge (`:firebase:rules`) | 6 tests on Node. One asks every change of role there is, 7 askers × 7 people × 7 roles × the asker themselves or another, 686 in all, and compares what the edge says with the rule |
| A function answers with the rules' own reason | In the emulator: 294 changes of role (each of six kinds of signed-in person, of each of seven, to each of seven roles) each answered as the rule answers it, all ten reasons met from outside; then 2,000 random sequences of five requests among five people, 10,000 requests, after each of which the roles in the database were the ones the rules gave |
| The package's size | 293,315 bytes of JavaScript in four files: the rules 89,838, the edge 18,254, Kotlin's standard library 185,099, a stub 124. Gzipped, 50,116. A function's installed libraries are 310 MB |
| What it adds to a first load | 5 to 36 ms to load the package and ask it once, measured three times on a busy Mac; Firebase's own libraries took 266 to 275 ms in the same process |
| A function's first answer, as the emulator shows it | `house`: 76 ms for the first request, then a median of 16 ms over 10,560. `voicePass`: 96 ms, then 10 ms. `account`: 309 ms, then 109 ms (its tests ask 200 at once). These are a Mac's numbers and say nothing of Google's servers |

**It works, and needs nothing that is not in the project's catalogue.** What it does add is said plainly in ADR 0055: the Kotlin plugin fetches its own Node, its own Yarn and 79 packages for its test runner, and the build gains a lock file (`kotlin-js-store/yarn.lock`).

### Steps 3 to 8. The functions

| Step of the plan | What was shown, from outside |
|---|---|
| 2, from the sheet on | A sign-in with a made-up Google answer; the first request makes the account; the claim is on the token once the phone renews it; a sign-in that was deleted cannot be renewed; signing out takes the phone's address off |
| 3. The eight digits | A first request makes the account, a second changes nothing. 200 accounts made at once got 200 different numbers, each eight digits, none beginning with zero (8 to 10 seconds in the emulator). A draw that meets a taken number draws again; a number that begins with zero is passed over; five taken draws make no account. A deleted account's number is not given again |
| The name and the picture | Eight names and seven pictures, each kept or refused as the Kotlin rule says, and a refused one changes nothing. The number, the day and the role do not change with them |
| The owners' list | The top owner and an owner are named at their sign-in, whatever the letters' case; an email that is not verified names nobody; someone whose email joins the list later is an owner at their next request; the record says the service made them. No email and no full name is in any document but that list |
| The provider's lasting id | Kept with the account from its first request (`subject`), and it is what the way out finds the person by |
| 4. A role given, and taken | In the record, in the person's own reading of their account, and on the token they renew. Told to each of that person's phones and to nobody else, with the kind and nothing more. A person whose role was taken is refused at their very next request though their old token still says the role, by the function and by the database's rules alike. A claim that failed to set is put right by the next tick |
| 5. Every refusal | Below |
| The request to recite (ADR 0054) | Written, sent, talked over by both sides, its room opened, entered and closed, accepted (the role given through the rule that gives any role, and written in the record), declined with a sentence, asked again after a week and not before, taken back and deleted at once with its conversation, kept thirty days after its answer and then swept. Everyone else is refused every step. Each side is told only that there is something, by a message that holds its kind and nothing else |
| 6. The pass, its shape | A listener's pass opened and read: signed with the made-up secret, the key's name as issuer, one room, ten minutes, `canPublish` and `canPublishData` both false and said outright. Only the live's reciter is given leave to speak by the pass itself. Refused with the rules' reason before the live begins, after it ends, to a removed person, to a phone the live does not hold. The pass into the room of a request to recite: to its person and those who answer while the room is open, both able to speak, and to nobody else. The secret is in no answer, no document and no line of output |
| 7. The reminders | What would be sent and to whom; nothing is sent. Ten minutes before the hour, once, to that live's subject; "it has begun", once, early or late, to those who asked for that live or for every live; nothing for a live taken off the schedule or over. No message has a field for a verse, a name or a text |
| 8. Deletion | A person with everything a person can have (a name, a picture, two phones, a request with a conversation, a role given, used and taken, a part opened for them, a blocked person, a question, a live they set) is deleted: 15 of the database's 22 documents held them before, none after. The sign-in is gone and cannot be renewed. What remains names nobody: the number, taken; three lines of the record with a mark in the person's place. A deletion stopped after each of its steps finishes when asked again. An old token gets nothing. An owner's account is refused |

### Since the app's side of the request to recite (26 December 2026)

The app's Firebase side of the request ([realtime.md](../specs/realtime.md), "The requests to recite, on Firebase") asked three things of `house` that it did not have. They are built and tested here, in `requests.ts` and `emulator/requests.test.ts` (two tests more: 54 from outside), and **were not on the real project until `house` was deployed again, which it was the same day ("What was done", below)** (step 9 of "In order", below: `firebase/deploy-accounts.sh functions --project quran-community-380a5`, which deploys `account`, `house` and `tick` by name; no rule, index or setting changed).

- **Reading, as an ask** (`house`, `ask: "requests"`). A phone has no library of the database (ADR 0057), so it asks where it would have listened. The answer is what the rules' "Read" allows whoever asks: `mine`, their own request whole; and `toAnswer`, for an owner and a «مشرف أول», every request that was sent, newest first, each with its conversation, and null for anyone else. A person is given by the name they chose, their picture's number and the day their account was made; no full name, email or account number is in it. The database's own rules are unchanged and still tested: they are what holds if a phone ever reads directly.
- **A step answers with the request as it now is** (`page`, beside `state`), so a phone shows it without asking again; null once it was taken back.
- **A line has a name** (`id`, 8 to 64 letters, digits, `_` or `-`, made by the phone). The line is written under it, so a line sent twice because its first answer was lost is one line, and nobody is told twice. The rules answer before the name is looked at, so nobody learns from a name whether a line exists. Without a name a line is written as before.
- **A request begun anew holds nothing of the last.** Beginning again a week after a decline wrote the new request over the old document and left the old conversation's lines under it, where the new request would have shown them. The lines are now deleted in the same transaction. Found by holding the functions to the seam's promise "a new request begins with nothing of the last".
- **The app's side against the emulators:** `EmulatorContractTest` (23 promises, six of them the request's) and `EmulatorRequestFlowTest` (4), in `:core:accounts`. A test there empties the emulator's database as its house is made, and every request carries the house's moment, which the functions read in the emulator alone.

**The riwayah, struck the same day** (the owner, 26 December 2026: the app names none). `house` no longer keeps or gives the form's field `riwayah`: `FORM` lost it, so a request that still arrives with it is taken and the field is dropped; and a form is given through `shown`, which passes only today's fields, so one kept before is given to nobody. Nothing is migrated: the field goes with its request. One test more holds both, from outside (55). **Not on the real project until `house` was deployed again, which it was the same day ("What was done", below).**

### Step 5. Every refusal, from outside

**Against the database's rules:** 978 tries.

- Every kind of person (a visitor, a member, a reciter, a moderator, a «مشرف أول», an owner, the top owner) tries to make, change and delete every document the plan names, their own and other people's, and one it does not name: all refused.
- Every kind tries to read each, and to list each collection: allowed exactly where the plan's part 3 says.
- An owner's claim on a member's record reads no request; nor does an owner's record with no claim, or with another role's claim; nor an owner's claim with no account at all.
- The emulator's own report of which expressions of the rules were reached: 57, none unreached.
- **The tests can fail.** One rule was loosened on purpose (a person may write their own account): two tests failed, and the rule was put back.

**Against the functions:** the rows of the plan's table.

| What is tried | Answered |
|---|---|
| Giving a role to oneself, by each of the six signed-in kinds | `NotYourOwn` |
| Giving any role, by a member, a reciter, a moderator | `GivesNothing` |
| Making or unmaking a «مشرف أول», by a «مشرف أول» | `OnlyAnOwner` |
| Making an owner, by a «مشرف أول», an owner, the top owner | `OnlyTheServer` |
| Taking ownership from an owner, by an owner | `OnlyTheTopOwner` |
| Anything about the top owner | `TopOwnerStays` |
| Making an owner anything but a member, by the top owner | `AnOwnerBecomesAMember` |
| A role for someone with no account; making someone a visitor | `NeedsAccount`; `NotARole` |
| Giving a person the role they hold | `AlreadySo` |
| The list of everyone, finding a person, the record, the parts | Given to the roles `houseRefusal` names and refused to the rest; the email in an owner's answer only, the full name in an owner's and a «مشرف أول»'s |
| Deleting one's own account, by an owner | `AnOwnerStays` |
| Any request with no sign-in | Refused before anything is read (`NeedsAccount`) |
| Any request by a sign-in with no account, or whose account was deleted | Refused before the rules are asked (`NoAccount`) |
| A role, an id or a clock named in the request itself | Ignored: who asks is the sign-in, and their role is their record's |

### The way out, rehearsed

- The emulators' own export was asked for while they ran: the database as a LevelDB log of entities, the sign-ins as JSON.
- `scripts/way-out.ts` read both. It names no library: only Node's own. It reads the log's blocks and the entities' protocol buffers by hand, in about 180 lines.
- It found the test person by Google's id alone, in the database's export with no help from the sign-ins, and the sign-ins' export named the same person by the same id.
- What it read of the account was, field for field, what the database holds; and it read 70 documents where the database held 70.
- **This is the format of the real thing.** "The output of a managed export uses the LevelDB log format" ([Firestore: export and import](https://firebase.google.com/docs/firestore/manage-data/export-import)); the sign-ins' export from the command line is JSON with `providerUserInfo`, `providerId` and `rawId` ([Firebase CLI: auth](https://firebase.google.com/docs/cli/auth)), which is what the emulator wrote.
- So the plan's question, "whether the account's record needs anything more to be matched later", is answered: no. The provider's id beside Firebase's id is enough.

### The functions' own output

After the tests, everything the emulators and the functions printed was read for anything of a person the tests had made up, and for the voice server's made-up secret: 45,070 lines, 22,288 of them the functions' own, read for 2,523 ids, emails, names, numbers and phones' addresses and one secret. None found.

### The checks of `firebase/` as they are run today

- `npm test`: 25 of 25. The 17 that were there, and 8 new ones that need no emulator: the guard above, the pass as a token, and the way out's reader over a log longer than one block.
- `npx tsc --noEmit`, and `npm run check`, which also reads the accounts' functions, the test program and the scripts: no error.

### The check of the Gradle build

`tooling/check/reach.sh` ran the whole check, since the build's own files changed: 5,325 tests in 285 files, none failed, with the dependency rules and the linter. Its first run failed twice, both from the new target and both mended (the plan's fourth mistake, below): two of the rules' tests ran past the Node test runner's two seconds while the Mac was busy, and the dependency analyser called `:core:live` unused in a module it cannot read.

## What could not be done in an emulator, or was not

| What | Why | Where it is proven |
|---|---|---|
| A token an hour old is refused; one made for another project is refused | **The Functions emulator checks neither.** A token whose time had passed, and one that named another project, were both answered as if good. The pages that were read do not say it; it was found by trying | The real project: line 13 |
| A message arrives, and when | Cloud Messaging has no emulator. The functions hand each message to the test | The real project |
| That one message with a condition reaches a phone that asked for a live or for every live, once | The same. Its shape is tested; Google's reading of it is not | The real project |
| The schedule itself | The emulator loaded `tick` and ignored it ("the pubsub emulator does not exist or is not running"). The tick's work is called by a function that exists only in the emulator, at a moment the test names | The real project |
| The index of the daily sweep | An emulator asks for no index. "Before using a collection group query, you must create an index" ([Firestore: queries](https://firebase.google.com/docs/firestore/query-data/queries)); the file is written and unproven | The real project: line 7 |
| A function's first answer on Google's servers; the times of a role reaching a phone | A Mac's times are not Google's | The real project |
| A limit on each caller | The emulator "does not replicate production rate limiting" ([emulator: Authentication](https://firebase.google.com/docs/emulator-suite/connect_auth)), and the functions' own limit of 60 requests a minute for a person is lifted there so that the tests can ask 10,000 times. The limiter itself is the one the recitation uses, with its own test | Not yet |
| **Step 2 before the sheet's answer; step 9; step 10** | They are the app's side, and nothing was to be added to the app in this half. No Firebase library was added to any Gradle module | The piece that builds the app's Firebase side |
| ~~Finding a person by their full name~~ | When this was written the full name was only in Authentication, which cannot be searched by a name. **Built since,** on the owner's answer to question 3: see "The full name" below | Done, in the emulator |
| A visitor's pass into the voice | Not decided in the documents (live-rules.md, "Left for the pieces that follow"). The pass is given to signed-in people only | The live |
| A sign-in that was revoked without being deleted | Only deletion was tried | The real project |

## Where the plan was wrong, and what its "not checked" marks turned out to be

### Wrong, or changed in building

1. **`house/parts` cannot hold the people a part is open for.** Part 3 has it read by everyone, signed out too, and says it holds "for the people named". Everyone could then read which accounts a part is open for. Built instead: what everyone reads holds each part's state and no name; the people are in `private/parts`, which no phone reads; and a person learns that a part is open for them from their own account's record (`open`). Deleting an account takes the person off those lists.
2. **A visitor is not answered `NeedsAccount` by the rule of roles.** The table of step 5 says "`GivesNothing`, or `NeedsAccount` for the visitor". With no sign-in the function refuses before any rule is asked, with the word `NeedsAccount`; the Kotlin rule's own answer for a visitor who asks is `GivesNothing`. `NeedsAccount` from `changeRole` means the person to be given a role has no account. The seam's contract asks a signed-out phone for the rule's reason, which the phone can give from the same shared code without asking anyone.
3. **The tick reads twice, not once.** Part 2 counts "1,440 readings a day (one query each)". A tick asks two things: the lives that are scheduled or reciting, and the accounts whose claim is owed. Each is at least one billed reading: 2,880 a day. The arithmetic moves a little: 5,080 readings a day at 100 people, 24,880 at 1,000 (half the day's allowance, not 47%), 222,880 at 10,000, which is about 1.56 USD a month and not 1.54. The first cost appears near 2,140 people, not 2,200.
4. **A new module is not enough for way A.** Step 1 says "a new small module beside `:core:live` gains a JavaScript target". `:core:live` itself must gain it too, since a module is compiled against its dependency for the same target. It is a few lines of `core/live/build.gradle.kts`, the only change under `core/`, and it means every check of `:core:live` now also runs its tests on Node. Three more things in the build followed from it, each found by the check failing: the test runner on Node gives a test two seconds unless told otherwise, and the rules' two longest tests need more on a busy Mac; the dependency analyser reads JVM classes, so it is not applied to a module that has none; and one line of `gradle.properties` leaves out Kotlin's helpers for a browser.
5. **"The build must make the package before the functions are built" would have broken today's deploys.** As written, building any function would need Gradle to have run. The accounts' code is therefore left out of today's build until it is deployed for real, when building the package becomes a step of that deploy.

Smaller, and decided in building:

- **A conversation's line says which side wrote it, not who.** So nothing in a conversation names a person, and an account's deletion has nothing to take out of other people's requests.
- **"It has begun" is one message with a condition** (that live's subject or the subject of every live), where the plan had two, so that a phone that asked for both is told once.
- **A role lost is told to the phones too,** as the plan's table says, with the kind alone. Whether a notification is shown is the phone's: the rules call a role lost "quiet".
- **A reminder is sent at most once.** The mark is written first, by a writing that fails if the mark is there; a message that then fails to leave is not sent again.
- **The sweep rides on the tick,** at one minute of the day, so the project keeps one scheduled job of its three free ones.
- **A deletion that was cut short after its record went** finishes when asked again, because the sign-in is still there to ask with. Asking to enter in that gap would make a new, empty account, which the finished deletion then removes.
- **The address of Google's photo is emptied only where a function can reach it.** The profile's own field is emptied at the first request and stays empty after the next sign-in. The provider's part of the same record keeps its copy, in the emulator at least, and Firebase's administrator's library has no way to empty that part without unlinking the provider. The functions never read it; whoever holds the console can. The plan's "Nobody, once emptied" is true of everyone but the console's holder. Step 11 looks at what the real service keeps.
- **`@firebase/rules-unit-testing` was not added.** The plan named it for the tests. The test program speaks plain HTTP instead, as anyone on the internet could, with the emulator's unsigned tokens: no library was added to `firebase/functions/package.json` at all.

### The plan's "not checked" marks

| The plan said | Now |
|---|---|
| "that such a [`demo-`] name can reach nothing real is **not checked** on a page" (part 5) | **Checked, and true.** "A demo Firebase project has no real Firebase configuration and no live resources"; "your apps and code interact with emulators *only*" ([emulator: Functions](https://firebase.google.com/docs/emulator-suite/connect_functions), [emulator: Authentication](https://firebase.google.com/docs/emulator-suite/connect_auth), "Choose a Firebase project"). The tool says the same at every start: "attempts to access non-emulated services for this project will fail" |
| "Whether it [the emulator] carries claims is **not checked**" (part 5) | **Checked by trying, and it does.** A claim set by a function is on the token after the phone renews it, and the database's rules read it. Firebase's page does not say so either way |
| "Which version of `firebase-admin` brought `fid` is **not checked**" (step 7) | **Checked.** 14.1.0, 24 June 2026: "Added `FidMessage` and `FidMulticastMessage` types as replacements", and it "Deprecated the `token` property" ([release notes](https://firebase.google.com/support/release-notes/admin/node)). The pinned 14.5.1 has it, and the functions address a phone by `fid` |
| "As engineering knows them, the tools are a managed export of the database and an export of the sign-ins from the command line; **not checked**" ("Leaving Firebase later") | **Checked.** `gcloud firestore export gs://BUCKET`, for "projects with billing enabled", into a Cloud Storage bucket, at "one read operation per document exported" ([Firestore: export and import](https://firebase.google.com/docs/firestore/manage-data/export-import)); `firebase auth:export ACCOUNT_FILE --format=json` ([Firebase CLI: auth](https://firebase.google.com/docs/cli/auth)). **New from it:** the database's export needs a storage bucket, which the project may not have. It is a line of the yes below |
| "It needs ... JDK version 25 or higher" (part 5) | Read again and so ([emulator suite](https://firebase.google.com/docs/emulator-suite/install_and_configure)). Run on 27; the script names it, since this Mac's default is 17 |
| "No sign-in: only the Hosting emulator asks for one" (part 5) | Read again and so: "The other emulators do not require login." The run goes further and gives the tool an empty folder for its settings, so it holds no sign-in at all |
| "without one [`.secret.local`] the emulator tries to reach your production secrets" (part 5) | Read again and so. Found in building: the emulator loads every function of the folder, today's three too, so the made-up file also holds made-up values for the recitation's two secrets, though nothing calls it |
| "Whether Firebase's Android libraries run under Robolectric" (step 10); what the libraries add to the app; where a sign-in is kept on the phone; the troubleshooting page | **Still not checked:** the app's side |
| The prices, the stores' pages, the sheet's look, Apple | **Still not checked:** not this half's |

Also found, that the plan did not ask:

- **The emulator needs the functions to load without waiting.** It loads them with `require`, which refuses a module that awaits at its top. The accounts' functions are therefore loaded with `require` inside the emulator.
- **The emulator writes two files of its own** beside the functions (`.env.local`, a debug log). Both are git-ignored, and the run removes them.
- **Listing documents over HTTP comes in pages.** A first version of "read everything" read one page; under load the emulator gave a short one and a test caught it. It reads every page now.

## The seam's contract

The contract (`RealtimeContract`, `:core:testing`) has 36 promises and is run over the seam's Kotlin interfaces. **None of them was run here:** nothing stands between those interfaces and Firebase until the app's side is built. What can be said is which promises the service, as built, would keep its part of.

| Promises | The service's part, as built |
|---|---|
| **Kept, and shown from outside in the emulator: 18.** Of the session: a first sign-in gives an account with no name yet; an owner's account is not deleted; a deleted account is gone at once, found by nobody, its request gone. Of the account: the name; the picture and the unchanging number. Of the house: the list, the finding, the record and the parts by role; a person found by name, number and whole email and shown as the finder's role may see them; the roles a person can be given; every refused change of role; a role given at once and first in the record; a part open for nobody, some or everyone. Of the request to recite: all seven | The answers are the rules' own. Three things are the app's side to add around them: a signed-out phone answers from the shared rules without asking; the finding is asked with how (a number, an email, a name), which the app can tell from the text; the record and the list are asked for, not listened to, since no phone may read them |
| **Kept in part: 2.** "Signed out, everything asked of an account needs one" names unblocking a person, which is not built (the blocked list comes with the live). "The pass into a live's voice" is shown over a made-up live only; the pass into a request's room is whole | |
| **Wholly the app's side: 5.** A phone starts signed out; a closed sheet; signing in twice and out twice; signing out leaves nothing on the phone; a service that cannot be asked is said with its cause | Nothing to keep on the service's side, but that signing out takes the phone's address off |
| **Wait for what is not built: 11.** The schedule's three (a live set, a reminder as one phone's own, the lives on air first) and eight of the live's nine | The live and the setting of a live are not in this trial. The reminders' messages are |

The plan's step 10 counted seventeen promises that "speak only of what this trial builds" and would run them over the emulators. That run needs the app's Firebase side and is the next piece's. What it will need from this one is in place: a house on the emulators that a test can fill and empty, a clock a test can move (each request may carry the moment, in the emulator only), and a service that can be made unreachable by stopping it.

## How nothing real was touched

- **The project's name is made up:** `demo-albayt`, written on every command of `firebase/emulator.sh` and as a fixed word in the test program. The real project's id is in no new file.
- **The tool was given no sign-in.** The Firebase tool on this Mac is signed in as the owner. Each run points it at an empty folder for its settings, and unsets every variable a key of Google's could come from.
- **No command that reaches a project was run:** no deploy, no `use`, no `login`, no command for secrets, apps or databases.
- **The secrets are made up** afresh at each run, in `firebase/functions/.secret.local`, which `.gitignore` covered before the file was first made, and which the run removes when it ends, however it ends.
- **Every address is on `example.com`,** and every name, id and number is made up by the tests.
- **Downloads:** the functions' packages from npm, as they are pinned; the Firestore emulator's own file, by the tool; and Node, Yarn and the test runner's packages, by the Kotlin plugin. Nothing was sent anywhere.

## What the yes is asked for

The plan's list (part 1), as it now stands. Lines 0 to 6, 8, 11, 12 and 14 are as they were; line 1 is answered (Belgium) and line 2 is answered. **Changed or new:**

| # | Step | What changed |
|---|---|---|
| 7 | Put the rules on the database, **and one index** | The daily sweep asks for the phones not seen for two months across all accounts, which needs an index (`firebase/firestore.indexes.json`). Both are named in `firebase.json` by the change that deploys them, not before. Undone by putting the earlier rules back and deleting the index |
| 8 | Write the owners' record | Its shape is now fixed: the document `private/owners`, with `top` (one email, text) and `others` (a list of emails; empty is fine). Written before your first sign-in, or you are a member until your next one |
| 9 | Deploy the functions | Four as planned: `account`, `house`, `voicePass`, `tick`, in Belgium beside the database. **Before it,** a reviewed change lifts the three guards, and the deploy gains a step that builds the rules' package with Gradle. **If line 10 is struck, three are deployed,** since `voicePass` cannot be deployed without its two secrets |
| 10 | Two secrets for the voice server | As before, and now tied to `voicePass` as above |
| 13 | One real sign-in, a role given and taken, a reminder, the test account deleted | **And what the emulator could not show:** an expired token refused and another project's token refused; the times; that a reminder and "it has begun" arrive once each; the sweep's index accepted; a first answer's time; what the provider's part of the sign-in keeps of the photo's address |
| 13a | **New.** The way out on the real project, before the test account is deleted | `firebase auth:export` writes the sign-ins to a file on your Mac, deleted after. The database's export needs a Cloud Storage bucket, which is a new thing in the project, made in Belgium for one export of a few kilobytes and deleted after; its price was not read. **Can be struck:** the emulator's rehearsal read the same format |

**Also yours, though not a switch:** [ADR 0055](../adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md), proposed. Merging this half's change accepts its build side for now: `:core:live` is also built and tested for Node, and the build fetches Node, Yarn and a test runner by itself. Nothing in the app changes with it.

**Answered since** (the owner, 26 December 2026, as it reached engineering through the main session): yes to every line, with line 10 struck until the voice's trial, so three functions are deployed and not four; and question 3, below.

**Still open from the plan and met again here:** question 14 (the words about deletion: what remains is exactly a taken number and the record's lines with a mark, and Google's backups); question 18 (how long the record is kept: nothing sweeps it yet).

## The full name (question 3, answered)

The owner's answer, as it reached engineering: the provider's full name is kept, has its row in «ما نحفظه عنك», and may be copied into the database so that a search finds it. Proposed as [ADR 0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md), since ADR 0054's list of an account's record did not have it.

- **Where it is kept.** In the account's own record, `accounts/{id}`: `fullName`, as the provider gave it and kept as the rules keep any name, and `fullNameKey`, the same without its letters' case, which is what a search looks for. That record is read by its person alone, as before; no other document holds a full name, and a test reads every document for it.
- **It follows the provider.** It is copied at the first request after each sign-in. Found in building: Firebase's own profile keeps the first name it was given and does not follow a change at Google; the provider's part of the sign-in does. So the name is read from the provider's part. This answers the plan's "whether Firebase's copy follows at the next sign-in is not checked": in the emulator, the profile's does not and the provider's part does.
- **Found by it.** `house` finds a person by the whole full name, whatever its letters' case, and never by a part of it. The answer no longer asks Authentication for anyone's name; it asks it for emails only, and only for an owner.
- **It goes with the account.** It is in the record, so deleting the account deletes it; the deletion's test already looked for the full name in everything that is left.
- **Who is shown it is the rules' to say, and here the answer and the rules differ.** The answer as it reached engineering says "shown to owners only". The rules of `:core:live` (`seesFullNames`), ADR 0041, the seam and its contract give it to an owner and a «مشرف أول». **The functions follow the rules as they are,** because who sees what is never a function's own to decide, and changing a shared rule on a retelling is not engineering's to do. If owners alone is what he means, it is one line of `:core:live` with its tests and pages, and the functions follow without a change. Until he says, a «مشرف أول» is shown full names, as ADR 0041 decided.
- **The row in «ما نحفظه عنك»** is the app's, and is owed with the app's Firebase side (`design-requests.md`, "Decided, not asked"). Its second line must say who sees it, which waits on the point above.
- **Tests:** in the emulator, the name kept, following the provider, read by its person alone, in no other document, and found by owners and a «مشرف أول» and by nobody else.

## The real project, step by step

**Nothing below had been run when it was written.** It is written for the main session, which runs each step on the owner's word for that step, and for the owner, who does the steps that need his Google account. The words the tool prints were read in the pinned tool's own code (`firebase-tools` 15.38.1); they were not seen on the real project by whoever wrote this page.

### What was done (26 December 2026)

As the main session reported it the same day; it ran the steps, and the owner did those that are his. Written here because no other page records it, and the public pages rest on it ([public-pages.md](../specs/public-pages.md)). Nothing in this list was run or read from the project by the one who wrote it down.

- **The database is in Belgium.** The Firestore API was switched on and the database made in `europe-west1` by the owner's own hand at 08:41 UTC, with the rules and the one index right after (lines 6 and 7).
- **The four signing fingerprints** were registered that morning (line 5).
- **Google's sign-in is enabled,** by the owner, and left "In production" by his choice (lines 3 and 4): any Google account can sign in, and the limit on who is offered the way in is the app's own ([screens/account.md](../specs/screens/account.md), "Who is offered the way in").
- **`account`, `house` and `tick` are deployed, in `europe-west1`, by name, three times that day** (line 9): first at about 11:55, Amman time; again at about 17:40, from `main` at #343 (the asks `open` and `requests`, the record's lines with pictures, a request's steps answering `page`, `Write` taking a line's name); and again at about 18:45, from `main` at #344 (`house` no longer keeps or gives a request's riwayah). So the "not deployed" marks above, for what the request to recite and the riwayah's striking added to `house`, are answered: both are on the real project.
- **The three older functions were never touched:** `recitation`, `forgetInstall` and `announceUpdate` are where they were, in `us-central1`.
- **The requests to `account` and `house` are kept out of Google's log** (line 11): the exclusion `accounts-requests` was added at about 11:55, Amman time, and read back. It drops the requests' lines of those two functions in `europe-west1`, as `forget-install-requests` does for `forgetInstall`.
- **The owners' record** was first written without its `top` field (line 8), found so when the owner signed in and was a member, and corrected by the main session at about 13:05; since then he is the top owner.
- **A clean-up policy** deletes the functions' images in `europe-west1` that are older than a day (line 9's one question).
- **Not done:** `voicePass` and its two secrets are not deployed (line 10, struck). No storage bucket was made (line 13a's export of the database was not run).
- **Not recorded here,** because it was not reported: the budget alert (line 0), the settings file's step (line 12; a published build signs in, so it has its settings), and line 13's own list beyond the owner's first sign-in.

**Three things to know first.**

- **A deploy of rules makes a missing database by itself, with no question, in the United States.** Read in the tool's code: `firebase deploy --only firestore` on a project with no database creates `(default)` in `nam5` unless `firebase.json` names a place. The database's place can never be changed and becomes the project's default place for good. So `firebase.json` now names Belgium, and the script's step `rules` first looks at the database and refuses unless it is there and in Belgium. **Never run `firebase deploy` for the database by hand.**
- **Never deploy every function.** The steps deploy `account`, `house` and `tick` by name. Today's three functions are not named and are left as they are.
- **Every step is `firebase/deploy-accounts.sh <step> --project quran-community-380a5`,** run from the repository's root in a terminal. It says what it will do and what undoes it, and does nothing until `yes` is typed. With `--plan` at the end it only says it. It refuses any other project.

**How the script itself was tried,** since it could not be tried on the project: with a stand-in in place of the Firebase tool that only writes down what it was asked, and an empty folder for the tool's settings. Every step names the project on every command and refuses any other; with no terminal no step does anything; typed at a made-up terminal, `yes` runs the step's commands in their order, anything else stops it, and a database that is missing or elsewhere stops `rules` before any deploy (`functions/test/deploy-script.test.ts`, `log-exclusion.test.ts`). With this change the emulator's tests are 52 of 52 and `npm test` is 35 of 35. **Not tried, and it cannot be from here:** the real tool's answers. The step `rules` reads the database's place from the tool's answer as its code writes it; if the answer has another shape, the step refuses, which is the safe side.

What a deploy holds, read from the built code (`firebase/deploy-accounts.sh listing --project quran-community-380a5`; it reaches no project):

```
account         europe-west1  callable   at most 5 at once, 60 s    [new]
announceUpdate  us-central1   callable   at most 1 at once, 180 s   [deployed today; this change leaves it as it is]
forgetInstall   us-central1   callable   at most 2 at once, 30 s    [deployed today; this change leaves it as it is]
house           europe-west1  callable   at most 5 at once, 60 s    [new]
recitation      us-central1   callable   at most 5 at once, 30 s  secrets: QF_CLIENT_ID, QF_CLIENT_SECRET  [deployed today; this change leaves it as it is]
tick            europe-west1  scheduled  at most 1 at once, 50 s  "every 1 minutes"  [new]
```

"Deployed today" is what the repository's own pages say is deployed; this listing asks no project. The tool's own dry run, which does ask the project, is part of the steps `rules` and `functions`.

### In order

| # | Who | What | It worked when | Undone by |
|---|---|---|---|---|
| 0 | The owner | The billing page: a budget alert at a small amount | An email arrives when a mark is passed. It stops nothing | Deleting the alert |
| 3 | The owner | Switch on Google's sign-in ([below](#the-owners-steps)) | Authentication, "Sign-in method" shows Google as "Enabled" | Switching the provider off. Accounts already made stay until deleted |
| 4 | The owner | Keep Google's sign-in in testing, with your own account on its list ([below](#the-owners-steps)) | The page says "Testing", and your address is under "Test users" | Taking a name off |
| 5 | The main session, with whoever holds the keys' passwords | The fingerprints of the release key and of this Mac's developer key ([below](#line-5-the-fingerprints)) | `apps:android:sha:list` shows both, SHA-1 and SHA-256 | `apps:android:sha:delete` |
| 6 | The main session | `firebase/deploy-accounts.sh database --project quran-community-380a5` | "Successfully created", then a table whose "Location" is `europe-west1` | The database can be deleted. **Its place cannot be changed** |
| 7 | The main session | `firebase/deploy-accounts.sh rules --project quran-community-380a5` | "The database is in europe-west1."; a dry run that ends "Dry run complete!"; then, after the second `yes`, "released rules firestore.rules to cloud.firestore", "deployed indexes in firestore.indexes.json successfully for (default) database", "Deploy complete!". Rules take "several minutes to fully propagate" | Deploying the earlier rules; the index is deleted in the console (Firestore, Indexes) |
| 8 | The owner | The owners' record ([below](#the-owners-steps)) | The document `private/owners` shows `top` with your address and `others` as an empty list | Deleting the document |
| 9 | The main session | `firebase/deploy-accounts.sh functions --project quran-community-380a5` | Gradle builds the rules; the listing above; "Dry run complete!"; then, after the second `yes`, a "Function URL" line for `account` and for `house`, each in `europe-west1`, and "Deploy complete!". **The first time, the tool asks one question** of its own: "How many days do you want to keep container images before they're deleted?" The functions' images are kept in a store in Belgium that this deploy makes; one day is the tool's own offer and keeps it small | `npx --prefix firebase/functions firebase functions:delete account house tick --region europe-west1 --project quran-community-380a5` |
| 9a | The main session | Ask the functions and the database from outside, with no sign-in ([below](#from-outside-with-no-sign-in)) | Each answers as written there | Nothing to undo |
| 11 | The main session | `firebase/deploy-accounts.sh logs --project quran-community-380a5` | It prints the project's exclusions, `forget-install-requests` among them, and the one to be added; after the second `yes`, "Added 'accounts-requests'" | `node firebase/functions/scripts/log-exclusion.mjs quran-community-380a5 delete accounts-requests` |
| 12 | The main session | `firebase/deploy-accounts.sh settings /a/path/outside/the/repository/google-services.json --project quran-community-380a5` | A list of the Android apps, then "App configuration is written in" and the path. With several apps the tool asks which; the app is `app.albayt` | Deleting the file |
| 13 | The owner | One real sign-in, a role given and taken, a reminder, the test account deleted ([below](#the-owners-steps)) | **Not possible yet:** no build of the app signs in | It undoes itself |
| 13a | The main session | The way out: `firebase auth:export`, and the database's export if a bucket is wanted | `scripts/way-out.ts` finds the test person by Google's id | Deleting the files, and the bucket |
| 14 | The owner | Say whether what was switched on stays | | |

Line 10 was struck until the voice. **Since 27 December 2026 it is a step of its own, `voice`,** with three secrets and two functions (`voicePass`, `voiceProgram`), and the rules and the three functions are deployed again before it: the steps in order, with their commands, are in [the voice server's page](voice-server.md#the-real-project). None of them was run by whoever wrote them.

**What line 9 also makes in the project,** which the plan's list did not name, read in the tool's code: the Cloud Scheduler API is switched on if it was off (the project has had no scheduled job), and the functions' images get a store in Belgium with a rule for cleaning it. A dry run, by the tool's own words, "may still enable APIs on the target project".

**If a step fails,** nothing is half-done that the next run cannot finish: a deploy can be run again. If a function answers `Unexpected`, its own log says a fixed word and the tool's log says why; as with `forgetInstall` (ADR 0048), the functions' own account may be refused an act, and a role for it is then one more line to ask the owner for.

### Line 5, the fingerprints

Not in the script: a key's password is typed by whoever holds it, and is written nowhere. A fingerprint is not a secret.

```bash
npx --prefix firebase/functions firebase apps:list ANDROID --project quran-community-380a5     # the id of app.albayt
keytool -list -v -keystore <the release keystore> -alias <its alias>                           # asks the password; prints SHA1 and SHA256
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey                    # this Mac's developer key
npx --prefix firebase/functions firebase apps:android:sha:create <the app's id> <a fingerprint> --project quran-community-380a5   # once for each of the four
npx --prefix firebase/functions firebase apps:android:sha:list <the app's id> --project quran-community-380a5
```

### From outside, with no sign-in

After line 9. These are what anyone on the internet can ask; they show that the deployed functions and rules are the tested ones as far as that can be shown before a sign-in exists. `URL` is the "Function URL" the deploy printed for each function.

```bash
# A request with no sign-in is refused before anything is read.
curl -s -X POST "$URL" -H 'Content-Type: application/json' -d '{"data":{"ask":"enter"}}'
#   {"error":{"message":"NeedsAccount","status":"UNAUTHENTICATED"}}

# A made-up token, which the emulator would have taken, is refused by the real thing.
curl -s -X POST "$URL" -H 'Content-Type: application/json' -H 'Authorization: Bearer made.up.token' -d '{"data":{"ask":"enter"}}'
#   {"error":{"message":"Unauthenticated","status":"UNAUTHENTICATED"}}

# The database: what nobody reads is refused (403); what everyone reads is allowed, and is not there yet (404).
D='https://firestore.googleapis.com/v1/projects/quran-community-380a5/databases/(default)/documents'
curl -s -o /dev/null -w '%{http_code}\n' "$D/private/owners"      # 403
curl -s -o /dev/null -w '%{http_code}\n' "$D/accounts"            # 403
curl -s -o /dev/null -w '%{http_code}\n' "$D/house/parts"         # 404
curl -s -o /dev/null -w '%{http_code}\n' -X PATCH "$D/accounts/someone" -H 'Content-Type: application/json' -d '{"fields":{}}'   # 403
```

An expired token and one made for another project need a real sign-in to make, and wait for line 13.

### The owner's steps

Written so that they can be followed on a phone or a laptop. The pages are Google's and their words change; where a word differs a little, the step is the same.

**Line 3. Switch on Google's sign-in.**

1. Open [console.firebase.google.com](https://console.firebase.google.com) and choose the project (its name on the page may be the old one; its id ends in `380a5`).
2. In the menu: Build, then Authentication. Press "Get started" if it is shown.
3. Open the tab "Sign-in method". Press "Google".
4. Turn on "Enable".
5. "Public-facing name for project": type البيت.
6. "Support email for project": choose the address you answered for question 2.
7. Press "Save". Google now shows as "Enabled".

Nothing else on that page is pressed: not "Upgrade", not "Phone", not any other provider.

**Line 4. Keep it in testing.**

1. Open [console.cloud.google.com](https://console.cloud.google.com), with the same project chosen at the top.
2. In the search at the top, type "Google Auth Platform" and open it. Open "Audience".
3. Under "Publishing status" it must say "Testing". If it says "In production", press "Back to testing". Do not press "Publish app".
4. Under "Test users", press "Add users", type the Google address you will sign in with, and save.

Only the people on that list can sign in. Which state Google leaves this page in after line 3 was not checked: look, and leave it in testing.

**Line 8. The owners' record.** After line 7.

1. In the Firebase console: Build, then Firestore Database, the tab "Data".
2. Press "Start collection". "Collection ID": `private`. Next.
3. "Document ID": `owners` (type it; do not press "Auto-ID").
4. First field. "Field": `top`. "Type": string. "Value": the Google address you will sign in with, whole.
5. Press "Add field". "Field": `others`. "Type": array. Leave it with nothing in it.
6. Press "Save".

It must read exactly so, with these names in small letters:

```
private            (collection)
  owners           (document)
    top:    "the address you sign in with"      (string)
    others: []                                  (array, empty)
```

Your address is then in one document that no phone can read, and in no file. The first time that address signs in, its account is the top owner. Another owner is made later by adding their address to `others`.

**Line 13. The real sign-in.** It needs a build of the app that signs in, which is the next piece of work; this page is changed when it exists. What you will do then, in a quarter of an hour:

1. Sign in on your phone with the address of line 8. حسابي shows you as an owner.
2. A second Google account, added to line 4's list, signs in on another phone. From «إدارة البيت» give it «قارئ», then take it away. Both phones show the change; engineering writes down how long each took.
3. Ask to be reminded of a test live, and see the reminder arrive.
4. On the second phone: حسابي, «احذف حسابي».
5. In the console, look: under Authentication, "Users", the second account is gone; under Firestore, `accounts` has no document of it, `numbers` still has its number with nothing in it, and `record` has its lines with `(deleted)` in its place.

## How to run it

```bash
./gradlew :firebase:rules:toFunctions     # the live's rules, as the functions import them
cd firebase/functions && npm ci           # once
cd .. && ./emulator.sh                    # the emulators, their tests, and the reading of the output
```

The output is kept in `firebase/.trial/`, which git ignores.
