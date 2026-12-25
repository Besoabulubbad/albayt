# Bundled fonts: sources and checksums

| File (`src/commonMain/composeResources/font/`) | Source | Licence | SHA-256 |
|---|---|---|---|
| `ibm_plex_sans_arabic_regular.ttf` | google/fonts `ofl/ibmplexsansarabic/IBMPlexSansArabic-Regular.ttf`, 2026-11-27 | SIL OFL 1.1 (`IBM-Plex-OFL.txt`) | `6f611412270a132bbac838da9259d4c68569b4175f3b3b8fa3fa36a30b56dab9` |
| `ibm_plex_sans_arabic_medium.ttf` | same, `IBMPlexSansArabic-Medium.ttf`, 2026-12-02 (same release: the Regular file fetched alongside has the checksum above) | SIL OFL 1.1 | `b8363ab9f733dfa4f8e96b8b2102c24b5cf4110fb96d1d3d9a9412f6fb49cf74` |
| `digital_khatt_v2.otf` | QUL font 247, `https://static-cdn.tarteel.ai/qul/fonts/dk/DigitalKhattV2.otf`, 2026-11-27 | SIL OFL 1.1 (`DigitalKhatt-OFL.txt`) | `0935c48269a57c9808e52dfae47864c189396452901c689977156036a72dd217` |

IBM Plex Sans Arabic is the UI font. Digital Khatt V2 is the Quran font for cards, the slider, the study panel and posts, and the Mushaf fallback (ADR 0013). The design uses only the weights 400 and 500 (`design/v10/tokens.json`, `type`), so SemiBold and Bold were removed (2026-12-02).

## Icons

`src/commonMain/composeResources/drawable/ic_*.xml`: 51 Lucide icons and the filled `bookmark-check`, converted from `lucide-static` **1.82.0** (npm, 2026-11-27) by `tooling/scripts/lucide_to_vector.py` (stroke 1.75, `design/v10/ICONS.md`). Licence: ISC (`Lucide-ISC.txt`). Re-run the script after a version bump; `AppIcon` lists every icon by meaning.

An icon is bundled while a screen uses it or `design/v10/ICONS.md` lists it. On 2026-12-24, when the files of design v8 left the tree, the 30 that met neither left with them: `bell-ring`, `bookmark-check` as an outline, `circle-check`, `circle-user`, `circle-x`, `compass`, `folder`, `gauge`, `grip-vertical`, `heart`, `image`, `list-start`, `maximize`, `minimize`, `monitor`, `moon`, `pencil`, `quote`, `refresh-cw`, `search-x`, `shield-check`, `sparkles`, `sun-moon`, `sunrise`, `sunset`, `user-round`, `users-round`, `video`, `volume-2`, `wifi-off`. One that is needed again is converted again from the same Lucide version.

## The moon's surface

`src/commonMain/composeResources/files/moon_surface.webp`: the moon's near side as its ground reflects light, 512 by 512, grey, north up, east on the right (as the moon is seen from the northern half of the world). 114,624 bytes. The moon is shaded from it wherever the app draws it (`component/MoonShade.kt`).

| | |
|---|---|
| Source | NASA's Scientific Visualization Studio, CGI Moon Kit (visualizer Ernie Wright, USRA; scientist Noah Petro, NASA/GSFC), `https://science.nasa.gov/svs/cgi-moon-kit` (`https://svs.gsfc.nasa.gov/4720` leads there): the colour map of 2019, `lroc_color_poles_1k.jpg` (1024 by 512), adapted by NASA from the Lunar Reconnaissance Orbiter Camera's wide-angle mosaic. Fetched 2026-12-25. NASA's page says the map is made for the eye, not for science, which is how it is used here |
| SHA-256 of the map as fetched | `31bb931ea6e304a9b49cce579f173f78f949a16e4692d567b2c2fa0b1928a9b1` |
| Terms | A work of NASA, in the public domain; the kit's page sets no condition of its own. NASA is named as the source here, in `THIRD_PARTY.md` and in the app, as its media guidelines ask; the app does not say NASA endorses it |
| What was changed | The map covers the whole moon. It was turned into the near side as it is seen from Earth (the picture's middle is the point of the moon that faces Earth; north is up), made grey, and written at 512 by 512 on black, 25 December 2026. That picture is kept without loss: the WebP holds its 262,144 pixels bit for bit |
| SHA-256 of `moon_surface.webp` | `1b4cfe43dbcc37daef68e162806c1c5b59ddcfd5b38a04ce2c51621d9b3631c0` |
| SHA-256 of its 262,144 grey bytes, row by row | `4ab461661432fa14dc48242871f3d5e1b949200cfdc0e9db13b3fb54cda0df03` |

**Why this size and this form** (measured 25 December 2026, on the Moon page's moon, 150 dp, at the densest screen, 600 pixels across; a difference is in the 255 levels of a colour's part, on the lit side):

| The surface kept as | In the app | Against the 512 picture |
|---|---|---|
| 512, WebP without loss (taken) | 114,624 bytes | the same pixels |
| 512, PNG (as it was made) | 145,206 bytes | the same pixels |
| 384, without loss | about 40 KB less | 1.2 on average, 6 at the 99th percentile, 22 at most: crater rims lose contrast |
| 256, without loss | about 80 KB less | 1.8 on average, 9 at the 99th percentile, 28 at most |

The map it was made from has 2.8 pixels to a degree, and the 512 picture needs 4.5 at its middle: there the picture is the map enlarged about 1.6 times, and holds no more than the map does. NASA's kit has the same map at 2048 by 1024 and larger; a picture made from one of those would be sharper on the Moon page at dense screens, at the same size in the app.

`MoonPicturesTest` (Android) and `MoonSurfaceIosTest` (iPhone) read the file as the app does and hold it to the given picture: the sum of its pixels, where its seas and highlands are (north up, east on the right), and its mean.
