# Trial 3, planned: accounts and roles on Firebase

- **Date:** 2026-12-26
- **What this is:** the plan of the third trial of stage 5 as [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md) changed it. Nothing was built, run or switched on to write it. It is not the trial's result; that is written here when the trial has run, and its ADR follows.
- **The first half has run** (26 December 2026): everything an emulator can prove, with nothing real touched. Its result is [accounts-on-firebase-emulator.md](accounts-on-firebase-emulator.md), which also says where this plan was wrong and how the list of part 1 now stands. Where it checked one of this page's "not checked" marks, the mark below says so.
- **For the owner:** part 1 is the list to answer. Part 2 is the money. Part 6 is the privacy review you asked for. The rest is for whoever runs the trial.
- **For the helper:** parts 3 to 5 and 7. Each open point has a recommendation; take it unless the owner has answered otherwise.

**What it rests on.** In the repository: ADR 0054, [0040](../adr/0040-roles-and-access.md), [0039](../adr/0039-usage-data-v10.md), [0048](../adr/0048-firebase-on-android-usage-counts-and-crash-reports.md), [0049](../adr/0049-the-word-that-a-version-is-published.md), [0007](../adr/0007-recitation-audio-quran-foundation.md); [realtime.md](../specs/realtime.md), [live-rules.md](../specs/live-rules.md), [stage-5-map.md](../specs/stage-5-map.md) ("The three trials" and "His decisions"); `firebase/` as it is; `gradle/libs.versions.toml`; `iosApp/`; `CLAUDE.md`.

**How the outside pages were read.** Each was fetched on 26 December 2026 and its address stands beside the claim it supports. The pages are not kept by version, so "at the pinned version" could be held only where a page names one: Firebase's Android page for Google sign-in shows `firebase-bom:35.3.0`, which is the project's pin. A claim marked **not checked** was not read on any page; it is a question for the trial, never a fact. The pages were read through a tool that answers questions about a page; whoever runs the trial opens a page again before leaning on one of its numbers.

**What is there today** (read from the tree):

- The Firebase project is `quran-community-380a5` (`firebase/.firebaserc`), on Blaze (ADR 0005).
- Three functions, all callable, all 2nd generation, Node 22, in `us-central1`: `recitation`, `announceUpdate`, `forgetInstall` (`firebase/functions/src/index.ts`). No region is set in the code; the addresses the app and the tooling call are `us-central1-quran-community-380a5.cloudfunctions.net/…`.
- Pinned there: `firebase-functions` 7.4.0, `firebase-admin` 14.5.1, `firebase-tools` 15.38.1.
- Two secrets in Secret Manager: `QF_CLIENT_ID`, `QF_CLIENT_SECRET` (ADR 0007).
- `firebase/firebase.json` has functions only: no database, no rules, no emulators.
- On Android: Analytics, Crashlytics and Installations inside `:core:firebase`, and Cloud Messaging in the handed-out app for the update's word (topics `updates`, `updates-early`), under Firebase's Android list of versions 35.3.0. The app calls its functions with its own HTTP client, not Firebase's functions library.
- On the iPhone: no Firebase at all. `iosApp/` has no package and no capability; its team id is empty.
- Not in the version catalogue yet, though `docs/tech-stack.md` names them: Credential Manager and Google's sign-in library.

## 1. What would be switched on

In the order it would be done. Every line can be struck. **Who:** "you" is a step that needs your Google account in a browser; "engineering" is done from the Firebase tool on your Mac, which is already signed in as you, and only after your yes to that line.

Lines 0 to 2 are yours to think about at any time. Nothing from line 3 on is done until everything in part 5 has passed in the emulator, so that the yes is asked once, late, with results in hand.

| # | Step | Who | What it changes in the project | Undone by | Cost at rest |
|---|---|---|---|---|---|
| 0 | Look at the billing page: is there a budget alert? Set one at small amounts if not | You | Emails to you when spending passes a mark. It stops nothing | Deleting it | None |
| 1 | Choose where the database lives (open question 1) | You | Nothing yet; line 6 uses the answer | Not after line 6 | None |
| 2 | Choose the email people see on Google's sign-in sheet (open question 2) | You | Nothing yet; line 3 uses the answer | Changing it later | None |
| 3 | Switch on Authentication with the Google provider, with the name «البيت» and that email | You | People can be signed in to the project. Google makes the sign-in's clients in the project | Switching the provider off. Accounts already made stay until deleted | None |
| 4 | Keep Google's sign-in in "testing", with your own Google account on its list | You | Only the people on that list can sign in | Taking a name off | None |
| 5 | Give Firebase the fingerprints of two signing certificates of `app.albayt`: the release key and this Mac's developer key | Engineering | Google accepts sign-ins from apps signed with those keys | `apps:android:sha:delete` | None |
| 6 | Create the database (Cloud Firestore), locked, in the place of line 1 | Engineering | The project has a database. **Its place can never be changed, and it becomes the project's default place for good** | The database can be deleted; the place cannot be changed | None while under 1 GiB |
| 7 | Put the rules on the database: nothing is written from a phone, and each reading is named | Engineering | Who may read what | Putting the earlier rules back | None |
| 8 | Write the owners' record: one line, your sign-in email | You, in the console | The first owner is named. It is in no file of ours | Deleting the line | None |
| 9 | Deploy four functions: `account`, `house`, `voicePass`, and `tick`, which runs each minute | Engineering | Three new addresses anyone can call (each checks who asks), and one scheduled job | `functions:delete` | None for the three. `tick` uses 43,200 of 2,000,000 free runs a month and one of three free jobs |
| 10 | Two secrets for the voice server's trial key (`LIVEKIT_API_KEY`, `LIVEKIT_API_SECRET`). Can wait for trial 2 | Engineering | Four secrets in the store instead of two | `functions:secrets:destroy` | None up to six; 0.06 USD a month for each beyond |
| 11 | Keep the callers' addresses of those functions out of the log, as was done for `forgetInstall` (open question 10) | Engineering | One line in the project's logging | Removing it | None |
| 12 | Fetch the app's new settings file and put it with your other files | Engineering | Nothing in the project. A file on your Mac | Putting the old file back | None |
| 13 | One real sign-in on your phone, a role given and taken, a reminder, and the test account deleted | You, a quarter of an hour | A handful of records, then none | It undoes itself | None |
| 14 | After the trial: say whether what was switched on stays, or is taken down until it is built for real | You | As you say | | None |

**Not in this trial, so that you see what follows it.** Each is asked for when its work comes.

- **Apple.** The paid developer membership, an app id with "Sign in with Apple", a services id, a key, and a key for notifications. Only you can do these.
- **Opening Google's sign-in to everyone.** Until then only the people on line 4's list can sign in. It needs a page of ours on a domain of ours that says what is kept.
- **App Check** (a proof that a request comes from our app). It waits for Google Play.
- **A web address where a person can ask for their account to be deleted** without the app. Google Play asks for one.
- **The iPhone app's Firebase** (ADR 0054 already decided it).

**What each line rests on.**

- Line 0: "Budget alerts do not pause services" ([Firebase: avoid surprise bills](https://firebase.google.com/docs/projects/billing/avoid-surprise-bills)). Whether the project has one today is **not checked**: only your billing page says.
- Line 3: the provider is enabled in the console's sign-in methods, or with `firebase deploy --only auth` ([Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin), [Firebase CLI](https://firebase.google.com/docs/cli)). The tool's way writes the name and the email into `firebase.json`, and no email of yours belongs in the repository, so the console is recommended. Whether the clients Google makes can be deleted afterwards is **not checked**.
- Line 4: "Projects configured with a user type of External are available to any user with a Google Account"; in testing the app "is only available to users you add to the list of test users", with a user cap ([Google Auth Platform](https://support.google.com/cloud/answer/15544987), [brand verification](https://developers.google.com/identity/protocols/oauth2/production-readiness/brand-verification)). Which state Firebase leaves it in when the provider is switched on is **not checked**; the line is "look, and leave it in testing".
- Line 5: "Specify your app's SHA-1 fingerprint" ([Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin)); the tool has `apps:android:sha:create`, `:list` and `:delete` ([Firebase CLI](https://firebase.google.com/docs/cli)); the fingerprint is read with `keytool -list -v` and the key's password ([Google: client authentication](https://developers.google.com/android/guides/client-auth)). The fingerprint is not a secret. The SHA-256 is added too, for App Check later ([App Check: Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider)).
- Line 6: `firebase firestore:databases:create DATABASE_ID --location REGION_NAME` ([Firestore: manage databases](https://firebase.google.com/docs/firestore/manage-databases)); "once you provision a database instance, you cannot change its location setting", and the default database also fixes the project's "location for default Google Cloud resources", which is immutable ([Firestore: locations](https://firebase.google.com/docs/firestore/locations)). A deleted database's name can be used again after five minutes, but the project's default place stays.
- Line 7: rules are deployed with the tool from a file named in `firebase.json`, and "take a period of several minutes to fully propagate" ([Firebase: manage and deploy rules](https://firebase.google.com/docs/rules/manage-deploy)).
- Line 9: deploying needs Blaze, which the project is on ([Functions: get started](https://firebase.google.com/docs/functions/get-started?gen=2nd)); "each Cloud Scheduler job costs $0.10 (USD) per month" with "an allowance of three jobs per Google account, at no charge" ([Functions: schedule](https://firebase.google.com/docs/functions/schedule-functions?gen=2nd)). The project has no scheduled job today. If Google refuses the functions an act (as it did for `forgetInstall`, ADR 0048), one more line is asked for: a role for the functions' own account.
- Line 10: "Secret Manager allows 6 active secret versions at no cost" ([Functions: configure your environment](https://firebase.google.com/docs/functions/config-env?gen=2nd)); 0.06 USD a version a month beyond, counted across the billing account ([Secret Manager pricing](https://cloud.google.com/secret-manager/pricing)). A secret set again makes a new version; the old one is destroyed in the same step.
- Line 12: `apps:sdkconfig` prints the file ([Firebase CLI](https://firebase.google.com/docs/cli)); after the provider is on, the file "now contains the OAuth client information required for Google sign-in" ([Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin)). The copy in the repository's secrets is changed only when a version that signs in is released, which is not this trial.

## 2. What it costs

**In one line:** nothing at 100 people, nothing at 1,000, and about 1.5 USD a month at 10,000, for accounts, roles, the schedule and the reminders as used below. The live's own traffic is not in these numbers (see "What could make a bill appear").

### The free allowances and the prices used

| Product | Free on Blaze | Beyond it | Read on |
|---|---|---|---|
| Authentication | Sign-in with Google or Apple: the page's limit for a project that is not upgraded to "Identity Platform" is "Unlimited"; 50,000 people a month if it is | 0.0055 USD a person a month from 50,000 | [Firebase Auth](https://firebase.google.com/docs/auth), [Firebase pricing](https://firebase.google.com/pricing), [Identity Platform pricing](https://cloud.google.com/identity-platform/pricing) |
| Firestore | 50,000 readings, 20,000 writings and 20,000 deletions **a day**; 1 GiB kept; 10 GiB sent a month. For one database in the project | 0.03, 0.09 and 0.01 USD for each 100,000 | [Firebase pricing](https://firebase.google.com/pricing), [Firestore pricing](https://cloud.google.com/firestore/pricing) |
| Functions | 2,000,000 runs a month; processor and memory time (below); 5 GB sent | 0.40 USD a million runs; 0.000024 USD a processor-second; 0.0000025 USD a GiB-second | [Firebase pricing](https://firebase.google.com/pricing), [Cloud Run pricing](https://cloud.google.com/run/pricing) |
| Cloud Messaging | No cost | | [Firebase pricing](https://firebase.google.com/pricing) |
| Secrets | 6 versions, 10,000 readings a month | 0.06 USD a version; 0.03 USD for 10,000 readings | [Secret Manager pricing](https://cloud.google.com/secret-manager/pricing) |
| Scheduled jobs | 3 for the account | 0.10 USD a job a month | [Functions: schedule](https://firebase.google.com/docs/functions/schedule-functions?gen=2nd) |
| The functions' stored images | 500 MB | Google Cloud's price, **not checked** | [Firebase pricing](https://firebase.google.com/pricing) |

- **Two pages give the functions' free time differently:** Firebase's says 400,000 GB-seconds and 200,000 CPU-seconds a month; Cloud Run's, which is what a 2nd-generation function runs on, says 180,000 vCPU-seconds and 360,000 GiB-seconds. The smaller of each is used below.
- **Firestore's prices differ by place.** The table that was read carried no place's name, so the three prices above are **not checked** for any one location.
- **Firebase's own page of functions' prices** (`firebase.google.com/docs/functions/pricing`) answered "not found" and was not read.
- "No-cost usage on Blaze plan is calculated daily" ([Firebase pricing](https://firebase.google.com/pricing)): Firestore's allowance is a day's, and an unused day is not carried over.

### The use that is counted

A signed-in person, every day of the month, which overstates it:

- **Opens the app twice a day.** Each opening reads their own account (1), what is open (1), the coming lives (5), their request to recite (1): 8 readings, taken as 10. "There is a minimum charge of one document read for each query", and a listener that was away more than 30 minutes is charged again as new ([Firestore pricing](https://cloud.google.com/firestore/pricing)). So 20 readings a day from the phone.
- **Asks the functions 20 things a month:** one sign-in, one renewal of the phone's address, two changes of name or picture, four passes into a live, and as many again for what was forgotten. Each is taken as 3 readings and 0.3 of a writing: 2 readings and 0.2 writings a day.
- **One sign-in a month,** which is what counts a person as active for Authentication.

The house:

- **`tick` runs each minute:** 1,440 runs and 1,440 readings a day (one query each), 43,200 runs a month. A sweep once a day: 30 runs. **Corrected, 26 December 2026:** as built, a tick asks two things (the lives, and the claims that are owed), so 2,880 readings a day. The table below is left as it was written; with the correction, readings are 5,080, 24,880 and 222,880 a day, the month at 10,000 people is about 1.56 USD, and the first cost appears near 2,140 people.
- **Messages:** one live a day, three messages about it, and a few about roles. Cloud Messaging has no price, whatever the count.
- **A function's run** is taken as 0.3 seconds on one processor with 256 MiB. This is an assumption; the trial measures it.

### The arithmetic

| | 100 people | 1,000 people | 10,000 people |
|---|---|---|---|
| Readings a day: people × 22 + 1,440 | 3,640 | 23,440 | 221,440 |
| Free a day | 50,000 | 50,000 | 50,000 |
| Readings paid for in a month | 0 | 0 | (221,440 − 50,000) × 30 = 5,143,200 |
| **Readings, USD** at 0.03 for 100,000 | 0 | 0 | **1.54** |
| Writings a day: people × 0.2 + 5 | 25 | 205 | 2,005 (free: 20,000) |
| Functions' runs a month: people × 20 + 43,230 | 45,230 | 63,230 | 243,230 (free: 2,000,000) |
| Processor-seconds a month: runs × 0.3 | 13,569 | 18,969 | 72,969 (free: 180,000) |
| GiB-seconds a month: that × 0.25 | 3,392 | 4,742 | 18,242 (free: 360,000) |
| People active in Authentication | 100 | 1,000 | 10,000 (free: 50,000 at the least) |
| Kept in the database | under 1 MB | about 1 MB | about 10 MB (free: 1 GiB) |
| Sent from the database a month, at 1 KiB a reading | 0.1 GiB | 0.7 GiB | 6.3 GiB (free: 10 GiB) |
| **A month, USD** | **0** | **0** | **about 1.5** |

At a thousand people the readings are at 47% of a day's allowance, so the first cost appears near 2,200 people who all open the app twice every day.

### What could make a bill appear

Plainly, most likely first.

1. **The live itself, if its state travels through the database.** Every change is one reading for every listener. An hour of recitation with the place moved each 15 seconds is 240 changes: 240,000 readings for 1,000 listeners (about 0.06 USD beyond the day's allowance) and 2,400,000 for 10,000 (about 0.71 USD). A chat of 500 messages before 10,000 people is 5,000,000 readings, 1.50 USD. Cents for a live, but real, and it is the reason the second trial measures how the state travels ([realtime.md](../specs/realtime.md), "A live").
2. **Someone calling a function's address in a loop.** The addresses are public. Ten calls a second for a month, each refused in a tenth of a second, is 25,920,000 runs: about 9.6 USD of runs and about 58 USD of processor time. `maxInstances` (the three functions of today set 5, 2 and 1) limits how many answer at once, not how many are asked. The alert of line 0 is what tells you on the first day.
3. **A signed-in person reading in a loop.** Rules cannot limit a rate. A hundred readings a second for a day is 8,640,000 readings, 2.6 USD. The answer is taking the account away.
4. **A function kept warm.** One processor and half a GiB kept idle for a month is (0.0000025 + 0.00000125) × 2,592,000 = 9.72 USD ([Cloud Run pricing](https://cloud.google.com/run/pricing)). Nothing in this plan keeps one warm; a JVM service beside the functions would be tempted to (part 4, step 1).
5. **Small things past their free count:** a seventh secret version, a fourth scheduled job, the functions' images past 500 MB. Cents each.
6. **Switches nobody should press without asking:** the upgrade to Identity Platform, sign-in by phone number (billed for each SMS), the database's backups and its recovery window ("PITR storage doesn't have a free tier", [Firestore: point-in-time recovery](https://firebase.google.com/docs/firestore/pitr)).

A budget alert does not stop any of this. Firebase's page says spend caps exist for Cloud Functions ([avoid surprise bills](https://firebase.google.com/docs/projects/billing/avoid-surprise-bills)); how one is set was **not checked**, and it is worth your five minutes on the billing page.

## 3. The data

### Two decisions that shape it

Both are recommendations of this page (open questions 4 and 5), taken here so that the list below is whole.

- **No phone writes to the database.** Every change is asked of a function, which runs the rules of `:core:live` and then writes. The database's rules refuse every write from every phone and name who may read what. ADR 0054 asks that "Firestore's rules refuse every write a role does not allow"; this is its strictest form, and the smallest thing to get wrong. "The server client libraries bypass all Cloud Firestore Security Rules" ([Firestore: rules conditions](https://firebase.google.com/docs/firestore/security/rules-conditions)), so the functions are not held by the rules: their own checks are what is tested.
- **A role's truth is one field, and the claim is its copy.** The functions read the role from the account's record at the moment of each request. The claim on the sign-in (ADR 0054) is set right after and serves the app and the rules as a second lock. The reason is time: a changed claim reaches a phone only "the next time a new one is issued", and a token lasts an hour ([custom claims](https://firebase.google.com/docs/auth/admin/custom-claims), [manage sessions](https://firebase.google.com/docs/auth/admin/manage-sessions)); ADR 0040 asks that a change "takes effect at once".

### Inside Firebase Authentication (not the database)

Held by Google for each sign-in. "The Firebase Authentication service is run only from US data centers" ([Firebase: privacy](https://firebase.google.com/support/privacy)).

| Field | What it is | Who can read it |
|---|---|---|
| The sign-in's id | Firebase's own id for the person; the key of everything below | The person's phone; the functions |
| The email | From Google or Apple. An Apple address may be a relay (`…@privaterelay.appleid.com`) | The person; an owner, through `house`; you in the console |
| Whether the email is verified | A flag | The functions |
| The full name | As the Google or Apple account has it. "The account information made available by the provider is used to populate the user's profile" ([Auth: users](https://firebase.google.com/docs/auth/users)) | An owner and a «مشرف أول», through `house` |
| The address of the Google account's photo | Filled the same way. **Proposed: the function empties it at the first sign-in** | Nobody, once emptied |
| The provider's own id for the person | Inside the provider's part of the record | The functions |
| The day the sign-in was made; the last sign-in | Firebase keeps both | The functions; you in the console |
| The claim | `role`, one word. At most 1000 bytes; setting it "always overwrites the user's existing custom claims" ([custom claims](https://firebase.google.com/docs/auth/admin/custom-claims)) | The person's phone; the rules; the functions |

Firebase also logs the address a sign-in came from: "Firebase Authentication keeps logged IP addresses for a few weeks" ([Firebase: privacy](https://firebase.google.com/support/privacy)).

### In the database

| Where | Fields | Read by | Written by |
|---|---|---|---|
| `accounts/{id}` | `name` (the chosen name, or none yet), `picture` (1 to 36, or none), `number` (eight digits), `role`, `since` (the day), `roleAt` (when the role last changed). **Since the owner's answer to question 3** (26 December 2026; [ADR 0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md), proposed): also the provider's full name, and the same as a search looks for it | The person alone | `account`, `house` |
| `accounts/{id}/phones/{address}` | `seen` (when that phone last gave its address) | Nobody | `account` |
| `accounts/{id}/blocked/{other}` | `since`. Later, with the live | The person alone | A function, later |
| `accounts/{id}/questions/…` | Later, with أسئلتي. Under the account so that they go with it | The person alone | A function, later |
| `numbers/{number}` | `id`, or nothing once its account is deleted | Nobody | `account` |
| `private/owners` | `top` (one email), `others` (emails) | Nobody | You, in the console |
| `record/{line}` | `by`, `of`, `from`, `to`, `at`, `quiet` | Nobody: an owner asks `house`, which adds the names | `house` |
| `house/parts` | Each part's state: closed, for the people named, for everyone. **Corrected, 26 December 2026:** the state only, never the people; they are in `private/parts`, read by nobody, and each person's own account says which parts are open for them ([the emulator's half](accounts-on-firebase-emulator.md)) | Everyone, signed out too | `house` |
| `lives/{live}` | The card: title, portion, the reciter's id, chosen name and picture, the hour, the repeat, the phase, the count of listeners | Everyone, signed out too | A function |
| `requests/{id}` and `requests/{id}/said/{line}` | The request to recite and its conversation (ADR 0054). Built in its own version; its rule is tried in this trial | Its person; an owner and a «مشرف أول» once it is sent | A function |

**The rules, in words.**

- Nothing is written from a phone, by anyone, in any role.
- A person reads their own account and what hangs under it, and nobody else's.
- `house/parts` and `lives` are read by everyone.
  - *As built (26 December 2026):* the functions write nothing to `lives`. A live is kept once, in `plans/{live}`, which no rule names, and the schedule is what `house` answers a person who is signed in ([realtime.md](../specs/realtime.md), "The schedule, on Firebase"). The rule above still stands over an empty collection, and should close when the rules are next deployed.
- A request and its conversation are read by its person, and by an owner or a «مشرف أول»; for those two the rule looks at the asker's own account record and at the claim, and both must agree. That look is a billed reading, "even if your rules reject the request" ([Firestore: rules conditions](https://firebase.google.com/docs/firestore/security/rules-conditions)).
- Everything else is read by nobody: the numbers, the owners, the record, the phones' addresses.
- A claim is read in the rules as `request.auth.token.role` ([rules and auth](https://firebase.google.com/docs/rules/rules-and-auth)).

**The functions, in words.** Each reads who asks from the checked sign-in ("validates auth tokens", [callable functions](https://firebase.google.com/docs/functions/callable?gen=2nd)), then that the account still exists and its role, and only then asks the shared rules. A sign-in whose account was deleted an hour ago still carries a token that verifies; the account's absence is what refuses it.

### The owners' list

- **Where:** `private/owners`, which no rule lets any phone read or write, and which is in no file of the repository.
- **How it is written:** by you, in the console's data page: one field, your sign-in email. Engineering does not need to see it written.
- **How it works:** at a sign-in, `account` compares the checked email of a Google sign-in, verified, with the list. A match makes the person the top owner or an owner at that moment (the map's point 17). Nothing in the app can add to the list: "making an owner: the server only" ([live-rules.md](../specs/live-rules.md)).
- **Taking ownership away** is the top owner's, in the app; `house` then also takes the email off `others`, so that the next sign-in does not give it back.

### The email

- **It is in one place:** Firebase Authentication's record, and in the token on the person's own phone. It is in no document of the database but `private/owners`, in no message, and in no line the functions log.
- **Who reads it:** the person; an owner, when `house` answers a search or the list (the function asks Authentication for it: `getUser`, and `getUserByEmail` for a search by the whole email, which "only searches the top-level email", [manage users](https://firebase.google.com/docs/auth/admin/manage-users)); and whoever can open the project's console, which today is you, and engineering's tool on your Mac while it is signed in as you.
- **A «مشرف أول»** is answered the full name and never the email.

### Deleting an account

One request to `account`. The rules refuse it for an owner (`deleteRefusal`). Then, in this order, so that a deletion cut short can be asked again and finishes:

1. The phones' addresses under the account, and its blocked list and questions.
2. Its request to recite and the conversation.
3. Its name on any list of people a part is open for.
4. Its lines of the record: the line stays, and the person's id in it is replaced by a mark that says "deleted" (realtime.md: "stays, without the name").
5. `numbers/{number}`: the id is taken out. The number stays taken, so that it is "never given twice".
6. The account's record.
7. The sign-in itself (`deleteUser`).

What then remains that we can read: a number that belongs to nobody, and record lines that name nobody.

What remains that we cannot read:

- **Google's own copies.** After deletion Authentication's data is removed from live and backup systems "within 180 days" ([Firebase: privacy](https://firebase.google.com/support/privacy)).
- **The database's last hour.** Documents can be read as they were "within the past hour", whatever the settings ([Firestore: point-in-time recovery](https://firebase.google.com/docs/firestore/pitr)). Only the console's holder can do that.
- **The phone's own reminders.** «ذكّرني» is the phone's, a visitor's too ([realtime.md](../specs/realtime.md)), so it goes on after the account is gone, until the live is over or the person turns it off.

Deleting documents under a document is not one step: "When you delete a document, Cloud Firestore does not automatically delete the documents within its subcollections", and a tree is never deleted atomically ([delete data](https://firebase.google.com/docs/firestore/manage-data/delete-data), [delete collections](https://firebase.google.com/docs/firestore/solutions/delete-collections)). Hence the order above and a function that can be run twice.

### What the logs keep

- **Our own lines:** a fixed word for what happened and a fixed code for why it failed. Never an id of a person, an email, a name, a number or a message. A test reads the functions' output for each of those after every request of the trial.
- **Google's line for each request to a function:** the address it came from, the time, and which function. The project's log keeps such lines 30 days by default ([Cloud Logging: quotas](https://docs.cloud.google.com/logging/quotas)). ADR 0048 took `forgetInstall`'s requests out of the log. Recommended here too (line 11, open question 10); if they are kept, «ما نحفظه عنك» must say so.

### Against «ما نحفظه عنك»

The page's rows for a signed-in person, as rewritten on 26 December 2026 (`design-requests.md`, "Three sets of words rewritten"): the name people see; the picture's number; the account number; the sign-in email, seen by owners alone; the role and when the person joined; the questions; the people blocked; the lives a reminder was asked for, with the phone's address; the request to recite and its conversation.

**Kept, and not on that list:**

1. **The full name** from Google or Apple. Firebase keeps it by itself, and the seam shows it to an owner and a «مشرف أول» (`PersonRow.fullName`). ADR 0054's own list of the record does not have it. Open question 3.
2. **The address of the Google account's photo.** Firebase keeps it by itself. Proposed: emptied at the first sign-in; the trial proves that it stays empty after the next sign-in.
3. **Firebase's id for the person and the provider's id.** Neither says anything alone; they are what ties the rest together.
4. **The last sign-in's time,** and whether the email is verified.
5. **The address a sign-in came from,** for "a few weeks", at Google; and the address of each request to a function for 30 days, unless line 11 is taken.
6. **The record of changes:** the lines that say who gave the person a role, or to whom they gave one. For how long is still open (the map's point 19).
7. **When the role last changed** (`roleAt`), and **when each phone last gave its address** (`seen`).
8. **A part opened for the person by name,** when there is one.
9. **For someone not signed in:** the lives their phone asked a reminder for are held by Firebase's messaging under the install's random number. The page lists this for a signed-in person; it is true of a visitor too.

**One line of the page that would not be true:** «وتُحذف كلها حين تحذف حسابك». The record's lines stay without the person, a taken number stays taken, and Google's backups keep a copy for up to 180 days. The words are yours and the designer's (open question 14).

## 4. The trial, step by step

Four working days, as the map estimated. Steps 1 to 10 run in the emulator suite; step 11 is the only one that touches your project.

**What the trial adds to the build,** each to be named in the trial's ADR (`CLAUDE.md`: an ADR for any new library): on Android `firebase-auth` and `firebase-firestore` under the pinned list 35.3.0, `androidx.credentials`, `credentials-play-services-auth` and Google's `googleid`; for the functions' tests `@firebase/rules-unit-testing` with Firebase's web library; and the LiveKit server library only if trial 2 chooses LiveKit. What each adds to the app's size and permissions, and whether any sends something by itself, is **not checked** and is measured on the built file, as ADR 0048 did.

### Step 1. The shared rules inside a function

The rules are Kotlin; a function is Node. Cloud Functions for Firebase offers JavaScript, TypeScript and Python and no other language ([Functions: get started](https://firebase.google.com/docs/functions/get-started?gen=2nd)).

| Way | How | Cost |
|---|---|---|
| **A. Kotlin compiled to JavaScript, inside the function** | A new small module beside `:core:live` gains a JavaScript target for Node and exports a handful of functions with `@JsExport`, with generated TypeScript types; the functions import the built package ([Kotlin: JS project setup](https://kotlinlang.org/docs/js-project-setup.html), [calling Kotlin from JavaScript](https://kotlinlang.org/docs/js-to-kotlin-interop.html)). Kotlin/JS is listed Stable ([Kotlin: components' stability](https://kotlinlang.org/docs/components-stability.html)) | No money, no second service. The export has limits: only simple types cross, a `Long` crosses only with an experimental option, and package names are kept or not by the module kind. So the module speaks text (JSON) at its edge and keeps `:core:live` free of any library. The build must make the package before the functions are built |
| B. The rules on the JVM, as a service of their own beside the functions | A small Kotlin server in a container on Cloud Run, which the functions call with Google's own identity ([Cloud Run: service to service](https://docs.cloud.google.com/run/docs/authenticating/service-to-service)). `:core:live` is already built for the JVM | A second thing to deploy and guard; a server library; a slow first answer after rest, which Google's page for Java treats at length ([Cloud Run: Java tips](https://docs.cloud.google.com/run/docs/tips/java)); or 9.72 USD a month to keep it warm |
| C. The rules written again in TypeScript | And held to the Kotlin by a test that compares them | Two codes that can drift. ADR 0054: "they are the same shared code, tested once" |

**Recommended: A.** In the trial: `changeRole`, `houseRefusal`, `nameRefusal`, `pictureRefusal`, `deleteRefusal`, the account number's form, and `voiceRefusal` over a made-up live.

- **Proven when:** every test of `:core:live` passes on Node as it does on the JVM (the table of 3,920 answers among them); a function answers a role's question with the rules' own reason; the package's size and what it adds to a function's first answer are written down.
- **Decided from it:** how the rules run where they are believed, for the trial's ADR; or way B, with what stood in A's way.

### Step 2. A sign-in, from its first press to its end, on Android

1. The press on «تابع بحساب Google» is `Session.signIn(Google)`; the state is "signing in".
2. The Android side, which is given the activity where it is bound, asks Credential Manager for a Google id with the button's option (`GetSignInWithGoogleOption`), our web client's id and a fresh nonce ([Android: Sign in with Google, implementation](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation)).
3. Google's sheet. Closing it is the seam's `Cancelled`. A phone with no Google account, or without Google's services, must end as "no way in offered" or as a failure with its cause; which exception says which is in Android's troubleshooting page, **not checked**.
4. The id token from the sheet is given to Firebase (`GoogleAuthProvider.getCredential`, `signInWithCredential`, [Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin)). Firebase checks it with Google: this is "its answer checked by the service".
5. The phone asks `account` to enter. The function makes the account if there is none (step 3), names an owner from the list, empties the photo's address, and answers the account.
6. If a claim was set, the phone renews its token at once (`getIdToken(true)`, [custom claims](https://firebase.google.com/docs/auth/admin/custom-claims)).
7. The phone gives its messaging address to `account`, and listens to its own account's record. The state is "signed in", with the first name Google's sheet gave, if it gave one. The first name is the phone's for that moment; it is kept nowhere.
8. **Signing out:** Firebase's sign-out, then `clearCredentialState` ([Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin)); the phone's address is taken off the account; the database's copy on the phone is emptied, since it "isn't automatically cleared between sessions" ([Firestore: offline data](https://firebase.google.com/docs/firestore/manage-data/enable-offline)). How it is emptied is **not checked**.
9. **A sign-in kept:** the app starts "signed in" from what Firebase kept ("persists the user's state", [Auth: users](https://firebase.google.com/docs/auth/users)). Where that is kept on the phone, and whether Android's backup would copy it to another phone, is **not checked**; the trial looks at the app's files and its backup rules.

The old trial's "a pass given to the phone, kept, refused when it is old, and taken back" is Firebase's own: a token that lasts an hour and is renewed, and a renewal that ends when "the user is deleted" or "disabled", or when the service revokes it ([manage sessions](https://firebase.google.com/docs/auth/admin/manage-sessions)).

- **In the emulator:** everything from 4 on, with a made-up Google answer. The Authentication emulator takes a plain JSON text in place of Google's token, and its `sub` "works like a primary key" for different people ([emulator: Authentication](https://firebase.google.com/docs/emulator-suite/connect_auth)).
- **Proven when:** the seam's states go signed out, signing in, signed in; a closed sheet says so and nothing else; a token an hour old is refused; a revoked sign-in cannot renew; signing out leaves no document of the account on the phone.
- **Decided from it:** the libraries and their versions; where the activity is handed in; what the app keeps on the phone and whether it is left out of backups; what "no Google on this phone" looks like in the seam.

### Step 3. An account, with its eight digits

Inside one transaction of the function: draw a number from 10,000,000 to 99,999,999 with the system's secure random source; read `numbers/{that}`; if it is taken, draw again, five times at most; write `numbers/{that}` and `accounts/{id}` together. A transaction's "read operations must be executed before write operations", and "in the case of a concurrent edit, Cloud Firestore runs the entire transaction again" ([Firestore: transactions](https://firebase.google.com/docs/firestore/manage-data/transactions)), so two sign-ins that draw the same number at the same moment cannot both keep it. With 10,000 accounts, a draw meets a taken number once in 9,000 times.

Not used: a function that Firebase runs by itself when a sign-in is made. It runs after the fact, so the phone would not know when its account exists, and it is in "Preview" ([Functions: Authentication triggers](https://firebase.google.com/docs/functions/auth-events)). The kind that runs before a sign-in needs the upgrade to Identity Platform ([blocking functions](https://firebase.google.com/docs/auth/extend-with-blocking-functions)).

- **Proven when:** two hundred sign-ins at once in the emulator give two hundred different numbers, each eight digits, none beginning with zero; a second `enter` by the same person changes nothing; a number is not given again after its account is deleted.
- **Decided from it:** that the number is made this way, for the ADR.

### Step 4. A role given, and taken

`house` is asked by an owner. In one transaction it reads both accounts, asks `changeRole`, writes the new role, `roleAt` and the record's line. Then it sets the claim, and sends a message to the person's phones (step 7).

How the change reaches the person, measured for each:

| The person's app | How it learns | Expected |
|---|---|---|
| Open | Its listener on its own account sees `roleAt` change, and renews the token. Firebase's page shows this pattern with its other database ([custom claims](https://firebase.google.com/docs/auth/admin/custom-claims)) | About a second |
| Closed | The message to its phones | Seconds to minutes |
| Neither arrives | The token's own renewal | Up to an hour |

- **Proven when:** the role is in the person's state within the measured time for each row; a person whose role was taken is refused by `house` at the very next request, though their old token still says the role; the rule for a request's conversation refuses them at once too; a claim that failed to set is put right by `tick`.
- **Decided from it:** whether the claim earns its place beside the field; the number to write for "at once".

### Step 5. Every refusal, from outside

A test program that is not the app, speaking to the emulators as each of seven kinds of person: a visitor, a member, a reciter, a moderator, a «مشرف أول», an owner, the top owner. Two halves.

**Against the database's rules** (`@firebase/rules-unit-testing`: a context for a signed-in person with claims, one for nobody, `assertFails` and `assertSucceeds`; [test rules with the emulator](https://firebase.google.com/docs/firestore/security/test-rules-emulator), [rules unit tests](https://firebase.google.com/docs/rules/unit-tests)):

- Every kind of person tries to write every document named in part 3: all refused.
- Every kind of person tries to read every document: allowed exactly where part 3 says.
- A person with an owner's claim and a member's record reads no request; so does one with an owner's record and no claim.
- The emulator's report of which rule lines were reached shows none unreached ([test rules with the emulator](https://firebase.google.com/docs/firestore/security/test-rules-emulator), "rule coverage").

**Against the functions,** over plain HTTP in the callable form ([callable protocol](https://firebase.google.com/docs/functions/callable-reference)):

| What is tried | By whom | Must answer |
|---|---|---|
| Giving a role to oneself | Each of the seven | `NotYourOwn` |
| Giving any role | A member, a reciter, a moderator, a visitor | `GivesNothing`, or `NeedsAccount` for the visitor. **Corrected, 26 December 2026:** with no sign-in the function refuses before the rules are asked, with the word `NeedsAccount`; the rule's own word for a visitor who asks is `GivesNothing` |
| Making or unmaking a «مشرف أول» | A «مشرف أول» | Refused: an owner's alone |
| Making an owner | Each of the seven, the top owner too | `OnlyTheServer` |
| Taking ownership from an owner | An owner | `OnlyTheTopOwner` |
| Anything about the top owner | Each of the seven | `TopOwnerStays` |
| Making an owner anything but a member | The top owner | Refused |
| Giving a role to a visitor, or making someone a visitor | An owner | `NotARole` |
| Giving a person the role they hold | An owner | Refused |
| The list of everyone | Each of the seven | Given to owners, refused to the rest |
| Finding a person | Each of the seven | Given to owners and a «مشرف أول»; the email in an owner's answer only |
| The record, and the parts' states | Each of the seven | Owners only |
| Deleting one's own account | An owner; a visitor | `AnOwnerStays`; needs an account |
| Any request with no sign-in, an expired one, one made for another project, or one whose account is deleted | | Refused before the rules are asked |
| A role named in the request itself ("I am an owner") | A member | Ignored: who asks is read from the sign-in |
| Two thousand random sequences of role requests among five people | | Nobody ever holds a role that `changeRole` would not have given |

The oracle for every row is `:core:live` itself, as it is for the seam's contract.

- **Proven when:** every row answers as written, in the emulator and again in the real project (step 11).
- **Decided from it:** ADR 0054's confirmation, "a test from outside, for each role and each refusal of ADR 0040", is met or it is not.

### Step 6. The pass into the voice server (its shape only)

`voicePass` is the only function bound to the voice server's key. It reads who asks, the role and the live, asks `voiceRefusal`, and makes a token.

- **What a LiveKit token is** ([LiveKit: tokens and grants](https://docs.livekit.io/frontends/reference/tokens-grants.md)): a signed JWT whose issuer is the key's name, whose subject is the participant's identity ("don't put PII here"), with an expiry and a grant: the room, `roomJoin`, `canSubscribe`, `canPublish`, `canPublishData`, `canPublishSources`.
- **A listener's pass:** `canSubscribe` true, `canPublish` and `canPublishData` both false, said outright, since "omitted permissions are granted by default".
- **Short-lived:** expiry "affects only the initial connection", and the server renews the tokens of those connected, so ten minutes is enough.
- **Leave to speak given or taken in the middle** is not the token's: it is the server's `UpdateParticipant`. So the service must be able to speak to the voice server. A function in Google's cloud cannot reach a server on a Mac behind a home router. This is open question 12, and the second trial's to settle.

- **Proven when:** a pass is given to a phone the made-up live holds and refused, with the rules' reason, to a removed person, before it begins and after it ends; the token's fields are the ones above when it is opened; the secret is in no log, no answer and no file; `VoicePass` prints without its word, as the contract asks.
- **Decided from it:** the pass's shape in the seam stays or changes; what the second trial must answer about the way back to the voice server.

### Step 7. The reminders' messages

What Firebase's pages say today: a phone is addressed by its install's id. "App instances are targeted using the Firebase Installation ID (FID)", the registration token is "deprecated, use fid instead", and the app learns of a new id in `onRegistered` ([Cloud Messaging on Android](https://firebase.google.com/docs/cloud-messaging/android/get-started), [send with the Admin SDK](https://firebase.google.com/docs/cloud-messaging/send/admin-sdk), [Admin SDK reference](https://firebase.google.com/docs/reference/admin/node/firebase-admin.messaging.md)). Which version of `firebase-admin` brought `fid` was not checked when this was written. **Checked, 26 December 2026:** 14.1.0, of 24 June 2026 ([release notes](https://firebase.google.com/support/release-notes/admin/node)); the pinned 14.5.1 has it, and the functions of the emulator's half address a phone by it.

| Message | Sent to | Carries |
|---|---|---|
| A live begins in ten minutes | The subject `live-{its id}`, which a phone joined by «ذكّرني» | The kind and the live's id |
| A live has begun, early or late | The same subject, and `lives` for those who asked for every live | The same |
| A role was given or lost | Each phone of that account, one by one | The kind, and nothing else |
| A new message in a request's conversation (later) | Each phone of the other side | The kind, and nothing else |

- **Subjects are for what everyone may know.** They are "best suited for publicly available information" and "optimized for throughput rather than latency", and a phone holds at most 2,000 ([topic messaging](https://firebase.google.com/docs/cloud-messaging/android/topic-messaging)). A phone joins a subject by itself; that a subject cannot be closed to some phones is **not checked**, and the page's advice is the same either way. So a subject never carries anything about a person, and a phone leaves a live's subject when that live is over.
- **No verse, ever.** No message type has a field for one, as in the stand-in.
- **The words of the notification are the phone's,** from the schedule it holds, as the update's notification is (ADR 0049). The iPhone may need the words in the message itself; that is decided with the iPhone.
- **`tick`** asks the rules each minute which lives are ten minutes away, sends once, and marks the live as told. A task set for the exact moment is the other way (open question 11).
- **A phone that was off:** a message waits up to four weeks, or as long as it is told to; a phone away more than a month gets nothing ([message lifespan](https://firebase.google.com/docs/cloud-messaging/customize-messages/setting-message-lifespan)). Proposed: a reminder is told to live ten minutes, and "it has begun" an hour.
- **Addresses that died:** an answer of `UNREGISTERED` removes that phone from the account; a phone not seen for two months is removed by the daily sweep ([manage registrations](https://firebase.google.com/docs/cloud-messaging/manage-tokens)).
- **Usage counts turned off** deletes the install's id (ADR 0048), and Firebase gives a new one "within a few days" ([manage installations](https://firebase.google.com/docs/projects/manage-installations)). The phone must then give its new address and join its subjects again.

Cloud Messaging has no emulator ([emulator suite](https://firebase.google.com/docs/emulator-suite/install_and_configure) lists none). In the emulator the sending is a function handed in, as `announce.ts` does it, and the test reads what would have been sent.

- **Proven when:** each message is sent once, to the right subject or phones, with only its fields; nothing is sent for a live that was taken off the schedule; on the real project, a reminder reaches a phone that is awake and one asleep, and the delay of each is written down; turning usage counts off and on again leaves the reminders working.
- **Decided from it:** whether a subject is fast enough for "when the live really begins"; the minute's tick or a task; the iPhone's question.

### Step 8. An account deleted, with nothing left

As part 3 lays it out. The test makes a person with everything a person can have (a name, a picture, two phones, a request with a conversation, a role given and taken so that the record names them), deletes the account, and then reads the whole of both emulators.

- **Proven when:** the sign-in is gone and cannot be renewed; no document holds the person's id, name, number as theirs, or phones; the record's lines stand with the "deleted" mark; the number is taken and belongs to nobody; the functions' output holds nothing of the person; a deletion stopped after each of its seven steps finishes when asked again; an old token gets nothing.
- **Decided from it:** ADR 0054's "a test that an account's deletion leaves nothing behind" is met; the words about deletion in «ما نحفظه عنك».
- **For Apple, later:** Apple's sign-in must also be revoked at deletion, which needs the person to sign in once more ([Firebase: Apple on iOS](https://firebase.google.com/docs/auth/ios/apple)).

### Step 9. What a phone is told with no connection, or with a service that does not answer

| | With no connection | The service does not answer |
|---|---|---|
| The session | Signed in, from what the phone kept, with the role it last knew | The same |
| The account | As last read; the database's library keeps a copy and says it "came from the cache" ([Firestore: offline data](https://firebase.google.com/docs/firestore/manage-data/enable-offline)) | The same |
| The schedule | "Unknown", with its cause and what was last known | "Unknown", with the cause `service` |
| Any request | Failed, cause: no connection | Failed, cause: `service` |
| A reminder | Arrives when the phone is back, if still alive | The same |

The database's library does not say why it has no fresh answer, so the two columns must be told apart by the phone's own knowledge of its connection and by how a function's call failed. A person who holds a role is not counted in either case (`RoleHeld`).

- **Proven when:** each cell is seen on the Android emulator, with the network off and with the emulator suite stopped; nothing is written to the database from the phone's own queue afterwards (there are no writes to queue).
- **Decided from it:** how the cause is told; the map's point 31.

### Step 10. The seam's contract over the emulator

The contract has 36 promises. Seventeen speak only of what this trial builds: the first sixteen (the session, the account, the house) and "a service that cannot be asked is said with its cause". The trial runs those seventeen over a house made of the emulators. The contract's world must be able to make time pass and to make the service unreachable; in the emulator a function that exists only there moves the clock.

- **Proven when:** the seventeen pass, or each that does not is named with why.
- **Decided from it:** where the Firebase side's contract runs in the checks (on the JVM under Robolectric if Firebase's Android libraries allow it, which is **not checked**, or on an Android emulator); what the remaining nineteen will need.

### Step 11. The same, on the real project

Only after your yes to part 1. The fingerprints, the database, the rules, the owners' line, the functions; then one real sign-in on your phone through Google's own sheet, the role given and taken with the times measured, a reminder, the refusals of step 5 run again from outside, the test account deleted, and the console looked at for what is left and what was counted.

- **Proven when:** steps 2 to 8 hold outside the emulator, and the day's use on the console's usage page is within part 2's arithmetic.
- **Decided from it:** the trial's result is written here; the ADR; ADR 0054's "cost was not measured" is answered.

### Shared code and Firebase: the choice

The project's rule is an ADR for a new library, so the choice is laid out here and made in the trial's ADR.

| | A. Firebase's own libraries behind a small port of ours | B. GitLive's `firebase-kotlin-sdk` in shared code |
|---|---|---|
| What it is | The seam's Firebase side is shared Kotlin over a narrow interface of about eight calls (sign in with a provider's answer, the current sign-in and its token, listen to a document or a query, the messaging address). Android answers it with Firebase's Android libraries. The iPhone answers it later | A community library that gives Firebase's API to shared Kotlin, "binding to the respective official Firebase SDK for each supported platform" ([its README](https://github.com/GitLiveApp/firebase-kotlin-sdk)) |
| Who keeps it | Google, and us for the port | "All the project maintainers are volunteers". Apache-2.0. Version 3.1.0; `docs/tech-stack.md` names 3.0.0 as the candidate |
| Versions | The pinned list 35.3.0, as ADR 0048 chose | Its own choice of Firebase's versions, which must agree with the pinned list. Needs "Kotlin 2.4+ and Xcode 26.2+"; the project is on Kotlin 2.5.0 |
| The iPhone | Firebase's Apple library is installed by Swift Package Manager; CocoaPods is ending ("Firebase 12 is the final major version published to CocoaPods", [Firebase: Apple setup](https://firebase.google.com/docs/ios/setup)). Kotlin reaches it either through Kotlin's import of Swift packages, which "is in Alpha" ([Kotlin: SwiftPM import](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-import.html)), or through a few lines of Swift in `iosApp` that answer the port | It uses that same Alpha import by itself: each module "records the firebase-ios-sdk Swift Package Manager dependency it needs" |
| What it costs us | The port and the reading of documents by hand; two small platform sides | A library between us and Google that lags or leads the pinned list; its serialization for documents |
| The sign-in sheets | Platform code either way | Platform code either way: the README names no helper for Google's or Apple's sheet |

**Recommended: A,** with the port shaped so that B could stand behind it. It adds no library that Google does not keep, holds to ADR 0048's choice, and leaves the iPhone's side to be chosen when the iPhone is built, between Swift in `iosApp` and B, with half a day's try of each. The functions stay called over the app's own HTTP client, with the sign-in's token in the `Authorization` header ([callable protocol](https://firebase.google.com/docs/functions/callable-reference)): no functions library is added.

### App Check, or without

- **What it is:** with `enforceAppCheck: true` a callable function rejects "requests with missing or invalid App Check tokens" ([App Check for functions](https://firebase.google.com/docs/app-check/cloud-functions)).
- **On Android** the proof comes from Play Integrity. It "supports Android apps that are published on Google Play, outside Google Play, or both", but it begins with linking the project in the Play Console, and an app outside Play needs its settings loosened ([App Check: Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider)).
- **Recommended:** without it in the trial and while the app is handed out as a file, as ADR 0007 already said. The functions rest on the sign-in, a limit on each caller, and a small `maxInstances`. It joins when the app is on Google Play.

### Apple, for when its turn comes

Not in this trial. Read now so that nothing surprises.

- **On the iPhone:** "Sign In with Apple can only be configured by members of the Apple Developer Program", 99 USD a year ([Firebase: Apple on iOS](https://firebase.google.com/docs/auth/ios/apple), [Apple Developer Program](https://developer.apple.com/programs/whats-included/)). The app needs the capability; Firebase needs the provider on; each sign-in carries a nonce. Apple gives the name only "the first time a user signs in", and the email may be a relay.
- **On Android:** a web sheet in a browser tab. It needs a services id, a return address at `https://quran-community-380a5.firebaseapp.com/__/auth/handler`, and a key with its id and the team's id typed into Firebase's console ([Firebase: Apple on Android](https://firebase.google.com/docs/auth/android/apple), [Apple: configure for the web](https://developer.apple.com/help/account/capabilities/configure-sign-in-with-apple-for-the-web/)). The project's old name is in that address and would be seen; whether an address of ours can stand there is **not checked**.
- **Apple's store rule:** an app that offers Google's sign-in "must also offer as an equivalent option another login service" that keeps the email private; Apple's own is one ([App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/), 4.8). So the iPhone app cannot ship Google's button alone.
- **Google on the iPhone** needs one more library, `GoogleSignIn-iOS` ([Firebase: Google on Apple platforms](https://firebase.google.com/docs/auth/ios/google-signin)). ADR 0054 builds "Apple with the iPhone app"; whether Google's button is on the iPhone at all is a question for then.
- **Notifications on the iPhone** need a key of Apple's uploaded to Firebase ([Cloud Messaging on Apple](https://firebase.google.com/docs/cloud-messaging/ios/get-started)). Whether that needs the paid membership is **not checked**.

### The way out, rehearsed (added 26 December 2026)

After the real sign-in of line 13 and before its account is deleted: export the database and the sign-ins with the administrator's tools, read both on the Mac with a script that uses no Firebase code, and find the test person by the provider's lasting id alone. *Proven when it passes:* the data is ours to take, in a form a server of our own could load. *Decided from it:* whether the account's record needs anything more to be matched later ("Leaving Firebase later").

## 5. What is done in the emulator, before any switch

The whole of steps 1 to 10. The emulator suite has Authentication, Firestore and Functions, each on a port of the Mac, and is started and stopped by one command ([emulator suite](https://firebase.google.com/docs/emulator-suite/install_and_configure)).

- **It needs:** Node 22 or later (this Mac: 22.17) and "JDK version 25 or higher" (this Mac has 27 beside the 17 that is its default, so the command names it). No sign-in: only the Hosting emulator asks for one.
- **It runs under a made-up project name** (`demo-albayt`), never `quran-community-380a5`. Firebase's own examples use a `demo-` name; that such a name can reach nothing real was not checked on a page when this was written. **Checked, 26 December 2026, and true:** "A demo Firebase project has no real Firebase configuration and no live resources" ([emulator: Functions](https://firebase.google.com/docs/emulator-suite/connect_functions), "Choose a Firebase project"), and the tool says so at every start. The trial also gives the emulator no way to your project: its secrets come from a local file (`.secret.local`, which is added to `.gitignore`), since without one "the emulator tries to reach your production secrets" ([emulator: Functions](https://firebase.google.com/docs/emulator-suite/connect_functions)).
- **The tokens are the emulator's own:** "unsigned ID tokens, which are only accepted by other Firebase emulators" ([emulator: Authentication](https://firebase.google.com/docs/emulator-suite/connect_auth)). Nothing made there works against your project.
- **The app on the Android emulator** reaches it at `10.0.2.2`, in a developer's build only.

| | In the emulator | Needs your project |
|---|---|---|
| The rules of `:core:live` inside a function | All of it | |
| A sign-in | Everything after Google's sheet, with a made-up answer | Google's real sheet, which checks the app's signature |
| The account and its number | All of it | |
| A role given and taken | All of it but the times | The real times |
| Every refusal from outside | All of it | Run once more, to show the deployed rules are the tested ones |
| The pass | Its shape | A voice server to take it: trial 2 |
| The reminders | What is sent, to whom | That it arrives, and when |
| Deletion | All of it | Once, on the test account |
| No connection, no service | All of it | |
| The contract's seventeen | All of it | |
| The cost | | A day's real counts |

What the emulator does not hold, by Firebase's own pages: no limits on rate, no real identities, no memory or processor limits, no retries ([emulator: Authentication](https://firebase.google.com/docs/emulator-suite/connect_auth), [emulator: Functions](https://firebase.google.com/docs/emulator-suite/connect_functions)). Whether it carries claims was not checked when this was written. **Checked by trying, 26 December 2026: it does.** One more thing it does not hold was found the same day: the Functions emulator refuses neither an expired token nor one made for another project, so those two refusals wait for step 11 ([the emulator's half](accounts-on-firebase-emulator.md)).

**So the yes is asked once,** after three of the four days, with the emulator's results written, for lines 0 to 9 and 12 to 14 of part 1. Lines 10 and 11 can be struck without stopping the trial.

## 6. Privacy review

**This is not a lawyer's reading and does not replace one before the stores.** It was written by engineering at the owner's request (ADR 0054). It says what accounts add and where the risks are, so that a lawyer's time goes to the questions at its end. No law's text was read for it: where it names a law, that is a pointer for the lawyer, not a reading.

### What accounts add

Before accounts the service knew no person: an install's random number, and counts (ADR 0039, ADR 0048, ADR 0049). With accounts it holds, for each person who signs in:

| What | Why | Where | Who can read it | Until |
|---|---|---|---|---|
| The sign-in email | It is the sign-in; an owner finds a person by it | Authentication | The person; owners; the console's holder | The account is deleted |
| The full name from Google or Apple | An owner and a «مشرف أول» know whom they give a role | Authentication | Those two; the console's holder | The same |
| The chosen name, the picture's number, the role | What everyone sees of a person | The database | Everyone who meets the person in the app | The same |
| The account number, the day of joining | To be found without an email | The database | The person; owners; a «مشرف أول»; moderators see how long | The same; the number stays taken, with nobody |
| The phones' messaging addresses | To tell the person of a role or a message | The database; Firebase's messaging | Nobody but the functions | Sign-out, deletion, or two months unseen |
| The record of role changes | So that the owners can see who did what | The database | Owners | Not decided |
| The request to recite and its conversation | ADR 0054 | The database | The person; owners; a «مشرف أول» | Thirty days after its answer |
| The address a request came from, and when | Google's logs | Google | The console's holder | A few weeks at Authentication; 30 days in the functions' log unless excluded |

**Taken together this says something more than each row:** that a named person, with an email, uses a Quran app, and what role they hold in it. ADR 0039 already noted that such data "says something about religion", which many laws protect most strictly.

**What accounts do not add:** nothing about what is read or heard; no place; no phone number; no password; no photo; no contact list. Usage counts are never tied to an account, and a person who holds a role is not counted at all (ADR 0054, ADR 0039).

### Where it is held

- **Authentication:** the United States, with no choice: it "is run only from US data centers" ([Firebase: privacy](https://firebase.google.com/support/privacy)).
- **The database:** one place, chosen once and for ever (part 1, line 6). It can be in the United States, in Europe (Belgium, Frankfurt, London, Paris and others), or in the Middle East (Doha, Dammam, Tel Aviv) ([Firestore: locations](https://firebase.google.com/docs/firestore/locations)).
- **The functions:** today in Iowa (`us-central1`), which is where a function goes when no place is named, as none is in `firebase/functions/src/index.ts`. New ones can be placed elsewhere, one by one ([Functions: locations](https://firebase.google.com/docs/functions/locations)).
- **Messaging:** Google's "global infrastructure".
- **Whatever is chosen, the email and the full name are in the United States.**

### Who can read it

- **The person:** all of their own.
- **Everyone:** the chosen name, the picture or letter, a role's tag.
- **A «مشرف»:** also how long a person has been in the house.
- **A «مشرف أول»:** also the full name.
- **An owner:** also the email, the list of everyone, and the record. Today that is you alone.
- **Whoever holds the project's console:** everything, the database's last hour included. Today that is your Google account, and engineering's tool on your Mac while it is signed in as you. It would be good for the lawyer to hear that plainly.
- **Google,** as the one that processes it for you: Firebase's customers "typically act as the data controller" and Google "generally operates as a data processor" ([Firebase: privacy](https://firebase.google.com/support/privacy)). The one who answers for the data is you.

### How long, and how a person sees, corrects and deletes it

- **Sees:** «ما نحفظه عنك» and حسابي show every row. Some things are kept that the page does not list yet (part 3, "Against «ما نحفظه عنك»"). There is no way to take a copy away; whether one is owed is a question below.
- **Corrects:** the name and the picture, in the app. The email and the full name are Google's or Apple's and are corrected there; whether Firebase's copy follows at the next sign-in is **not checked**.
- **Deletes:** «احذف حسابي», at once, by a function (part 3). Google's own backups follow "within 180 days". Both stores ask for deletion inside the app (Apple: "you must also offer account deletion within the app", [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/), 5.1.1(v)); Google Play also asks for "a web link resource where users can request app account deletion" ([Play: account deletion](https://support.google.com/googleplay/android-developer/answer/13327111)). That page does not exist yet.
- **Kept without an end today:** the record of changes, and an owner's account, which cannot be deleted from the app.

### Children

The app has no age limit, and the pictures have a group named «صغار».

- **Reading needs no account,** and stays so. The question is who may make one.
- **Google** lets a person manage their own account from 13 in most countries, from 14 to 16 in much of Europe, and from 15 in Egypt; younger children have accounts a parent manages ([Google: age requirements](https://support.google.com/accounts/answer/1350409)). Whether a parent-managed account can sign in to an app like this one is **not checked**. So Google's sign-in is not an age check.
- **Apple's rule:** an app that can share "name… the ability to chat… or persistent identifiers" from a minor "must include a privacy policy and must comply with all applicable children's privacy statutes" ([App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/), 5.1.4).
- **Google Play's rule:** you declare the ages the app is for. If children are among them, the app must not use libraries "not approved for use in child-directed services", must "require adult action before allowing child users to exchange personal information", and more ([Play: Families policy](https://support.google.com/googleplay/android-developer/answer/9893335)). The declaration is for the whole app, not for accounts alone.
- **The choice is yours, with the lawyer** (open question 17). Engineering's proposal: the app stays for everyone to read; an account is for people old enough to hold their own Google or Apple account where they live; the sign-in sheet says so in a line; and the stores are told the app is not directed at children. Then «صغار» needs another name, or a word that it is a look and not an age.

### What lowers the risk, and what is still open

**Built into the plan:** the least data that the screens show; no phone writes to the database; the email in one place and read through one function by one role; nothing of a person in a log or a message; deletion that is tested; reminders that carry no verse and nothing personal.

**Still open:** a page of ours that says all this (a privacy policy); the unlisted things and the one untrue line of «ما نحفظه عنك»; how long the record is kept; the support email everyone will see; the place of the database.

### For the lawyer, the short list

1. Which laws apply: where you live, and where the people who sign in live. Does a private person running a non-profit app answer for this data as a company would, and should there be a body other than you?
2. Is a person's yes needed before an account is made, given what the data says about religion, and are the sign-in sheet's line and «ما نحفظه عنك» enough for it?
3. The email and the name are held in the United States, and the rest wherever the database is put. Is that allowed from where the people are, and does it change which place to choose? The place cannot be changed afterwards.
4. Owners read every email, and a «مشرف أول» every full name. Is saying so enough, and should the people given those roles promise anything in writing?
5. The age from which a person may hold an account, whether a parent's yes is needed below some age, and what to do about «صغار».
6. How long may the record of changes be kept, and must a deleted person's lines go entirely?
7. "Deleted at once", when Google keeps backups for up to 180 days: how must that be worded? And the web page for deletion that Google Play asks for.
8. Must a person be able to take a copy of their data away?
9. Google's terms for Firebase as the one that processes the data: are they accepted in the form the law needs?
10. What must be done, and how fast, if an owner's account or the console is broken into?
11. Apple's hidden email: may a full name be kept beside it?
12. The same reading for what the live adds, outside this trial: voices sent live and not recorded, a chat that is deleted, reports and blocks, questions kept with an account.

## Leaving Firebase later

The owner, 26 December 2026: "why can never be changed? I want to migrate to private server later that's not possible?" It is possible, and this section is here so that it stays possible.

- **What cannot be changed is only the database's place inside Google** (part 1, line 6): a Firestore database made in Belgium cannot later be moved to another of Google's places. That says nothing about leaving Google.
- **The app does not know Firebase.** Every screen talks to the seam of `:core:realtime` ([realtime.md](../specs/realtime.md)), whose types name no provider. A server of our own is a second implementation behind the same seam, held to the same contract of promises, and the screens do not change.
- **The data can be taken out.** The accounts are a handful of small records we designed (part 3), read out with the administrator's tools. The sign-ins can be listed with their provider's ids. As engineering knows them, the tools are a managed export of the database and an export of the sign-ins from the command line. **Checked against the documentation, 26 December 2026:** `gcloud firestore export` into a Cloud Storage bucket, in "the LevelDB log format", at "one read operation per document exported" ([Firestore: export and import](https://firebase.google.com/docs/firestore/manage-data/export-import)), and `firebase auth:export` ([Firebase CLI: auth](https://firebase.google.com/docs/cli/auth)). The emulator's export is the same format, and was read with no Firebase code in the emulator's half. The bucket is a new thing in the project, so it is a line of the yes.
- **People do not sign up again.** There is no password of ours to move. A person signs in with Google or Apple on the new server as on the old; what must match is who they are. So **each account keeps, from its first day, the provider's own lasting id for the person** (Google's and Apple's "subject"), beside Firebase's id: with it a server of ours recognises the same person with no help from Firebase. This is a field of the account's record that part 3 gains, and «ما نحفظه عنك» already covers it under the sign-in.
- **What would be rebuilt on a server of our own:** checking a sign-in, the rules (they are already shared code, `:core:live`), the store, sending reminders (the phones' messaging can still be Google's and Apple's, which a server of ours calls directly), and keeping it running and backed up, which is the real cost.
- **The trial rehearses the way out** (a step added to part 4): after the test account is made, everything is exported and read on the Mac with no Firebase code, and the person is matched by the provider's id alone. If that cannot be done, it is known before anything real is kept there.

## 7. Open questions

> **The yes, 26 December 2026,** as it reached engineering through the main session: yes to every line of part 1, with line 10 struck until the voice's trial; and question 3, answered below. Nothing is done by that alone: each step is run on its own word, as [the steps](accounts-on-firebase-emulator.md#the-real-project-step-by-step) lay them out.
>
> **Answered, 26 December 2026.** Question 2 (the email people see on Google's sheet): the owner's own project address, which he says is not a personal one; it is typed in the console and is in no file of the repository. Question 1 (the database's place): Belgium, `europe-west1` ("Yes Belgium is good"), after his question about leaving Firebase, answered above. Nothing is created until part 5 has passed in the emulator and he has said yes to line 6.

Each with engineering's recommendation. The first two are yours and are in part 1; the rest can be taken as recommended and changed later, except where it says otherwise.

1. **Where the database lives. It cannot be changed.** *Recommended:* Belgium (`europe-west1`), one region, with the new functions beside it. It is far nearer to the people who use the app than Iowa, costs functions the same as Iowa does, and one region is enough at this size (a region promises 99.99%, several together 99.999%, [Firestore: locations](https://firebase.google.com/docs/firestore/locations)). Against it: the email and the name are in the United States whatever is chosen, so "everything in one country" is only possible in the United States. Doha and Dammam are nearer still, at the functions' dearer rate. If the lawyer's answer to question 3 might change this, take that answer first, or take question 20.
2. **The email people see on Google's sheet.** Google shows "an email address that will be displayed to users on the consent screen", and asks for "a Google Group you manage or the email of your logged-in Google Account" ([Google Auth Platform](https://support.google.com/cloud/answer/15544987)). *Recommended:* a Google Group made for the app, so that your own address is not shown to everyone who signs in.
3. **The full name and the photo's address from Google.** **Answered, 26 December 2026,** as it reached engineering through the main session: kept, with its row in «ما نحفظه عنك», and it may be copied into the database so that a search finds it. Built in the emulator and proposed as [ADR 0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md), which also holds the one point still open: the answer says "shown to owners only", and the rules show it to a «مشرف أول» too. *Recommended then:* empty the photo's address at the first sign-in. Keep the full name, since the owner's page is drawn with it, and give «ما نحفظه عنك» a row for it that says who sees it. The other way is to empty it too, and owners find people by chosen name, number and email.
4. **A role's truth.** *Recommended:* the field in the account's record, read by the functions at every request; the claim as its copy. Step 4 measures whether the claim is worth keeping.
5. **No phone writes to the database.** *Recommended:* yes. A name's change then costs one function's run, of two million free a month.
6. **Kotlin inside the functions.** *Recommended:* compiled to JavaScript (step 1, way A).
7. **Shared code and Firebase.** *Recommended:* Firebase's own libraries behind a small port; the iPhone's side chosen with the iPhone.
8. **The upgrade to Identity Platform.** *Recommended:* no. Nothing here needs it, and it changes how Authentication is priced.
9. **App Check.** *Recommended:* when the app is on Google Play.
10. **Google's log of who called the account's functions.** *Recommended:* excluded, as for `forgetInstall`. The price: a flood of calls is seen in the counts and not in a list of addresses.
11. **The minute's tick, or a task set for the moment.** *Recommended:* the tick in the trial: it is one job, it can be tried in the emulator by calling it, and it also mends a claim that failed to set. A task for each live is tidier at scale; its limits and price were **not checked** ([task queue functions](https://firebase.google.com/docs/functions/task-functions?gen=2nd)).
12. **How the voice server on your Mac hears that leave to speak was taken.** The service is in Google's cloud and the voice server is behind your router. Three ways: open the Mac to the internet through a tunnel; let a small helper beside the voice server listen to the database, which needs only an outgoing connection, and act on the voice server from inside; or give short passes and make a phone ask again. *Recommended:* the helper, tried in trial 2. It must sign in as something, and a key file on the Mac is what ADR 0049 was glad to avoid; that is the part to think through.
13. **Deleting a request thirty days after its answer.** *Recommended:* the daily sweep. The database's own expiry "is not an instantaneous process", takes "typically within 24 hours", and "does not delete subcollections", so the conversation would stay ([Firestore: TTL](https://firebase.google.com/docs/firestore/ttl)).
14. **«وتُحذف كلها حين تحذف حسابك».** *Recommended:* words that are exactly true: what is deleted at once, what stays with nobody's name, and that Google's backups follow within months. For you and the designer.
15. **The web page for deletion** that Google Play asks for. *Recommended:* with the domain and the page that says what is kept, before the first store upload; it is one page.
16. **Opening Google's sign-in beyond the test list.** To show the app's name on Google's sheet, Google asks for a verified domain, a public home page and a privacy page on it ([brand verification](https://developers.google.com/identity/protocols/oauth2/production-readiness/brand-verification)). What the sheet shows before that, and whether the project's old name appears, is **not checked**; step 11 looks. *Recommended:* the domain now, as the plan already asks.
17. **The least age for an account.** *Recommended:* as in part 6, with the lawyer.
18. **How long the record of changes is kept** (the map's point 19). *Recommended:* two years, then the sweep deletes a line; yours to say.
19. **The three functions of today** stay in Iowa: their addresses are inside published apps.
20. **A second, throwaway project for step 11,** so that nothing irreversible is done to the real one before the lawyer has answered. It needs you to make a project and join it to billing, and a test build under another app id. *Recommended:* no, if question 1 can be answered now: every other line of part 1 can be undone.
21. **A deleted account's number stays taken.** *Recommended:* yes; it is what "never given twice" means, and it names nobody.
22. **Whether the kept sign-in travels in a phone's backup** to another phone. *Recommended:* left out of the backup, as the usage switch's file is; step 2 looks.

## Not read

So that nobody takes silence for a fact.

- Firebase's page of functions' prices (it answered "not found"); Firestore's prices for any one place; the price of the functions' stored images beyond 500 MB; Cloud Tasks' price and limits; how a spend cap is set.
- The last part of three long pricing pages (Firestore's, Cloud Run's, Identity Platform's): the tool read the first 100,000 characters of each.
- Android's troubleshooting page for Credential Manager; what happens on a phone without Google's services.
- What Google's sheet shows for an app in testing or not yet verified.
- Whether a free Apple account can use Apple's sign-in or notifications; Apple's rules for a return address.
- What `firebase-auth` and `firebase-firestore` add to the app and send by themselves.
- Whether Firebase's Android libraries run under Robolectric.
- ~~Whether the Authentication emulator carries claims; whether a `demo-` project name is a guarantee; which version of `firebase-admin` first has `fid`.~~ Checked in the emulator's half, 26 December 2026 ([its result](accounts-on-firebase-emulator.md)).
- How the database's copy on a phone is emptied at sign-out; where Firebase keeps a sign-in on the phone.
- Any law, and Google's terms for Firebase themselves.
