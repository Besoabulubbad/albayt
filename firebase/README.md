# `firebase/`

Cloud Functions (TypeScript) (ADR 0005), and the Firestore rules and the functions of accounts and roles (ADR 0054, [below](#accounts-and-roles-adr-0054)). `rules/` is a module of the Gradle build: the live's rules as the functions import them.

## The recitation proxy (ADR 0007)

`functions/src/recitation.ts` serves one surah's recitation by علي جابر with its timings, through Quran Foundation's Content API:
- the client credentials are Secret Manager secrets, read only by the function;
- the app never holds them;
- only that reciter and surahs 1–114 are served;
- the token is cached and renewed after a 401;
- a 429 waits and retries once;
- callers are rate-limited.

```bash
./gradlew :firebase:rules:toFunctions   # once, and after the live's rules change: the functions are one package
cd firebase/functions
npm install
npm test          # every test that needs no emulator
npx tsc --noEmit  # type-checks the functions
```

### What the owner runs (never paste the secret in chat or the repo)

1. **Spike B** checks that علي جابر's files come with word timings (plan.md). Run it on your machine; it writes nothing:
   ```bash
   cd firebase/functions
   read -s QF_CLIENT_ID; read -s QF_CLIENT_SECRET; export QF_CLIENT_ID QF_CLIENT_SECRET
   npm run spike-b
   ```
   Paste back the printed lines. They hold no secret.
2. **The Firebase project** `quran-community-380a5` (its id cannot be renamed, ADR 0037) on Blaze with a budget alert (Phase 7).
3. **The secrets**, once the project exists:
   The Firebase CLI is pinned in this project (`npx firebase`), so there is no global install:
   ```bash
   cd firebase/functions
   npx firebase login
   npx firebase functions:secrets:set QF_CLIENT_ID --project YOUR_PROJECT_ID
   npx firebase functions:secrets:set QF_CLIENT_SECRET --project YOUR_PROJECT_ID
   ```

## Forgetting an install (ADR 0048)

`functions/src/forget.ts` asks Firebase to delete what one install sent to Analytics, when a person turns usage counts off. It is given the install's random number and nothing else, and keeps and logs nothing.

### What it needs in the project

1. **Google's Analytics Admin API enabled** in the Cloud project (APIs and services, library, "Google Analytics Admin API"). Without it the function answers `SERVICE_DISABLED`.
2. **The property's number.** Analytics, Admin, Property details. It is `567423433`, the default in `index.ts`; a deployment that is not interactive reads it from `functions/.env` (`ANALYTICS_PROPERTY=567423433`), which git ignores.
3. **Leave to delete.** The function runs as `967192099419-compute@developer.gserviceaccount.com`. If Analytics answers `PERMISSION_DENIED` without `SERVICE_DISABLED`, add that address as Editor in Analytics, Admin, Property access management.
4. **The address is kept out of the log** (ADR 0048): the project's logging has an exclusion, `forget-install-requests`, for the requests to `forgetinstall`. If the project is ever made again, add it again (Logging, Log router).

All four are in place since 24 December 2026.

```bash
cd firebase
npx --prefix functions firebase deploy --only functions:forgetInstall --project quran-community-380a5
```

When it cannot ask, the function says why with Google's own fixed codes and nothing else, in its answer and in its log.

## Telling phones of a version (ADR 0049)

`functions/src/announce.ts` reads the two small files the releases publish and sends each version's number to the phones that listen for it. It needs nothing set and no key: it sends as the project itself.

```bash
cd firebase/functions
npx firebase deploy --only functions:announceUpdate --project quran-community-380a5
```

`tooling/release/promote.sh` calls it after every promotion.


## Accounts and roles (ADR 0054)

The database's rules (`firestore.rules`, with its one index) and the functions `account`, `house` and `tick` (`functions/src/accounts/`), which ask the live's shared rules for every answer. How they were tried, and the steps onto the real project: [the result](../docs/research/accounts-on-firebase-emulator.md).

### The lives' schedule (ADR 0054, its second amendment)

`house` sets a live, changes it and cancels it, answers the schedule to whoever is signed in, and keeps «ذكّرني» for a person and a live (`functions/src/accounts/lives.ts`); `tick` moves what the clock moves, and sends each phone of each person who asked the word that a live is near, has begun, or is off. Who may do what, what a plan may be and what time does are the rules of `:core:live`, asked through `:firebase:rules` (`Lives.kt`). A live is kept once, in `plans/`, which no rule names; nothing is written to `lives/`, which the rules let anyone read until they closed with ADR 0059's. No index of the database changed for it. How it is tried: `emulator/lives.test.ts`, and in the app's own module `EmulatorScheduleTest` ([realtime.md](../docs/specs/realtime.md), "The schedule, on Firebase").

**When the schedule moved, every phone that listens is told so and nothing else** (ADR 0054, its third amendment, proposed): one message to the subject `lives`, by `house`, `tick` and, where an account that set lives is deleted, `account` (`house.ts`, `tellMoved`; `lives.ts`, `scheduleMoved`). It is the one message that goes to a subject, its type holds no other field, and a press waits for it half a second at most. How it is tried: `emulator/moved.test.ts`. It needs nothing set and no key.

### A live that runs (ADR 0054, ADR 0059)

`house` carries a live that runs (`live`, `seeLive`; `functions/src/accounts/onair.ts`): every request of it is judged by the rules on the live as it is kept, the voice server is ordered to follow it, and each phone is sent its own cut ([realtime.md](../docs/specs/realtime.md), "A live, on Firebase"). `tick` tells it the time when nobody asks. How it is tried: `emulator/onair.test.ts`, with the program beside the voice server standing in for itself (`mac.ts`), and in the app's own module `EmulatorLivesTest`.

### What a phone is told (ADR 0054, its amendment)

`account` keeps a phone's address at Cloud Messaging with its account (`phone`), for a signed-in person who lets the app notify, and takes it back (`leave`); `house` tells that person's phones what happened, by kind and with nothing else (`house.ts`, `PhoneWord` and `tellPhones`); `tick`'s daily sweep forgets a phone not seen for two months. A message is a data message with no part Android shows by itself, and an address the sender calls no longer registered is taken off (`sender.ts`). It needs nothing set and no key: the functions send as the project itself, as `announceUpdate` does.

In the emulator nothing is sent: Cloud Messaging has none, and each message is handed to the test that listens at `TRIAL_SINK`. That a message arrives is seen on a real phone only.

### The service's orders to the voice server (ADR 0059)

`orders.ts` writes an order and waits for its answer; `program.ts` is what the program beside the voice server asks with its word; the database's rules let that program's sign-in read an order and answer it, and nothing else. What holds all of it: [realtime.md](../docs/specs/realtime.md), "The service's orders to the voice server". Tried by `emulator/voice-orders.test.ts`, and with the program and a voice server by `server/try.sh`.

### On the real project

**Only by `deploy-accounts.sh`, one step at a time, each on the owner's word for that step.** The steps, what each prints and what undoes it are in the result, "The real project, step by step".

```bash
firebase/deploy-accounts.sh <step> --project <the project's id> --plan   # says what the step would do; does nothing
firebase/deploy-accounts.sh <step> --project <the project's id>          # says it, and waits for `yes` at the terminal
```

- **Never `firebase deploy --only firestore` by hand.** On a project with no database it makes one by itself, with no question; the database's place can never be changed. The step `rules` looks first and refuses unless the database is there and in Belgium.
- **Never `firebase deploy --only functions`.** The step `functions` deploys the three by name. `recitation`, `announceUpdate` and `forgetInstall` stay where they are, and `test/guard.test.ts` holds that this code declares them as before.
- **The voice's two functions need secrets, and the others do not wait for them.** `voicePass` needs `LIVEKIT_API_KEY` and `LIVEKIT_API_SECRET`, `voiceProgram` needs `VOICE_PROGRAM_WORD` ([ADR 0059](../docs/adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). They have a step of their own, `voice`, which stops before it changes anything when one of the three is not in the store. `account`, `house` and `tick` are deployed by the step `functions`, with or without them: the tool asks for every secret a build *defines* (`defineSecret`), whichever functions it was told to deploy, and for one a function only *names* when that function is being deployed (read in firebase-tools 15.38.1). So the voice's are named as plain words and never defined, and `test/guard.test.ts` holds it.
- **The step `voice` also** gives the functions' own account leave to sign as itself (`scripts/sign-leave.mjs`), which the program's sign-in needs, and keeps the two functions' callers' addresses out of Google's log (`voice-requests`). The steps in order, with the secrets' commands: [the voice server's page](../docs/research/voice-server.md#the-real-project).
- **The pass shown to a real voice server.** `VOICE_KEYS=<the key file of tooling/voice-trial/server.sh> firebase/emulator.sh "<a command>"` gives the emulator that server's made-up key in place of its own, so that `tooling/voice-trial/pass.test.ts` can show the function's pass to the server running on this Mac ([the voice server's trial](../docs/research/voice-server.md)).
- **Any deploy now needs the live's rules built first:** `./gradlew :firebase:rules:toFunctions`. `npm run build` says so if they are missing. This is true of the three older functions too, since they are one package with the new ones.

### In the emulator

```bash
./gradlew :firebase:rules:toFunctions   # the live's rules, compiled to JavaScript, into functions/rules/ (not committed)
cd firebase/functions && npm ci         # once
cd .. && ./emulator.sh                  # starts the emulators, runs functions/emulator/*.test.ts, reads the output
./emulator.sh "<command>"               # the same emulators, with that command run in place of the tests
```

- **Nothing real is reached.** The run is under the made-up project `demo-albayt`, gives the Firebase tool an empty folder for its settings so that it holds no sign-in, and makes up the secrets it needs in `functions/.secret.local`, which git ignores and the run removes. Never give it the real project's id.
- **It needs** Node 22 and a JDK of 25 or later; the script finds the JDK by itself.
- **The tests are from outside:** `functions/emulator/world.ts` speaks plain HTTP to the emulators and names no Firebase library. Every address in them is made up, on `example.com`.
- **What the functions would send** to phones is handed to the test in place of Cloud Messaging, which has no emulator. Nothing is sent.
- **What the run leaves** is in `firebase/.trial/` (the output, the export of the way out), which git ignores.
- `npm run check` in `functions/` type-checks everything, the test program too. `npm test` needs no emulator: it also drives `deploy-accounts.sh` with a stand-in for the Firebase tool, and reads what a deploy would hold from the built code.

`functions/scripts/way-out.ts` reads an export of the database and of the sign-ins with no Firebase code, and finds a person by the provider's own id: the rehearsal of leaving Firebase.
