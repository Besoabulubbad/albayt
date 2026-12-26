# 0055 — The live's rules run inside the functions as JavaScript, compiled from the same Kotlin

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** engineering, on the owner's leave for technical choices; ADR 0054, which he decided, asks for the rules to be "the same shared code"
- **Tags:** live, accounts, firebase, build

## Context and problem statement

[ADR 0054](0054-accounts-roles-and-live-reminders-on-firebase.md) put accounts and roles in Firebase and said of the rules that "they are the same shared code, tested once, and the functions are the ones that are believed". The rules are Kotlin (`:core:live`). A Cloud Function is JavaScript, TypeScript or Python and nothing else. So the rules have to reach a function somehow, and the plan of the accounts' trial ([accounts-on-firebase.md](../research/accounts-on-firebase.md), part 4, step 1) laid out three ways and recommended the first. The first half of that trial tried it in the emulator ([accounts-on-firebase-emulator.md](../research/accounts-on-firebase-emulator.md)). This ADR is proposed from what was found. It is accepted, changed or refused with the trial's own decision, after the second half.

## Decision drivers

- One set of rules, written once and tested once: a refusal on the phone and a refusal by the service are the same code giving the same reason.
- No second service to deploy, guard and pay for.
- `:core:live` stays free of any library.
- Nothing is added to the app.

## Options considered

1. **Kotlin compiled to JavaScript, inside the function.**
2. **The rules on the JVM, as a service of their own beside the functions** (Cloud Run).
3. **The rules written again in TypeScript,** held to the Kotlin by a test that compares them.

## Decision outcome

**Proposed: option 1.**

- **`:core:live` gains a target for Node** beside Android, the iPhone and the JVM: one line of its build file. Every test of the module then runs on Node too, in every check of the module.
- **A new module, `:firebase:rules`,** in `firebase/rules/`, holds what the functions import: a handful of exported functions (`@JsExport`) that hand what they are given to a rule of `:core:live` and say its answer. It decides nothing of its own and names no library.
- **Only simple things cross.** A role, a request and a refusal cross by their names in the rules; a moment as milliseconds in a number (a Kotlin `Long` crosses only with an experimental option, so none does); anything with parts as JSON text, read and written with JavaScript's own `JSON`. A word the rules do not know throws; it is never read as some other role.
- **The functions import the built package from `firebase/functions/rules/`,** which `./gradlew :firebase:rules:toFunctions` fills and git ignores. The package is ES modules with generated TypeScript types.
- **Today's functions do not depend on it.** The build of today's three functions leaves the accounts' code out and loads none of it; a test holds that (`firebase/functions/test/guard.test.ts`). When the accounts' functions are deployed for real, building the package becomes a step of that deploy.

### What it adds, measured (26 December 2026)

- **To a function:** 293,315 bytes of JavaScript in four files (50,116 gzipped), beside the 310 MB of libraries a function already installs. Loaded and first asked in 5 to 36 ms on this Mac, against about 270 ms for Firebase's own libraries.
- **To the build's own files:** a few lines of `core/live/build.gradle.kts` (the target, and a longer time for a test on Node than the runner's two seconds); the new module and its line in `settings.gradle.kts`; one line of `gradle.properties` that leaves out Kotlin's helpers for a browser; `jsTest` among the test folders the linter lets name a test with a sentence; the lock file. The dependency analyser is not applied to the new module: it reads JVM classes, and the module has none.
- **To what the build fetches:** nothing in the version catalogue and no new plugin. The Kotlin plugin, already applied, fetches what its JavaScript target needs by itself: its own Node.js (24.22.1), its own Yarn (1.22.22), and the packages of its test runner (Mocha among 79, none of them shipped), locked in `kotlin-js-store/yarn.lock`, which is committed as Kotlin's page asks.
- **To the app:** nothing. No app module names `:firebase:rules`, and `:core:live` builds for Android and the iPhone as before.

### Consequences

- Good: a role's change is refused by the function with the reason the Kotlin rule gave; no rule is written twice. In the emulator 294 changes of role and 10,000 random requests were each answered as the rule answers them.
- Good: the rules' own 87 tests pass on Node as on the JVM, the table of 3,920 answers among them.
- Bad: the build gains a second toolchain (Node, Yarn, Mocha) that the Kotlin plugin fetches from the internet, and a lock file to keep. It can be told to use a Node already on the machine; that was not tried.
- Bad: the edge is text. A field misnamed between Kotlin and TypeScript is found by a test, not by a compiler. The edge has its own test over every pair of roles (`RulesEdgeTest`).
- Bad: deploying the accounts' functions needs Gradle to have run first.
- Neutral: TypeScript types for the export are generated by a feature whose stability Kotlin's pages do not state.
- **Not known from an emulator:** what the package adds to a function's first answer on Google's servers. The second half of the trial measures it.

### Confirmation

- `:core:live:jsNodeTest` and `:firebase:rules:jsNodeTest` in the check.
- The emulator's tests (`firebase/emulator.sh`), whose oracle is the built package itself.
- `ModulesTest` names the new module; `guard.test.ts` keeps it out of today's deploys.

## Pros and cons of the options

### 1. Kotlin compiled to JavaScript

- Good: one code, no second service, no cost.
- Bad: a second toolchain in the build; text at the edge.

### 2. A JVM service beside the functions

- Good: `:core:live` is already built for the JVM; no JavaScript target.
- Bad: a second thing to deploy and guard, a server library, and a slow first answer after rest or 9.72 USD a month to keep it warm (the plan, part 2).

### 3. The rules again in TypeScript

- Good: no build change.
- Bad: two codes that can drift, against ADR 0054's own words.

## Links

- [Kotlin: set up a Kotlin/JS project](https://kotlinlang.org/docs/js-project-setup.html): "the plugin automatically downloads and installs the Node.js environment on the host"; "commit `kotlin-js-store` and its contents to your version control system"; "the plugin automatically sets up the Mocha test framework".
- [Kotlin: use Kotlin code from JavaScript](https://kotlinlang.org/docs/js-to-kotlin-interop.html): the table of what crosses; "When targeting ECMAScript Modules (ESM), package information is not preserved".
- ADR [0054](0054-accounts-roles-and-live-reminders-on-firebase.md), [0040](0040-roles-and-access.md), [0011](0011-architecture-from-sojourn.md); [live-rules.md](../specs/live-rules.md).
