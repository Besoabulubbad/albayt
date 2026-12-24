# The Moon pages: a map of what each page needs

**What this page is.** A reading of design v10's Moon pages (H4 to H10, the city H4b, the reminders H4c) against the engine and the design system, made on 24 December 2026 to plan the Moon page of [the plan](../plan.md), stage 1. For each page: what it shows, every number it needs and where the engine gives it, the components it has and lacks, and what the design leaves open. Then a proposed cut into versions ([the working rhythm](../guides/working-rhythm.md)), what is not proven, and the questions that are still open. It was written by the agent that added the engine's missing parts, and then read by engineering.

**All eight versions of the cut below are built,** in four releases on 24 December 2026; the last brought where the moon is now (H7), with the compass corrected to true north on Android by the platform's own model, and the reminders (H4c) with the crescent's switch and the moments' bells (ADR 0045). It settled what was left of questions 11 and 12, and 15 (true north on Android; the iPhone's own heading). The first three: tonight and the city (H4, H4b) with the head naming the month; then the month (H5), the next crescent (H6) and the notable moments (H10) together, by the owner's word that a release should hold more; then the moon with the sun (H8) and why it changes (H9) together. That third release settled questions 2, 3, 4, 5, 13 and 14, and what was left of 11 and 12 for these pages; what it decided is in [screens.md](screens.md) and under "Decided, not asked" in [design-requests.md](../design-requests.md). The crescent's switch and the moments' bells wait for the reminders. Of the open questions below this second release settled 6, 7, 8 (as H4 does), 10 (seconds are dropped, not rounded) and 18, and part of 1 (a month has as many nights as the rule gives, and its bar says how many). What it decided is in [screens.md](screens.md) ("The Moon page, tonight, and the city") and under "Decided, not asked" in [design-requests.md](../design-requests.md); of the open questions below it settled 9, 10, 16 and 17, and part of 11 and 12. `:feature:moon` now exists, `SkyRepository` passes the moon's position and its path, and the city is kept through `CityChoice`.

**How to use it.** It is a working paper, not a decision. The plan, the ADRs, [screens.md](screens.md) and [design-requests.md](../design-requests.md) win wherever they differ from it. Each open question is settled in its own document, in the version that needs it. When the Moon page is built, this page is deleted.

"New" below means the engine gained it with this page (`core/astronomy/README.md` says how each is proven); "missing" means it is still missing.

## The pages

Common to all pages: no `feature:moon` module exists (`MoonKey` leads to a placeholder). "Always dark" can be done with `AppTheme(mode = ThemeMode.Dark)`. `FixedColors.moonLit/moonDark/moonSun/moonSummerSun` exist. `SkyRepository` (core:data) and the use cases pass none of the new functions yet.

**H4, tonight.** The moon at its phase, «الليلة ١٥ من رجب», phase word, lit part, distance; where the moon is now with «دلّني»; rise, highest, set; five doors each with a line; the city; the bell.
- Lit part, growing or not, phase, distance: `Sky.moon` (existing).
- Night number: `Sky.lunarNight().number` (existing). Month's name: new, `LunarNight.month` (`HijriMonth`).
- Now: `Sky.moonPosition` (existing). Direction in eight names: new, `CompassPoint.ofEight` (the model had sixteen). Below the horizon, the next rise: `Sky.moonPath().rise` (existing).
- Rise, highest, set with directions: `Sky.moonPath` (existing).
- Door lines: moonrise against sunset: new, `SunAndStars.nightRises(...).afterSunsetMinutes`; month name and length: `Sky.lunarMonth()` with new `.month`; next crescent's evening: new, `LunarMonth.ends` or `Sky.nextCrescent`; nearest moment: `NotableMoments.between` (existing).
- Missing outside the engine: the stored city (`PreferencesRepository` only mentions it).
- Components: exist `TopBar` with an action, `MoonPhase`, `Card`, `Chip`, `RowList`/`ListRow` (icon, subtitle, chevron); icons `Reminders`, `Direction`, `Location`, `Info` exist, and sun, calendar, eye, clock, target of ICONS.md need confirming in `AppIcon`. New: the three-column rise/highest/set card.
- Open: what the head and H4 show without a city (requests round 4, point 3, unanswered); which passage the card shows by day; the «القمر والشمس» line at phases other than full; words for the eight phases (COPY has «بدر» only); no copy for a moon or sun that does not rise or set; whether a door shows before its page is built.

**H4b, the city.** A sheet: «استخدم موقعي التقريبي», a search, a list.
- `LocationProvider.currentApproximate` (core:platform, existing) then `CityDirectory.nearest`; `CityDirectory.search`; name and country on `City` (all existing).
- Missing: storing the choice; any rule for the list before typing (an empty query returns nothing).
- Components: `ModalSheet`, `ListRow`, `SearchField` exist.
- Open: the list before typing; times in the city's zone or the phone's; the refused-permission state.

**H4c, reminders.** Three switches, off until turned on.
- First night with moonset and lag: new, `Sky.nextCrescent().first`. Full moon's night and its moonrise: new, `LunarMonth.fullMoon`, `LunarMonth.nightAt`, `Sky.nightMoon`. Eclipses: `NotableMoments.between` (existing), new `nextEclipses`.
- Missing outside the engine: scheduling a notification at a moment on both platforms, the channel «القمر».
- Components: `ModalSheet`, `ListRow` with `RowTrailing.Toggle` exist.
- Open: which night is the full moon's when it falls by day; the eclipse text for kinds other than a partial solar one.

**H5, the month.** Every night with its moon, tonight ringed, five named nights, a card for the tapped night, arrows to other months.
- Nights and lit part: `Sky.lunarMonth` (existing). Which side is lit: new, `MonthNight.phaseAngle`. Name: new. Named nights: new, `firstQuarter`, `fullMoon`, `lastQuarter`, `nextConjunction` placed by `nightAt` (gives 1, 8, 15, 22, 30 for the board's month). A night's rise and set in its dark hours, or none: new, `Sky.nightMoon`. Other months: `lunarMonth` asked 12 hours past `ends`.
- Components: `MoonPhase` (has `southernSky`), `Card` exist. New: the grid cell with ring and label; a top bar with title, sub-line and two arrows.
- Open and contradicted: the caption and H9 say «٢٩ أو ٣٠ ليلة»; by the rule that fails away from the equator (see 4). Which night is «المحاق» when the conjunction is not in the last night; no copy for a moon that does not set.

**H6, the next crescent.** The western horizon at sunset to scale, six facts, a line about seeing it, the evening before and after, a switch.
- All new, from `Sky.nextCrescent`: sunset and its direction, moonset, lag (negative when the moon sets first), height, place beside the sunset point (negative is left), lit part, age, the tilt of the lit edge. Nights until it: from `lunarMonth` and `lunarNight` (existing).
- Components: `ListRow` with `RowTrailing.Value` may serve the fact rows. New: the horizon drawing.
- Open: «مضيء» from the earth's centre (as built, as H4) or from the city; they differ in the shown digit (Mecca, 9 Dec 2026: 0.44% and 0.40%). No copy for a crescent to the right of the sunset point. The drawing's scale stops at 10° and the evening after is at 15°.

**H7, where it is now.** A compass that turns with the phone, and the height in words and degrees.
- `Sky.moonPosition`, `Sky.moonPath` (existing), `CompassPoint.ofEight` (new).
- Missing: the phone's compass on both platforms (no sensor code in the repository); the correction from magnetic to true north.
- New components: the compass ring, the height dial.
- Open: sentences for other heights (one is drafted).

**H8, with the sun.** A day's line of when each is up; the sky from above with both paths and the summer sun's; numbers side by side; delay bars for this week and the autumn full moon's.
- Day line: new, `SunAndStars.sunUp`, `moonUp`. Paths: `Sky.moonPath` (existing), new `sunPath`, `summerSunPath`, each with rise, set, highest, rise angle and points. Bars: new, `nightRises` (seven nights, the night itself third, as the board), and `NotableMoments.nextHarvestFullMoon`. "Stays all night": `nightMoon` against its `darkEnds`.
- New components: the day line, the sky from above, compare rows, delay bars.
- Open: which noon starts the line in the afternoon; which night anchors the autumn week (the board draws 14 to 20, the full moon is in night 15; the engine reproduces the board's numbers when asked around night 16); what counts as "near sunset" for «٣ ليالٍ متتالية»; a night with no moon in a week; the caption when a week crosses two months; the winter sentence names directions that are wrong in the southern half.

**H9, why it changes.** The moon on its circle from above; the road among the stars; four facts.
- Angle from the sun: `MoonState.phaseAngle` (existing). Road: new, `SunAndStars.road`: thirteen stretches with borders, nine stars, the sun and the moon, the nearest star and its angle. Tonight's delay: `nightRises`.
- New components: the orbit drawing, the road strip.
- Open: the moon is in none of the thirteen groups on 4.1% of days (Cetus, Sextans, Orion, Auriga) and in a neighbour of its stretch on 6.5%. Only «قرن الثور» has a name; I identified the nine stars from the board's dots (Alcyone, Aldebaran, Elnath, Alhena, Castor, Pollux, Regulus, Spica, Antares). No sentence for a gibbous moon. «١٣°» reads as fixed; the board's night is 15°.

**H10, notable moments.** The coming twelve months in order, and always the next eclipse of each kind; a bell per row.
- `NotableMoments.between` (existing). New: `nextEclipses`; the moon's height at an eclipse's start, peak and end for «والقمر يغرب».
- Missing outside the engine: a reminder per moment.
- Components: `ListRow` with `RowTrailing.Action` exists; a third line is new.
- Contradicted: `docs/specs/screens.md` §2 lists «ليلة المحاق» and «ليلة الهلال»; the board lists neither; the answers file says "as screens.md lists them". Open: the rule for «والقمر يغرب» (on the board's eclipse the moon sets 4 minutes after the partial phase ends).

## A proposed cut into versions

1. Tonight and the city: H4, H4b, the head names the month. Engine: `moon`, `lunarNight` with `month`, `moonPosition`, `moonPath`, `lunarMonth`, `ofEight`, `CityDirectory`.
2. The month: H5. `lunarMonth` with its moments and `nightAt`, `nightMoon`.
3. The next crescent: H6 with its switch, which brings the scheduling of one notification and the channel. `nextCrescent`.
4. Reminders: H4c, the bell on H4, the row in الإعدادات. `lunarMonth.fullMoon`, `nightMoon`, `nextEclipses`.
5. Where it is now: H7. `moonPosition`, `moonPath`; the compass on both platforms.
6. With the sun: H8. `sunUp`, `moonUp`, `sunPath`, `summerSunPath`, `nightRises`, `nextHarvestFullMoon`.
7. Why it changes: H9. `road`, `phaseAngle`, `nightRises`.
8. Notable moments: H10 with its bells. `between`, `nextEclipses`.

## Not proven, or not done

- **iPhone:** not built or run. The spot check ran only on the Android host.
- **Not run:** `check`, `buildHealth`, the app's Koin graph test, and any module beyond the two compiled above.
- **The moon's rise angle** is still held only by the earlier test, against the engine's own declination, to 2°.
- **Next eclipse of the sun** is proven only from January 2027 at four places and for Sydney's of July 2028.
- **`nightRises` at Tromsø** is not compared with tables; only that it is empty in midsummer.
- **One corner of the sky** (about 1° across, near 16h20m, −19°) is the Scorpion's in the published table the engine follows (Roman 1987) and Ophiuchus's in Horizons. I could not reach the IAU's own list. The moon was there on 2 of 6,663 days.
- **Month lengths by the existing rule.** Over 247 months from 2020: 29 or 30 nights only at Jakarta, Mecca, Amman, Sydney, Istanbul; Toronto one month of 31; Paris two; London six; Berlin eight and two of 28; Moscow eleven and three of 28; Stockholm 28 to 33 nights and no answer 17 times. Horizons confirms the cause (London, 1 September 2027: moonset 18:45, sunset 18:48). I did not change the rule.
- **A planet meeting's moment** is on a ten-minute grid (board 9:51, engine 9:49). Not changed.
- **Not built:** the correction from magnetic to true north; it needs a geomagnetic model, which is a new data asset.
- **The Yale catalogue's terms** are not verified; the in-app sources page is not updated.
- **Documents that disagree:** «٢٩ أو ٣٠ ليلة» against the rule; `screens.md` §2 against H10's board; `screens.md` §2 still says «لا نعرف» without a city where v10 says «اختر مدينتك…»; the answers file, ADR 0042 and the plan list the nightly delay as missing though `riseDelays` existed; the board rounds 12:25 and drops seconds for 11:41, 6:43 and 4:28.

## Open questions

1. Above about 43° of latitude the rule gives months of 28 and 31 nights, and near 59° sometimes none: does the rule stay, and what do H5 and H9 say?
2. When the moon is in none of the thirteen groups, or in a neighbour of its stretch, which group does H9 name?
3. What are the Arabic names of the other eight stars, and are those nine the intended ones?
4. Which night anchors the autumn week on H8: the night the full moon falls in, or the evening of its date as the board's 14 to 20 implies?
5. What counts as rising "near sunset" for «٣ ليالٍ متتالية»?
6. Does H10 list each month's «ليلة المحاق» and «ليلة الهلال»?
7. When does H10 say «والقمر يغرب»?
8. Is «مضيء» on H6 from the earth's centre or from the city?
9. The moon's distance is good to about 50 km: is it still shown to the kilometre?
10. Is a time rounded to the nearest minute or are its seconds dropped?
11. What do H4, H5 and H8 say where the moon or the sun does not rise or set?
12. What does H4's «القمر والشمس» line say at phases other than full, and what are the words for the eight phases?
13. What does H9 say of a gibbous moon, and is «١٣°» fixed?
14. Which noon starts H8's day line in the afternoon before sunset?
15. Does the arrow on H7 point to true north, and by what means on an iPhone without location?
16. What does the city sheet list before a search, and are times shown in the city's zone?
17. Until a door's page is built, does H4 show its row?
18. Does the next crescent ship with its own reminder (version 3 above), or do reminders come first?
