# Contributing to البيت

Thank you for wanting to help. This is a non-profit app used by real people to read the Quran and listen to it together, so correctness and care come before speed.

## Before you start

1. Read [CLAUDE.md](CLAUDE.md): the rules for every contributor, human or AI.
2. Read the [plan](docs/plan.md) and the [ADRs](docs/adr/README.md). Accepted ADRs are binding.
3. For anything visual, the [design](design/v10/README.md) is binding. If it does not cover your case, open a **design request** issue instead of inventing a solution.
4. Follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## Ways to help

- **Report a Quran content error** (wrong verse, cut verse, wrong reference): use the *Quran content error* issue form. These are fixed first.
- **Report a bug** or **suggest a feature** with the issue forms.
- **Pick an issue** labelled `good first issue` or `help wanted` and say you are working on it.

## Making a change

1. Fork (for the purpose of offering a change: see "Licence" below), then branch from `main`: `feat/<module>-<short-name>` or `fix/<module>-<short-name>`.
2. Keep the change small and focused; one screen or one concern per PR.
3. Commit with [Conventional Commits](https://www.conventionalcommits.org/): `feat(mushaf): add saved-page ribbon`. The scope is the module name.
4. Run the checks locally (commands in `CLAUDE.md`), including screenshot tests.
5. Open a PR. Fill in the template, including the [quality bar](docs/guides/quality-bar.md) checklist.
6. An automated review comments first; a maintainer reviews and merges. `main` accepts squash-merged PRs only.

## Proposing a decision

New library, pattern, or a change to an accepted decision: copy `docs/adr/0000-template.md`, fill every section with at least two real options, and open a PR titled `docs(adr): propose NNNN <title>`.

## Licence

The code is under [PolyForm Strict 1.0.0](LICENSE): it may be read and run for a non-commercial purpose, and not changed or published ([USING.md](USING.md), ADR 0053). Contributing is the one use of more that is agreed with everyone in advance:

- **You may copy and change the code for one purpose: to prepare a change and offer it to this repository** as a pull request. A fork you make for that is for that; it is not a copy to publish, to build on, or to keep going on its own.
- **What you offer stays yours, and you give the project the right to keep it.** By opening a pull request you say that the change is your own work, or that you have the right to offer it, and you give the project's owner a lasting, worldwide, free right, which you cannot take back, to use it, change it, publish it and license it as part of the project, under these terms or others. You keep the copyright in what you wrote.
- **Nothing here gives a right to the rest.** For any other use of the project, ask first ([USING.md](USING.md)).

Third-party content keeps its own terms ([THIRD_PARTY.md](THIRD_PARTY.md)).
