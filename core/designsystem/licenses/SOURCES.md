# Bundled fonts: sources and checksums

| File (`src/commonMain/composeResources/font/`) | Source | Licence | SHA-256 |
|---|---|---|---|
| `ibm_plex_sans_arabic_regular.ttf` | google/fonts `ofl/ibmplexsansarabic/IBMPlexSansArabic-Regular.ttf`, 2026-11-27 | SIL OFL 1.1 (`IBM-Plex-OFL.txt`) | `6f611412270a132bbac838da9259d4c68569b4175f3b3b8fa3fa36a30b56dab9` |
| `ibm_plex_sans_arabic_medium.ttf` | same, `IBMPlexSansArabic-Medium.ttf`, 2026-12-02 (same release: the Regular file fetched alongside has the checksum above) | SIL OFL 1.1 | `b8363ab9f733dfa4f8e96b8b2102c24b5cf4110fb96d1d3d9a9412f6fb49cf74` |
| `digital_khatt_v2.otf` | QUL font 247, `https://static-cdn.tarteel.ai/qul/fonts/dk/DigitalKhattV2.otf`, 2026-11-27 | SIL OFL 1.1 (`DigitalKhatt-OFL.txt`) | `0935c48269a57c9808e52dfae47864c189396452901c689977156036a72dd217` |

IBM Plex Sans Arabic is the UI font (DESIGN §3). Digital Khatt V2 is the Quran font for cards, the slider, the study panel and posts, and the Mushaf fallback (ADR 0013). Design v8 uses only the weights 400 and 500 (`design/tokens.json` `type`), so SemiBold and Bold were removed (2026-12-02).

## Icons

`src/commonMain/composeResources/drawable/ic_*.xml`: 79 Lucide icons and the filled `bookmark-check` (design v8 ICONS.md added 10 and retired `chevron-right`, `ellipsis-vertical` and `wheat`, 2026-12-02; design v10's main page added `lock` and `user` and retired `door-open`, 2026-12-23; its Moon pages added `target`, `calendar`, `eye` and `chevron-right`, 2026-12-24), converted from `lucide-static` **1.82.0** (npm, 2026-11-27) by `tooling/scripts/lucide_to_vector.py` (stroke 1.75, DESIGN §7). Licence: ISC (`Lucide-ISC.txt`). Re-run the script after a version bump; `AppIcon` lists every icon by meaning.
