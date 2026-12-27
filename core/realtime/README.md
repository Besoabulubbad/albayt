# `:core:realtime`

The one seam everything that talks to a server goes through: the session, the account, the owner's page, the
schedule, the request to become a reciter, a live, and the pass into the voice. Beside the interfaces it holds the
two things that stand behind them today: nothing (`NoService`, what every published build is bound to) and the
stand-in (`standin/`, in memory, for tests and a developer's build). It also holds the shape of the voice itself
(`Voice`, bound to nothing as `NoVoice`); the library that plays it is in `:core:voice`.

What each interface promises, and what a real implementation must do behind it:
[docs/specs/realtime.md](../../docs/specs/realtime.md). The module's contract:
[docs/architecture/modules.md](../../docs/architecture/modules.md).
