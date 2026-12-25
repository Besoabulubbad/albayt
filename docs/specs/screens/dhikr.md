# Screens: ذِكر and the radio

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### ذِكر (W2c), with the radio's card that plays in place

Built 25 December 2026 in `:feature:dhikr`: first as a frame (stage 4, version 5 of [its map](../stage-4-map.md)), and the same day with the radio playing (version 7). The choices made where the documents are silent are in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The main page's row «ذِكر» opens it.** Back returns to the main page.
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
- **Counted** ([tracking plan](../../analytics/tracking-plan.md)): `screen_view` of `dhikr`; a start from the card is `radio_play` with `dhikr`. Nothing is sent for a press on the card's words but the `screen_view` of the page it opens.

**Not built yet, and why**

- **Everything under the two cards:** the live's part with «البث المباشر», the live's card, «القادم», and «ذكّرني» with its sheet (X1) come with the live (stage 5). No frame draws the page with nothing scheduled, so until then nothing stands there, and no heading is drawn over an empty place (the map's point 31).
- **The reciter's line (S0) and the announcement line (O8)** come with stage 5.
- **«شغّلها عند فتح ذِكر»** is a switch of the radio's settings (R3), which are not built: opening the page starts nothing.

**Checked by**

- `DhikrScreenTest`, which lays the real page out and reads it as a screen reader and a finger do: what the card says and what its dial is in each of the five states, which part asks for what, that «قريبًا» is said by «تلاوة اليوم» alone, the cards at 200%, and the radio's card reached by scrolling on a phone on its side at 200%.
- `DhikrViewModelTest`, over the radio's real player and a sound that makes no noise: the dial starts and stops, a new start joins the present, the line follows the air, each failure and the next try, and what is counted.
- In the real shell: `RadioJourneyTest` (the main page's row opens the page, the card plays in place), `NavigationJourneyTest` (the row, the page, the radio's page, and Back step by step), `DockJourneyTest`, `ScreenViewsTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped and on air also at 320 dp, on a phone on its side at the three sizes, and on a tablet.
- Not seen or heard on a phone or an emulator.

### The radio's own page (R1), «إذاعة القرآن»

Built 25 December 2026 (stage 4, version 7 of [its map](../stage-4-map.md)), in `:feature:dhikr`. The board draws it on air; the other states are ours, from the words the answers give ([design-requests.md](../../design-requests.md), "Decided, not asked").

- **Opened from** the words of the radio's card on the ذِكر page, and from the words of the radio's dock on the main page. Back walks out the way it was entered.
- **No dock shows here** (ADR 0051): the page holds the radio's own control, its dial.
- **The top bar** has the way back and «إذاعة القرآن». **The gear is not drawn:** the radio's settings (R3) are not built, and a control whose place does not exist is not drawn.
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
  - **«المحطة»** with «علي جابر ، حفص عن عاصم». There is one station, so the row says which and opens nothing: it has no arrow and is not a button. The list of stations (R2) comes with a second station.
  - **«مؤقت النوم»,** the radio's own ("One sound" above). The row says what is chosen in the radio's own words, «مطفأ», «١٥ د», «٣٠ د» or «ساعة», and while a timer counts the time left, in whole minutes with the one under way counted («بقيت ١٢ دقيقة»), then «حتى نهاية الآية» while the ayah on air is heard out. A press opens the choices in a sheet, the same kind the reading settings use for theirs: the row's name as its head, the four choices, and a check on the one that holds. A press on a choice chooses it and closes the sheet; so does a press on the one that holds, which starts the time of a timer that counts over. It is not drawn until the kept choice is read.
  - **«افتح السورة التي تُتلى»** with «في المصحف ، لتتابع بعينك». It opens the Mushaf at the ayah on air at that moment, over this page; Back returns here. **The radio is not touched:** it plays on in the reader, or stays off. The reader starts no recitation by being opened, and shows no bar and no dock for the radio in this version (the map's point 20 stays open): the page does not light the ayah or turn with the air. «استمع» there starts a recitation, which ends the radio ("One sound"). It works while the radio is stopped too: the air goes on whether or not anyone listens.
- **Under the rows:** «كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.»
- **Never an ayah's number** on this page, in any state.
- **A screen reader hears** the dial's button as on the card («شغّل الإذاعة», «أوقف الإذاعة», its state «يُحمَّل الصوت» or «تحتاج اتصالًا»); the lines as they are written; «المحطة ، علي جابر ، حفص عن عاصم» as one thing that is not a button; the timer's row with what a press does, «تغيير الاختيار»; in the sheet its head as a heading, the choice that holds as selected, and «١٥ د» as «١٥ دقيقة». The words that say the radio could not be had are said by themselves when they come. What is on air, and the time left, are not: they would be spoken over the recitation.
- **Reduced motion:** the dot does not pulse, the ring does not turn, and the sheet comes without sliding.
- **Whatever does not fit scrolls under the top bar,** which stays. In the column like every page but the reader.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When the radio is counted"): `screen_view` of `radio`; a start from here, by the dial or by «أعد المحاولة», is `radio_play` with `radio`; «افتح السورة التي تُتلى» is `radio_open_surah`, once for each time the Mushaf is opened. Choosing the timer sends nothing.

**Not built yet**

- **The stations' sheet (R2)** and **the radio's settings (R3)** with their gear.
- **The radio in the reader:** its dock in the reader's slot, the ayah on air lit and the page turning with it (the map's point 20).
- **Outside the app:** the notification, the lock screen and the headset's buttons as N1 and G3 draw them (versions 9 and 13).

**Checked by**

- `RadioScreenTest`, which lays the real page out and reads it: the head in each of the five states, the three rows, the timer's sheet, what a screen reader is told, every target's size, the page at 320 dp at the largest text, and every row reached by scrolling on a phone on its side at 200%.
- `RadioViewModelTest`, over the radio's real player: every state, the timer chosen, kept, counting and stopping the radio at the ayah's end, the Mushaf opened at the ayah on air with the radio playing and stopped and without timings, and what is counted.
- In the real shell, over the app's own table and loop: `RadioJourneyTest`.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; stopped, on air, without a connection and the timer's sheet also at 320 dp; on air also on a phone on its side and on a tablet.
- Not seen or heard on a phone or an emulator.

### The radio's dock

Built 25 December 2026 (stage 4, version 8 of [its map](../stage-4-map.md)). The design gives it in words alone ("the station, the surah on air, «على الهواء», and stop"); its drawing is ours ([design-requests.md](../../design-requests.md), "Decided, not asked").

- **It shows while the radio plays:** on air, and while its sound is on its way. A radio that is stopped, or that failed, has no dock: there is nothing to stop, and its page says what happened.
- **It shows on the main page, and today nowhere else** (ADR 0051; decided 25 December 2026, after the first build drew it on ذِكر's pages too).
  - **A page that holds the sound's own control shows no dock:** the reader for the recitation, ذِكر and the radio's page for the radio. On ذِكر the card's dial stops the radio, on the radio's page its own dial does; a dock under either was a second control for the same thing, and a screen reader met «أوقف الإذاعة» twice.
  - ذِكر's pages are still the radio's own place: a page of ذِكر with no dial of its own, when one is built, shows the dock.
  - It does not show on قُرآن's pages, the Moon's, حسابي, الإعدادات and the pages under them.
- **In the reader the radio plays on with no bar of its own** in this version. The design answers put the radio's dock in the reader's slot; what the page does then is still open (the map's point 20).
- **The two docks never show together.** Only one sound plays at a time; the shell asks for the dock of the one that plays, and of no other.
- **Its words are at its start:** the station, by its reciter's name, «علي جابر», over the line the radio's own page has, «على الهواء ، الآن: سورة الكهف», with the on-air dot before it. While the sound is on its way the line is «يُحمَّل الصوت» and there is no dot. Each is one line, cut with «…».
- **A tap on the words opens the radio's own page,** where the dock is not.
- **Stop is at its end,** where the recitation's dock has close: what ends the sound and takes the dock away is at the dock's end in both. It is the dock's round button with the two bars, and its only control. It stops the radio, as the dial does, and the dock goes. A screen reader hears «أوقف الإذاعة», and «يُحمَّل الصوت» as its state while the sound is on its way.
- **It never says an ayah.**
- **One function says where each sound's dock shows** (`dockShowsOn` in `app/shared`), with a line for every page of the app for each sound: a page added without them does not compile.
- **Counted:** its stop is the listening's one `radio_stop`, with `user`. The page it opens is counted as reached through the dock (`screen_view` of `radio` from `dock`). It cannot start the radio, so no `radio_play` comes from it.

**Checked by**

- `OnAirDockTest` (the words and stop as two whole targets at every text size at 320 dp, the words heard whole, one control, the same frame as the recitation's dock); `DockJourneyTest`, which walks every page of the app for each sound and reads on each whether that sound's dock is there, and that never more than one control on a page stops the radio; it stops the radio from its dock on the main page, and starts each sound over the other; `RadioJourneyTest` (no dock on ذِكر or on the radio's page; on the main page the dock opens the radio's page and stops the radio).
- Pictures of the dock on air, loading and with a long name, in light and dark at the three sizes and at 320 dp.
- Not seen on a phone or an emulator.
