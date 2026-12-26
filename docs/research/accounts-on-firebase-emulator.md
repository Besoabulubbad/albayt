# Trial 3, first half: accounts and roles in the Firebase emulator

- **Date:** 2026-12-26
- **What this is:** the result of the first half of the third trial of stage 5: everything of [the plan](accounts-on-firebase.md) that an emulator can prove, built and run on this Mac. It is not the trial's whole result. The second half is the real project, after the owner's yes, and the trial's decision follows that.
- **For the owner:** "In one page" and "What the yes is asked for".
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

**Three guards keep it in the emulator** until the owner's yes:

1. `firebase.json` names neither the database's rules nor the index: no deploy of today carries them.
2. `npm run build`, which a deploy runs, leaves `src/accounts` out. The accounts' functions are not in what is uploaded.
3. `index.ts` makes them only inside the emulator suite. Outside it nothing asks for the voice server's secrets and no scheduled job is declared.

A test holds the second and third: it builds the functions as a deploy does, loads them as Google's servers would, and finds today's three functions and nothing else (`test/guard.test.ts`).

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
| Finding a person by their full name | The full name is only in Authentication, which cannot be searched by a name. It would have to be copied into the database, which the plan's open question 3 has not decided. Found by the name people see, the account number and the whole email | The owner's answer to question 3 |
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

**Still open from the plan and met again here:** question 3 (the full name: kept, and whether it may be copied into the database to be searched); question 14 (the words about deletion: what remains is exactly a taken number and the record's lines with a mark, and Google's backups); question 18 (how long the record is kept: nothing sweeps it yet).

## How to run it

```bash
./gradlew :firebase:rules:toFunctions     # the live's rules, as the functions import them
cd firebase/functions && npm ci           # once
cd .. && ./emulator.sh                    # the emulators, the 51 tests, and the reading of the output
```

The output is kept in `firebase/.trial/`, which git ignores.
