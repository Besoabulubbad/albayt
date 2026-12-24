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

### What the owner does once, before it works

1. **The property's number.** In Google Analytics: Admin, Property details. It is a number of nine or ten digits, and is not a secret.
2. **Leave to delete.** In Google Analytics: Admin, Property access management, add the function's own account with the role Editor. Its address is shown in the Google Cloud console under Cloud Run, `forgetinstall`, Security (by default `PROJECT_NUMBER-compute@developer.gserviceaccount.com`).
3. **Deploy,** with the property's number:
   ```bash
   cd firebase/functions
   echo "ANALYTICS_PROPERTY=THE_NUMBER" > .env        # git ignores it
   npx firebase deploy --only functions:forgetInstall --project quran-community-380a5
   ```
4. **Keep the address out of the log** (ADR 0048): in Google Cloud, Logging, Log router, add an exclusion for the requests to `forgetinstall`, so who turned counting off is not kept even for 30 days.
5. **Proof:** on a phone or the emulator, turn «ساعدنا بتحسين البيت» off; the function's log shows one call answered, with no number in it.

## Telling phones of a version (ADR 0049)

`functions/src/announce.ts` reads the two small files the releases publish and sends each version's number to the phones that listen for it. It needs nothing set and no key: it sends as the project itself.

```bash
cd firebase/functions
npx firebase deploy --only functions:announceUpdate --project quran-community-380a5
```

`tooling/release/promote.sh` calls it after every promotion.

