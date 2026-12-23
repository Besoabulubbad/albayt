# Third-party content and assets

The PolyForm Noncommercial 1.0.0 licence in [LICENSE](LICENSE) covers this project's source code only. Everything below keeps its own terms and is credited in the app under Settings → «مصادر النص والصوت». Each committed asset also has its source URL, download date and checksum in a `SOURCES.md` next to it.

| Asset | Source | Terms | Status |
|---|---|---|---|
| Quran text (simple), matching base | [Tanzil](https://tanzil.net/download/) `quran-simple.txt` | Verbatim copies with attribution; the file is shipped unmodified (normalisation happens at read time) | committed (`core/quran/sources/SOURCES.md`) |
| Surah, juz and hizb metadata | [Tanzil](https://tanzil.net/docs/quran_metadata) `quran-data.js` | CC BY 3.0, verbatim, with attribution; the sajda rulings it also contains are not used (DESIGN §1) | committed (`core/quran/sources/SOURCES.md`) |
| Word roots, lemmas and stems (morphology) | [QUL](https://qul.tarteel.ai/resources/morphology) | No written licence found; credited; permission request planned (ADR 0012). Its root counts match the Quranic Arabic Corpus exactly, so it may derive from it (GPL v3); the permission request asks about this | committed (`core/quran/sources/SOURCES.md`) |
| Quran text (Hafs, Uthmani) for cards | King Fahd Glorious Quran Printing Complex, via [QUL](https://qul.tarteel.ai/) | No written licence found; permission request planned (ADR 0004) | to add (Phase 3) |
| KFGQPC V1 (1405H print) page layout and glyph codes | King Fahd Complex, via [QUL](https://qul.tarteel.ai/resources/mushaf-layout/15) | No written licence found; permission request planned (ADR 0004) | committed, with the Unicode words for Digital Khatt (`core/quran/sources/SOURCES.md`) |
| Digital Khatt V2 (Quran text on cards; Mushaf fallback) | Amine Anane, Tarteel ([QUL](https://qul.tarteel.ai/resources/font/247)) | SIL Open Font License 1.1 | bundled (ADR 0013) |
| QPC V1 page fonts (the exact 1405H Mushaf, ADR 0033) | [Quran Foundation](https://api-docs.quran.foundation/legal/developer-terms/) | Developer terms: downloaded at runtime, credited, never committed | in use: downloaded on first launch (Wi-Fi, or mobile data once allowed); credit in «مصادر النص والصوت» when Settings lands (ADR 0013, 0016) |
| Surah names in calligraphy (`sura_names`) | [Quran Foundation](https://api-docs.quran.foundation/legal/developer-terms/) | Developer terms: downloaded at runtime with the page fonts, credited, never committed | in use: the surah bands in the reader |
| Recitation audio and timings: علي جابر | [Quran Foundation](https://api-docs.quran.foundation/legal/developer-terms/) | Developer terms: streamed or downloaded on request, credited, not rehosted (ADR 0007, 0034) | in use |
| Ayah timings for علي جابر («Abdullah Ali Jabir (2)») | [QUL](https://qul.tarteel.ai/resources/recitation/404) | Licence "not yet confirmed" on QUL; confirmation requested by the owner (ADR 0025) | in use: served by the recitation function |
| IBM Plex Sans Arabic (UI font) | [IBM Plex](https://github.com/IBM/plex) via google/fonts | SIL Open Font License 1.1 | bundled (`core/designsystem/licenses/SOURCES.md`) |
| Lucide icons (1.82.0) | [lucide.dev](https://lucide.dev) | ISC | bundled as vectors (`core/designsystem/licenses/SOURCES.md`) |
| Astronomy Engine (moon, sun, planets) | [cosinekitty/astronomy](https://github.com/cosinekitty/astronomy), Kotlin source at commit `826e26f` | MIT (© Don Cross); vendored with three marked patches (ADR 0017) | vendored (`core/astronomy/.../SOURCE.md`) |
| USNO rise/set and moon-phase reference data (tests only) | US Naval Observatory, as published with Astronomy Engine | US government work; used only in tests | `core/astronomy/src/androidHostTest/resources/usno` |
| Design board preview fonts (`design/board/fonts`, `design/v10/board/fonts`): Amiri Quran, IBM Plex Sans Arabic | the design handoff v7 | SIL Open Font License 1.1; used only by the design board page, not shipped in the app | in `design/board` |
| City list (every place of 15,000 people or more, with Arabic names) | [GeoNames](https://www.geonames.org/) | CC BY 4.0 | bundled; sources in `core/astronomy/sources/geonames` |
| الضياء illustrations | the project's designer (`design/illustrations/`) | project-owned | in `design/` |
