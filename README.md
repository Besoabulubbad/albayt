<img src="docs/face/open.webp" alt="The Mushaf, open at its first two pages: سورة الفاتحة and the beginning of سورة البقرة.">

# البيت

<div dir="rtl">

**منصة غير ربحية للقرآن الكريم ، بالعربية أولًا.** مصحف يُقرأ كما طُبع ، ومحرك بحث في نصه يعمل على الهاتف بلا اتصال ، وإذاعة ، وبث مباشر يُبنى الآن ليجتمع الناس فيه على تلاوة واحدة. بلا إعلانات ، ولا يُطلب حساب للقراءة.

[نزّله لأندرويد](https://github.com/Besoabulubbad/albayt/releases/latest) ، [أين وصل العمل](STATUS.md) ، [صفحات البيت](https://besoabulubbad.github.io/albayt/)

</div>

**Albayt** (البيت, "the house") is a non-profit platform for the Quran, in Arabic first. It is four things: the Mushaf as it was printed, a search engine over its text that runs on the phone with no connection, a radio, and a live room, being built now, where people gather around one recitation. It carries no advertising, and reading asks for no account.

[Download for Android](https://github.com/Besoabulubbad/albayt/releases/latest) | [Where the work stands](STATUS.md) | [The plan](docs/plan.md)

## Whom it serves

| | What they come for | What it gives them |
|---|---|---|
| **A reader** | The page they know, at any hour | The printed Madinah Mushaf, kept on the phone, with a recitation that lights the ayah as it is read |
| **A student, a researcher** | Every place of a word, with none missing | A search by the written word, by its forms or by its root, answered in whole ayahs; notes, bookmarks and collections of their own |
| **A reciter** | A gathering, without a studio | A live begun from their own phone, on their own Mushaf page |
| **Those who listen** | To be around one recitation, wherever they are | The voice, and the ayah being recited, on every phone at the same moment |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/places-dark.webp">
  <img src="docs/face/places.webp" alt="Four screens of the app. The Mushaf: the index of surahs, with a search field over it. Listening: a page of the Mushaf with the ayah being recited lit, and the player under it. The radio: on the air, with the surah being recited now and the one after it. The moon: tonight's moon, and when it rises and sets over the chosen city.">
</picture>

## The Quran engine

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/ayah-038-029-dark.webp">
  <img src="docs/face/ayah-038-029.webp" alt="سورة ص ، الآية ٢٩">
</picture>

The engine is the core of the work. It is one library in shared code that holds the text, the printed page and the forms of every word, and answers questions about them.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/find-dark.webp">
  <img src="docs/face/find.webp" alt="A word looked for, in three screens. As it is typed: the ayahs that hold it, whole, with the word lit. The advanced search: as written, every form or the root; the phrase, all the words or any of them; the whole Quran, a surah, a juz or a hizb; words to leave out; vowel marks to match. Then the page of the Mushaf, open at that ayah.">
</picture>

How it is made:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/engine-dark.webp">
  <img src="docs/face/engine.webp" alt="How the engine is made. Sources: the Tanzil text, the printed page of the 1405H Mushaf, roots and word forms. Build: checked by checksum, each word matched across all the sources, known slips repaired and written down. On the phone: one read-only database inside the app, an index in memory, no server and no connection. Answer: a word as written, with what is joined to it, in every form, or by root; whole ayahs with the words lit, in the printed letters. Beside it, a second implementation written from the same rules: the two must agree over the whole Quran, or the change is not merged.">
</picture>

- **It runs on the phone.** What a person searches for never leaves it, it works with no connection, and one more reader adds no cost.
- **Its rules come first.** They are [written down](docs/specs/search-rules.md), and the code follows them.
- **It is proven, not sampled.** Every change is run over the whole Quran against a second implementation written from the same rules.
- **It shows an ayah as it was printed,** in the page's own letters, and always whole.

## The live

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/ayah-007-204-dark.webp">
  <img src="docs/face/ayah-007-204.webp" alt="سورة الأعراف ، الآية ٢٠٤">
</picture>

One recites, and only the reciter is heard. The others follow on their own phones, ayah by ayah, and speak in the breaks.

<p align="center">
<picture>
  <source media="(prefers-reduced-motion: reduce) and (prefers-color-scheme:dark)" srcset="docs/face/live-still-dark.webp">
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/face/live-still.webp">
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/live-dark.webp">
  <img src="docs/face/live.webp" width="440" alt="A live on two phones side by side, moving. On one, the reciter's page of the Mushaf with the ayah being recited lit; on the other, a listener's, with the same ayah before it. The listener raises a hand. The reciter takes a break and lets them in, everyone hears them, and two others write. Then the recitation goes on, and the listener's microphone is closed.">
</picture>
</p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/room-dark.webp">
  <img src="docs/face/room.webp" alt="How the live is made. The reciter's phone sends the voice to a voice server, LiveKit on our own machine, which carries it to the phones of those who listen and keeps none of it. All the phones ask the service, which holds accounts, roles, the schedule and the state of the live, and are told the state. The service tells the voice server who may speak. One set of rules in shared code runs on the phones and in the service.">
</picture>

- **Who may speak is held by the server.** The service decides it and the voice server keeps to it, so a changed app that goes on sending is not heard.
- **Nothing is recorded,** and what is written in a live is deleted with it.
- **The voice server is ours to run,** on open software, with no fee for each minute or each listener.
- **Where it stands:** on trial. It is used today between phones in one house, and of the published versions only the early ones have it. Raising a hand, questions about an ayah and the conversation are in it; the moderator's tools are being built.

## Ease

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/ayah-054-017-dark.webp">
  <img src="docs/face/ayah-054-017.webp" alt="سورة القمر ، الآية ١٧">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/sizes-dark.webp">
  <img src="docs/face/sizes.webp" alt="One page of the Mushaf, سورة النور, whole on four screens: a small phone, a phone, an unfolded phone and a tablet.">
</picture>

- **Light on the phone:** a small file that opens at once on an ordinary phone, and works offline once the pages are on it.
- **Nothing is waited for:** the pages before and after are laid out beside the open one, so a page turns with the finger, and a search answers as the word is typed.
- **For every hand and eye:** one design from a small phone to an unfolded one and a tablet, with text up to twice its size, and a clear name on everything for a screen reader.
- **Nothing in the way:** no advertising, no feed, no points, and no reproach for a day away.

## How it is run

| | |
|---|---|
| **Model** | Non-profit. Nothing is sold in it, and no data is sold from it |
| **Cost** | Kept low by the design itself: the Mushaf, the search and the moon run on the phone, the radio's moment is worked out from the clock, and the service holds accounts and lives alone |
| **Reaching people** | A signed file for Android that updates itself, offered first to those who choose early versions and then to everyone. Google Play is next; the iPhone app is built from the same code |
| **Data** | Anonymous counts of which parts are used, with one switch that turns them off. Never what is read, and never who reads it ([what is kept, and for how long](https://besoabulubbad.github.io/albayt/en/privacy/)) |
| **Decisions** | Each is [written with its reasons](docs/adr/README.md). The documents come first, and the code follows them |
| **Licence** | Source-available, [PolyForm Strict 1.0.0](LICENSE). Anyone may read the code and run it for a non-commercial purpose; any other use begins with a word to the project ([USING.md](USING.md)) |

## How it is built

| Layer | With |
|---|---|
| Shared code | Kotlin Multiplatform: the engine, the live's rules and every screen, once for Android and iPhone |
| Interface | Compose Multiplatform, over a design system generated from the design's own tokens |
| Data | SQLDelight. The Quran is a database built and verified as the app is compiled |
| Sound | Media3 on Android, AVFoundation on iPhone |
| The live's voice | LiveKit, on a server of our own |
| The service | Firebase: Authentication, Firestore and Functions. The live's rules there are the app's own, compiled from the same Kotlin |
| Quality | Unit and property tests, a picture of every screen in every state, journeys through the real app, and scripted runs on devices before a version is offered |

Read further: [the architecture](docs/architecture/overview.md), [the modules](docs/architecture/modules.md), [the tools and their versions](docs/tech-stack.md), [the testing strategy](docs/testing/README.md), [the design](design/v10/README.md), [the rules of working here](CLAUDE.md).

## Where it stands

| Part | State |
|---|---|
| The Mushaf, the search, listening | Published |
| Bookmarks, notes and collections | Published |
| The radio | Published |
| The moon | Published |
| Accounts and roles | On trial, in early versions |
| The live | Being built; used in one house |
| The app following the reciter by itself | Being tried |
| The iPhone app | Built from the same code; not published |
| Google Play | Being prepared |

[STATUS.md](STATUS.md) has the whole path from here, in order, and what each step waits for.

## Who is needed

- **Reciters,** for the live, and for short recordings that show how well the app follows a voice.
- **Readers who know the text.** A wrong letter, a cut ayah or a wrong reference comes before everything else: [tell us](https://github.com/Besoabulubbad/albayt/issues/new/choose).
- **People with an Android phone,** to try early versions and say what is unclear.
- **Those who keep the Mushaf's letters, its page and the studies of its words,** to work with their written leave.
- **Developers:** [CONTRIBUTING.md](CONTRIBUTING.md).

The Quran's text, its fonts and page, the recitations, the map of the moon and the libraries belong to others and keep their own terms: [THIRD_PARTY.md](THIRD_PARTY.md).

<div dir="rtl">

نسأل الله أن يتقبّله ، وأن ينفع به.

</div>
