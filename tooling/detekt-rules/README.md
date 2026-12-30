# `:tooling:detekt-rules`

The design's rules and the Quran rules (`CLAUDE.md`, and [docs/guides/copy-and-accessibility.md](../../docs/guides/copy-and-accessibility.md), "the rules" below) as detekt rules: a rule without enforcement is a wish. Loaded into every module by `albayt.detekt`; scopes in `config/detekt/detekt.yml` under `albayt:`.

| Rule | Enforces | Flags | Applies to |
|---|---|---|---|
| `TokensOnly` | `CLAUDE.md`, "Tokens by name only"; ADR 0001 | `Color(…)`; `.dp` / `.sp` / `.em` on a number literal (`0.dp` allowed) | `feature/*`, `core/ui` |
| `NoAdHocTextStyle` | the same | `TextStyle(…)`, `fontSize =` | `feature/*`, `core/ui` |
| `MotionTokensOnly` | the same; the rules §5 | a number literal as `durationMillis` / `delayMillis` or `tween(…)`'s first argument | `feature/*`, `core/ui` |
| `StartEndOnly` | the rules §2 | absolute (left/right) APIs, `.Left` / `.Right` / `.Absolute`, `scaleX = -1f` | `feature/*`, `core/ui` |
| `NoTextLiterals` | the rules §3 | a literal, template or concatenation as the text of `Text`, `BasicText` or any `*Text` | `feature/*`, `core/ui` |
| `InsetsOnlyInOwners` | the shell owns the screen's edges, and `KeyboardRoom` the keyboard's (docs/specs/screens/shell.md, "The keyboard") | `WindowInsets` and inset modifiers outside `AppScaffold`, `KeyboardRoom` and `AlarmScreen` (the alarm's page is a window of its own, ADR 0062) | `app/*`, `core/*`, `feature/*` |
| `NoQuranTextInCode` | the rules §1; `CLAUDE.md`, "Quran text only from the verse data" | a string literal with Arabic diacritics or Quranic marks: verses come only from the verse data | `app/*`, `core/*`, `feature/*` |

Test source sets are exempt. `core:designsystem` is exempt from the token, text-style, motion and direction rules.

- Tests: `./gradlew :tooling:detekt-rules:test` (a failing and a passing snippet per rule).
- detekt runs the rules on its own Kotlin 2.0 runtime, so this module compiles with `apiVersion = 2.0`.
- After changing a rule, run `./gradlew --stop` before checking it against the repository (detekt caches its classloader per daemon).
