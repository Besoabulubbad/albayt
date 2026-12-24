# `firebase/`

Cloud Functions (TypeScript) and, from Phase 7, the Firestore rules (ADR 0005).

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

