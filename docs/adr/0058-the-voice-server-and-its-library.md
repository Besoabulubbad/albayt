# 0058 — The voice server is LiveKit, on our own machine, with its libraries in the app; what each sends and what is switched off

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** the owner
- **Tags:** live, voice, privacy, security
- **Confirms:** the candidate of [0036](0036-design-v10-final.md) ("its choice is confirmed by a spike and a follow-up ADR")

## Context and problem statement

The live is a reciter's voice to many listeners. ADR 0036 named LiveKit, self-hosted on the owner's MacBook, as the candidate and left its choice to a trial; ADR 0054 added that the way in is a pass a function makes, with the server's key in Firebase's secret store. The trial is done ([its result](../research/voice-server.md)). This ADR proposes what it found: the server, the libraries the apps would carry, what each of them sends and to whom, and what is switched off. `CLAUDE.md`: "Never add an SDK that sends data without an ADR."

It is **proposed** and not accepted: no real phone and no iPhone has been in a room yet, and the server has not been reached from outside the owner's house.

## Decision drivers

- During the recitation only the reciter is heard, whatever an app sends: the server refuses, not the app.
- Nothing is recorded, and a test can read that it is so.
- Nothing about a person leaves for a third party: no address, no usage, no sound.
- The owner's Mac carries a live of tens of listeners.
- One shared way to drive it on Android and the iPhone.

## Options considered

1. **LiveKit's open server on our own machine, with LiveKit's libraries in the apps.**
2. **LiveKit's cloud:** the same libraries, their servers. Every voice and every address would pass through a company's servers, and it has a bill. Not tried.
3. **Another open server** (mediasoup, Janus, Jitsi's): no ready library for both phones; the permissions and the passes would be ours to write. Not tried, and not needed unless option 1 fails on the phones.

## Decision outcome

**Option 1, accepted by the owner on 26 December 2026.** After his hour with his own phone ([what it showed](../research/voice-server.md#the-owners-hour-26-december-2026-what-it-showed)) he was told that the library in the real app means about 16 MB more in the Android app, one part fetched from JitPack, and nothing sent to anyone but our own server, and answered: "Okay ship it and will test it real." He then asked whether running it on his Mac costs money: it does not; the server and the libraries are Apache 2.0, with no fee and no account. And when the work went on he stopped it to be sure of the one thing: "No I want it on my mac man." It is on his Mac: LiveKit's cloud (option 2) is not used, for the sound or for its cleaning.

**The first voice ships with the library's own cleaning.** In that hour he heard his voice with all of it on ("Echo gone, but clearty and noise cqancelation is not the best keyboard abnd other thigns still a problem"), was shown what a stronger filter would cost, and chose: "let's ship it ass it is and let's test it on different phoen and we will improve later". A stronger filter is not built or bought until other phones have been heard.

**A reciter's sound, from that hour:** published at the library's `MUSIC_HIGH_QUALITY` bitrate for one channel, with no silence detection; the media's sound path, not the call's; the phone's own microphone or a wired one, never a Bluetooth headset's; and the service that holds it names the microphone as well as playback, or the screen going off cuts it.

**The server.** LiveKit's server (Apache 2.0), version 1.14.1 when tried, started from `tooling/voice-trial/server.sh` with the settings of `tooling/voice-trial/livekit.yaml`. Voice only.

**What is switched off, in its settings, each read by a test** (`tooling/voice-trial/settings.test.ts`):

- **Recording and bringing sound in.** They are separate programs of LiveKit's (Egress, Ingress) reached over Redis. Neither is installed and the settings name no Redis. The running server, asked to record with its own key, refuses.
- **Telephones, LiveKit's agents, webhooks, metrics:** not in the settings.
- **The outside servers it would send phones to.** Left alone, the server tells every phone to ask servers of Twilio's and Google's for its own address. The settings name the server itself in their place.
- **Rooms for the asking** (`auto_create: false`): the service makes a room.
- **Any sound but a voice** (`enabled_codecs`), and **opening a microphone from outside** (`enable_remote_unmute: false`).
- **Old tokens** (`token_revocation`): refused once a person is removed.

**What the service does with it.** The function holds the server's key (ADR 0054) and is the only one that makes a room, gives and takes the microphone, mutes and removes. **At "play", and whenever a person leaves the stage, it removes each person who held the microphone, with the server's revocation, and they come back in with a fresh listener's pass:** a token saved while holding the microphone would otherwise still publish (the trial's question 2). A pass names a person by a name made for that room, never by their account.

**The libraries in the apps.**

| | Android | iPhone |
|---|---|---|
| What | `io.livekit:livekit-android` 2.32.0 (Apache 2.0), with WebRTC | LiveKit's Swift library, 2.21.0 when read, behind a Swift class in `iosApp/` |
| State | Tried on an emulator, in `:tooling:voice-client` only | Read, not tried |
| Size in a published build | About 14 MB of native code and under 2 MB of other code, for one kind of processor | Not known |
| Permissions | The microphone; a foreground service of the kinds "media playback" and "microphone" with its notification. **The camera and screen sharing, which the library asks for, are removed in the manifest.** For a server on the same Wi-Fi only: the local network | Not known |
| Fetched from | Maven Central, and one library from JitPack (`com.github.davidliu:audioswitch`); the build asks JitPack for that group alone | Swift Package Manager |

**What a library sends, and to whom:**

- **To our voice server:** the pass, the sound when the server allows it, and what the library is (its version, the phone's model, the system's version, the kind of network). The server sees each phone's network address, as any server does.
- **To nobody else.** The outside address servers are switched off on the server, and the Android client is also handed an empty list of its own, since the library falls back to Google's when a server names none. The library's helper for LiveKit's test accounts, which names LiveKit's cloud, is never called.
- **Usage counts are untouched** (ADR 0039): the library is given no id of a person, and the app counts nothing of what is heard.

**Where the library lives.** In one module behind the seam's `VoiceDoor` ([realtime.md](../specs/realtime.md)), which no screen names; `:tooling:voice-client` is its seed and leaves when that module is built. Until that module is built the library is in that developer's app alone.

**As built, 26 December 2026** (`:core:voice`; [realtime.md](../specs/realtime.md), "The voice"). Four things the building found, none of which changes what is decided above:

- **The empty list does not keep a phone from Google's servers.** Read in the library's source for 2.32.0, the library takes the server's list of address servers, or Google's when the server names none, exactly when the app's own list is empty. The module hands it a list of one, the voice server itself, and with a list of the app's the library reads no other. "To nobody else" stands, by that and by the server's own setting.
- **The size is for each kind of processor, and no published build carries the library yet.** The app is one file for every phone. A build that carries the library, with its code for the two kinds of ARM processor phones have, is **22.8 MB larger** (10.8 MB to 33.6 MB, the handed-out app's release, shrunk); the code for the two Intel kinds is left out. **The owner accepted "about 16 MB", which is the size for one kind.** There are two ways to it: the release published as one file for each kind of processor, with the app's own update choosing among them (about 16 MB more on a phone of today, about 9 on an older 32-bit one); or `arm64-v8a` alone, with which a phone that runs only 32-bit code has no live. **He agreed to the first on 27 December 2026.** Shown both, with the first suggested, and asked in the same message about a way in from outside his house, he answered: "The two answers is yes, but for 1 we will do it later. No need for them to reach it." It is built before any published version carries the library. *The early versions carry it from 0.21.2 on, by the owner's word of 28 December 2026 ("send the version online"; ADR 0059, amended), in one file for both kinds, which is 22.8 MB larger. The file for each kind is still owed, before a version for everyone carries the library.* ([The measurement](../research/voice-server.md#the-module-in-the-app-26-december-2026).)
- **A build carries the library only when it is given the voice server's address** (`albayt.voiceServer`; [ADR 0059](0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The only address there is, is the owner's Mac on his own Wi-Fi, which is in no build other people get; so every published build is as it was, with nothing of LiveKit in it: no module, no library, no native code, no microphone's permission, no service, nothing fetched from JitPack. Its check fails if it ever holds any of them (`check…VoiceRules`). *Since 28 December 2026 the early versions are given it, and every version for everyone is as this says (ADR 0059, amended).*
- **Only the handed-out app can carry it.** The store's build has no service behind the seam and so no way to a pass; it holds nothing of the library whatever setting it is given, and its check fails if it ever does (`check…StoreRules`).
- **«مصادر النص والصوت» names LiveKit and WebRTC, with their terms, in a build that holds the library,** and in no other.
- **`:tooling:voice-client` stayed** as the trial's tool, with its own copy of the client, for the hearing with a second phone. **It left on 28 December 2026,** the day a live of the app itself was heard on a second phone; the app's module is tried by `tooling/voice-trial/module.ts`.

The check of the app's merged manifest that "Confirmation" calls not written is written: `check…VoiceRules` on every `direct` build, and `check…StoreRules` on every `play` build.

### Consequences

- Good: the promise "only the reciter is heard" is kept by the server and was tried from outside with a changed client.
- Good: no sound and no address goes to a third party, and no bill.
- Good: the Mac carried nine speakers and fifty listeners for an hour at three quarters of one core.
- Bad: about 16 MB more in the Android app. Nothing lighter carries a voice both ways.
- Bad: a new place to fetch from, JitPack, for one library. It is held to one group; a copy of that library under our own control is the way out if JitPack ever fails.
- Bad: the service must reach the server, and so must a listener outside the house: the Mac needs a public address with TLS in front of it. Not designed and not tried here; it is the next thing to decide. *Decided for the first tests by [ADR 0059](0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md): phones on the house's Wi-Fi, and the service's orders fetched by the Mac, so the service never needs to reach it.*
- Bad: a live stops when the Mac sleeps, loses its Wi-Fi or its power. ADR 0036 and ADR 0054 accepted this for the trials and the first rehearsals.
- Neutral: the server's log, at the level the trial used, holds each phone's address and model. It is raised or not kept before real people join.
- **Accepted with these still owed** (the owner's hour with a real phone is done): a capture of what the Android library sends on a real network; the iPhone's side built and read the same way; the public address. And when accepted: `THIRD_PARTY.md` and the in-app «مصادر النص والصوت» name the libraries.

### Confirmation

- `tooling/voice-trial/settings.test.ts`: every key of the settings, the server's refusal to record, what a joining phone is told.
- `tooling/voice-trial/voice.test.ts`: who is heard, leave given and taken within a second, the saved token, passes.
- `tooling/voice-trial/pass.test.ts`: the function's pass shown to the real server.
- A check of the app's merged manifest for the camera's permission and the screen-sharing service: `check…VoiceRules` (`VoiceBuildCheckTask`, with `VoiceBuildCheckTest`), on every `check` of a `direct` build; it also holds the service that keeps the sound to both of its kinds.
- [testing/live.md](../testing/live.md), layers 3, 4 and 6.

## Pros and cons of the options

### LiveKit on our own machine

- Good: permissions per person, enforced by the server; libraries for both phones; a load tool; everything measured in the trial.
- Bad: we keep a server, and it is a laptop.

### LiveKit's cloud

- Good: always on, reachable from anywhere, nothing to keep.
- Bad: every voice passes through a company; a bill; and "nothing is recorded" would rest on their word and their settings page.

### Another open server

- Good: none found that the trial's result asks for.
- Bad: no library for the iPhone and Android of the same maker; more of the promises would be ours to build.

## Links

- [The trial's result](../research/voice-server.md); [stage-5-map.md](../specs/stage-5-map.md), "Trial 2"
- LiveKit: [running locally](https://docs.livekit.io/home/self-hosting/local/), [ports and firewall](https://docs.livekit.io/home/self-hosting/ports-firewall/), [tokens and grants](https://docs.livekit.io/frontends/reference/tokens-grants.md), [managing participants](https://docs.livekit.io/home/server/managing-participants/), [benchmark](https://docs.livekit.io/home/self-hosting/benchmark/), [the server's sample settings, 1.14.1](https://github.com/livekit/livekit/blob/v1.14.1/config-sample.yaml), [the Android library, 2.32.0](https://github.com/livekit/client-sdk-android/tree/v2.32.0), [the Swift library](https://github.com/livekit/client-sdk-swift)
- Android: [foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types)
- ADR [0036](0036-design-v10-final.md), [0038](0038-design-v10-answers.md), [0039](0039-usage-data-v10.md), [0054](0054-accounts-roles-and-live-reminders-on-firebase.md)
