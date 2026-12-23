# Security policy

البيت handles accounts, people's voices in a live, and a chat, so security reports matter.

## Reporting a vulnerability

Please **do not open a public issue**. Use GitHub's private vulnerability reporting: the **Security** tab of this repository → **Report a vulnerability**. You will get an answer within 7 days.

Useful to include: what is affected (the app, the live's service, the voice server's settings, the recitation function, the release pipeline), steps to reproduce, and the impact you expect.

## Scope

- The Android and iPhone app code in this repository.
- The live's service and its rules: who may speak, write, moderate or recite.
- The recitation function in `firebase/`.
- The release and self-update pipeline (signing, APK verification).

## What we promise people, and want to hear about if broken

- During a recitation only the reciter can be heard.
- Lives are not recorded, and chat text is deleted when a live ends.
- A question in a live shows no name to the reciter or the moderators.
- No secret is in the repository or the app.

## Supported versions

Only the latest release receives fixes. The directly distributed app updates itself (ADR 0010), and a version can be marked unsupported when a fix requires it.
