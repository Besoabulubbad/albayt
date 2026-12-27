<picture>
  <img src="docs/face/hero.webp" alt="البيت: a lit door that opens on the printed page of the Quran, under tonight's moon. The Quran and its remembrance, in a quiet house.">
</picture>

<div dir="rtl">

**«البيت» بيت هادئ للقرآن والذكر.** صفحة المصحف كما طُبعت ، وبحث يجد كل موضع في القرآن ، وتلاوة تُضاء معها الآية ، وإذاعة يسمع فيها الجميع اللحظة نفسها ، وبث مباشر يُبنى الآن ليجتمع الناس على تلاوة واحدة. غير ربحي ، بلا إعلانات ، والقرآن مصدره الوحيد.

**[نزّل البيت لأندرويد](https://github.com/Besoabulubbad/albayt/releases/latest)** ، [أين وصلنا وما بقي](STATUS.md) ، [صفحات البيت](https://besoabulubbad.github.io/albayt/)

</div>

**Albayt** (البيت, "the house") is a calm, non-profit home for the Quran, in Arabic. The printed page, a search that misses nothing, a recitation that lights the ayah as it is read, a radio where everyone hears the same moment, and, being built now, a live room where people gather around one recitation. No ads, and the Quran is its only source.

**[Download for Android](https://github.com/Besoabulubbad/albayt/releases/latest)** (it updates itself), **[where it stands and what is left](STATUS.md)**, **[the plan](docs/plan.md)**. The iPhone app is built from the same code and comes later.

<br>

<img src="docs/face/quran.webp" alt="قُرآن: search results, the page while an ayah is recited, and the index of surahs.">

- **The page as it was printed:** مصحف المدينة, the 1405H print, all 604 pages, with full screen, your own reading settings and offline fonts.
- **A search over the whole Quran:** by word, by its forms, or by its root, with every result shown as whole ayahs in their printed shape.
- **Listening:** the ayah being recited is lit and the page turns with it; speed, repeat, a sleep timer, and surahs kept on the phone.
- **Your own shelf:** bookmarks, notes and collections, on your phone.

<br>

<img src="docs/face/dhikr.webp" alt="ذِكر: the radio on air; and the live, being built: the page of whoever listens and the page of the reciter.">

- **A Quran radio with one present moment.** Whoever opens it hears what everyone else hears now, and can follow it on the page.
- **The live, being built now.** One recites, and everyone else hears nobody but the reciter and follows ayah by ayah. In the breaks they talk, ask about an ayah, and raise a hand to speak. Nothing is recorded, and the chat is deleted when the live ends. It works today between phones in one house; no published version has it yet.

<br>

<img src="docs/face/moon.webp" alt="القمر: the moon with the sun, tonight's moon, and the month night by night.">

- **Tonight's moon,** worked out on your phone and held to published tables: its night of the month, its rise and set, the next crescent, where to look for it now, and reminders for the nights you choose.

<br>

## What it is for the community

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/people-dark.webp">
  <img src="docs/face/people.webp" alt="A non-profit house, open to everyone. The Quran alone; no ads; no account to read, search or listen; no points and no streaks; what you read is yours alone; its code is published.">
</picture>

| | |
|---|---|
| **The Quran alone** | Every verse comes from the Quran's own text, whole and in its printed shape. No hadith, tafsir or person is cited as an authority. |
| **Nothing to buy, nothing to win** | No ads, no feed, no points, no streaks, and no guilt for a day missed. |
| **No account to read** | Reading, searching, listening and the radio need no account. Reading and searching need no connection. |
| **What you read is yours** | Bookmarks and notes stay on your phone. Anonymous counts of which parts are used help us improve; they hold no name and nothing about what you read, and one switch turns them off ([what we keep](https://besoabulubbad.github.io/albayt/en/privacy/)). |
| **Open to be checked** | The code is published, so that anyone can see the app does what it says. |

<br>

<img src="docs/face/proof.webp" alt="Accuracy before everything: the search is proven on all 6,236 ayahs, the drawing of all 604 pages is checked before every version, each of 1,642 roots finds all of its words and nothing else, and more than 10,000 automatic checks all pass or the version does not go out.">

How each of these is checked is in [the testing strategy](docs/testing/README.md). **A wrong verse, a cut verse or a wrong reference comes before everything else:** report it with the [*Quran content error* form](https://github.com/Besoabulubbad/albayt/issues/new/choose).

<br>

## Where we are

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/path-dark.webp">
  <img src="docs/face/path.webp" alt="Pieces of the plan that are done, on 27 December 2026: the moon 8 of 8; the Mushaf, search and listening 12 of 15; the radio 11 of 14; the shelf and study 3 of 11; the live 8 of 18, with 3 more under way.">
</picture>

**Now:** the live, whole, inside one house. **Then, in order:** the recitation followed by itself, the iPhone, widgets and the stores, and «دراسة». **[STATUS.md](STATUS.md)** has the whole path and what each step waits for.

## How it is built

One Kotlin Multiplatform codebase with one shared Compose Multiplatform interface, for Android and iPhone. The documents are the source of truth and the code follows them.

| To understand | Read |
|---|---|
| Where it stands, and the path to the finish | [STATUS.md](STATUS.md), and [what each version brought](CHANGELOG.md) |
| Why it is built this way | [The plan](docs/plan.md) and [the decisions](docs/adr/README.md) |
| How it is put together | [Architecture](docs/architecture/overview.md), [the modules](docs/architecture/modules.md), [the tools](docs/tech-stack.md) |
| How it looks and speaks | [The design](design/v10/README.md), [copy and accessibility](docs/guides/copy-and-accessibility.md) |
| What "finished" means | [The quality bar](docs/guides/quality-bar.md) and [the testing strategy](docs/testing/README.md) |
| The rules for people and AI agents alike | [CLAUDE.md](CLAUDE.md) |

## Taking part

- **Try it** and [tell us what is wrong or unclear](https://github.com/Besoabulubbad/albayt/issues/new/choose).
- **Offer a change:** [CONTRIBUTING.md](CONTRIBUTING.md) says how.
- **Use the work elsewhere:** ask first. The code is source-available under [PolyForm Strict 1.0.0](LICENSE): anyone may read it and run it for a non-commercial purpose; changing it, publishing a copy or building on it needs the project's word ([USING.md](USING.md)).

The Quran's text, the fonts, the page layout, the recitations, the map of the moon and the libraries belong to others and keep their own terms: [THIRD_PARTY.md](THIRD_PARTY.md).

<sub>The pictures are the app's own screens. The names, the titles and the number of listeners in the live's are examples.</sub>
