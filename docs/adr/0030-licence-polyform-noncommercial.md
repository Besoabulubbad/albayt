# 0030 — The code is licensed for non-profit use only: PolyForm Noncommercial 1.0.0 replaces MIT

- **Status:** superseded by [0053](0053-the-work-serves-its-community-and-is-used-with-our-word.md) (25 December 2026)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** licence, identity
- **Amends:** [0009](0009-app-identity.md) (the MIT licence)

## Context and problem statement

The code has been MIT-licensed since the first commit, which lets anyone use it, including commercially. On 6 December 2026 the owner decided that people may use البيت's code for non-profit purposes only. No licence that the Open Source Initiative approves can forbid commercial use, so this choice also changes how the project describes itself.

## Decision drivers

- Others may use the code only for non-profit purposes.
- Charities, schools, individuals and other non-profits must be able to use it freely.
- Clear legal text written for software.

## Options considered

1. **Keep MIT:** commercial use allowed.
2. **AGPL-3.0:** open source; commercial use is allowed, but every modified version must publish its source, even when it only runs on a server.
3. **PolyForm Noncommercial 1.0.0:** written for software; allows personal, charitable, educational and other non-commercial use, and forbids commercial use.
4. **CC BY-NC-SA 4.0:** non-commercial, but Creative Commons advises against its licences for software.

## Decision outcome

**Chosen: option 3, PolyForm Noncommercial 1.0.0**, because it states the owner's intent directly and is written for code.
- The `LICENSE` file carries its full text, with the line `Required Notice: Copyright (c) 2026 Mohammad Abu Lubad`.
- The project is described as **non-profit and source-available**, not "open source".

### Consequences

- **Good:** the code can be studied, shared and reused by non-profits, and commercial copies are not licensed.
- **Bad:** it is no longer "open source" by the OSI definition, so some contributors and directories that expect open source may not engage.
- **Neutral:** copies taken while the code was MIT stay MIT for those who took them. The change applies from this commit on.
- **Neutral:** third-party assets and libraries keep their own licences ([THIRD_PARTY.md](../../THIRD_PARTY.md)). The libraries we use are under permissive licences (Apache-2.0, MIT, OFL), which allow this.
- **Neutral:** contributions are accepted under the same licence (CONTRIBUTING.md).

### Confirmation

`LICENSE`, `README.md`, `CONTRIBUTING.md`, `THIRD_PARTY.md` and `CLAUDE.md` name PolyForm Noncommercial 1.0.0. The «مصادر النص والصوت» screen shows the licence.
