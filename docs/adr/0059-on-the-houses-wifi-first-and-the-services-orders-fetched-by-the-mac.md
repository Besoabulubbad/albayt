# 0059 — The first voice is for phones on the house's Wi-Fi, and the service's orders are fetched by a program on the Mac

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** the owner for the place ("Same WiFi now."); engineering for the way, which he left to it
- **Tags:** live, voice, security, privacy
- **Amends:** [0058](0058-the-voice-server-and-its-library.md) ("the Mac needs a public address ... It is the next thing to decide") and [0054](0054-accounts-roles-and-live-reminders-on-firebase.md) (who holds the voice server's key)

## Context and problem statement

The voice server runs on the owner's Mac (ADR 0058). The service that checks who a person is and what they may do runs on Google's servers (ADR 0054). The second trial found that the two cannot meet: "A function in Google's cloud cannot reach a Mac on a home Wi-Fi" ([its result](../research/voice-server.md), "Three things the trial found that nobody had asked"), and every act of the service on the voice server (making a room, giving and taking the microphone, a mute, a removal, the room's word) is an ask of the server's own API.

On 26 December 2026 the owner was told what reaching the Mac from outside his house would need. Read from the Mac that night, his provider very probably shares one address among its customers, so opening the router's ports would not work; the ways left are an address bought from the provider or a small rented machine that passes packets to the Mac. Asked where the phones of the first tests would be, he answered: **"Same WiFi now."**

So two things are decided here: how a phone reaches the server with no public address, and how the service's orders reach it.

## Decision drivers

- The service decides, never the app (ADR 0036): only the reciter is heard, whatever a phone sends.
- No secret in the repository or in an app.
- Nothing on the owner's network is opened to the internet for this.
- What is put on the Mac can do as little as possible if the Mac is lost or the program is wrong.
- "A muted or removed speaker's tone stops within a second" ([testing/live.md](../testing/live.md)).
- What is built now is still right on the day the server has a public address.

## Options considered

For the orders:

1. **A program on the Mac fetches them from the service** over a connection the Mac opens, and carries them out on the voice server beside it.
2. **The same, with Google's own key for the whole database on the Mac** (a service account's key file): simplest to write, and a Mac that is lost then holds every account.
3. **Wait for a public address,** so that the function calls the Mac. It keeps the first test waiting for a rented machine nobody has asked for, and opens the Mac's API to the internet behind one key.
4. **Let the reciter's pass make the room, and leave the rest for later.** It would carry a first live of one reciter and listeners, and nothing after it: the hand, the stage and the moderator all need the service to act.

## Decision outcome

**Chosen: option 1.**

**A phone reaches the server by its address on the house's Wi-Fi.**

- The address is a build setting (CLAUDE.md, "the live server's address and keys come from build settings"). A build with none has no voice.
- It is a plain `ws://` address, because a certificate needs a name and the Mac has none yet. **The `direct` flavour allows plain traffic to that one host and no other, and only when the setting is such an address; the `play` flavour never does.** What travels plainly inside the house's Wi-Fi is the signalling and the pass, which is good for ten minutes and for one room. The sound itself is encrypted between each phone and the server by WebRTC's own rule (DTLS-SRTP, RFC 8827), plain address or not.
- Android 16 and later asks the person a second question, leave to reach devices on the local network (ADR 0058). The app asks it only where the address is a local one, and says why in one line. *Corrected 27 December 2026: it is Android 17 and later. Android 16 has no such leave ([Android's page](https://developer.android.com/privacy-and-security/local-network-permission): "Android 16: local network access is open"; the leave is in the SDK since 37). As first built the module asked after it from 16, where it can only be answered no, so an Android 16 phone would have heard nothing.*
- **This is for the house and its tests.** No version for everyone carries a plain address. A name, a certificate and a way in from outside are decided when the owner asks for phones elsewhere. *Asked on 27 December 2026 about a small rented machine as that way, suggested to him, he said yes, and later: "for 1 we will do it later. No need for them to reach it." So a version for everyone has no live in it until then.*
- ~~**A build for the house takes no published version as its update**~~ (28 December 2026, and changed the same day by what follows). It had the app's key and a lower number than the next published version, so its phones would have been offered that one, and lost the live with it.
- **Amended the same day by the owner: early versions have the live** ("I want it to be available in the update not a version you install", then "send the version online man I want to update other phones and test"). Until then a build for the house was put on each phone by a cable.
  - **A version with the live goes to the earlier place (ADR 0043) and no further.** It holds the voice library, the microphone and the plain address of the house's voice server. A version for everyone holds none of the three, as before.
  - **It is heard on that house's Wi-Fi alone.** Whoever takes early versions elsewhere gets the same file: they see the live and its ayah, and the page says that the sound could not be reached. The address is a number of a home network, which leads nowhere from outside it.
  - **The version with the live always has the higher number,** so that no phone is offered one without it. The tag says which kind a version is, its small file says that it is for the earlier place alone, and `promote.sh` holds both ([release.md](../guides/release.md#a-version-with-the-live-of-one-house)).

**The pass is made as ADR 0054 says:** the function `voicePass` checks the person by the rules (`voiceRefusal`) and signs with the voice server's key from Firebase's secret store. It needs no way to the Mac.

**The orders are written down by the service and fetched by the Mac.**

- **The service writes an order** where it would have called the voice server: make the room of a live, close it, give or take a person's leave to speak (taking it is the removal with revocation that ADR 0058 requires), mute, remove, and set the room's word to the state's number. An order names a room and a person by the names the pass uses, never an account. It has a number of its own, the moment it was written, and nothing of what is said in a live.
- **A program on the Mac, started with the voice server, keeps one outgoing connection to the database open and is told of each order as it is written.** It carries the order out on the voice server at `127.0.0.1` with the server's own key, and writes back what the server answered. The service's request waits for that answer for a short stated time and otherwise fails with the app's ordinary cause; a phone is never told "done" for an order nobody carried out.
- **What the program holds:** the voice server's key, which is on the Mac already; and one word of its own, kept on the Mac outside the repository, for which a function hands it a short-lived sign-in that the database's rules let do two things only: read orders, and write an order's answer. **It holds no key of Google's, reads no account, and cannot write an order.** A Mac that is lost can therefore be shut out by changing two words.
- **An order is carried out once.** It is done by its number; one fetched twice, or after a restart, is answered from what was written. Orders older than a stated age are refused, not carried out late: a microphone is never given a minute after it was asked.
- **When the program is not there, no live begins.** It says it is alive at a stated interval; the service refuses to begin a live when it has not heard from it, and the reciter is told the voice server cannot be reached. A live in which it falls silent is handled by the rules of the reciter away ([live-rules.md](../specs/live-rules.md)).
- **Where it lives:** the module `:server` of [modules.md](../architecture/modules.md), whose row is rewritten to this, with the server's settings and start script moved beside it from `tooling/voice-trial` when it is built.

### Consequences

- Good: nothing is opened on the owner's network, and nothing is rented. The Mac only reaches out.
- Good: the voice server's API is never offered to the internet, now or later. On the day the server has a public address, only the phones' address changes; the orders go on as here.
- Good: the Mac holds no credential that reads an account.
- Bad: one more hop for every act. The bar is a second; the trial measured the voice server's own part at under a quarter of one, and the database's part is not measured. **It is measured on the real project before the first rehearsal, and if the bar is not met this decision is reopened.**
- Bad: a second program to keep running on the Mac, and a live stops when it does.
- Bad: the database's rules gain a rule and are deployed again; the owner is told before that is done.
- Bad: the pass travels plainly inside the house's Wi-Fi until the server has a name. Anyone already on that Wi-Fi who captured it could listen to that live for ten minutes; they could not speak (the server refuses) and could not use it elsewhere.
- Neutral: the key is in two places, the secret store (to sign passes) and the Mac (to carry out orders), as it already was.

### As built, 27 December 2026

[realtime.md](../specs/realtime.md), "The service's orders to the voice server", says what stands. What the building found or had to choose, none of which changes the decision:

- **It is a program in Node,** `server/`, and no module of the build. It uses Firebase's own library for a client, three parts of it (the app, its sign-in, the database): that is what the database's rules are held against, and what keeps a connection open. It sends Google what a connection to the database needs and nothing else.
- **"It says it is alive" is said to a function,** `voiceProgram`, with the program's word, and not written to the database, so that its sign-in there can do the two things named above and no third.
- **Its sign-in ends when we say.** Firebase would renew it for as long as it is asked to, so the rules hold it to a moment of its own, half an hour.
- **The project must let the functions sign as themselves** (Google's role "Service Account Token Creator", on the functions' own account and for itself): Firebase makes such a sign-in by signing it. It is one step more on the real project.
- **The sign-in is no person's,** and every function a person asks refuses it.
- **An order that opens something and gets no answer is undone,** so that a microphone the service told nobody of is not left open.
- **A removed person's tokens are refused fifty seconds ahead,** so that a pass asked for between the removal and the moment the service keeps it opens nothing.
- **The program keeps whom the voice server refuses, and tells it again when it begins** (28 December 2026). The voice server has that in its memory alone, so after it was stopped and started a removed person's saved pass was good again ([realtime.md](../specs/realtime.md), "What a changed app could do").
- **`voicePass` and `voiceProgram` need secrets, and nothing else waits for them:** `account`, `house` and `tick` are deployed whether or not those exist ([firebase/README.md](../../firebase/README.md)).
- **Not yet:** the server's settings and start script stay in `tooling/voice-trial`, and `server/start.sh` calls them.

### Confirmation

- Against the emulator suite and a voice server on the same machine: an order written is carried out and answered; one fetched twice is carried out once; an old one is refused; the program's sign-in can read no account and write no order (the rules' own tests, denied for every other collection). *Held, 27 December 2026:* `tooling/voice-trial/orders.test.ts` ("a room an order made …"; "an order fetched again …", also after a restart; "an order that is too old …"), and `firebase/functions/emulator/voice-orders.test.ts` ("the program reads the orders …", "the program's sign-in reads no account …", "nobody else reads an order …", "the program is no person to any function …").
- `voice.test.ts`'s promises hold when every act goes by an order: nobody is heard without leave, leave taken closes a saved token, a removed person stays out. *Held:* `orders.test.ts` ("a room an order made …" for the first; "leave given by an order …"; "a mute by an order …"; "a removed person stays out …"). *And over a stop and a start of both, since 28 December 2026:* `again.test.ts`.
- A test reads the manifests: plain traffic is allowed to the one host of the build setting in `direct` and nowhere in `play`. *Written with `:core:voice`, 26 December 2026:* `check…VoiceRules` reads every `direct` build's merged manifest and its network configuration against the setting it was given, `check…StoreRules` every `play` build's, and `VoiceBuildCheckTest` holds both readings ([realtime.md](../specs/realtime.md), "The address, and the house's Wi-Fi").
- Measured on the real project, written in [the research page](../research/voice-server.md): from a moderator's press to silence on a listener's phone. *Not measured yet.* In the emulator, on one Mac, the page has what the program and the voice server add.

## Links

- ADR [0036](0036-design-v10-final.md), [0054](0054-accounts-roles-and-live-reminders-on-firebase.md), [0058](0058-the-voice-server-and-its-library.md); [the voice server's trial](../research/voice-server.md); [realtime.md](../specs/realtime.md); RFC 8827
