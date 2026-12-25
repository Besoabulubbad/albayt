# البيت

A calm, non-profit app built around the Quran, in Arabic. The Quran is its only source.

> Work in progress. Nothing is released yet. **[STATUS.md](STATUS.md)** says what is being built now and what is left; [the plan](docs/plan.md) says why and in what order.

<p>
  <img src="design/v10/previews/01-H1-light.png" alt="The main page: قُرآن, ذِكر, ضِياء and فُرقان" width="180">
  <img src="design/v10/previews/20-Q2-light.png" alt="The Mushaf page as printed" width="180">
  <img src="design/v10/previews/17-Q6-light.png" alt="Search results, each ayah whole" width="180">
  <img src="design/v10/previews/50-L3a-dark.png" alt="A live recitation, following the reciter verse by verse" width="180">
</p>

## What it does

- **قُرآن:** the printed Madinah Mushaf, page by page. A fast search over the whole Quran, by word, by form or by root. Listening with the recited ayah lit. Study of an ayah: its words and roots, the verses like it, your own notes and collections.
- **ذِكر:** a Quran radio where everyone hears the same moment, and a live room where a reciter reads, listeners follow the verses as they are recited, and breaks hold questions and talk.
- **القمر:** tonight's moon, its night of the month, its rise and set, computed on your phone.

## Principles

- Every verse comes from the Quran's text, whole, in its printed shape. Never retyped, never cut.
- No hadith, tafsir or people cited as authorities.
- No feed, no points, no streaks, no guilt.
- Reading and studying need no account and no connection.
- Privacy: lives are not recorded, and chat is deleted when a live ends. Anonymous counts of what is used help us improve the app; they hold no name and nothing about what you read, and one switch turns them off (ADR 0039).

## How it is built

One Kotlin Multiplatform codebase with a shared Compose Multiplatform UI, for Android and iPhone. Search is proven over all 6,236 ayahs before any change to it ships, and every quoted verse is placed by its words and checked at build time.

- [Plan](docs/plan.md) and [decisions (ADRs)](docs/adr/README.md)
- [Architecture](docs/architecture/overview.md) and [the module list](docs/architecture/modules.md)
- [Testing strategy](docs/testing/README.md)
- [Design](design/v10/README.md) (binding) and [open questions for the designer](docs/design-requests.md)
- [Quality bar](docs/guides/quality-bar.md)
- [CLAUDE.md](CLAUDE.md): the rules for humans and AI agents alike

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md). A wrong verse, a cut verse or a wrong reference is reported with the *Quran content error* form and fixed first.

## Licence

The code is source-available under [PolyForm Strict 1.0.0](LICENSE) (ADR 0053): anyone may read it and run it for a non-commercial purpose; changing it, publishing a copy or building on it needs the project's word first. [USING.md](USING.md) says what you may do and how to ask. The Quran's text, fonts, page layout, audio and other assets keep their own terms: see [THIRD_PARTY.md](THIRD_PARTY.md).
