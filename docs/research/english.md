# The app in English (2026-12-28)

What it takes to offer «البيت» in English: what is translated, what is never touched, how much there is, and what in the code still holds to Arabic. [ADR 0014](../adr/0014-language-ready.md) made the app ready for a second language; this page says how ready it is.

## What the owner decided

On 28 December 2026 the owner asked for the app in English, and set its limit the same day: the Quran is not touched, only the pages are translated.

| In English | Never |
|---|---|
| The app's own words: titles, buttons, settings, notices, errors, the words a screen reader says | The Quran's text, wherever it stands: a page, a list, a quote, the wheel of a live |
| The digits, the order of a line, and the side a page begins at | The printed page and all that is printed on it: the surah's band, the marks of juz and hizb, the numbers of the ayahs. They stay as they are, right to left |
| | A translation of the meanings. The app has none, offers none and leads to none |

On 31 December 2026 the owner added: the app's main language is Arabic, and a person is asked at the first use which language they prefer. So the phone's own language decides nothing. Whoever had the app before the question stays in Arabic, and chooses in the settings.

What a person writes (the title of a live, a message, the name of a collection) stays in the language it was written in.

## What was tried

The main page, the reader, its bar over an ayah and the reading settings were drawn in English over the real pages, with a draft of their words. No code was changed for it but the language of the picture.

**Turned by themselves:** the side everything begins at, the icons that point, the digits, the comma between two parts of a line, and the plurals. The printed page stood as it does in Arabic. The app's font, IBM Plex Sans Arabic, has the Latin letters in both of its weights.

**Did not:** the points below.

## How much there is

Counted in the resource files on 28 December 2026 (commit `2fac38d4`): a text is one string or one form of a plural that has an Arabic letter in it.

| Place | Texts | Arabic words | With a value in the text |
|---|---|---|---|
| حسابي | 581 | 2,965 | 72 |
| The live | 336 | 1,327 | 57 |
| The moon | 297 | 922 | 76 |
| ذِكر | 192 | 583 | 28 |
| قُرآن: the index, search, study | 141 | 365 | 45 |
| The shelf | 89 | 200 | 17 |
| The reader | 87 | 195 | 15 |
| The app itself, its parts and its notices (`app`, `core`) | 201 | 730 | 25 |
| The main page | 30 | 47 | 4 |
| **All** | **1,954** | **7,334** | **339** |

Outside the resource files there are two more:

- **The subjects of a question in a live** are kept by the service, with their Arabic names (`firebase/functions/src/accounts/subjects.ts`). This study had each subject take a second name there; what was built is below, and needs nothing of the service.
- **The line of a version** («ما الجديد») is one Arabic line, written with its tag. An English phone needs an English one.

The public pages are in both languages already ([`site/`](../../site/README.md)), and their English is the precedent for the words: what a live, a reciter and a moderator are called there is what the app calls them.

## What has to change in the code

1. **Which language the words come in.** The resources follow the phone's locale; direction, digits and plurals follow the app's language (`LocalAppLanguage`). With an English set of words added and nothing else, a phone in English would show English words in an Arabic layout, and nobody would have chosen it. The two have to be one choice, kept with the person's settings.
2. **The pages of the Mushaf turn the other way.** The two pagers (`MushafScreen.kt`, `ReciteMushaf.kt`) follow the layout's direction: in English page 2 would come from the right. They are pinned right to left, whatever the language.
3. **What stands on the page's paper.** The quiet lines over and under a page (its surah, its juz, its number) stand where a printed Mushaf has them. They are the page's, and stay in Arabic with Arabic digits; the reader's bars and sheets are the app's, and turn.
4. **Three places are fixed to Arabic:** the notices of a download, of an update and of the moon make their numbers with an Arabic formatter of their own (`DownloadNotifications.kt`, `UpdateNotifications.kt`, `MoonReminding.kt`).
5. **The surahs' names.** In a list in English a surah is «Al-Baqara», the name in Latin letters. Those are in `core/quran/sources/quran-data.js` already (Tanzil's), not yet in the database. The same file has an English meaning for each name; it is a translation, and is not used.
6. **Search.** The Quran is searched in Arabic, as today. Whether «baqara» finds the surah is a new rule in [search-rules.md](../specs/search-rules.md), with its proof, and is not needed for the first English version.

## What it costs in checks

- **Pictures.** The app has about 10,000. English does not need them all again: one picture of each page and state, in light, at 390 dp and 100% text, is about 1,050, and the longest words at 200% on 320 dp on the pages that are tight.
- **The rules of copy** ([copy and accessibility](../guides/copy-and-accessibility.md)) hold in English as they stand: no exclamation marks, no praise, no counts of what a person did. They need an English page of terms, so that one thing has one name.
- **Who reads it.** The draft of the words is made here. Somebody whose English is good reads all of it before anyone sees it.

## The order of the work

1. **Done (31 December 2026).** The language as one choice, with the two pagers and the three notices: no word changed, and the Arabic pictures did not move.
2. **Done (31 December 2026).** The words of every place, the management pages included.
3. The names, and the texts outside the resource files:
   - **Done:** the surahs' names, and the cities, regions and countries, in Latin letters.
   - **Done (31 December 2026):** a version's line, written in both languages in its tag ([publishing](../guides/release.md)); and the question subjects a house begins with, which the app itself says in English. The service is not touched: it keeps one set of words, and a subject an owner wrote is said as it was written.
4. **For everyone since 0.46.0** (2 January 2027): the owner chose to send the English before it was read.
5. **Left:** the reading by somebody whose English is good, whose corrections come in an ordinary version; and then the pictures, once the words have settled.
   - **The phone's launcher stays in Arabic** (engineering, 31 December 2026): the app's name, its shortcuts and the names of its widgets. Android takes them in the phone's language and not in the app's. In English they would change for a person whose phone is in English and who chose Arabic here, and Arabic is the app's main language.
6. **Done (31 December 2026).** The choice: asked at the first use, and kept in the settings («اللغة»).

On 31 December every page and state that has a kept picture (858) was drawn once in English and its words read. What it found was mended: places named in Arabic, capitals in the middle of a line, a note's full stop at the wrong end, and the Arabic comma in what a screen reader says. Those drawings were a look, not a check: they are not kept, and they are not the reading of step 4.

## Still open

- **When it is offered.** Proposed: before the stores, since a store page in English that leads to an app in Arabic is a promise not kept. The owner has not said.
- **Who reads the English** before anyone sees it.
