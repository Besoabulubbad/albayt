# 0041 — Round 2's answers, and the app's own update from start to end

- **Status:** accepted, amended by [0042](0042-design-v10-final-package.md) and [0043](0043-the-working-rhythm.md)
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** product, design, release, security
- **Amends:** [0010](0010-self-updating-apk.md), [0038](0038-design-v10-answers.md), [0040](0040-roles-and-access.md)

## Context and problem statement

The designer answered round 2 of the requests on 23 December, with the owner choosing each answer (`design/v10/DESIGN-ANSWERS-v10.md`, "Round 2: answers"), and drew the owner's page, the update notice and the lines of the main page. The same day the owner asked that the app handed out as a file carry its **whole** update cycle from its first version: he will run it on his own phone and follow the work through it. ADR 0010 decided that the app updates itself; ADR 0038 moved that work to right after the main page and left open where "the latest version" lives. This record settles the choices ADR 0040 left open and says what the update must do.

## Decision drivers

- The owner must be able to trust an update on his own phone: nothing installs that we did not sign.
- An update must reach a person whether or not they open the app.
- A version that can no longer work must be stopped, not left to fail.
- One source of truth: the answers file for the look, this record for what the app does.

## Options considered

For where "the latest version" lives:

1. **Firestore, with a push** (ADR 0010).
2. **A small file published beside the app file,** on GitHub Releases.
3. **Our own service.**

## Decision outcome

### Roles, as the owner chose them (settles ADR 0040's open choices)

| Level | In Arabic | Can do | Removed by |
|---|---|---|---|
| The top owner | مالك | Everything on the owner's page | Nobody. Who he is changes on the server only |
| An owner | مالك | Everything the top owner can, except removing owners | The top owner, in the app |
| | مشرف أول | Gives and takes away «مشرف» and «قارئ» | An owner |
| | مشرف | Moderates the live and reads «الآراء» | An owner or a «مشرف أول» |
| | قارئ | Starts and runs a live | An owner or a «مشرف أول» |
| A member | عضو | Nothing | |

- **Who can make an owner:** the server only, never the app.
- **Who sees the list of everyone:** owners only. A «مشرف أول» has no list: he types, and sees only the people who match.
- **Names.** Sign-in takes the first name, the last name and the email. Right after, the person chooses **the name people see** (A4b).

| | The name people see | The full name | The email | Can search by |
|---|---|---|---|---|
| Everyone, and a «مشرف» | Yes | No | No | |
| «مشرف أول» | Yes | Yes | No | The name people see, the full name, the account number, the whole email |
| An owner | Yes | Yes | Yes | All four, and can browse |

- **The account number** is eight digits, shown in حسابي, for people whose email is hidden.
- «ما نحفظه عنك» says who sees the full name and the email.

### Opened features, and the rest of the owner's page

- The three states of ADR 0040 stand: closed, open for chosen people, open for everyone.
- **A closed «دراسة» is shown with a lock,** on its switch in the reader, on «ادرس», on «الدراسة مباشرة» and on «الآيات المتشابهة». Collections, notes, bookmarks and the advanced search are not part of it and stay open.
- When a part opens for a person, nothing tells them: the lock goes.
- **The question subjects** are set by the owner: two at least, six at most. **The radio's stations** and **the announcement line** (80 characters, no links) are set there too.

### The app's own update, the whole cycle

For the app handed out as a file (the `direct` build). The store build uses the store's own update; the iPhone app is updated by Apple's ways.

| Step | What happens |
|---|---|
| **Publish** | A version tag starts the release workflow. It builds the app, signs it with the key kept in GitHub's secrets, and publishes it as a GitHub Release with a small file beside it: the version, the app file's size and SHA-256, a line of notes, and the lowest version still allowed |
| **Learn of it** | Three ways: when the app opens; a check in the background about twice a day; and by hand, from a row in الإعدادات |
| **Tell the person** | A line under the main page's head (U1); a system notification when the check found it in the background; and the row in الإعدادات |
| **Download** | In the background, with its progress (U2). It resumes after a lost connection |
| **Check the file** | Its SHA-256 must equal the published one, and it must be signed by the same key as the app that is running. A file that fails either is deleted and never offered (U5) |
| **Install** | Through Android's own installer. The first time, a sheet explains the question Android is about to ask (U3) |
| **A required update** | When the running version is lower than the lowest allowed, a full screen (U4) locks the app until it is updated. Offline, the last value the app knew still holds |

- **Chosen: option 2,** a small file beside the app file. Firestore is not in use (ADR 0036), and a file on the same release cannot disagree with the app file it describes. A push can be added later; the background check does not need it.
- **Marking a version as required** is done when it is published: the release workflow takes the lowest version still allowed.
- **Ready with the first version that is handed out** (plan, stage 1b). Nothing of the cycle waits for a later version.

Added on 23 December 2026, while the cycle was built. Each of these has to be right in the first version, because a version already on a phone cannot learn it later.

- **A version a phone's Android cannot run.** The small file also says the lowest Android the version runs on (`minSdk`). A phone below it is never offered that version and is never locked by it: the version it runs is its last. Without this, such a phone would be told to update to a file Android refuses, for ever.
- **The small file can grow.** A field the app does not know is passed over, so a later version of the file can say more without breaking the versions already handed out.
- **How an install can end.** The person says no to Android's question, or Android stops it for its own reasons: the checked file stays, and «ثبّت» asks again. The phone has no room: said as U5's «لا مساحة كافية على هاتفك.», and trying again does not fetch the file again. Android refuses the file: it is deleted and fetched anew, as a file that failed its checks.
- **The notification** is shown to a person who has allowed notifications. The app does not ask for them because of an update; it asks where the design says (the first «ذكّرني», and a notification switch in الإعدادات). The line on the main page never depends on it.
- **After the install** Android closes the app and does not open it again; the person opens it. Asked of the designer (round 3).

Added on 23 December 2026, with publishing ([the release guide](../guides/release.md)):

- **A version is published as a candidate first.** The workflow marks the release as a pre-release, which the app's fixed address does not see. It is tried on the emulator, an older signed version updating itself to it, and only then made the newest. So "on the emulator, before each release" is done on the very files people will receive.
- **The tag is the version.** `v0.1.1` gives the name `0.1.1` and the number `major × 1 000 000 + minor × 1 000 + patch`. Nothing in the tree holds the version.
- **The app file has one name,** `albayt.apk`, in every release, so one link always gives the newest version. The small file points at its own version's copy, so the size and SHA-256 it names never describe another file.
- **Only a release asks for updates by itself.** A developer's build asks nowhere, unless a trial names a place.
- **The workflow fails unless the file is signed by our key and no other.** The key's public fingerprint is committed for that.

### The line about usage data

The answers file says the line (H1f) points to a switch that is off. The owner then decided that collection is on by default (ADR 0039). The line stays, and becomes the place people are told; its words are asked of the designer again.

### Consequences

- **Good:** the owner's page is drawn once, with its rules, before the live is built.
- **Good:** an update cannot be forged by whoever controls a network: it needs our signature.
- **Good:** a broken version can be stopped by the next release.
- **Bad:** a required update locks a person out until they update. It is used only when an old version would break, and the screen says so plainly.
- **Bad:** the background check wakes the app twice a day. It asks for one small file and stops there unless a version is new.
- **Neutral:** the notification for an update and the row in الإعدادات are not drawn yet; they are asked of the designer, and built in the pattern of their neighbours meanwhile.

### Confirmation

- A newer published version is found at start, in the background and by hand; an equal or older one is not (tests).
- A file with a wrong checksum, a wrong size or another signer is refused and deleted (tests).
- A download that is cut resumes and ends in the same file (test).
- A version below the lowest allowed shows only the update, also after a restart and offline (tests).
- A version this phone's Android cannot run is not offered and does not lock the app (test).
- Each way an install can end is told apart, and a hand-over that is cut takes its session back (tests).
- Every `play` build is checked on every `check`: it does not contain the update's module, and its merged manifest does not ask to install packages (`check…StoreRules`, ADR 0010).
- On the emulator, an installed version updates itself to the next from a test server, end to end, before each release.
- The rule tests of ADR 0040 use the five levels: nobody but the top owner removes an owner; a «مشرف أول» never receives the list of everyone or an email.

## Pros and cons of the options

### 1. Firestore, with a push

- Good: the notice arrives at once.
- Bad: brings Firestore back for one value, and two places must agree.

### 2. A small file beside the app file

- Good: no service to run; the file and the app are published together or not at all.
- Bad: the person hears of an update at the next check, not the same minute.

### 3. Our own service

- Good: full control.
- Bad: the service lives on a laptop for now, and an update must not depend on it.

## Links

- `design/v10/DESIGN-ANSWERS-v10.md`, "Round 2: answers"; screens O1 to O8, A4b, H1d to H1f, U1 to U5, Q8L
- [0010](0010-self-updating-apk.md), [0039](0039-usage-data-v10.md), [0040](0040-roles-and-access.md); [the plan](../plan.md), stage 1b
- Android's installer for apps that update themselves: <https://developer.android.com/reference/android/content/pm/PackageInstaller>
