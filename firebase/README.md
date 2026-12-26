# `firebase/`

Cloud Functions (TypeScript) (ADR 0005); and, tried in the emulator only, the Firestore rules and the functions of accounts and roles (ADR 0054, [below](#accounts-and-roles-in-the-emulator-only-adr-0054)). `rules/` is a module of the Gradle build: the live's rules as the functions import them.

## The recitation proxy (ADR 0007)

`functions/src/recitation.ts` serves one surah's recitation by علي جابر with its timings, through Quran Foundation's Content API:
- the client credentials are Secret Manager secrets, read only by the function;
- the app never holds them;
- only that reciter and surahs 1–114 are served;
- the token is cached and renewed after a 401;
- a 429 waits and retries once;
- callers are rate-limited.

```bash
cd firebase/functions
npm install
npm test          # the proxy's tests (Node's own runner, no emulator needed)
npx tsc --noEmit  # type-checks the function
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


## Accounts and roles, in the emulator only (ADR 0054)

The first half of the accounts' trial ([its result](../docs/research/accounts-on-firebase-emulator.md)): the database's rules (`firestore.rules`), and the functions `account`, `house`, `voicePass` and `tick` (`functions/src/accounts/`), which ask the live's shared rules for every answer. **None of it is deployed, and none of it can be as it stands:**

- `firebase.json`, which a deploy reads, names neither the rules nor the index. The emulators read `emulator.json`.
- `npm run build`, which a deploy runs, leaves `functions/src/accounts` out, and `index.ts` makes those functions only inside the emulator suite. `functions/test/guard.test.ts` holds both.
- Deploying them is the owner's yes to lines 7 and 9 of the list in the result, and the change that lifts these guards.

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
- `npm run check` in `functions/` type-checks everything, the accounts' functions and the test program too.

`functions/scripts/way-out.ts` reads an export of the database and of the sign-ins with no Firebase code, and finds a person by the provider's own id: the rehearsal of leaving Firebase.
