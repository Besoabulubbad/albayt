# 0014 — Arabic first, built ready for English

- **Status:** accepted
- **Date:** 2026-11-27
- **Deciders:** Mohammad Abu Lubad, Claude
- **Tags:** localization, architecture
- **Amends:** [0011](0011-architecture-from-sojourn.md) (the "Arabic only, no language switching" row)

## Context and problem statement

The first APK is Arabic only (design DECISIONS #7). The owner said the app will be extended to English at a later stage. Choices made now (a hard-coded right-to-left direction, Arabic-Indic digits written into formatters, copy outside resources, Arabic-only data shapes) would make that a rewrite. Doing it right now costs little.

## Decision drivers

- English must be a configuration and content change, not a code rewrite.
- No cost to the Arabic first release in polish or schedule.
- Quran text must stay Arabic and right to left in any UI language.

## Options considered

1. **Language-ready now:** direction, digits and resources follow an `AppLanguage`; Arabic is the only one offered.
2. **Arabic hard-coded now**, refactor when English comes.

## Decision outcome

**Chosen: Option 1.**

- `AppLanguage` in `core:localization` (Arabic, English); `offered` lists Arabic only until English is ready. The theme takes `LayoutDirection` from it; nothing hard-codes right to left (detekt `StartEndOnly` already forbids left/right).
- **Strings** live in resources with keys, never in code (detekt `NoTextLiterals`); Arabic is the default resource set, English is added as another set.
- **Formatting** (digits, numbers, dates, verse references, separators) goes through `core:localization` formatters that take the language: Arabic-Indic digits and «،» in Arabic, Western digits and "," in English.
- **Quran text** is always Arabic and right to left, in its own text components, whatever the UI language (the verse components set their direction explicitly).
- **Content** (door titles, الضياء text, push copy) is data with an Arabic field today; its shape allows a second language later without changing the code that reads it.
- **Design**: English needs its own pass (Latin UI font, left-to-right layouts, copy). It is a design request when English is scheduled, not now.
- The skeleton of `core:localization` lands now; its formatters arrive with Phase 2's localization work.

**Amended (28 December 2026, by the owner): what English means here.** The app is to be offered in English. Only its own pages are translated: the Quran is not touched, neither its text nor the printed page and what is printed on it, and no translation of its meanings is offered. What is ready, what still holds to Arabic, how much there is and the order of the work are in [english.md](../research/english.md). When it is done is not decided; it is proposed after the live and before the stores.

**Amended (31 December 2026): the words are in the app, and English is offered beside Arabic.** The owner asked for the English pages to be begun. How they are held:

- **Arabic is the app's main language, and a person is asked at the first use which they prefer** (the owner, 31 December 2026). The phone's own language is not followed. The question is the app's first page, in both languages, before anything else of the app is there ([shell.md](../specs/screens/shell.md)). Whoever had the app before the question stays in Arabic, and chooses in the settings («اللغة»).
- **The language is one choice of the app's** (`LanguageChoice`): the words, the direction, the digits and the notices all follow it, and it is Arabic until a person chooses otherwise. A phone set to English shows the app in Arabic, right to left, until then. Nobody's app changes its language by an update.
- **A surah's name and a place's name are asked of the formatter where they are shown** (`surah`, `place`), never where they are read: the data stays one. The surahs' Latin letters are Tanzil's, the places' are GeoNames'.
- **What is printed on the page keeps its Arabic**: the lines over and under it, the bands, the numbers.
- **A line made of parts** begins with a capital in English and goes on in small letters; names keep theirs (`within`). What a person wrote is shown as it is, in its own direction (`written`).
- **The pages of management are translated too:** half a page in Arabic would look like a fault.
- `EnglishWordsTest` holds that no text is added without its English.

`AppLanguage.offered` still lists Arabic alone. What is left before it lists both is in [english.md](../research/english.md), "The order of the work".

### Consequences

- Good: English later is resources, content and a design pass, not a refactor.
- Good: tests can render screens in both directions early to catch layout bugs.
- Bad: a little more indirection today (direction and digits come from a language value).
- Neutral: the screenshot matrix stays Arabic-only until English is offered.

### Confirmation

- No `LayoutDirection.Rtl` literal outside `core:localization` and the Quran text components (code review; a Konsist rule when the components land).
- Formatter tests cover both languages.

## Links

- `design/DECISIONS.md` #7; ADR [0011](0011-architecture-from-sojourn.md)
