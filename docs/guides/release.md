# Publishing a version

How a version of the app that is handed out as a file reaches people (ADR 0010, ADR 0041). The store's version has [a guide of its own](google-play.md), and the iPhone app is not published yet.

## In short

1. A version tag (`v0.1.1`) starts the release workflow on GitHub. It builds the `direct` release, signs it, and publishes it as a **candidate**: a GitHub Release marked as a pre-release.
2. The candidate is tried on the emulator: an older signed version finds it, fetches it, checks it and installs it.
3. The candidate goes to **the earlier place**. From then on it is offered to whoever turned on «النسخ المبكرة» in الإعدادات (ADR 0043).
4. About once a week a version is promoted **for everyone**. From then on it is the newest version, and every handed-out app is offered it.

While the live is on trial in one house, early versions have it and a version for everyone does not: [they are two files of the same code](#a-version-with-the-live-of-one-house).

Nobody is offered a version that was not tried first.

## What a release holds

| File | What it is |
|---|---|
| `albayt.apk` | The signed app file. Its name never changes, so one link always gives the newest: `https://github.com/Besoabulubbad/albayt/releases/latest/download/albayt.apk` |
| `latest.json` | The small file the app reads: the version, the address of this version's own app file, its size and SHA-256, one line of notes, the same line in English when the version has it, the lowest version still allowed, and the lowest Android it runs on. A version with the live of one house also says `earlyOnly`, which the app passes over |

The page of the release itself carries the words a person needs to install the first time (`tooling/release/release-page.md`). That page is the link to send: `https://github.com/Besoabulubbad/albayt/releases/latest`.

**The earlier place** is one standing release, tagged `early`. It holds a single file: a copy of the `latest.json` of the newest tried version, which names that version's own app file. It is marked as a pre-release, so it is never "the newest", and its page says what it is (`tooling/release/early-page.md`). The app asks it at `https://github.com/Besoabulubbad/albayt/releases/download/early/latest.json`.

## Versions

- A version is `major.minor.patch`. Its number, the one Android compares, is `major × 1 000 000 + minor × 1 000 + patch`, so `0.1.0` is 1000 and `0.1.1` is 1001.
- **The tag is the version.** The workflow gives it to the build (`-Palbayt.version`). Nothing in the tree holds the version, so the two cannot disagree.
- A build made without a version is a developer's build, `0.0.1`: older than every release. It asks nowhere for updates.

## Publishing, step by step

A version holds one thing a person can try ([the working rhythm](working-rhythm.md)). Before its tag, the commit passes the version's check, and the new thing is tried on the emulator as a person uses it.

```bash
git switch main && git pull
QPC_WOFF_DIR=<fonts> tooling/check/change.sh --no-format -PpageCheck=true   # the version's check, on the commit that is tagged
git tag -a v0.1.1 -m "صفحة القمر"      # the message's first line is the version's one line of notes
#   -m "en: The moon's page"            # the same line for a reader of English, as a second -m
git push origin v0.1.1                  # starts the workflow
gh run watch --repo Besoabulubbad/albayt
```

`-PpageCheck=true` goes through to Gradle and adds the page check on all 604 pages to the check ([the page check](../testing/quran.md#the-page-check)); `QPC_WOFF_DIR` names the folder of the page fonts, without which the pages' own fonts are skipped and only the fallback is checked.

Then try it and move it on:

```bash
tooling/release/trial.sh v0.1.1             # on a running emulator; see below
tooling/release/promote.sh v0.1.1 --early   # to whoever chose early versions
tooling/release/promote.sh v0.1.1           # about weekly, on the owner's word: the newest version for everyone
```

- `--early` copies the candidate's small file into the earlier place. It only moves that place forward: a version older than the one there changes nothing.
- Without `--early` the version becomes the newest for everyone, and the earlier place is brought up to it, so a person on early versions is never behind everyone.
- A week's versions need one promotion: the newest of them. The ones between stay as they are.

A candidate that fails its trial is deleted, with its tag, and the fix is published under the next number:

```bash
gh release delete v0.1.1 --repo Besoabulubbad/albayt --cleanup-tag --yes
```

A version that has reached the earlier place is never deleted and never taken back: a phone that heard of it keeps offering it, and what a phone offers only moves forward. Its fix is the next number.

## A version with the live of one house

The live's sound is on trial on one house's Wi-Fi ([ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md), as amended on 28 December 2026). Until it can be heard everywhere there are two kinds of version, made from the same code:

| | Its tag | What it holds | Where it goes |
|---|---|---|---|
| For everyone | as above | Nothing of the voice: no library, no microphone, no plain address | Candidate, trial, everyone |
| For early versions | its message has a line of its own, `live: house` | The live's sound, the microphone, and the address of that house's voice server | Candidate, trial, the earlier place, and no further |

```bash
git tag -a v0.21.2 -m "صوت البث في النسخ المبكرة" -m "live: house"
```

- **The address** is the repository's secret `ALBAYT_VOICE_SERVER` (`ws://…:7880`). A tag that asks for the live fails without it. When the machine's address on the network changes, the secret changes and a new version is made.
- **Its small file says `"earlyOnly":true`,** and `promote.sh` refuses to make such a version the newest for everyone.
- **The version with the live always has the higher number.** A phone on early versions asks both places and takes the newer version, so one without the live and with a higher number would take the live off it. For a version for everyone, two tags are put on the same commit: the one for everyone, then the one with the live above it (`v0.22.0`, `v0.22.1`). Both are tried, and the one with the live is promoted first. `promote.sh` refuses the other order. The store's version is made from the same commit and takes everyone's number ([google-play.md](google-play.md#a-later-version)).
- **The file is larger** by the voice library, 34 MB where the other is 11 ([ADR 0058](../adr/0058-the-voice-server-and-its-library.md)).

## The trial

`tooling/release/trial.sh v0.1.1` needs a running emulator, the signing key on this machine, and Maestro. It:

1. builds the same code as a release one patch older, signed with the real key, and told to ask the candidate's own `latest.json` instead of the newest version's;
2. removes the app from the emulator and installs that older build;
3. updates it as a person does (`tooling/release/update-flow.yaml`): from the row in الإعدادات, «حدّث», the download, «ثبّت», the sheet before Android's question, Android's own page for the permission, its question «هل المطلوب تحديث هذا التطبيق؟», and, when Play Protect has not seen the file, its scan;
4. fails unless the emulator ends on the candidate: "The emulator updated itself to 0.1.1.";
5. tries the notice of a finished update (`tooling/release/notice.sh`): the app is left, the candidate's published file is installed over itself so that the app stays closed, and the candidate must say «اكتمل تحديث البيت» with its own number, over the screen and without a sound, and open on a tap. It fails with "AFTER AN UPDATE THE NOTICE WAS NOT THERE", or with "THE NOTICE DID NOT COME UP OVER THE SCREEN".

The whole trial takes about two minutes. It refuses to run against anything but an emulator: it removes the app, and with it everything the app kept.

- `--early` tries the switch itself: the older build asks the published place as everyone does, and finds the candidate only in the earlier place. The flow first checks that nothing is offered, then turns on «النسخ المبكرة», and the update goes as above. It is run when the switch or the rule behind it changes, before the candidate is promoted for everyone.
- `--by-hand` installs the older build and stops; the update is done by hand, and `--ended` then says whether it ended on the candidate. A required update locks the app, so it is tried this way.
- The flow reads Android's own screens by their Arabic words on Android 17. When Android changes them, the flow changes with them.

What the trials showed, to know what to expect:

- A build one patch below the first version is below the lowest allowed, so it shows the required update (U4). Later candidates are tried as ordinary updates.
- On Android 17 the system opens the app again by itself when the install ends, if the app was in front. On earlier Androids from 10 it stays closed, and so it does on Android 17 when the person had left it: there the notice of a finished update is the way back, which is why the trial's fifth step leaves the app first. On Android 8 and 9 the new version opens itself. The whole of it, and what was tried, is in docs/specs/screens/shell.md ("What the person is told before the app closes").
- Android tells the new version that it replaced the old one in the same way after the app's own update and after `adb install -r`: in both, the log shows the process started for `UpdatedReceiver`. So the fifth step needs no second update and no key, and `notice.sh` with the version's tag can be run by itself on an emulator that is on that version.
- What differs is who Android says installed it. After the app's own update that is the app itself, and the notice comes up over the screen; after `adb install -r` it is no one, and the notice waits in the shade. `adb install -r -i app.albayt` has Android say it was the app, which is how `notice.sh` sees the notice a person sees.
- The trial's emulator has Android 17, where the notice comes about a second after the update, once the app has seen that no screen of it is on its way. On Android 10 to 16 it comes at once. Before 27 December 2026 (0.19.0 and older) it did not come up at all, so `notice.sh` fails on those versions.
- The check twice a day runs in the second the new version starts, when it has fallen due. On 26 December 2026 that took the notice away six tenths of a second after it went up (0.15.0 over 0.14.1, the phone's clock moved on thirteen hours); the notice now stays (docs/specs/screens/shell.md, "After the install"). The trial does not move the clock: `UpdatedReceiverTest` holds this.
- Android takes away every notification of an app as it replaces it, and nothing orders that before the new version's notice. On a quiet emulator it came 40 to 230 thousandths of a second before the notice, in 17 updates of 17. With the emulator's processors kept busy it came a hundredth of a second after the notice once in 16 updates (0.15.0 over 0.14.1) and took it, and once in the same thousandth. So the new version looks at its notice once more, three seconds on, and puts it back (`UpdatedReceiverTest`).
- GitHub needs up to a minute and a half before it serves a release that was just published, promoted or changed. A check made in that minute says «تعذّر الفحص»; the flow asks again until the version is found.
- Play Protect offers to scan a file the first time it sees it, and not again.

## Following a phone

`tooling/release/follow-update.sh <serial>` watches one phone through an update that a person does on it by hand, and says what became of the app. It is for the owner's own phones: it installs nothing, presses nothing and changes nothing.

1. Name the phone: `adb devices`. Every call the script makes goes to that one.
2. Start the script, wait for "Following it", and update البيت on the phone as always.
3. After the update, touch nothing until its last line, about twenty seconds later.

It says first what this phone's Android should do, then a line with the phone's own time for each step it can see: the download's service (only a download started from the notification has one), Android's installer on screen, the app ended and Android's reason, the new version and who installed it, the app on screen again (by itself, by a press on the notice, or from its icon), the notice and whether it came up over the screen. The last line is the verdict, and whether it is what this phone should do. For example, on an emulator with Android 13:

```
VERDICT, from 9.9.2 to 9.9.3: البيت stayed closed, and its notice came up over the screen 3.6 s after Android ended it, as this phone should.
```

- It reads Android's journal of events, filtered on the phone to the lines that name البيت or Android's own installer. Nothing of another app leaves the phone.
- The old version is the one that speaks before it closes, and the new one the one that comes back. So the first update to a version with something new on this path shows only the new version's half of it.
- It follows for thirty minutes; another number may be given after the serial.

## What the person kept, and the drives

Before a version is offered to anyone, two more things run against the candidate's own file, on the emulator:

- **`tooling/release/kept.sh v0.14.0`** installs the version that is the newest for everyone, as published, makes a person's things in it as a person does (an ayah marked, a note written, a city chosen), installs the candidate over it, and looks for them again. It takes under two minutes and builds nothing. It fails with "KEPT DATA WAS LOST".
- **The drives of what the version brings:** `tooling/flows/run.sh notes` (and `mark`, `radio`, `city`, and each new screen's own flow) do what a person does and take pictures (`~/.maestro/tests/<time>/`), which are looked at once. Each takes under a minute. Before 25 December 2026 this was done by hand, a tap at a time, and took most of an hour for a version.

- **What has no words is read from its picture.** A lit ayah cannot be asserted by a drive, so the drive takes the picture and `tooling/flows/lit.sh <picture>` says whether an ayah is lit in it (`radio-in-reader-again`, run after `radio-in-reader`, is the case of a phone that used the radio before). Before 0.14.1 the radio's drive only took the picture, and "it passed" said nothing about the light.

## Making a version required

`albayt.lowestAllowed` in `gradle.properties` is the lowest version that may still run. A phone on an older one shows only the update (U4) until it updates.

- Raise it only when an old version would break, in the same change that makes it so.
- It takes effect with the next published version, since it travels in `latest.json`.
- It can never be later than the version being published: the build refuses.

## What the version brings

- The tag's message, its first line, is what people read as "what is in this version": on the main page's line, in الإعدادات («في هذا الإصدار») and in the update's notification. Write it in Arabic, for the person using the app, in one plain line.

## Telling the phones

- After a promotion, `promote.sh` calls the function `announceUpdate` (ADR 0049), which tells the phones that listen: everyone's, or those that take early versions.
- The function reads the published small files itself, so it needs no key and is given nothing it trusts. It waits until the fixed address shows the version, up to two minutes.
- If it cannot be reached the script says so and goes on: the version is published, and each phone finds it at its own check.

## The app's Firebase settings

- The file `google-services.json` tells the app which Firebase project is its own. It is not a secret, and it is not in the repository (ADR 0048).
- It lives in two places: the repository's secrets on GitHub (`GOOGLE_SERVICES_JSON`), and with the owner, beside the signing key. A release fails without it.
- A trial on the owner's machine needs it at `app/android/google-services.json`, a path git ignores.
- A build without it works and counts nothing. A developer's build counts nothing either way.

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
| What a version holds of the live's sound: nothing, or what its tag asked for | the workflow (`checkDirectReleaseVoiceRules`), on what was built |
| A version with the live stays in the earlier place, and none without it passes its number there | `promote.sh`, by the small files; `ReleaseVersionTest` and `VoiceBuildCheckTest` (build logic) hold what it reads |
| An older version updates itself to the candidate | the trial, on the emulator, before it is promoted |
| A version says over the screen that its update is done, and a tap opens it | the trial's fifth step (`notice.sh`) |
| What a real phone does with an update | `follow-update.sh`, on that phone, while a person updates it |
| The store build cannot update itself | `check…StoreRules`, on every `check` |
