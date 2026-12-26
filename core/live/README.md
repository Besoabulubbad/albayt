# `:core:live`

The live's shared rules: its state, its events, and who may do what in each state. Pure Kotlin with no network, no
clock of its own and no library; built for Android, the iPhone and the JVM, and for Node, where a Cloud Function
asks them ([ADR 0055](../../docs/adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md), proposed). Its
tests run on the JVM and on Node.

The rules as built, in tables: [docs/specs/live-rules.md](../../docs/specs/live-rules.md). How they are tested:
[docs/testing/live.md](../../docs/testing/live.md), layer 1. The module's contract:
[docs/architecture/modules.md](../../docs/architecture/modules.md).
