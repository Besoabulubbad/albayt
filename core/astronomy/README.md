# `:core:astronomy`

The moon and the sun, computed on the device: the lunar-night rule, the paths across the sky, the next crescent, the road among the stars, the notable moments, and the offline city list. Nothing here knows about screens, strings or the network: it returns numbers and typed values, and the screens give them words.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md). The maths is Astronomy Engine, vendored ([SOURCE.md](src/commonMain/kotlin/io/github/cosinekitty/astronomy/SOURCE.md), ADR 0017). The result types live in `:core:model` (`Sky.kt`), because features may not depend on this module.

## What it gives, by page of the Moon (design v10, H4 to H10)

| Page | What it needs | Where |
|---|---|---|
| The head of the main page, H4 | The phase, the lit part, the distance | `Sky.moon` |
| | «الليلة ١٥ من رجب»: the night and the month's name | `Sky.lunarNight` → `LunarNight.number`, `.month` (`HijriMonth`) |
| | Where the moon is now, as one of eight directions | `Sky.moonPosition`, `CompassPoint.ofEight` |
| | Rise, highest point and set of tonight's passage | `Sky.moonPath` |
| H5, the month | Every night with its moon, the month's name and length | `Sky.lunarMonth` → `LunarMonth.nights`, `.month`; `MonthNight.phaseAngle` says which side is lit |
| | The five named nights | `LunarMonth.firstQuarter`, `.fullMoon`, `.lastQuarter`, `.nextConjunction`, each placed by `LunarMonth.nightAt`; night 1 is the crescent's |
| | A night's card: the moon seen in its dark hours, or none | `Sky.nightMoon` |
| H6, the next crescent | The first night with the evening before and after: sunset and its direction, moonset, how long the moon stays, its height and its place beside the sunset point, the lit part, its age, the way its lit edge faces | `Sky.nextCrescent` → `NextCrescent`, `CrescentEvening` |
| H7, where it is now | Direction and height; the next rise when it is down | `Sky.moonPosition`, `Sky.moonPath` |
| H8, with the sun | The line of a day: when each is up | `SunAndStars.sunUp`, `.moonUp` |
| | The sky from above: both paths, and the summer sun's | `Sky.moonPath`, `SunAndStars.sunPath`, `.summerSunPath` (each with its rise angle) |
| | The nightly delay, tonight's week and the autumn full moon's | `SunAndStars.nightRises`, around now or around `NotableMoments.nextHarvestFullMoon` |
| H9, why it changes | The angle between the moon and the sun | `MoonState.phaseAngle` |
| | The road among the stars: its thirteen stretches, nine bright stars, where the sun and the moon are, the star nearest the moon | `SunAndStars.road` → `Road` |
| H10, notable moments | The coming twelve months | `NotableMoments.between` |
| | The next eclipse of each kind, however far | `NotableMoments.nextEclipses` |
| | A moon that sets as it is eclipsed | `NotableMoment.LunarEclipse.moonAtBegin`, `.moonAtPeak`, `.moonAtEnd` |
| H4b, the city | Search, the nearest city, a city by its id | `CityDirectory` |

## Rules worth knowing before using it

- **A night begins at sunset,** and night 1 is the first evening after the conjunction on which the moon sets after the sun at the place (`LunarRule`). Where the sun does not set, the rule cannot apply and the functions that need it return null or an empty list.
- **A month's name** is counted in whole lunations from a known conjunction (`HijriMonth.of`), so it needs no table and no network. It is the name of the lunation, whatever evening the month begins on.
- **A month is not always 29 or 30 nights by this rule.** At the places tried up to 41° of latitude it was, over 247 months from 2020 (Jakarta, Mecca, Amman, Sydney, Istanbul). Farther from the equator the moon can set before the sun on the evening after a conjunction too: in the same months Toronto had one month of 31 nights, Paris two, London six, Berlin eight with two of 28, and at Stockholm months ran from 28 to 33 nights and the rule gave no answer 17 times. This is the rule's own behaviour, confirmed against JPL Horizons (London, 1 September 2027: moonset 18:45, sunset 18:48), and it is a question for the owner.
- **A path is one passage,** from a rise to the set after it, whatever the clock says: a full moon's path crosses midnight. Where a body stays up for days its path is one day's turn with no rise or set; where it stays down the path is empty (`SkyPath`).
- **A body is up from its rise to its set,** as those times are themselves counted (the upper edge, with refraction), not by the height of its centre.
- **A road position has two answers.** `stretch` is the part of the road the body stands over, by its longitude: that is where H9's strip draws it, and it is always one of the thirteen. `group` is the star group whose borders hold the body itself. For the sun they are the same. For the moon they differ on about one night in ten: in 19 years of daily samples it was in a neighbour of its stretch on 6.5% of days, and in none of the thirteen on 4.1% (Cetus, Sextans, Orion, Auriga).
- **Geocentric unless a place is given.** The lit part, the distance and the road are as from the earth's centre, as almanacs give them. Heights, directions, rises and sets are from the place. The angle to the nearest star takes a place and is then from it; the two differ by up to a degree.
- **The moon's distance is good to about 50 km,** not to the kilometre: Astronomy Engine's moon is a shortened theory.

## How it is proven

Every quantity is held to a published source, never to the engine's own output. The reference files are in `src/androidHostTest/resources`, each with its source and the exact request at its top; the full suites run on the JVM, and a spot check of each function runs on Android and iOS alike (`MoonPagesSpotCheckTest`, `MoonPageSpotCheckTest`, `EngineSpotCheckTest`).

| What | Against | Checked | Worst error |
|---|---|---|---|
| Sun and moon rise and set | US Naval Observatory | 5,909 events at 15 places | 1.18 min |
| Moon quarters | US Naval Observatory | 1,534 since 1800 | 1.38 min |
| The month's name | Umm al-Qura, as the Java runtime carries it | every month from 1900 to 2076 | none differs |
| Where the moon stands | JPL Horizons, five places | 1,038 positions | 0.001° (0.003° near the horizon) |
| Points of the sun's and the moon's paths | JPL Horizons | 2,596 points of 42 paths | 0.004° (0.036° near the horizon) |
| A path's rise, highest point and set | JPL Horizons | 735 passages | 1.0 min, 0.23° of direction, 0.006° of height |
| The sun's rise angle | Meeus's formula, with Horizons' declination | 282 days at four places | 0.14° |
| The hours each is up | JPL Horizons | 797 days at five places | 1.0 min |
| Above the polar circle | JPL Horizons, Tromsø | midnight sun, midwinter, a moon up for a week | 0.001° |
| The moon of a night | US Naval Observatory and JPL Horizons | 648 nights at six places | 1.0 min |
| The nightly delay and the gap to sunset | the same | 822 nights at five places | 0.98 min |
| The next crescent | JPL Horizons | 14 first nights, 41 evenings, four places | 1.0 min; height 0.003°; lit 0.009 of a percent; tilt 0.02° |
| A month's quarters and full moon | JPL Horizons and the US Naval Observatory | 34 months | 1.3 min |
| The road: sun and moon along it | JPL Horizons | 3,169 moments over 13 months | 0.0004° and 0.0015° |
| The star group of each | JPL Horizons | the same, and 6,663 days over 19 years | none wrong; 2 days in one corner the sources dispute |
| The road's thirteen borders | JPL Horizons' sun | 13 | 0.006° |
| The nine stars' places | Yale Bright Star Catalogue, by Meeus's precession | 9 at three dates | 0.0044° |
| The star nearest the moon | JPL Horizons and the catalogue | 4,660 moments | 0.007°; none wrong |
| The lit part, the angle from the sun | JPL Horizons; Meeus, example 48.a | 3,169 moments | 0.006 of a percent; 0.005° |
| The moon's distance | JPL Horizons | 3,169 moments | 53 km |
| Eclipses of the moon | NASA's catalogue 2001 to 2100 | 143, and the next one from 567 starts | 1.5 min |
| The moon's height through an eclipse | JPL Horizons | three eclipses at three places | 0.001° |
| Eclipses of the sun | eclipsewise contacts; JPL Horizons' disks at every new moon of 2027 | 6, and 13 new moons at four places | 0.6 min; 0.13 of a percent covered |
| The autumn full moon | US Naval Observatory; JPL Horizons | seven years; 2027 at four places | 1.5 min |
| The moon near a planet | a brute-force scan (a second method, not a published table) | 28 meetings | 0.001° |

One thing is not settled: a corner of the sky about one degree across (right ascension 16h16m to 16h22.5m, declination −19°15′ to −18°15′, in the coordinates of 1875) belongs to the Scorpion in the published table of borders the engine follows (Roman 1987) and to Ophiuchus in JPL Horizons. The moon is there for a few hours on rare nights.

```bash
./gradlew :core:astronomy:testAndroidHostTest :core:astronomy:detekt
```

## Refreshing the reference tables

The Horizons files were fetched on 24 December 2026 from `https://ssd.jpl.nasa.gov/api/horizons.api` with the parameters written at the top of each file (the body, the place as `SITE_COORD`, the quantities, the step). A request holds a place's coordinates and dates, nothing else. The tables cover December 2026 to January 2028, and the moon's star group from 2020 to 2039; the engine does not read them, so they never go out of date for the app, only for the dates the tests ask about.

The nine stars of the road are in `StarRoad.kt` by their lines in the Yale Bright Star Catalogue (5th edition); the same nine lines, unchanged, are in `src/androidHostTest/resources/yale` and the test reads the positions from them by the catalogue's own layout.
