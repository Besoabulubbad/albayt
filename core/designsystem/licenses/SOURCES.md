# Bundled fonts: sources and checksums

| File (`src/commonMain/composeResources/font/`) | Source | Licence | SHA-256 |
|---|---|---|---|
| `ibm_plex_sans_arabic_regular.ttf` | google/fonts `ofl/ibmplexsansarabic/IBMPlexSansArabic-Regular.ttf`, 2026-11-27 | SIL OFL 1.1 (`IBM-Plex-OFL.txt`) | `6f611412270a132bbac838da9259d4c68569b4175f3b3b8fa3fa36a30b56dab9` |
| `ibm_plex_sans_arabic_medium.ttf` | same, `IBMPlexSansArabic-Medium.ttf`, 2026-12-02 (same release: the Regular file fetched alongside has the checksum above) | SIL OFL 1.1 | `b8363ab9f733dfa4f8e96b8b2102c24b5cf4110fb96d1d3d9a9412f6fb49cf74` |
| `digital_khatt_v2.otf` | QUL font 247, `https://static-cdn.tarteel.ai/qul/fonts/dk/DigitalKhattV2.otf`, 2026-11-27 | SIL OFL 1.1 (`DigitalKhatt-OFL.txt`) | `0935c48269a57c9808e52dfae47864c189396452901c689977156036a72dd217` |

IBM Plex Sans Arabic is the UI font. Digital Khatt V2 is the Quran font for cards, the slider, the study panel and posts, and the Mushaf fallback (ADR 0013). The design uses only the weights 400 and 500 (`design/v10/tokens.json`, `type`), so SemiBold and Bold were removed (2026-12-02).

## Icons

`src/commonMain/composeResources/drawable/ic_*.xml`: 53 Lucide icons and the filled `bookmark-check`, converted from `lucide-static` **1.82.0** (npm, 2026-11-27) by `tooling/scripts/lucide_to_vector.py` (stroke 1.75, `design/v10/ICONS.md`). Licence: ISC (`Lucide-ISC.txt`). Re-run the script after a version bump; `AppIcon` lists every icon by meaning.

An icon is bundled while a screen uses it or `design/v10/ICONS.md` lists it. On 2026-12-24, when the files of design v8 left the tree, the 30 that met neither left with them: `bell-ring`, `bookmark-check` as an outline, `circle-check`, `circle-user`, `circle-x`, `compass`, `folder`, `gauge`, `grip-vertical`, `heart`, `image`, `list-start`, `maximize`, `minimize`, `monitor`, `moon`, `pencil`, `quote`, `refresh-cw`, `search-x`, `shield-check`, `sparkles`, `sun-moon`, `sunrise`, `sunset`, `user-round`, `users-round`, `video`, `volume-2`, `wifi-off`. One that is needed again is converted again from the same Lucide version.

`mic-off` joined on 2026-12-26, converted from the same package (`lucide-static` 1.82.0), for the mark on a person's circle that says a microphone is closed; converting the whole set again gave every other file back byte for byte.

`shield` joined the same day, from the same package, for the row «قواعد البيت» of حسابي and of «عن البيت» (A1, A8); it was converted by itself, with the script's own function.

`users` joined on the same day, from the same package and in the same way, for the row «الحسابات والأدوار» of «إدارة البيت» (O2); the same function gave `shield` back byte for byte from that package, which is how the source was checked. With it the bundled set is 55 Lucide icons and the filled `bookmark-check`.

`hand`, `square` and `ear` joined on the same day, from the same package and in the same way, for the live (design v10 L3a, W2d, M3): the hand that asks to join, the square that stops, the ear of who listens. The same function gave `users` back byte for byte from that package, which is how the source was checked. With them the bundled set was 58 Lucide icons and the filled `bookmark-check`.

`headphones` joined on 27 December 2026, from the same package (`lucide-static@1.82.0`), for the headset row of a reciter's check before a live (design v10 S2). Its path is the package's own, letter for letter. With it the bundled set was 59 Lucide icons and the filled `bookmark-check`.

`ban` joined on the same day, from the same package and in the same way, for «احجب» in a message's menu (design v10 L4e). The same function gave `flag` back byte for byte from that package, which is how the source was checked. With it the bundled set was 60 Lucide icons and the filled `bookmark-check`.

`pointer` joined on 28 December 2026, from the same package and in the same way, for a moderator's nudge to the reciter (design v10 M1, M2, S3c). The same function gave `ban` back byte for byte from that package, which is how the source was checked. With it the bundled set is 61 Lucide icons and the filled `bookmark-check`.

`thumbs-up` and `thumbs-down` joined on 30 December 2026, from the same package (`lucide-static@1.82.0`) and in the same way, for «أعجبني» at a message's end and «لم يعجبني» in its menu (ours; the board draws neither, `docs/design-requests.md`). `thumbs-up` is bundled a second time filled (`ic_thumbs_up_filled.xml`, by the script's `FILLED`, as `bookmark-check` is), for an «أعجبني» that is one's own. Converting the whole set again gave every other file back byte for byte. With them the bundled set was 62 Lucide icons and the two filled ones.

`reply` joined on the same day, from the same package and in the same way, for «ردّ» in a message's menu (ours; the board draws none, `docs/design-requests.md`). It is drawn for left-to-right and mirrored in Arabic, so that it turns back the way the words came from. Converting the whole set again gave every other file back byte for byte. With it the bundled set was 63 Lucide icons and the two filled ones.

`alarm-clock` and `volume-2` joined on 31 December 2026, from the same package (`lucide-static@1.82.0`) and in the same way, for «تلاوة اليوم» as the board draws it (design v10 T1, T4, T4b; `design/v10/ICONS.md`): a recitation that calls as an alarm, and the alarm's sound. Neither is mirrored for Arabic. Converting the whole set again gave every other file back byte for byte. With them the bundled set is 65 Lucide icons and the two filled ones.

`message-square-off` joined on the same day, from the same package and in the same way, for the row of a message's menu that stops a person's writing until the live ends (design v10 M6; `design/v10/ICONS.md`). Converting the whole set again gave `flag` and `volume-2` back byte for byte, which is how the source was checked. With it the bundled set was 66 Lucide icons and the two filled ones.

`wallpaper` joined on 1 January 2027, from the same package and in the same way, for the row «الخلفيات» of الإعدادات and the one of a widget's settings (design v10 A3b, G8; `design/v10/ICONS.md`). Converting the whole set again gave every other file back byte for byte. With it the bundled set was 67 Lucide icons and the two filled ones.

`chevrons-up-down`, `list-ordered`, `type` and `sprout` joined on the same day, from the same package and in the same way, for «دراسة» (design v10 Q3b, Q8, C1, C5, Q9; `design/v10/ICONS.md`): the ayahs around a place, «موضعًا موضعًا», a word a study gathers from, and «ادرس». `list-ordered` is drawn for left-to-right and mirrored in Arabic, so that the numbers stand at the line's start. Converting the whole set again gave every other file back byte for byte. With them the bundled set was 71 Lucide icons and the two filled ones.

`link-2` and `text-quote` joined on the same day, from the same package and in the same way, for the starts of «بحث متقدم» (design v10 Q7a; `design/v10/ICONS.md`): «كلمتان معًا» and «عبارة كما هي», which is mirrored in Arabic so that its bar stands at the start of the lines. The same function gave `type` back byte for byte from that package, which is how the source was checked. With them the bundled set was 73 Lucide icons and the two filled ones.

`pencil` and `history` joined on 2 January 2027, from the same package and in the same way, for a study (design v10 Q9, Q9d; `design/v10/ICONS.md`): its question changed, and the wordings a finding had. `text-quote` also stands for a finding, as that file says.

`arrow-left-right` and `equal-approximately` joined on the same day, in the same way, for «قارن كلمتين» and «الآيات المتشابهة» (design v10 Q1c, Q7a; `design/v10/ICONS.md`). Neither is mirrored for Arabic. Converting the whole set again from `lucide-static@1.82.0` gave every other file back byte for byte. With them the set the script converts is 76 Lucide icons, two of them also filled; the counts above are one short of it.

`ic_sun_dawn.xml`, `ic_sun_morning.xml` and `ic_sun_evening.xml` are not Lucide's: they are the designer's own marks for the three recitations (`design/v10/brand/svg/sun-dawn.svg`, `sun-morning.svg`, `sun-evening.svg`; `ICONS.md`, "Drawn for the app"), on the same 24 grid with the same stroke, converted by the same script (its `OWN` list). They are the app's, under the app's own licence, and are not mirrored.

## The profile pictures

36 pictures a person may choose one of (design v10 A1c, A1d), each in a light and a dark colouring, with their list: `design/v10/brand/avatars/light/*.svg`, `dark/*.svg` and `avatars.json`, in this repository. **Drawn for the app** by its designer and handed over with design v10 on 23 December 2026 (`design/v10/ICONS.md`, "Profile pictures": "Drawn for the app, not from Lucide"); they are the project's own work, under its own licence, and nobody else's terms apply, so `THIRD_PARTY.md` has no line for them. The set is the one without eyes or mouths (the owner, 26 December 2026).

**No copy is kept here.** The plugin `albayt.tokens` reads those files when the app is built and turns them into the shapes the design system draws (`PersonPictureCodegen` in `build-logic`; the result is under `build/` and is never committed). It refuses a file that holds anything the app does not draw, two colourings that are not one drawing, and a colour that is none of the six `avatar` tones of `design/v10/tokens.json`. A picture is changed in the design's folder, and the next build draws it.

| | |
|---|---|
| The files | 72 SVG, 36 for each look, on a 48 by 48 box; 44,654 bytes for the light set |
| What is drawn from them | 222 shapes over 36 discs: 133 paths, 62 circles, 26 ellipses and 1 polygon, 43 of them moved, or inside a group that is moved, turned or scaled |
| The number an account keeps | 1 to 36, the order of `avatars.json` on 2026-12-26; the table is in `docs/specs/screens/account.md`, and `PersonNumbersTest` holds it |
| The spoken names and the groups' names | `src/commonMain/composeResources/values/strings.xml`, copied from `avatars.json`; `PicturePickerTest` holds each to it |

## The moon's surface

`src/commonMain/composeResources/files/moon_surface.webp`: the moon's near side as its ground reflects light, 640 by 640, grey, north up, east on the right (as the moon is seen from the northern half of the world). 133,984 bytes. The moon is shaded from it wherever the app draws it (`component/MoonShade.kt`).

| | |
|---|---|
| Source | NASA's Scientific Visualization Studio, CGI Moon Kit (visualizer Ernie Wright, USRA; scientist Noah Petro, NASA/GSFC), `https://science.nasa.gov/svs/cgi-moon-kit` (`https://svs.gsfc.nasa.gov/4720` leads there): the colour map of 2019 at 2048 by 1024, adapted by NASA from the Lunar Reconnaissance Orbiter Camera's wide-angle mosaic. NASA's page says the map is made for the eye, not for science, which is how it is used here |
| The map as fetched, 2026-12-25 | `https://assets.science.nasa.gov/content/dam/science/cds/svs/a000000/a004700/a004720/lroc_color_poles_2k.tif`, 3,339,438 bytes, SHA-256 `13b797422e8c4b8607ff2b2623ac3a046a6da0132d567c2d272d92fad7052c4a` |
| Terms | A work of NASA, in the public domain; the kit's page sets no condition of its own. NASA is named as the source here, in `THIRD_PARTY.md` and in the app, as its media guidelines ask; the app does not say NASA endorses it |
| What was changed | The map covers the whole moon. It was made grey (the usual weights of red, green and blue: 0.299, 0.587, 0.114) and turned into the near side as it is seen from Earth: an orthographic picture whose middle is the point of the moon that faces Earth (0° north, 0° east), north up, the disc touching the square's sides, on black. Each pixel is the mean of 8 by 8 points of the disc inside it, each read between the map's four nearest pixels. The grey is stretched so that 67.00 is black and 186.46 white (below). Then it was written as WebP with `cwebp -lossless -near_lossless 60 -z 9` (libwebp 1.6.0), which moves no pixel by more than 2 of 255 |
| SHA-256 of `moon_surface.webp` | `f1d005f7b42ad027da14b93684db0994f62350e15264618d374e2591bf190b80` |
| SHA-256 of its 409,600 grey bytes as read back, row by row | `3cdc5d226b4d2f89b920a3ceca74f855c1c2ae81ce72400f8f62e1feb8b53d75` |

**The picture before this one** (in the app from 25 December 2026, for some hours) was made the same way from the kit's 1k map (`lroc_color_poles_1k.jpg`, 1024 by 512, SHA-256 `31bb931ea6e304a9b49cce579f173f78f949a16e4692d567b2c2fa0b1928a9b1`) at 512 by 512, 114,624 bytes, with one point read for each pixel. That map has 2.8 pixels to a degree where a picture of 512 needs 4.5 at its middle, so the picture was the map enlarged, and craters were smudges. The owner approved its look and asked for the sharper map (25 December 2026: "The improvement for the moon is cool you can do it").

**The look is the one approved.** The first picture's own making was found again from its map (the same steps give it back to within 2 of 255), and the new one takes its stretch from it: black at 67.00 and white at 186.46, the 2nd and 98th percentiles of the first picture's disc. The new projection's own percentiles are 67.37 and 185.85, so the stretch did not need to be made again. In the two pictures the disc's mean grey is 118.9 and 118.6 of 255; the 5th, 25th, 50th, 75th and 95th percentiles are 12, 53, 123, 176, 233 and 12, 52, 123, 176, 234; cut into sixteen bands of grey, no band holds more than 0.7% of the disc more or less than before. One thing moved: the first picture read its map half a map pixel off (0.18°, 0.8 of a pixel at its middle); this one reads the map by its pixels' middles.

**Why this size and this form** (measured 25 December 2026 on the Moon page's moon, 150 dp, at the densest screen, 600 pixels across, against the 2k map drawn straight at 600; a difference is in the 255 levels of a colour's part, on the lit side; "detail" is how far apart neighbouring pixels are, as a share of the straight drawing's):

| The surface kept as | In the app | Apart on average | At the 99th percentile | Detail kept |
|---|---|---|---|---|
| the first picture: 1k map, 512, without loss | 114,624 bytes | 3.2 | 14.4 | not comparable: much of it is the JPEG's own marks |
| 2k map, 512, without loss | 137,490 bytes | 1.0 | 5.6 | 75% |
| 2k map, 576, without loss | 170,502 bytes | 0.9 | 4.6 | 79% |
| 2k map, 640, without loss | 206,456 bytes | 0.7 | 3.9 | 82% |
| **2k map, 640, no pixel more than 2 of 255 off (taken)** | **133,984 bytes** | 0.8 | 3.9 | 82% |
| 2k map, 640, no pixel more than 1 off | 165,522 bytes | | | |
| 2k map, 768, without loss | 286,810 bytes | 0.5 | 2.8 | 86% |

- **640** is the size at which the picture holds what the 2k map gives at the disc's middle (the map has 5.7 pixels to a degree there; a picture of 652 has as many), and it is not smaller than the largest moon the app draws (600 pixels), so no screen draws the Moon page's moon from an enlarged picture. On most phones (3 pixels a dp, 450 across) it is 0.6 apart from the straight drawing on average, where 512 is 0.8.
- **2 of 255 in the surface is 0.7 of one level in the colour drawn** (the surface moves the lit colour by 0.372 of itself at most), so it can change a drawn pixel by one level of 255 at the very most. For that it is 72 KB smaller than the same picture without loss, and smaller than 512 without loss.
- A larger picture gives little more: the 2k map holds no more at the middle, and the app would make it smaller again for every screen.

`MoonPicturesTest` (Android) and `MoonSurfaceIosTest` (iPhone) read the file as the app does and hold what is read to the file: the sum of its pixels, where its seas and highlands are (north up, east on the right), and its mean.
