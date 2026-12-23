# 0037 — One name: the app is «البيت», and `albayt` in code

- **Status:** accepted
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** identity, build
- **Supersedes:** [0021](0021-rename-to-qurancommunity.md)

## Context and problem statement

The app is shown as «البيت» since ADR 0026, but its code, repository and application id kept the name of the design before it (ADR 0021), and its public pages still carried the name before that. Design v10 is the final version (ADR 0036), and the owner asked on 23 December 2026 that no older name be seen anywhere. The technical name has to change once, before the code of the final version is written.

## Decision drivers

- One name for a person, a visitor and a contributor.
- The application id is permanent after the first store upload, so it must be set before it.
- A rename touches every file; it is cheapest now, with nothing released.

## Options considered

1. **Keep the code name** and change only what people see.
2. **Rename everything to `albayt` now.**
3. **Wait for the owner's domain,** then rename.

## Decision outcome

**Chosen: option 2.**

| What | Name |
|---|---|
| The app, on Android and iPhone | «البيت» |
| The repository | `Besoabulubbad/albayt` (GitHub redirects the old address) |
| The root project, the convention plugins, the lint rule set | `albayt`, `albayt.*` |
| The package root | `app.albayt` |
| The application id and the iOS bundle id | `app.albayt` |

- **The application id can still change** until the first store upload, if the owner's domain turns out to differ. After that it is final.
- **The Firebase project** keeps its id, `quran-community-380a5`: a project id cannot be renamed. It is seen only in the recitation function's address, and goes when that function moves.
- **History keeps its names:** the ADRs, the older designs under `design/`, and the history part of `docs/design-requests.md` say what the app was called at the time.
- **The folder on a contributor's machine** is theirs to name.

### Consequences

- **Good:** the repository, the code and the app say the same name.
- **Bad:** a build made after the rename installs beside one made before it, because the application id differs. Downloaded surahs and the saved shelf do not carry over. Nothing is released, so this touches test phones only.
- **Bad:** every source file moves. The move is one commit with no other change, so history follows it.
- **Neutral:** the Firebase project id remains as the one place an older name is found outside history.

### Confirmation

`NamesTest` (in `tooling/konsist`) reads every tracked file and fails on an earlier name of the app, in a path or in text, outside the history named above.

## Pros and cons of the options

### 1. Keep the code name

- Good: no work, no moved files.
- Bad: every contributor meets three names; the application id would ship with an old one for good.

### 2. Rename everything now

- Good: done once, before the final version's code; enforced by a test.
- Bad: test phones get a second copy of the app.

### 3. Wait for the domain

- Good: the application id would be final at once.
- Bad: new code keeps being written under the old name, and the rename grows with it.

## Links

- [0036](0036-design-v10-final.md): design v10 is the final version
- [0021](0021-rename-to-qurancommunity.md), [0009](0009-app-identity.md): the earlier names
