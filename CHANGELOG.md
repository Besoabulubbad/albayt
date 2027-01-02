# What each version brought

The history of the work, newest first. [STATUS.md](STATUS.md) says what is being done now and what is left; when a version is no longer the newest, its block moves here unchanged. The words are those written at the time, so "the newest" in a block means the newest then.

## Versions and stages, newest first

**Version 0.46.1** (2 January 2027, for early versions).

A third reciter, محمود خليل الحصري ([listening](docs/specs/screens/listening.md), [ADR 0076](docs/adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md)).

- **The whole Quran in the voice of محمود خليل الحصري,** each ayah lit as it is recited, measured in the sound as the one before ([testing/recitation.md](docs/testing/recitation.md)). It is heard from mp3quran.net and downloaded from our own copy, each standing in for the other.
- **A station of the same voice** in the radio, one whole reading of the Quran in under 43 hours.
- **An ayah said twice in a row stays lit for both sayings.** In this recitation it is الصافات ١٥١.
- **A recitation runs through the whole Quran and begins again,** until «استمع حتى» is given an end: the surah's, the hizb's or the quarter's.
- **Not yet seen on a real phone:** any of the above.

**Version 0.46.0** (2 January 2027, for everyone, on the general supervisor's word).

Everyone was on 0.27.0. 0.46.0 brings them the work since, and is the code of 0.46.1 without the live's sound, and with «دراسة» closed: the roots' data has no written leave yet ([ADR 0069](docs/adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md)). New to them, besides what is below:

- **Two reciters more, and a radio station for each.**
- **A search that opens on a word with what is attached to it,** and ranks the phrase that was meant first.
- **Verses as a video, and wallpapers,** made on the phone.
- **Widgets and shortcuts,** each widget with its own settings; the Moon's page with the sky's light and its stars.
- **The app's pages in English** for whoever chooses it. Nobody with good English has read them yet: the general supervisor chose to send them so.
- **Notes and bookmarks never lost in silence,** and a recitation that waits for its connection and goes on.

**Version 0.45.1** (2 January 2027, for early versions).

The reciter at hand, and a radio for each ([listening](docs/specs/screens/listening.md), [ADR 0077](docs/adr/0077-a-station-for-each-reciter.md)).

- **In the Mushaf, a press on the reciter's name in the player bar chooses another,** and the recitation goes on from the same ayah. The same choice is in an ayah's «المزيد», before anything plays.
- **Every reciter has a station.** «المحطة» on the radio's page opens them, each with the surah it is on now. A station is joined where it is, and the last one chosen is kept.
- **The station and the reciter of the Mushaf are two choices.** Neither changes the other. The widget names the station that is heard, and its settings offer them all.
- **A radio whose sound does not come from one place asks the other,** as the recitation does.
- **Not yet seen on a real phone:** any of the above.

**Version 0.44.1** (2 January 2027, for early versions).

A second reciter, محمد أيوب, and the place to choose ([ADR 0076](docs/adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md), [listening](docs/specs/screens/listening.md)). One more comes with each version after it.

- **«القارئ»** is the first listening row of «إعدادات القراءة», and is in «التنزيلات». It is one choice for the whole app.
- **Chosen while a recitation plays, it goes on with the other reciter** from the start of the ayah being recited.
- **The whole Quran in the voice of محمد أيوب,** each ayah lit as it is recited. Where each of the 6,236 begins and ends was measured in the sound ([testing/recitation.md](docs/testing/recitation.md)).
- **Two places hold the sound:** mp3quran.net, and our own copy on GitHub, from which a surah is downloaded. When one does not answer, the other is asked.
- **What was downloaded of علي جابر stays** and is there when that reciter is chosen again. The radio and the clips keep the same voice, as before.
- **Not yet seen on a real phone:** any of the above.

**Version 0.43.1** (2 January 2027, for early versions).

The search opens on a word with what is attached to it ([ADR 0075](docs/adr/0075-the-simple-search-shows-what-is-attached-first.md), [the rules](docs/specs/search-rules.md)).

- **«وما اتصل بها» comes first, for every search.** «صلاه» opens on 63 ayahs and not on one. «كما كتبتها» stands beside it with its own count, one tap away.
- **For several words too:** they stay in a row, and each may have a letter, the article or a pronoun attached to it.
- **It stays the same word.** «اللهم» no longer brings «لهم», nor «الذل» «ذلك», nor «عباد» «عبادة».
- **Proven over the whole Quran,** every reading a chip opens as well as the first, and the ayah that was meant is found as often as before or more in all but one of the nine ways of typing ([testing/search.md](docs/testing/search.md)).
- **Not yet seen on a real phone:** any of the above.

**Version 0.42.1** (2 January 2027, for early versions).

Verses as a video, the last of the designer's sixth round ([ADR 0074](docs/adr/0074-a-clip-is-made-on-the-phone-from-mp3qurans-recitation.md), [the page](docs/specs/screens/clip.md)).

- **«شارك» asks which:** the text, as before, or «مقطع فيديو». It is in an ayah's ⋮ in a study too.
- **The clip** is the whole ayah in its printed letters, in the voice of علي جابر, each word lit as it is said. Six designs, three shapes, up to three minutes.
- **It is made on the phone,** and leaves it only where its maker sends it. The name at its end can be turned off.
- **Proven over the whole Quran:** each of the 77,432 words has its time, and every ayah was set in every shape with no word missing, cut or on another ([testing/clips.md](docs/testing/clips.md)).
- **On Android.** The iPhone still shares text.
- **Not yet seen on a real phone:** any of the above.

**Version 0.41.1** (2 January 2027, for early versions).

Findings, and the lock: the last version of «دراسة» ([ADR 0073](docs/adr/0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md), [a study](docs/specs/screens/shelf.md), [the pages](docs/specs/screens/study.md)).

- **A study asks a question,** and its ayahs are put in sections, from the study itself, from the Mushaf and while a word is walked place by place.
- **«الخلاصات»:** what a person concludes, in their own words, resting on ayahs of the Quran, each with the word that is meant. Every earlier wording is kept and can be brought back.
- **«دراسات متصلة»:** studies tied to each other. **«صدّر نصًّا»** gives a whole study as text, every ayah whole with its place.
- **«في دراساتي»:** everything a person wrote or kept about one ayah, in one place.
- **«اللغة»:** a word's root, its form and the root's forms, and the person's own note on the root, which every word of the root shows.
- **The lock:** an owner closes «دراسة», opens it for some or for everyone, and each phone follows. What a person made is never closed.
- **All of it stays on the phone,** and what was kept before the update is read back after it, from every published version.
- **For early versions alone,** like the rest of «دراسة».
- **Not yet seen on a real phone:** any of the above.

**Version 0.40.1** (2 January 2027, for early versions).

Words together, the third version of «دراسة» ([ADR 0072](docs/adr/0072-words-together-are-counted-when-asked-and-alike-means-four-words.md), [the pages](docs/specs/screens/study.md)).

- **«الجوار»:** what stands right before a word, right after it, and with it in the ayah, each with its count and a press away from its places, both words lit.
- **«قارن كلمتين»:** two words by their numbers, and three lists: the ayahs they share, and those each has alone.
- **«المتشابهة»:** the ayahs that share four words in a row or more with the one being studied, with what is shared lit.
- **«الآيات المتشابهة»:** every such run in the Quran, the longest first.
- **Mended in the word data:** «مَن» stood under «مِن», so the page of «مِن» counted 835 places that are not its own. Each now has its own page; fourteen words more went back to their own names.
- **Proven over the whole Quran:** the neighbours of every form, the ayahs like every ayah and every run, counted a second time from the sources.
- **For early versions alone,** like the rest of «دراسة».
- **Not yet seen on a real phone:** any of the above.

**Version 0.39.1** (1 January 2027, for early versions).

The simple search looks for the phrase first ([ADR 0071](docs/adr/0071-the-simple-search-looks-for-the-phrase-first.md)), from what the general supervisor met on a phone that day.

- **An ayah remembered with one mistake is found:** a word wrong, left out or too many, or a letter wrong. The page says that these are the nearest ayahs, and the words apart are one press away.
- **A last word not yet finished counts as begun,** from its first letter, so the list does not fill with other ayahs while it is typed.
- **Measured over the whole Quran:** words of every ayah, typed in nine ways people type them, and how often the ayah they came from is found ([testing/search.md](docs/testing/search.md), "Intention").
- **A recent search that is pressed** has the cursor after its last letter.
- **A verse that is copied or shared** stands between the brackets it has in print, with its place in square ones under it.
- **Not yet seen on a real phone:** any of the above.

**Version 0.38.1** (1 January 2027, for early versions).

The new advanced search, the second version of «دراسة» ([ADR 0070](docs/adr/0070-an-advanced-search-is-built-in-steps-and-kept-in-a-study.md), [the pages](docs/specs/screens/study.md)).

- **A search built in steps:** a word, how it is taken, words with it and how they stand to it, where, and what is left out. The button counts as it is built.
- **«بأي صورة؟»:** as typed, by its vowel marks, as the Mushaf draws it, in every form, or by its whole root, each with its count before it is chosen.
- **One result, four ways to look:** in the Mushaf's order, by surah, by form, by writing.
- **Nothing found is not the end:** the nearest searches that do find something, each with its count.
- **A search is kept in a study,** or its ayahs are, and it is walked place by place.
- **«الرسم»:** every way the Mushaf writes a word, with its places.
- **Proven over the whole Quran:** every writing, form and root, and 8,000 searches at random, counted a second time from the sources.
- **For early versions alone,** like the rest of «دراسة».
- **Not yet seen on a real phone:** any of the above.

**Version 0.37.1** (1 January 2027, for early versions).

«دراسة», the first of its four versions: a word and its places ([ADR 0069](docs/adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md), [the pages](docs/specs/screens/study.md)).

- **An ayah and its words:** each with its root and how many places it has, from «ادرس» in the reader.
- **A word and its places:** every one in the Quran, by surah, and its root with all its forms. From the search, «ادرس هذه الكلمة».
- **«موضعًا موضعًا»:** the places one at a time, each with the ayah before it and the one after, and it goes on later from where it stopped.
- **«مجموعاتي» are «دراساتي»:** everything kept in them is as it was, and a study holds words as well as ayahs.
- **A count put right:** a call that the Mushaf prints joined to its word was counted as two places in the search. It is one.
- **For early versions alone,** until there is written leave for the data of the roots.
- **Not yet seen on a real phone:** any of the above.

**Version 0.36.1** (1 January 2027, for early versions).

Wallpapers that go with the widgets, the second of the designer's sixth round ([ADR 0068](docs/adr/0068-the-app-sets-the-phones-wallpaper.md)).

- **«الخلفيات» in الإعدادات:** twenty, in the widgets' own four colours, drawn for the phone's own screen ([account.md](docs/specs/screens/account.md)).
- **Each is seen whole, with the widgets on it,** before it is chosen. Then «أين تكون؟»: the home screen, the lock screen, or both.
- **The widgets take its colour** at the same press, unless that is turned off.
- **From a widget's settings,** «خلفية تناسب هذا اللون» opens those of its colour ([outside.md](docs/specs/screens/outside.md)).
- **Not yet seen on a real phone:** any of the above.

**Version 0.35.1** (1 January 2027, for early versions).

The designer's sixth round, its corrections ([ADR 0067](docs/adr/0067-round-6-study-wallpapers-and-clips.md)).

- **The widgets:** words stay readable however clear the ground is, each colour is seen before it is chosen, the radio's ring turns while the sound is on its way, and its dial fades with no connection ([outside.md](docs/specs/screens/outside.md)).
- **«ابدأ من حزب آخر»** shows where the person is, among the sixty.
- **A recitation whose connection was cut** says that it goes on by itself.
- **The announcement's page** says when a line was sent, and from when another may be. It needs the service's side, which is not on the real service yet.
- **For moderators:** a report about a person is closed with «أغلق البلاغ», and «أخرِج» is in the colour of what cannot be taken back.
- **In English:** three sentences.
- **Not yet seen on a real phone:** any of the above.

**Version 0.34.1** (1 January 2027, for early versions).

A repair of the moon's sky, found on the owner's phone ([moon.md](docs/specs/screens/moon.md)).

- **The stars are there while the moon is down.** From its setting to its next rise the Moon page and the moon's widget showed none. They are now those it will rise among. Held by a test over every hour of a month, from five places.
- **The widgets' «ورقي» is the Mushaf page's paper** as it is since 30 December 2026.

**Version 0.33.1** (1 January 2027, for early versions).

The widgets, larger and made one's own ([outside.md](docs/specs/screens/outside.md), [ADR 0066](docs/adr/0066-each-widget-is-as-its-person-wants-it.md)).

- **Words and drawings fill the room** the home screen gives each widget.
- **قُرآن's has «تلاوة اليوم»:** the hizb in hand, the page to go on from, and the next recitation's time. A press opens that page.
- **The radio's keeps its dial, with a smaller button.** The button plays; everything around it opens the radio's page.
- **The moon's is the Moon page's sky:** the moon leaning and lit as it is seen from the person's city, among the real stars.
- **Each has its settings,** by the radio's gear or a long press: colour, transparency, the size of its words, and what it shows, seen over the person's own wallpaper before it is kept.
- **Not yet seen on a real phone:** any of the above.

**Version 0.32.1** (1 January 2027, for early versions).

The moon on its page is the one outside ([moon.md](docs/specs/screens/moon.md)).

- **It leans and is lit as it is seen from the person's city,** and turns through the night as it rises, crosses and sets; so does the small moon at the head of the main page. Held to JPL Horizons over a month from three places: the surface within a tenth of a degree, the light within a fifth.
- **The stars around it are the real ones,** with the five planets, where they stand from the moon at that moment. They keep clear of every word.
- **The line around it is gone** on a dark ground, and its light thins out past the ends of the lit edge instead of stopping there.
- **Not the sky's own:** the moon is drawn some thirty times larger than it is among these stars, and the page shows them by day too.
- **Not yet seen on a real phone:** any of the above.

**Version 0.31.1** (1 January 2027, for early versions).

An announcement that reaches the phones, a reason for what fails, and an app that is easier to hear.

- **The announcement line can be sent as a notification.** An owner presses «أرسله تنبيهًا» under the line, answers one question, and it reaches whoever is signed in and lets the app notify. The same words are sent once, and one line a day ([account.md](docs/specs/screens/account.md), O8). A phone on an earlier version is told nothing.
- **What fails says why:** the moon's place, the update, and the first download say their own reason and what to do ([errors.md](docs/specs/errors.md), versions 7 to 9).
- **With a screen reader:** a night of the month can be chosen, a chip says whether it is chosen, a row is heard as one, and what closes a sheet has a name. Every page is now held to this where its picture is drawn.
- **Looked at on an emulator:** the app on its side with a camera cut-out and the keyboard, on a tablet's screen, and what the usage counts really send ([the tracking plan](docs/analytics/tracking-plan.md)).
- **Not yet seen on a real phone:** the announcement's notification arriving, and any of the above.

**Version 0.30.1** (31 December 2026, for early versions).

What a person keeps, and what they listen to, survive a phone that is full, a file that is damaged and a network that goes ([errors.md](docs/specs/errors.md), versions 6 and 3).

- **Notes, bookmarks and collections are never lost in silence.** On a phone with no room, what was typed stays where it was typed, and the reason is said. A damaged file is read back into a new one, and the person is told if something is missing. A newer version's file is left as it is, under a page that leads to the update.
- **A recitation that loses its connection waits, and goes on by itself** from the ayah where it stopped, when the connection is back within five minutes. After that it says that it stopped.
- **A downloaded surah whose file is damaged** plays from the network, and its row in «التنزيلات» says so.
- **In English:** the question subjects a house begins with, and from this version on the line that says what a version brings.
- **Not yet seen on a real phone:** any of the above.

**Version 0.29.1** (31 December 2026, for early versions).

The app's own pages in English, beside the Arabic, which stays the main language ([the study](docs/research/english.md), [ADR 0014](docs/adr/0014-language-ready.md)).

- **A phone the app is newly put on is asked first:** «بأي لغة تكون الصفحات؟», «العربية» or "English". One press opens the app in it.
- **Whoever has the app stays in Arabic,** and may change in الإعدادات, in its first row, «اللغة». Every page changes at once, and the notifications, the widgets and the alarm's page with it.
- **The Quran is not touched:** its text, the printed page and what is printed on it, and the search are in Arabic in both. No translation of the meanings is offered.
- **The surahs and the cities** are named in Latin letters on the English pages.
- **An email reads as it is typed** in the fields of the Arabic pages too.
- **Not yet in English:** the subjects of a question, the line that says what a version brings, and what the phone's own launcher shows. **Not yet done:** the reading of the English by somebody whose English is good, which this version is for.

**Version 0.28.1** (31 December 2026, for early versions).

The app outside its own window: three widgets for the home screen, and four shortcuts on its icon ([the page](docs/specs/screens/outside.md)).

- **قُرآن's widget:** the search, the index, the parts and المرجعيات, one press away. Made taller, it keeps the last three searches, or الكهف, يس and الملك before any.
- **The radio's widget** plays and stops in its place, with the app closed too. Made wider, it names the surah on air and the one after it, with no connection needed to know them.
- **The moon's widget:** tonight's moon as it stands in the sky, its night, and when it rises and sets over the chosen city.
- **A long press on the app's icon:** «ابحث في القرآن», «الفهرس», «إذاعة القرآن» which begins the sound, and «تلاوة اليوم».
- **They follow the phone,** light or dark, and its size of text as far as their room allows. They are drawn again when what they say changes, and wake no phone for it.
- **Tried on an emulator** (Android 17). **Not tried on a real phone,** another maker's home screen, or with a screen reader's voice.

**Version 0.27.0** (31 December 2026, for everyone).

Everyone was on 0.19.1 until 31 December 2026. By the general supervisor's word of that day 0.27.0 brings them the work since, the live's sound and the sign-in excepted. It is the code of 0.26.0; 0.27.1 is the same with the live of one house, for early versions ([release.md](docs/guides/release.md#a-version-with-the-live-of-one-house)).

- **«تلاوة اليوم»** ([its page](docs/specs/screens/daily-reading.md)): three recitations a day by the hizb, at times that follow the sun, with a notification or an alarm for each; it goes on from where the person stopped, and may begin from any of the sixty hizbs.
- **The Mushaf's light page is the cream of سورة الفاتحة's.** The page keeps its size around large text, stands in its place from the first moment after a search, and has its printed shape on a phone that folds.
- **A recitation whose sound fails stays at its ayah and says why.** An update goes on downloading when the app is left, says its true cause when it stops, and its notifications have a switch.
- **A screen reader** passes over the pause marks and says where a quarter begins and where a prostration is.
- **Not tried on a real phone:** the alarm's sound, which the emulator does not give, and a phone maker's own rules for what runs in the background.

**Version 0.26.0** (31 December 2026, for early versions).

The live has its moderators, and «تلاوة اليوم» begins from any hizb.

- **Whoever runs a live and does not recite has the tools for it on the listener's page** ([the moderator's tools](docs/specs/screens/live.md)). The ayah everyone sees goes on, back, or to an ayah that is named and seen first («اذهب إلى آية»). The reciter is nudged at the ayah or at one word, and nobody else knows: his phone vibrates, the word has a wavy line on his page, and one line says who nudged. Requests to join are answered, a person is muted, taken down or removed, a message is deleted, and a flag shows what was reported, with what may be done about each.
- **While the reciter is cut off** a moderator opens and closes the chat, and may end the live for everyone.
- **Tried on an emulator** (Android 17) over the service run on the Mac, with a reciter and up to four listeners as programs: three scripted drives, one from the reciter's side. **Not tried on a real phone,** the vibration above all.
- **«ابدأ من حزب آخر» opens the Mushaf's sixty hizbs under its thirty juz,** at the one in hand, and asks once before the place moves ([«تلاوة اليوم»](docs/specs/screens/daily-reading.md)). A finished hizb's «أتممت الحزب» goes once another is taken.

**Version 0.25.6** (31 December 2026, for early versions).

One thing, which the trial of «تلاوة اليوم» left owed.

- **The alarm rings on a phone that restarted and was not unlocked yet** ([«تلاوة اليوم»](docs/specs/screens/daily-reading.md), "The alarm («منبّه»)"; [ADR 0064](docs/adr/0064-the-alarm-rings-before-the-first-unlock.md)). A phone that restarted in the night and stayed locked did not ring at dawn: Android starts nothing of an app before the first unlock unless the app says it may, and nothing of the app's files can be read then. The alarm now lives apart from the rest of the app: its receiver and its page run in a small process of their own, in which nothing else of the app is started, and what it needs is kept where the phone reads before the unlock (the alarms to come with the words they show, the words of the answers, and the size of text of its page; nothing more). «اقرأ الآن» asks for the unlock as before, and the app opens after it. A person's alarms are kept across the update.
- **Tried on the emulator** (Android 17): an alarm set in 0.25.5, updated, a PIN set, a restart left locked. The alarm was set again with only the alarm's process running, lit its page over the lock at its minute, and each of its three answers did what it says; with the text at 150% the page was at that size.
- **Not tried on a real phone yet,** and not heard: the emulator is silent. A phone maker's own rules for what runs after a restart are not Android's. A fault in the alarm's small process is not in the crash reports.

**Version 0.25.5** (31 December 2026, for early versions).

Three faults mended. Each was found by trying the app as it is used, or by a check that failed once and was not let pass.

- **A recitation asked for on a slow connection stays at its ayah** ([listening](docs/specs/screens/listening.md), "A sound that fails"). On Android the wait for a sound's file ended after twenty seconds whatever the player said; on an emulator with its connection slowed, the page then went to the surah's first ayah. The file is now waited for as long as the player says it is fetching it, and anything the person presses ends the wait. Tried again the same way: the place stayed at its ayah, and the line said «لا اتصال الآن.» there when the player gave up.
- **An update that stops says its true cause** ([the shell](docs/specs/screens/shell.md), "Two reasons more"). A place that refuses the file was said as «لا اتصال الآن.» on a phone that is connected: it is «الخدمة لا تستجيب الآن ، حاول بعد قليل.». An install the phone blocked said nothing: it is «لم يسمح هاتفك بتثبيت التحديث.» with «ثبّت». A file Android will not put in the app's place was fetched again to end the same way: it is kept, and said as what the app did not expect.
- **A reciter who opens the app while their live is on air always has the line back to it** ([ذِكر](docs/specs/screens/dhikr.md), under the reciter's line). The page of lives read the schedule in two places, and the older reading could end last and stay, without «بثك مباشر الآن» until the next minute's asking. Found by a check that hung once; a new test lets the readings end in every order.
- **Not tried on a real phone yet:** none of the three. A file that opens after a long wait and then plays was not seen: the emulator's slowed connection delivered nothing in the end. None of the update's three new ends can be produced on a device at will; tests plant each. The iPhone's player still waits twenty seconds at most.

**Version 0.25.4** (31 December 2026, for early versions).

One more of the designer's answers to round 4 ([ADR 0063](docs/adr/0063-design-v10-rounds-4-and-5.md)), and a fault of 0.25.3 mended.

- **The update's notification takes up a download when the person leaves the app** ([the shell](docs/specs/screens/shell.md), "A download that is under way"). A download the person started goes on with the app off the screen: the notification shows its percent, then «تحديث البيت جاهز» with «ثبّت», or «تعذّر تحديث البيت» with its cause. It goes when the app is opened, where the main page's line says the same. Tried on an emulator with Android 17.
- **A recitation that cannot begin for want of a connection stays at its ayah** ([listening](docs/specs/screens/listening.md), "A sound that fails"). 0.25.3 said «لا اتصال الآن.» and went to the surah's first ayah, and play pressed again after a lost connection began from there. Found by trying 0.25.3 on an emulator with its network cut; tried again with the change: it stops at its ayah, says why, and goes on from that ayah when the connection is back.
- **Not tried on a real phone yet:** neither of the two. A phone maker's own rules for work in the background are not Android's. The iPhone's pictures wait for the weekly run.

**Version 0.25.3** (31 December 2026, for early versions).

Three more of the designer's short answers ([ADR 0063](docs/adr/0063-design-v10-rounds-4-and-5.md)).

- **A recitation whose sound fails stays where it stopped, and says why** ([listening](docs/specs/screens/listening.md), "A sound that fails"). The dock, and the player bar in the Mushaf, stay and say the cause in their second line: no connection, a connection lost, a service that does not answer, a recitation no longer at its source, or a file kept on the phone that is damaged. The button is play, and it goes on from the ayah where the sound stopped. «الاستماع غير متاح بعد» is gone from the app.
- **A line that offers «أعد المحاولة» waits** ([ذِكر](docs/specs/screens/dhikr.md), "How long the line stays"). On ذِكر the line that a reminder was not kept stays until it is pressed, until the page is left, or until the schedule says nothing is left to mend. Its lines with nothing to press go by themselves after six seconds.
- **The radio's time left moves under its label** where the two no longer share a line, in the radio's settings.
- **Not built with it:** the count of a failed sound by its cause (the tracking plan's owner reads it first), and a damaged file is not yet said on its row in «التنزيلات».
- **Not tried on a real phone yet:** none of the three, and a failed sound was not heard with its connection cut. The iPhone's pictures wait for the weekly run.

**Version 0.25.2** (31 December 2026, for early versions).

What the designer's answers to round 4 still asked of pages that are built ([ADR 0063](docs/adr/0063-design-v10-rounds-4-and-5.md)), and four of the short answers.

- **«تحديثات البيت» in الإعدادات** ([the account's pages](docs/specs/screens/account.md)). A switch under the update's row says whether the app tells of a new version and of a finished update by itself. Turned on where the phone has not given its leave, it brings the sheet that asks first; where the phone refuses, the row says so and leads to the phone's settings. Turned off, the app tells of neither. A download the person started keeps its own notification.
- **Around the Mushaf's page, large text no longer makes the page smaller** ([the reader](docs/specs/screens/reader.md), "Large text around the page"). Where the page is fitted to its height, every bar around it is as tall as at 100%, and its words grow only as far as that height holds, to 130% at most; every button keeps its whole target. The page's letters are the same size at 100%, 130% and 200%. This was the page check's last known fault: a whole run now finds none on any of the 604 pages.
- **What a screen reader is told on the Mushaf's page** ([testing the Quran](docs/testing/quran.md), "Screen readers"). The pause marks are passed over; an ayah the print opens with the quarter's sign says «بداية ربع حزب» after its name, and one it closes with the prostration's sign says «موضع سجدة» after its words; the ayah that is heard says «تُتلى الآن» first, and never by itself. Proven on every word and on all 604 pages. The verse data and what is drawn are as they were. Not heard with TalkBack on a phone yet.
- **The Moon's words where the sky gives nothing.** The month, the moon with the sun and the next crescent say why they are empty where the sun does not set, and a dash in the card of three is heard as «لا شروق اليوم».
- **Short answers.** A phone with no Google Play services is told so in the sign-in sheet. A failed page's way back is a button of words under the outlined one. A failure that belongs to no page is the dark line with its mark, for six seconds.
- **Found in the verse data, and left for the general supervisor:** the print writes the quarter's sign at الحجر 49, and the table of quarters the app reads has that quarter at الحجر 50, the one place of the 240 where they differ.
- **Not tried on a real phone yet,** and the iPhone's pictures wait for the weekly run.

**Version 0.25.1** (31 December 2026, for early versions; 0.25.0 is left free for a version for everyone).

The designer's answers to round 5 came on 30 December 2026 ([ADR 0063](docs/adr/0063-design-v10-rounds-4-and-5.md)): everything built that month without a drawing was drawn, and this version is those drawings built.

- **«تلاوة اليوم» as drawn** ([its page](docs/specs/screens/daily-reading.md)). The card on ذِكر says the hizb in hand and the next recitation. The first opening shows the three recitations with their times and one «ابدأ». The day has a ring of page marks around the hizb. The Mushaf has the reading's own two bars and closes when a hizb is finished, with «أتممت الحزب ٣» and «اقرأ من الحزب ٤ الآن». The times are a page of their own, «أوقات التلاوة», also reached from الإعدادات; a recitation's time is set on the phone's own clock. The alarm's page is always dark, with the sun against the horizon.
- **The chat of a live as drawn** ([the live's page](docs/specs/screens/live.md), "The chat"). A long press on a message opens its menu, one sheet with the message at its head and «ردّ» first and alone; the ⋮ opens the same. What a message answers is one box inside it, with the answered person's picture, and the same box stands over the field while a person answers. A press on it leads to the answered message, which is marked for a moment. A name is chosen from a short list over the field. The chat says once how a message is answered, and tells one who writes too fast to slow down, with their words back in the field.
- **The live's page as drawn.** «في البث» says what is recited as a row, then who is on the stage, three by three, and how many listen at its foot. A connection that is cut is said on the tint for as long as it lasts, and no longer covers the hand and the question; the return is the dark line over the foot, for the reciter too, whose bar keeps its state and its clock in sight. The ring and the bars of a voice rise at once and fall gently.
- **The recited verse keeps its place through a cut** (the general supervisor's rule of 30 December 2026). The drawing puts the cut's line under the bar and moves the page down; while the live is recited the line has the stage's strip's room instead, and nothing moves.
- **The main page** has its two doors a little above the middle, in the thumb's reach.
- **The app's icon and the opening mark** are redrawn inside Android's safe circle.
- **Left to the general supervisor, and built as the designer chose until they say otherwise:** the ⋮ kept beside the long press; «لم يعجبني» counted only for those who run the live; one hizb to a recitation, with «اقرأ من الحزب ٤ الآن»; no line tying the hizb to the live; the page named «أوقات التلاوة»; all three recitations beginning as a notification; the alarm's page always dark; the main page's doors above the middle.
- **Where the app keeps its own:** «الصباح» is twenty minutes after sunrise, the Mushaf's light page is the cream chosen on 30 December 2026, and a notification is heard.
- **Not tried on a real phone yet,** and the iPhone's pictures wait for the weekly run.

**Version 0.24.1** (30 December 2026, for early versions).

- **«تلاوة اليوم» opens** (the general supervisor, 30 December 2026; [ADR 0062](docs/adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md), [its page](docs/specs/screens/daily-reading.md)). Its card on ذِكر is a button now, and behind it is a page of its own: the hizb in hand and where the person stopped, «ابدأ» or «تابع من الصفحة», the day's recitations with their times, and the whole reading as sixty hizbs.
- **Three recitations a day, «الفجر», «الصباح» and «المساء»,** a hizb at each. Their times follow the sun over the city of the Moon's page (before the light, a little after sunrise, at sunset) and move with it day by day; a time set by hand stays until «عُد إلى وقت الشمس». A person may add times of their own, six in all, and turn any off. «حزبان في اليوم: تختم القرآن في شهر.» is said once, with «لا نعدّ الأيام التي فاتتك.»; nothing is counted against anybody.
- **Each recitation calls as the person chose:** not at all, with a notification that is heard, or with an alarm. The alarm is the app's own, set as the phone's next alarm: at its minute it lights a locked and sleeping phone with a page of its own (the sun where it stands, the time, the hizb and the page it goes on from) and sounds until it is answered: «اقرأ الآن», «بعد عشر دقائق», «ليس الآن». Nothing calls before the first «ابدأ».
- **The Mushaf has a mode for it.** A bar under the page says «الحزب ٣ ، الصفحة ٤ من ١٠»; a page is counted when it is turned; «توقّف هنا» keeps the place, and the last page has «أتممت الحزب». Wherever the person stopped is where every door opens again: the card, the page, a notification, the alarm.
- **Kept on the phone only,** and said in «ما نحفظه عنك» and on the privacy page: the place, the times, what was read today. Nothing of it is counted or sent.
- **A real alarm was fired on an emulator before this version,** its clock moved through a whole day: on a locked, sleeping phone at its minute; each of the three answers; with the app open, in the background and ended; over a phone in use; unanswered (quiet at five minutes); found late (twenty minutes: silent; five: it rings); after an update of the app and after a restart. The day was filmed. Four faults were found that no test had shown, and mended: «اقرأ الآن» on a locked phone opened nothing; a press that reached an ended app opened the main page; the notification came silent; an unanswered alarm could ring minutes past its five.
- **One fault found and owed:** after a restart, the alarms return when the phone is first unlocked, not before ("Owed", below).
- **The iPhone** has the page, the times and the mode in the Mushaf, and no call of either kind yet: the iPhone app does not remind at all so far.

**Version 0.23.3** (30 December 2026, for early versions).

- **The Mushaf's light page is the cream of الفاتحة's page** (the general supervisor, 30 December 2026: "in quran light mode, I need to change the background color similar to الفاتحة yellowish"): every light page now has the paper that is inside the frame of the first two. The dark page is as it was.
- **Sent without the version's check and without the update's trial,** on the general supervisor's word for this one change ("No need to test just change it and send the update"). The pages' pictures were recorded again right after it and looked at: 331 of them changed, in the reader, the reciter's page and the design system, by the paper alone.

**Version 0.23.2** (30 December 2026, for early versions).

- **A long press on a message of the chat opens what may be done with it,** «ردّ» first (the general supervisor, 30 December 2026, of the reply of 0.23.1: "not nice and obvious and hard. It should be long press and easy to tell whom replying to whom"). The ⋮ stays for whoever looks for it.
- **What a message answers stands inside it,** under its writer's name: the mark of an answer, the answered person's name and one line of their words.
- **The reply's final look is asked of the designer** (round 5, handed to the general supervisor the same day, with everything else the app has that the board does not draw).
- **The live's functions were deployed to the real project** on 30 December 2026, on the general supervisor's word, so what 0.23.1 brought to the chat (an answer, a name, «أعجبني», «لم يعجبني») now shows.

**Version 0.23.1** (30 December 2026, for early versions; 0.23.0 is left free for a version for everyone).

- **A message of the chat answers another** (the owner, 30 December 2026: "You did not add reply to a message in the chat with mentions"). «ردّ» is the first row of a message's ⋮; the answered words stand over the answer, and a press on them goes to that message.
- **A person is named after «@»,** chosen from a row over the field, and marked in the message. A message that answers this person or names them says so beside its time. No notice and no sound follow.
- **«أعجبني» at a message's end,** with how many said it; **«لم يعجبني» in its ⋮,** which reaches those who run the live alone. Nobody is told who said either.
- **«في البث» says who is heard, in words,** and what is recited («الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢»).
- **A listener's page comes back by itself** after its network was cut, and an ayah that was cut says so.
- **The chat follows again** after a press to its end, and the reciter's room keeps its place.

*Waits for the service:* an answer, a name, «أعجبني» and «لم يعجبني» show once the live's functions are deployed to the real project, which is the general supervisor's word to give. Until then the app shows none of the four, and everything else is as before.

**Version 0.22.1** (28 December 2026, for early versions; 0.22.0 is left free for a version for everyone).

- **The ayah follows the reciter by itself** (the owner, 28 December 2026: "I would like to give it to me on an update ready to use"). A program on the machine that holds the voice server hears the reciter, and every phone in the live moves from ayah to ayah with the recitation. On the reciter's own phone the page goes with it, and turns by itself.
- **A person's word stands.** An ayah pressed by the reciter or a moderator is on every phone at once, nothing heard before it undoes it, and the following goes on from there. When the program loses the place, the last sure ayah stays and the page says so. In a break nothing moves.
- **It is on where that program was started** ([ADR 0060](docs/adr/0060-the-recitation-followed-by-tilawa-on-the-mac.md), for the owner's own lives), and the place is moved by hand everywhere else. Nothing of a voice is written down: the program keeps which ayah it took, when, and which ayahs were put by hand.
- **A live is heard beside the rest of the app** ([live-heard-beside.md](docs/specs/live-heard-beside.md)): from its card on ذِكر with «استمع», or by going back from its page. A line at the foot of the other pages says the ayah and stops it.
- **Whoever spoke in a break hears the recitation from its first word.** Until now they missed its first two seconds, while their phone came back as a listener's.
- **A voice server that stops and starts in the middle of a live** gives its people their room back by itself.

**Version 0.21.2** (28 December 2026, for early versions).

- **The live has its sound in early versions** (the owner, 28 December 2026: "send the version online man I want to update other phones and test"; [ADR 0059](docs/adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md), amended). Until now each phone was given it by a cable. It is heard on the Wi-Fi of the house the voice server is in; elsewhere the page says that the sound could not be reached.
- **A listener's phone is told of a break by the sound's own room.** A phone without the sound is in no room and asks every ten seconds, so what the reciter did showed late on it (the owner, the same day: "it take long itme to change").
- **The file is larger,** 34 MB where 0.21.0 was 11: it holds the voice library for both kinds of processor.
- **A version for everyone has none of it,** and is made apart from the early one ([release.md](docs/guides/release.md#a-version-with-the-live-of-one-house)).

**Version 0.21.0** (28 December 2026, for early versions).

- **An open page follows the lives at once.** A live that is set, changed, begun or ended is on ذِكر and on the main page of whoever has them open, without leaving and coming back. The service sends one empty word that something changed, and the phone asks for the schedule (ADR 0054, amended). Until now it took up to a minute.
- **An app that stayed closed after its update says so.** The new version sees for itself that it was just updated, and brings up its notice.
- **On an unfolded phone the Mushaf's page keeps the shape it was printed in.**
- **A keyboard no longer turns the page by itself,** and a search that worked is never said to have failed.
- **Nobody is called an owner:** the role is «المشرف العام» (ADR 0040, as amended).
- **«ما نحفظه عنك»** says what a question, a message and a block keep, and for how long; and «المحجوبون» in الإعدادات holds whom a person blocked. Both are for a signed-in person, and stay empty until a live is open to them.

**Version 0.20.0** (27 December 2026, for early versions).

- **A page has its whole room from its first frame.** Every page ended above the phone's keyboard, so a result opened from the search was drawn small and then jumped to its size. Only a page with a field in it ends there now ([shell.md](docs/specs/screens/shell.md), "The keyboard").
- **The reader come back to is at the page that was left.** Going to another page of the app and back could show the page it was first opened at.
- **A phone that is told of a version asks for it by its own name** (ADR 0049, amended). The word reached a phone at once, but GitHub's address of the newest version changes at different moments in different places. Going to 0.20.0, the line came two and three seconds after the word on two phones; going to 0.19.1, one of them had waited ninety-two.
- **The page of a live** rolls with the finger, keeps the screen lit while it is followed, and never moves its ayah for a notice. It has no sound in a published version.

**Found with it, and mended since.** On Android 17 the system may stop an app a second time as it replaces it. That throws away the screen it had just opened again, and also its word to the new version that it was updated. The app then stays closed and says nothing. The next version sees for itself that it was just updated, and brings up its notice.

**Version 0.19.1 is the newest version for everyone** (27 December 2026; the owner: "yes let's send the new version when we are done"; 0.19.0 was tried and not offered, 0.19.1 holds it all). Before it was offered it updated itself on both of his phones: the one with Android 17 was open again by itself in three tenths of a second; the one with Android 16 stayed closed, its notice came 1.7 seconds later, and a press on it opened the app. One grave fault mended, an update that brings the app back, and what an owner sets:

- **A page of the Quran could be drawn in letters of no verse.** A person who read, searched from the page, and came back found the pages they had read in the phone's own font; so did one who read on for some thirty pages and turned back. The page fonts are kept ready for the newest pages only, and the file of an older page was deleted while a page still drew with it. It is in every version from 0.13.0 on. It was found on 27 December while the live's page was being mended, and the owner had met it: "I seen a page like that, in the app in other places, like searching and jumping to other verses." The steps are kept as a drive (`tooling/flows/long-sitting.yaml`): on 0.18.0 every page is wrong, on this version every page is right. Now a font that was given out stays for as long as the app runs, and a page whose font cannot be read is never drawn with its codes ([reader.md](docs/specs/screens/reader.md), "The page's letters"; [testing/quran.md](docs/testing/quran.md)).
- **After its update the app comes back, or says how** (the owner, of his two phones: "one of them close the app the other dose not. it's unpredictabhle"). Android ends every app it updates; Android 17 opens it again, and 10 to 16 leave it closed. There the notice that the update is done now comes up over the screen, without a sound, and the app says before it closes which of the two it will be. On Android 8 and 9 it opens itself. **A phone on Android 9 could never update itself** (every file was refused); from this version it can, after one update by hand.
- **What an owner sets** (0.18.0 had only the accounts and the record): what is open and for whom, with a switch for each person; the subjects a question is asked under; the announcement line, shown at the top of ذِكر to whoever is signed in; the stations; and the record's lines of parts. A role given or taken is said on the main page until «تمّ».
- **A disabled button says its words to a screen reader,** in every page: it did not.

**Behind it, in the project's Firebase** (27 December, with the owner's yes to the first four): the rule for the voice's program, its three secrets, the functions `voicePass` and `voiceProgram`, the leave to sign; and `account`, `house` and `tick` deployed again. No published version uses the voice's.

**Not verified, and only phones can:** the owner's new pages on the real service; and what 0.18.0 lists below.

**The first real live was held on 27 December,** between two of the owner's phones on his Wi-Fi, from «ابدأ البث» to its end, with a build made for his house: "voice was amazing, not late fast" ([what it showed](docs/research/voice-server.md#the-first-real-live-27-december-2026)). No published version has a live in it yet. What he asked for after it was built the same day (0.20.0, above).

Everyone was on 0.14.1 until 27 December 2026, so 0.19.1 brings them everything since, the live excepted: no published version has one.

**Version 0.18.0** (27 December 2026; the owner, going to sleep: "I want to see a build when I wake up. Screens and rules of course."). For a signed-in person on early versions, ذِكر's live part is real:

- **The lives' schedule is the service's** (ADR 0054, amended). ذِكر shows the next live and the week's, on the phone's own clock; the schedule is asked again when the page comes on screen and with each minute.
- **«ذكّرني»** is kept with the account, and the phone is sent a notice ten minutes before the live's hour and again when it begins. The notice names the live and its reciter and no ayah. Where the phone does not let the app notify, the page asks first and says plainly when a reminder is kept but cannot reach this phone.
- **«بث جديد»: a «قارئ» and an owner set a live** from a line on ذِكر: what is recited (a hizb, a juz or a surah), a title, the day and hour on their own clock, and whether it repeats. They change it and cancel it. A button that is held repeats, so the last surah is seconds away. With «أيام محددة» the live's own day is always one of its days (engineering's ruling).
- **Nothing begins a live yet.** The page says so in one line: beginning one comes with its sound.
- **«ما نحفظه عنك» and [the public page](https://besoabulubbad.github.io/albayt/privacy/)** say what a reminder and a live that was set keep, and when each is deleted. The schedule is kept where only the service reads it; a person who is not signed in is sent nothing and sees no schedule.

**Behind it, in the project's Firebase:** the functions `account`, `house` and `tick` were deployed again (27 December); the database's rules and index did not change.

**Not verified, and only phones can:** a reminder arriving on a real phone; «بث جديد» on the real service (it was driven on an emulator over the stand-in, and against the emulator suite); and what 0.17.0 lists below.

**Not in the app, the same night:** the owner tried the voice server with his own phone and accepted its library for the app ([ADR 0058](docs/adr/0058-the-voice-server-and-its-library.md)); the first voice is for phones on his Wi-Fi ([ADR 0059](docs/adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The voice module, the tracking rules and the listener's page are being built.

**Version 0.17.0** (26 December 2026). One thing, for a signed-in person on early versions:

- **A phone is told of its person's account** (ADR 0054; the owner: "We need something nice", and of the point it raised: "1, and do push notification for those and for newer updates"). A notice when a request to recite is answered, when there is a new message in its conversation, when a new request arrives (to those who answer), and when a role is given. A role taken shows nothing. A notice names no other person and quotes no message; a tap opens its page. The app asks to notify once, after the first request is sent, and «أخبار حسابك» in الإعدادات turns it off, which takes the phone's address back from the service at once.
- **What that keeps, said plainly.** For a signed-in person who lets the app notify, the install's own number is kept with the account, since nothing else addresses one phone. It is the number Google knows the install by, also for its counts. We join nothing and are shown nothing that would. «ما نحفظه عنك» and [the public page](https://besoabulubbad.github.io/albayt/privacy/) say so; the owner chose this over counting nothing on such a phone.
- **«ما نحفظه عنك» lists only what is kept today,** and says the five things that remain after an account is deleted.

**Not verified, and only phones can:** that a notice arrives; that the word of a new version still arrives now that the app registers by the install's number.

**Version 0.16.0** (the owner, leaving for some hours: "I would like to see another update before the live. Chose them wisely"). For a person on early versions who has signed in:

- **«إدارة البيت», for real** (O1 to O5), for an owner and a «مشرف أول»: the accounts and their search, a person's account, a role given and taken with its question, the record of changes. Asked of the service in Belgium; what a «مشرف أول» may not see (an email) the service does not send.
- **«اطلب أن تتلو»** (ADR 0054; the owner asked for it in his own words). A member writes a request: what they would like to recite and for whom, what they look for in reciting here, what they have recited for others, and the days and hours that suit them. The draft stays on the phone until it is sent. Then its states (sent, in conversation, accepted, declined, taken back), a conversation in text with whoever answers, and for those «طلبات التلاوة» in «إدارة البيت» with «اقبل» and «اعتذر». **Not in it:** the private room to hear the person (it needs the voice), and a push when an answer comes: the page says that an answer is found when the app is opened.
- **The app names no riwayah** (the owner, the same day): not in the request, not in the radio's row, nowhere a person reads.
- **After the app updates itself, the way back stays.** On phones where Android does not open the app again, «اكتمل تحديث البيت» waits in the notifications until it is seen. Two causes were found and mended: the new version's own check cleared it within a second, and Android's own clearing could land just after it.

**Also in 0.16.0, from 0.15.0, which went to early versions the same day:** sign-in by Google on trial (only with «النسخ المبكرة» on), «احذف حسابي», the truer «ما نحفظه عنك», and a write the person asked for outliving its page (29 of 31 writes tried could be lost when the page closed at once).

**The owner signed in for real with 0.15.0** on his phone and is the top owner by the server's own list. That is the first proof on a device of Google's sheet, the functions in Belgium, the database and its rules.

**Not verified for 0.16.0, and only a phone can:** «إدارة البيت» on the real service; two real accounts talking in a request; the notice after an update on a Samsung phone.

**Version 0.15.0 is the newest early version** (26 December 2026; the owner: "let's test on early release for what you did"). It is for trying the first real sign-in. What a person on early versions sees:

- **«دخول» in حسابي, on trial** (ADR 0054, ADR 0057). Only in the app that updates itself, and only with «النسخ المبكرة» on; the page says so. Google's sheet signs the person in; the account is made at the first sign-in with its eight digits; the name people see is chosen, and it and the picture (one of 36, or the name's letter) can be changed; the session lasts across restarts; خروج signs out.
- **«احذف حسابي»,** under خروج, with a question that says exactly what goes and what stays (the number stays taken, the record's lines keep a mark in the name's place, Google's own backups last up to 180 days).
- **«ما نحفظه عنك» says more, and only what is true.** Rows for the full name (seen by the owners and a «مشرف أول»), for what tells us from Google that it is you, and for the record's lines that name the person; and the line that said failed search words are counted is gone from the main page and from «ما نعدّه», because nothing sends them.
- **A write the person asked for outlives its page.** Until this version a mark, a collection's change, a setting, the city or a reminder pressed just before Back could be lost, because closing the page stopped the saving: 29 of the 31 writes tried could be lost that way on a slow moment. They are now written though the page closes. (A note's two writes were already safe.)

**Behind it, in the project's Firebase (the owner's yes to each, 26 December):** sign-in by Google switched on; the database made in Belgium (for good), with its rules and one index; the owners' record written by his own hand; three functions in Belgium (`account`, `house`, `tick`); the callers' addresses kept out of the log. Nothing of the voice yet.

**Not in it:** the owner's page for real (it is built over a stand-in; its service's side is the next piece); Apple and the iPhone; the public pages, written under `site/` and not published yet.

**Not verified, and only the owner's phone can:** Google's real sheet; that he is made an owner at his first sign-in; the session after a restart; the deletion on the real project. [What to try](docs/specs/realtime.md) is in the seam's page.

**Version 0.14.1 was the newest version for everyone until 27 December** (0.14.0 with one mend, below) (26 December 2026; the owner: "Next release make it for everyone"). What a person sees:

- **The radio in the Mushaf** (the owner: "ayah on air lit in the reader"). With the radio playing, «افتح السورة التي تُتلى» opens the Mushaf with the ayah on air lit and the page turning with it, as it does for a recitation; the radio's bar sits where the player bar is. Nothing is lit while the radio's place is not known. «استمع» on an ayah starts a recitation, which stops the radio.
- **The radio's settings** (the owner: "Radio you can do settings"). A gear on the radio's page opens «إعدادات الإذاعة»: the sleep timer in one place, and «شغّلها عند فتح ذِكر». Two switches the design draws are not there because nothing would make them true yet: a lower quality on mobile data (the source has one file a surah), and the lock screen's switch (Android's own notification decides it).
- **الإعدادات is a short list** (the owner: "settings looks crowded. Let's rethink it ... you do it"). Four rows, each saying the present choice and opening a page of its own: «المظهر», «عرض الآيات وأسماء السور», «القمر», «الإذاعة»; the privacy row and the update are where they were. A place's settings also open from the place: the verses' form from قُرآن's menu, the month's count from the month's page, the radio's from its gear.

**Version 0.14.1 is the newest early version** (26 December 2026): one mend. With 0.14.0 on the owner's phone the radio played, its bar showed on the Mushaf page, and no ayah was lit. The light waited for two things a real phone does not always have: a clock that a server had corrected since the app was opened, and a sound within two seconds of the air. It now lights the ayah the phone is sounding, whenever sound is heard. **It could not be reproduced on the emulator,** where 0.14.0 lit the ayah on a first use and on a later one; so it was confirmed only when the owner saw it lit on his own phone, which he did on 26 December ("Yes it lights"). It goes to everyone on his word.

**Not verified for this version:** a real phone; the radio heard, and the lit ayah watched against the sound (every test runs over a sound that makes no noise); the iPhone beyond compiling (its pictures of the changed pages wait for the weekly check); TalkBack.

**Not in the app, the same days:** how the work is done was measured and changed ([the working rhythm](docs/guides/working-rhythm.md), "As far as the change reaches"); the live is mapped and its first decisions are made ([ADR 0054](docs/adr/0054-accounts-roles-and-live-reminders-on-firebase.md)): accounts, roles and the live's reminders in Firebase, sign-in by Google and Apple, the voice server on the owner's Mac, and a full request, with a conversation, to become a reciter.

**Version 0.13.0 is the newest version, for everyone** (25 December 2026). The owner asked for one version with everything the day built ("Send me one version with everything we work on now") and for it to reach everyone ("I want those with the next build for everyone"); it is the first version for everyone since 0.4.1. What a person sees:

- **The Quran radio plays** (ADR 0052; the owner: "something that keep the radio verses moving and whenever someone want to listen, he will get which Surah and verse and reciter and will play it"). ذِكر opens from the main page. A station recites the Quran from its first surah to its last and begins again, and what is on air at any moment is worked out on the phone from the reciter's own timings and a corrected clock: no service runs and nobody is told who listens. The card and the radio's page show the surah on air and the next; «افتح السورة التي تُتلى» opens the Mushaf at the verse; its own sleep timer; only one sound plays at a time; it plays from downloaded surahs with no connection. Not built yet: more stations, the radio's settings, its notification.
- **Notes** (the owner: "you decide. I will use and see if it's useful"). A note belongs to an ayah, or to a run of ayahs selected together. It is written from the ayah's «المزيد» on a page of its own and is kept as it is typed, with no save button; «ملاحظاتي» is the shelf's third part; deleting a note overwrites its words in the phone's file. «المزيد» is now the board's titled list.
- **The moon has its surface** (the owner chose "natural with dark with it's surface showing" from a live preview): NASA's map of the near side, a soft edge between light and shadow, the unlit part showing its surface faintly in both looks, the same drawing at every size. The whole head of the main page opens the Moon page.
- **Problems are solved first and said truly** (the owner: "handle all errors ... whenever possible to solve we should solve it"; [the specification](docs/specs/errors.md), which lists 108 ways the app can fail). In this version: the nine causes and their lines in one set; a net so that what nothing foresaw says «حدث خلل لم نتوقعه.» in place of closing the app; the search, «التنزيلات» and a collection say their cause with «أعد المحاولة»; quiet tries and "when the connection is back" as tools for the rest. The other screens follow, area by area.
- **Problems that are not crashes are collected,** as the kind of problem and the part of the app, never an error's words; under the same switch, which now also survives a damaged database. «ما نحفظه عنك» and the main page's line say so.
- **The moon's surface is sharper** (NASA's 2k map; 19 KB more).
- **The main page has two places,** قُرآن and ذِكر (the owner: "remove فرقان و ضياء tabs please keep quran and ذكر"). Nothing on it is locked any more.
- **Mended:** the keyboard closed the moment the city's search was pressed (since 0.9.0, on phones of ordinary height; from the owner's phone); a recitation whose sound fails ends and says so (0.12.1).

**Not verified for this version:** a real phone; the radio HEARD (every test runs over a sound that makes no noise: the first sound's lateness, the gap at a surah's change and two phones side by side are unknown); a crash and a problem report watched arriving in Firebase's console; the iPhone beyond compiling and its simulator pictures; TalkBack.

**Not in the app, decided the same day:** the code's licence is now PolyForm Strict 1.0.0 (ADR 0053; `USING.md`): it may be read and run, and any other use is with the project's word. **Next:** Google Play (the owner: "Yes we will do that"): he opens the developer account and finds testers; the store build, the privacy policy and the store page are prepared here; a lawyer's reading, the permanent application id and the third parties' terms come before the first upload.

**Version 0.12.1** (25 December 2026): three mends, found the morning after 0.12.0 by reading and by the weekly check, none by a person using the app.

- **A recitation whose sound fails now ends and says so.** On Android the app took the player's wish to play for sound: when a file failed mid-surah, or a call silenced it, the app still believed it was reciting. Found by the analysis agent while reading how listening is counted (the silent time was being counted as listening, and a failure was never an error). Now only sound is sound: a file the player gives up on ends the recitation with the reader's own line «الاستماع غير متاح بعد», and silent time is not counted. A call still silences the recitation and Media3 plays on after it, as before.
- **«قريبًا» goes with the page it was said on.** A tap on a closed place, then leaving the main page within four seconds, brought the line back for its whole time on return.
- **The usage counts' plan is v3.7,** read whole by its reviewer: no privacy fault in the night's events; a search's opened result is no longer sent without its search; the shelf's dead ends (cannot be read, empty) are counted; the form of Quran text is also a property, so its share can be read after the tables' two months.

Also in it, not reachable yet: **the ذِكر page's frame** (stage 4), with «تلاوة اليوم» and the radio's card, both saying «قريبًا». The main page's row stays closed until the radio can play.

**Owed from it:** a call, music from another app and a connection cut mid-surah, each watched on a real phone (`docs/testing/quran.md`); the iPhone engine was compiled with the same meaning and not heard.

Before it, **version 0.12.0** (25 December 2026). The shelf, and three things the owner asked for on 24 December, built while he slept:

- **The shelf, «المرجعيات»** (Q1c, E1, and one collection of Q9): the index's third tab. The person's collections as cards, with «جديدة»; their bookmarks, newest first, each with its page and its day, and ayahs marked together shown as one row; the empty shelf with «افتح المصحف». A collection opens on its own page: its ayahs in the form the person chose for verses in lists, each with a menu to move it up or down or take it out, and the page's menu to rename or delete the collection. Deleting a collection never removes a bookmark. Not in it yet: notes, dragging, the chips, and a way in from حسابي. Decided by engineering that night, all logged under "Decided, not asked".

- **The player** (ADR 0051; his words: "player design is not the best, with the x button. Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel"). The reader's bar has five controls around play, and close sits small in its corner. The small player outside the reader has close in place of the next ayah. It shows on the main page and inside قُرآن only; on the Moon pages, حسابي and الإعدادات the sound goes on without it. **The cost:** the reader's bar is 98 dp tall on a phone where it was 75, since close has a whole target of its own; on the smallest phones the page's letters are about 6% smaller while a recitation plays. The shape is engineering's, and his to turn back.
- **A page arrives lighter** ("this app must be very wise for performance and feel"). What each page costs when it arrives is now measured on the developer's machine, frame by frame, and three faults were removed: a downloaded font was read from its file again on every arrival; the reader composed three pages in one frame where one is seen; a reader's page was laid out twice, first in the stand-in font. Whether a phone still drops a frame is not known: it needs a phone.
- **A sheet's dimming reaches behind the status bar,** on every page.

**Tried before it was sent** (25 December, the published file on the emulator, light look): an older build updated itself to it; the smoke flow passed; the empty shelf's «افتح المصحف» opened the Mushaf; an ayah was marked and found on the shelf; a recitation was started from an ayah and went on to the next ones, with the bar's five controls and its close; the small player was there on the shelf and on the main page, not on حسابي, and its close ended the recitation.

**Measured again, the same way as 0.11.0** (emulator, published build, nothing else running; main page into قُرآن and back, twenty times, twice): 14.0% and 13.6% of frames slower than a frame, median 20 and 18 ms, 99th percentile 46 and 38 ms; scrolling the index 3.7%. **No better than 0.11.0 for this pair of pages:** what was removed weighed on the reader and on the font, and what is left here is the arriving page's own first composition, its data's frame, and the taking down of the page that left. The bar "no dropped frames" is still not met on the emulator, and a phone has not been measured.

Under the hood: **the radio's player** (stage 4): it joins a station where the air is, follows it from surah to surah and around the loop, and **only one sound plays at a time**. Nothing in the app starts the radio yet.

Before it, **version 0.11.0** (25 December 2026, early morning), built through the night of 24 December while the owner slept ("you decide what to do ... I wake tomorrow with results"). It is the largest so far. What a person sees:

- **The search's results, easier to read** (ADR 0050): flat rows from side to side, the count said once, one short line under each verse saying where it is. **One setting in الإعدادات, «عرض الآيات وأسماء السور»,** chooses how a verse in a list and a surah's name in the index are drawn: «رسم المصحف» (where it starts, the owner's choice of that evening), «نص مشكول», or «نص بلا تشكيل». Proven over the whole Quran: the form without marks hides marks and nothing else, and the search itself is unchanged (the whole-Quran proofs, 0 problems).
- **The search before anything is typed** (Q6c, Q6b): the recent searches, and a typed place («٢:٢٥٥», a surah's name) opens at once.
- **The reader:** the top bar leaves by itself after 4 seconds and on a page turn; **«إعدادات القراءة»** as the board draws it (Q5), with «لون الصفحة» changing the page alone, «أبقِ الشاشة مضيئة», and **«استمع حتى» and «مؤقت النوم»**: a recitation stops by itself at the surah's end, the hizb's or the quarter's, or when the timer ends, never inside an ayah.
- **«علامة»** on an ayah, its line of confirmation, and **«أضف إلى مجموعة»** with a new collection's name (Q3, Q3c, Q3d).
- **One page gives way to the next in the design's own time** (the owner, 24 December: "I don't like exit screen motion, does not feel that it blends"). The app had never set this motion: on Android two pages faded through each other for 0.7 seconds. Now the page that leaves goes first and quickly and the next settles in, 0.32 seconds in all, the same on both phones, and still for a person who turned motion off. Five smaller movements that ignored that setting now honour it.
- **«ما نحفظه عنك» says the truth about the phone's backup:** «على هاتفك», not «على هاتفك فقط», with one line saying that these things never reach us and that the phone's own backup takes them along.

What a person does not see:

- **What the app keeps cannot be lost by an update, and that is now proven, not assumed.** Every published version's stored shape is kept in the tree; a database made by each of them, filled with bookmarks, collections, notes, searches and settings, is opened by today's code and read back whole, also after the app is killed mid-write. All 21 published versions turned out to share one shape, so nobody lost anything; from now on a change to it without its upgrade step fails the build.
- **The check reads the test results itself.** A failed test's result could be reused from the build's cache while the build said it had passed. Found by a helper; closed the same hour.
- **Usage counts, tidied** (tracking plan v3.2 and v3.3): a selection is counted once, a download where it is asked and where it ends, listening when it starts and why it stops.
- **The radio's first pieces** (stage 4, nothing a person can open yet): the schedule that says what is on air at any moment, proven over the real table of 114 recitations (a loop of 25 hours and 25 minutes), and the dial and the cards of the ذِكر page.
- **Stage 3 and stage 4 are mapped** ([study and the shelf](docs/specs/stage-3-map.md), [ذِكر and the radio](docs/specs/stage-4-map.md)).

**Decided by engineering that night, for the owner to turn back if he wishes:** the player closes from a small control in its corner, the dock outside the reader can be closed, and the dock shows only on the main page and inside قُرآن (ADR 0051; built on 25 December, after this version: the bar is 98 dp tall on a phone where it was 75, since close has a whole target of its own). A surah's name is drawn in the Mushaf's lettering where it stands by itself, as in the index, and stays in ordinary letters inside a line of words (ADR 0050).

**Measured for this version, on the emulator, with the published build and nothing else running:** going from the main page into قُرآن and back, twenty times, twice: 13.7% and 13.9% of frames slower than a frame (about three a change), median 19 ms, 99th percentile 44 and 40 ms. Scrolling the index: 3.1%, median 17 ms. So the bar "no dropped frames while a page changes" is not met on the emulator; nothing is known for a phone. It is being worked on.

**Not verified for this version:** a real phone; the iPhone (its tests were not run and its pictures of every screen changed here are stale); TalkBack; dropped frames while a page changes, on a phone.

Before it, **version 0.10.0** (24 December 2026): **قُرآن begins to take its final look.** Three pieces, built side by side and each read before it landed:

- **The index** (Q1, Q1b): two tabs, سورة and الجزء. Flat rows with the surah's name in the Mushaf's own lettering, a band where each juz begins, and each juz with its two hizbs in quarters, drawn as small pies. The ⋮ opens «التنزيلات».
- **The reader's bars** (Q2): back, search and ⋮ at the top; the surah, the juz and the hizb over the page; the page's number under it. The page keeps its letters' size on ordinary phones.
- **«التنزيلات»** (Q10, Q10b): the pages and the recitation in the board's rows, every state drawn, and the question on mobile data in the board's words.

With them, the picture check became exact on the Mac that records the pictures: no changed line of words passes unseen any more.

Six of the stage's fifteen pieces were out with it (the player's two, and these: the index's two, the reader's bars, the downloads).

Before it, **version 0.9.0** (24 December 2026). **The app fits every shape of screen:** on a phone turned on its side the main page shows قُرآن beside its three rows, so the first screen is whole; on wide screens every page keeps the phone's layout in a column in the middle; and a sheet never takes more than nine tenths of the screen, with its buttons staying in place. The files of the earlier designs, and the code of what the final design ended, left with it.

**قُرآن in the new look is built by helpers side by side** (owner, 24 December: "work in parallel", "run more agents"). Each works in its own copy and opens a pull request; nothing lands before it is read, its pictures looked at, and its whole check run again on top of what landed before it.

Before it, **version 0.8.0** (24 December 2026). Two things the owner asked for:

- **A phone is told at once when a version is published** (ADR 0049). When a version is made the newest, a small function of ours, `announceUpdate`, tells the phones that listen; the phone asks for the version itself and shows the update's notification, without the app being opened. The function is live. No key is kept anywhere for it.
- **The app says what a version brings:** one line, the release's own words, under the update's line on the main page, in الإعدادات («في هذا الإصدار») and in the notification when opened out.

Also live since this version: `forgetInstall`, which deletes what an install sent when its usage switch is turned off. **Proven on 24 December 2026:** the owner added the function's account to the Analytics property; a deletion was then accepted by Google, and in the published 0.10.0 on the emulator the switch turned off sent the request and had it answered. The requests to the function are kept out of Google's log, so no record of a phone's address stays. **So a counting version may now go to everyone, on the owner's word.**

Before it, **version 0.7.0** (24 December 2026): **the app counts how it is used**, as the owner decided on 23 December (ADR 0039), now that he has registered it with Firebase (ADR 0048). On Android only.

- **What is counted:** which screens are opened and through which door, a tap on a locked place, how the city was chosen (never which), and which setting was changed. And crashes, without any of an error's words. Nothing of what is read or heard, no name, no city.
- **People are told:** from the second time the app is opened, a line under the main page's head says counting is on, with «افتح الإعداد» and «حسنًا».
- **«ما نحفظه عنك»** is a new page, reached from that line, from الإعدادات («الخصوصية») and from «عن البيت», with the switch «ساعدنا بتحسين البيت». Off, the counting stops at once, and the phone forgets.
- **Nothing for advertising:** the app file asks for no advertising permission, and that is checked on every release.
- **What held a counting version back from everyone, and is finished since 24 December:** deleting what a phone sent before needed the function `forgetInstall` to be given the Analytics property's number and leave to delete. It has both and is live (seen again on 25 December before 0.13.0 went to everyone).

**Version 0.6.0 is the newest early version** (24 December 2026). Two things, both the owner's: **the moon's months are named by their order in the year** (ADR 0047), so December's month is ذو الحجة every year and tonight reads «الليلة ١٥ من ذو الحجة»; and **the month can be counted from the full moon** (ADR 0046), as a choice in الإعدادات, «بداية الشهر», beside the count from the crescent. The names are the same by either count. The owner chose this naming after being told it does not match the Islamic calendar; the month's page and الإعدادات each say so in one line. It waits for his word to go to everyone. (Early version 0.5.0, an hour before, named the count from the full moon by ديسمبر; 0.6.0 replaces that.)

**Version 0.4.1 is the newest version for everyone** (24 December 2026, sent by the owner's word the same hour): two things the owner saw on his phone with 0.4.0, mended. **The moon blends between pages:** opening another page while the moon was over the top bar cut it at the bar for a moment; it now goes out whole with the page and comes back whole. **«دلّني» keeps its compass while the moon is below the horizon,** pointing to where it will rise; without it the page read as a compass that did not work.

Before it, **version 0.4.0** (24 December 2026), by the owner's word that day: "finish the moon then give it to everyone". **The Moon page is whole.** This version brings:

- **«دلّني»:** a compass that turns with the phone, its arrow at the moon, and how high to look, in degrees and in words.
- **«نبّهني»:** three reminders, each off until turned on: the first night of a month, the night of the full moon, an eclipse seen from the city. The crescent's page has its switch, every notable moment has a bell, and الإعدادات has the row «القمر». They are kept on the phone and set by its own alarm clock; nothing is sent anywhere (ADR 0045).
- **The moon passes over the top bar** when tonight's page is pushed up, where the bar used to cut it (the owner, from his phone).

**Asked for next, by the owner the same day: a second way to count the month,** chosen in الإعدادات. The default stays what the app has (night 1 is the first evening the moon sets after the sun). In the other, the month begins from the full moon: day 1 is the first night in which the moon is already waning, right after its fullest. The owner asked that it be studied first, to know exactly which night that is; the numbers of the sky (rise, set, how much is lit, eclipses) do not change with the count. **The study is done and he has decided** (the same day): day 1 begins at the first sunset after the moment the moon is fullest; the month shows a name and a number; the name, after three changes of mind in an hour, is by the month's order in the year in both counts (ADR 0047): December's month is ذو الحجة, every year. This is the owner's choice, made after he was told that it does not match the Islamic calendar; the pages say so in one line. Over 64 full moons in seven cities such a month always has 29 or 30 nights. **It is built** (ADR 0046, #236): «بداية الشهر» in الإعدادات, with «من الهلال» as it was and «من البدر»; every page that counts nights follows it, and nothing the sky gives changes.

The version before, 0.3.0, brought **two more Moon pages, the ones with the large drawings.** From tonight's page two new doors open. **«القمر والشمس»** reads the moon against the sun: one line of a day with the hours each is up, the sky from above with the moon's path beside the sun's and the summer sun's, their numbers side by side, and how many minutes later the moon rises each night, this week and in the week of the autumn full moon. **«لماذا يتغيّر»** is for the person who wants to understand: the sun's light, the earth and the moon seen from above at tonight's angle, and the road the two travel among the stars, with the group each is in and the bright star nearest the moon. Every drawing is made from the night's real positions, and at the board's own evening every number on both pages is the board's.

Before it, 0.2.1 was made the newest for everyone by the owner's word the same day ("send it to everyone"): the mend of the cut word, the Moon pages up to the notable moments, and the fix to «ثبّت».

The version before, 0.2.1, was a fix the owner asked for: **from the press on «ثبّت» the app says «يُثبَّت التحديث»,** with a turning ring where the button was, until Android's installer is done. On his phone the installer took a while to show and the app gave no sign it had heard the press. Measured, the app's own part is a tenth of a second; the wait is Android's, and the app now covers it. The owner then said where the wait is: after his press on Android's own «تحديث», before Android's progress shows. That part is inside Android's installer. Asking Android to skip its own question for an app that updates itself would remove one step; it reverses a decision of ADR 0041, and the owner keeps it for later ("might do it").

The version before it, 0.2.0, brought **three more Moon pages, together.** From tonight's page three doors open: **the month night by night** (every night with its moon, tonight ringed, a card for the night you tap, arrows to other months), **the next crescent** (the western horizon at sunset drawn to scale, six facts, and an honest line about seeing it), and **the notable moments** of the coming year (named full moons, the moon near a planet, eclipses). It is the first release to hold more than one thing, by the owner's word that day ("give me more with each release"). It also drops the seconds of every time, as the board does, where 0.1.9 rounded them.

The version before it, 0.1.9, brought **the Moon page, tonight, with its city.** A tap on the moon in the main page's head opens it: the moon at its exact lit part, the night of the month with the month's name, where the moon is at this moment, and when it rises, is highest and sets, for the city the person chooses from a list kept in the app. The head of the main page then names the night too. By the owner's word the same day, the moon has light around its lit part, and the city list names «فلسطين» and no «إسرائيل». The day's earlier version, 0.1.8, made every line of a Mushaf page fit its page, so no word is cut. That was a real fault: on a phone 360 dp wide, before the page fonts arrive, the last word of a line of page 1 was cut, which is what the owner once saw; in the printed fonts, lines on 21 pages were a few pixels too wide. **It is recommended for everyone at once, and waits for the owner's word** (see "Waiting on"). The same day, 0.1.7 made the app ask once for leave to notify of its updates and say when an update is done, 0.1.6 made the update's notification follow the update through its states, with a «حدّث» that fetches the file without opening the app, 0.1.5 gave a screen reader each ayah's own words on the Mushaf page, 0.1.4 brought the reader's player bar in the new look, with × to stop, and 0.1.3 made the player say that it is loading until the sound starts. All six reach whoever turned on «النسخ المبكرة» (حسابي ← الإعدادات). **Version 0.1.2 is the newest for everyone** (24 December 2026); it brought that switch. 0.1.0 and 0.1.1 went out on 23 December. [The page to send](https://github.com/Besoabulubbad/albayt/releases/latest), and the link that always gives the newest file, `https://github.com/Besoabulubbad/albayt/releases/latest/download/albayt.apk`. From here every finished piece reaches people as an update.

**Stage 1b, an app to hand out** ([#187](https://github.com/Besoabulubbad/albayt/issues/187)). Published and updating itself; its open lines below each come as a small version.

- [x] The cycle inside the app: it learns of a version when it opens and in the background, shows the line on the main page (U1, U2, U5) and a notification, fetches the file and resumes a cut download, checks its size, checksum and signer, hands it to Android's installer with the sheet before its question (U3), and locks the app when the update is required (U4)
- [x] The store build cannot update itself: a check on every `play` build fails if it contains the update's code or asks to install packages
- [x] The designer's final package is in the tree, and the theme follows it: every size by its name in the token file, the pressed and focused states, the corners, the update notification's words (#199)
- [x] حسابي as a visitor sees it; الإعدادات with the appearance, the text size and the update's row in its six states; «عن البيت» and «مصادر النص والصوت» (A1, A3, A8, U7, U8) (#200)
- [x] Two paces of versions (owner, 24 Dec; ADR 0043): the switch «النسخ المبكرة» in الإعدادات and the second, earlier place the app asks; every tried version goes there, and about weekly the newest becomes the newest for everyone. **Version 0.1.2** (#206). Tried on the emulator before anyone was offered it: with the switch off nothing was offered, turned on the version showed at once, turned off with no connection it was taken back, and the update went through to 0.1.2; then the published 0.1.1 found 0.1.2 by itself and updated
- [x] The trial of a candidate runs by itself, in a minute and a half where it took five to eight by hand (#207)
- [x] The notification's other states and its «حدّث» (U6): downloading, ready and stopped, in place, fetched by a foreground service the press itself starts (ADR 0044). **Version 0.1.6** (#215). Tried on the emulator with the app closed: found by the background check, downloaded from the notification, installed from its «ثبّت», the no-connection state and «أعد المحاولة» from a killed process. That trial found and fixed a fault the tests could not: the "ready" notification went when its service stopped
- [x] Found on the owner's phone with the first update: the app asks for leave to show notifications (none showed), and says when an update is done, since the app stayed closed after the install. **Version 0.1.7** (#218). Tried on the emulator: the sheet at the first «حدّث» and Android's question after it; the notification «اكتمل تحديث البيت» after the app was replaced while closed. On the emulator's Android 17 the app reopens after its own update, so that notification will first be seen on the owner's phone
- [x] A push when a version is published, so the phone learns of it at once (owner, 23 Dec; ADR 0049), and what the version brings said in the app (owner, 24 Dec): **version 0.8.0**
- [x] Publishing: the version taken from the tag, the signing key (in GitHub's secrets, and with the owner), and the release workflow that makes the signed file and the small file beside it, as a candidate that is tried before it becomes the newest ([how](docs/guides/release.md)) (#201)
- [x] On the emulator, with two builds signed by the real key and a temporary pre-release as the published place: an older version found the newer one, fetched it, checked it and installed it, both as a required update and as an ordinary one; the background check told of it with its notification. On Android 17 the system opened the app again by itself (#201)
- [x] The first version through the workflow itself: the tag `v0.1.0`, the candidate, its trial on the emulator (found by «افحص الآن», fetched, checked, installed, opened again), its promotion; then installed fresh from the public link
- [x] The tester's page: how to install the first time. It is the page of every release (#201)
- [x] The file goes to the owner: **version 0.1.0**
- [x] Usage counts, on by default, with their switch and the line that tells people (A8, A9, H1f), on Android: **version 0.7.0**. Left: the server function that deletes an install's counts is deployed and proven; the iPhone side

**Stage 1, the theme and the main page** ([#177](https://github.com/Besoabulubbad/albayt/issues/177)). The theme, the main page, the Moon page, the rules for sizes on what is built and the cleanup are in.

- [x] The v10 colours, type, spacing, motion and shadows, read from `design/v10/tokens.json`, in both themes; the shared components redrawn to the board; every screenshot re-recorded and looked at (#195)
- [x] The lit-door icon, the splash and the notification icon, on Android and iPhone, from the design's own files (#197)
- [x] One history with no tab bar, and the one dock, which shows the recitation outside the Mushaf page (#196)
- [x] The main page: H1 and H1c, as a visitor sees it (#196). The row that is on air (H1b) is drawn and waits for the live; the lines H1d to H1f come with what they tell (stages 1b and 5)
- [x] The Moon page, in full: H4 to H10, the city (H4b) and the reminders (H4c). Seven pages since the final package
  - [x] Tonight (H4) and the city (H4b); the head of the main page names the night and the month; the moon has light (#224, version 0.1.9)
  - [x] The month night by night (H5), the next crescent (H6) and the notable moments (H10), with their doors on tonight's page (#226, version 0.2.0)
  - [x] The moon with the sun (H8) and why it changes (H9): the pages with the large drawings, together, with their two doors on tonight's page (#230, version 0.3.0)
  - [x] Where the moon is now (H7), with the phone's compass on both platforms and «دلّني» on tonight's page; and the reminders (H4c) with the bell on tonight's page, the switch on the crescent's, the bell on each moment and the row «القمر» in الإعدادات (#232). On the iPhone the reminders wait for its leave to notify. By the owner's word from his phone the same day, the moon on tonight's page now passes over the top bar when the page is pushed up, where the bar used to cut it
- [x] The rules for sizes on what is built: the main page on a phone on its side (Z1), the 560 column for every page but the reader, sheets at most nine tenths of the screen and 560 wide with their main button kept at the bottom (Z5); the pictures gain a phone on its side (800 by 360) and a tablet (800 by 1140), 110 new on Android, none of the kept ones changed ([what was decided](docs/specs/screens.md)). Left: a top bar that scrolls away on a short screen, and what "Owed" lists
- [x] The v8 design files leave the tree, with the rules v10 keeps moved to where they are read; and the code of what v10 ended leaves with them (the daily reading's saved progress and its use cases, «مكية» and «مدنية», the doors line in the reader's sheet, icons no screen uses)
  - The files of every design before v10 are gone (495 files, about 53 MB); the rules v10 keeps from them are [the rules of copy and accessibility](docs/guides/copy-and-accessibility.md), which also says what each old name means now
  - `design/data` stays: it is the content the app still ships (the doors, the slider, the hizbs, الضياء), and the Quran database build reads it there. Moving it changes that build, so it waits for a change that runs the search proofs
  - The reader's own database keeps the column and the table the daily reading used; no handed-out version ever wrote to them
  - 84 Android pictures changed and were looked at: the index's rows and the surah band without the label, the ayah's sheet without the doors line, the sheet of icons

**Stage 0, a clean start** ([#176](https://github.com/Besoabulubbad/albayt/issues/176)) is done.

- [x] One name: the app, the repository and the code are «البيت» and `albayt`
- [x] One toolchain: Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4
- [x] The documents say what the app is: the plan, the decisions, the testing strategy, the design with all its answers
- [x] The tracking plan and its typed events (#190)
- [x] The twelve empty modules of ended or postponed parts are removed, and the build fails on a module the list does not name or that holds no code (#192)
- [x] The dependency check is strict in every module: each one declares what it uses and nothing else (#194)
- [x] Test foundations: the speed tests' module with the cold start measured, and the scripted flows with their runner (#193). The two-phone setup for a reciter and a listener moves to the live's first trial


## Owed and paid

What a version left for a later one, once it was paid. The words are those written at the time.

- **Paid on 1 January 2027, on the way to 0.31.1:**
  - *With a screen reader: the Moon pages, the two pages with large drawings, «ما نحفظه عنك» and the line about counting.* Every state of them was read in the order a screen reader meets it. Found and mended: a night of the month could be heard and not pressed; a chip did not say whether it was chosen, on any page; the dimmed page beside a sheet was a press without a name; a row that is only read was heard in pieces; the cards of the drawings were no headings.
  - *The app turned on its side on a device, with a camera cut-out and the keyboard; a tablet's screen.* On an emulator, with the published 0.30.1: the main page, the index, the search with its keyboard, the reader and the Moon, each turned while it was open. Nothing was cut and nothing was lost.
  - *Pictures on a phone on its side of the pages that have none:* «عن البيت» and «مصادر النص والصوت» were the last.
  - *What leaves the phone read:* [the tracking plan](docs/analytics/tracking-plan.md), "Read on a phone".
- **Every page of the app is drawn on the iPhone as it is today** (28 December 2026): 928 pictures, 488 of them of states that had none there and 52 drawn again. Each was measured against Android's picture of the same state, and the least alike were looked at side by side: other line breaks, nothing cut and nothing out of its place. From now on the iPhone draws each state once ([the working rhythm](docs/guides/working-rhythm.md#pictures-in-the-repository)).
- **The picture check is exact on the recording Mac since 0.10.0;** on any other machine, and for the iPhone's pictures, it still lets half a percent pass. Before that: **the picture check let a small change pass** (half a percent of a picture's pixels, which is more than a changed line of words). Found on 24 December; until it is tightened, every change that could touch a picture is recorded, measured against the kept one and looked at.
- Paid with the rules for sizes: the Moon pages on a phone on its side, owed since 0.1.9, 0.2.0 and 0.3.0. Each of the seven pages and tonight's two sheets is pictured in its column at 800 by 360, at 100, 130 and 200%, and on a tablet at 800 by 1140; the drawings keep the column's width and the pages scroll.
- Paid with 0.1.3: the iPhone screenshots of الإعدادات with the switch (42 changed, 6 new), and the scripted trial's step for Play Protect's scan, which ran with the 0.1.3 file.
- **The weekly iPhone check was run again on 25 December 2026, on the code of 0.12.0:** the iPhone app builds; 703 tests, and the only failures were five picture suites whose pictures had fallen behind or did not exist yet. They were recorded (456 new, 264 changed) and a sheet of them looked at: the shelf, a collection, the reading settings with the listening rows, the player bar, the radio's page. **It also found that the usage counts' iPhone tests had never been compiled:** three test names held a comma, which the iPhone's compiler refuses, so since 0.7.0 those ten tests ran on Android only. Renamed; they pass on the iPhone now. This pays the iPhone pictures owed from 0.10.0, 0.11.0 and 0.12.0.
- **The weekly iPhone check was run on 24 December 2026, on the code of 0.9.0:** the iPhone app builds; 435 tests, and the only failures were the six picture comparisons, whose pictures had fallen behind. They were recorded again and looked at: 132 new and 158 changed outside the Moon, and the Moon pages' 252, new. This pays what was owed since 0.1.4: the player bar, the Moon pages, the main page with the moon's light, الإعدادات, «ما نحفظه عنك», the line that says counting is on, and what the cleanup changed.

## Done, by date


Newest first.

| When | What | Pull request |
|---|---|---|
| 28 Dec 2026 | Two faults of a live's chat, found by testing the pages as a phone runs them. With less motion asked for, a press on «آخر الرسائل» led to the newest message and its button stayed, and the chat no longer followed. And the reciter's room lost its place by 25 dp when the keyboard came up at once | #441 |
| 28 Dec 2026 | The project swept: 22 libraries nothing used, the parts and the module no page used any more, two pages that had ended, words that no longer matched the app in some thirty others | #438 |
| 28 Dec 2026 | GitHub's failure mails ended, and what had caused them mended: a small fault of the live's microphone, seen only on a slower machine, and names of tests the iPhone's compiler refuses. GitHub checks on Sundays and when asked | #437 |
| 26 Dec 2026 | **Version 0.17.0 published** to early versions: a phone is told of its person's account | tag `v0.17.0`, #347 |
| 26 Dec 2026 | The public pages published: what «البيت» is, privacy, deleting an account (https://besoabulubbad.github.io/albayt/) | #335, #346 |
| 26 Dec 2026 | **Version 0.16.0 published** to early versions: «إدارة البيت» for real, «اطلب أن تتلو», no riwayah named, the notice after an update | tag `v0.16.0`, #341 to #344 |
| 26 Dec 2026 | The owner signed in for real on his phone and is the top owner by the server's list | version 0.15.0 |
| 26 Dec 2026 | **Version 0.15.0 published** to early versions: the first real sign-in, «احذف حسابي», true words in «ما نحفظه عنك», and writes that outlive their page | tag `v0.15.0`, #338, #339 |
| 26 Dec 2026 | Accounts switched on in the project's Firebase, each by the owner's yes: Google's sign-in, the database in Belgium, its rules, the owners' record, three functions | #331, #334 |
| 26 Dec 2026 | **Version 0.14.1 made the newest for everyone,** by the owner's word, after he saw the radio's ayah lit on his phone | tag `v0.14.1` |
| 26 Dec 2026 | **Version 0.14.1 published** to early versions: the radio's ayah is lit by what the phone sounds (found on the owner's phone) | tag `v0.14.1`, #322 |
| 26 Dec 2026 | **Version 0.14.0 published and made the newest for everyone,** by the owner's word ("Next release make it for everyone"): the radio in the Mushaf, the radio's settings, الإعدادات as a short list | tag `v0.14.0` |
| 26 Dec 2026 | The live is mapped (89 frames, 18 versions) and its first decisions made: Firebase for accounts, roles and reminders; asking to become a reciter | #309, #310, #311 |
| 26 Dec 2026 | How the work is done, measured and changed: a change checked as far as it reaches, a version tried by scripts, lighter pages, tests' temporary files inside the build | #303 to #306 |
| 25 Dec 2026 | **Version 0.13.0 published and made the newest for everyone,** by the owner's word ("I want those with the next build for everyone"): the radio, notes, the moon's surface, problems solved first and reported, the main page of two places | tag `v0.13.0` |
| 25 Dec 2026 | The licence is PolyForm Strict 1.0.0: the work may be read and run, and any other use is with the project's word (ADR 0053) | #298 |
| 24 Dec 2026 | The rules for sizes on what is built: every page but the reader in a column of 560, the main page with قُرآن beside its rows on a phone on its side (Z1), sheets no taller than nine tenths and no wider than 560 with their main button kept at the bottom (Z5); pictures on a phone on its side and on a tablet, 110 new, none of the kept ones changed | #245 |
| 24 Dec 2026 | **Version 0.6.0 published** to early versions, after the version's check, its scripted trial and the smoke flows; on the file itself tonight reads «الليلة ١٥ من ذو الحجة» | tag `v0.6.0` |
| 24 Dec 2026 | The moon's months are named by their order in the year, in both counts: ذو الحجة for December (the owner; ADR 0047). The pages say this is not the Hijri calendar | #239 |
| 24 Dec 2026 | **Version 0.5.0 published** to early versions, after the version's check, its scripted trial and the smoke flows; on the file itself the choice in الإعدادات renames tonight «الليلة ٢٩ من ديسمبر» | tag `v0.5.0` |
| 24 Dec 2026 | **Version 0.4.1 made the newest for everyone,** by the owner's word | tag `v0.4.1` |
| 24 Dec 2026 | The month can be counted from the full moon, as a choice in الإعدادات beside the app's own count, after a study over 64 full moons in seven cities (the owner; ADR 0046) | #236 |
| 24 Dec 2026 | **Version 0.4.1 published** to early versions, after its scripted trial; on the file itself the compass shows with the moon down | tag `v0.4.1` |
| 24 Dec 2026 | The moon fades whole with its page when another page opens, and «دلّني» keeps its compass while the moon is below the horizon (the owner, from his phone) | #234 |
| 24 Dec 2026 | **Version 0.4.0 published and made the newest for everyone,** by the owner's word, after its scripted trial and the smoke flows; on the file itself the compass page opens and Android holds the alarm of a reminder turned on | tag `v0.4.0` |
| 24 Dec 2026 | Where the moon is now (H7) with the phone's compass, and the moon's reminders (H4c) with the crescent's switch, the moments' bells and the row in الإعدادات; reminders are kept on the phone and set by its alarm clock (ADR 0045). The Moon page is whole | #232 |
| 24 Dec 2026 | **Version 0.3.0 published** to early versions, after its scripted trial; on the file itself the two pages open from their doors | tag `v0.3.0` |
| 24 Dec 2026 | **Version 0.2.1 made the newest for everyone,** by the owner's word; the public file names 0.2.1 and its checksum is the tried file's | tag `v0.2.1` |
| 24 Dec 2026 | The moon with the sun (H8) and why it changes (H9), with their doors on tonight's page: six drawings made from the night's real positions, every number as the board has it; the sources page names the star catalogue | #230 |
| 24 Dec 2026 | **Version 0.2.1 published** to early versions, after its scripted trial | tag `v0.2.1` |
| 24 Dec 2026 | From «ثبّت» until Android's installer is done the app says «يُثبَّت التحديث»; the wait also ends when Android ends the install without telling the app (owner's report) | #228 |
| 24 Dec 2026 | **Version 0.2.0 published** to early versions, after its scripted trial; on the file itself the three pages open from their doors, with the bars dark over each | tag `v0.2.0` |
| 24 Dec 2026 | The moon's month night by night (H5), the next crescent (H6) and the notable moments (H10), with their doors; times drop their seconds; the shell is dark around every moon page; a release holds what belongs together (ADR 0043 amended) | #226 |
| 24 Dec 2026 | **Version 0.1.9 published** to early versions, after its scripted trial; on the file itself the Moon page opens, lists the cities and shows Amman's sky | tag `v0.1.9` |
| 24 Dec 2026 | The Moon page, tonight (H4) and the city (H4b); the head names the night and the month; the moon has light; the city list names «فلسطين» (owner) | #224 |
| 24 Dec 2026 | **Version 0.1.8 published** to early versions, after its scripted trial; on the file itself, at the owner's screen size with no page fonts, the line of page 1 shows its last word whole | tag `v0.1.8` |
| 24 Dec 2026 | No line of a Mushaf page is wider than its page, and no word is cut; the page's letters no longer take the text size | #222 |
| 24 Dec 2026 | The page check: all 604 pages laid out on the real reader, on five screens, in both fonts, at three text sizes. The testing page promised it and the tree had none | #221 |
| 24 Dec 2026 | The scripted trial leaves permissions as a phone has them, so it meets the sheet for leave to notify | #219 |
| 24 Dec 2026 | **Version 0.1.7 published** to early versions, after its scripted trial | tag `v0.1.7` |
| 24 Dec 2026 | The app asks once for leave to notify of its updates, and says when an update is done | #218 |
| 24 Dec 2026 | What the Moon pages need from the engine (paths, a night's moon, the next crescent, the road among the stars, the month), each held to published tables; the map of the Moon pages | #217 |
| 24 Dec 2026 | **Version 0.1.6 published** to early versions, after its scripted trial | tag `v0.1.6` |
| 24 Dec 2026 | The update's notification in all its states (U6), with a download that runs with the app closed; ADR 0044 | #215 |
| 24 Dec 2026 | **Version 0.1.5 published** to early versions, after its scripted trial | tag `v0.1.5` |
| 24 Dec 2026 | A screen reader is given the page ayah by ayah, in the ayahs' own words; before, with the page fonts on the device, it was given the fonts' codes | #213 |
| 24 Dec 2026 | **Version 0.1.4 published** to early versions, after its scripted trial | tag `v0.1.4` |
| 24 Dec 2026 | The reader's player bar as the board draws it (Q4): a caption, six whole controls, × to stop, one row on a phone on its side | #211 |
| 24 Dec 2026 | **Version 0.1.3 published** to early versions: the published 0.1.2 was offered nothing until «النسخ المبكرة» was turned on, then updated to it | tag `v0.1.3` |
| 24 Dec 2026 | The player says it is loading until the sound starts, in the reader's bar and in the dock; the formatting step of the check now really corrects | #209 |
| 24 Dec 2026 | The trial of a candidate runs by itself | #207 |
| 24 Dec 2026 | **Version 0.1.2 published**, with early versions: for everyone, and in the earlier place | tag `v0.1.2` |
| 24 Dec 2026 | Early versions: the switch «النسخ المبكرة», the earlier place, and the rule that an offer only moves forward | #206 |
| 24 Dec 2026 | The working rhythm: checks by change, by version and by week; two search proofs that ran on every check by mistake return to the proof run | #205 |
| 23 Dec 2026 | **Version 0.1.1 published**, the first update: a phone on the real 0.1.0 found it and installed it by itself | tag `v0.1.1` |
| 23 Dec 2026 | Downloads set to «Wi-Fi فقط» go on behind a VPN that runs over Wi-Fi | #203 |
| 23 Dec 2026 | **Version 0.1.0 published**, after its trial on the emulator | tag `v0.1.0` |
| 23 Dec 2026 | Publishing: the version from the tag, signing, the release workflow, the trial of a candidate | #201 |
| 23 Dec 2026 | حسابي, الإعدادات with the update's row, «عن البيت» and the sources | #200 |
| 23 Dec 2026 | The designer's final package; the theme follows its token file | #199 |
| 23 Dec 2026 | The update cycle inside the app, and the check that the store build has none of it | #198 |
| 23 Dec 2026 | The lit-door icon, the splash, and the mark on notifications | #197 |
| 23 Dec 2026 | The main page, one history with no tabs, and the dock | #196 |
| 23 Dec 2026 | The v10 theme: the tokens, the shared components, every screenshot | #195 |
| 23 Dec 2026 | The dependency check strict in every module | #194 |
| 23 Dec 2026 | Test foundations: the speed tests' module and the scripted flows | #193 |
| 23 Dec 2026 | The twelve empty modules removed; a test keeps the build and the module list in step | #192 |
| 23 Dec 2026 | Round 2 of the designer's answers; the app's own update decided from start to end; this page | #191 |
| 23 Dec 2026 | The tracking plan for design v10 and its events; usage counts on by default | #190 |
| 23 Dec 2026 | Roles, opened features, round 2 of the requests | #189 |
| 23 Dec 2026 | The fourth house rule's words | #188 |
| 23 Dec 2026 | The designer's answers to all 29 points; the strict testing of the search; how we build | #186 |
| 23 Dec 2026 | One name: `albayt` in the repository, the code and the app | #185 |
| 23 Dec 2026 | Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4, AGP 9.5.3 | #184 |
| 23 Dec 2026 | Design v10 adopted; the plan, the module list and the testing strategy | #175 |
| 22 Dec 2026 | A voice that does not tremble at other speeds | #174 |
| 22 Dec 2026 | Downloads: a notification, going on after a restart | #173 |
| 22 Dec 2026 | Advanced search that works as a reader uses it; every root and every word proven | #172 |
| Before | The Quran engine, the search and its proofs, the reader of the 1405H Mushaf, listening, astronomy | #1 to #171 |
