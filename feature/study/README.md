# `:feature:study`

«دراسة» (design v10 Q8, C1, C1b, C5; ADR 0069): an ayah with its words (`StudyAyahKey`), a word with its places and its root's forms (`StudyWordKey`), and the walk through the places one at a time (`StudyWalkKey`).

The ways to it stand in the reader, the search and the shelf, which open it by its keys. Whether they are drawn is `StudyDoor`'s to say (`:core:domain`): open in early versions and a developer's build, closed for everyone. A study itself, the list of its words and ayahs, is `:feature:shelf`'s.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). What each screen does: [docs/specs/screens/study.md](../../docs/specs/screens/study.md).
