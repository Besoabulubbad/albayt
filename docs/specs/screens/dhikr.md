# Screens: ذِكر, the radio and the lives' schedule

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### ذِكر (W2c), with the radio's card that plays in place

Built 25 December 2026 in `:feature:dhikr`: first as a frame (stage 4, version 5 of [its map](../stage-4-map.md)), and the same day with the radio playing (version 7). The choices made where the documents are silent are in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The main page's row «ذِكر» opens it.** Back returns to the main page.
- **Opening it starts the radio by itself only when «شغّلها عند فتح ذِكر» is on** (the radio's settings, R3, below; off until the person turns it on). The card then goes from the play to «يُحمَّل الصوت» and on air, as after a press. "The radio's settings (R3)" says when it does not start.
- **The top bar** has the way back and «الذكر», the page's own title on the board; the main page's row is «ذِكر».
- **Two cards, side by side,** «تلاوة اليوم» at the start and the radio at the end, as W2c draws them. From large text (150%) they stand one over the other. Whatever does not fit scrolls under the top bar, which stays: on a phone on its side that is from large text on.
- **«تلاوة اليوم»** is its title, its icon and «قريبًا». A tap does nothing, so it is not a button, and a screen reader hears the two lines as one. It is the only «قريبًا» on the page: nothing here answers a press with it any more.
- **The radio's card plays in place.** It shows «القرآن» with the radio's icon, the dial, the station's name, «علي جابر», and one line under it. Its dial's button starts the radio and stops it; the rest of the card opens the radio's own page (R1). The two are two targets, the dial's a whole 48.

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
- **A screen reader hears** the way back as «رجوع»; «تلاوة اليوم ، قريبًا» as one thing that is not a button; the radio's card as one button with its title, the station and its line («القرآن ، علي جابر ، الآن: سورة الكهف»); and the dial's button apart from it: «شغّل الإذاعة», or «أوقف الإذاعة» while it plays or loads, with «يُحمَّل الصوت» as its state while it loads. What is on air is not announced by itself as it changes: it would be spoken over the recitation.
- **Reduced motion:** the on-air dot does not pulse and the ring does not turn. The dial has no other movement.
- **No dock shows here,** the radio's or the recitation's (ADR [0051](../../adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md); "The radio's dock" below). The page holds the radio's own control, the dial of its card, as the reader holds the recitation's bar: one control stops the radio here, not two. A recitation that is playing goes on while the person is here, with no control on the screen, as on the Moon's pages; pressing the dial ends it ("One sound" above).
- **In the column** like every page but the reader: on a tablet the two cards share the column's 560, not the screen's width.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md)): `screen_view` of `dhikr`; a start from the card is `radio_play` with `dhikr`, and so is a start by the page's opening, for which the plan has no value of its own. Nothing is sent for a press on the card's words but the `screen_view` of the page it opens.

- **Under the two cards stands the live's part,** in a build that has the service, and nothing in one that has none ("ذِكر's live part" below).

**Not built yet, and why**

- **The live's own sound and screen:** «استمع» (W2d), «انضم للبث» (L3) and the live's dock (W2e) come with the next pieces of stage 5. Until then the live's card draws no button ("ذِكر's live part" below).
- **The reciter's line (S0)** comes with the reciter's screens. Its look is in the design system ([live.md](live.md)).
- **The announcement line (O8)** is not drawn: nothing sets one. The owner's page for it (O8) is not built, and the seam has no word for an announcement.

**Checked by**

- `DhikrScreenTest`, which lays the real page out and reads it as a screen reader and a finger do: what the card says and what its dial is in each of the five states, which part asks for what, that «قريبًا» is said by «تلاوة اليوم» alone, the cards at 200%, and the radio's card reached by scrolling on a phone on its side at 200%.
- `DhikrViewModelTest`, over the radio's real player and a sound that makes no noise: the dial starts and stops, a new start joins the present, the line follows the air, each failure and the next try, and what is counted; and with «شغّلها عند فتح ذِكر» on, each case of the page's opening ("The radio's settings (R3)", "Checked by").
- In the real shell: `RadioJourneyTest` (the main page's row opens the page, the card plays in place; with the switch on the page's opening starts the radio, and not over a recitation), `NavigationJourneyTest` (the row, the page, the radio's page, and Back step by step), `DockJourneyTest`, `ScreenViewsTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped and on air also at 320 dp, on a phone on its side at the three sizes, and on a tablet.
- Not seen or heard on a phone or an emulator.

### ذِكر's live part (W2, W2b, W2c, E3, X1)

Built 26 December 2026 (stage 5, version 10 of [its map](../stage-5-map.md)), in `:feature:dhikr`, over the seam's `Schedule` ([realtime.md](../realtime.md), "The schedule"). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who sees it.** Everyone, signed in or not: listening needs no account, and a reminder is the phone's own. **Only in a build that has the service.** No published build has a schedule (`NoService` says "not here"), and its page is as it was, to the pixel. Today that leaves a developer's build that binds the stand-in ([realtime.md](../realtime.md), "The stand-in in a developer's build"). With the real service bound on Android the schedule is still unanswered: the functions on `main` serve none ([realtime.md](../realtime.md), "What is bound").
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
  - **It has no button.** W2 draws «استمع» and «انضم للبث»; neither the live's sound nor its screen exists yet, and a control whose destination does not exist is not drawn. In their place, under the card's hairline: «الاستماع والدخول قريبًا». It is words, not a button.
  - **A reciter is named after the role's word and a colon,** as the person wrote the name: «القارئ: فاطمة», where the board writes «القارئ عنان المصري» and «مع القارئ …». No line follows a person's gender (the owner, 26 December 2026), and an owner recites too. A reciter who has chosen no name is not named.
- **A live to come** says when it is, on the phone's own clock and calendar: «اليوم», «غدًا», the weekday through the six days after today («الاثنين ٧:٠٠ م»), and the weekday with its date from then on («الجمعة ٨ يناير ٨:٠٠ م»).
  - **The card of the next live** also says how far its hour is, «بعد ٢٠ دقيقة» or «بعد ٩ ساعات», up to a day; and «يبدأ بعد قليل» in that place once the live is about to begin. The lines follow the clock each minute, and are read again whenever the page comes back on screen. A live whose hour has passed and that has not begun says its hour and nothing more.
  - **«هذا الأسبوع»** lists the lives after the next one that are today or within the six days after it, four at most; the rest are behind «الكل». With none of them, the section is not drawn, and «الكل» stands on «البث القادم» when there is more than the one live.
- **The schedule is asked again whenever the page comes on screen,** and the page follows what the service says by itself: a live that goes on air, or ends, while the page is in front changes it at once. What was last known is never shown in place of a schedule that cannot be known: a live that was on air then may be over.
- **«ذكّرني»** is the card's button for the next live, and the bell of a row for the others; a row is its bell's switch, whole.
  - **What a reminder is today: a choice that is kept, and nothing more.** The seam keeps it, and the service is what will tell the phone, by a push (ADR 0054). **No build sends a live's reminder yet** (ADR 0054, amended 26 December 2026: "Not carried out by this: the live's reminders"; the accounts' notices on `main` are another thing). So no word of the page promises one: not the button, not the sheet, not a row. Each says what is true today, and the board's words return with the push.
  - **The choice is the service's to keep.** The button and the bell follow the schedule, not the press. Kept, the card's button is filled, with a check, and says «طُلب التذكير»; a press takes it back (a screen reader is told «ألغِ التذكير»). A row's bell is in the accent while it is asked for. While a choice is on its way the card's button cannot be pressed, and a second press on a row asks nothing.
  - **While a reminder is asked for, a card under the part says so:** «طلب التذكير محفوظ», «التنبيه قبل البث لا يُرسل بعد ، ويأتي في إصدار قادم. والموعد هنا حتى ذلك الحين.» Where the phone does not let the app notify it is said under that leave's own line: «الإشعارات متوقفة في إعدادات الهاتف.», «طلب التذكير محفوظ ، والتنبيه قبل البث لا يُرسل بعد. حين يبدأ إرساله يحتاج هذا الإذن.», «افتح الإعدادات».
  - **Where the phone does not let the app notify, turning one on asks first (X1):** a sheet, with «اسمح» and «ليس الآن». The board's words for it, «نذكّرك قبل البث» and «نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل أن يبدأ.», promise a reminder, so the sheet says instead: «التذكير قبل البث», «نحفظ طلبك من الآن. التنبيه نفسه لا يُرسل بعد ، ويأتي في إصدار قادم ، وحينها يحتاج إذن الإشعارات.» «اسمح» keeps the choice and opens the phone's own question, or its settings where the phone asks no more; «ليس الآن», the scrim and Back keep nothing, so it is asked again at the next press. Taking a choice back asks nothing.
  - **Refused, or failed:** one line over the page's foot, said by itself to a screen reader. «بدأ هذا البث.» for a live that has begun, «لم يعد هذا البث في المواعيد.» for one that is gone, and «تعذّر حفظ التذكير ، » with the cause's own line and «أعد المحاولة» for a failure.
- **«الكل»** opens «مواعيد البث» (below).
- **Not here, though the seam has it:** "tell me of every live" (ADR 0054). It is one of the three switches of الإعدادات (A3), which the plan puts in stage 6.
- **A screen reader hears** each section's title as a heading; the live's card as one thing («القارئ: أحمد ، ١٬٤٢٠ يستمعون ، تلاوة المساء ، الحزب ٣»), with the count in words that say what is counted; «الاستماع والدخول قريبًا» as words; the next live's title as a heading, then its line; a row as one switch with its lines, whose state is «طُلب التذكير» or «لم يُطلب التذكير».
- **Reduced motion:** the pill's dot does not pulse, and the sheet comes without sliding.
- **Sizes:** everything is inside the screen and reached by scrolling at 320 dp at the largest text. In the column like the rest of the page.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), v3.18): `live_remind` with `on`, when the service kept a choice, from this page or from «مواعيد البث»; `screen_state` of `dhikr`, `offline` or `error`, once in a visit, while the schedule cannot be known. A schedule with no live in it is no dead end of ذِكر: its radio is there. Nothing says which live, who recites or when. `permission_answer` is still owed, as for the moon's and the update's sheets.

**Checked by**

- `ScheduleViewModelTest`, over the stand-in for the service and its real rules, and over a schedule written by hand: every state of the schedule, the scripted live stepped from its announcement to the end of its kept chat, «ذكّرني» kept, taken back, asked first where the phone may not notify, held while it is on its way, refused in both ways, failed by each of the nine causes and tried again, and what is counted.
- `LiveWhenTest`: a live's day and hour across midnight, in three time zones, on the two nights the clocks change, and an hour that has passed.
- `LiveSectionTest`, which lays the real page out and reads it: each row of the table above, every cause, the card with no button, each line's words, both ways to «ذكّرني», the sheet, the card that says a reminder is kept and not sent yet, that no word on the page promises a reminder, the line over the page, and the page at 320 dp at the largest text. A page with no service says none of the part's words.
- In the real shell, with the stand-in bound, `LiveScheduleJourneyTest`: a visitor asks to be reminded, meets the sheet, allows, reads that nothing is sent yet, and the stand-in's service writes down what it would send ten minutes before the hour; the page of every live; the scripted live goes on air and ends; the schedule not known; a person who holds a role, who is never counted; and a build with no service, page by page.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; the states the board draws also at 320 dp, on a phone on its side and on a tablet. No picture of the page as a published build shows it changed.
- A scripted drive for a developer's build, `tooling/flows/live-schedule.yaml`, written and not run.
- Not seen on a phone or an emulator. The iPhone's pictures are the weekly check's.

### «مواعيد البث», the page of every live

Built 26 December 2026 with the live's part. No frame draws it (the map's part 1, "What this stage needs and no frame draws", 5): it is the schedule whole, in the rows W2 and W2b draw.

- **Opened by** «الكل» on ذِكر. Back returns there. Only a build with the service has a way to it.
- **The top bar** has the way back and «مواعيد البث», E3's own word for what the page lists.
- **One list.** The lives on air first, each with «مباشر الآن» before who recites it, and no bell; then every live to come by its hour, each with its bell, as on ذِكر. Under a row's line stand what it recites and, for a live that repeats, on which days: «الحزب ١ ، يتكرر: كل يوم», «سورة الكهف ، يتكرر: الجمعة». The days are in the week's own order, from Saturday.
- **Its other states are ذِكر's own:** grey blocks while the schedule is on its way, E3's card with no connection, the cause's line for any other failure, and «لا بث الآن» when it holds no live. «ذكّرني» asks first in the same sheet, and the same card says, while a reminder is asked for, that none is sent yet.
- **The radio's dock shows here** while the radio plays: it is a page of ذِكر with no dial of its own ("The radio's dock" below). The recitation's does not.
- **Counted:** `screen_view` of `live_schedule`, reached from `dhikr`; `screen_state` of `live_schedule` with `offline`, `error` or `empty`, once in a visit; `live_remind` as on ذِكر.
- **Checked by** the tests of the live's part above; `ScreenViewsTest` (its name and its door); `DockJourneyTest` (each sound's dock on it); and its pictures: the list, empty, without a connection, with a service that does not answer, with the sheet, and with the line over it.

### The radio's own page (R1), «إذاعة القرآن»

Built 25 December 2026 (stage 4, version 7 of [its map](../stage-4-map.md)), in `:feature:dhikr`. The board draws it on air; the other states are ours, from the words the answers give ([design-requests.md](../../design-requests.md), "Decided, not asked").

- **Opened from** the words of the radio's card on the ذِكر page, and from the words of the radio's dock on the main page. Back walks out the way it was entered. The row «الإذاعة» of الإعدادات opens it too, with its settings open over it ("The radio's settings (R3)" below).
- **No dock shows here** (ADR 0051): the page holds the radio's own control, its dial.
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
  - **«المحطة»** with «علي جابر», the reciter's name and nothing else. The board's line is «علي جابر ، حفص عن عاصم»; the app names no riwayah (the owner, 26 December 2026, in Arabic; in substance: "the matter of the riwayah in the recitation: drop it, and take it out of the radio; we do not want to speak of it in the app"; [design-requests.md](../../design-requests.md), "The app names no riwayah"). The name is then on the page twice, in the head and in this row: the row keeps its second line, since a row that said «المحطة» alone and opened nothing would say nothing at all. There is one station, so the row says which and opens nothing: it has no arrow and is not a button. The list of stations (R2) comes with a second station, and its line under the list is then written without the riwayah too.
  - **«مؤقت النوم»,** the radio's own ("One sound" above). The row says what is chosen in the radio's own words, «مطفأ», «١٥ د», «٣٠ د» or «ساعة», and while a timer counts the time left, in whole minutes with the one under way counted («بقيت ١٢ دقيقة»), then «حتى نهاية الآية» while the ayah on air is heard out. A press opens the radio's settings, the same sheet the gear opens, where the timer is chosen: **the sheet is the one place it is chosen.** The row had a sheet of its own for the four choices until R3 was built (26 December 2026); that sheet is gone. It is not drawn until the kept choice is read.
  - **«افتح السورة التي تُتلى»** with «في المصحف ، لتتابع بعينك». It opens the Mushaf at the ayah on air at that moment, over this page; Back returns here. **The radio is not touched:** it plays on in the reader, or stays off. The reader starts no recitation by being opened. While the radio plays, the reader holds the radio's dock in its player bar's slot, lights the ayah on air and turns the page with it ([the reader](reader.md), "The radio on the Mushaf page"; since 26 December 2026). «استمع» there starts a recitation, which ends the radio ("One sound"). It works while the radio is stopped too: the air goes on whether or not anyone listens, and the page then opens at that ayah, lit as the verse of any jump is, with no dock.
- **Under the rows:** «كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.»
- **Never an ayah's number** on this page, in any state.
- **A screen reader hears** the dial's button as on the card («شغّل الإذاعة», «أوقف الإذاعة», its state «يُحمَّل الصوت» or «تحتاج اتصالًا»); the lines as they are written; «المحطة ، علي جابر» as one thing that is not a button; the timer's row with what a press does, «تغيير الاختيار»; the gear as «إعدادات الإذاعة». The words that say the radio could not be had are said by themselves when they come. What is on air, and the time left, are not: they would be spoken over the recitation.
- **Reduced motion:** the dot does not pulse, the ring does not turn, and the sheet comes without sliding.
- **Whatever does not fit scrolls under the top bar,** which stays. In the column like every page but the reader.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When the radio is counted"): `screen_view` of `radio`; a start from here, by the dial or by «أعد المحاولة», is `radio_play` with `radio`; «افتح السورة التي تُتلى» is `radio_open_surah`, once for each time the Mushaf is opened. Choosing the timer sends nothing. What the settings send is in their own part below.

**Not built yet**

- **The stations' sheet (R2).**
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
  - **While a timer counts, the time left stands at the end of the label's line,** in the words the page's row says it with: «بقيت ١٢ دقيقة», and «حتى نهاية الآية» while the ayah on air is heard out. With none counting, nothing stands there.
  - **This sheet is the one place the timer is chosen.** The page's row says the choice and the time left, and opens this sheet.
- **«شغّلها عند فتح ذِكر»,** with «تكمل آخر محطة» under it, is a switch whose whole row is pressed. **Off until the person turns it on.** There is one station, so "the last station" is that one.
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
- **Sizes:** the sheet is never taller than nine tenths of the screen, and scrolls inside itself past that; at 320 dp at the largest text its four segments and its switch are whole and inside the screen, and the time left stays on the label's line.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "Where a setting starts" and "When the radio is counted"): the switch sends `setting_change` with `radio_autoplay` and `on` or `off`, when it changes and never for the value it has. A start by the page's opening is `radio_play` with `dhikr`, once, when a listening begins; one that failed before it was heard sends its `radio_stop` with `error` and `0-1` too. Choosing the timer sends nothing, as before. The sheet is not a screen of its own: no `screen_view` of `radio_settings` is sent (the map's point 25). Opened from الإعدادات it is the radio's page that is counted, `screen_view` of `radio` with `from` `settings`. `radio_stop_on_live`, `radio_data_saver` and `radio_lock_screen` wait for their switches.

**Checked by**

- `RadioViewModelTest`: the sheet opens and closes; a timer chosen in it is kept and leaves it open; the switch is off at first, shown at once, kept, counted once for each change and never for the same value, read again by a page opened later; the two choices do not change each other.
- `DhikrViewModelTest`, over the radio's real player: with the switch off the page's opening asks nothing of the source; with it on it starts the radio at the present, counted once; a radio already on air is left as it is; another sound is not stopped and nothing is fetched; with no connection, a source that refuses or a station unknown nothing starts, the card never changes and nothing is counted; a file that cannot be opened ends off with no word of a failure, and the same failure after a press is said; a start that was heard and then fails says so; a press while the source is still asked is the one listening; the radio's timer counts from the opening.
- `RadioTest` in `:core:domain`, over the recitation's real player too: a recitation that plays, and one that stands paused, are not stopped by the page's opening; closed by the person, the next opening starts the radio.
- `RadioScreenTest`: the gear in every state, and that the row «مؤقت النوم» asks for the settings. `RadioSettingsTest`, which lays the page out with the sheet open and reads it: the sheet's title, its four segments with what each is heard as, its one switch and that the other three are not there; each press; the time left in each of its words, never said by itself; the switch's state; the sheet not opened before the choices are read; everything whole at 320 dp at the largest text.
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
- **Its words are at its start:** the station, by its reciter's name, «علي جابر», over the line the radio's own page has, «على الهواء ، الآن: سورة الكهف», with the on-air dot before it. While the sound is on its way the line is «يُحمَّل الصوت» and there is no dot. Each is one line, cut with «…».
- **A tap on the words opens the radio's own page,** where the dock is not. From the Mushaf page it opens on top of the page, and Back returns to it.
- **Stop is at its end,** where the recitation's dock has close: what ends the sound and takes the dock away is at the dock's end in both. It is the dock's round button with the two bars, and its only control. It stops the radio, as the dial does, and the dock goes. A screen reader hears «أوقف الإذاعة», and «يُحمَّل الصوت» as its state while the sound is on its way.
- **It never says an ayah.**
- **One function says where each sound's dock shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app for each sound: a page added without them does not compile.
- **Counted:** its stop is the listening's one `radio_stop`, with `user`. The page it opens is counted as reached through the dock (`screen_view` of `radio` from `dock`), from the main page and from the Mushaf page alike. It cannot start the radio, so no `radio_play` comes from it.

**Checked by**

- `OnAirDockTest` (the words and stop as two whole targets at every text size at 320 dp, the words heard whole, one control, the same frame as the recitation's dock); `DockJourneyTest`, which walks every page of the app for each sound and reads on each whether that sound's dock is there, and that never more than one control on a page stops the radio; it stops the radio from its dock on the main page, and starts each sound over the other; `RadioJourneyTest` (no dock on ذِكر or on the radio's page; on the main page the dock opens the radio's page and stops the radio; in the reader it does the same, and is the only one there).
- Pictures of the dock on air, loading and with a long name, in light and dark at the three sizes and at 320 dp.
- Not seen on a phone or an emulator.
