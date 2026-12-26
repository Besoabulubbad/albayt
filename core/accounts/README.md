# `:core:accounts`

The first real side of the seam to the service, on Android: the session and the person's own account on Firebase
(ADR 0054, ADR 0057). Everything else of the seam it answers as a build with no service does.

- `commonMain`: the rules (`AccountsOnFirebase`) over four narrow things (`Ports.kt`: the provider's sheet, the
  sign-in, the functions, what the phone keeps), and the requests to the functions (`HttpFunctions`). No library of
  Firebase's is named here.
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
