# Screens: ذِكر, the radio and the lives' schedule

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### ذِكر (W2c), with the radio's card that plays in place

Built 25 December 2026 in `:feature:dhikr`: first as a frame (stage 4, version 5 of [its map](../stage-4-map.md)), and the same day with the radio playing (version 7). The choices made where the documents are silent are in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The main page's row «ذِكر» opens it.** Back returns to the main page.
- **Opening it starts the radio by itself only when «شغّلها عند فتح ذِكر» is on** (the radio's settings, R3, below; off until the person turns it on). The card then goes from the play to «يُحمَّل الصوت» and on air, as after a press. "The radio's settings (R3)" says when it does not start.
- **The top bar** has the way back and «الذكر», the page's own title on the board; the main page's row is «ذِكر».
- **Two cards, side by side,** «تلاوة اليوم» at the start and the radio at the end, as W2c draws them. From large text (150%) they stand one over the other. Whatever does not fit scrolls under the top bar, which stays: on a phone on its side that is from large text on.
- **«تلاوة اليوم»** is one button, in the five states W2c draws ([its page](daily-reading.md), "The card on ذِكر"; ADR 0062): before the beginning one line and «ابدأ»; after it the hizb in hand, how far in words and in page marks, and the next recitation with its time. A press opens the reading's page, and the Mushaf over it while a hizb is being read.
- **The radio's card plays in place.** It shows «القرآن» with the radio's icon, the dial, the chosen station's name («علي جابر» until another is chosen), and one line under it. Its dial's button starts the radio and stops it; the rest of the card opens the radio's own page (R1). The two are two targets, the dial's a whole 48.

  | The radio | The dial | The card's line | Dot and outline |
  |---|---|---|---|
  | stopped | the play | «اضغط للاستماع» (W2b) | none |
  | its sound on its way | the two bars, with a ring turning around the button | «يُحمَّل الصوت» | none |
  | on air | the two bars | «الآن: سورة الكهف» (W2c) | the on-air dot before «القرآن», and the card's outline |
  | no connection for the surah on air | the play | «تحتاج اتصالًا» (E3) | none |
  | failed | the play | «تعذّر تشغيل الإذاعة» | none |

  - **A radio has no pause.** The two bars stop it: the sound ends and nothing is kept of where it was. The next press joins the present. A press while the sound is still on its way stops it too.
  - **The card says the surah on air, never the ayah,** and only while it is heard. The line follows the air into the next surah by itself.
  - **After a failure the dial is the play again,** and a press tries again. E3 draws the dial faded and off; that is a page that knows it has no connection. This page learns it only from a try that failed, and cannot know that the next one will: a dial that did nothing would leave the person with no way on but the radio's own page.
  - **The line «لا اتصال الآن» under the top bar (E3) is not drawn.** The page does not watch the connection; the card says what its own try found. With downloaded surahs the radio plays with no connection at all (ADR 0052).
  - **When the surah's name cannot be read** from the bundled text, the line says «على الهواء» alone. It never guesses a name.
- **A screen reader hears** the way back as «رجوع»; «تلاوة اليوم» as one button, in one sentence («تلاوة اليوم ، الحزب ٣ ، ٣ من ١٠ صفحات ، التلاوة القادمة الفجر ، ٦:٠٨ ص»); the radio's card as one button with its title, the station and its line («القرآن ، علي جابر ، الآن: سورة الكهف»); and the dial's button apart from it: «شغّل الإذاعة», or «أوقف الإذاعة» while it plays or loads, with «يُحمَّل الصوت» as its state while it loads. What is on air is not announced by itself as it changes: it would be spoken over the recitation.
- **Reduced motion:** the on-air dot does not pulse and the ring does not turn. The dial has no other movement.
- **No dock shows here,** the radio's or the recitation's (ADR [0051](../../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md); "The radio's dock" below). The page holds the radio's own control, the dial of its card, as the reader holds the recitation's bar: one control stops the radio here, not two. A recitation that is playing goes on while the person is here, with no control on the screen, as on the Moon's pages; pressing the dial ends it ("One sound" above).
- **In the column** like every page but the reader: on a tablet the two cards share the column's 560, not the screen's width.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md)): `screen_view` of `dhikr`; a start from the card is `radio_play` with `dhikr`, and so is a start by the page's opening, for which the plan has no value of its own. Nothing is sent for a press on the card's words but the `screen_view` of the page it opens.

- **Under the two cards stands the live's part,** in a build that has the service, and nothing in one that has none ("ذِكر's live part" below).

**Not built yet, and why**

- ~~**The live's own sound and screen**~~ Built: the live's own page (27 December 2026) and «استمع» on its card (28 December 2026; "ذِكر's live part" below). The live's dock (W2e) comes next ([live-heard-beside.md](../live-heard-beside.md)).
- ~~**The reciter's line (S0)** comes with the reciter's screens.~~ Built, with the page that sets a live ("«بث جديد»" below). Its «ابدأ» came with the live's sound (27 December 2026).
- ~~**The announcement line (O8)** is not drawn: nothing sets one.~~ Built, 27 December 2026 ("The announcement line" below).

**Checked by**

- `DhikrScreenTest`, which lays the real page out and reads it as a screen reader and a finger do: what the card says and what its dial is in each of the five states, which part asks for what, what the card «تلاوة اليوم» says before the beginning, after it and while the hizb is not read, that it opens its page and that nothing says «قريبًا», the cards at 200%, and the radio's card reached by scrolling on a phone on its side at 200%.
- `DhikrViewModelTest`, over the radio's real player and a sound that makes no noise: the dial starts and stops, a new start joins the present, the line follows the air, each failure and the next try, and what is counted; and with «شغّلها عند فتح ذِكر» on, each case of the page's opening ("The radio's settings (R3)", "Checked by").
- In the real shell: `RadioJourneyTest` (the main page's row opens the page, the card plays in place; with the switch on the page's opening starts the radio, and not over a recitation), `NavigationJourneyTest` (the row, the page, the radio's page, and Back step by step), `DockJourneyTest`, `ScreenViewsTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped and on air also at 320 dp, on a phone on its side at the three sizes, and on a tablet.
- Not seen or heard on a phone or an emulator.

### The announcement line (O8)

Built 27 December 2026. An owner writes it in «إدارة البيت» ([account.md](account.md), "What an owner sets"); "when on, everyone sees it at the top of ذِكر" (the design's answers, round 2).

- **It stands under the top bar, over the two cards,** in the board's quiet line (`.sysl`), as no W2 frame draws it: words only, centred, nothing to press. It is inside what scrolls, so eighty letters at 200% text never hold the page's room.
- **It comes and goes by itself,** as the phone last heard it from the service: at a start, at each return to the app. It is kept with no connection, and there from the page's first frame.
- **An owner may send it as a notification** (1 January 2027; [account.md](account.md), «أرسله إشعارًا»): «إعلان من البيت» over the line's words, on the phones of whoever is signed in and left the notices on. A tap opens ذِكر, where the line stands. It is on a channel of its own, «إعلانات البيت», made with the first of them, which the phone's settings turn off apart from «أخبار حسابك».
- **Who sees it today:** whoever is signed in. A phone nobody is signed in on asks the service nothing (ADR 0057), and a build with no service has no line; the page is then as it was.
- **It is not on «مواعيد البث», the radio's own page or the main page,** and nothing is counted of it.
- **Checked by** `DhikrViewModelTest`, `DhikrScreenTest` (at 100 and 200%), `OwnersPageJourneyTest` in the real shell, and pictures of the longest line in light and dark at every size.

### ذِكر's live part (W2, W2b, W2c, E3, X1)

Built 26 December 2026 (stage 5, version 10 of [its map](../stage-5-map.md)), in `:feature:dhikr`, over the seam's `Schedule` ([realtime.md](../realtime.md), "The schedule"). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who sees it.** Whoever has a schedule. **Only in a build that has the service,** and there **a person who is signed in**: the real side of the seam asks the service nothing for a phone nobody is signed in on ([ADR 0057](../../adr/0057-the-sign-ins-libraries-on-android.md)), so such a phone's ذِكر is as it was, to the pixel ([realtime.md](../realtime.md), "The schedule, on Firebase"). Sign-in is on trial and offered only with «النسخ المبكرة», so today that is the people who turned it on and signed in. The stand-in's build shows it to a visitor too, which is how the visitor's state below is seen.
- **It stands under the two cards,** and is what the schedule says:

  | The schedule | What stands there |
  |---|---|
  | not here: a build with no service | nothing |
  | on its way | nothing for the first 400 ms, then grey blocks in the part's shape |
  | a live on air (W2) | «البث المباشر» with the pill «مباشر الآن»; the live's card; «القادم» with «الكل», and the next live as one row |
  | none on air, at least one to come (W2b) | «البث القادم» and that live's card with «ذكّرني»; «هذا الأسبوع» with «الكل», and the week's other lives as rows |
  | none on air and none to come | «البث المباشر», and a card: «لا بث الآن», «لم يُعلن عن بث قادم بعد.» |
  | not known, no connection (E3) | «البث المباشر», and a card: «لا نعرف مواعيد البث دون اتصال», «نعرضها حين يعود الاتصال.», «أعد المحاولة» |
  | not known, any other cause | «البث المباشر», and a card: «تعذّرت معرفة مواعيد البث», the cause's own line (a service that does not answer: «الخدمة لا تستجيب الآن ، حاول بعد قليل.»), and «أعد المحاولة» where trying again can help |

- **On air** is a live the rules call running: reciting, in a break, or waiting for a reciter whose connection dropped. A live that is about to begin is still to come. One that ended and keeps its chat is neither, and is not listed: its page comes with the live's own screens.
- **The live's card (W2)** says who recites («القارئ: أحمد»), how many listen, with the icon of people, the live's title, and what was announced: «الحزب ٣», «الجزء ٣٠», «سورة الكهف», or «من البقرة ١٤٢ إلى البقرة ٢٠٢». A surah is named from the bundled text; when that cannot be read the line is left out, never guessed.
  - **Its two ways, in a build that has a sound for a live** (W2, W2d; since 28 December 2026; every state in [live-heard-beside.md](../live-heard-beside.md), "The card on ذِكر"): «استمع» plays the live where the person is, and «ادخل البث» opens the live's own page ([live.md](live.md), "The listener's page"). While it is heard, the line under the title says so in the place of what was announced («تستمع الآن ، البقرة ١٥٢», with the four bars of a sound), «استمع» is «أوقف», and «ادخل البث» is «افتح البث». It is the same live whoever asked for it: one that was asked for on its own page and is still heard shows here.
  - **The buttons keep their place.** The card keeps the room of the tallest line it may have. Why a live that was asked for is not heard stands under the buttons, and the first of them is then what helps: «أعد المحاولة», «استمع» again, or «اسمح» for the phone's leave to reach the devices of its network, which a sheet asks for first.
  - **A person's own live has one,** «عُد إلى بثك», which opens the reciter's page: nobody listens to themselves.
  - **In a build with no sound for a live** it has one, «ادخل البث», and words under it: «الاستماع من هنا يأتي في إصدار قادم.» The versions for everyone are such builds; early versions have the sound since 28 December 2026 ([ADR 0059](../../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)).
  - **A reciter is named after the role's word and a colon,** as the person wrote the name: «القارئ: فاطمة», where the board writes «القارئ عنان المصري» and «مع القارئ …». No line follows a person's gender (the owner, 26 December 2026), and an owner recites too. A reciter who has chosen no name is not named.
- **A live to come** says when it is, on the phone's own clock and calendar: «اليوم», «غدًا», the weekday through the six days after today («الاثنين ٧:٠٠ م»), and the weekday with its date from then on («الجمعة ٨ يناير ٨:٠٠ م»).
  - **The card of the next live** also says how far its hour is, «بعد ٢٠ دقيقة» or «بعد ٩ ساعات», up to a day; and «يبدأ بعد قليل» in that place once the live is about to begin. The lines follow the clock each minute, and are read again whenever the page comes back on screen. A live whose hour has passed and that has not begun says its hour and nothing more.
  - **«هذا الأسبوع»** lists the lives after the next one that are today or within the six days after it, four at most; the rest are behind «الكل». With none of them, the section is not drawn, and «الكل» stands on «البث القادم» when there is more than the one live.
- **The schedule is asked again whenever the page comes on screen, and with each minute while it stands,** and the page follows what the service says: over the stand-in a live that goes on air, or ends, while the page is in front changes it at once; over the real service, at once too since 27 December 2026, by the service's word that the schedule moved ([realtime.md](../realtime.md), "A page that shows the lives follows them"), and within a minute where that word is lost. The count of who listens follows with the minute alone. What was last known is never shown in place of a schedule that cannot be known: a live that was on air then may be over.
- **«ذكّرني»** is the card's button for the next live, and the bell of a row for the others; a row is its bell's switch, whole.
  - **What a reminder is** (since 26 December 2026; ADR 0054, amended): the service keeps it for the person and the live, and sends each of that person's phones that is told of their account a notice **a little before the live's hour** (ten minutes, the rules' own number, which no screen says) **and again when it begins.** The notice is the phone's own, in the app's words: the live's title, and under it «القارئ: أحمد ، موعده بعد قليل. اضغط لتفتح ذِكر.» It names no ayah. A tap opens ذِكر. A live that is cancelled, moved away or never begun has its notice taken down, quietly.
  - **The choice is the service's to keep.** The button and the bell follow the schedule, not the press. Kept, the card's button is filled, with a check, and says «طُلب التذكير»; a press takes it back (a screen reader is told «ألغِ التذكير»). A row's bell is in the accent while it is asked for. While a choice is on its way the card's button cannot be pressed, and a second press on a row asks nothing.
  - **A reminder is for one time.** The next time of a live that repeats begins with nobody's.
  - **While a reminder is asked for, a card under the part says what it brings,** and where it does not reach this phone, why:

    | This phone | The card |
    |---|---|
    | is told of the account | «نذكّرك بهذا البث», «يصلك تنبيه قبل موعده بقليل ، وآخر حين يبدأ. الاستماع من التطبيق يأتي في إصدار قادم.» |
    | does not let the app notify | the leave's own line, «الإشعارات متوقفة في إعدادات الهاتف.», «طلب التذكير محفوظ ، ولا يصل تنبيهه إلى هذا الهاتف حتى تسمح بالإشعارات.», «افتح الإعدادات» |
    | has «أخبار حسابك» turned off | «أخبار حسابك متوقفة على هذا الهاتف», «طلب التذكير محفوظ ، ولا يصل تنبيهه إلى هذا الهاتف حتى تشغّلها.», «افتح أخبار حسابك», which opens that page of الإعدادات |
    | is told nothing now (the service could not be given it) | «طلب التذكير محفوظ», «لا يصل التنبيه إلى هذا الهاتف الآن. نحاول مرة أخرى عند فتح التطبيق.» |

    The last sentence of the first card stands in a build with no sound for a live, and not in one that has it: a person who is reminded is told, before the notice comes, that the app does not play the live yet.
  - **Where the phone does not let the app notify, turning one on asks first (X1):** a sheet, «نذكّرك قبل البث» (the board's), «نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل موعده بقليل ، وآخر حين يبدأ.», with «اسمح» and «ليس الآن». «اسمح» keeps the choice and opens the phone's own question, or its settings where the phone asks no more; «ليس الآن», the scrim and Back keep nothing, so it is asked again at the next press. Taking a choice back asks nothing. When the phone's answer changes, the seam is told, and a phone that now lets the app notify is given to the service.
  - **A visitor is offered no reminder.** A reminder is sent to a phone, and a phone's address is kept only with an account (ADR 0054, amended); no second way to keep an address is built. So a visitor's card has no «ذكّرني» and their rows no bell, and a card under the part says «التذكير ببث يحتاج حسابًا», «يُرسل التنبيه إلى هاتف صاحب الحساب.» Where the build offers the way in it has the button «دخول», which opens it; where that way in is on trial the line ends «والدخول ما زال قيد التجربة.» A build that offers no way in says the two lines and offers nothing. *In the app as handed out a visitor has no schedule at all, so this is seen in the stand-in's build alone.*
  - **Refused, or failed:** one line over the page's foot, said by itself to a screen reader. «بدأ هذا البث.» for a live that has begun, «لم يعد هذا البث في المواعيد.» for one that is gone, «التذكير يحتاج حسابًا.» for a press that reached the service from nobody, and «تعذّر حفظ التذكير ، » with the cause's own line and «أعد المحاولة» for a failure.
    - **How long the line stays** (the design's answers of 30 December 2026, "How long a line with a button stays" and "A failure that belongs to no page"; built 31 December 2026). **With «أعد المحاولة»** it has no time of its own. It stays until the button is pressed; until the page is left for another (ذِكر for «مواعيد البث», a live, the radio, a way back), so that it is not there on return; or until there is nothing left for it to mend, by what the schedule says when it is next read: the reminder is as it was asked (the answer was lost, not the choice), or the live is no longer among those to come. Then «أعد المحاولة» asks nothing more. **With nothing to press** (the three refusals, and a failure whose cause has no «أعد المحاولة») it goes by itself after six seconds, the design's time for a failure said with the alert mark; said again, its time begins again.
    - **Not known to the page:** that a connection came back. The app has no watch on the connection, so a line that says «لا اتصال الآن.» waits for the press, or for the schedule to say the reminder is kept.
- **«الكل»** opens «مواعيد البث» (below).
- **Not here, though the seam and the service have it:** "tell me of every live" (ADR 0054). A switch is drawn only if it does something today, and no live can be begun from the app until its sound is built: it joins «أخبار حسابك» with «ابدأ».
- **A screen reader hears** each section's title as a heading; the live's card as one thing («القارئ: أحمد ، ١٬٤٢٠ يستمعون ، تلاوة المساء ، الحزب ٣»), with the count in words that say what is counted, and the line it has while it is heard in the place of what was announced; its buttons apart from it; «الاستماع من هنا يأتي في إصدار قادم.» as words; why a live is not heard by itself, once, when it comes, and nothing by itself while a recitation is heard; the next live's title as a heading, then its line; a row as one switch with its lines, whose state is «طُلب التذكير» or «لم يُطلب التذكير».
- **Reduced motion:** the pill's dot does not pulse, and the sheet comes without sliding.
- **Sizes:** everything is inside the screen and reached by scrolling at 320 dp at the largest text. In the column like the rest of the page.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), v3.18): `live_remind` with `on`, when the service kept a choice, from this page or from «مواعيد البث»; `screen_state` of `dhikr`, `offline` or `error`, once in a visit, while the schedule cannot be known. A schedule with no live in it is no dead end of ذِكر: its radio is there. Nothing says which live, who recites or when. `permission_answer` is still owed, as for the moon's and the update's sheets.

**Checked by**

- `ScheduleViewModelTest`, over the stand-in for the service and its real rules, and over a schedule written by hand: every state of the schedule, the scripted live stepped from its announcement to the end of its kept chat, «ذكّرني» kept, taken back, asked first where the phone may not notify, held while it is on its way, refused in both ways, failed by each of the nine causes and tried again, and what is counted; a visitor refused, with and without a way in; whether a reminder reaches this phone; whoever may recite, with the lives they set marked theirs; and the schedule asked again with each minute; and, over the real sound of a live with a voice server the test answers for: «استمع» in place of a radio that played, «أوقف», a live another page asked for, a failure and the next one in a row, and the phone's leave to reach its network with each of its answers.
- `LiveWhenTest`: a live's day and hour across midnight, in three time zones, on the two nights the clocks change, and an hour that has passed.
- `ScheduleViewModelTest`, for how long the line stays: six seconds for one with nothing to press, counted from the last; none for one with «أعد المحاولة», which goes when the page is left, when the live is no longer to come, and when the schedule says the reminder is kept, and stays while it says it is not. `LiveScheduleJourneyTest`, through the running app: a reminder that was not kept says so until «الكل» is opened, and is not there on return (it fails without the change). `LiveSectionTest`, which lays the real page out and reads it: each row of the table above, every cause, the card with no button, each line's words, both ways to «ذكّرني», the sheet, the card that says what a reminder brings and each of the three reasons it does not reach this phone, a visitor's page with and without a way in, the line of whoever may set a live with the lives they set, the line over the page, and the page at 320 dp at the largest text. A page with no service says none of the part's words.
- In the real shell, with the stand-in bound, `LiveScheduleJourneyTest`: a member asks to be reminded, meets the sheet, allows, reads that the reminder is kept and does not reach the phone until the leave is given, and the stand-in's service sends their phone the reminder ten minutes before the hour; on the page of every live, with the leave given, the page says what the reminder brings; a visitor sees the schedule, is offered no reminder and opens the way in from the card; a reciter sets a live from his line, sees it on ذِكر, changes it and takes it off; a member has no such line and an owner has one; the page of every live; the scripted live goes on air and ends; the same on a phone that knows of the schedule only what it last asked, where an open ذِكر and the main page's row follow a live begun and ended elsewhere with nobody's press; the schedule not known; a person who holds a role, who is never counted; and a build with no service, page by page.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; the states the board draws also at 320 dp, on a phone on its side and on a tablet. No picture of the page as a published build shows it changed.
- Against the Firebase emulator suite, with the real side of the seam bound: `EmulatorScheduleTest` and the contract ([realtime.md](../realtime.md), "Proven against the emulator suite").
- Scripted drives for a developer's build, `tooling/flows/live-schedule.yaml` (a visitor's, then a member's) and `tooling/flows/live-set.yaml` (a reciter's: `-Palbayt.standIn=ahmad`). Neither names a day it cannot know, so both hold at any hour; as rewritten for that they are not run yet.
- Not seen on a phone or an emulator. The iPhone's pictures are the weekly check's.

### «مواعيد البث», the page of every live

Built 26 December 2026 with the live's part. No frame draws it (the map's part 1, "What this stage needs and no frame draws", 5): it is the schedule whole, in the rows W2 and W2b draw.

- **Opened by** «الكل» on ذِكر. Back returns there. Only a build with the service has a way to it.
- **The top bar** has the way back and «مواعيد البث», E3's own word for what the page lists.
- **One list.** The lives on air first, each with «مباشر الآن» before who recites it, and no bell; then every live to come by its hour, each with its bell, as on ذِكر. Under a row's line stand what it recites and, for a live that repeats, on which days: «الحزب ١ ، يتكرر: كل يوم», «سورة الكهف ، يتكرر: الجمعة». The days are in the week's own order, from Saturday.
- **Its other states are ذِكر's own:** grey blocks while the schedule is on its way, E3's card with no connection, the cause's line for any other failure, and «لا بث الآن» when it holds no live. «ذكّرني» asks first in the same sheet, and the same card under the list says what a reminder brings, or for a visitor that one needs an account.
- **The radio's dock shows here** while the radio plays: it is a page of ذِكر with no dial of its own ("The radio's dock" below). So does a live's while one is heard beside the app ([live-heard-beside.md](../live-heard-beside.md), "The dock"). The recitation's does not.
- **Counted:** `screen_view` of `live_schedule`, reached from `dhikr`; `screen_state` of `live_schedule` with `offline`, `error` or `empty`, once in a visit; `live_remind` as on ذِكر.
- **Checked by** the tests of the live's part above; `ScreenViewsTest` (its name and its door); `DockJourneyTest` (each sound's dock on it); and its pictures: the list, empty, without a connection, with a service that does not answer, with the sheet, and with the line over it.

### «بث جديد» (S1), and the line of whoever may set a live (S0)

Built 26 December 2026 (stage 5, version 14 of [its map](../stage-5-map.md), in part), in `:feature:dhikr`, over the seam's `Schedule` and the rules of `:core:live` ([realtime.md](../realtime.md), "The schedule"; [live-rules.md](../live-rules.md), "A live's place in the schedule"). What was decided where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

**A live is set, changed and cancelled here; it is begun only in a build that has a sound for a live** (since 27 December 2026; [live.md](live.md), "The reciter's page"). A live with no sound is not on air: a card that said «مباشر الآن» over silence, and a notice that said a live began to someone who then hears nothing, would not be true. **No published build has a sound,** and in one without it everything below is as it was: no «ابدأ», no «الآن», and the page says so in one plain line. Where a build has one, what differs is under "Where a live is heard".

**The line (S0)**

- **Whose it is.** A «قارئ», and an owner, who recites with no other role (the owner, 26 December 2026). Nobody else has it, and a schedule that is not known has none: a live is set through the service.
- **Where it stands.** Between the two cards and the live's part, as S0 draws it: an outlined box with the microphone's mark.
- **What it says.** For a «قارئ», «لك دور القارئ في البيت»; for an owner, «لك أن تتلو في البيت» (the board's «أنت قارئ في البيت» follows its reader's gender, and an owner holds no such role). Under it «بثك القادم: غدًا ٦:٠٠ ص», the next live they set, on the phone's own clock; or «لم تحدّد بثًا بعد». At its end, «بث جديد».
- **Under it, «ما حدّدته من بث»:** each live they set that has not begun, as a row with its title, its day and hour, how it repeats, and «غيّره أو ألغِه». A press opens that live's own page. With none, the section is not drawn.
- **Where a live is heard,** the line's one button is what he came for:

  | His lives | The line | The button |
  |---|---|---|
  | one on air | «بثك مباشر الآن: تلاوة المساء» | «عُد إلى بثك», which opens his page of it |
  | one about to begin (ten minutes before its hour, by the rules; or set for «الآن») | «بثك جاهز: تلاوة المساء» | «ابدأ», which opens the check (S2) |
  | none of these | as above | «بث جديد» |

  In the first two «بث جديد» stands at the head of «ما حدّدته من بث». The rules let a live begin earlier than ten minutes before its hour; no button offers it (S0: "when its time comes"). The card of his own live on air has «عُد إلى بثك» in the place of «انضم للبث»: he returns to his live, and does not listen to it.

  **The line follows the newest of two things: the schedule, and who the person is** (31 December 2026). Whose a live is cannot be said before the person is known, and making the page's lives takes a moment, since each surah they name is read from the phone. The schedule and the person are therefore read as one, and a reading is dropped when a newer one begins. Before this they were read apart, and one begun earlier could end last and stay on the page: a reciter who opened the app while his live was on air could be left with no «بثك مباشر الآن» and no «عُد إلى بثك», until the schedule was next read: at the next minute's asking, or when the page was opened again, and longer on a phone that could not ask. It was found by a test of the running app that waited thirty seconds for that line, once in the night's two dozen whole checks. `ScheduleNewestReadingTest` holds every reading and lets them end in every order there is; both of its tests failed before the change.
- **An owner changes and cancels another person's live** by the rules and in the service, and has no page for it yet: these rows are the lives the person set.

**The page (S1)**

- **Opened by** «بث جديد», and for a live already set by its row. Back returns to ذِكر. No dock of either sound stands over it: it is a page that is written on. It has no `screen_name`: a screen only a reciter and an owner see has none (tracking plan, rule 6), and whoever holds a role is never counted.
- **Its title** is «بث جديد»; for a live already set, «بثك».
- **Each part's title belongs to what is under it:** it has the board's room, 8 over it and 6 under (`.sec`), and the title's field keeps 10 under itself (`.field`). Until 30 December 2026 the page left these out, and «العنوان» stood against the stepper over it.
- **«ماذا ستقرأ؟»:** three segments, «حزب», «جزء», «سورة», and under them a stepper, the board's own piece (a value between a minus and a plus): «الحزب ٣», «الجزء ٣٠», «سورة الكهف». It stops at its ends (sixty, thirty, 114), and another segment starts at its first.
  - **A press moves a stepper by one; a button that is held repeats.** After 400 ms the value moves by itself, first every 160 ms and then faster, each wait 85% of the one before, down to one move every 40 ms (twenty-five a second). So the 114th surah is about five seconds of holding from the first, the sixtieth day about three, the last hour about two. It stops when the finger lifts or leaves the button, and at the value's end; the lift that ends a hold is not one press more. Every stepper on the page does so: what is recited, the day, the hour, the minute. A screen reader's activation always moves by one. The numbers are the design system's own ([design requests](../../design-requests.md), "Decided, not asked").
  - A surah is named from the bundled text; one that cannot be read is «السورة ١٨», never guessed.
  - **«من آية إلى آية» is not here:** the board draws no picker for a range's two ends ([the map](../stage-5-map.md), "What this stage needs and no frame draws", 11). The rules and the service take a range; no page makes one.
  - **The line under the board's stepper** («البقرة ١٤٢ إلى ٢٠٢ ، ١٠ صفحات») and «هذا حزب اليوم في ورد البيت. يُقفل تتبّع الآية على هذا النطاق.» are not here: the first needs a hizb's ends as the page would say them, the second speaks of the daily reading and of tracking, which are later ([the map](../stage-5-map.md), point 43). A new live starts at the first hizb.
- **«العنوان»:** one field, with «تلاوة المساء» in its place while it is empty, and under it «يظهر في المواعيد لكل من دخل بحسابه ، وفي التذكير.» (the schedule is answered to a person who is signed in: [realtime.md](../realtime.md), "The schedule, on Firebase"). It is kept without the spaces around it; 1 to 60 characters (the rules' `planFault`). Past that the line under it says «أطول عنوان ٦٠ حرفًا.»
- **«الموعد»:** three steppers, for the day, the hour and the minute.
  - **The day** is said as a live's own line says it: «اليوم», «غدًا», the weekday through the six days after, then the weekday with its date. From today to sixty days on.
  - **The hour** is the clock as the app writes it («٨:٣٠ م»); its two buttons move by an hour. **The minute** («الدقيقة ٣٠») moves by five. Each stops at its ends, and does not turn over into the next day.
  - **They are the phone's own clock.** Under them: «بتوقيت هاتفك. يراه كل مستمع بتوقيته.»
  - **A new live opens at the next whole hour,** which after eleven at night is tomorrow's first.
  - **An hour that has passed** is said under them, by itself to a screen reader: «هذا الموعد مضى. اختر موعدًا قادمًا.»
  - **«الآن» and «لاحقًا»** stand first under «الموعد» where a live is heard, for a new live, with «الآن» chosen as the board draws it. With «الآن» there is no day, no hour and no «يتكرر»; the foot's button is «التالي: فحص الصوت»: the live is set to begin at once, and its check opens in this page's place. In a build with no sound neither is here, and every live is for a later hour.
- **«يتكرر»:** three segments, «لا», «كل يوم», «أيام محددة». For the third, seven chips, the weekdays from Saturday, each chosen or not. For a live that repeats, «يبقى في ساعته عندك حين يتغير التوقيت.»
  - **The weekday of the live's own day is always one of its days** (engineering's ruling, 26 December 2026, not the owner's; the rules' `planFault`, `DayNotAmongDays`). "On Monday, repeating: Friday" is no plan: by the rules it would be one time on a Monday and then every Friday, which no reciter means.
  - **It is chosen by itself** when «أيام محددة» is opened, so a plan never stands with no day chosen and no line asks for one.
  - **It cannot be let go** while it is the day's own: its chip stays chosen, and a press on it does nothing. Under the chips: «يوم الموعد واحد من أيام التكرار دائمًا.»
  - **When the day is moved its chip follows it:** the day it left is let go and the day it came to is chosen. The days the person chose themselves stay as they put them, and so do a live's other days when its own page is opened.
  - **The service holds a plan to the same rule:** one whose day is not among its days is answered as a fault, like any plan the app should never have sent.
- **«المشرفون» is not here.** The list gives nobody a tool (the rules, proposed 22), and nobody attends a live that cannot be entered.
- **Over the foot,** in a build with no sound, one plain line: «بدء البث من التطبيق يأتي مع الصوت ، في إصدار قادم. الآن تحدّد الموعد ، فيظهر في المواعيد ويُذكَّر به من طلب.» Where a live is heard, for a later one: «حين يقترب موعده تجد «ابدأ» في ذِكر.»
- **The foot** is one button, «حدّد الموعد», off until the plan is whole: a title, and an hour to come. Pressed, it cannot be pressed again until the service has answered. Granted, the page closes and the live is on ذِكر: in the person's own, and in the schedule of whoever is signed in.
- **A live already set** opens with its plan as the schedule has it. Its button is «احفظ التغيير», and under it «ألغِ هذا البث», in the danger form.
  - **«ألغِ هذا البث» asks first,** in a sheet: «تلغي هذا البث؟», «يُزال من المواعيد. من طلب التذكير به لا يصله تنبيه.», with «ألغِ البث» and «تراجع». For a live that is about to begin, whose reminder has gone out: «يُزال من المواعيد. من وصله تنبيه بقرب موعده يُسحب تنبيهه.»
  - **A live that is no longer in the schedule** (over, begun, or taken off from another phone) has nothing to change: the page says «لم يعد هذا البث في المواعيد.» and holds nothing else.
  - **Until its plan is read** the page shows its bar alone.
- **What the service refuses is said in one line over the foot,** by itself to a screen reader, each in its own sentence:

  | The rules' reason | The line |
  |---|---|
  | the hour has passed | «هذا الموعد مضى. اختر موعدًا قادمًا.» |
  | not a reciter | «ليس لك دور يحدّد بثًا.» |
  | not the reciter | «هذا البث ليس لك.» |
  | already begun | «بدأ هذا البث ، فلا يُغيَّر ولا يُلغى.» |
  | ended | «لم يعد هذا البث في المواعيد.», and the page holds nothing else |
  | needs an account | «تحديد بث يحتاج حسابًا.» |
  | any other | «تعذّر ذلك الآن.» |

- **A failure** is «تعذّر حفظ الموعد ، » or «تعذّر إلغاء البث ، » with the cause's own line, and «أعد المحاولة» where trying again can help.
- **A screen reader hears** each section's title as a heading; a stepper's value as one thing, the hour as «الساعة ٨:٣٠ م»; each of its buttons by what a press does («الحزب التالي», «اليوم السابق», «خمس دقائق أكثر»), its activation moving by one whatever a held finger does, and one that has nowhere to go as off; a chosen weekday as chosen; a button that cannot be pressed as words.
- **Reduced motion:** the sheet comes without sliding.
- **Sizes:** everything is inside the screen and reached by scrolling at 320 dp at the largest text, each stepper's buttons whole targets; the keyboard does not cover the field.
- **Counted:** nothing.

**Checked by**

- `LivePlanViewModelTest`, over the stand-in and its real rules, and over a schedule written by hand: how the page opens, where the person is; each control to its ends; a plan held back while it is not whole or its hour has passed; with chosen days, the day's own weekday chosen by itself, not let go, following the day, and the person's own days staying, on a new live and on one already set; no plan leaving the page with its day outside its days, over two weeks of days and every weekday pressed; a live set, changed and cancelled as the schedule then has it, by a «قارئ» and by an owner; the hour as the moment where the person is; every refusal in its own sentence; a failure by each of the nine causes, said again as twice, and tried again; a request on its way holding the form still; a live that is gone or was begun since.
- `LivePlanScreenTest`, which lays the page out and reads it: what stands on it and what does not, each control by its name and what a press asks, the weekdays from Saturday with the day's own chosen and the line under them, the foot's button off until the plan is whole, the question before a cancelling, every sentence, a live that is gone, and the page at 320 dp at the largest text.
- In the real shell, with the stand-in bound: `LiveScheduleJourneyTest` (a reciter sets a live from his line, sees it on ذِكر, changes it, and takes it off; nothing of it counted), `DockJourneyTest` (no dock of either sound on the page).
- Against the Firebase emulator suite: the contract's promise for changing and cancelling, and `EmulatorScheduleTest` ([realtime.md](../realtime.md)).
- Pictures on Android: the page as it opens and whole, a live's own page, the question, each thing that keeps a plan from being whole, a refusal, a failure, a live that is gone; the line on ذِكر for a «قارئ» with lives set and for an owner with none.
- The stepper's own tests, in the design system (`LivePiecesTest`): one press moves one; a screen reader's activation moves one; a finger that lifts before the wait has pressed once; held, the value moves after 400 ms, more in its second second than in its first, and twenty-five times a second at its fastest; the 114th from the first within six seconds, stopping there; released, it stops, and the lift is not a press; a finger that leaves the button stops it; a button that is off does nothing, pressed or held.
- A scripted drive for a developer's build, `tooling/flows/live-set.yaml`. The main session ran it on an emulator on 26 December 2026, at ten past eleven at night: the journey held by hand, and the drive failed where it named a day and where it pressed a title that two rows have. It is rewritten to hold at any hour and to press the person's own row by its line; that form is not run yet.
- Not seen on a phone by me. The iPhone's pictures are the weekly check's.

### The radio's own page (R1), «إذاعة القرآن»

Built 25 December 2026 (stage 4, version 7 of [its map](../stage-4-map.md)), in `:feature:dhikr`. The board draws it on air; the other states are ours, from the words the answers give ([design-requests.md](../../design-requests.md), "Decided, not asked").

- **Opened from** the words of the radio's card on the ذِكر page, and from the words of the radio's dock on the main page. Back walks out the way it was entered. The row «الإذاعة» of الإعدادات opens it too, with its settings open over it ("The radio's settings (R3)" below).
- **The radio's dock does not show here** (ADR 0051): the page holds the radio's own control, its dial. A live's does, while one is heard beside the app: the dial is another sound's.
- **The top bar** has the way back, «إذاعة القرآن», and at its end the gear, which opens the radio's settings (R3, below) in a sheet over the page. It is there in every state of the radio. A screen reader hears it as «إعدادات الإذاعة».
- **The head** is the dial, the reciter's name, «علي جابر», one line under it, and under that what comes next:

  | The radio | The dial | The line | Under it |
  |---|---|---|---|
  | stopped | the play | «اضغط للاستماع» | nothing |
  | its sound on its way: from the tap to the first sound, and whenever it waits for more | the two bars, with a ring turning around the button | «يُحمَّل الصوت» | nothing |
  | on air | the two bars | the on-air dot, then «على الهواء ، الآن: سورة الكهف» | «بعدها: سورة مريم» |
  | no connection for the surah on air | off: faded, and it cannot be pressed | «الإذاعة تحتاج اتصالًا» | «أعد المحاولة» |
  | failed | the play | «تعذّر تشغيل الإذاعة» | «أعد المحاولة» |

  - **A radio has no pause.** The two bars stop it, and the next start joins the present ("The radio: what its player does" above).
  - **«الإذاعة تحتاج اتصالًا» is said only when the surah on air is not on the phone and could not be fetched** (ADR 0052). With that surah downloaded the radio plays with no connection, and says nothing of one.
  - **«أعد المحاولة» is a start like the dial's.** After a failure that is not the connection the dial is the play too, and either tries again.
  - **Stopped, the page says «اضغط للاستماع» and no surah.** The app could work out what is on air without playing, but a line that names a surah beside a silent dial reads as if it were playing; and the surah would have to be kept moving on a page where nothing sounds.
  - **When a surah's name cannot be read** from the bundled text, the line says «على الهواء» alone, and nothing is said of what comes next.
- **Three rows,** the same in every state:
  - **«المحطة»** with «علي جابر», the reciter's name and nothing else. The board's line is «علي جابر ، حفص عن عاصم»; the app names no riwayah (the owner, 26 December 2026, in Arabic; in substance: "the matter of the riwayah in the recitation: drop it, and take it out of the radio; we do not want to speak of it in the app"; [design-requests.md](../../design-requests.md), "The app names no riwayah"). The name is then on the page twice, in the head and in this row. A press opens the stations (R2, below).
  - **«مؤقت النوم»,** the radio's own ("One sound" above). The row says what is chosen in the radio's own words, «مطفأ», «١٥ د», «٣٠ د» or «ساعة», and while a timer counts the time left, in whole minutes with the one under way counted («بقيت ١٢ دقيقة»), then «حتى نهاية الآية» while the ayah on air is heard out. A press opens the radio's settings, the same sheet the gear opens, where the timer is chosen: **the sheet is the one place it is chosen.** The row had a sheet of its own for the four choices until R3 was built (26 December 2026); that sheet is gone. It is not drawn until the kept choice is read.
  - **«افتح السورة التي تُتلى»** with «في المصحف ، لتتابع بعينك». It opens the Mushaf at the ayah on air at that moment, over this page; Back returns here. **The radio is not touched:** it plays on in the reader, or stays off. The reader starts no recitation by being opened. While the radio plays, the reader holds the radio's dock in its player bar's slot, lights the ayah on air and turns the page with it ([the reader](reader.md), "The radio on the Mushaf page"; since 26 December 2026). «استمع» there starts a recitation, which ends the radio ("One sound"). It works while the radio is stopped too: the air goes on whether or not anyone listens, and the page then opens at that ayah, lit as the verse of any jump is, with no dock.
- **Under the rows:** «كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.»
- **Never an ayah's number** on this page, in any state.
- **A screen reader hears** the dial's button as on the card («شغّل الإذاعة», «أوقف الإذاعة», its state «يُحمَّل الصوت» or «تحتاج اتصالًا»); the lines as they are written; «المحطة ، علي جابر» as a button with what a press does, «تغيير الاختيار»; the timer's row with what a press does, «تغيير الاختيار»; the gear as «إعدادات الإذاعة». The words that say the radio could not be had are said by themselves when they come. What is on air, and the time left, are not: they would be spoken over the recitation.
- **Reduced motion:** the dot does not pulse, the ring does not turn, and the sheet comes without sliding.
- **Whatever does not fit scrolls under the top bar,** which stays. In the column like every page but the reader.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When the radio is counted"): `screen_view` of `radio`; a start from here, by the dial or by «أعد المحاولة», is `radio_play` with `radio`; «افتح السورة التي تُتلى» is `radio_open_surah`, once for each time the Mushaf is opened. Choosing the timer sends nothing. What the settings send is in their own part below.

**The stations (R2).** Built 2 January 2027 (version 0.45.1; the owner, the same day: "support radio with each reader"; [ADR 0077](../../adr/0077-a-station-for-each-reciter.md)).

- **There is a station for each reciter,** in the order the reciters came into the app. The sheet «المحطات» has a box for each: the reciter's name, and under it the surah it is on now, «الآن: سورة الكهف», which changes by itself while the sheet is open. The one chosen has its circle filled, and the four small bars at its end while it is heard.
- **Under them:** «محطة لكل قارئ. تغيير المحطة يدخلك في الموضع الذي بلغته.» The board's line names the riwayah, and the app does not.
- **A press chooses and closes the sheet.** While the radio is heard, or its sound is on its way, the new station is joined where it is now and the first is heard no more; it is one listening for the counts. After a failure the new station is tried at once. A radio that is off stays off, and the next start is the new station's.
- **It is kept on the phone,** and is the same station on the card, on this page, in the docks, in the Mushaf and on the widget.
- **It is not the reciter of the Mushaf's page.** Each is chosen in its own place, and neither changes the other.
- **The choice sends nothing** until the tracking plan names it.

**Not built yet**

- **Three of the settings' four switches** ("The radio's settings (R3)" says why each waits).
- **Outside the app:** the notification, the lock screen and the headset's buttons as N1 and G3 draw them (versions 9 and 13).

**Checked by**

- `RadioScreenTest`, which lays the real page out and reads it: the head in each of the five states, the gear in each, the three rows, what a screen reader is told, every target's size, the page at 320 dp at the largest text, and every row reached by scrolling on a phone on its side at 200%.
- `RadioViewModelTest`, over the radio's real player: every state, the timer chosen, kept, counting and stopping the radio at the ayah's end, the Mushaf opened at the ayah on air with the radio playing and stopped and without timings, and what is counted.
- In the real shell, over the app's own table and loop: `RadioJourneyTest`, which also follows «افتح السورة التي تُتلى» into the reader ([the reader](reader.md), "The radio on the Mushaf page").
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped, on air and without a connection also at 320 dp; on air also on a phone on its side and on a tablet. Every one of them changed on 26 December 2026, by the gear; and again the same day (110), by the row «المحطة», which lost the riwayah. `RadioScreenTest` holds that row to two words and no more: «المحطة» and the reciter's name.
- Not seen or heard on a phone or an emulator.

### The radio's settings (R3), «إعدادات الإذاعة»

Built 26 December 2026 (stage 4, version 12 of [its map](../stage-4-map.md); the owner: "Radio you can do settings"), in `:feature:dhikr`. The board draws a sheet with the timer and four switches. **A switch is drawn only if it does something today:** one of the four is, and the reasons for the other three are below. What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Opened by** the gear of the radio's own page, by that page's row «مؤقت النوم», and by the row «الإذاعة» of الإعدادات ([account.md](account.md)).
  - **From الإعدادات the radio's page arrives with the sheet already over it:** the same page and the same sheet, not a second form of either. Back closes the sheet and leaves the person on the radio's page, which is whole and works as from any other way in; Back again returns to الإعدادات. The sheet is opened so once, when the page is first shown: coming back to the page from the Mushaf does not open it again.
  - **That row says the two choices in one line** («مؤقت النوم ٣٠ دقيقة ، تبدأ عند فتح ذِكر»), and follows what is chosen in the sheet.
- **It is a sheet over the page:** the scrim, a press outside it, or Back closes it, and the page under it is as it was. It does not open until the kept choices are read.
- **Its title** is «إعدادات الإذاعة», a heading.
- **«مؤقت النوم»** is a label over four segments: «مطفأ», «١٥ د», «٣٠ د», «ساعة». It is the radio's own timer ("One sound"; the map's point 34), the one the radio's player already had.
  - **A press on a segment chooses it, and the sheet stays open:** the segment that holds moves, and the page's row under the sheet says the same. The choice is kept on the phone.
  - **While the radio plays the time counts from the choice;** otherwise from the next start. A press on the segment that holds starts the time of a timer that counts over. «مطفأ» ends the count.
  - **While a timer counts, the time left stands at the end of the label's line,** in the words the page's row says it with: «بقيت ١٢ دقيقة», and «حتى نهاية الآية» while the ayah on air is heard out. With none counting, nothing stands there. **Where the label and the time left no longer share a line,** with 8 between them, the time left moves under the label, at the line's start, over the segments; neither is cut or broken to make room (the design's answers of 30 December 2026, "The radio's sheet with one switch"; built 31 December 2026). At the app's sizes today the two share the line at 320 dp at the largest text; the rule is for narrower places and longer words.
  - **This sheet is the one place the timer is chosen.** The page's row says the choice and the time left, and opens this sheet.
- **«شغّلها عند فتح ذِكر»,** with «تكمل آخر محطة» under it, is a switch whose whole row is pressed. **Off until the person turns it on.** It starts the station last chosen.
  - **On, the ذِكر page starts the radio when it is opened,** once for each opening: from the main page's row, or however else the page is first shown. Coming back to it from the radio's own page is not an opening. Turning the switch on starts nothing by itself.
  - **It joins the present,** as a press does, and is the same listening from then on: the dial stops it, its timer counts from the opening, and it is stopped for good until the page is opened again or a press starts it.
  - **It does not start, and nothing is said, when:**
    - **the radio is already under way;**
    - **another sound has the player** (ADR 0038, "One sound"): a recitation that plays, that is on its way, or that stands paused or ended with its bar or its dock still there. A start nobody pressed stops nothing, and takes no one's place in what they were hearing. A press on the dial still starts the radio over the recitation, as it always did;
    - **there is no way to play:** the surah on air is not on the phone and cannot be fetched, for want of a connection or for any other reason. The card stays the play with «اضغط للاستماع» as it was; it does not say «يُحمَّل الصوت», «تحتاج اتصالًا» or «تعذّر تشغيل الإذاعة».
  - **A start made by the switch that fails before any of it is heard ends as if it had not begun:** the card goes back to the play and says nothing of a failure (the source answered, from what it fetched earlier in this run, and the file itself could not be opened). Once it has been heard it is a listening like any other, and a failure after that is said.
  - **It starts on any connection,** mobile data too, as a press does (the map's point 26): the person turned it on, and «التنزيل عبر» is about downloads.
- **Not drawn, each because it would do nothing today:**
  - **«أوقفها عند بدء البث»** comes with the live (stage 5). There is no live to stop the radio for.
  - **«توفير البيانات»** («جودة أقل على شبكة الجوال»): the reciter's sound does not exist in a lower quality at the source the app uses. The `recitation` function hands the app the one file Quran Foundation's `chapter_recitations` gives for a surah (`firebase/functions/src/recitation.ts`; for this reciter `https://download.quranicaudio.com/quran/ali_jaber//018.mp3`), and the ayahs' times and the radio's own table (ADR 0052) are made for that file and no other. A switch that changed nothing would not be true. It joins when a second file exists with times of its own (the map's point 16).
  - **«أظهرها على شاشة القفل»** («مع زر الإيقاف»): it cannot be made true on Android in a small change, and could not be seen to be true here.
    - Media3 1.11.2's own notification is made public for the lock screen with no way to choose otherwise (`DefaultMediaNotificationProvider.createNotification` is final and sets `VISIBILITY_PUBLIC`), and `PlaybackService` holds one session for the recitation and the radio together. To follow the switch the app would need a notification maker of its own around Media3's, for the radio alone.
    - Whether that would even take the radio off the lock screen is not said by Android's documentation: since Android 11 the lock screen shows a media player for any notification in the media style with a session, and the documentation gives the notification's visibility no word in it. It would have to be tried on phones of several Android versions, which this piece could not do.
    - It joins with the radio's notification as N1 draws it (version 9), where the notification is made the app's own. Until then the radio is on the lock screen whenever it plays, which is what the design's own default («on») asks.
- **Every choice is kept across restarts** (`PreferencesRepository`: `radio.sleepTimer`, `radio.autoplay`). Only a choice is kept: off, for either, is nothing kept.
- **A screen reader hears** the title and «مؤقت النوم» as headings; each segment as a tab, the one that holds as selected, «١٥ د» as «١٥ دقيقة» and «٣٠ د» as «٣٠ دقيقة»; the switch's row as one switch with both its lines, «مفعّل» or «مغلق». The time left is not said by itself as it changes: it would be spoken over the recitation.
- **Reduced motion:** the sheet comes without sliding.
- **Sizes:** the sheet is never taller than nine tenths of the screen, and scrolls inside itself past that; at 320 dp at the largest text its four segments and its switch are whole and inside the screen, and the time left stays on the label's line; narrower than the two need, it is under the label.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "Where a setting starts" and "When the radio is counted"): the switch sends `setting_change` with `radio_autoplay` and `on` or `off`, when it changes and never for the value it has. A start by the page's opening is `radio_play` with `dhikr`, once, when a listening begins; one that failed before it was heard sends its `radio_stop` with `error` and `0-1` too. Choosing the timer sends nothing, as before. The sheet is not a screen of its own: no `screen_view` of `radio_settings` is sent (the map's point 25). Opened from الإعدادات it is the radio's page that is counted, `screen_view` of `radio` with `from` `settings`. `radio_stop_on_live`, `radio_data_saver` and `radio_lock_screen` wait for their switches.

**Checked by**

- `RadioViewModelTest`: the sheet opens and closes; a timer chosen in it is kept and leaves it open; the switch is off at first, shown at once, kept, counted once for each change and never for the same value, read again by a page opened later; the two choices do not change each other.
- `DhikrViewModelTest`, over the radio's real player: with the switch off the page's opening asks nothing of the source; with it on it starts the radio at the present, counted once; a radio already on air is left as it is; another sound is not stopped and nothing is fetched; with no connection, a source that refuses or a station unknown nothing starts, the card never changes and nothing is counted; a file that cannot be opened ends off with no word of a failure, and the same failure after a press is said; a start that was heard and then fails says so; a press while the source is still asked is the one listening; the radio's timer counts from the opening.
- `RadioTest` in `:core:domain`, over the recitation's real player too: a recitation that plays, and one that stands paused, are not stopped by the page's opening; closed by the person, the next opening starts the radio.
- `RadioScreenTest`: the gear in every state, and that the row «مؤقت النوم» asks for the settings. `RadioSettingsTest`, which lays the page out with the sheet open and reads it: the sheet's title, its four segments with what each is heard as, its one switch and that the other three are not there; each press; the time left in each of its words, never said by itself, and under the label, over the segments, on a screen 260 dp wide at the largest text; the switch's state; the sheet not opened before the choices are read; everything whole at 320 dp at the largest text.
- In the real shell, `RadioJourneyTest`: the row «مؤقت النوم» opens the settings, a timer chosen there counts down and stops the radio at the ayah's end; the gear opens the settings, the switch is turned on and counted once, Back to ذِكر starts nothing, opening ذِكر from the main page starts the radio where the air is, its dial stops it, and with a recitation playing the page's opening starts nothing and the recitation plays on.
- Pictures on Android: the sheet as it first opens, with a timer counting and the switch on, and with the longest words for the time left, each in light and dark at 100, 130 and 200% at 390 and 320 dp; and with «حتى نهاية الآية».
- The way in from الإعدادات: `RadioOpenedFromSettingsTest` (the page arrives with its settings open, shows them once the kept choices are read, and closed they stay closed), and in the real shell `NavigationJourneyTest` ([account.md](account.md), "Checked by").
- Scripted drives, `tooling/flows/radio-settings.yaml` and the row's part of `tooling/flows/settings.yaml`, written and not run.
- Not seen or heard on a phone or an emulator. The iPhone's pictures are the weekly check's.

### The radio's dock

Built 25 December 2026 (stage 4, version 8 of [its map](../stage-4-map.md)). The design gives it in words alone ("the station, the surah on air, «على الهواء», and stop"); its drawing is ours ([design-requests.md](../../design-requests.md), "Decided, not asked").

- **It shows while the radio plays:** on air, and while its sound is on its way. A radio that is stopped, or that failed, has no dock: there is nothing to stop, and its page says what happened.
- **It shows on the main page, on the Mushaf page and on «مواعيد البث», and nowhere else** (ADR 0051; decided 25 December 2026, after the first build drew it on ذِكر's pages too; the Mushaf page since 26 December 2026, and «مواعيد البث» with the live's part, the same day).
  - **A page that holds the sound's own control shows no dock under it:** the reader for the recitation, ذِكر and the radio's page for the radio. On ذِكر the card's dial stops the radio, on the radio's page its own dial does; a dock under either was a second control for the same thing, and a screen reader met «أوقف الإذاعة» twice.
  - ذِكر's pages are still the radio's own place: a page of ذِكر with no dial of its own shows the dock. «مواعيد البث», the page of every live, is the one there is.
  - It does not show on قُرآن's other pages, the Moon's, حسابي, الإعدادات and the pages under them.
- **On the Mushaf page it stands in the reader's player bar's slot,** as the design answers say ("the radio's dock sits in that same slot"). There it is the reader's own: the reader draws it between the page and its page bar, on the page's side, and it is that page's one control of the radio, so the shell draws none under it. It is the same dock, with the same words, the same stop and the same tap; the page over it lights the ayah on air ([the reader](reader.md), "The radio on the Mushaf page").
- **The two docks never show together.** Only one sound plays at a time; the shell asks for the dock of the one that plays, and of no other.
- **Its words are at its start:** the chosen station, by its reciter's name («علي جابر»), over the line the radio's own page has, «على الهواء ، الآن: سورة الكهف», with the on-air dot before it. While the sound is on its way the line is «يُحمَّل الصوت» and there is no dot. Each is one line, cut with «…».
- **A tap on the words opens the radio's own page,** where the dock is not. From the Mushaf page it opens on top of the page, and Back returns to it.
- **Stop is at its end,** where the recitation's dock has close: what ends the sound and takes the dock away is at the dock's end in both. It is the dock's round button with the two bars, and its only control. It stops the radio, as the dial does, and the dock goes. A screen reader hears «أوقف الإذاعة», and «يُحمَّل الصوت» as its state while the sound is on its way.
- **It never says an ayah.**
- **One function says where each sound's dock shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app for each sound: a page added without them does not compile.
- **Counted:** its stop is the listening's one `radio_stop`, with `user`. The page it opens is counted as reached through the dock (`screen_view` of `radio` from `dock`), from the main page and from the Mushaf page alike. It cannot start the radio, so no `radio_play` comes from it.

**Checked by**

- `OnAirDockTest` (the words and stop as two whole targets at every text size at 320 dp, the words heard whole, one control, the same frame as the recitation's dock); `DockJourneyTest`, which walks every page of the app for each sound and reads on each whether that sound's dock is there, and that never more than one control on a page stops the radio; it stops the radio from its dock on the main page, and starts each sound over the other; `RadioJourneyTest` (no dock on ذِكر or on the radio's page; on the main page the dock opens the radio's page and stops the radio; in the reader it does the same, and is the only one there).
- Pictures of the dock on air, loading and with a long name, in light and dark at the three sizes and at 320 dp.
- Not seen on a phone or an emulator.
