# Trial 2: the voice server on the MacBook

- **Date:** 2026-12-26
- **What this is:** the written result of the second trial of stage 5 ([the map](../specs/stage-5-map.md), "The three trials"): LiveKit, self-hosted, stood up on the owner's Mac and tried against the trial's seven questions. Its decision is proposed in [ADR 0058](../adr/0058-the-voice-server-and-its-library.md).
- **For the owner:** "In one page", "For the owner's hour" and "What is on the Mac now".
- **What it stood on:** this Mac (Apple M4 Pro, 12 cores, 24 GB, macOS 27.2.1), LiveKit's server 1.14.1 and its command-line tool 3.0.2 from Homebrew, LiveKit's Android library 2.32.0, LiveKit's client for Node 1.2.4 as the simulated phones, and one Android emulator (Android 17). No real phone, no iPhone, no real Firebase project. Other builds ran on the Mac throughout; where that matters it is said.
- **The trial's own app is no longer in the tree** (28 December 2026): `:tooling:voice-client`, with `emulator.ts` and `hour.ts`, left once a live of the app itself had been heard on a second phone. This page speaks of them as they were; the history has them, at commit `212fe3aa`.
- **Nothing was recorded, and nothing real was touched.** The sound of the trial was tones made by a program. The functions ran in the emulator suite under the made-up project `demo-albayt`. The server's key was made up on this Mac, lives in the build folder, which git ignores, and is in no file of the repository.

## In one page

| # | The question | The answer | How sure |
|---|---|---|---|
| 1 | One command, one voice to two phones, how late, joining under three seconds | **Yes on the Mac and on the emulator; not yet with real phones.** `tooling/voice-trial/server.sh` starts it in under a second. Between two programs on the Mac a tone is heard 51 ms after it is sent (middle of 20) and a newcomer hears the reciter 42 to 67 ms after asking to join. The Android emulator joins in 0.6 s and hears the reciter 0.12 s later | Tried. Two real phones on the Wi-Fi are the owner's hour |
| 2 | "Only the reciter is heard" held by the server; a mute within a second | **Yes, with one rule the service must keep.** A phone without leave that asks to publish is answered `NOT_ALLOWED` by the server. Leave taken away is silent on the listener's side in 0 to 9 ms, a mute in 28 to 237 ms. **But** a token saved while a person held the microphone still publishes after the leave is taken the plain way; taking it by removing the person with the server's "revoke" closes that, and a test holds it | Tried from outside, every refusal read from the server |
| 3 | Nine speakers and simulated listeners; 50 listeners for 60 minutes | **Carried for the full hour:** 9 speakers and 50 listeners, each listener taking all nine voices, 81 million packets, none lost. The server used three quarters of one of the Mac's twelve cores and never more than 318 MB, with no growth through the hour | Tried once, with the load tool on the same Mac |
| 4 | Nothing recorded; a test reads the settings | **Yes.** Recording and bringing sound in are separate programs of LiveKit's that are not installed, and the settings name no way to reach one. A test reads every key of the settings, and another asks the running server to record with the server's own key and is refused | Tried |
| 5 | How shared code drives it; what each library adds | **Android tried, the iPhone read only.** The Android library adds 14.1 MB of native code and 1.7 MB of other code to a shrunk build, the microphone's permission, and two things to switch off: it would ask Google's and Twilio's servers for the phone's address, and it asks for the camera. Both are switched off and tested | Android tried on the emulator; the iPhone is a reading of its documentation |
| 6 | Sound in the background; giving way to the radio and the recitation | **On Android, yes with a service, no without.** Held by a foreground service the sound went on for all 90 seconds off screen, for a listener and for a speaker; without one it stopped after 7. The room takes the phone's sound from another player by itself, and does not give it back by itself: the app must | Tried on the emulator; the iPhone not tried |
| 7 | Does the state travel in the server's messages or beside them | **Recommended: beside, as the seam already has it, with the voice server carrying only a number.** The server's messages are fast (3 ms to fifty phones here) but a repeated message arrives twice, two messages sent together arrive in either order and not the same order on every phone, and a phone that is away gets nothing later | Tried with fifty simulated phones; the database's own times are not measured |

**Three things the trial found that nobody had asked:**

1. **The service must be able to call the voice server.** Giving and taking the microphone, a mute, a removal and making a room are all asks of the server's own API by whoever holds its key. That is the function. A function in Google's cloud cannot reach a Mac on a home Wi-Fi. So before the first live with the real service, the Mac's server needs an address the function can reach, over TLS. A listener outside the owner's house needs the same. It is the one thing in the way that this trial did not try.
2. **A phone on the same Wi-Fi as the Mac is asked a second question by Android 17 and later** (*corrected 27 December 2026; this page said 16*), before the microphone's: leave to reach devices on the local network. Without it the app's packets to the Mac are dropped with no word of why. A server with a public address needs none of it.
3. **Left alone, LiveKit's server tells every phone to ask Twilio's and Google's servers for its own address.** It is switched off in the settings, and a test reads what a joining phone is told.

## What was built

| What | Where |
|---|---|
| The server's settings, with every key read by a test | `tooling/voice-trial/livekit.yaml` |
| The one command that starts it; `--alone` for this Mac's own programs only | `tooling/voice-trial/server.sh` |
| The test program: the service, simulated phones that send and measure tones, and a changed app on a bare socket | `tooling/voice-trial/world.ts` |
| Recording off, read two ways (6 tests) | `tooling/voice-trial/settings.test.ts` |
| Who is heard, leave given and taken, a mute, a removal, a saved token, passes, voice only, delay and joining (8 tests) | `tooling/voice-trial/voice.test.ts` |
| The pass from the function `voicePass`, in the emulator suite, to the real server (6 tests) | `tooling/voice-trial/pass.test.ts`; `firebase/emulator.sh` takes the trial's key when `VOICE_KEYS` names it |
| The state's travel with fifty phones (3 tests) | `tooling/voice-trial/state.test.ts`, `state-phones.ts` |
| The load, with the Mac's numbers written each minute | `tooling/voice-trial/load.sh` |
| The trial's phone: LiveKit's Android library in a developer's app of its own | `:tooling:voice-client` |
| The trial on the emulator: sound both ways, the background, who has the phone's sound | `tooling/voice-trial/emulator.ts`, and the app's `VoiceTrialTest` |

```bash
brew install livekit livekit-cli                 # once
tooling/voice-trial/server.sh --alone            # the server, for this Mac's own programs
cd tooling/voice-trial && npm ci && npm test     # 17 tests from outside, about four minutes
VOICE_KEYS="$PWD/build/voice-trial/keys.env" firebase/emulator.sh \
    "node --experimental-strip-types --test --test-concurrency=1 ../../tooling/voice-trial/pass.test.ts"
tooling/voice-trial/load.sh 50 60                # the hour's load
```

The last run of each, on 26 December 2026: 17 of 17, 6 of 6, and the functions' own emulator suite still 58 of 58 after the one change to its script.

## 1. One command, one voice, how late, how long to join

**The command.** `tooling/voice-trial/server.sh`. It makes the trial's key on its first run, writes the Mac's Wi-Fi address into a copy of the settings, and starts the server with an empty environment, so that nothing in the shell can change a setting. The server was listening 7 ms after its first line of log.

**What it needs of the network:**

| Port | What | Who must reach it |
|---|---|---|
| 7880, TCP | Signalling and the server's own API, over plain HTTP | Every phone, and the service |
| 7882, UDP | All sound, on one port | Every phone |
| 7881, TCP | Sound, when UDP is closed to a phone | A phone whose network blocks UDP |

- LiveKit's default is a range of ten thousand UDP ports; the settings take its one-port choice so that the firewall and a router have one thing to let in ([ports and firewall](https://docs.livekit.io/home/self-hosting/ports-firewall/)).
- **The Mac's firewall is on, and it asks.** The first time the server listens beyond the Mac itself, macOS shows: «Do you want the application "livekit-server" to accept incoming network connections?» with **Deny** and **Allow**. Press **Allow**. The load tool `lk` raises the same question for itself. Until it is answered, nothing reaches the server at the Mac's Wi-Fi address, not even from the Mac: a request to `192.168.1.23:7880` waited three seconds and gave up, while a program signed by Apple on another port answered at once. During the evening of the trial both were allowed on the Mac's screen (the firewall's list shows `livekit-server` and `lk` with "Allow incoming connections"); engineering pressed nothing.
- **Plain HTTP.** The trial's phone speaks `ws://` to an address on the Wi-Fi. A published app speaks `wss://` only, so the server needs a name and a certificate in front of it before any published build joins ([LiveKit's own words](https://docs.livekit.io/home/self-hosting/local/) on development mode; its sample settings: "for production setups, this port should be placed behind a load balancer with TLS"). Not tried.
- **This Mac has addresses the whole internet can see** (IPv6), and the server listens for sound on each of them. A home router normally lets nothing in. Not looked into further; the settings can name the one interface to use.

**How late the sound is.** A speaker's program sends silence, then a tone; a listener's program measures when the tone is in the sound it decoded. Twenty times:

| Where | Least | Middle | 9 in 10 under | Most |
|---|---|---|---|---|
| Two programs on the Mac, the server on the Mac alone | 48 ms | 51 ms | 53 ms | 54 ms |
| The same, the server on its Wi-Fi address | 50 ms | 60 ms | 62 ms | 63 ms |
| The same as the first, last of a whole run of the tests | 59 ms | 63 ms | 67 ms | 80 ms |
| The same, while a build ran beside it | 73 ms | 75 ms | 217 ms | 288 ms |

That is the server, the codec and the listener's buffer. It has no microphone, no loudspeaker and no Wi-Fi in it, so a real phone's delay is longer and is not known.

**Joining.** From asking to join to hearing the reciter's tone, twenty newcomers: 34 to 485 ms across four runs, the middle between 42 and 67 ms. (One earlier run gave 378 to 2,115 ms: the test program still held some thirty phones of its earlier tests, and LiveKit's client for Node slows as one program holds more of them. It is the test's slowness, seen again with fifty, and the tests now let their phones go.) On the Android emulator, in five runs: joined in 584 to 612 ms, the reciter's tone in the decoded sound 116 to 133 ms later. All far under the bar of three seconds, and none of them a phone on Wi-Fi.

**"Heard" means heard.** Nothing above is "connected". The listener measures the pitch in the sound: the reciter sends 400 Hz, and the Android side counted that pitch in 305 blocks of 10 ms over three seconds, and no other pitch. The emulator's own microphone was mixed with a 1000 Hz tone, and the Mac's listener heard 1000 Hz from the emulator, 660 to 775 ms after the service gave it the microphone, and 400 Hz from the reciter.

## 2. "Only the reciter is heard", held by the server

Who may speak is what `:core:live` says ([live-rules.md](../specs/live-rules.md), "The stage"): in تلاوة the reciter alone; in a break, those of the stage who open their microphone; a moderator's mute closes one and its person may open it again. The pass is `voicePass`'s own (a listener's says `canPublish: false`; the reciter's allows the microphone and nothing else). Leave given and taken in the middle is asked of the server by the service.

| What was tried | What the server did |
|---|---|
| A bare socket with a listener's pass asks the server to take a microphone track | Answered `NOT_ALLOWED`; no track |
| LiveKit's own client asked to publish with a listener's pass | "track microphone rejected by the server: NOT_ALLOWED" |
| Three seconds of what a listener hears meanwhile | The reciter, at the reciter's pitch, and nothing else |
| The service gives a person of the stage the microphone | Heard by the listener 342 to 390 ms later (the phone's own publishing is most of it) |
| The service takes the leave away while the phone goes on sending | Last heard 0 to 9 ms after the ask; the listener is told the track is gone in 2 to 21 ms. Ten times in each of four runs |
| The phone that lost its leave asks to publish again | `NOT_ALLOWED` |
| A moderator's mute | Last heard 28 to 237 ms after the ask, ten times in each of three runs |
| The service asks the server to open a muted microphone | Refused: `412`, "remote unmute not enabled" |
| The muted person opens their own microphone | Heard again |
| A person is removed | Last heard 0 to 3 ms after; the old pass answered `401`, "invalid token: revoked" |
| A phone asks the server's API for leave, a list, a mute, a removal, a room, a message or the room's word, with its own pass | `401`, "permissions denied", all seven |
| The reciter's pass asks to publish a camera, or the screen's sound | `NOT_ALLOWED` |
| The reciter's phone sends a data message | Reaches no other phone |
| A pass past its ten minutes; signed with another secret; under an unknown key; for a room nobody made | `401` "token is expired"; `401` "signature is invalid"; `401` "invalid API key"; `404` "requested room does not exist" |

All under the bar of one second, between programs on one Mac.

**The pass from the function.** `voicePass` ran in the emulator suite with the server's key as its secret, and its passes were shown to the real server: the reciter's opens the room and his microphone; a listener's opens the room, hears him, and is refused the microphone; a person of the stage speaks after the service's word and is silent 0 ms after "play"; the rules refuse a pass before a live begins, to a removed person and to a phone the live does not hold, before the server is ever shown one. Its answer is `{pass, room, until}`, which is the seam's `VoicePass(room, word, until)` ([realtime.md](../specs/realtime.md), "The pass into the voice"). The function answered in 9 ms (middle of ten, in the emulator). What the voice server learns of a person is a name made from the room and the account, and nothing else: no account's id reached it.

### What the service must do, found here

1. **Taking the microphone back must also take back the tokens.** When the service gives a person the microphone, the server hands that phone a fresh token that says "may publish", good for ten minutes. If the leave is then taken with `UpdateParticipant` alone, a changed app that saved that token can leave, come back with it, and publish during the recitation: tried, and it did (`voice.test.ts`, "leave taken away is not kept in a token the phone saved"). The server's `token_revocation` setting refuses older tokens after such a change, but with a minute's allowance, so a token less than a minute old survives. What closes it exactly is `RemoveParticipant` with `revoke_token_ts`: every token of that person up to that second is refused, also for a person who has already gone. So **at "play", and whenever a person leaves the stage, the service removes each person who held the microphone and they come back in with a fresh listener's pass.** Their phone reconnects once; nobody else notices. With it, the saved token, the first pass and every token in between were answered `401`. A fresh pass works from the next second.
2. **A room is made by the service.** With `auto_create: false` a pass opens no room of its own. The service makes the room when a live begins.
3. **A removed person stays out by the rules, not by the server alone.** The server refuses the old tokens; a new pass is refused by `voiceRefusal`.
4. **A pass opens the room for up to a minute past its end.** The server allows a clock a minute's difference. Ten minutes is eleven.
5. **One person, one connection.** A second connection with the same pass takes the first one's place. A person on two phones needs a name for each phone; today's name is made from the room and the account alone. For the stage of this trial that is right (a seat is on one phone); for listening on two phones it is a question, not answered here.
6. **What the server refuses is in its memory alone** (found 28 December 2026). Stopped and started, it lets a saved token in again once the room is there. It takes a refusal for a room that is not there yet, up to a minute from its own clock on either side; of two about one person the one that reaches further stands; twenty of them took 9 ms. And a person who is in the room stays in it when the pass they came by has run out: one good for six seconds was still heard after ninety. So whoever runs the server tells it again before a room is made.
7. **Whether a new pass is taken goes by its date, and not by when it is shown** (measured 28 December 2026). After a removal with `revoke_token_ts`, a pass dated that second or later opens the room, and one dated a second before it does not. So one dated by the moment it is made is refused for up to a second, as the second falls: 949, 371 and 1 ms in three tries. One dated ahead is taken at once, up to 59 seconds ahead of the server's own clock; 61 are refused.
8. **LiveKit's Android library stops a phone without leave before it asks the server.** So the app's own "the microphone did not open" comes from the library, and the server's refusal is what protects against a changed app. Both were seen.

## 3. The load

`tooling/voice-trial/load.sh 50 60`: LiveKit's own load tool ([its benchmark page](https://docs.livekit.io/home/self-hosting/benchmark/)) as nine speakers and fifty listeners in one room, each listener taking all nine voices (the tool's default takes six of nine; `--layout 3x3` takes all). **It ran for 60 minutes**, 19:04 to 20:04 on 26 December 2026, with the tool on the same Mac and one reading a minute.

| Minute | Server, share of one core | Server, memory | The tool, share of one core | In the room |
|---|---|---|---|---|
| 1 | 46% | 215 MB | 62% | 59 |
| 5 | 92% | 317 MB | 116% | 59 |
| 10 | 84% | 307 MB | 104% | 59 |
| 15 | 76% | 317 MB | 94% | 59 |
| 20 | 69% | 318 MB | 83% | 59 |
| 30 | 64% | 318 MB | 77% | 59 |
| 40 | 71% | 318 MB | 86% | 59 |
| 50 | 71% | 317 MB | 77% | 59 |
| 59 | 130% | 317 MB | 83% | 59 |

- **The server:** 44% to 130% of one core, 75% on average, on a Mac of twelve. Its memory reached 317 MB in the fifth minute and was never above 318 MB in the hour: it moved between 124 and 317 MB for the first quarter of an hour, as the Mac took memory back from it and gave it again, and stood between 294 and 318 MB for the other three quarters. It did not grow.
- **The listeners:** 450 of 450 voices received (50 listeners, 9 each), 81,231,788 packets, **0 lost**, 182 kbit/s to each listener. All 59 were in the room at every one of the 58 readings.
- **What it is not.** Everything was on one Mac, over no network. The Mac was busy beside it: the trial's other tests used the same server in other rooms, an emulator started, and other builds ran (the Mac's load was between 3.6 and 18.7). So the server's numbers are, if anything, high. The phones' battery per hour, which the bar also asks for, needs phones.
- **The number for the settings page for testers** ([testing/live.md](../testing/live.md), layer 6): 50 listeners with 9 speakers, for one hour, on this Mac, with no network between them.

## 4. Nothing is recorded

LiveKit records through a program of its own, Egress, and brings sound in from outside through another, Ingress. A server reaches either over Redis. Neither is installed on the Mac, and the settings name no Redis.

- **A test reads the settings** (`settings.test.ts`): every key of `livekit.yaml` with its value, fourteen in all, and it fails on a key it does not know, so nothing can be added without being read there. It names outright what must never appear: `redis`, `ingress`, `egress`, `webhook`, `agents`, `sip`, `prometheus`, a key.
- **A test reads the start script:** the server is started with an empty environment, since LiveKit also takes every setting from `LIVEKIT_*` variables.
- **A test asks the running server to record**, holding the server's own key, which no phone ever holds. Five ways of recording: `503`, "no response from servers". Bringing sound in: `500`, "ingress not connected (redis required)". A telephone call: `500`, "sip not connected (redis required)".
- **No pass carries leave to record** or to run a room: the grant of each kind of pass is read key by key, and the reciter's pass asking to record is answered `401`.
- **The room says it is not recorded,** to the Android library (`isRecording` false) and to the server's own list.
- **The server's process holds no file open for writing but its log.**

**What the server's log holds.** At the level the trial used (`info`): the room's name, each person's made-up name in it, **each phone's network address**, and what the phone's library says of itself (the phone's model, its Android version, "wifi"). No sound, no word of anybody. Before real people join, the log's level is raised or the log is not kept; not done here, because the trial read it.

## 5. What drives it, and what each library adds

### Android (tried)

`:tooling:voice-client` is LiveKit's library in an app of its own. `VoiceClient` is the whole of what shared code would call: join with an address and a pass; open and close the microphone; what is heard; leave. Behind the seam's `VoiceDoor` it needs one thing the pass does not carry, the server's address, which is the build's to give (`CLAUDE.md`: "the live server's address and keys come from build settings"; the key is no longer the app's at all, since ADR 0054 put it with the function).

| What it adds | Measured |
|---|---|
| Size, in a build shrunk as a release is, for one kind of processor (`assembleMeasure`) | 15.0 MB for the whole trial app: 14.1 MB of native code (WebRTC 12.3 MB, LiveKit's own 1.6 MB, a loader 0.2 MB), which an APK stores as it is, and 1.7 MB of other code, Kotlin's and AndroidX's included, which the app already has. Compressed for a download, the native code is 6.7 MB |
| Permissions it brings | The network (the app has it), the microphone, `MODIFY_AUDIO_SETTINGS`, Bluetooth on Android 11 and older (for a headset), a foreground service, **and the camera and screen sharing with a service for it, which the trial app's manifest removes** |
| Permissions the app adds for it | The foreground service's two kinds (below), leave to notify, and, only for a server on the same Wi-Fi, Android 17's `ACCESS_LOCAL_NETWORK` |
| A place to fetch from | One library it names (`audioswitch`, its maker's copy of Twilio's) is published on JitPack alone. The build asks JitPack for that one group and nothing else |
| Its lowest Android | 5.0; the app's is 8.0 |

**What it sends by itself, and to whom:**

- **To the voice server, ours:** the pass, and what the library is (its version, the phone's model, the Android version, the kind of network). Nothing else was found.
- **To Twilio and Google, unless stopped:** LiveKit's server, left alone, tells each phone to ask `global.stun.twilio.com` and two of `stun.l.google.com` for the phone's own address; and the Android library, when a server names none, asks Google's two by itself. Either shows those companies the phone's address at the moment it joins a live. **Switched off twice:** the settings name the server itself in their place (LiveKit has no setting for "none"), and the trial's client hands the library an empty list of its own. *(Read again when the app's module was built: an empty list is not what does it. See ["The module in the app"](#the-module-in-the-app-26-december-2026).)* A test reads what a joining phone is told: this server's address and no other. A phone that reaches the server directly needs no such help, and every connection of the trial was made without it.
- **To LiveKit's cloud:** only by a part of the library made for their test accounts (`DevelopmentTokenSource`, which names `cloud-api.livekit.io`). The app never calls it. LiveKit's command-line tool can also sign in to their cloud; the trial's scripts tell it to use the trial's key and this Mac only.
- **How this was read:** the library's source for 2.32.0, the merged manifest, and the server's own answer to a join. **It was not confirmed by watching the network:** the emulator's capture holds only its mobile interface, and the app's traffic went over its Wi-Fi. A capture on a real phone's Wi-Fi is owed before the ADR is accepted.

### The iPhone (read, not tried)

- LiveKit's Swift library is at 2.21.0, taken through Swift Package Manager ([its page](https://github.com/livekit/client-sdk-swift)). It is Swift, so Kotlin cannot call it directly: `iosApp/` holds "the Swift side of the voice library" ([modules.md](../architecture/modules.md)). The shape that follows is a small Kotlin interface (the four things `VoiceClient` does) that a Swift class in `iosApp/` implements and hands to the shared code at start.
- By its page, the library manages the phone's sound session itself while connected, as playback, changing to play-and-record when a microphone is published, and that can be turned off so that the app's own player decides.
- Not read there, and so not known: what it needs in `Info.plist` for the microphone and for sound in the background, its size, its lowest iOS, and whether it asks the same outside servers.
- An iPhone on the same Wi-Fi as the Mac is asked for the local network, as Android now is.
- **So the trial does not answer "does the iPhone move with Android in this stage or a week behind it".** Nothing of it was built or run.

## 6. Sound in the background, and who has the phone's sound

**Android, tried on the emulator** (`emulator.ts`, the part `background`). The trial app joins, the app is sent off the screen, and for 90 seconds the phone writes each second what it hears while the Mac's listener measures what it sends.

| Held by | A listener, off screen | A speaker, off screen |
|---|---|---|
| A foreground service with its notification | Heard the reciter in all 90 of 90 seconds | Was heard for all 90 seconds |
| Nothing but its screen | 7 seconds, then nothing; Android had put the process aside and the room was "reconnecting" | Was heard for 7 seconds, then not |

- **What it needs:** a service of the kind **media playback** for a person who listens, with **microphone** added for a person who speaks; the two matching permissions; and the notification, which is where L7's control lives. Android gives the microphone's kind only to a service started while the app is on screen, and since Android 14 a service must name its kind ([Android's page](https://developer.android.com/develop/background-work/services/fgs/service-types)). For the reciter that is so: he starts on screen.
- **A speaker who is not the reciter** has his microphone closed when the app leaves the screen ([testing/live.md](../testing/live.md), layer 3). That is the app's to do, and the service's to hold if the app does not; the trial shows only that without the microphone's kind of service Android silences him within seconds anyway.
- **The app already has a playback service** (`PlaybackService`, `:core:audio`). Whether the live shares it or has its own is `:core:audio`'s question when the live becomes the third sound ([realtime.md](../specs/realtime.md), "Not yet done"). Not tried.

**Who has the phone's sound** (open point 32), tried with another player standing in for the radio:

- **When a live's sound begins, the other player is told it lost the sound for good.** LiveKit's library asks Android for the sound as it connects. The app's own player is Media3, set to mind the phone's sound (`PlaybackService`), and such a player pauses on that word with nothing more written. Seen: the stand-in was told "lost". The app's real player was not in the trial.
- **When the other player takes the sound back, the room is told and goes on sounding.** Seen: told "lost", and the reciter still heard a second later. So "the live gives way to the radio and the recitation" is the app's to do: `OneSound` leaves the room, or silences it, when another of the app's sounds begins.
- The library's handling can also be turned off whole, so that `OneSound` alone asks for the sound. Not tried.

**The iPhone: not tried.** See the reading above.

## 7. How the live's state should travel

Two carriers of the voice server's own were tried with fifty simulated phones in a room (`state.test.ts`): a **message** from the service on the reliable channel, and the **room's word**, one value the server keeps for the room.

| | A message (`SendData`) | The room's word (`UpdateRoomMetadata`) |
|---|---|---|
| To fifty phones, 20 changes | 1 to 87 ms, middle 3 ms, 9 in 10 under 4 ms | 1 to 8 ms, middle 3 ms |
| **Repeated:** sent twice | Handed to every phone twice | Told once |
| **Late:** two asked at the same moment | The later one arrived first in 5 and in 7 of 10 pairs, **and not in the same order on every phone**: all fifty agreed on only 2 and 4 of 10 pairs | The last one written stays |
| **Lost:** a phone away at that moment | Gets nothing when it returns | Is handed the present word as it joins |
| Who can be told | Everyone, or named phones | Everyone alike |
| Who can send it | The service only; a pass says a phone may not | The service only |

Those times are between programs on one Mac. They say the server adds nothing worth counting; they are not the bar's "9 in 10 listeners within one second on a local network", which needs a network.

**What follows:**

- **Order of arrival means nothing.** Every state needs a number, and a phone takes a state only when its number is higher than the one it holds. With that rule and the room's word read on joining, fifty phones all ended in the last state after changes that were repeated, swapped and missed by phones that dropped and returned; by messages alone, six of the fifty did not (`state.test.ts`, the third test).
- **The voice server cannot carry the whole of it.** What a phone is sent is the rules' cut for that person ([realtime.md](../specs/realtime.md), "A live"): a moderator's differs from a listener's. The room's word is the same for everyone in the room and is readable by everyone in it, so only what all may see could live there. And a person who listens from ذِكر's card, or reads the schedule, is in no room at all.

**Recommended: beside the voice server, as the seam was drawn** (the map's point 28): the service holds the state and is the only one believed; a phone asks the service for its cut. The voice server carries sound, and one thing more: **the state's number as the room's word**, set by the service after each change. A phone in the room is told at once that there is something newer than it holds and asks for its cut; a phone that joins or returns is handed the number as it joins; a number it already has is nothing. That uses the carrier that did best above for exactly what it is good at, puts no word of the live's state where every phone in the room can read it, and adds no library: the app's own HTTP client, and the voice library that is there anyway.

**What stands open on it:**

- **The time of the ask itself is not measured.** After the number, the phone asks a function. In the emulator a function answers in 9 to 16 ms; on Google's servers that is some hundreds, and a first answer after a pause can be seconds ([the accounts' trial](accounts-on-firebase-emulator.md) lists it among what the emulator cannot show). Whether "9 in 10 within one second" holds is the real project's to say. If it does not, the public cut can ride in the room's word itself, where 8 ms was the most seen.
- **It needs point 1 of "found that nobody had asked":** the function must reach the voice server to set the word.
- **A network that delays, repeats and drops packets** was not put between the phones and the server; it needs the administrator's password on this Mac. What was tried is the service repeating and swapping its own messages, and phones leaving and returning.

## For the owner's hour

What you need: this Mac, your Android phone with its cable, a headset, and both on the same Wi-Fi. About an hour. Engineering prepares the build and the passes beforehand and sits beside you; nothing here asks you to type a secret.

| Step | What you do | What it proves |
|---|---|---|
| 1 | On the Mac, in the project's folder, run `tooling/voice-trial/server.sh`. If macOS asks whether "livekit-server" may accept incoming connections, press **Allow** (it was allowed on 26 December, so it may not ask) | The server starts with one command, and the Mac lets the Wi-Fi in |
| 2 | Plug the phone in. Engineering installs the trial app, "Voice trial", from this branch. It is not البيت and does not touch it | A real phone can carry the library |
| 3 | Open it as a listener. The phone asks to send notifications, and, on Android 17 or later, to find devices on your local network: **Allow** both | What a person on the Mac's own Wi-Fi is asked |
| 4 | Put the headset on. The Mac plays the reciter's part: a steady tone. Say whether you hear it, and whether it is clean | One voice reaches a real phone over the Wi-Fi: question 1's missing half |
| 5 | Engineering writes down the seconds from your tap to the first sound, five times | Joining under three seconds, on a phone |
| 6 | Press the phone's side button, wait two minutes, then put the app away and open another | The sound goes on with the screen off, and what the notification looks like |
| 7 | Open the app as the reciter: the phone asks for the microphone, **Allow**. Read a few verses aloud. Engineering listens on the Mac through its own headset, and counts the delay with a clap | Your voice reaches a listener; how late the sound really is |
| 8 | Turn the screen off and go on reading for a minute | The reciter's microphone stays open in the background |
| 9 | Open the app as a person of the stage and try to speak. Engineering gives you the microphone, then takes it away while you are speaking | "Only the reciter is heard" with a real microphone: you are not heard before, heard during, and cut off within a second after |
| 10 | While listening, start any music app on the phone; then return | Who has the phone's sound, on a real phone |
| 11 | Walk to the far room and back while listening | What the Wi-Fi's weak corners do to the sound |
| 12 | Engineering stops the server with Ctrl-C | Nothing is left running |

With an iPhone in the house the same steps wait for its own trial app, which is not built. What your hour cannot show is a listener outside your house: that needs the server's public address.

## The owner's hour, 26 December 2026: what it showed

The owner's own phone (a Samsung, Android 16) on the house's Wi-Fi, the server on this Mac, the trial app installed over the cable with his word. Steps 1 to 5 and 7 were done; 6, 8 and 9 in part; 10 and 11 not. He heard; engineering read the numbers.

**What worked, on a real phone:**

| What | Result |
|---|---|
| Joining | 98 ms and 143 ms (two joins; the Wi-Fi of one house) |
| The first sound after joining | 0.7 s |
| The Mac's tone in his headset | Heard, and clean (his word: "Yes was clean") |
| The microphone without leave | Not opened |
| Leave given, with the phone's tone | Heard by the Mac's listener about 1.1 s later |
| Leave taken, with the phone's tone | No longer heard at the next reading |
| The room | Says it is not recorded |

**What his voice showed.** His words are quoted as he typed them; each is one hearing, through the chain named beside it.

| What was set | What he heard | Why |
|---|---|---|
| The library's defaults, the call's path, his Bluetooth headset on the phone | "Clear but bad quality, not high volume, and it feels like old" | A Bluetooth headset's microphone works only in its call mode, which is a telephone's sound in both directions. The listener's own volume was also low (the emulator's, 5 of 15) |
| No cleaning, the music preset, the media's path, the Mac's speakers | "I hear echos. keyboard sound while typing, any wind" | Nothing was cleaned; and the Mac's speakers played him back into his own microphone |
| All of the library's cleaning, the same, the Mac's speakers | Echo and keyboard "both still coming" | Echo cancelling removes what the phone itself plays. This echo came from another device in the room, which no phone can know |
| All of the library's cleaning, headphones on the Mac | "Echo gone, but clearty and noise cqancelation is not the best keyboard abnd other thigns still a problem" | The built-in noise suppression is made for steady noise, not for sharp sounds |

**What the real app must do, found here:**

- **The reciter's service names the microphone.** The trial's service, started for a voice, named only playback, and "when screen turned off it stopped". With `mediaPlayback|microphone` the phone showed both kinds. He has not yet confirmed the mended one by ear.
- **A reciter speaks into the phone's own microphone, or a wired one.** With the media's path a Bluetooth headset's microphone is not used ("it dose not usse my headset mic"), and with the call's path it is a telephone's. The reciter's page should say so in one line; a Bluetooth headset is for listening.
- **A recitation is published as music is:** the library's `MUSIC_HIGH_QUALITY` bitrate for one channel, no silence detection, redundancy on. The defaults are a telephone's.
- **The cleaning is a setting to be chosen by ear,** and the built-in one does not remove a keyboard. The trial app now carries three levels for that (`speak` −1 none, −2 echo and rumble out, −3 all of it), and `tooling/voice-trial/hour.ts` opens a room where a phone speaks with its own microphone and the emulator on the Mac plays what arrives.

**What it could not show:**

- **How good the voice really is.** He heard it through the Android emulator, then the Mac, then a Bluetooth headset. A second phone is the honest listener.
- **A long held note** under each level of cleaning: asked three times, not answered.
- **Leave taken in the middle of his own sentence,** the screen off for two minutes, another app's music, the far room: not done.
- **The delay of a voice, clap to clap:** not measured.
- **Which path his voice took.** *Read on 27 December 2026 from the app's own module tried on the emulator, not measured on his phone:* the trial app hands the library an empty list of address servers, and in those runs a connection made that way never brought its sound up over UDP (four runs; over TCP in three, and not yet up when it was read in the fourth). So his voice in this hour may have travelled over TCP, which is not the path the app's module takes: the module's sound went over UDP in every run ([the module in the app](#the-module-in-the-app-26-december-2026)). What he said of his voice's quality was said of that path. The server's settings are as they were.

**What stronger cleaning would cost** (read on 26 December 2026; he asked "Is there otpoin for us how much they cost?"). He chose none of them for now: "let's ship it ass it is and let's test it on different phoen and we will improve later" ([ADR 0058](../adr/0058-the-voice-server-and-its-library.md)).

| Way | Money | What it changes |
|---|---|---|
| LiveKit's own cloud, whose plans include Krisp's filter | Nothing up to 5,000 minutes of people connected a month and 100 at once; 50 dollars a month for 150,000 minutes and 1,000 at once, then 0.0005 dollars a minute | The voice passes through that company's servers, not this Mac, against the decision of ADR 0054; and their page lists music among what the filter removes, so a recitation must be tried before it is trusted. Their pages do not say the Android filter works with a server of our own |
| Krisp's filter licensed for our own server | Not published | A closed part inside the app |
| An open learned filter on the reciter's phone (DeepFilterNet, an Apache-2.0 Android library; its model about 8 MB, 48 kHz, one channel, a strength that can be set) | None | The app's size and the phone's work; its page says nothing of music or of sharp sounds, and the model's own licence is not yet read |
| The reciter's place: a quiet room, the phone a hand's width from the mouth, or a wired microphone | A wired microphone's price | Nothing in the app but one line of advice |

For scale: one hour with a reciter and 50 listeners is about 3,060 of those minutes.

**After the hour:** the server and the emulator are stopped. The trial app, "Voice trial", is still on his phone for the next try; `adb uninstall app.albayt.tooling.voiceclient` removes it.

## The module in the app, 26 December 2026

After the owner accepted [ADR 0058](../adr/0058-the-voice-server-and-its-library.md), the library moved from the trial app into the app's own module, `:core:voice`, behind the seam's `Voice` ([realtime.md](../specs/realtime.md), "The voice"). No screen calls it yet. This part is what building it found and measured.

**The module on the emulator.** `tooling/voice-trial/module.ts` with the module's own test on a device (`VoiceOnADeviceTest`): everything asked through `Voice`, as the app will ask it, against the server on this Mac started with `server.sh --alone`. One emulator (Android 17, arm64), the Mac busy with other builds throughout. Five whole runs of the first four parts, all passed, the last two with the module as it is committed; the listener's part ten times in all. Twice the emulator, started without a window, stopped by itself at the first open microphone after a cold start (its own log: its threads did not answer for fifteen seconds); started again it ran.

| What | Result |
|---|---|
| Joining | 828 to 1,381 ms in ten runs. Twice more, straight after the address servers' part below, it took 7.9 s once and failed once; see there |
| The reciter's pitch in the sound the phone decoded, after joining | 105 to 165 ms; 303 to 306 blocks of 10 ms at 400 Hz in three seconds, from one person, and no other pitch |
| The reciter named as speaking, by the room's own name | At once (0 to 1 ms after it was looked for) |
| The state's number | 7 read on joining; 8 read after the service wrote it |
| Held as a listener | A foreground service of the kind "media playback" (`0x02`), by Android's own list; let go at once on leaving |
| The microphone without leave | Refused by the module (`NoLeave`); no microphone of the phone open, by the phone's own word; nothing from the phone on the Mac's listener |
| Leave given by the service | Heard by the Mac's listener 264 to 779 ms after the ask (six runs; under 400 ms in five), at the phone's pitch |
| Held as a speaker | "Media playback" and "microphone" (`0x82`), by Android's own list |
| Leave taken by the service | Last heard on the Mac 1 to 4 ms after the ask; the phone's own microphone let go 35 to 133 ms after the phone was told; the hold back to "media playback"; opening again refused |
| Removed by the service, with revocation | Said as "out, removed"; the old pass refused and said as "the pass was not taken"; a fresh pass brought the phone back in, as a listener |
| A pass signed with another secret; a pass past its time; a room nobody made | "The pass was not taken", twice; the cause "gone" |
| The room | Says it is not recorded |

**The address servers, read again.** This page says above that the phone is kept from Google's servers twice, the second time because "the trial's client hands the library an empty list of its own". Read in the library's source for 2.32.0 (`RTCEngine.makeRTCConfig`), an empty list does not do that: the library takes the server's list, or Google's two when the server names none, exactly when the app's own list is empty. With this server's settings nothing reached Google either way, because the server names itself. The module hands the library a list of one, the voice server's own host, and the library then reads no other ([realtime.md](../specs/realtime.md), "The Android side").

- *Seen on the emulator, four runs:* the module's connection learned a way out from no address server, and its sound went over UDP.
- *Seen beside it, four runs:* the library handed an empty list, as the trial app hands it, never brought its sound up over UDP; three times it was on TCP, once on nothing yet when it was read. And the two joinings of the module that followed such a run were the slow one and the failed one in the table.
- *Not explained.* The server's settings name the server itself as the address server, at the port its sound uses (`stun_servers: THIS_MAC:7882`), and a phone that obeys asks a plain question of that port. Whether that is what keeps its sound off UDP was not looked into. It is a question for whoever next changes the server's settings; a phone that reaches the server directly needs no address server at all.
- *Not measured:* the library asking Google's servers when a server names none. It needs such a server and a network watched.

**The size, and which builds carry the library** (the `direct` release, shrunk, unsigned; measured 27 December 2026 on the branch with `main` at #357):

| The `direct` release | Its file | Native code | Other code (`classes.dex`) |
|---|---|---|---|
| `main`, before the module | 10,825,472 bytes | 0.07 MB, 8 files | 9,310,120 bytes |
| With the module in the tree and **no voice server given**: every build published today | 10,825,556 bytes, 84 more | the same 8 files | 9,311,744 bytes: the seam's own few lines, and no class of the library |
| **Given a voice server** (`-Palbayt.voiceServer=…`) | 33,592,243 bytes, **22.8 MB more** | 22.3 MB: 14.1 MB for `arm64-v8a` and 8.2 MB for `armeabi-v7a` | 10,321,880 bytes |

The store's build (`play`) is 10,052,369 bytes and holds nothing of the voice, whatever it is given.

- **A build carries the library only when it is given the voice server's address.** The only address there is, is the owner's Mac on his own Wi-Fi, which is in no build other people get. So no published build carries the library: no module, no library, no native code, no microphone's permission, no service, nothing fetched from JitPack. `check…VoiceRules` reads every `direct` build for that against its setting, on every `check`.
- **A build that carries it is larger than the owner was told.** ADR 0058 gives "about 14 MB of native code and under 2 MB of other code, for one kind of processor", and he accepted "about 16 MB more". The app is one file for every phone, and carries the code of each kind of processor it runs on: the two kinds phones have add 22.8 MB. Left alone it would have been about 55 MB more, with the two Intel kinds; those are left out, and such a device has no voice.
- **To give each phone only its own kind** the release would be published as a file for each kind of processor, and the app's own update would choose among them. Not built; it is the release tooling's. With it a phone of today would take about 16 MB more, and an older 32-bit one about 9.
- **Or 32-bit phones go without a live:** carrying `arm64-v8a` alone keeps the app at about 16 MB more, and a phone that runs only 32-bit code, which Android 8 and later still allow, would be told the voice is not there.
- **The owner agreed to the first, one file for each kind of processor** (27 December 2026, [ADR 0058](../adr/0058-the-voice-server-and-its-library.md)). It is built before any published version carries the library. What is built carries both kinds, in a build given a voice server.

**Not done here:** the sound going on with the screen off through the module's own service (done the next day, below; the owner's ear has not yet confirmed the mended kinds); any real phone; the iPhone.

## A live heard in the app, 27 December 2026

The live's page of the real app ([screens/live.md](../specs/screens/live.md), "The sound of a live") with the voice server of this Mac: a developer's build with the stand-in for the service (`-Palbayt.standIn=true -Palbayt.voiceServer=ws://10.0.2.2:7880`), its passes from `tooling/voice-trial/hear.ts`, which stands a reciter in the room who sends a steady 400 Hz. One emulator, Android 13, started without a window and without sound, so nobody heard it: "heard" here is the phone's own mixer (`dumpsys media.audio_flinger`), which writes the power of what it plays twenty times a second. That the pitch is the reciter's was measured in the module's own trial above, and not again here.

| What | Result |
|---|---|
| From ذِكر's card, «انضم للبث» | The page opened, the room was joined within four seconds of the press, and the mixer played one steady tone (-46.0 dB, within 0.1) |
| The screen off for a minute | At its end the phone asleep, the service in the foreground, the track playing, and the mixer's last twenty seconds the same tone with no gap; the server had one listener throughout |
| Another app in front | The same; the notice said «تستمع الآن» |
| Notifications refused at the phone's question | The question came once the live was heard; refused, the tone went on, with the screen off for half a minute too |
| Back | The room was left within two seconds; no service, no track |
| The live over the radio | The radio's player emptied, one track, the live's |
| A headset's "play" in the live | **Before the fix two sounds at once:** Media3 prepared the file it still held and played it beside the live. The player is now emptied for real when it gives way, and the same press plays nothing |
| A call | While it rang the phone silenced the live by itself, and gave it back when the call ended. An answered call was not shown: the emulator did not take the answer |
| The voice server cut off, with no goodbye | «جارٍ وصل الصوت» 15 s after it, «تعذّر وصل الصوت» with «أعد المحاولة» 57 s after it; pressed with no server, said again as a service that does not answer; pressed once the server was back, heard again |
| The live's end with the page open | «انتهى البث», and no service and no track |

*Not shown:* a real phone, a real voice and a real Wi-Fi; Android 17's question about the local network on a phone that asks it (the module joined on Android 17 with the leave given, above); a headset pulled; a call answered.

## The service's orders, 27 December 2026

[ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md) built: the service writes an order, the program on the Mac carries it out ([realtime.md](../specs/realtime.md), "The service's orders to the voice server"). `server/try.sh` runs its proofs: the Firebase emulator suite under a made-up project, the voice server for this Mac alone, and the program between them. 9 of 9. (Since 28 December 2026 it runs more: [realtime.md](../specs/realtime.md), "Proven, and what is not".)

**The times are an emulator's, on one Mac.** They say what the function, the program and the voice server add. They say nothing of Google's database, whose part is the greater one and is measured on the real project.

| What | Result |
|---|---|
| From an order written by a function to its answer read by it (50 orders in each of four runs, other builds beside them) | 6 to 31 ms, the middle between 8 and 11 |
| The voice server's own part, as the program sees it | 2 to 11 ms |
| A person still heard after the service asked for their leave to be taken, by an order (one try in each of three runs) | 6 to 7 ms |
| A person still heard after the service asked for a mute, by an order (5 tries in each of three runs) | 38 to 133 ms, the middle between 49 and 58 |
| An order nobody answers | Said as failed after 5 seconds |

**Found:** the voice server takes no moment of revocation more than a minute ahead of its own clock ("revoke_token_ts must be within 60 seconds of current time").

## The first real live, 27 December 2026

The owner recited on his own phone (a Samsung S25, Android 17) and listened on a second (a Samsung A34, Android 16), both on the house's Wi-Fi, through the real service in Belgium and the voice server on this Mac. The build was the app itself, signed and shrunk as a release and given the Mac's address; it is not published. It ran from 13:00:55 to 13:12:31.

| What | Result | Read from |
|---|---|---|
| The room made after «ابدأ البث» | 31 ms on the Mac, once the order came | The program's log |
| The service's orders | 23, every one answered "Done", the slowest 31 ms | The same |
| Both phones' way | UDP | The voice server's log |
| The voice, and how late it is | "voice was amazing, not late fast" | His ears |
| The end | "both ended ver fast": the two phones left the room in the same thousandth of a second | His eyes; the voice server's log |
| The listener's page | 52,517 frames by the middle of the live, 10 late | The A34's own count |

**His notes, and what the logs say of them:**

- **"the first time the live started the quran pages where crumbled."** On the reciter's phone, and again in the first seconds of the lives he held after it. The line in the foot that nobody heard him took from the page's height, and the page was drawn smaller for it, for as long as the line stood. Mended the same day ([screens/live.md](../specs/screens/live.md), "The page that never moves").
- **86 seconds live and unheard.** The live began at 13:00:55 and his phone joined the sound at 13:02:21. His phone's log shows why: Android 17 asks for leave to reach devices on the local network, the page offered that question only after the live had begun, and he did not notice it until 13:02:20. He was heard three seconds after his answer. The question belongs in the check before the live, and is there since the same day.
- **"when he try to scroll in verses it's so laggy, but after sometime they fix them selrfs."** Not slow drawing, by the count above: the wheel moves an ayah at a time and each step waits for its verses and their page's font.
- **"stop microfon option even when live is playing", "allowin microhone in pause", "make it blend with sound", and the listener's screen going dim** are work asked for, not faults of the voice.

**What a joining is made of,** by the logs of the two phones and of the voice server. *This corrects what the request for the reciter's microphone (#373) said, that about two of his three seconds were spent inside the voice library.* His finger was on the screen at 13:02:23.65, the live's state changed at 23.93 and his microphone opened 54 ms after it. The same order, a press, a state, the microphone open within 45 to 55 ms, is in the log at 13:03:01 and 13:06:11, and its reverse at 13:02:41, 13:05:12 and 13:06:26. So he had pressed pause at 13:02:15, and the two seconds were his own, before he pressed play. That the live was in a break is read from this pattern: the logs hold the number of the live's state and not its name.

| | The S25, the first time | The A34, the first time | The A34, again in the same app |
|---|---|---|---|
| The library loaded and made ready | 54 ms | 120 ms | |
| From there into the room | 364 ms | 192 ms | 206 ms |
| The microphone opened, once it was asked for | 76 ms, and 43 to 77 the five times after | | |

**The library is not loaded early, while the check is in front:** it would save what the first row says, about a tenth of a second. On an emulator on a busy Mac a first joining was one to three seconds slower than a second one; neither phone shows that.

**What it answers of what was open:** the sound's quality with the library's own cleaning, on the media path and with the phone's own microphone, is good to his ear. The first hour's thin voice came through another chain (the trial app, a Bluetooth headset, the emulator as the listener).

**Still not measured:** the time from a press that takes a microphone away to silence, on the real service (over the emulator suite it is 10 to 51 ms: [below](#a-listener-speaks-on-two-sides-27-december-2026)) (ADR 0059 asks for it before the first rehearsal with others); a listener with the screen off for long; more than one listener; a call during a live; anything outside the house.

## A listener speaks, on two sides, 27 December 2026

The hand and the seat ([screens/live.md](../specs/screens/live.md), "The hand, and speaking") on the real functions: the app on one emulator, as a developer's build over the Firebase emulator suite; and on this Mac the reciter, the voice server at ports of its own, the program between them, and a second person who only listens and measures what arrives ([how](../specs/realtime.md#the-real-functions-in-a-developers-build)). A voice that counts was put in the emulator's own microphone, so what the listener heard had gone through the phone's microphone, the library's cleaning, the codec and the server.

**How silence is told.** An open microphone sends a hundred frames a second whatever is in them; from a closed one none arrives. So "silent" below is **not one frame** in two seconds, and not a loudness: a phone's noise suppression can make an open microphone sound like silence.

**By the rule that it opens by itself** (the owner's, the same day), on Android 17:

| What | Result |
|---|---|
| Accepted, the phone's question refused once and then allowed | Open by itself and told of; heard, with the voice in it |
| **He presses play while they speak** | **The last frame 11 to 51 ms after his press** in four plays, each 21 to 57 ms before he was told that he recites. Not one in the seconds after |
| **His next pause,** untouched | Heard 0.3 to 0.6 s after his press, and told of |
| How far the live's "open" is ahead of the sound | 0.27 s in the middle of 120 pauses, 0.21 to 0.86. The voice server's leave follows the live's word, so the live has to say it first |
| **A hundred and twenty short recitations** (0.3 to 3.5 s), each of which puts them out of the room, with the Mac busy | Heard in every pause: 0.4 s after it where they were back in the room already, 2.8 s where he paused at once and they were not |
| Muted; closed by their own press | Closed, and not one frame at his next pause either, until their own press. How soon after a mute was not measured here |
| Another app in front; a call; no network; the voice server stopped for twenty-five seconds | Silent, closed and said, and silent still when it was over. His next pause opened it each time |
| Off the stage; his next pause; a second request | Silent among the listeners, also at the pause. Accepted again, open again |
| Out of the live by the page's arrow | Silent, and the live goes on |

**Before that rule** (a press opened it), on Android 13, by a loudness and not by frames: six plays, the voice last heard 10 to 37 ms after his press; by a recording of the screen, «ميكروفونك مغلق» first and the recitation 130 ms after it; his voice again 2.8 s after his press, since who held leave comes back in as a listener; turned on its side while speaking, heard throughout; and taken down and removed, silent within the second.

**Faults found by it,** all mended:

- **A connection that was dead, called open.** Once in the drive, and in 3 of the first 38 returns to the room with the Mac busy, an offer the library made as it joined was never answered: the page said «ميكروفونك مفتوح», nothing left the phone, and nothing of the room came to it. The library now has one connection to hear by and one to speak by, in place of its own default of one for both: 120 returns under the same load, none dead. Behind it, "open" is said only once a packet has left, and a dead connection is made anew ([realtime.md](../specs/realtime.md), "The Android side").
- **A leave that was lost** when it was given while the phone was still joining.
- **A recitation too short for the phone to be told of,** once in 74, after which nothing opened.
- A server that vanishes was noticed fifteen seconds late (`Reach`, `:core:voice`); a second "no" at the phone's question threw the person into the phone's settings; and the strip's circle had the letter of «أنت». By reading: a microphone closed during a cut was sent again by the library.

**What this measuring did that it must not do again.** A voice for the emulator's microphone (`injectAudio`) turns the Mac's own microphone on with it, and says nothing: on 27 December 2026 the emulator held it from 20:36 to 20:51, and most likely in the drives before, and it played the reciter's tone aloud. What it heard went no further than this Mac, and nothing was recorded. Since then an emulator is started with `-no-audio`, the drive's scripts refuse any other, and macOS is asked who holds its microphone.

*Not shown:* a real phone, a real voice and a real Wi-Fi; an answered call; the time on the real service, where an order goes by Google's database and not by this Mac's.

## Echo, when a listener speaks, 27 December 2026

The owner's two phones stand in one room. In his hour he heard an echo that came "from another device in the room, which no phone can know"; with speaking in the break it comes back. Measured on this Mac with the library's own cleaning (WebRTC's, in LiveKit's library for Node, all of its parts on as the app has them), handed two made-up rooms sample by sample (`tooling/voice-trial/echo.ts`). **It says what the algorithm can do and nothing of a phone:** on Android 10 and later the library uses the phone's own echo canceller where the phone has one (`RTCModule.audioModule`), and that differs from phone to phone.

**1. A phone that hears itself:** the listener speaks while their own phone plays the reciter aloud.

| The loudspeaker reaches the microphone | Later by | Taken by the microphone | Still sent |
|---|---|---|---|
| 20 dB quieter | 40 ms | -38 dB | -70 dB |
| 10 dB quieter | 40 ms | -28 dB | -60 dB |
| as loud | 40 ms | -18 dB | -53 dB |
| 10 dB quieter | 120 ms | -28 dB | -60 dB |
| 10 dB quieter | 250 ms | -28 dB | -82 dB |

It is taken out: 32 dB and more, at every loudness and delay tried.

**2. Two phones in one room:** the listener speaks for three seconds and stops; the reciter's phone plays them aloud a fifth of a second later, and their own microphone takes that. Their phone never played it, so there is nothing to compare it with. What is still sent, against their own voice:

| The other phone's loudspeaker, at their microphone | Just after | 1 s | 3 s | 7 s |
|---|---|---|---|---|
| 20 dB quieter than they spoke (across a room, or turned down) | -41 dB | gone | gone | gone |
| 12 dB quieter | -34 dB | gone | gone | gone |
| 6 dB quieter | -8 dB | -48 dB | gone | gone |
| as loud (side by side, loud) | +1 dB | +1 dB | -4 dB | -1 dB: **it goes round and does not stop** |

**What it means for his two phones:** side by side and loud, whoever speaks will hear their voice come back, and it may howl. A headset on either of the two, the other phone turned down, or a room between them ends it. Two people in two houses do not have it. Nothing in the library can be switched on for it: all of its cleaning is on. *One thing is left to try on a real phone:* the library's own words call the media's path, which the owner chose for its sound, "listener-only", and the call's path the one for "publishing local microphone". If a listener's phone sends the reciter's voice back, the call's path for as long as their microphone is open is the first thing to try, at the price of a narrower sound for that time.

## What is on the Mac now

**To start the voice for the real project,** once it is set up (below): `server/start.sh`. It starts the voice server for the phones on this Wi-Fi and the program that carries out the service's orders, says "The service knows that the voice server is there" when both are, holds the Mac awake, and stops both with Ctrl-C.

### The real project

In this order. Nothing here was run on the real project by whoever wrote it.

```bash
# 1. The database's rules, then the three functions as they now are (the orders, and the program refused as a person).
firebase/deploy-accounts.sh rules --project quran-community-380a5
firebase/deploy-accounts.sh functions --project quran-community-380a5

# 2. Once, on the Mac: the voice server's real key and the program's word, made in ~/albayt-voice and never printed.
(cd server && npm ci)
server/start.sh --setup /the/path/to/google-services.json

# 3. The three secrets, from those files to Firebase's store, seen by nobody. An older version is not destroyed by it.
put() { sed -n "s/^$1=//p" "$HOME/albayt-voice/$2" | tr -d '\n' | npx --prefix firebase/functions firebase \
    functions:secrets:set "$1" --data-file - --non-interactive --project quran-community-380a5; }
put LIVEKIT_API_KEY keys.env; put LIVEKIT_API_SECRET keys.env; put VOICE_PROGRAM_WORD program.env

# 4. voicePass and voiceProgram, with the leave to sign and the exclusion from Google's log.
firebase/deploy-accounts.sh voice --project quran-community-380a5

# 5. Both programs, and a build that knows where the voice server is.
server/start.sh
./gradlew :app:android:installDirectDebug -Palbayt.voiceServer="ws://$(ipconfig getifaddr en0):7880"
```

| Secret | What it is | Where else it lives |
|---|---|---|
| `LIVEKIT_API_KEY` | The name of the voice server's key | `~/albayt-voice/keys.env` and `keys.yaml` |
| `LIVEKIT_API_SECRET` | The voice server's key: whoever has it can enter any room and speak | The same |
| `VOICE_PROGRAM_WORD` | The program's one word | `~/albayt-voice/program.env` |

- **It worked when** `server/start.sh` prints "Listening for the service's orders. The service knows that the voice server is there."
- **"the service answered 500 Unexpected"** a few minutes after step 4 is most likely the leave to sign not holding yet, or not given: `node firebase/functions/scripts/sign-leave.mjs quran-community-380a5 show`.
- **"the orders cannot be read"** right after signing in may be the project's number for apps being kept to one kind of app in Google's console: the program is none of them. Not known; nothing in this repository sets such a limit.
- **To shut a lost Mac out:** move `~/albayt-voice` away, `--setup` again on another Mac, and steps 3 and 4 again. A new secret reaches a function only when it is deployed again.
- **Undone by:** what the step `voice` prints, and deleting `~/albayt-voice`.

**Installed, with Homebrew, on 26 December 2026:**

| What | Version | Where |
|---|---|---|
| `livekit` (the server; the program is `livekit-server`) | 1.14.1 | `/opt/homebrew/Cellar/livekit`, 56 MB |
| `livekit-cli` (the tool; the program is `lk`) | 3.0.2 | `/opt/homebrew/Cellar/livekit-cli`, 93 MB |
| `portaudio`, which the tool needs | 19.7.0 | `/opt/homebrew/Cellar/portaudio`, under 1 MB |

- **To remove them:** `brew uninstall livekit livekit-cli portaudio`. Then, in System Settings, Network, Firewall, Options, take `livekit-server` and `lk` off the list.
- **Nothing is running.** The server and the emulator were stopped at the end, and again after the module's own trial. After the owner's hour the trial app is on the emulator and on his phone; the module's test was taken off the emulator.
- **Nothing was written outside** the working copy and Homebrew's folders. The trial's key and its logs are in the working copy's `build/voice-trial/`, which git ignores; deleting the folder removes them, and the next start makes a new key.

## What was not tried

- **Any iPhone, and a second real phone.** Outside "The owner's hour" above, every number here is a program or an emulator on one Mac. "Emulator numbers do not count" ([the map](../specs/stage-5-map.md)).
- **Two phones on the Wi-Fi,** the sound's true delay, a headset, a weak Wi-Fi, battery per hour.
- **The server reached from outside the house,** TLS in front of it, and the function calling it from Google's servers.
- **A network that loses packets,** for the sound and for the state.
- **The iPhone's library:** its bridge, its size, its permissions, its sound in the background, what it sends.
- **A capture of what the Android library sends,** on a real network.
- **The reciter's sound settings, to their end.** The owner's hour began them: the built-in cleaning takes the echo of the phone's own sound and leaves a keyboard. Which level a recitation should have, and whether a learned filter harms a held note, is still for a reciter's ear.
- **The tracking library hearing the sound after the server** (the first trial's question 4): the server is here for it, the trial is not run.
- **A second hour of load,** more than fifty listeners, or the load with the listeners on other machines.
- **The Mac asleep.** What a phone is told when the Mac's lid closes in the middle of a live.
