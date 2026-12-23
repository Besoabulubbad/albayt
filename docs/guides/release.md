# Publishing a version

How a version of the app that is handed out as a file reaches people (ADR 0010, ADR 0041). The store builds and the iPhone app are not published this way.

## In short

1. A version tag (`v0.1.1`) starts the release workflow on GitHub. It builds the `direct` release, signs it, and publishes it as a **candidate**: a GitHub Release marked as a pre-release.
2. The candidate is tried on the emulator: an older signed version finds it, fetches it, checks it and installs it.
3. The candidate is promoted. From then on it is the newest version, and every handed-out app is offered it.

Nobody is offered a version that was not tried first.

## What a release holds

| File | What it is |
|---|---|
| `albayt.apk` | The signed app file. Its name never changes, so one link always gives the newest: `https://github.com/Besoabulubbad/albayt/releases/latest/download/albayt.apk` |
| `latest.json` | The small file the app reads: the version, the address of this version's own app file, its size and SHA-256, one line of notes, the lowest version still allowed, and the lowest Android it runs on |

The page of the release itself carries the words a person needs to install the first time (`tooling/release/release-page.md`). That page is the link to send: `https://github.com/Besoabulubbad/albayt/releases/latest`.

## Versions

- A version is `major.minor.patch`. Its number, the one Android compares, is `major × 1 000 000 + minor × 1 000 + patch`, so `0.1.0` is 1000 and `0.1.1` is 1001.
- **The tag is the version.** The workflow gives it to the build (`-Palbayt.version`). Nothing in the tree holds the version, so the two cannot disagree.
- A build made without a version is a developer's build, `0.0.1`: older than every release. It asks nowhere for updates.

## Publishing, step by step

A version holds one thing a person can try ([the working rhythm](working-rhythm.md)). Before its tag, the commit passes the version's check, and the new thing is tried on the emulator as a person uses it.

```bash
git switch main && git pull
tooling/check/change.sh --no-format     # the version's check, on the commit that is tagged
git tag -a v0.1.1 -m "صفحة القمر"      # the message's first line is the version's one line of notes
git push origin v0.1.1                  # starts the workflow
gh run watch --repo Besoabulubbad/albayt
```

Then try it and promote it:

```bash
tooling/release/trial.sh v0.1.1         # on a running emulator; see below
tooling/release/promote.sh v0.1.1
```

A candidate that fails its trial is deleted, with its tag, and the fix is published under the next number:

```bash
gh release delete v0.1.1 --repo Besoabulubbad/albayt --cleanup-tag --yes
```

## The trial

`tooling/release/trial.sh v0.1.1` needs a running emulator and the signing key on this machine. It:

1. builds the same code as a release one patch older, signed with the real key, and told to ask the candidate's own `latest.json` instead of the newest version's;
2. removes the app from the emulator and installs that older build;
3. leaves the app open, with the line «تحديث متوفر» on the main page.

From there the update is done by hand on the emulator: «حدّث», the download, «ثبّت», the sheet before Android's question, Android's own screen for the permission, its question «هل المطلوب تحديث هذا التطبيق؟», and, the first time it sees the file, Play Protect's offer to scan it. Then `tooling/release/trial.sh v0.1.1 --ended` reads the version the emulator ends on, and fails unless it is the candidate's.

What the first trial showed (23 December 2026, Pixel 10 emulator, Android 17), to know what to expect:

- A build one patch below the first version is below the lowest allowed, so it shows the required update (U4). Later candidates are tried as ordinary updates, from the line on the main page.
- On Android 17 the system opens the app again by itself when the install ends. On the owner's Samsung phone it stayed closed.
- GitHub needs up to a minute and a half before it serves a release that was just published, promoted or changed. A check made in that minute says «تعذّر الفحص»; the next one finds it.

It refuses to run against anything but an emulator: it removes the app, and with it everything the app kept.

## Making a version required

`albayt.lowestAllowed` in `gradle.properties` is the lowest version that may still run. A phone on an older one shows only the update (U4) until it updates.

- Raise it only when an old version would break, in the same change that makes it so.
- It takes effect with the next published version, since it travels in `latest.json`.
- It can never be later than the version being published: the build refuses.

## The signing key

- Every release is signed with one key. A phone installs an update only if it is signed with the same key as the app it has.
- The key lives in two places: the repository's secrets on GitHub (`ALBAYT_KEYSTORE_BASE64`, `ALBAYT_KEYSTORE_PASSWORD`, `ALBAYT_KEY_ALIAS`, `ALBAYT_KEY_PASSWORD`), and with the owner, outside every repository. Secrets cannot be read back from GitHub, so the owner's copy is the only readable one.
- **If it is lost,** no installed app can ever be updated again. **If it leaks,** someone else can make updates that phones accept. It is never committed, never pasted into a message, and never printed in a log.
- Its public fingerprint is in `tooling/release/signing-certificate.sha256`. The workflow fails if the file it built is signed by anything else.

A release build on a developer's machine names the key through the environment:

```bash
export ALBAYT_KEYSTORE=/path/to/albayt-release.jks
export ALBAYT_KEYSTORE_PASSWORD=… ALBAYT_KEY_ALIAS=… ALBAYT_KEY_PASSWORD=…
./gradlew :app:android:directReleaseFiles -Palbayt.version=0.1.1
```

Without the key a release build is unsigned and cannot be installed.

## What is checked, and where

| Check | Where |
|---|---|
| The version's shape and its number | `ReleaseVersionTest` (build logic) |
| The small file's fields, as the app reads them | `ReleaseVersionTest`, and `ReleaseFileTest` in `core:update` |
| The app file is signed by our key and no other | the workflow, against the committed fingerprint |
| An older version updates itself to the candidate | the trial, on the emulator, before it is promoted |
| The store build cannot update itself | `check…StoreRules`, on every `check` |
