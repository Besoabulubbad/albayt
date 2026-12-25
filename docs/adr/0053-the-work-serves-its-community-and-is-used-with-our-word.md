# 0053 — The work serves its community, and any other use of it is with our word: PolyForm Strict 1.0.0 replaces PolyForm Noncommercial

- **Status:** accepted
- **Date:** 2026-12-25
- **Deciders:** the owner
- **Tags:** licence, identity, contributors
- **Supersedes:** [0030](0030-licence-polyform-noncommercial.md)

## Context and problem statement

Since ADR 0030 the code is under PolyForm Noncommercial 1.0.0. That licence forbids commercial use and nothing else: anyone may copy the code, change it and publish a version of their own, under another name, without a word to the project, so long as it is not for profit.

On 25 December 2026 the owner wrote:

> "any use of this project material by the community must not go outside it's trip. I mean it can't be personalised, it can't be used for beneficial use. It just served the community. And we want any use of it to be in coordation with us. Can we reach that?"

Three things are asked: no use for gain (which the licence had); nobody takes the work and makes it their own; and any use of it is agreed with the project first. He was shown four ways (keep the licence and protect only the name; a stricter standard licence; all rights reserved with the code visible; a private repository), what each allows, and what no licence can do, and chose the second: "Okay do it."

## Decision

- **The code is under PolyForm Strict 1.0.0.** Anyone may read it and run it for a non-commercial purpose. Nobody may distribute it, change it, or make a new work from it. The `LICENSE` file carries the licence's full text, unchanged, with the line `Required Notice: Copyright (c) 2026 Mohammad Abu Lubad`.
- **Anything else is with the project's written word.** A person or a group that wants to do more (to publish a copy, to build on it, to use a part of it elsewhere) asks first, by opening an issue in the repository, and does it only when the owner has agreed in writing and as far as he agreed. `USING.md` says so in plain words. This is how "in coordination with us" is kept: the licence gives nothing beyond reading and running, so every other use begins with a question.
- **Contributing is one such agreed use, given to everyone in advance.** `CONTRIBUTING.md` permits a person to copy and change the code for one purpose: to prepare a change and offer it to this repository. A contributor keeps the copyright in what they wrote and gives the owner the right to use it, change it, publish it and license it as part of the project, under these terms or others. The project stays one work that can be kept whole.
- **The name and the look are the project's.** «البيت», `albayt`, the app's icon and its design may not be used for another app, or in a way that suggests the project stands behind something it does not. `USING.md` says so. This is a rule of the project and a statement of what it will object to; no trademark is registered.
- **The project is still described as non-profit and source-available.** The code stays public, so anyone can check that the app does what it says, above all about privacy.

## Consequences

- Good: nobody may lawfully publish a changed copy, a renamed copy or an app built from this one without the owner's word.
- Good: the code can still be read by anyone, and people can still offer changes.
- Bad: fewer people may contribute; some only give to open projects, and this is further from open than before.
- Bad: a licence is a right to object, not a lock. If someone ignores it, the remedies are a complaint to the place that hosts the copy (a repository host, an app store) or a lawyer.
- Neutral: copies taken while the code was MIT (before 6 December 2026) or PolyForm Noncommercial (from then until this change) keep those terms for whoever took them. This change applies from its commit on.
- Neutral: it covers only what is the project's own: its code, its design and its words. The Quran's text, the fonts, the page layout, the recitation, NASA's map of the moon and the libraries keep their own owners' terms ([THIRD_PARTY.md](../../THIRD_PARTY.md)); the libraries' licences (Apache-2.0, MIT, ISC, OFL) allow being used in a work under these terms.
- Neutral: GitHub's own terms let any user view a public repository and fork it on GitHub. That is the host's rule and gives no right to use the fork beyond what this licence gives.
- **Owed:** the contributor terms and `USING.md` were written by engineering, not by a lawyer. They go before the lawyer who reads ADR 0039 before the first store upload, together with this decision.

## Confirmation

- `LICENSE` is the published text of PolyForm Strict 1.0.0 byte for byte, with the required notice after it.
- No file in the tree names PolyForm Noncommercial as the present licence.
- `CONTRIBUTING.md` and `USING.md` say what a person may do without asking and how to ask for more.

## Links

- ADR [0030](0030-licence-polyform-noncommercial.md) (superseded), [0009](0009-app-identity.md), [0039](0039-usage-data-v10.md); <https://polyformproject.org/licenses/strict/1.0.0>
