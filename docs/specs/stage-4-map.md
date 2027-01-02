# Stage 4, ذِكر and the radio: a map of what is built and what is left

**What this page is.** A reading of the tree as it stood on 24 December 2026 (commit `0c388526`), made to plan stage 4 of [the plan](../plan.md): every board frame of ذِكر and the radio against today's code, the design-system pieces they need, where the documents leave something open or disagree, and a proposed cut into small versions ([the working rhythm](../guides/working-rhythm.md)). It was written by an agent that changed, built and ran nothing.

**How to use it.** It is a working paper, not a decision. The plan, the ADRs, [screens.md](screens.md) and [design-requests.md](../design-requests.md) win wherever they differ from it. Each open point in part 3 is settled in its own document, in the version that needs it, and is struck here when it is. When stage 4 ends, this page is deleted.

**Checked by engineering so far:**

- Version 1 of the proposed cut, the schedule as plain code, is built (24 December 2026): `RadioSchedule` in `core/audio`, with its tests (`RadioScheduleTest`, over made-up tables and moments; `RadioRealTableTest`, over the reciter's timings). The table of lengths and the moment a loop began are given to it; it chooses neither, so open points 7 and 8 stay open. Counted again for point 7: the last ayah's end of the 114 surahs adds up to 91,497,314 ms, which is 25 hours, 24 minutes and 57.314 seconds; without what comes before each first ayah (point 8) it is 90,600,888 ms, 25 hours, 10 minutes and 0.888 seconds. Open point 6 is settled and struck. The last part of this page, "Any test of the radio", describes the tree before it.
- Version 4, the dial and the page's cards in the design system, is built (24 December 2026), as looks only: every state is given to a component and none decides one. New in `core/designsystem`: `Dial` (R1's, the widget's and the card's size; stopped, playing, loading, off), `RadioHead` (the middle of R1), `CardPair` with `StationCard` and `SoonCard` (the two cards of W2c, W2b and E3), `OptionBox` with `OnAirBars` (R2), `OnAirDot` (the dot by itself), `SystemLine` (E3's line under the top bar), `NoticeCard` (E3's card with one button), and the name `DailyReading` on the sun's drawing. `OnAirPill` moved from `MainPage.kt` into `OnAir.kt`, beside the dot it now draws. The rows of those pieces in part 2 describe the tree before it. Where the board draws the dial two ways or leaves a state undrawn, what was taken is in [design-requests.md](../design-requests.md), "Decided, not asked"; open points 22, 23 and 24 stay open, and the first cut follows the board's drawing. R3's four segments were drawn at 320 dp and at 200% from the pieces that exist (the picture `radioSettings`). Left for the versions that need them: the section head with the pill at its end and the icon `users` (the live's part, stage 5); the icon `square` (point 22, and frames of stage 5); the reciter's strip (S0, stage 5); the dock's and the round play button's form for the radio (version 8). A surah named inside the card's line or R1's lines is given as words, which is ADR 0050's rule for a name inside a line ("stays in ordinary letters, in every form").
- Version 2, a station played from a given moment, is built (25 December 2026): `RadioPlayer` in `core/audio`, beside `RecitationPlayer` and over the same `RecitationSource` and `AudioEngine`, with `RadioState` in `core/model` and the seam `RadioStations`, which gives a station its table and the start of its loop. Nothing fills the seam and the player is in no Koin module, so nothing in the app reaches it; version 6 fills it. What the player does is in [screens.md](screens.md), "The radio: what its player does". What changes on this page:
  - **R1's row.** Of its "Missing", a schedule and a player state for "a station on air" now exist. Still missing: a time that is not the phone's own (the player reads the clock it is given, and version 6 gives it the right one), and the dial's wiring.
  - **The table has two columns.** For each surah: where its time on air begins in its file, and how long it lasts. Points 7 and 8 stay open; they are now the two columns, to be filled by whoever answers them. A place on air is never worked out from a phone's own record of a surah, which is one answer to point 15: the table is one thing for everyone.
  - **Point 10** has a number of ours until the owner gives one: a phone more than 2 seconds from the air joins the present again, once; within 2 seconds it is left alone. Nothing is measured on real sound.
  - **Point 11:** the next surah is joined where the air is by the time its file is open, so no change leaves a phone later than the one before. The gap is not hidden: `AudioEngine` holds one file. The source's answer is asked for half a minute ahead. What that gap costs with the real timings is in screens.md.
  - **Point 12:** until it is decided, a pause from outside is a stop and nothing returns by itself. How a call reaches the player (as a pause, or as sound that stops and comes back) was not checked on a phone; sound that comes back more than 2 seconds behind the air joins the present.
  - **Point 15, the first half:** downloaded surahs are used first, since `DeviceFirstRecitationSource` is the source the radio is given.
  - **Under "What the stage's exit asks for":** "Any test of the radio" now exists for the schedule and the player (`RadioPlayerTest`, `RadioRealStationTest`); the rest of that list stands.
- Version 3, one sound, is built (25 December 2026): `OneSound` in `core/audio` is the one place that knows which sound has the engine (none, the recitation, the radio; a live later), and both players are given it. Starting one stops the other, stopped and not paused. `Radio` in `core/domain` is the radio's use case, as `Listening` is the recitation's. What it does is in [screens.md](screens.md), "One sound". What changes on this page:
  - **Q4b's row:** "one place that knows which sound is playing" now exists. The dock for the radio is still version 8.
  - **In the app, `OneSound` is bound and given to the recitation's player; the radio's player and `Radio` are in no Koin module,** since nothing fills `RadioStations` yet. Version 6 or 7 binds them, with a line in `AudioModule.kt` and one in `DomainModule.kt`.
  - **Point 19:** until it is decided, nothing returns. The switch «أوقفها عند بدء البث» has no meaning yet.
  - **Point 25:** a recitation the radio stops is counted with the plan's own `other_sound`. No radio event is sent; the player does not yet measure how long the radio sounded, which `radio_stop` will need (version 7).
  - **Point 34:** the recitation's sleep timer ends with a recitation the radio stops, and does not stop the radio. Whether there is one timer or two stays open.
- Version 5, the ذِكر page's frame, is built (25 December 2026): the module `:feature:dhikr`, the key `DhikrKey`, its name `dhikr` in `screenName`, and its line in `dockShowsOn`. The page is the top bar with «الذكر» and the two cards of version 4, the radio's card stopped. What it does is in [screens.md](screens.md), "ذِكر, the page's frame". What changes on this page:
  - **W2c's row:** the page, its folder and its key now exist. Still missing: everything the radio and the live bring to it.
  - **H1's row stands as it is:** the main page's row is closed and no intent opens the page. `AppEntry.open` in `app/shared` opens a path of keys over the main page, as a notification's tap does, and each ask names the door it is counted through; the journey tests reach the page through it, as a link. Version 7 opens the row.
  - **The radio's card says nothing about the air.** Its line is «قريبًا» and a press on it or on its dial is answered with «قريبًا», as a closed place of the main page answers. Version 7 gives the card «اضغط للاستماع», the line on air, and its two acts; the screen already tells the two presses apart (`DhikrIntent.PlayRadio`, `DhikrIntent.OpenRadio`).
  - **`dockShowsOn(DhikrKey)` is false.** The function decides for the recitation's dock, the only dock there is, and ADR 0051 keeps a dock to its sound's own place: ذِكر is the radio's. Version 8 gives the radio its dock here, as its entry below says ("ذِكر's pages join `dockShowsOn` with this version"), and with it the function has to know which sound it is asked about. `DockJourneyTest` holds today's answer.
  - **Point 31:** nothing stands under the two cards, and no heading is drawn there. The point stays open for stage 5.
  - **Point 33, the first half:** «تلاوة اليوم» was not a button, and a screen reader heard its title and «قريبًا» as one (decided with version 4, and so built until 0.24.1). Since 0.24.1 the card opens the daily reading and is a button ([ADR 0062](../adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md), [its page](screens/daily-reading.md)). The announcement line stays open.
  - **Point 25:** the page's `screen_view` is sent by the shell like any other, under `dhikr`. No event is sent for a press on the radio's card: the plan has none, and `locked_tap` has no value for it.
  - **The dial's words for a screen reader** are ours until the designer gives some: «شغّل الإذاعة», and for the states that cannot be reached yet «أوقف الإذاعة», «يُحمَّل الصوت», «تحتاج اتصالًا». Point 22 (stop or pause) may change the second.
  - **The feature uses no use case yet,** so the root build file excuses it from one of the dependencies every feature is given (`:core:domain`). Version 7 uses it and takes the excuse out.
- Versions 6, 7 and 8 are built (25 December 2026), with ADR [0052](../adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md): the station in the app, the radio that plays, and its dock. What they do is in [screens.md](screens.md): "The radio: what its player does", "One sound", "ذِكر", "The radio's own page (R1)" and "The radio's dock". Version 10, «افتح السورة التي تُتلى», came with version 7. What changes on this page:
  - **Version 6.** The table is made at build time from the reciter's timings (the `albayt.radio.table` plugin; `AliJaberTable` in `core/audio`), by ADR 0052's rule, and `RadioRealTableTest` holds it to the timings surah by surah; one loop is 91,497,314 ms. Every loop began on 1 January 2026, 00:00 UTC (`LOOP_BEGAN_MS`). The clock is `CorrectedClock` in `core/common`, taught by the `Date` header of the `recitation` function's answers and held against a steady clock that goes on while the phone sleeps (`SteadyTime`: not Kotlin's `TimeSource.Monotonic`, which stops in deep sleep on Android). `RadioStations` is filled by `OnAirStations`; the radio's player and `Radio` are in Koin. No function, no database and no deploy were needed. Under "What the stage's exit asks for", the ADR exists; the two-phone proof (version 14) is still owed.
  - **R1's row and W2c's row:** built. Still missing on R1: the gear and R3, the stations' sheet (R2). On W2c: everything the live brings.
  - **H1's row:** the row is open and `HomeIntent.OpenDhikr` opens the page.
  - **Q4b's row:** the radio has its dock, `OnAirDock`, in the dock's own frame, and `dockShowsOn` answers for a sound and a page. The dock on the Mushaf page when the radio plays is still missing (point 20).
  - **Where the radio's dock shows was decided after the first build** (25 December 2026; ADR 0051 has the sentence): on the main page, and not on ذِكر or on the radio's own page, which hold the radio's dial as the reader holds the recitation's bar. Version 8's entry below says "on the radio's own pages": that holds for a page of ذِكر with no dial of its own, of which there is none yet.
  - **Points settled and struck below:** 17 (one station: the row is drawn and opens nothing), 21 (the dock), 22 (stop, drawn as the two bars), 23 (R1's states), 34 (each sound has its own timer; the timer's end waits for the ayah's end; R1's row opens the choices). Point 25 is settled for the three events that are sent, in the tracking plan's v3.8; its questions about R2 and R3 as screens and about «شغّلها عند فتح ذِكر» stay open. Point 20 is settled in part: «افتح السورة التي تُتلى» opens the Mushaf at the ayah on air and the radio plays on; whether the page lights that ayah and turns with it, and the radio's dock in the reader's slot, stay open. Point 12 stays as version 2 left it. Point 24: the dial's accent mark still marks nothing.
  - **The radio's timer is in the engine** (the leftover "«مؤقت النوم» has no engine yet" was the recitation's, built with stage 2; the radio now has its own in `RadioPlayer`). Version 12 is left with R3's sheet and its four switches.
  - **`:feature:dhikr` uses `Radio`,** so the root build file no longer excuses it from `:core:domain`.
  - **Not heard on a phone.** Everything above is proven on the JVM, over a sound that makes no noise. The gap at a surah's change, the first sound's lateness over the internet, a call, the notification and the lock screen are for versions 9, 13 and 14.
- Version 12, the radio's settings, is built (26 December 2026; the owner: "Radio you can do settings"). What it does is in [screens/dhikr.md](screens/dhikr.md), "The radio's settings (R3)". What changes on this page:
  - **R3's row and R1's row:** the gear is on R1 and opens the sheet «إعدادات الإذاعة»: the timer as four segments, and the one switch that does something today, «شغّلها عند فتح ذِكر». The sheet is the one place the timer is chosen: R1's row «مؤقت النوم» opens it, and the list it had of its own since version 7 is gone.
  - **A switch is drawn only if it does something today.** Three of the four wait: «أوقفها عند بدء البث» for the live (stage 5), «توفير البيانات» for a second file of the reciter's sound, «أظهرها على شاشة القفل» for the radio's own notification (version 9).
  - **Point 26 is settled and struck:** opening ذِكر starts the radio only over silence, on any connection, and never says that it could not.
  - **Point 16 is settled for today:** there is one file for a surah, so the switch is not drawn; it stays open for the day a smaller file exists. **Point 28 is settled for today** the same way: Media3's notification cannot be told to stay off the lock screen, and what Android's lock screen does with a media notification's visibility is not documented; the switch waits for version 9. **Point 19:** the switch «أوقفها عند بدء البث» is not drawn, so its question stays for stage 5.
  - **Point 25, two of its questions:** R3 is a sheet and sends no `screen_view` (`radio_settings` stays a name the plan holds and nothing sends); a start by «شغّلها عند فتح ذِكر» is `radio_play` with `dhikr`, the page that started it, since the plan has no value for the switch (tracking plan v3.13, for the analysis agent to rule on).
  - **In `RadioPlayer`:** a start nobody pressed (`startUnasked`), which starts only when no other sound has the engine and the source answers for the surah on air, and whose failure before any sound is heard ends off and says nothing. `Radio.openedDhikr` in `:core:domain` is what the ذِكر page calls.
  - **In the design system:** `SegmentedControl` can be told what a screen reader hears for each segment («١٥ دقيقة» for «١٥ د»). Nothing else was needed: the picture `radioSettings` of version 4 had drawn the sheet from the pieces that exist.
  - **Not seen or heard on a phone.** `tooling/flows/radio-settings.yaml` is written for the main session to run.

- The radio on the Mushaf page is built (26 December 2026), which settles open point 20. What it does is in [the reader's page](screens/reader.md), "The radio on the Mushaf page". What changes on this page:
  - **Q4b's row and version 8:** the radio's dock is in the reader's slot when the radio is what plays. The reader draws it itself (`RadioDock` in `feature/mushaf`, over the design system's `OnAirDock`), on the page's side, and `dockShowsOn` still answers no for the Mushaf page, for both sounds: the page holds each sound's own control.
  - **R1's row and version 10:** «افتح السورة التي تُتلى» now leads to a page that follows the air. The radio's player says the ayah that is heard (`RadioPlayer.ayahOnAir`), to the Mushaf page alone and only while it is the ayah on air; its state still holds nothing finer than the surah.
  - **Point 10's number is used once more:** an ayah is lit only while this phone's sound is within those 2 seconds of the air.
  - **A phone whose clock was never corrected lights nothing** (every surah it plays downloaded, and no answer of the `recitation` function since the app started): ADR 0052 leaves that phone on its own clock, and an ayah is not said to be on air from a clock that may be wrong. The radio plays and its dock shows. This is the first thing to hear on a phone in the stage's proof (version 14).
  - **Not heard or seen on a phone.** Proven on the JVM, over a sound that makes no noise, and in the pictures.

All the rest is as the agent read it.

**What this rests on**
- **Read:** the plan, `STATUS.md`, the ADR index and ADRs 0005, 0007, 0024, 0025, 0031, 0034, 0036, 0038, 0048 and 0049, `docs/architecture/modules.md`, `THIRD_PARTY.md`, `docs/analytics/tracking-plan.md`, `docs/testing/README.md`, `docs/research/recitation-timings.md`, the sections of `screens.md` and `design-requests.md` that name the dock, the radio or ذِكر; the board's frames, captions and styles; `design/v10/COPY.md`, `BRIEF-v10.md`, `DESIGN-ANSWERS-v10.md`, `ICONS.md`, `tokens.json`; and the code of `core/audio`, `core/firebase`, `firebase/functions`, `app/shared` (the shell and its dock), `feature/home`, and the parts of `core/designsystem`, `core/domain`, `core/model`, `core/platform`, `core/analytics` and `core/navigation` that the radio touches.
- **Looked at:** three design previews, light or as drawn: R1, W2c and N1. No committed screenshot was looked at, and no preview in dark.
- **Counted by me, not taken from a document:** the sums over `firebase/functions/src/timings/ali-jaber.json` in points 7, 8 and 14. They are arithmetic over the timings, not measurements of the sound.
- **Inferred:** the generated token objects are not in the tree. I take a token as available when `design/v10/tokens.json` names it.
- **Not read:** Quran Foundation's developer terms themselves (they are not in the tree; ADR 0007 summarises them), and the documentation of Media3, Firebase or AVFoundation. Where a point below hangs on what one of them can do, it says "not checked".

## 1. The screens

**How the list was decided.** The plan's stage 4 names W2c, X1, R1, R2, R3, the notification and the lock screen. `docs/architecture/modules.md` gives `:feature:dhikr` W2, W2b to W2e, S0 and R1 to R3. I added E3 (the page offline), Q4b (whose caption holds the radio's form of the dock), N1 and G3 (the radio outside the app), and H1 and H1b (the row that opens the page). Listed and marked as another stage's: W2d, W2e, S0, L7 and O8 (stage 5), G1 and G4 (stage 6), because each names the radio or shares its slot. Left out: T1 to T4 (later), the L, M and S screens.

The names on the board: the main page's row is «ذِكر»; the page's own title is «الذكر»; the radio's card on it is «القرآن»; the radio's page is «إذاعة القرآن». `COPY.md` has no section for G1, G3, N1 or G4; their words are read from the board. Names, surahs, numbers and times on the board are example data (`COPY.md`, its head).

| Code, name | Shows | State today |
|---|---|---|
| **W2c** ذِكر ، للبناء الآن | Back, «الذكر». Two cards side by side: «تلاوة اليوم» with «قريبًا» and nothing else (a tap does nothing), and «القرآن», the radio: a small dial that plays in place, «علي جابر», «الآن: سورة الكهف» while it plays and «اضغط للاستماع» when it does not; the name opens R1; the card has an accent outline while it plays. Then «البث المباشر» with «مباشر الآن» and the live's card («استمع», «انضم للبث»), then «القادم» with «الكل». At large text the two cards stand one over the other (the board's `.big .grid2`) | **Not built.** There is no `feature/dhikr` folder and no key for the page in `core/navigation/.../AppNavKey.kt`. Stands on: `TopBar`, `Card`, `SectionHeader`, `OnAirPill`, `Button` in `core/designsystem`; the screen's name `dhikr` in `core/analytics/.../AnalyticsCodes.kt`. Missing: the page, the two cards, the dial, and what the part under the cards shows before the live exists (open point 31) |
| **W2** ذِكر ، بث مباشر الآن | The same page with the «تلاوة اليوم» card as it will be later («الحزب ٣», «٣ من ١٠ صفحات», the dots). Its caption: the radio's card "is unchanged"; "for now build the card as in W2c" | **Not built, and not to build as drawn:** the card's numbers belong to the daily reading (brief §6.1). The live's card is stage 5 |
| **W2b** ذِكر ، لا بث الآن | The radio's card stopped («اضغط للاستماع», no outline, no dot). «البث القادم» with one card and «ذكّرني», then «هذا الأسبوع» | **Not built.** The schedule comes from the service of stage 5. Reminders by the phone's alarm exist (`core/platform/.../Reminders.kt`, ADR 0045) |
| **E3** ذِكر دون اتصال | «لا اتصال الآن» under the top bar; the radio's card with its dial showing play and «تحتاج اتصالًا»; in the live's place «لا نعرف مواعيد البث دون اتصال», «نعرضها حين يعود الاتصال.», «أعد المحاولة». Its caption: R1 "does the same: the dial is off, with «الإذاعة تحتاج اتصالًا»" | **Not built.** Stands on: `AppError.Offline`, which `FunctionRecitationSource.kt` returns when a request fails for lack of a connection. Missing: anything that knows there is no connection before a request fails (`core/platform/.../Platform.kt` has `NetworkInfo.metered()` only); the line under the top bar (the board's `.sysl`) |
| **X1** قبل إذن الإشعارات | A sheet over W2b on the first «ذكّرني»: «نذكّرك قبل البث», «نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل أن يبدأ.», «اسمح», «ليس الآن». If the phone's question was already refused, it offers «افتح الإعدادات» | **Built in shape, with other words:** `NotifyLeaveSheet` in `app/shared/.../UpdateUi.kt` (the update's) and the moon's reminders use X1's sheet with their own words (`design-requests.md`, "Decided, not asked"). `NotificationPermission` is in `core/platform`. Missing: «ذكّرني» itself, which needs a scheduled live (open point 32) |
| **R1** الإذاعة | Back, «إذاعة القرآن», a gear (R3). The dial: a ring of 176 with 36 ticks and one accent dot on it, and a round button in its middle, about 74 wide, drawn with the two bars while it plays. «علي جابر»; «على الهواء ، الآن: سورة الكهف» with the on-air dot; «بعدها: سورة مريم». A list of three rows, each with an icon and a chevron: «المحطة» with «علي جابر ، حفص عن عاصم» (built as «علي جابر» alone: the app names no riwayah, the owner, 26 December 2026); «مؤقت النوم» with «مطفأ»; «افتح السورة التي تُتلى» with «في المصحف ، لتتابع بعينك». Under it: «كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.» Offline (answers, point 24): the dial off, «الإذاعة تحتاج اتصالًا», «أعد المحاولة». While the sound is fetched: the plan asks that it say so; not drawn | **Not built.** Stands on, in `core/audio`: `RecitationSource` and `DeviceFirstRecitationSource` (one surah's file and its ayahs' times, the device's copy first; `RecitationPlayer.kt`); `AudioEngine` with `Media3Engine.kt` and `AvEngine.kt` (load, seek, play, where it is, and `waiting` when no sound comes); `SurahNames`. In the design system: `TopBar`, `RowList` and `ListRow` with a chevron, `TurningRing`, the icons `OnAir`, `SleepTimer`, `Quran`, `Settings`. The four event types exist (`AnalyticsEvent.kt`: `RadioPlay`, `RadioStop`, `StationChange`, `RadioOpenSurah`); nothing sends them. Missing: everything that makes a station: a schedule, a time that is not the phone's own, a player state for "a station on air" (`PlaybackState` in `core/model/.../Recitation.kt` is built around a `PlayScope` and an ayah), the dial |
| **R2** الإذاعة ، المحطات | A sheet over R1, «المحطات»: one option box a station, with a radio circle, the name, «الآن: سورة الكهف», and four small accent bars at the end of the chosen one. Two more boxes in muted words, «محطة ثانية» and «محطة ثالثة», each «تُضاف لاحقًا». Under them: «محطة لكل قارئ ، برواية حفص. تغيير المحطة يدخلك في الموضع الذي بلغته.» (to be written without «برواية حفص» when it is built: the app names no riwayah) | **Not built.** Stands on: `ModalSheet`. One reciter is served: `ALLOWED_RECITERS` in `firebase/functions/src/recitation.ts` holds one number, and the reciter's name is one fixed string (`core/audio/src/androidMain/res/values/strings.xml`, `recitation_reciter`). Missing: the option box (K2 gives its states), a list of stations anywhere in the code |
| **R3** الإذاعة ، الإعدادات | A sheet over R1, «إعدادات الإذاعة»: «مؤقت النوم» as a segmented control («مطفأ», «١٥ د», «٣٠ د», «ساعة»); then four switches: «أوقفها عند بدء البث» with «إذا دخلت البث المباشر» (on); «توفير البيانات» with «جودة أقل على شبكة الجوال» (off); «شغّلها عند فتح ذِكر» with «تكمل آخر محطة» (off); «أظهرها على شاشة القفل» with «مع زر الإيقاف» (on) | **Built in part (version 12, 26 December 2026):** the gear, the sheet, the timer's four segments and «شغّلها عند فتح ذِكر». Three switches are not drawn, each because it would do nothing today: «أوقفها عند بدء البث» (stage 5), «توفير البيانات» (point 16), «أظهرها على شاشة القفل» (point 28; version 9). As this row was first read: stands on `ModalSheet`, `SegmentedControl`, `ListRow` with `RowTrailing.Toggle`, `PreferencesRepository` in `core/data` for what is kept, and the four `setting_change` codes (`radio_stop_on_live`, `radio_data_saver`, `radio_autoplay`, `radio_lock_screen` in `AnalyticsCodes.kt`); missing a sleep timer, and a meaning for each switch (open points 16, 19, 26, 28) |
| **Q4b** the dock, the radio's form | Drawn for the recitation only. Its caption and the answers ("One dock, one sound"): for the radio the dock shows "the station, the surah on air, «على الهواء», and stop"; on the Mushaf page "the radio's dock sits in that same slot" as the player bar | **Built for the recitation only:** `Dock` in `core/designsystem/.../component/MainPage.kt` has play or pause, a title, a line and, since 25 December 2026 (ADR 0051), close at its end where the next ayah was; `RecitationDock` in `app/shared/.../AppScaffold.kt` shows it while `Listening.state` is active, on the pages `dockShowsOn` (`DockPlace.kt`) names: the main page and قُرآن's pages, and not the Mushaf page. Missing: the radio's own words and stop in it, the on-air dot in its line, the radio's pages in `dockShowsOn`, the dock on the Mushaf page when the radio is what plays, and one place that knows which sound is playing |
| **N1** the radio's notification | Android's media notification: the app's mark as the picture, the surah on air as the title, «علي جابر ، إذاعة القرآن» under it, one round button (drawn with the two bars), and «على الهواء» with the dot where a seek bar would be. Brief §9 names the channel «التشغيل» | **Built for the recitation, in another shape:** `PlaybackService.kt` holds one ExoPlayer in one media session (ADR 0024), with speech attributes and a pause when headphones are pulled; `Media3Engine.kt` sets the title (the surah's name) and the artist (the fixed reciter); the small icon is the app's mark. Missing: a session that offers stop and nothing else, the picture, the second line's words, no seek bar, the channel's name (the service builds `DefaultMediaNotificationProvider` with no channel of ours) |
| **G3** lock screen and Now Playing | iPhone. A round lock-screen widget «الإذاعة» (stage 6). Now Playing: «سورة الكهف», «علي جابر ، إذاعة القرآن», «على الهواء», and one button drawn as a square. Its caption: "stop only. There is no seek and no skip: the station is live" | **Not built.** `AvEngine.kt` plays under the playback audio session and says in its head that lock-screen controls "come with distribution" (ADR 0024). `iosApp/iosApp/Info.plist` has no `UIBackgroundModes`, and I found no use of `MPNowPlayingInfoCenter` in the tree |
| **H1** الرئيسية | The row «ذِكر» opens W2 | **Built, closed:** `HomeScreen.kt` gives the row `PlaceMark.Locked` and a tap says «قريبًا»; `screens.md` ("The main page") says it is closed until stage 4. Missing: an intent that opens the page (`HomeContract.kt` has `OpenQuran`, `OpenMoon`, `OpenAccount`, `OpenClosed`) |
| **H1b** الرئيسية ، بث مباشر الآن | The row carries «مباشر» with the on-air dot and a stronger outline | **Drawn, waiting:** `PlaceMark.OnAir` and `OnAirPill` in `MainPage.kt`. Nothing tells the main page that a live is on; that is stage 5. No frame gives the row a mark while the radio plays |
| **W2d** ذِكر ، تستمع للبث دون دخوله (stage 5) | The live's card says «تستمع الآن ، البقرة ١٥٢», with «أوقف» and «افتح البث»; the radio's card is stopped. Caption: "starting it stops the radio or a recitation" | **Not built.** It is the third sound of "one sound", so the piece that knows which sound plays (version 3 below) must leave room for it |
| **W2e** the live in the dock (stage 5) | The dock with the live's title, «مباشر ، تلاوة ، البقرة ١٥٢» with the dot, and a square to stop | **Not built.** The only frame that draws a dock with stop; the radio's own dock is not drawn (open point 21) |
| **S0** ذِكر كما يراها القارئ (stage 5) | One more line on the page for a reciter: «أنت قارئ في البيت», «بثك القادم غدًا ٦:٠٠ ص», «بث جديد» | **Not built.** It sits between the cards and the live's part, so the page's layout must leave its place |
| **L7** البث في الخلفية (stage 5) | The live's notification and lock-screen control, "like the radio's": the title, one line, «اكتم الصوت» and «غادر» | **Not built.** It will share the one media session with the radio (ADR 0038, "One sound") |
| **O8** الإذاعة والإعلان (stage 5) | The owner's page: «محطات الإذاعة» with «أضف» and one row a station («علي جابر», «حفص ، تعمل الآن»: to be written without «حفص» when it is built, as «تعمل الآن», since the app names no riwayah); «سطر الإعلان» with «أظهر السطر» and a field, shown "to everyone at the top of ذِكر" | **Not built.** It decides where the list of stations lives (open points 1 and 18), and it puts a line on the ذِكر page that no W2 frame draws |
| **G1** الويدجت (stage 6) | «إذاعة القرآن», small: the name, the on-air dot, a dial of 76 and «علي جابر»; "the dial plays or stops in place; the rest opens the radio (R1)". Medium, by the answers (point 28): the same with the surah on air. "Play works at once" before the app was ever opened. "Widgets refresh on events (station change, sunset, moonrise), not on a timer" | **Not built.** `gradle/libs.versions.toml` names no widget library. What it needs from stage 4: a way to learn the moment without the app's screens (open point 30) |
| **G4** الاختصارات (stage 6) | A long press on the app's icon: «إذاعة القرآن» with «علي جابر» among four shortcuts | **Not built.** `app/android/src/main/res/xml` holds only the two backup files. The codes `shortcut` and `widget` exist as `from` values of `radio_play` |

## 2. The components

Files are under `core/designsystem/src/commonMain/kotlin/app/albayt/core/designsystem/`.

| Piece (board style) | Needed by | State | File |
|---|---|---|---|
| Top bar with one action (`.top`) | W2c, R1 | Matches | `component/TopBar.kt` |
| List and row with an icon, a second line and a chevron (`.list`, `.row`) | R1 | Matches | `component/Containers.kt` |
| Row with a switch | R3 | Matches (`RowTrailing.Toggle`) | `component/Containers.kt`, `component/Switch.kt` |
| Segmented control (`.seg`) | R3 | Matches by look; R3 has four segments, and I did not check four at 320 dp or at 200% | `component/Chips.kt` |
| Sheet and scrim (`.sheet`) | R2, R3, X1 | Matches | `component/Sheet.kt` |
| Card, section head with a link, buttons (`.card`, `.sec`, `.btn`, `.btn2`) | W2c, W2b, E3 | Match. The section head has a link and a value at its end; W2c puts the pill «مباشر الآن» there | `component/Containers.kt`, `component/ButtonKind.kt` |
| «مباشر» pill with the pulsing dot (`.livepill`, `.dot.pulse`) | W2c, H1b | Matches. The dot is drawn inside the pill only; R1's line, the card's head and the dock need the dot by itself | `component/MainPage.kt` (`OnAirPill`) |
| Main page row and its marks (`.hrow`) | H1, H1b | Matches | `component/MainPage.kt` |
| Turning ring | R1 while it loads | Matches; around a button of 74 it is not drawn (open point 23) | `component/Settings.kt` |
| Dock (`.mp`) | Q4b for the radio, W2e | Another shape: play or pause and close are fixed parts of it (ADR 0051; next is gone); the radio needs stop alone and the dot in its line | `component/MainPage.kt` (`Dock`) |
| Round play button (`.mpb`) | the dial, the dock | Another shape: `PlayButton` is internal, draws play or pause at 36 or 40, and has no stop | `component/PlayButton.kt` |
| The radio's dial | R1 (176), the card (64), the widget (76) | Missing. `ICONS.md` lists it as "drawn for the app". Its ring and ticks (36 on R1; the card's dial is drawn with 24 in W2c and 36 in E3), the accent dot, the button in the middle, and its off state at `share.faded` (0.55) | none |
| The page's two cards (`.grid2`, `.gcard`) | W2c, E3 | Missing: two columns with a gap of 8, each card `surface`, radius 20, padding 12, at least 176 high; an `accentInk` outline of 1.5 while on air (`.gcard.now`); one column at large text | none |
| The «تلاوة اليوم» placeholder card | W2c, E3 | Missing | none |
| Option box with a radio circle (`.ropt`, `.rd`) | R2 | Missing: an outlined box of radius 16, `accentInk` at 1.5 when chosen, a circle of 18 (`size.radio` is in `tokens.json`; nothing in the design system uses it); K2 draws its states. A muted form for «تُضاف لاحقًا» | none |
| The four small bars at a chosen station's end | R2 | Missing, and not in `ICONS.md` | none |
| A line that says there is no connection (`.sysl`) | E3 | Missing | none |
| A card that says something is not known, with one button | E3 | Near: `EmptyState` has an icon in a circle and centred words; E3's card is plain words and «أعد المحاولة» | `component/Containers.kt` |
| The reciter's strip (`.strip`) | S0 (stage 5) | Missing | none |
| Icons: `square` (stop), `users`, and `sun` for «تلاوة اليوم» | W2c, W2e, G3 | `square` and `users` have no drawable. `ic_sun` exists under other names (`Diyaa`, `WithSun`, `ThemeLight`) | `icon/AppIcon.kt` |

## 3. Left open, or where documents disagree

Nothing here is decided.

**Where "what is on air now" lives**

1. **Firebase, or our own service.** Four places say a value in Firebase: the plan (the table's row "The radio", and stage 4), ADR 0038 ("The radio (also decided)"), the brief §6.2 and the answers file ("Also decided on 23 December"). Three places point at our own service: ADR 0036, "The server side, for now" ("Accounts, roles, the schedule, «أسئلتي» and the radio's stations live in one small service of ours on the same MacBook", and "Firebase keeps only what it serves today: the recitation function"); the answers file on O8 ("What a station plays comes from the server"); and `modules.md`, which splits it: `:server` owns "stations", and `:core:firebase` owns "later, the radio's on-air value". ADR 0038 amends ADR 0036, so for the value the later record says Firebase; for the list of stations no record chooses. Since both were written, Firebase came into the Android app for usage counts and for the update's word (ADR 0048, ADR 0049), and three functions are deployed (`firebase/functions/src/index.ts`: `recitation`, `forgetInstall`, `announceUpdate`). The service of stage 5 does not exist yet.

2. **The choices for the value.** ADR 0038 leaves "its shape, and what keeps it moving" to engineering, and the plan asks for an ADR in this stage. The choices I can see, with nothing chosen:

   | Choice | What keeps it moving | What it costs | What it needs from the owner | What a phone sends to join |
   |---|---|---|---|---|
   | **a.** A stored value for each station, in Firebase's Realtime Database or Firestore, that names the surah on air and when it began | A scheduled function rewrites it at each surah's end | A write at each change, 114 in a loop of about 25 hours for each station, and a read for each phone that joins or changes surah. Neither database is among the Firebase libraries of `gradle/libs.versions.toml`, and the iPhone app has no Firebase at all (`FirebaseModule.ios.kt`), so it is a new library on both, with an ADR (`CLAUDE.md`, "Privacy"), or a plain request to the database's web address, not checked. ADR 0038 says it stays within Firebase's free use; I did not check prices | Turning the database on in the project, its reading rule, and a deploy | Not checked: what the database's own library sends about the install. A plain request sends the station asked for and, as any request does, the phone's address |
   | **b.** A stored start only: when each station's loop began, and which table of lengths it follows. The phone works the rest out | Nobody. It changes only when the owner changes a station | One read for each phone at a join; no writes. The same new library or plain request as in a | The same as a, without the scheduled function | The same as a |
   | **c.** A function that works the place out from a fixed table and its own clock, and stores nothing | The function's clock | One call for each join and each re-check. It is called over HTTPS by the code that already calls `recitation` (`FunctionRecitationSource.kt`), so no new library on either platform. Whether "a function's answer" is "a value in Firebase" as ADR 0038 words it is a question for the ADR | A deploy, as for the three functions today; and, for privacy, an exclusion in the project's log (point 5) | The station asked for, and the phone's address |
   | **d.** Our own service on the MacBook, beside the voice server | The service's clock | Nothing to Firebase. The service is not built (`modules.md`: `:server`, stage 5), and the radio would stop whenever the MacBook sleeps or is unreachable | The MacBook reachable from the internet all day, and its address in the build's settings (`CLAUDE.md`, "Security") | The station asked for, and the phone's address, to the MacBook |

   The clock rule of ADR 0031 (no server at all, the phone's own clock) was ended by ADR 0038; it is named here only because point 6 shows a page that still describes it.

3. **A value that names the surah cannot keep up with the short surahs.** By the timings, the shortest surah's last ayah ends about 18 seconds into its file, and twenty of the last juz's 37 surahs end within a minute. A value rewritten at each surah's end (choice a) would have to change several times a minute there. As far as I know a scheduled function runs once a minute at the finest (not checked). No document says whether the value names the surah on air, which must be rewritten, or the moment a loop began, which never is.

4. **With the schedule on the phone, is a connection still needed?** ADR 0038 accepts that the radio "needs a connection even to know where it is", and the answers give «الإذاعة تحتاج اتصالًا». Under choices b and c a phone that holds the table and has the surahs downloaded could play with no connection, if it trusted a time it took earlier. The same ADR says the app joins "from its downloads when it has them". No document says whether a phone with everything on it may play offline, or for how long an earlier answer may be trusted.

5. **What the server's own log keeps.** A request for "what is on air" from a phone's address, at a time, says that this address was listening then. ADR 0048 took the requests to `forgetInstall` out of Google's log for that reason (`firebase/README.md`, "Forgetting an install", item 4). I found no such exclusion for `recitation`, whose request carries the surah's number, and none is written for a radio function. `CLAUDE.md` says "Nothing about what is read"; the tracking plan's rule 3 says "Nothing about what is read or heard" and speaks of events. Whether a server's log falls under that promise is not said. The same question holds for the audio file itself, which the phone fetches from Quran Foundation's host.

6. ~~**The testing page still describes the clock rule.** `docs/testing/README.md`, "The critical parts", says of the radio: "The position is a function of the clock, tested by property and with two players", in "`core:audio` tests". ADR 0038 says a value in Firebase. The plan's exit says "two phones with their clocks set apart play the same moment", which a function of the phone's own clock cannot pass.~~ Settled with version 1: the page now says what is tested (the schedule's arithmetic, for a start and a moment it is given) and that where the two come from is still open.

**How a phone joins the moment**

7. **How long is a surah on air.** The place is worked out from a table of lengths: the surah, and how far into it. No document says which length. `RecitationPlayer.step` ends a surah at its last ayah's end (`surah.ayahs.last().toMs`), not at the file's end, and `docs/research/recitation-timings.md` says some long surahs' files run 3 to 5 seconds past the last ayah. The file's own length is not in what the function returns (`recitation.ts`: "`duration` is ignored"). The whole table is only in `firebase/functions/src/timings/ali-jaber.json`; the app has byte sizes (`RecitationFiles.kt`), not times. Adding the last ayah's end of all 114 surahs gives about 25 hours 25 minutes for one loop.

8. **What comes before a surah's first ayah.** In the timings the first ayah starts some seconds into the file (about 5 seconds at the middle of the 114; over 19 seconds in seven surahs; below zero in surahs 19, 23 and 30, which I did not look into). Today, when one surah follows another, `RecitationPlayer.nextSurah` starts at the first ayah's time, so what the file holds before it is not played. For a station that "recites the Quran from start to end" (brief §6.2), no document says whether that opening is on air. It changes every length in the table.

9. **Whose clock.** The exit asks that phones with clocks set apart play the same moment. `AppClock` (`core/common/.../AppClock.kt`) is the phone's own clock, and holds nothing that keeps counting evenly when the person changes the phone's time. No document says where the true time comes from (the function's answer, the database's own time), how the request's travel time is taken off, or how often it is asked again.

10. **How close is "the same moment".** No document gives a number, and `docs/testing/README.md` says "A bar is a number". What moves a phone off the air today: `Media3Engine.load` and `AvEngine.load` each wait up to 20 seconds for a file to open; `RecitationPlayer.seek` accepts a place from 300 ms behind to 1,500 ms ahead of what it asked for; and every stall puts the phone behind by its length. No document says whether a phone that is behind catches up, and from how far behind.

11. **A surah's end.** The next surah is another file. `RecitationPlayer.nextSurah` fetches it and starts at its first ayah whatever time has passed, so each change would leave the phone later than the air by the time the file took to open. `AudioEngine` "plays one file at a time", with nothing to prepare the next one. After surah 114 the loop returns to surah 1; today's player stops there (`LAST_SURAH`). No document says what a listener hears in the gap, or whether the gap is hidden by fetching early.

12. **After a stop that the person did not ask for.** `PlaybackService.kt` pauses when headphones are pulled (`setHandleAudioBecomingNoisy(true)`), and its `setAudioAttributes(attributes, true)` leaves it to Media3 to give way to another app's sound, as I read the call (not checked). Either way the sound may go on afterwards from where it stopped, which by then is behind the air. "No seek, no skip" and "everyone hears the same moment" (brief §6.2) point to joining the present again; no document says so, or says whether the sound comes back by itself after a call.

**The sound's source and its licence**

13. **May a station stream all day?** ADR 0007 summarises Quran Foundation's terms as audio that is streamed, or downloaded when the person asks, credited and never rehosted, and `THIRD_PARTY.md` says the same. Neither they nor ADR 0034 speak of a station that plays without end. I did not read the terms themselves. Two things stand under the radio that are already marked uncertain: the reciter is marked «تجريبي» on quran.com (ADR 0007), and the licence of QUL's timings is "not yet confirmed" (ADR 0025, `THIRD_PARTY.md`). The radio shows no ayah, but its table of lengths comes from those timings.

14. **What a listener costs.** The sound does not pass through our function: `recitation` returns an address on `download.quranicaudio.com` (the addresses in `ali-jaber.json`), and the engine fetches the file from there. The function is asked once for each surah in an app's run (`FunctionRecitationSource.cache`), not at all for a downloaded surah, and it allows 60 requests a minute for each caller on at most five instances (`index.ts`). So one listener asks it at most 114 times in a loop of about 25 hours. The data is the listener's own: ADR 0034 gives 1.4 GB for the 114 files, which over about 25 hours is about 55 MB an hour. No document sets what a station may ask of Quran Foundation's host, or says that the host has no limit of its own.

15. **Downloads first.** ADR 0038 and the brief say the app plays "from its downloads when it has them", and `DeviceFirstRecitationSource` already gives the device's file first. A downloaded surah's record is checked against the source once a week (ADR 0034, "Freshness"), so two phones may for a few days hold different records of one surah; if lengths were taken from each phone's record, they would disagree about the moment. No document says the table of lengths is one thing for everyone, apart from the records. Nor does any say whether the radio may keep what it streamed: ADR 0007 allows the downloads a person asks for.

16. **«توفير البيانات».** Its second line is «جودة أقل على شبكة الجوال». The function returns one file for a surah (`recitation.ts`), and no document names a smaller one. What the switch does is not said. `NetworkInfo.metered()` knows mobile data on Android; on the iPhone it "answers false until it is distributed" (`Platform.kt`). Nor is it said whether «التنزيل عبر» with «Wi-Fi فقط», which is written for downloads (ADR 0034), also holds the radio's stream.

    Settled for today with version 12: the switch is not drawn. Quran Foundation's `chapter_recitations` gives one file for a surah, and the ayahs' times and the radio's table are made for that file; there is nothing lower to play. «التنزيل عبر» stays the downloads' own: the radio plays on any connection. The point is open again the day a second file exists.

**Stations**

17. ~~**One station per reciter, with one reciter.** R2 draws two more boxes, «محطة ثانية» and «محطة ثالثة», with «تُضاف لاحقًا»; the head of `COPY.md` calls names example data. With one station, no document says whether the row «المحطة» and its sheet are shown, whether the two muted boxes are drawn, or what «تكمل آخر محطة» means. `station_change` could not be sent at all.~~ Settled with version 7: the row «المحطة» is drawn and says the one station, with no arrow; R2 and its muted boxes wait for a second station; `station_change` is not sent.

18. **Is a station data or a release?** The brief §6.2 says "More stations can be added by the owner without changing the screens", and O8 lets the owner add one with «أضف». Today a second reciter needs: his number in `ALLOWED_RECITERS` and a deploy; timings that match his files, which for the first reciter took a study and a second source (ADR 0025); a new ADR if he is not on Quran Foundation (ADR 0007); the reciter's name, which is one fixed string, and the downloads' folder and size table, which are for one reciter (`RecitationFiles.kt`); and his credit in «مصادر النص والصوت». No document says how much of that O8's «أضف» is meant to do, or where a station's own words («علي جابر ، حفص عن عاصم») come from.

**One sound**

19. **Who stops whom, and what comes back.** ADR 0038: "The radio, the recitation and a live never play together." The answers: "Starting one stops the others." Today there is one `RecitationPlayer` over one `AudioEngine` and one media session (`AudioModule.kt`, `PlaybackService.kt`), and nothing that knows which kind of sound is playing. R3 has «أوقفها عند بدء البث», on by default, with «إذا دخلت البث المباشر» under it. A switch can be turned off; with it off, entering a live would play two sounds, which ADR 0038 forbids. Its two lines also name two moments: when a live starts, and when the person enters it. And no document says whether the radio returns when the recitation or the live that stopped it ends. The plan's exit says only that it "yields".

    With version 12 the switch «أوقفها عند بدء البث» is not drawn: there is no live. Its question, and what comes back, stay open for stage 5.

20. ~~**The radio on the Mushaf page.** The answers say that on the Mushaf page "the radio's dock sits in that same slot" as the player bar. `AppScaffold.kt` draws no dock while the Mushaf is on top, and `MushafScreen.kt` draws its player only for a recitation (`state.playback.active`). «افتح السورة التي تُتلى» says «في المصحف ، لتتابع بعينك». No document says whether the page then lights the ayah on air and turns with it, as it does for a recitation, or only opens the surah. And a press on «استمع» there starts a recitation, which stops the radio the person came to follow.~~ Settled by the owner on 26 December 2026 ("ayah on air lit in the reader") and built the same day: while the radio plays the reader holds the radio's dock in its player bar's slot, lights the ayah on air as a recited ayah is lit, and turns the page with it by the rule it follows a recitation with; nothing is lit while that ayah is not known; «استمع» starts a recitation and that stops the radio, as everywhere. What it does is in [the reader's page](screens/reader.md), "The radio on the Mushaf page".

21. ~~**The radio's dock is not drawn.** Q4b draws the recitation's dock and W2e the live's. The radio's is words only: "the station, the surah on air, «على الهواء», and stop". Not said: whether the round button is the stop, what a tap on the words opens, and whether the dock leaves when the radio stops. Since ADR 0051 the recitation's dock has close at its end, which stops the sound and takes the dock away; whether the radio's stop is that same close is part of this point. The tracking plan lists `dock` among the `from` values of `radio_play`, which needs a dock that can start it.~~ Settled with version 8: the words open R1, stop is the round button at the dock's end, and the dock leaves when the radio stops. It cannot start the radio, so `dock` is not a `from` of `radio_play` today.

22. ~~**Stop or pause.** The brief, R1's caption and N1's caption say "play or stop", and G3 draws a square. R1's dial, the card, the widget and N1's button are drawn with the two bars, and `ICONS.md` lists `pause` for R1 to R3 and `square` only for W2d, W2e and M8. Which is drawn, and what a screen reader hears, is not said. `PlayButton.kt` has only play and pause.~~ Settled with version 7: the act is a stop, the glyph is the board's two bars, and a screen reader hears «أوقف الإذاعة».

**What the radio shows, and what is counted**

23. ~~**States of R1 that are not drawn.** While the sound is fetched: `design-requests.md`, round 4, point 4 is open, and its "meanwhile" says "The radio takes the same button with its stage"; a ring around the dial's large button is not drawn. Offline: E3's caption gives the words, and `tokens.json` gives the fade (`share.faded`), but where the words and «أعد المحاولة» sit on R1, and what the three rows show then, is not drawn. An error that is not the connection (the source refuses, the file will not open) has no words.~~ Settled with version 7: the five states are in screens.md, "The radio's own page (R1)".

24. **The accent dot on the dial's ring.** R1, the card and the widget each draw one accent dot on the ring, at the same angle. No caption says what it marks or whether it moves. If it marks how far the station is through the Quran, it is one more thing shown about what is heard.

25. **What is shown, and what is sent.** The screens show the surah on air and the one after it, never the ayah (R1, the card, N1, G3). The tracking plan sends four events, none with a surah or a station: `radio_play` (`from`), `radio_stop` (`minutes_bucket`, `reason`), `station_change`, `radio_open_surah`; and `AnalyticsEvent.kt` types them so. Left open:
    - The plan names the screens `stations` and `radio_settings`, and screen views are sent by the navigation layer for a key (`screenName` in `app/shared/.../UsageCounts.kt`). R2 and R3 are sheets over R1. Are they keys, or are their views sent another way? (Version 12: R3 is a sheet and not a key, and sends no view; the question stays for the analysis agent.)
    - `reason` has `finished`, which a station never is.
    - `radio_play` has no `from` for a start by «شغّلها عند فتح ذِكر». (Version 12: it is sent with `dhikr`, the page that started it; whether it should have a value of its own is the analysis agent's to say.)
    - "Hear the radio" succeeds with a `radio_stop` above `0-1` minutes; a radio stopped by the system, with the app gone, sends nothing.
    - Nothing is sent on the iPhone ("What is sent today").

26. ~~**«شغّلها عند فتح ذِكر».** Off by default. Turned on, opening the page starts sound. No document says whether it then stops a recitation that is playing, or starts on mobile data.~~ Settled with version 12 (the first and the last ruled when the piece was given, 26 December 2026): it starts nothing while another sound has the player, a recitation that plays, loads, or stands paused or ended in its bar; it starts on any connection, as a press does; and when the radio cannot be had nothing starts and nothing is said.

**Outside the app**

27. **The notification as N1 draws it.** N1 wants the app's mark as the picture, one button, and «على الهواء» "instead of a seek bar". Today the whole player is given to the session, so the system may offer a seek bar and more buttons; and a comment in `Media3Engine.kt` says the files "begin with a large cover image", so the picture may be the file's own (I did not check what the notification shows). Whether Android's media notification can show a word in place of the seek bar is not checked against Media3's documentation. Headset and car buttons reach the same session: what next, previous and pause do for a station is not said.

28. **«أظهرها على شاشة القفل», «مع زر الإيقاف».** On by default. Android shows a notification for a service that plays in the background; what "off" then means, on each platform, is not said.

    Settled for today with version 12: the switch is not drawn. Read in Media3 1.11.2's source: `DefaultMediaNotificationProvider.createNotification` is final and sets `VISIBILITY_PUBLIC`, with nothing to choose; and `PlaybackService` holds one session for both sounds. Not found in Android's documentation: whether the lock screen's media player, which since Android 11 is shown for a media-style notification with a session, obeys that notification's visibility at all. So "off" could be neither built in a small change nor seen to be true without phones. It goes with version 9, where the notification becomes the app's own; the iPhone's half goes with version 13.

29. **The iPhone.** The plan says "a stage is done on both". ADR 0024 puts the iPhone's lock-screen controls at "when iOS is distributed", and `AvEngine.kt` repeats it. Background play on the iPhone needs at least an entry in `Info.plist` that is not there. The stage's exit ("keeps playing in the background") therefore asks for what ADR 0024 postponed. Which holds for stage 4 is not said.

30. **The widget and the shortcut (stage 6) lean on this stage's design.** G1: "Play works at once" before the app was opened, and "Widgets refresh on events ... not on a timer"; the medium widget shows the surah on air, which changes with the clock and with no event. G4 does not say whether the shortcut opens R1 or starts the sound; ADR 0031 called it «شغّل الإذاعة», and the tracking plan has `shortcut` as a `from` of `radio_play`. Both are easier or harder by the choice in point 2.

**What ذِكر is besides the radio**

31. **The live's part of the page, before the live exists.** The plan's stage 4 builds "the ذِكر page (W2c)". W2c draws a live on air with «استمع» and «انضم للبث», and «القادم». The live and its schedule come from the service of stage 5. No frame draws the page with nothing scheduled (W2b always has a next live; E3 is the page offline), and no document says what stands under the two cards in stage 4.

32. **X1 in stage 4.** The plan puts "the notification question before the first reminder (X1)" in stage 4. The reminder is «ذكّرني» on a scheduled live, which is stage 5. The sheet's shape is already built with other words for the update and for the moon. What is asked about in stage 4 is not said.

33. **«تلاوة اليوم», "a tap does nothing".** W2c's caption says so. On the main page a tap on a closed place answers with «قريبًا» for four seconds (`HomeScreen.kt`). What a screen reader hears on the card, and whether it is a button at all, is not said. The announcement line of O8, "at the top of ذِكر", is on no W2 frame.

**The rest**

34. ~~**One sleep timer, or two.** The answers file, on reading settings, gives «مؤقت النوم» as «متوقف ، ١٥ دقيقة ، ٣٠ دقيقة ، ٦٠ دقيقة» and adds "The same choices as the radio". R3 writes «مطفأ», «١٥ د», «٣٠ د», «ساعة». No document says whether it is one timer for whichever sound plays or one for each, whether the row «مؤقت النوم» on R1 opens R3, or whether the timer's end waits for the ayah's end. The tracking plan has one `sleep_timer` setting.~~ Settled with version 7: each sound has its own; R1's row opens the choices in a sheet; the radio stops at the end of the ayah on air. The tracking plan's `sleep_timer` stays the reading settings'.

35. **Where the code lives.** `modules.md` gives `:core:audio` "the radio's clock and stations" and lets it depend on `:core:quran` and core-base only; it gives `:core:firebase` "the radio's on-air value" as "the one seam over Firebase". The `recitation` function is called from `core/audio` itself, over HTTPS, without `:core:firebase`. If the value is read the same way, which module holds it is not said. `:feature:dhikr` may not depend on `:core:audio` (the features' contract), so the radio also needs its use case in `:core:domain`, as `Listening` is for the recitation.

## 4. A proposed cut into versions

Before any of it, as plain changes with nothing to try:
- **Move** `Dock` and `OnAirPill` out of `component/MainPage.kt` into files of their own, so the dock's work and the main page's do not meet in one file.
- **Add** the module `:feature:dhikr` with its first code and its row in `modules.md` in the same change (`ModulesTest` fails on a module with no code).

The engine first, since it needs no answer; then the page; then the source of the moment, which needs the owner; then what hangs on it.

**1. The schedule, as plain code** (`core/audio`)
- Needs first: nothing. Given a table of lengths, the moment a loop began and a moment in time, it answers: the surah on air, how far into it, the surah after it, and when the next change comes.
- Replaces: nothing.
- Could break: nothing that exists.
- Guards (new): for any table and any two moments, the places differ by the time between them, around the loop; every surah is reached; a moment exactly on a change belongs to the new surah; a moment before the loop began. This is the "property" test that `docs/testing/README.md` names.
- Open points it does not wait for: 7 and 8 choose the table, and the table is an input.

**2. A station played from a given moment** (`core/audio`)
- Needs first: version 1; a clock the test controls, given to the player as the `tickMs` is today.
- What it is: a player beside `RecitationPlayer`, over the same `RecitationSource` and `AudioEngine`: join at the schedule's place, taking off the time the file took to open; go on into the next surah and around the loop; stop; join again at the present; say that it is loading, that it failed, that there is no connection.
- Replaces: nothing. Touches `AudioModule.kt`.
- Could break: the recitation, since the engine is shared; `AppModulesTest`, which checks that the Koin graph has no holes and names the player's own scope and tick.
- Guards: `RecitationPlayerTest` as it is. New, with the fake engine of that test: two players started at different times report the same place for the same moment (ADR 0031's own confirmation); a file that opens late is joined where the air is by then; a surah's end; the loop's end; a source that fails says so; a stop and a new start join the present, not the old place.

**3. One sound** (`core/audio`, `core/domain`)
- Needs first: version 2.
- What it is: one place that knows which sound is playing: none, the recitation, the radio, and later a live. Starting one stops the other, and the stopped one's state says so (`Listening.state` no longer active). A use case for the radio in `core/domain`, as `Listening` is for the recitation.
- Replaces: the direct hold of `RecitationPlayer` on the engine as the only one.
- Could break: every play in the reader; the dock, which reads `Listening.state`; the speed, which `RecitationPlayer.stop` keeps for the next play and a station must not take.
- Guards: `RecitationPlayerTest`, `MushafViewModelTest`, `ReaderJourneyTest`. New: each order of starting the two; the stopped one is stopped, not paused. What returns afterwards waits for open point 19; until then nothing returns.

**4. The dial and the page's cards** (`core/designsystem`)
- Needs first: nothing. The dial at its three sizes and its states (playing, stopped, loading, off), the two cards and the placeholder, the option box, the line that says there is no connection, the icons `square` and `users`.
- Replaces: nothing.
- Could break: `AppIconTest`, which holds which icons mirror and which meanings may share one drawing; `sun` for «تلاوة اليوم» would be a fourth name on `ic_sun`.
- Guards: new screenshots in both themes at the sizes of the others (`DesignSystemScreenshots`), a test that the dial's button is a target of 48 at the card's size, and what it says aloud in each state.
- Open points 22 and 24 change one glyph and one dot; the first cut follows the board's drawing, and says so.

**5. The ذِكر page's frame** (W2c's top, E3's card; `:feature:dhikr`)
- Needs first: version 4; a key for the page; its name `dhikr` in `screenName`.
- What it is: the page with «الذكر», the two cards, the radio's card stopped. The main page's row stays closed in versions that are handed out, until version 7; journey tests open the route directly, as `modules.md` allows.
- Replaces: nothing yet.
- Could break: `ScreenViewsTest` (a key without a name does not compile), `NavigationJourneyTest` (the plan asks that it reach every built screen), `AppModulesTest` (the new feature's Koin module).
- Guards: those three, with the page added; new screenshots at 320 and 390, the three text sizes, the phone on its side and the column.
- Waits for open point 31 for what stands under the cards; until then, nothing does.

**Decided on 25 December 2026 (ADR 0052), which settles open points 1 to 5, 7 to 9, 13 to 15 and 18:** nothing is stored and no service runs; the place is worked out on the phone from a table in the app and the clock, corrected by the time of the `recitation` function's answers; a surah is on air from the beginning of its file to its last ayah's end; the sound may stream from Quran Foundation; a station is a release for now. Point 10's number is 2 seconds. Version 6 below is therefore the table in the app, the corrected clock and the bindings, with no other end.

**6. Where the moment comes from** (the stage's ADR). *Built 25 December 2026.*
- Needs first: the owner's answer on points 1 to 5 and 9. Then: the ADR, the source in the app behind one interface, and its other end (a function with its tests beside `recitation.test.ts`, or the database's rule).
- Replaces: the made-up start that versions 2 to 5 run on in tests.
- Could break: nothing that exists. If it is a function: the limits and the log (point 5).
- Guards (new): the source's tests with a held and a failed connection; two phones whose clocks differ are given the same place; on the function's side, the answer for a moment equals version 1's answer for it.

**7. The radio plays** (R1, and the card in W2c). *Built 25 December 2026.*
- Needs first: versions 2 to 6; open points 22 and 23.
- What it is: the dial wired, the line on air and the one after, the three rows, loading, offline with «أعد المحاولة», failure; the card plays in place; the main page's row opens («ذِكر» loses its lock in `HomeScreen.kt`, and `screens.md` says so); `radio_play` and `radio_stop`.
- Replaces: the locked row.
- Could break: the main page's tests and pictures (`HomeViewModelTest`, which taps the closed row; `HomeScreenshots`), `NavigationJourneyTest` (it looks for «قريبًا»), `TrackingPlanTest` once the events are sent.
- Guards: those; a ViewModel test for every state of R1; a journey from the main page to sound and back.

**8. The dock for the radio** (Q4b). *Built 25 December 2026.*
- Needs first: versions 3 and 7; open points 20 and 21.
- What it is: the dock with stop, on the radio's own pages and on the main page (ADR 0051: a dock shows in its sound's own place and on the main page, and nowhere else; ذِكر's pages join `dockShowsOn` with this version), and in the reader's slot when the radio is what plays.
- Replaces: `RecitationDock` as the only dock in `AppScaffold.kt`.
- Could break: the recitation's dock and the reader's player bar, which must never stack (`screens.md`, "The dock").
- Guards: `PlayerLoadingTest`, `PlayerBarTest`, `DockTest`, `DockJourneyTest` (every page of the app, with the dock or without it), `ReaderJourneyTest`, the dock's screenshots, the whole-Mushaf page check if the reader's room changes.

**9. The notification, the lock screen and the buttons, on Android** (N1)
- Needs first: version 3; open points 12, 27 and 28; Media3's documentation for the pinned version.
- Replaces: the session that gives the whole player to the system, for the radio only.
- Could break: the recitation's notification and its controls; background play.
- Guards: none exist for `PlaybackService` (the three tests in `core/audio/src/androidHostTest` are for downloads and speed). New: what the session offers for each kind of sound; on the emulator, by hand and written down: the screen off, the app swiped away, a call, headphones pulled.

**10. «افتح السورة التي تُتلى»**. *Built 25 December 2026.*
- Needs first: version 7; open point 20.
- Could break: the reader's arrival at a verse (`MushafKey(verseKey)`), and one sound.
- Guards: `ReaderJourneyTest`, `NavigationJourneyTest`; `radio_open_surah` in `TrackingPlanTest`.

**11. The stations** (R2). **Built 2 January 2027** (0.45.1, [ADR 0077](../adr/0077-a-station-for-each-reciter.md)), but for `station_change`, which the tracking plan does not name yet.
- Needs first: version 7; open points 17 and 18.
- What it is: the sheet, and a change of station that joins the new one where it is.
- Guards: version 2's tests with two tables; a ViewModel test; `station_change`.

**12. The radio's settings and the sleep timer** (R3). **Built 26 December 2026,** but for three switches that wait for what they would do (the list at the top of this page).
- Needs first: version 7; a timer in the engine, which the map of stage 2 also asks for (its version 9); open points 16, 19, 26, 28 and 34.
- Replaces: the list of four choices that R1's row «مؤقت النوم» opened since version 7.
- Could break: every play, through the timer; and the ذِكر page's opening, which can now start sound.
- Guards: `RecitationPlayerTest` and version 2's tests with the timer; `SheetSizesTest` for the sheet at nine tenths; `RadioSettingsTest` for the sheet; `RadioViewModelTest`, `DhikrViewModelTest`, `RadioTest` and `RadioJourneyTest` for the switch and for the page's opening in each of its cases; of the four `setting_change` codes, `radio_autoplay`.

**13. The iPhone** (G3's player)
- Needs first: versions 2 and 3; open point 29.
- What it is: play in the background, Now Playing with stop alone, the buttons, a call.
- Could break: the recitation on the iPhone.
- Guards: the weekly iPhone check (`tooling/check/weekly.sh`); by hand on an iPhone, written down.

**14. The stage's proof**
- Needs first: everything above; a number for point 10.
- What it is: two phones or emulators with their clocks set apart, playing one station, measured against each other; the radio in the background; the radio yielding to a recitation; the radio with no connection.
- Guards: this is the guard.

**Not versions of this stage:** the live's card, «ذكّرني» with X1, the reciter's line and the announcement line come with stage 5; the widget and the shortcut with stage 6. Versions 3 and 5 leave their places.

**In parallel**
- **The engine:** 1, 2, 3, then the timer of 12. Files: `core/audio/src/commonMain` (new files beside `RecitationPlayer.kt`), `AudioModule.kt`, `core/domain` (a new use case beside `Listening.kt`), `core/model/.../Recitation.kt`.
- **The design system:** 4, alone. Files: new files under `component/`, `icon/AppIcon.kt`, the screenshot lists.
- **The page:** 5, then 7, 10, 11 and the screens of 12. Files: `feature/dhikr` (new), `AppNavKey.kt`, `feature/home`.
- **The source of the moment:** 6. Files: the new ADR, `firebase/functions`, and `core/firebase` or `core/audio` by point 35.
- **Outside the app:** 9 and 13. Files: `PlaybackService.kt`, `Media3Engine.kt`, `AvEngine.kt`, `iosApp/iosApp/Info.plist`.
- **At once, side by side, with no answer from the owner:** 1 with 4; then 2 beside 5; then 3.
- **Where the tracks meet:** the `AudioEngine` interface in `RecitationPlayer.kt` (the engine and outside the app); `AudioModule.kt`; `AppScaffold.kt` (the page's entries and the dock); `component/MainPage.kt` until the dock is moved out; `UsageCounts.kt`; `NavigationJourneyTest`; `modules.md`, `screens.md`, the tracking plan's "What is sent today", `STATUS.md`.
- **Where this stage meets stage 2,** which is still being built: its reader-and-listening track owns `core/audio` and the player bar, and its version 9 («استمع حتى» and «مؤقت النوم») changes `RecitationPlayer`. Versions 2, 3 and 12 here change the same files.

**What the stage's exit asks for and the tree does not have**
- The ADR for the value, which the plan asks of this stage.
- A way to run two phones against each other. The plan's stage 0 left "the two-device setup" to the live's first trial, and `tooling/flows` holds one flow, `smoke.yaml`.
- A number for "the same moment", and a way to measure it on real sound.
- Any test of the radio: `docs/testing/README.md` names "`core:audio` tests" for it, and none exists.
- Any test of background play: nothing tests `PlaybackService`.
- A live to yield to. The exit says the radio "yields to a recitation or a live"; the live is stage 5.
- Something that knows there is no connection before a request fails.
- Background play on the iPhone.

**Stage 2's leftovers that touch this**
- «مؤقت النوم» has no engine yet (the map of stage 2, version 9).
- The play button while it loads is still an open request to the designer (`design-requests.md`, round 4, point 4); the radio's dial inherits its "meanwhile".
