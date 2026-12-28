# `:core:voice`

The sound of a room of the voice server, behind the seam's `Voice` (`:core:realtime`): the one module of the app
that holds LiveKit's library (ADR 0058, ADR 0059). It is always built and tested. Only a handed-out Android app
that was built with a voice server's address (`-Palbayt.voiceServer=…`) carries it and binds it: the early versions,
since 0.21.2. Every other build, and so every version for everyone, holds nothing of it.

- `commonMain`: the rules (`RoomVoice`: one room at a time, the state whole, what each word of the voice server
  means) over three narrow things (`Ports.kt`: one use of the voice library, what holds the sound with the screen off,
  the phone's own leaves), and the address rule (`VoiceAddress`). No library is named here.
- `androidMain`: what answers them on Android. `LiveKitEngine` is the only file that drives the library;
  `VoiceSettings` is everything the library is told; `VoiceService` is the foreground service; `voiceModule` is what
  the app binds.
- It knows nothing of counting, of Firebase or of who is signed in (`ArchitectureTest`).

What it promises, its settings, what it adds to the app and what is taken out:
[docs/specs/realtime.md](../../docs/specs/realtime.md), "The voice". The module's contract:
[docs/architecture/modules.md](../../docs/architecture/modules.md).

## The module on a device

`androidDeviceTest` holds the module's own trial against a real voice server. It needs the server, a room and
passes, so it is run by a script and never with the ordinary checks:

```bash
brew install livekit                              # once
./gradlew :core:voice:assembleAndroidDeviceTest
tooling/voice-trial/server.sh --alone             # in another window
(cd tooling/voice-trial && npm ci)                # once
node --experimental-strip-types tooling/voice-trial/module.ts    # one emulator, emulator-5554
```

Its parts: `listener`, `speaker`, `removed`, `refused`, and `servers`, which reads which address servers the phone
asked and is best run last.
