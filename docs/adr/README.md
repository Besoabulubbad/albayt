# Architecture decision records

Every significant decision about this codebase, in [MADR](https://adr.github.io/madr/) format: the context, the options actually considered with their trade-offs, the choice, and its consequences. An ADR is immutable once accepted; a change of mind is a new ADR that supersedes it.

**Rule:** code that contradicts an accepted ADR is a defect, whoever wrote it. If the ADR is wrong, fix the ADR first.

The app's final version is design v10, adopted by [0036](0036-design-v10-final.md): start there. Design and content decisions made with the designer on earlier versions were kept in `design/DECISIONS.md`, and the older ADRs cite them by number (`DECISIONS #6`) rather than repeat them. That file left the tree with the earlier designs on 24 December 2026: every version up to the tag `v0.8.0` holds it (`git show v0.8.0:design/DECISIONS.md`), and what its still-cited numbers mean now is in [the rules of copy and accessibility](../guides/copy-and-accessibility.md), §6.

## How to propose one

1. Copy [`0000-template.md`](0000-template.md) to `NNNN-short-kebab-title.md` with the next number.
2. Status `proposed`. Fill every section; "Options considered" must contain at least two real alternatives with honest negatives.
3. Open a PR titled `docs(adr): propose NNNN <title>`. The discussion lives on the PR.
4. On merge, status becomes `accepted` and the row below is added.

## Index

| # | Title | Status | Date |
|---|---|---|---|
| [0001](0001-design-handoff-and-enforcement.md) | The design handoff is binding, enforced with Sojourn's machinery | accepted | 2026-11-26 |
| [0002](0002-first-apk-scope.md) | The first APK ships every designed area, including Live and Community | superseded by 0026 | 2026-11-26 |
| [0003](0003-firebase-free-plan.md) | Firebase on the free Spark plan, with no server code | superseded by 0005 | 2026-11-26 |
| [0004](0004-quran-assets-in-repo.md) | Quran rendering assets come from QUL and are committed to the repo | accepted | 2026-11-26 |
| [0005](0005-firebase-blaze-push-notifications.md) | Firebase on Blaze with Cloud Functions for push notifications | accepted, amended by 0036 | 2026-11-26 |
| [0006](0006-community-users-and-permissions.md) | Community: review by default, trust granted by moderators, roles as data | superseded by 0036 | 2026-11-26 |
| [0007](0007-recitation-audio-quran-foundation.md) | Recitation audio and timings from the Quran Foundation API, through our backend | accepted | 2026-11-26 |
| [0008](0008-analytics-and-crash-reporting.md) | Opt-in, purpose-limited analytics and crash reporting with Firebase | accepted, amended by 0038 and 0039 | 2026-11-26 |
| [0009](0009-app-identity.md) | App identity: `almuflihun`, application ID `app.almuflihun` | accepted | 2026-11-26 |
| [0010](0010-self-updating-apk.md) | The directly distributed APK updates itself | accepted, amended by 0038, 0041 and 0061 | 2026-11-26 |
| [0011](0011-architecture-from-sojourn.md) | Architecture and engineering setup reused from Sojourn | accepted | 2026-11-26 |
| [0012](0012-study-engine.md) | A Quran study engine: collections, advanced search, word study, related verses | accepted | 2026-11-26 |
| [0013](0013-mushaf-fonts-download.md) | The Mushaf: exact QPC page fonts downloaded once, Digital Khatt bundled as the fallback | accepted, amended by 0016, 0033 and 0036 | 2026-11-27 |
| [0014](0014-language-ready.md) | Arabic first, built ready for English | accepted | 2026-11-27 |
| [0015](0015-bundled-quran-database.md) | The Quran ships as one read-only database, built from the sources at compile time | accepted | 2026-11-27 |
| [0016](0016-mushaf-fonts-woff.md) | Mushaf page fonts are downloaded as WOFF, not WOFF2 | accepted, amended by 0033 | 2026-11-27 |
| [0017](0017-astronomy-engine-common-code.md) | Astronomy Engine, vendored as common Kotlin | accepted | 2026-11-27 |
| [0018](0018-design-v7.md) | Design v7 is adopted as a UI change; decided product behaviour stands | accepted | 2026-11-28 |
| [0019](0019-app-name.md) | The app is called «مجتمع القرآن» | superseded by 0026 | 2026-11-28 |
| [0020](0020-analytics-v7.md) | Analytics for design v7: remote settings, more events, zero-result searches; no A/B tests | accepted, amended by 0039 | 2026-11-28 |
| [0021](0021-rename-to-qurancommunity.md) | The codebase, application id and repository are renamed to `qurancommunity` | superseded by 0037 | 2026-11-28 |
| [0022](0022-design-v8.md) | Design v8: the owner review of 2 December, the search engine, and the community rules | accepted | 2026-12-02 |
| [0023](0023-reading-settings-mushaf-styles.md) | Reading settings: the Mushaf in QPC V2 or V4 (plain or tajweed), margins and page theme | accepted, §1 superseded by 0033 | 2026-12-04 |
| [0024](0024-recitation-playback-media3.md) | Recitation playback: Media3 behind a media session on Android, AVPlayer on iOS | accepted | 2026-12-04 |
| [0025](0025-recitation-timings-from-qul.md) | علي جابر's ayah timings from QUL, not Quran Foundation | accepted | 2026-12-04 |
| [0026](0026-albayt-courtyard-releases.md) | «البيت»: one courtyard of wings, built in four releases | superseded by 0036 | 2026-12-06 |
| [0027](0027-halaqat-live-rooms.md) | الحلقات: the house hosts communities' live recitation, voice only, on LiveKit | superseded by 0036 | 2026-12-06 |
| [0028](0028-desktop-app.md) | A desktop app for Windows and Mac, from the shared code, in release 2 | accepted, amended by 0036 | 2026-12-06 |
| [0029](0029-giving-and-meals.md) | Giving and meals: after the organization exists, private by design | accepted, amended by 0036 | 2026-12-06 |
| [0030](0030-licence-polyform-noncommercial.md) | The code is licensed for non-profit use only: PolyForm Noncommercial 1.0.0 replaces MIT | superseded by 0053 | 2026-12-06 |
| [0031](0031-v9-main-page-radio-moon.md) | Design v9 assets: the main page, «إذاعة القرآن», and the moon in release 1 | accepted, amended by 0032 and 0036 and 0038 | 2026-12-06 |
| [0032](0032-design-v9-r1.md) | Design v9 for release 1 is adopted: the yellow accent, two hizbs a day, Digital Khatt on cards | accepted, amended by 0033 and 0036 | 2026-12-06 |
| [0033](0033-one-printing-1405.md) | One printing: the Mushaf is مصحف المدينة 1405H, with its own fonts and lines | accepted | 2026-12-22 |
| [0034](0034-recitation-downloads.md) | Recitation downloads: a queue of surahs, run as a user-initiated transfer | accepted | 2026-12-22 |
| [0035](0035-voice-at-other-speeds.md) | The voice at other speeds: our own stretching (WSOLA) in place of Media3's Sonic | accepted | 2026-12-22 |
| [0036](0036-design-v10-final.md) | Design v10 is the final design: four places, the Quran as a research place, a radio and one live room | accepted, amended by 0038 and 0040, amended by 0054 | 2026-12-23 |
| [0037](0037-one-name-albayt.md) | One name: the app is «البيت», and `albayt` in code | accepted | 2026-12-23 |
| [0038](0038-design-v10-answers.md) | Design v10's answers: what the designer and the owner settled on 23 December | accepted, amended by 0041 and 0042 | 2026-12-23 |
| [0039](0039-usage-data-v10.md) | Usage data for design v10: what we measure, and how it becomes decisions | accepted, its screens' words amended by 0042, and when the lawyer reads by 0061 | 2026-12-23 |
| [0040](0040-roles-and-access.md) | Roles and access: who gives a role, and features opened for some people or for everyone | accepted, amended by 0041, amended by 0054 | 2026-12-23 |
| [0041](0041-round-2-and-the-apps-own-update.md) | Round 2's answers, and the app's own update from start to end | accepted, amended by 0042 and 0043 | 2026-12-23 |
| [0042](0042-design-v10-final-package.md) | Design v10's final package: round 3, the moon page, sizes, profile pictures, and the theme's measures | accepted | 2026-12-23 |
| [0043](0043-the-working-rhythm.md) | The working rhythm: checks by change, by version and by week, and two paces of versions | accepted | 2026-12-24 |
| [0044](0044-the-update-notification-downloads-in-a-foreground-service.md) | «حدّث» on the update's notification downloads in a foreground service | accepted | 2026-12-24 |
| [0045](0045-reminders-are-kept-on-the-phone-and-set-by-its-alarm.md) | Reminders are kept on the phone and set by its alarm clock | accepted, amended by 0054 | 2026-12-24 |
| [0046](0046-the-month-can-be-counted-from-the-full-moon.md) | The month can be counted from the full moon | accepted | 2026-12-24 |
| [0047](0047-months-are-named-by-their-order-in-the-year.md) | The moon's months are named by their order in the year | accepted | 2026-12-24 |
| [0048](0048-firebase-on-android-usage-counts-and-crash-reports.md) | Firebase in the Android app: usage counts and crash reports, and how an install is forgotten | accepted | 2026-12-24 |
| [0049](0049-the-word-that-a-version-is-published.md) | A phone is told at once when a version is published | accepted | 2026-12-24 |
| [0050](0050-search-results-in-three-forms.md) | A verse in a list and a surah's name are shown in one of three forms, printed by default | accepted | 2026-12-24 |
| [0051](0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md) | The player closes from its corner, and the dock keeps to the sound's own place | accepted | 2026-12-25 |
| [0052](0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md) | What is on air is worked out from a schedule and the clock, on the phone | accepted | 2026-12-25 |
| [0053](0053-the-work-serves-its-community-and-is-used-with-our-word.md) | The work serves its community, and any other use of it is with our word: PolyForm Strict 1.0.0 | accepted | 2026-12-25 |
| [0054](0054-accounts-roles-and-live-reminders-on-firebase.md) | Accounts, roles and the live's reminders live in Firebase; the voice server stays on the owner's Mac; a person can ask to become a reciter | accepted | 2026-12-26 |
| [0055](0055-the-lives-rules-run-inside-the-functions-as-javascript.md) | The live's rules run inside the functions as JavaScript, compiled from the same Kotlin | accepted | 2026-12-26 |
| [0056](0056-the-providers-full-name-is-kept-with-the-account.md) | The provider's full name is kept with the account, so that a search finds it | accepted | 2026-12-26 |
| [0057](0057-the-sign-ins-libraries-on-android.md) | The sign-in's libraries on Android (Firebase Authentication, Credential Manager, Google's id library), what each sends, and the two left out | accepted | 2026-12-26 |
| [0058](0058-the-voice-server-and-its-library.md) | The voice server is LiveKit on our own machine, with its libraries in the app: what each sends, what is switched off, what the service must do at "play" | accepted | 2026-12-26 |
| [0059](0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md) | The first voice is for phones on the house's Wi-Fi; the service's orders are fetched by a program on the Mac, which opens nothing to the internet | accepted | 2026-12-26 |
| [0060](0060-the-recitation-followed-by-tilawa-on-the-mac.md) | The recitation is followed by Tilawa, on the Mac beside the voice server, switched off until our own reciters are measured; a new ayah needs two words | accepted for the owner's own lives in early versions, 2026-12-28; proposed for everyone | 2026-12-27 |
| [0061](0061-google-play-first-as-a-closed-test-without-the-live.md) | Google Play begins as a closed test, without the live, signed with our own key | accepted; the copy of the key is given by the owner's own hand, in the console | 2026-12-29 |
| [0062](0062-the-daily-reading-three-times-a-day-with-an-alarm.md) | «تلاوة اليوم»: three recitations a day by hizbs, at the sun's times, with a notification or an alarm like the clock's; the place kept on the phone alone | accepted | 2026-12-30 |
| [0063](0063-design-v10-rounds-4-and-5.md) | Design v10's rounds 4 and 5 are adopted whole: the chat's reply, the live's page and «تلاوة اليوم» as drawn; the eight choices left to the owner are built to the designer's pick | accepted | 2026-12-31 |
| [0064](0064-the-alarm-rings-before-the-first-unlock.md) | The alarm of «تلاوة اليوم» rings before the phone's first unlock after a restart: its receiver and page in a process of their own, its small file where the phone reads before the unlock | accepted | 2026-12-31 |
| [0065](0065-widgets-in-the-apps-own-letters.md) | The widgets are plain Android views with our words drawn as pictures in the app's own font; drawn again on events, and by one alarm that wakes no phone; no Glance | accepted, amended by 0066 | 2026-12-31 |
| [0066](0066-each-widget-is-as-its-person-wants-it.md) | Each widget is drawn for its exact room, with its own colour, transparency and text size, and a settings page | accepted | 2027-01-01 |
| [0067](0067-round-6-study-wallpapers-and-clips.md) | Design v10's round 6: its corrections, then wallpapers, the study with its new search, and verses as a video, in seven early versions; a verse may be shared as a video too; study for early versions until the roots' data may be handed out | accepted | 2027-01-01 |
| [0068](0068-the-app-sets-the-phones-wallpaper.md) | The app sets the phone's wallpaper when it is pressed, and draws the twenty itself, for any screen; a phone that lets no app do so saves the picture | accepted | 2027-01-01 |
| [0069](0069-the-study-of-a-word-and-a-collection-is-a-study.md) | The study of a word: a place is one printed word, a form is a lemma with its marks; a collection is a study, in the tables it was in; «دراسة» is a module of its own, and closed in a version for everyone | accepted | 2027-01-01 |
| [0070](0070-an-advanced-search-is-built-in-steps-and-kept-in-a-study.md) | The advanced search is a place of its own, built in steps, with rules of its own (search-rules §11); its places are its first word's; «كما رُسمت» compares the letters the Mushaf draws; a search is kept as a word of a study, with no new table | accepted | 2027-01-01 |
| [0071](0071-the-simple-search-looks-for-the-phrase-first.md) | The simple search looks for the phrase first: a last word not finished counts as begun, and one mistake still brings the nearest ayahs | accepted | 2027-01-01 |
| [0072](0072-words-together-are-counted-when-asked-and-alike-means-four-words.md) | What stands beside a word is counted when its page opens and not stored; ayahs are alike when they share four words in a row, and the page says so; two words are compared by three searches | accepted | 2027-01-01 |
| [0073](0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md) | A person's findings keep every wording, one for each visit; questions, sections, ties and notes on roots stay on the phone; an owner's lock closes the ways to study and never what a person made | accepted | 2027-01-02 |
| [0074](0074-a-clip-is-made-on-the-phone-from-mp3qurans-recitation.md) | A clip of ayahs is made on the phone by its own coders, in the pictures the page shows, over mp3quran.net's recitation and its word times; every picture is read back and compared | accepted | 2027-01-02 |
| [0075](0075-the-simple-search-shows-what-is-attached-first.md) | The simple search shows the typed words with what is attached to them, in a row when they are several; an ending counts only where the word stays the same word | accepted | 2027-01-02 |
| [0076](0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md) | More reciters, one with each version: each with a table of its ayahs' times in the app, heard from mp3quran.net, downloaded from our own copy of the same files, each place standing in for the other | accepted | 2027-01-02 |
| [0077](0077-a-station-for-each-reciter.md) | A station for each reciter: its table from the times already in the app, chosen apart from the reciter of the Mushaf, the clock corrected by the host its sound comes from | accepted | 2027-01-02 |

## How these were decided

Question-and-answer rounds with the owner, one decision at a time, each with options, trade-offs and a recommendation, starting 2026-11-26.
