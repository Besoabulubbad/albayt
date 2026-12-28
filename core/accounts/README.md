# `:core:accounts`

The first real side of the seam to the service, on Android: the session, the person's own account, roles with the
owner's page, the request to become a reciter, what the phone is told of the account, the lives' schedule
(`ScheduleOnFirebase`) with the service's word that it moved (`ScheduleWord`), a live (`LivesOnFirebase`), and the pass into a room's sound (`VoiceDoorOnFirebase`), on
Firebase (ADR 0054, ADR 0057, ADR 0059).

- `commonMain`: the rules (`AccountsOnFirebase` for the session and the account, `HouseOnFirebase` for roles and
  the owner's page, `RequestsOnFirebase` for the request to recite) over four narrow things (`Ports.kt`: the provider's sheet, the sign-in, the functions, what the
  phone keeps), and the requests to the functions (`HttpFunctions`). No library of Firebase's is named here.
- `androidMain`: what answers the four on Android (Firebase Authentication, Credential Manager with Google's id
  library, a small file of the app's own), and `accountsModule`, which the handed-out app binds.
- It knows nothing of `:core:firebase` or `:core:analytics`, and they know nothing of it: who is signed in is never
  handed to the library that counts (`ArchitectureTest`).

What it promises, how a sign-in goes, what each failure is, and what only a real phone shows:
[docs/specs/realtime.md](../../docs/specs/realtime.md), "The Android side". The module's contract:
[docs/architecture/modules.md](../../docs/architecture/modules.md).

## The tests against the Firebase emulator suite

They run Firebase's own library and the app's own requests against the emulators, under the made-up project
`demo-albayt`, and nothing real is reached. They need the emulators, so they run only when asked for:

```bash
./gradlew :firebase:rules:toFunctions && (cd firebase/functions && npm ci)   # once
firebase/emulator.sh "cd ../.. && ./gradlew :core:accounts:testAndroidHostTest -PaccountsEmulator=true"
```

`firebase/emulator.sh` gives its command a newer Java than Gradle is run with on this Mac; set `JAVA_HOME` back
inside the command if the build asks for it.

- `EmulatorContractTest`: the seam's contract, whole (37 promises).
- `EmulatorLivesTest`: a live between phones with nothing but the functions and the voice room's word between them.
- `MadeUpMac`: the program beside the voice server, standing in for itself.
- `EmulatorRequestFlowTest`: a request to recite from its first word to the role, its decline and a week, its
  taking back, and its sweep after thirty days.
- `EmulatorFlowTest`: the sign-in from its first press to its end.
- `EmulatorHouseTest`: the owner's pages' own steps through the seam, and what the function itself sends to whom.
- `EmulatorHouse`: the emulators as a house for the four. Its phones hear no word of the
  service's but those that are made to (`told`), so after each change it has every other phone return to the app,
  which is when a phone asks again. It begins with an empty database, and
  time passes in it when a test says so.
