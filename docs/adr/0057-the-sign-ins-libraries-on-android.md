# 0057 — The sign-in's libraries on Android, and what each sends

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** engineering, on the owner's leave for technical choices; ADR 0054, which he decided, put the sign-in in Firebase Authentication with Google's sheet
- **Tags:** accounts, privacy, firebase, android
- **Amends:** [0054](0054-accounts-roles-and-live-reminders-on-firebase.md) (names its libraries on Android; its "the iPhone app gets Firebase" is not done by this)

## Context and problem statement

[ADR 0054](0054-accounts-roles-and-live-reminders-on-firebase.md) decided that "sign-in is Google's and Apple's, through Firebase Authentication", Google first, on Android. It named no library. `CLAUDE.md` asks for an ADR for anything that sends data: "Never add an SDK that sends data without an ADR." The first real side of the seam to the service ([realtime.md](../specs/realtime.md), "The Android side") is the session and the person's own account, and it needs libraries in the Android app. This page names each, says what it sends and to whom, and says which libraries were left out.

## Decision drivers

- Nothing is sent that the sign-in does not need, and nothing at all for a person who does not sign in.
- Usage counts are never tied to an account (ADR 0054): the library that knows who is signed in and the library that counts never meet.
- Only libraries Google keeps, at the versions the pinned list holds together (ADR 0048).
- The seam stays the seam: no screen and no rule of the app learns of any of them.

## Decision outcome

**Three libraries of Google's join the Android app that is handed out as a file, in one new module, `:core:accounts`. Two that the plan had named are left out.**

| Library, as pinned in `gradle/libs.versions.toml` | What it is for | What it sends, and to whom |
|---|---|---|
| **Firebase Authentication**, `com.google.firebase:firebase-auth` 25.0.0, by the pinned list 35.3.0 | Hands Google's signed word to Firebase, which checks it with Google; keeps the sign-in on the phone and renews its pass | To Google's Authentication service, "run only from US data centers", and only when a person signs in or their pass is renewed: Google's signed word for the person (which holds their Google id, email, full name and the address of their photo), and with every request the phone's address, "user agent strings" (the library's version and the phone's platform) and "the Firebase Android App ID" ([Firebase: data disclosure](https://firebase.google.com/docs/android/play-data-disclosure), "Firebase Authentication"). Google keeps "logged IP addresses for a few weeks", and the rest "until the Firebase customer initiates deletion of the associated user", then removes it "from live and backup systems within 180 days" ([Firebase: privacy](https://firebase.google.com/support/privacy)) |
| **Credential Manager**, `androidx.credentials:credentials` 1.6.0, with its side for Google Play services, `credentials-play-services-auth` 1.6.0 | Shows Google's own sheet over the app, where the person chooses a Google account ([Android: Sign in with Google](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation), "Create the button flow") | Nothing by itself. When the person presses «تابع بحساب Google» it hands the request to the phone's own Google Play services, which talk to Google: our project's web client id, a random word made for that one request, and the app's package name and signature, which Google checks against the two the owner registered. At a sign-out it tells the phone's providers to forget the choice (`clearCredentialState`) |
| **Google's id library**, `com.google.android.libraries.identity.googleid:googleid` 1.2.1 | Makes the request for the sheet (`GetSignInWithGoogleOption`) and reads its answer (`GoogleIdTokenCredential`) | Nothing: it builds and reads what Credential Manager carries |

**Left out, on purpose:**

- **No functions library of Firebase's.** The function `account` is asked with the callable protocol over the app's own HTTP client (Ktor), as `recitation` and `forgetInstall` already are ([callable protocol](https://firebase.google.com/docs/functions/callable-reference)): the sign-in's pass in `Authorization`, and `{"data":{…}}`. So a request to our function carries exactly those two things, and a test reads a request as it leaves to hold it to that (`HttpFunctionsTest`). This is the plan's own recommendation ("no functions library is added", [accounts-on-firebase.md](../research/accounts-on-firebase.md), "Shared code and Firebase").
- **No Firestore.** No phone writes to the database, and in this piece none reads it either: the account is what `account` answers. A role given or taken elsewhere is learned by asking again, at each start and each time the app returns to the front, not by a listener that holds a connection open. A listener can join later behind the same seam if the live needs changes to arrive within a second.
- **No library for `Task`.** Firebase's two calls are awaited by ten lines of the module's own.

### How the rules of privacy are held

- **Nothing of these libraries runs for a person who is not signed in and is not signing in.** Firebase Authentication is asked for only when a sign-in is made or one is kept, and Firebase does not make it by itself when it starts (read in the library's own registrar, 25.0.0: it is not marked to start with the app); Credential Manager only at the press. A test holds the first (`AccountsOnFirebaseTest`: the library is not touched for a person who never signed in).
- **The way in is offered only to a person who turned «النسخ المبكرة» on,** while the sign-in is being tried ([screens/account.md](../specs/screens/account.md), "Who is offered the way in"). Everyone else has the app of a build with no service, state for state.
- **Usage counts are never tied to the account.** `:core:accounts` brings no counting library and does not know `:core:firebase` or `:core:analytics`; they do not know it or the sign-in's libraries; no line of the app sets a user id on anything; and a person who holds a role is not counted (`RoleHeld`, unchanged). `ArchitectureTest` holds all four, in the code and in the modules' build files.
- **No secret and no id is typed.** The project's id and the web client's id are read from what the build makes of `app/android/google-services.json` (the Google services plugin's `default_web_client_id`), which is not in the repository. A build whose settings file has no such client has no sign-in and is bound to nothing.
- **The client's id is read by its name, so the shrinker is told to keep it.** No code can name a resource that some builds do not have, and a release's shrinker takes out what no code names: the first shrunk app built from this change had no client id and so no sign-in, and said nothing. `app/android/src/direct/res/raw/sign_in_keep.xml` keeps it; a test holds the file to the name the code reads (`ArchitectureTest`), and the shrunk app was built again and read: the resource is there, and so is the one class Credential Manager finds by name.
- **What the phone keeps:** Firebase's own file with the sign-in, and a small file of ours, `session`, with the account as the service last gave it (the chosen name, the picture's number, the account number, the role, the day). Ours is left out of the phone's backup, in both sets of backup rules; a sign-in that a backup carries to another phone finds no account beside it and is dropped, so nobody is signed in on a phone they did not sign in on. Signing out, a deleted account and a sign-in the service ended each empty both.
- **What is said in the phone's log,** under the app's own tag, is the kind of a failure: an HTTP status, the protocol's code, an error's class, Credential Manager's type. Never an error's own words, an email, a name, an id or a pass.
- **The store's build has none of it.** The `play` flavour has no switch «النسخ المبكرة», so it has no way in; `:core:accounts` is a dependency of the `direct` flavour alone. `check…StoreRules` is unchanged.

### What they add to the handed-out app's manifest (read on the merged manifest, 26 December 2026)

Three permissions, none of which the phone asks the person for, and none of which the app's own code uses:

| Permission | Brought by | Why it is there |
|---|---|---|
| `android.permission.USE_BIOMETRIC`, `android.permission.USE_FINGERPRINT` | `androidx.biometric`, which Credential Manager's Play services side depends on | For passkeys, which the app does not use |
| `com.google.android.providers.gsf.permission.READ_GSERVICES` | Google's reCAPTCHA library, which Firebase Authentication depends on | For sign-in by phone number or password, which the app does not have |

- **They are left in for the first version,** and said here. The app takes out what Firebase's libraries ask for on advertising's behalf (ADR 0048); these three could be taken out the same way. They are not, yet, because nothing but a real phone shows Google's sheet, and a sign-in that failed on its first try must not have a removed permission among its possible causes. *Proposed:* take them out once a sign-in has been seen to work on a phone, and try it again.
- **Components:** two hidden activities and a metadata service of Credential Manager's Play services side, Google sign-in's hub activity and revocation service, and Firebase Authentication's two activities (a web sheet for other providers, and reCAPTCHA). None is exported to other apps by us, and none is started by anything the app does but the press on «تابع بحساب Google».
- **The store's build** has none of the above: its manifest is unchanged.
- **Nothing is added to the app's own shrinker rules.** Credential Manager's Play services side brings its own rule, which keeps the one class the library finds by name; the other two say they are safe to shrink (read in the libraries' own packages).

### Where it lives, and why not beside the counts

A module of its own, `:core:accounts`, not `:core:firebase`. `:core:firebase` is where usage counts and crash reports go, and ADR 0054 says the counting library is given no user id. Two modules that do not depend on each other make that a fact of the build that a test can read, not a habit: no line can hand who is signed in to the library that counts, because neither can see the other.

Its rules (`AccountsOnFirebase`) are shared Kotlin over four narrow things (the provider's sheet, the sign-in, the functions, what the phone keeps) and name no library; Android answers each. This is the plan's choice A, "Firebase's own libraries behind a small port of ours". The iPhone answers the same four when its turn comes; until then the iPhone app is bound to nothing.

### Consequences

- Good: one press to sign in, with no library in the app that Google does not keep, and none that sends anything for a visitor.
- Good: the whole of it is proven against the emulator suite with Firebase's own library on the JVM. "Whether Firebase's Android libraries run under Robolectric" was not checked in the plan; **checked by trying, 26 December 2026: Firebase Authentication 25.0.0 does,** with the main thread running by itself (`LooperMode.INSTRUMENTATION_TEST`).
- Bad: Google Play services must be on the phone, working and recent, for Google's sheet. A phone without them has no way in: the app says nothing false and offers none from the first try on ([realtime.md](../specs/realtime.md)).
- Bad: the sign-in's library and Google's sheet bring their own code into the handed-out app. **Measured on the shrunk app, 26 December 2026: at most 0.6 MB.** The handed-out app built from this change, shrunk and not yet signed, is 10,626,728 bytes; version 0.14.1 as published was 10,039,113. The difference also holds the owner's page, which landed between the two.
- Neutral: a role given or taken elsewhere reaches a phone at its next start or its next return to the front, not within a second. Nobody can give a role from the app in this piece; the owner's page decides whether that is fast enough.
- **Owed:** the iPhone's side (ADR 0054: "Apple with the iPhone app"); Apple's sheet on Android; the phone's messaging address given to `account`, with the reminders.

### Amended, 26 December 2026: the owner's page is asked the same way

Later the same day `House` was bound behind the seam for an owner and a «مشرف أول» ([realtime.md](../specs/realtime.md), "The owner's page"). It changes three sentences of this page, and adds no library. *Proposed by engineering with that change; the owner's to strike.*

- **The function `house` is asked as `account` is:** the callable protocol over the app's own HTTP client, with the sign-in's pass and what is asked, and nothing else (`HttpFunctions`, unchanged). Still no functions library, and still no Firestore: no phone reads or writes the database, and nothing is listened to.
- **Nothing at all is still sent for a person who does not sign in.** The seam would tell a visitor's phone what is open for everyone (ADR 0040); this side does not ask, and such a phone is told of nothing ([the map](../specs/stage-5-map.md), point 57). The contract's test house says so of itself.
- **What an owner's phone keeps is one thing more:** beside the account, in the same file `session`, the record of changes as the service last gave it to that owner (at most 200 lines: for each, the two accounts' ids, the names they chose, their pictures' numbers, the two roles and the moment). It is there so that «سجل التغييرات» says what was last known from a start's first moment and with no connection, which that page promises and has no other state for. It is left out of the phone's backup with the file, and it leaves the phone at a sign-out, with a deleted account, and when the person is no longer an owner. Nobody but an owner is sent the record, so nobody else's phone keeps it. A «مشرف أول»'s and an owner's phones keep nothing else of other people: what a search finds is on the page and nowhere after.
- **"Nobody can give a role from the app in this piece"** (Consequences) is no longer so: an owner and a «مشرف أول» can. A role still reaches its person at their phone's next start, return to the app, or press on a page of the house, and the service refuses a person whose role was taken at their very next request, whatever their phone still shows.

### Amended, 26 December 2026: two libraries the app already had, named by this module too

With the phone told of its account ([ADR 0054](0054-accounts-roles-and-live-reminders-on-firebase.md), its amendment; [realtime.md](../specs/realtime.md), "A phone is told"), `:core:accounts`' Android side names two more of Firebase's libraries. Neither is new to the app: the shell has held the first since ADR 0049, and `:core:firebase` the second since ADR 0048. *Proposed by engineering with that change.*

| Library, by the pinned list 35.3.0 | What this module does with it | What is sent, and to whom |
|---|---|---|
| **Firebase Cloud Messaging**, `firebase-messaging` 26.0.3 | Asks that the phone be registered by its install's id (`register`) before its address is given | To Google's messaging service: what registering an install sends, which the app's own start already sent for the word of a version (ADR 0049) |
| **Firebase installations**, `firebase-installations` 20.0.1 | Reads the install's id, only when an address is to be given: for a signed-in person who lets the app notify | Nothing by itself. The id is then sent to our function `account`, with the sign-in's pass, and to nothing else |

- **"Owed: the phone's messaging address given to `account`"** (Consequences) is done.
- **"What the phone keeps"** is three things more, in the same file `session`, outside the backup: the address the messaging service last gave the phone; the address the service was given, for whom and when; and that the account's notices were turned off on this phone, if they were. The second leaves at a sign-out; the other two are the phone's own.
- **The manifest of the handed-out app gains one line,** `firebase_messaging_installation_id_enabled`, and no permission: `POST_NOTIFICATIONS` was there for the update's notification. The store's build has none of it.
- **The counting modules still know nothing of this one,** and it of them: `ArchitectureTest` is unchanged and holds.

### Amended, 26 December 2026: the lives' schedule is asked the same way

With the schedule for real ([realtime.md](../specs/realtime.md), "The schedule, on Firebase"). It adds no library and changes no sentence of this page. *Proposed by engineering with that change.*

- **The schedule is asked of `house`,** as the owner's page and the requests are: the callable protocol over the app's own HTTP client, with the sign-in's pass. Still no functions library, and still no Firestore: no phone reads or writes the database, and nothing of the database is listened to. A page that stands open asks again each minute, and since 27 December 2026 at once when the service says that the schedule moved ([ADR 0054](0054-accounts-roles-and-live-reminders-on-firebase.md), its third amendment, proposed), by the messaging library the app already has.
- **Nothing at all is still sent for a person who does not sign in.** The database's rules would let anyone read the lives' cards, and the seam would show a visitor the schedule; the functions write no card where those rules reach (ADR 0054, second amendment), and this side does not ask, so a visitor's phone has no schedule and its ذِكر is as it was. That is the smallest answer that keeps this page's first driver, and it is the owner's to change ([the map](../specs/stage-5-map.md), point 57).
- **One thing more is sent with a request:** the name of the phone's time zone, with a live that is set or changed, and for nothing else.

### Confirmation

- `ArchitectureTest`: the sign-in's libraries are named only by `:core:accounts`' Android side; a feature and `:core:domain` learn nothing of Firebase; who is signed in is never handed to the counting library.
- `HttpFunctionsTest`: what a request to a function carries.
- `EmulatorContractTest`, `EmulatorFlowTest` and `EmulatorHouseTest`: the seam's promises and the whole flows, with Firebase's own library, against the emulator suite under the made-up project `demo-albayt`.
- The merged manifests of both flavours, read for what the libraries add (above).

## Links

- [realtime.md](../specs/realtime.md), "The Android side"; [screens/account.md](../specs/screens/account.md); [accounts-on-firebase.md](../research/accounts-on-firebase.md), part 4, step 2
- [Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin); [Android: Credential Manager, troubleshooting](https://developer.android.com/identity/sign-in/credential-manager-troubleshooting-guide)
- ADR [0039](0039-usage-data-v10.md), [0048](0048-firebase-on-android-usage-counts-and-crash-reports.md), [0054](0054-accounts-roles-and-live-reminders-on-firebase.md)
