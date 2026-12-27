# Screens: The live

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board. The live's own screens (the listener's, the reciter's, the moderator's) join this page as they are built; its rules are in [live-rules.md](../live-rules.md), and its part of ذِكر is in [dhikr.md](dhikr.md).

### The live's pieces, as drawn

Built 26 December 2026 in `core:designsystem` (stage 5, version 9 of [its map](../stage-5-map.md), in part), as looks only: each piece shows what it is given and decides nothing. Who is on air, who is on the stage, whose microphone is open and what a press does are the screen's to pass on, and the service's behind it. What was decided where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

**Built, each with its pictures in every state**

| Piece (board style) | Frames | What it is |
|---|---|---|
| The live's card, `LiveCard` (`.lcard`) | W2, W2c, W2d | Who recites and how many listen, the title, one line, and under a hairline up to two buttons: the outlined one at its own width, the main one taking the rest. From 130% the two stand one over the other. With no way in it draws no button, and a line of words stands in their place. W2d's form («تستمع الآن», «أوقف», «افتح البث») is the same card with other words and the four bars of a sound after its line |
| A live to come, `ComingLiveCard` | W2b, S0 | The title, when and who, and the caller's one choice under them |
| A button that holds a choice, `ChoiceButton` | W2b's «ذكّرني» | Off, the outlined button with its icon. On, a `text` fill with a check, as the board draws what is chosen: never by colour alone. Busy, the disabled look. Its words are the caller's |
| A schedule's row | W2, W2b | `ListRow` with its title in `subhead` and a bell at its end, in the accent while it is on. The row is the bell's switch, whole |
| A section's head with the pill at its end | W2 | `SectionHeader` with «مباشر الآن» |
| The pill that is off, `OnAirPill` (`.livepill.off`) | L6a | A `surface2` fill, its word in `textMuted`, and no dot |
| The answers of a sheet that asks, `SheetAnswers` | X1 | The main button over the outlined one, each as wide as the sheet |
| The schedule's loading blocks, `LiveBlocks` | | Grey blocks in the part's shape |
| The stage as a strip, `StageStrip` (`.stg`, `.avs`, `.more`) | L3a, L6b, L4b, Z7 | Who is heard, with the ring and the four bars of a sound; up to four others as circles of 32 that overlap by 8; «+٤». The others are drawn muted while only the reciter is heard. From 150% they go under the speaker. In one outlined line with the keyboard up. The strip is one button that opens everyone |
| The stage as a grid, `StageGrid` (`.sg`, `.sgi`, `.mc`) | L3c | Three in a row, up to nine: a circle of 52 with the mark of the microphone, the name, and the role in its own word |
| The round button, `RoundAct` (`.hb`, `.hb.on`, `.hb.mic`, `.hbk`) | L3a, L3g, L4c | A circle of 48 in three looks (plain, raised, microphone open), with a check or a count at its corner. Its state is said in words. Off (L6, L6a: "the buttons off"), it is a disabled button as K1 draws one, with no mark (27 December 2026) |
| The bottom row, `LiveBottomRow` (`.bb`) | L and M frames | The round button and the wide one; from 150% the wide one stands over the other. With no wide one the round button stands in its own place |
| The row of a person on the stage, `SeatRow` | L4c | In the bottom row's place and as tall: their own microphone at the start, by the reciter's own piece (`MicrophoneLine`), and at the end «غادر المنصة», the board's chip, which goes under the line where the two do not fit beside each other. Built 27 December 2026 |
| A warning in a line, `WarningLine` (`.warnl`) | L6b, M8 | An `accentTint` line with the warning's mark |
| The reciter's line, `ReciterStrip` (`.strip`) | S0 | An outlined box with one button at its end; from 150% the button goes under the words |
| A stepper, `Stepper` (`.stp`) | S1 | A value between a minus and a plus, in an outlined box of radius 16 with 8 inside: the value in `title`, a line under it in `meta` where there is one. Each button is a circle of 44 with a hairline, inside a whole target; one that has nowhere to go is muted and off. A press moves the value by one; a button that is held repeats, after 400 ms and then faster (160 ms, each wait 85% of the one before, down to 40 ms), until the finger lifts or leaves or the value reaches its end. A screen reader's activation moves by one. The waits are `BoardTimes`' own ([design requests](../../design-requests.md), "Decided, not asked"). Built 26 December 2026 with the page that sets a live |
| Icons | | `hand`, `square` and `ear` joined, from the same Lucide version as the rest; `users` gained the meaning "how many are listening" |
| The live's bar, `LiveTopBar` (`.top` of the L frames) | every L frame | The way back, the title in `subhead` over one line in `meta`, and the pill at its end. The title takes two lines at most. From 150% the pill goes under the title, 52 in from the start (Z7). On a short screen the title and its line are one button that opens the stage (Z3). Built 27 December 2026 with the listener's page |
| The verse wheel, `VerseWheel` (`.lv`, `.lvh`, `.lvb`, `.ia`, `.lvf`, `.here`, `.backpill`, `.vchip`, `.vst`) | L3a, L3d, L3h, L6a | One `surface` card of radius `card`. Its head: the ayah in the band as a chip of `accentTint`, the juz, and the wheel's state with its mark (the four bars while it follows, the eye while the person browses, a still dot of `line` while it holds). The band: the ayah at `verseSize.wheelCurrent` on `bg` at radius `inner`, never cut, scrolling inside itself where it is taller than the room, with an `accentInk` outline of `border.strong` while the person browses. Around it at `verseSize.wheelNeighbour` in `textMuted`: the last two lines of the ayah before, the first two of the ayah after, and the one after that at `share.faded`; they take what the band leaves, and from 150% the far one is not drawn. It rolls with the finger, with the recitation and by name ("How the wheel rolls", below). «القارئ هنا» with the four bars in a pill of `bg`; the return pill in `text` over the foot, with the down arrow; the line of help in `meta`. With no verse given, words stand in the band's place. Built 27 December 2026, and given its rolling the same day |
| The fixed ayah, `FixedAyah` (`.vs`) | L4a, L6b | A `surface` card of radius `card`, 10 above and below and 14 at its sides: the ayah's chip and one note in `meta`, then the ayah at `verseSize.breakAyah`. Built 27 December 2026. Its two-line form (`.vs.cpt`) comes with the chat's keyboard |
| Words where a part is not there, `LiveWords` | L4d | `label` over `meta`, in the middle of their room, with no mark |
| The shapes of a live on its way, `LiveEnteringBlocks` (`.skl` on L6) | L6 | A `surface2` block of 58 at radius `bar` where the strip comes, and one that fills the wheel's room |
| A room that does not follow what stands in it, `SteadyRoom` | | As tall as the tallest thing it may hold, measured and not drawn, with what it holds now in its middle: for a line that comes and goes beside a verse that is read |
| The middle of a live's page, `LiveMiddle` | L3a, Z3, Z6, Z7 | What stands over the wheel, the wheel, and what stands under it. The wheel takes the room the others leave; where that is under 240 (the board's least for a wheel at large text), or under what its head and its foot leave a line and a half of a verse in, it keeps that least and the middle scrolls |

- **A person is drawn by `PersonCircle`** in the strip and in the grid ([account.md](account.md), "A person, as drawn"): nothing of a person's look is drawn twice.
- **The sound's mark is the four bars** the radio's stations already have (`OnAirBars`): the board draws the same drawing for a station that is chosen, a reciter who is heard and a line that is listened to.
- **A role under a name in the grid is the role's own word** for everyone who holds it («مشرف», never «مشرفة»), as its tag is.
- **The stepper is checked by** `LivePiecesTest` (its two buttons named, its value said as one thing, off at its ends, a whole target; one press and one activation each move one; held, it repeats and quickens to twenty-five a second, reaches the 114th in under six seconds and stops there; it stops when the finger lifts or leaves; a button that is off does nothing) and 12 pictures, which holding does not change.
- **The pieces of 27 December 2026 are pictured through the page that uses them** (`:feature:live`'s pictures, below), in every state of the page; they have no sheet of their own in the design system yet.
- **Checked by** `LivePiecesTest` (what a screen reader meets on the card and on the stage; each thing's size to touch; where the card's two buttons and the bottom row's two stand at each text size; a card with no way in draws no button), `AppIconTest`, and 132 pictures in light and dark at 100, 130 and 200%, also at 320 dp. The sheet of every icon changed with the three that joined (12 pictures); no other picture of the design system did.

**Not built, and where each comes**

- ~~**The verse wheel** (`.lv`) and **the fixed ayah's card** (`.vs`).~~ Built 27 December 2026 with the listener's page (the table above, and "The listener's page" below), on the engine that draws a verse outside the page (`PrintedVerse`, which gained a colour for the whole verse and a cut to its first or last lines). **Left of the wheel:** the three states of a word, which need a word from the service, and it sends none while the place is set by hand (the map's point 47); the fixed ayah's two-line form.
- **A message, the composer** and the menu's titled form: with the chat (version 13).
- ~~**The reciter's foot.**~~ Built 27 December 2026 with [his page](#the-reciters-page-s2-s3-s3b-s4-s7): his bar (`ReciterTopBar`, S3's `.top`), the foot (`ReciterFoot`, `.dock2` and `.bigb`), the line that he is not heard (`NotHeardNotice`), the line over the page bar (`PageCaption`, `.pgc`), the shown ayah's outline on the page (`.shw`), and the icon `headphones`; pictured through his page. **Left:** the card over the foot (S6b) and the grid of five (S5), with the questions and the room.
- **The moderator's tool row, a candidate, a reported message**: with the moderator (version 15) and automatic tracking (version 17).
- **Z3, Z4, Z7 and Z8 as named cases** come with the screens they are forms of. The pieces that exist are pictured at 320 dp and at the three text sizes.

### The listener's page (L3a, with L3c, L3d, L3g, L3h, L4c, L5, L6, L6a, L6b, L6d, X2)

Built 27 December 2026 (stage 5, the screens of version 11 of [its map](../stage-5-map.md)), in `:feature:live`, over the seam's `Lives` ([realtime.md](../realtime.md), "A live") and its stand-in. Its sound joined it the same day ([below](#the-sound-of-a-live)). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who sees it today.** Nobody with a published build: the real side of the seam has no live on air (nothing begins one), so ذِكر has no card to enter from. It is reached only in a developer's build that binds the stand-in (`-Palbayt.standIn=<person>`), whose scripted live plays by itself ([realtime.md](../realtime.md), "The stand-in in a developer's build"). A visitor and a signed-in person see the same page: listening needs no account, and what needs one comes with asking, the hand and the chat.
- **The way in** is «انضم للبث» on the card of a live on air, on ذِكر ([dhikr.md](dhikr.md)). The page opens at once and enters the live as a listener inside it. **The way out** is the bar's arrow or the phone's own Back: closing the page leaves the live, whichever way it is closed, and the service is told even when the page is already gone.
- **The bar** has the way back and the live's title (the live's own once the phone is in it, the schedule's before, «البث المباشر» where neither says it). While the live runs it also has how many listen («١٬٤٢٠ يستمعون», with the small numbers in words) and the pill: «مباشر ، تلاوة», «مباشر ، استراحة», or grey with no dot «انقطع الاتصال».
- **The page is what the seam says:**

  | How the phone is in the live | What stands under the bar |
  |---|---|
  | entering (L6) | «جارٍ الدخول» under the title and in the wheel's place; the pill off, with the live's state where the schedule already says it; after 400 ms grey blocks in the live's shapes |
  | no answer in ten seconds | «تعذّر الدخول», «أعد المحاولة» |
  | the request failed | «تعذّر الدخول», the cause's own line (no connection, a service that does not answer, each of the nine), and «أعد المحاولة» where trying again can help |
  | refused: the live has not begun | «لم يبدأ هذا البث بعد»; «يبدأ بعد قليل ، وتدخله هذه الصفحة حين يبدأ.» once it is about to begin, otherwise «موعده في مواعيد البث ، وتدخله هذه الصفحة حين يبدأ.»; «مواعيد البث». The page asks the schedule again each minute and enters by itself when the live runs |
  | in it, reciting (L3a) | the stage's strip, the verse wheel, the sound's line |
  | in it, a break (L4a, L4d) | the strip, the fixed ayah, and the chat's place |
  | in it, the reciter away (L6b) | the line «انقطع اتصال القارئ ، ننتظر عودته» under the bar, then a break |
  | trying to return (L6a) | the live as it was last seen, held: the pill grey, the strip's line «آخر من تكلّم», the wheel's head «متوقف», nothing on the wheel pressed, and the line «انقطع الاتصال ، نعيد المحاولة.» over the foot for as long as it tries |
  | stopped trying (thirty seconds, the rules' number) | «تعذّر الاتصال», the cause's line, «أعد المحاولة» and «اخرج» |
  | the live ended (L5, in part) | «انتهى البث»; «انتهى البث ، انقطع اتصال القارئ» when it ended by itself; «لم يبدأ هذا البث ، وانتهى موعده.» for one nobody began; «مواعيد البث», which opens in this page's place |
  | removed (L6d) | «أُخرجت من هذا البث», «لا يمكنك دخوله حتى ينتهي. قواعد البيت في حسابي.», «حسنًا», which is the way back |
  | refused for another reason | «لا يمكن دخول هذا البث الآن», «لم يقبل البث هذا الدخول. جرّب مرة أخرى من ذِكر.», «حسنًا» |

- **The stage's strip** names the reciter first, with up to four others and «+n». While he recites, on a phone that is connected, his line is «يقرأ الآن» with the ring and the bars, and the others are drawn muted. In a break the line is «في الاستراحة», with the reciter away «منقطع الآن», and nobody has the ring until somebody speaks: whoever does has the first place with their ring and «يتحدث الآن» ([the voice is seen](#the-voice-is-seen)); a person who is on the stage themselves has it while nobody else speaks ([the hand, and speaking](#the-hand-and-speaking)). A press opens everyone.
- **Everyone in the live (L3c)** is a sheet: «في البث», «٩ من ٩ ، ١٬٤٢٠ يستمعون», «أثناء التلاوة يُسمع القارئ وحده.» while he recites, and the stage as a grid with each microphone's mark. A listener only looks: nobody is pressed. The ring is the reciter's while he recites, and in a break that of everyone who speaks. The reciter is named «قارئ»; nobody else has a role under their name, since the seam sends none with a seat.
- **The wheel shows only a place the service sent,** which a person set (the rules have no other: a place found by listening joins with `:core:tracking`). Its verses are read from the verse data on the phone and drawn in their pages' own fonts, Digital Khatt until those are on the phone, as every verse outside its page is (ADR 0036); the setting for lists of verses (ADR 0050) does not reach it. The recited ayah is drawn whole in `text` with no word marked (the map's point 47).
  - **No place yet, or an address the Quran does not have (L3h):** the head says «نتأكد من الموضع» in grey, and the band says «يظهر الموضع هنا حين يُحدَّد.» No verse is drawn. «يستمع ليجد الموضع» is not said: nothing listens in this version.
  - **The head is shaped on the tracking's five values** ([tracking-rules.md](../tracking-rules.md), "What a listener is shown"; `PlaceHead`, by the same names): finding («يستمع ليجد الموضع»), following («يتبع القارئ»), unsure («نتأكد من الموضع»), stopped («التتبّع متوقف ، آخر آية»), each over the last sure ayah or over none, and by hand, which the board does not draw: «يتبع القارئ» over a place a person set, «نتأكد من الموضع» while nobody has. All five are drawn, pictured and read by the page's test. **A phone is sent an ayah and no head today, so the page takes "by hand" always.** *Waits for the map's point 48b:* the head and the word joining what a phone is sent of a live, and with the word the three states of a word in the band. Nothing here binds the page to `:core:tracking`, and nothing is to be invented before that piece.
  - **Verses the phone could not read:** the head says «متوقف» and the band says the cause's own line. The live goes on.
  - **Moved by the person (L3d):** the wheel rolls under the finger and is thrown as any list is ([below](#how-the-wheel-rolls)); a press on an ayah beside the band rolls it in; a screen reader is offered «الآية التالية» and «الآية السابقة» on the band. The head then says «تتصفّح», the band has its outline, the reciter's ayah keeps «القارئ هنا» while it is one of the ayahs the wheel draws, and «عُد مع القارئ ، الآية ١٥٢» returns. It returns by itself after twenty seconds without a touch (the rules' number; a wheel that still moves in the person's hand is being touched), when a break begins, and when the phone loses its connection. It crosses from one surah to the next, and stops at the Quran's two ends.
- **A break** has no wheel: one ayah, the service's (the one the reciter chose, or the last place). Beside its chip: «آخر آية تُليت» when it is the last place this phone was shown while he recited, «اختارها القارئ» when it is another, and nothing when the phone entered during the break and cannot tell. A break that shows none says «لا آية معروضة في هذه الاستراحة.»
  - **The chat's place.** Off: «المحادثة مغلقة الآن», «يفتحها القارئ حين يشاء.» (L4d). On: «فتح القارئ المحادثة», then «قراءة المحادثة والكتابة فيها تأتيان في إصدار قادم.», until the chat is built (version 13).
- **Lines are said for a moment over the foot:** «عدت إلى البث» when the connection returns and «عاد القارئ» when he does, three seconds each, and what becomes of the person's hand, their seat and their microphone, five ([below](#what-is-said-of-it)). One that comes while the page is not in front waits for its person.
- **The foot** is the person's own: [the hand, or their seat](#the-hand-and-speaking), in a build that has a sound for a live.
- **The sound** has one line at the page's foot: [The sound of a live](#the-sound-of-a-live), below.
- **Not drawn, each for the piece that builds it:** «اسأل عن الآية» beside the hand (version 12); the chat (version 13); of L5, «أسئلتي في هذا البث», «البث القادم» with «ذكّرني» and the kept chat's «ادخل»; L6d's sheet over ذِكر and its card's line (the schedule's card has no word for a removed person: the page says it instead); W2d (the card's «استمع»), W2e (the live's dock) and L7 (the notification with the live's title and its two buttons), which are the next piece.
- **Sizes.** Under 480 of height (Z3) the stage folds into the bar's second line («أحمد ، يقرأ الآن»), which opens everyone, and the wheel holds the recited ayah and the next, with no line of help. In the 560 column on a wide screen (Z6). From 150% the pill is under the title, the strip's others under its speaker, the wheel's head in two lines and the far ayah gone (Z7). Where the bars leave the wheel less than 240, the middle scrolls: everything is reached at 320 dp at the largest text.
- **A screen reader hears** the title as a heading; the strip as one button («القارئ: أحمد ، يقرأ الآن ، ٩ على المنصة ، اضغط لترى من في البث»); each ayah as one thing, by where it is and then its own words with their marks («البقرة ١٤٣ ، …»), never a font's codes; the band's two moves by name; an ayah beside the band as a button; the reciter's ayah with «القارئ هنا» before it; each person of the sheet by name, role and microphone; and the lines over the foot by themselves when they come.
- **Reduced motion:** the pill's dot does not pulse, the sheet comes without sliding, and the wheel is on the next ayah without rolling there. A finger still moves it and throws it, as every list on the phone; let go between two ayahs, it is on the nearer at once.
- **The screen stays lit while there is a recitation to follow** and the page is in front (the map's point 50; the owner, after the first real live, whose listener's phone dimmed while he read): also while the phone is trying to return to the live; and while the person's own microphone is open, since a phone that locked itself under them would close it. Otherwise in a break, once the live has ended, once the phone has stopped trying, and whenever the page is not in front, it dims as the phone is set to. The phone's own button turns it off all the same, and the sound goes on. It is the reader's and the reciter's own way of doing it (`ScreenAwake`).
- **What is read keeps its place.** The band and the words in it stand where they stood whatever the sound's line says, when the connection drops and returns, and while a line stands over the page: while the live is recited the sound's line stands in the place of the wheel's line of help, in one room for both that is always as tall as the tallest of them at that text size. **What of that room stands empty is lent to an ayah taller than its own** (27 December 2026): it begins where it began and goes on further down, and as something comes to be said its band's lower edge rises, with no word of it moved. At 200% on a narrow phone that is the difference between two lines and four and a half. Only what is in sight is lent: on a phone so short that the page scrolls, a finger on the verses moves them and not the page.
- **Counted:** nothing. The page has no name in the tracking plan's "what is sent today". The plan names `live_join` and `live_leave` and their values, and does not say when each is sent: whether a live is joined when it is entered or when it is heard, what the minutes count, and what is sent when another sound of the app ends it. So they wait for the plan ([design-requests.md](../../design-requests.md)).

**Checked by**

- `LiveViewModelTest`, over the stand-in for the service and its real rules, and a small Quran: entering with each answer the seam can give, the ten seconds, a failure by each of the nine causes and trying again, a build with no service, a live to come that is entered when it begins, one that is over, one that ends, a person who is removed, the place set and moved, no place, an address the Quran does not have, verses that cannot be read, the wheel moved and returned by a press and by itself, the Quran's ends, a break with each reason for its ayah, the stage, the reciter away and back, the phone's connection lost and returned and given up, the sheet, the ways out, leaving when the page is closed, and signing in while listening.
- `LivePlaceTest` (`:core:domain`): the place of an address in the Mushaf's order, none for one the Quran does not have; the ayahs of a run of places, across surahs and at the Quran's ends; and a live left after its page has gone.
- `WheelRestTest` (`:core:designsystem`): the wheel at rest by its numbers, and that nothing jumps between two rests, over 1,200 made-up runs of ayahs in the wheel's three forms. `VerseWheelTest`: the wheel moved by a finger that drags and throws it, by the recitation, by name and with reduced motion; its ends; a long ayah; and a font that arrives while its ayah is read.
- `LiveScreenTest`, which lays the real page out and reads it: every row of the table above, each line's words, what each verse is heard as, what each press asks for, the page at 320 dp at the largest text, and the short form; and that the band and every word in it keep their place through every state of the sound, the connection and the notices at 100, 130, 150 and 200%.
- In the real shell over the app's own Quran, with the stand-in bound, `LiveListenerJourneyTest`: a visitor enters from ذِكر's card, follows the place through a break, the recitation again and the reciter away and back, and leaves; a member moves the wheel and returns, and throws it across the app's own Quran both ways until it returns by itself; the screen held lit and let go; the phone's connection drops and returns; the live ends and the schedule opens in its place; and a build with no service has no way in. `DockJourneyTest` walks the page for both sounds in a build with no voice: no dock stands on it, and entering stops neither.
- Pictures on Android: every state in light and dark at 100, 130 and 200%; the states the board draws also at 320 dp, on a phone on its side and on a tablet. The ayahs in them are البقرة 142 to 145, written into the test's source by a script from the repository's own Quran sources.
- A scripted drive for a developer's build, `tooling/flows/live-listen.yaml`. *Its throw of the wheel, 27 December 2026, is not run yet.*

#### How the wheel rolls

Built 27 December 2026, after the first real live, whose listener found that "when he try to scroll in verses it's so laggy, but after sometime they fix them selrfs". What was wrong was not drawing (52,517 frames, 10 of them late): a drag that began on the band, which is most of the wheel, moved nothing at all; one beside it asked the phone's storage for each ayah, and each ask threw away the one before it, so on the emulator 57 steps of a finger moved the wheel 17 ayahs.

- **The band is a lens.** The ayahs pass through it at its size, under the finger that moves them and exactly as far as it moves, and go behind it and come from behind it at the smaller size. The band's box grows and shrinks from the one ayah's height to the next's. At rest every part stands where the board has it.
- **It is rolled from the verses,** wherever on them the finger goes down, the band first of all. A drag on the wheel's head or its foot moves the page, where the page is taller than the screen.
- **An ayah taller than the band** scrolls inside it first, and may be left anywhere in it; the finger then goes on to the next. **A small arrow on the band's edge says that there is more,** under it while there is more below and over it once something has gone out above (27 December 2026): an ayah cut between two of its lines looks finished otherwise. It takes no touch, and a screen reader, which hears the whole ayah, is told nothing of it. `LiveScreenTest` brings each word of an ayah into sight with a finger at 320 dp by 640 and 200%, followed and rolled to, with the least and the most the foot can say.
- **Thrown,** it slows as the phone's own lists do and comes to rest with an ayah in the band: its way is drawn out or in a little from the start, so it never stops between two and starts again. Let go without a throw, it settles on the nearest in the design's time for the wheel (`motion.slow`).
- **With the recitation** it rolls in the same time. From far away (a press on «عُد مع القارئ» after a long way, a place set in another surah) it rolls the last two ayahs of the way.
- **An ayah that passes composes nothing.** The wheel's places stay, and each draws whichever ayah is there; what goes behind the band fades stroke by stroke while it moves, and as one where it stands.
- **Everything is there before it is needed.** The verses and their pages' fonts are read ten pages ahead on each side, or 120 ayahs where that is less, and what stands around the reciter is kept wherever the person has gone (`VersesAhead`). Forty ayahs on each side are laid out ahead, away from the thread that draws (`WheelShelf`); on the iPhone, whose text cannot be laid out elsewhere, a verse at a time between frames. An ayah that a wheel reached before all of that is laid out there and then, and one the phone has not read yet is where the wheel stops: it never shows an empty place.
- **A verse never changes its font while it is read.** An ayah is shown once its page's font is known. One drawn in Digital Khatt because its page's font is not on the phone keeps it for as long as it is on the wheel, and takes its page's own once it is out of sight. The fixed ayah of a break keeps its first font too.
- **A place that moves on never empties the wheel:** it stays on the last until the next is read, which for a place near it is already so.
- **What it came to,** on an emulator (a number from one shows that a thing works; it is never a bar), from a cold start of the page, eight throws in about three seconds, the old wheel and the new in turns with nothing else running on the Mac:

  | | The old wheel | The new |
  |---|---|---|
  | Thrown from the band | 0 ayahs passed, in every round | 53 or 54 |
  | Thrown from beside the band | 12 to 14, of 56 to 59 the finger asked for | |
  | Frames that were late, in four rounds | 5 of 2,175 | 0 of 2,141 |
  | The slowest frame in a hundred | 29 to 31 ms | 21 to 24 ms, as when the page stands still |
  | Verses laid out on the thread that draws | 68 to 74 in a round | none |
  | Verses seen in the stand-in font first | 0 to 2 in a round | none: every one is in its page's own font from the moment it comes in |

  With other builds running beside the emulator both were late in 2 to 10 of a hundred frames. *Not measured:* a real phone.

### The sound of a live

Built 27 December 2026 (stage 5, version 11 of [its map](../stage-5-map.md)): a live is heard on its own page, by the voice server ([realtime.md](../realtime.md), "The voice"), in a build that has a voice behind the seam and on a phone that can run it. **No published build has one**; in a build without it nothing changed: the page says «الاستماع يأتي في الإصدار القادم ، وهذه الصفحة تتابع موضع التلاوة.», as before. What was decided where the documents are silent is in [design-requests.md](../../design-requests.md).

- **It is heard while the live's page is open.** The sound is joined when the phone is in the live, and left when the page is closed, by its arrow or by Back; when the live ends; when a moderator removes the person; and when the phone stops trying to return to the live. **Back still leaves the live and its sound:** the dock (W2e) and «استمع» from the card (W2d), with which a person listens while they do something else in the app, are the next piece.
- **It goes on with the screen off and with another app in front,** for as long as nobody leaves the page. On Android a service holds it, with a quiet notice («تستمع الآن»); a press on the notice opens the app.
- **What the page says of it, at its foot,** and only where there is something to say:

  | The sound | The line | Its button |
  |---|---|---|
  | none in this build | «الاستماع يأتي في الإصدار القادم ، وهذه الصفحة تتابع موضع التلاوة.» | |
  | being joined; or its connection dropped and it returns by itself | «جارٍ وصل الصوت» | |
  | heard | nothing | |
  | failed | «تعذّر وصل الصوت ، » and the cause's own line | «أعد المحاولة» |
  | stopped, because a recitation or the radio began | «توقّف صوت البث لأن صوتًا آخر بدأ.» | «استمع» |
  | stopped, because the same person listens on another phone | «يُسمع هذا البث من هاتف آخر لك.» | «استمع» |
  | stopped, because the voice server closed the room and the live has not said that it ended | «توقّف صوت البث.» | «أعد المحاولة» |
  | not joined, because the phone may not reach the devices of its network | «لا يصل صوت البث إلا بإذن «الأجهزة المجاورة» في هاتفك.» | «اسمح» |

  A line with a button is said by itself to a screen reader. The button is beside the words, and under them from 150%. While the live is recited it stands at the wheel's own foot, in the place of the line of help, which returns when there is nothing to say; in a break at the page's foot. Either is a room that is always there, so nothing over it moves. A build with no sound for a live says so for good, under the wheel. While the page says that the phone is trying to return (L6a) the sound says nothing: one lost connection is said once. The live itself goes on whatever its sound does.
- **It mends itself where it can.** A pass the voice server does not take is asked for once more. A sound that failed is joined again by itself when the live's connection returns, and when the page comes back on screen. A person the service removed because the recitation went on (every microphone but the reciter's is taken back so, ADR 0058) comes back in as a listener by themselves, two seconds later.
- **When both the live and its sound have something to say, the live's is what the page shows:** that it ended, that the person was removed, that the connection is lost. No pass is given then, and the sound says nothing of its own.
- **One sound** ([listening.md](listening.md), "One sound"): entering a live stops a recitation or the radio, stopped and not paused; starting either while in a live ends the live's sound, and the page says so. Nothing comes back by itself.
- **What the phone asks its person:**
  - **Devices on its network,** on Android 17 and later, and only where the voice server is on the house's Wi-Fi (ADR 0059). A sheet says why first, in the manner of X1: «ليصلك صوت البث», «صوت البث يأتي من جهاز على شبكة Wi-Fi هذه ، ويحتاج هاتفك إذنك ليصل إليه.», «اسمح», «ليس الآن». «اسمح» opens the phone's own question, and the sound is joined once it is allowed. Refused or put off, the foot's line stays with «اسمح», which opens the question again, or the phone's settings for the app where it asks no more.
  - **Notifications,** on Android 13 and later, once for a page, when the live is first heard. Refused, the live is heard all the same, with the screen off too; only the notice is not seen.
  - **The microphone,** only once the reciter has let them onto the stage, after the board's own sheet ([below](#accepted-and-the-phones-question)).
- **A call, and another app's sound,** are what the voice library makes of what is heard, as in the trials; nothing was added. An open microphone a call closes ([below](#what-closes-a-microphone)). *Not watched on a phone yet.*
- **`LiveSound`** is the one thing a live's pages ask of whatever plays a live: joining, leaving, this phone's microphone, and a state that says whether the phone may speak and whether its microphone is open. `VoiceLiveSound` answers it over the seam's `Voice` and `VoiceDoor`; `NoLiveSound` in a build with no voice. One for the app.

**Checked by**

- `VoiceLiveSoundTest`: each state and what brings it; a pass refused, failed, not taken once and twice; leaving while the pass is on its way and while the room is joined; one live after another; each way the voice server lets a phone go; the microphone; the turn among the sounds; a fault nothing caught.
- `WhoSpeaksTest`: whose a voice is, with and without the service's names; who speaks in a break and who has the first place; that a silent minute changes nothing. `OnAirBarsTest` (`:core:designsystem`): the bars by their heights. `LiveScreenTest`: the strip's first place, and that a voice composes nothing and moves nothing that is read. Pictures of a silent, a middle and a loud voice, of a break in which somebody speaks, and of everyone.
- `LiveTurnTest` (`:core:domain`): the live, the recitation and the radio started over each other in every order, over the app's own two players.
- `LiveViewModelTest`: when the page joins, leaves and joins again; the sheet for the phone's network. `LiveScreenTest`: every line above with its button, also at 320 dp at the largest text.
- `LiveSoundJourneyTest`, in the real shell over the stand-in and a voice a test answers for: heard from ذِكر's card, the radio stopped, the app off the screen and back, Back; a failure mended; another sound started in a live and the live brought back; the live's end.
- Pictures of every line and of the sheet.
- On the Android emulator with the voice server of a Mac: [the trial's page](../../research/voice-server.md#a-live-heard-in-the-app-27-december-2026).

#### The voice is seen

Built 27 December 2026 (the owner, after the first real live: "for who's in live would like to see the voice from who coming from, like move reciter and make it live really. make it blend with sound"), over `LiveSound.levels` ([realtime.md](../realtime.md), "How loud each voice is").

- **Whoever is heard lives with their voice.** Around their ring a second, soft one of `accentTint` grows with the voice, from nothing to 4 wide; the four bars after their line go from four dots in silence, through the board's own drawing at the middle of a voice, to taller at its loudest. The bars of the wheel's head and of «القارئ هنا» are the same voice. Quick up and slow down, so a long note holds and a breath does not flicker.
- **It is what this phone hears.** While the sound is being joined, is stopped or has failed, the ring stands and nothing around it moves. In a build with no sound for a live everything stands as the board draws it.
- **Whose voice it is** the service says with the live: what each person of the stage is called in the live's room. While he recites only the reciter is shown as heard, whatever arrives. A service older than the app does not say the names: while he recites the voice is his all the same, by the rules; in a break nobody is shown as speaking.
- **A reciter who closes his microphone while he recites** (it is [his to close](#his-own-microphone)) is not shown as heard: «الميكروفون مغلق الآن» in the place of «يقرأ الآن», the mark of a closed microphone on his circle in place of the ring, and every bar at rest. A screen reader says it by itself, since its person hears only silence. The live is recited still, so the pill and the wheel stay as they are, and in «في البث» nobody has the ring.
- **In a break** a person speaks once they were heard for three tenths of a second in one go, and until they were silent for two seconds. It goes by the voice as it was measured and not as it is drawn, so a cough is not speaking; the gaps between syllables, up to 120 ms, do not begin it again. The one who began has the strip's first place, and gives it to another who speaks while they are silent. In «في البث» everyone who speaks has their ring. A person who is shown so is said by the strip to a screen reader; the voice itself is not.
- **Reduced motion:** nothing moves with the voice; the ring, the bars as the board draws them, and the words say who is heard.
- **What it costs.** The levels are no part of the page's state and are read where they are drawn: a voice draws the ring and the bars again, at most twenty-five times a second, and composes nothing. Silence draws nothing. They are measured only while the page is on screen. The pill's dot, which had the phone draw sixty frames a second for as long as the page stood, pulses in twelve and a half steps a second. With real sound on an emulator (a program on the Mac sent something shaped as a voice, syllables, a long note and a breath, through a voice server to the app), in frames a second, three times each:

  | | Before | Now |
  |---|---|---|
  | While a voice is heard | 60 | 24 |
  | In silence | 60 | 12, which is the dot's pulse |

  The ring, the bars in two places and the dot step on one beat of 40 ms, so all of them together stay within the twenty-five of one voice.

  Rolling the wheel, the app's own work for a frame is the same with a voice and without: 1.8 ms and 1.9 in the middle. Android's tool calls most of the spaced-out frames of a page at rest late on the emulator: it gives a frame that follows a pause 16.7 ms and one in a run 33 to 50, and that emulator's drawing takes 16.5 whatever is drawn; the app's own work on them is a tenth of a millisecond.

  *Not measured:* a real voice on a real phone, whether a frame is late there, and what it saves of a battery.
- **Somebody whose connection is lost** is faded, with no ring and no microphone's mark: the reciter while he is away (L6b), in the strip and in «في البث».
- **A new screen that shows a voice** uses the design system's pieces as they are: `PersonCircle(voice = …)` for a person, `OnAirBars` beside the words, `MicrophoneMark` for the phone's own microphone. It gives each the loudness as `LiveSound.levels` has it and smooths nothing (`core/designsystem/README.md`, "A voice that is seen").

#### A question about an ayah

Built 27 December 2026 (L3e, L3f with the button of L3a and L3d; the rest of version 12 of [its map](../stage-5-map.md)), over the seam's `Lives.ask` and the rules of [the place, the questions and the nudge](../live-rules.md#the-place-the-questions-and-the-nudge). The reciter's side is [his questions](#the-reciters-page-s2-s3-s3b-s4-s7) (S6).

- **The button names the ayah in the band:** the reciter's, or the one the person rolled the wheel to. It stands beside the hand; alone where no hand is offered; and over their microphone's row for a person on the stage, who may ask as anyone inside: but not on a short screen, where a second row would leave less than a line of the ayah at large text. In a break it names the fixed ayah (L4d), and gives its place to the chat's field while the chat is on (L4a). Off while the phone returns to the live.
- **Not offered** to the live's own reciter on a second phone, nor in a live that has no subjects. A visitor's press opens the way in (A4).
- **The sheet is about the ayah of the press,** and the wheel waits on it: the recitation goes on, and neither it nor the wheel's twenty seconds takes the ayah from over the sheet. Closed without sending, the wheel is as if it was just let go.
- **The subjects are the live's own** (O7), two by two and in one column from 150%, one to choose, none chosen beforehand; «أرسل السؤال» comes on with the choice. *The line under each* («معنى كلمة في الآية») is the owner's too, and is drawn where the service sends it: **today it sends a live's subjects by their names alone.**
- **One for each person, ayah and subject.** The live tells each person what they asked, from whichever of their phones: such a subject says «أُرسل من قبل» and cannot be chosen, also in a sheet that is open. One that became so while the request was on its way: «وصل هذا السؤال منك من قبل.»
- **Sent,** the sheet closes, the wheel is the reciter's again, and one line says so once the service has it: «وصل سؤالك عن الآية ١٥١ ، شرح كلمات.», with «تراجع». The line is over five seconds after the press and not after the answer, since the service counts its five from about then; an answer that took long leaves it up for three. Taken back too late: «فات وقت التراجع ، وبقي سؤالك عند القارئ.»
- **What did not come through** is said with its cause, and the choice is kept: the sheet of the same ayah opens with it chosen.
- **At large text, and on a short screen, the way back to the reciter** (`WheelBack`) stands at the wheel's foot in place of its help: over the wheel, as the board has it, it hid the ayah that was rolled to.

**Checked by** `OwnQuestionTest`, over the stand-in's real rules with the reciter on a phone of his own: each of the above, by each of the nine causes and each refusal; `OwnQuestionScreenTest`, which reads the button, the sheet as one choice among the subjects, and each line as a screen reader hears them, and reaches everything at 320 dp at the largest text; `LiveListenerJourneyTest`, in the real shell; and pictures of every state.

#### The hand, and speaking

Built 27 December 2026 (L3g, L4c, X2; stage 5, the first part of version 12 of [its map](../stage-5-map.md)), over the seam's `Lives.ask` and the rules of [the stage of nine](../live-rules.md#the-stage-of-nine), with the reciter's side of it in [his break](#the-reciters-page-s2-s3-s3b-s4-s7). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who is offered it.** Whoever listens in a build that has a sound for a live: elsewhere a person let onto the stage could not be heard, so no hand is drawn. **No published build has one.** The live's own reciter, on a second phone of his, is offered none. A visitor's press opens the way in (A4).
- **The hand stands at the foot's start,** beside [«اسأل عن الآية ١٥٢»](#a-question-about-an-ayah) (L3a, L4d), and beside the chat's field in a break whose chat is on (L4a).
- **One press asks to join, a second takes it back.** While a press is on its way the hand is dark with no check and takes no other; the check comes once the live has the request, with «أُرسل طلب الانضمام.» for five seconds and «ألغِ» in it. On a full stage the request goes all the same: «أُرسل طلبك ، المنصة ممتلئة الآن».
- **It may be raised while he recites or in a break, and is answered in a break.** It waits through as many of both as it takes. Declined, the hand is plain again with no word (the brief, 7.5).
- **It is the person's and not the phone's:** raised on one phone of theirs it is shown on the others, and taken back from any.

##### Accepted, and the phone's question

- **The phone is asked for its microphone only now,** and only where it was not answered before: the board's sheet (X2), with «قُبل طلبك.» before its line, since the sheet comes by itself. «اسمح» opens the phone's own question, and a yes to it opens the microphone. «ليس الآن» gives the seat back. The scrim and Back only close it: the seat stays theirs, and a press on their microphone opens it again.
- **Then their microphone opens by itself,** as L4c has it: «قُبل طلبك. ميكروفونك مفتوح ، اضغطه لتكتمه.» ([When it opens](#when-it-opens)). In the live's own state the seat still begins closed ([the rules](../live-rules.md#the-stage-of-nine)), and the phone asks to open it.
- **Refused at the phone's question** they keep the seat, closed (the answers, point 13), and over their microphone stands «لا نستطيع فتح الميكروفون» with its way out: «اسمح» where the phone would ask once more, «افتح الإعدادات» where it asks no more. It is on the screen at every size, and never in what scrolls. A second "no" opens nothing by itself.
- **From the phone the hand was raised on.** The seat is that phone's. Another of theirs says «المقعد على هاتف آخر لك», opens nothing, and can still leave the stage.

##### Their microphone

- **It is the reciter's own quiet line** ([his own microphone](#his-own-microphone)), at the foot's start: the mark that fills with their voice, and beside it «ميكروفونك مفتوح» or «ميكروفونك مغلق», the whole of it pressed. The board's yellow round button gave way to it, so that the page speaks of a microphone in one way whoever holds it. While he recites it says «مغلق أثناء التلاوة» and cannot be pressed.
- **Opening one takes three answers:** the live lets it, the voice server gives this phone leave, and the phone's microphone opens. Until the third the line says «جارٍ فتحه», and a press then is a change of mind. What stood in the way is said with its cause, and the live is told that it is closed.
- **«غادر المنصة»** stands at the row's end, as the answers have it ("beside the microphone"), and not in the strip, whose first place moves with whoever speaks. It asks once: «تغادر المنصة؟», «غادر», «ابقَ». It leads back among the listeners, with the hand free to be raised again; the page's arrow is what leaves the live.
- **The strip names them first in a break,** «أنت» and how their microphone is, with the ring of their own voice while it is open (L4c), and gives the place to anyone else who speaks.

##### When it opens

The owner, 27 December 2026: "When the reciter pause the mic for them open". What goes beyond that sentence is engineering's.

- **By itself at two moments and at no other:** when they are accepted, once the phone allows the microphone; and when the recitation pauses.
- **At a pause it comes back as they left it.** Open, unless they closed it themselves or whoever runs the live muted them: then it stays closed, at every pause, until their own press. The recitation closing it, the app left, a call, a cut: none of these is their wish, and the next pause opens it again.
- **A moment that finds the phone taken passes.** It does not open while the app is not in front, the phone is in a call, the connection or the sound is not there, or the seat is on another phone of theirs; and it does not open later in that break because one of these is over. It is closed until their press or the next pause. The one thing waited for is the live's sound on its way back into the room, five seconds: every play puts whoever might speak out of it.
- **They are told before anybody hears them:** the board's line when accepted, and «ميكروفونك مفتوح ، اضغطه لتكتمه.» at a later pause. Where it could not open, the same two say that it is closed, and wait for whoever was not in front.
- **A recitation too short for this phone to be told of ends in a pause all the same.** A play puts whoever has a seat out of the room, and nothing else does: put out in a break and taken back into the same one, it was that.
- **What this page did not see is not guessed.** A page made anew over a seat that is theirs already does not know how the microphone was left, nor whether they were muted: it waits for a press.
- **The live is asked only once all of the phone's side is ready,** and told that it is closed if the phone's microphone then does not open. It says "open" a moment before the phone sends, since the voice server's leave follows the live's word ([the rules](../live-rules.md#the-services-orders-to-the-voice-server)); the person's own page says it only once their sound has left the phone ([realtime.md](../realtime.md), "The Android side").
- **The reciter's own microphone is another rule** ([his own microphone](#his-own-microphone)): at a break it is closed until he opens it.

##### What closes a microphone

Three things hold whatever happens (`OwnSeat`), each with its test:

1. **While he recites nobody but him is heard.** The voice server lets nobody else speak, and takes their leave before the live is said to recite ([realtime.md](../realtime.md), "A live, on Firebase"). The phone closes it by itself besides, at the first word of either.
2. **Its end opens nothing:** not a call that is over, a connection that is back, nor the app in front again. It opens at [the two moments](#when-it-opens) and at their press, and one that is sent without either is closed at once. *Found on the way:* the voice library sends again by itself whatever it sent before a connection it makes anew, also a microphone that was closed meanwhile. The voice's rules take it back ([realtime.md](../realtime.md), "The Android side").
3. **It is shown closed at once, before its sound has stopped and never after it.** What the page shows is this phone's own word and not the live's, in the foot, in the strip and in «في البث». The live is told after, and again every five seconds until it has heard.

| What closes it | How the phone knows |
|---|---|
| Their press; «غادر المنصة» | At the press, whatever the live answers |
| The reciter goes on | The voice server puts them out, and the live says that he recites: whichever comes first |
| Whoever runs the live mutes them, takes them down or removes them | The same |
| The app is no longer in front: another app, the lock, the phone's own question | Android's word that the page is paused. A phone turned on its side is not left, and its microphone stays |
| A call, from its first ring | The phone's audio mode (`PhoneCalls`, `:core:platform`), listened to only while a microphone is open. *A call of an app that does not say so to the phone is not known.* |
| No connection | The phone's own word at once; the voice server's silence after four seconds ([realtime.md](../realtime.md), "The Android side"); the live's |

##### What is said of it

One line over the foot for five seconds, said by itself to a screen reader:

| When | The line |
|---|---|
| Accepted, and open; a later pause, and open | «قُبل طلبك. ميكروفونك مفتوح ، اضغطه لتكتمه.»; «ميكروفونك مفتوح ، اضغطه لتكتمه.» |
| The same two, where it could not open; and allowed in the phone's settings | «قُبل طلبك. ميكروفونك مغلق ، اضغطه لتتكلم.»; «ميكروفونك مغلق ، اضغطه لتتكلم.» |
| The recitation went on over an open microphone | «عادت التلاوة ، فأُغلق ميكروفونك.» |
| Muted | «كُتم ميكروفونك ، ويمكنك فتحه من جديد.» |
| Taken down | «أُنزلت عن المنصة ، وما زلت تسمع البث.» |
| Came down | «غادرت المنصة ، وما زلت تسمع البث.» |
| The app was left; a call | «أُغلق ميكروفونك حين غادرت التطبيق.», on the way back; «أُغلق ميكروفونك لمكالمة في هاتفك.» |
| The connection | «انقطع الصوت ، فأُغلق ميكروفونك.»; back in the live, «عدت إلى البث ، وميكروفونك مغلق.» |
| Away for longer than the rules wait (thirty seconds), so that the seat or the request is gone | «عدت إلى البث ، ولم يعد مقعدك محفوظًا.»; «عدت إلى البث ، ولم يعد طلبك قائمًا.» |
| What was pressed did not come through | «تعذّر إرسال طلب الانضمام ، …», «تعذّر إلغاء الطلب ، …», «تعذّر فتح الميكروفون ، …», «تعذّرت مغادرة المنصة ، …», each with its cause |

Removed is not a line but the page's own state (L6d).

- **A verse does not move for any of it** while he recites: the hand's looks, the seat's row and the lines take no other room. (At the largest text on a narrow phone the seat's row is two lines and the hand's one, so there a person who comes down as he recites sees the wheel grow.)
- **Two phones in one room** hear each other ([what was measured](../../research/voice-server.md#echo-when-a-listener-speaks-27-december-2026)): the library takes out what a phone plays itself, and cannot know what another plays beside it. Nothing on the page says so yet.
- **Counted:** nothing. `permission_answer` for the microphone waits with the live's other events for the tracking plan.

**Checked by**

- `LiveSeatTest`, over the stand-in's real rules, the reciter on a phone of his own and a sound that answers as the voice server does: the hand raised, sent, taken back, waiting, full, declined, from two phones, failed by each cause; accepted with each answer of the phone; the microphone opened by its three answers and what stands in the way of each; the two moments that open it, told of first, at a pause as its person left it, and not while the phone is taken nor after; each thing that closes it, that its end opens nothing, that the phone closes it while the voice server would still let it speak, and that it is shown closed while its sound is still being let go; each act of whoever runs the live; coming down.
- `LiveSeatScreenTest`, which lays the page out and reads it: the hand and the microphone in every state as a screen reader hears them, the two sheets, every line, no verse moved, and the foot at 320 dp at the largest text. `LivePiecesTest` (`core:designsystem`): the two rows. `RoomVoiceTest` (`:core:voice`): a microphone closed during a cut stays closed after it. `AndroidPhoneCallsTest` (`:core:platform`).
- `LiveSeatJourneyTest`, in the real shell: a hand raised while he recites, accepted in his break, the phone's leave, a voice heard, silence as he goes on, heard again at his next pause, the app left and come back to, a call, the way down, listening, a second request, and out of the live.
- Pictures of every state and line, in light and dark at 100, 130 and 200%; the board's frames also at 320 dp, on a phone on its side and on a tablet.
- A drive with two sides, over the real functions and a real voice server: [what it showed](../../research/voice-server.md#a-listener-speaks-on-two-sides-27-december-2026).

### The chat: its pieces and its presenter

Built 27 December 2026 (version 13 of [the map](../stage-5-map.md), its first part): what every page that shows a chat is made of. No page shows it yet: the reciter's (S3d, S5) and the listener's (L4a, L4b, L3i, L3j, L4e, L6c) come next, each on these. The rules are [live-rules.md](../live-rules.md), "The chat"; nothing of them, of the service or of the seam is changed.

**What is drawn** (`:core:designsystem`; the sizes are the board's `.msg`, `.cmp`, `.sysl`):

- **A message** (`ChatEntry.Message`): the circle of 32, the name, the tag of one who runs the live, the time on twelve hours with no half of the day, the words, and ⋮ at the end, 48 to touch. The words are the person's own, whole, in the app's font: nothing in them is drawn as a verse and no address can be pressed. Words in Latin letters run their own way and begin at the same side. A screen reader hears a message as one, and its ⋮ by its writer's name.
- **The list** (`ChatList`) does not move under its reader. At its end it follows. Whoever has scrolled up, by a finger or a screen reader, stays at the message they read, whatever comes or is taken away, and a pill over the list's end says how many came since («٣ رسائل جديدة») and goes there. What a person sends takes them to it. The keyboard takes from the list's top, never from the newest message.
- **The field** (`ChatField`) is 44 high and grows to five lines, three from 150%. It sends by its button, by the phone's own key and by a keyboard's. Under it stand why it does not send now, and from 250 characters the count («٢٨٠ / ٣٠٠»).
- **In its place** (`ChatFieldGone`): «أوقف المشرف الكتابة لك حتى نهاية البث». **In the list's place** (`ChatNone`): «المحادثة مغلقة الآن», or that nothing was written yet and who reads what is written.
- **A menu** (`MenuSheet`) may have a title, a second line for each act and a line under all of them (L4e, M6).

**One presenter for every page** (`LiveChat` in `:feature:live`, as `OwnSeat` is for a seat). A page tells it of the live and gives it what is pressed (`ChatIntent`); it answers with all there is to show (`ChatIs`), and `ChatOfTheLive` draws that in the room the page gives it.

- **What is typed is never lost.** In the field it stays through a chat that closes («أغلق القارئ المحادثة»), a connection that is cut, a phone that is turned and a page that is left and come back to in the same live. It is in the phone's memory alone (`ChatMemory`), by person, and goes when the live ends.
- **What is sent leaves the field at once** and stands in the list, muted, until it has arrived. Messages go one after another, in the order they were written. One that did not arrive says why, with «أعد المحاولة»; it is the same message however often it is tried. While the phone is cut off it waits and goes when the phone is back. One that was on its way when the page was left waits for its person instead. One that reached a closed chat is in the field again.
- **One paragraph of at most 300 characters,** counted as the rules count them. Typing stops there, and a picture is never cut in half.
- **Everybody reads what the live still has,** its newest 400 messages, also those who come late; nothing of that is new to them. «فتح القارئ المحادثة» stands where the chat was opened while this phone was there, after what it had read already, and «فُتحت المحادثة» where a moderator opened it while he was away. The reciter's own page has no such line.
- **What may be done with a message** is what the rules give this person, and nothing else is offered: one's own is taken away; whoever runs the live takes away any, stops its writer and removes them, which is asked once more; anybody else reports it, once, and blocks its writer. The reciter is not blocked, stopped or removed by anyone, and nobody who runs the live is blocked.
- **A blocked person's messages go from this phone at the press,** and come back if the service did not take it.
- **Nobody's words are printed:** the types that hold them say how many there are and never what they are.

*Waits for the service:* the live says who runs it besides the reciter (`LiveView.moderators`), and with it «مشرف» stands beside their name and nobody is offered to block them. Until the service that says so is deployed, only «قارئ» is known. *Not in it:* a guard against flooding.

**Tests.** `ChatPiecesTest`: the list under a finger, a screen reader and the keyboard, with messages that come and go; the field and its three ways of sending. `LiveChatTest`, over the stand-in with several people: all of the presenter's points above. `ChatOfTheLiveTest`: the words of every state. Pictures: `chatMessages`, `chatFields`, `chatMenu`.

### The reciter's page (S2, S3, S3b, S4, S7)

Built 27 December 2026 (stage 5, the first whole slice of version 14 of [its map](../stage-5-map.md)), in `:feature:live`, over the seam's `Lives`, the rules' `Begin`, `StartBreak`, `Resume`, `End`, `MovePlace` and `ShowAyah` ([live-rules.md](../live-rules.md)) and the live's sound (above). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who sees it.** Whoever may recite (a «قارئ», an owner) in their own live, **in a build that has a sound for a live**: no published build has one. In a build without it nothing of beginning is offered anywhere, and a page restored from the app's history says «لا صوت للبث في هذه النسخة».
- **The ways in** are on ذِكر ([dhikr.md](dhikr.md), "«بث جديد»"): «ابدأ» on his line once his live is about to begin; «التالي: فحص الصوت» after setting one for «الآن»; and «عُد إلى بثك» while his live runs, on his line and on its card.
- **The check (S2), «فحص قبل البث».** Under the title: the live's title, and what it recites («الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢»).
  - **«الميكروفون».** Not asked for yet: «يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.» (X2's words) and «اسمح», which opens the phone's question. Refused: «لا نستطيع فتح الميكروفون» and «افتح الإعدادات». Allowed: «تكلّم لترى المستوى ، ولا يُرسل شيء بعد.» and the board's bar, which his voice fills. **The level is measured on his phone alone** ([realtime.md](../realtime.md), "The microphone before a room"): the microphone is open only while the check is in front of him and until he presses «ابدأ البث», nothing is sent or kept, and the phone shows that its microphone is open, which is why the line says that nothing goes out. Where the phone does not give it (something else has the microphone) the line is «مسموح به ، ويُفتح حين تبدأ.» with a check. The bar decides nothing: he may begin without a word.
  - **«شبكة Wi-Fi هذه»,** only where the voice server is on the house's own Wi-Fi (ADR 0059): «صوت البث يمر بجهاز على هذه الشبكة ، ويحتاج هاتفك إذنك ليصل إليه.» and «اسمح», which opens the question Android 17 asks; refused, «لا يصل صوتك إلى المستمعين دون هذا الإذن» and «افتح الإعدادات»; given, or on a phone that asks nothing, a check. **Everything the phone will ask is asked here,** so that nothing is asked once he is on air.
  - **«سماعة»:** «صوتك من ميكروفون الهاتف أو سماعة بسلك. سماعة البلوتوث صوتها كصوت المكالمة ، فلا نأخذ منها.» (ADR 0058).
  - **Not drawn:** «تتبّع الآية» and «جرّب» (the place is set by hand), «المشرفون» (nobody attends a live before it begins, and the seam says nothing of who will), and the line about the tracking's accuracy.
  - **«تبدأ من»** and the first ayah of what he announced («الفاتحة ١»): «يراها المستمعون حين تبدأ ، وتنتقل منها بضغطة على آية.» **The live begins there.** Beginning asks for that place as he would by a press, so a listener who enters is shown an ayah from the first moment. It is no guess: he announced what he recites, the check names where that begins beside the button, and he presses it ([live-rules.md](../live-rules.md), "The place, the questions and the nudge").
  - **«ابدأ البث»** is off until each leave is given, with «لا يبدأ البث دون الميكروفون.» under it, or «لا يبدأ البث دون إذن الشبكة ، فلا يصل صوتك بدونه.»; then «يبدأ بالتلاوة. المحادثة مغلقة حتى تفتحها أنت.» On its way it says «جارٍ بدء البث». Failed, or with no answer in the rules' ten seconds, a line over it says so with the cause, and the same press tries again: one that had arrived is a way in. While the machine that carries the sound is not on (`VoiceNotThere`, [realtime.md](../realtime.md)): «تعذّر بدء البث ، الجهاز الذي يحمل صوت البث لا يعمل الآن. جرّب حين يعود.»
  - **Back** leaves the check at once. A live set for «الآن» then stands on his line, ready, until he begins it, takes it off, or an hour passes (the rules).
- **Reciting (S3).** The bar: the pill, the clock, how many listen, and the ⋯. The Mushaf page whole, as the reader draws it, under its own line; one line of words and the page bar; and the foot.
  - **Who listens.** A count that changes is lit for one beat of the pill's dot, with no sound, no name and nothing moved; with reduced motion it only changes. Nobody is said in words wherever they take no more lines than the number would: «لا أحد يستمع بعد», and once someone has come and gone «لا أحد يستمع الآن». Where they do not fit (320 dp at 100%) it is «٠». The bar keeps the room of whichever it uses, so a person who comes changes its words and never its height.
  - **The clock is the live's:** the time since it began, its breaks among it (the map's point 51). It does not go back when he returns.
  - **The page is laid out once, at one size, for the whole live** (mended 27 December 2026; [below](#the-page-that-never-moves)). It is as wide as the reader's page on the same phone, so its letters are the reader's, and its height comes from its width alone. It stands at the top of its room. What the room does not hold is scrolled to: on a phone of the owner's size all fifteen lines and the live's one line are in sight, and the page bar is just under them.
  - **The page** opens at the first page of what is recited, or at the place already set. A swipe turns it, and it turns by itself when the place moves to another page. It does not move his own place of reading. The recited ayah stands on its band; no word is marked in it.
  - **A press on an ayah is where he is.** The place moves to it for everyone, and the ayah is lit under his finger before the live has answered; of quick presses the last one counts; one that did not come through goes out and is said. The page does not turn for his own press. **A finger held on an ayah (S3b)** opens its two acts: «أنا هنا» does the same, and «اعرضها» keeps the ayah for the next break («البقرة ١٥٣ تُعرض للمستمعين في الاستراحة القادمة.»). S3b draws both behind a press, for a place that follows him by itself; while it is moved by hand, two presses for each ayah are two too many for a person who recites. It returns as drawn with the tracking. Over the page bar: «موضعك عند المستمعين: البقرة ١٥٢».
  - **The foot** has the one round button in the middle, [his own microphone](#his-own-microphone) before it and «أوقف للاستراحة» after it, as S3 draws them; under them «الميكروفونات مغلقة أثناء التلاوة». While nobody hears him it is [that alone](#never-unheard-without-knowing-it).
- **It mends itself where it can.** A sound that failed, or that gives him no leave to speak, is asked for again by itself, three times and two seconds apart: his leave comes with his pass alone, so once it was taken while he was away only a new pass brings it back, and for about two seconds after the taking the voice server refuses that one too. A sound that failed is joined again when his connection returns and when the page comes back on screen, and so is a microphone whose leave was given in the phone's settings.
- **The break (S4), in its first form:** the pill, the shown ayah in an outline, «البقرة ١٥٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.» (or that none is shown), a press on an ayah that shows it at once, his microphone, closed until he opens it, and the yellow play with «أكمل التلاوة», in the places the foot has while he recites. Over them stand the places of a break: «المصحف», this page, «الغرفة ٤», [the room](#the-room-of-a-break-s5), and «الأسئلة ٣٤», [what was asked](#the-questions-of-a-break-s6-s6b).
- **«أكمل التلاوة» goes on from the page he stopped at,** at the line he had read to. The live's own place does not turn it: that is the last ayah he pressed, which may be pages behind. An ayah he shows of another page is for whoever listens, and the play turns back. A page he only turned to, with nothing shown of it, is where he means to go on, and stays. One who came into his live during the break has no such page, and is taken to its place.
- **The end (S7)** opens from the ⋯, and from Back, which on air always asks and never ends or leaves by accident. «أنهِ البث؟», what is recited, «المدة», «المستمعون», «تراجع» and «أنهِ البث». The switch that keeps the chat is not drawn, and no chat is kept. After it: «انتهى البث» and how long it lasted.
- **His connection lost and back.** Within the rules' ten seconds nothing changed, and the page says «عدت إلى البث». Later the live is in a break: «عدت إلى البث ، وهو في استراحة. اضغط التشغيل لتكمل.» While it is gone the pill is grey and the button is off; the ⋯ then asks «تخرج من بثك؟» («لا اتصال الآن لننهيه. ينتظرك البث قليلًا ، ثم ينتهي وحده.»). A phone that stopped trying says «تعذّر الاتصال» with «أعد المحاولة» and «اخرج».
- **The page closed, or the app, is a reciter whose connection dropped** (the rules, proposed 17): the live waits for him, or ends by itself. «عُد إلى بثك» is the way back.
- **Everything else is said plainly:** a role taken while he recites («لم يعد لك دور يتلو في هذا البث»), another person's live, no role, no account, a live that ended while he was away and how.
- **What he presses is asked of the service, and the page shows its answer,** never the press; but for the ayah he presses, which is lit under his finger, and his own microphone, which is this phone's. One that failed is said in a line with its cause.
- **The screen stays lit** while he is on air and the page is in front (the map's point 50, for the reciter).
- **Sizes.** The page is scrolled wherever it is taller than its room (a small phone, a phone on its side, large text), and never made smaller for it. From 150% the foot's words stand under its button. The bar over the page keeps the room of its longest words and of a count of four digits, so that a change of state moves nothing. In the 560 column on a wide screen.
- **Counted:** nothing: whoever holds a role is never counted, and the page has no `screen_name` (tracking plan, rule 6).
- **Not drawn, each for the piece that builds it:** the chat's chip and S3d; the questions' chip in the bar while he recites; the nudge (S3c); the chat of the room (S5); the word marked in the recited ayah (the map's point 47); S2's tracking and moderators.

#### His own microphone

Built 27 December 2026, on what the owner asked for after his first live: "stop microfon option even when live is playing", "also allowin microhone in pause", "the micerophone fill while the reciter speak to show him his voice is going". Its form is the owner's too, after he had tried it as a round button: "I like how was the microphone only a text and you could make it live and pressable to mute."

- **One quiet line, in one place:** the microphone's mark and its words («ميكروفونك مفتوح», «ميكروفونك مغلق») at the foot's start, where S3 draws them, with no circle and no ring (`MicrophoneLine`). The whole line is the control: a press anywhere on it, 48 high, is seen in the ink of a press. It stands at the same place while he recites and in a break, and the mark does not move when the words change.
- **It fills with his voice.** The mark's body fills in the accent from its base to its top by how loud what he sends is. The mark is 24 tall where the line's icon was 16, so that this is read, and it grows with the text to 38. The loudness is the voice's own, read from what this phone sends and eased for the eye ([realtime.md](../realtime.md), "How loud each voice is"), above what a quiet room gives (0.15 of its scale, 44 decibels under the loudest). It is empty when he is silent, when it is closed, and while his sound is being joined or returns, whatever is measured: then nobody hears him. With reduced motion it is whole while a voice goes out, and does not move.
- **A long silence is noticed.** Twenty seconds (`Silence.LASTS`) with nothing above a quiet room from an open microphone, while he recites: the foot's last line says «لا يصل صوت من ميكروفونك.», and goes with the first sound. It is longer than any pause between two ayahs. It is counted only while the page is in front, and not in a break or while he has closed it himself. It is a line and no more: his microphone is open, and it may be that he has stopped.
- **A press closes it, and a press opens it,** with no break and nothing ended. Closed while he recites, the foot's last line says «أغلقت ميكروفونك ، فلا يسمعك أحد حتى تفتحه.»: his choice, and not a fault. It is closed at once, whatever the service answers.
- **Every break finds it closed,** and he may open it there («ميكروفونك مفتوح ، ويسمعك المستمعون.»). «أكمل التلاوة» opens it, also when he had closed it before the break: he goes on to be heard, and the line under the button says so.
- **Whoever listens is told.** The live's state carries whether his microphone is open, as every seat's (`StageAsk`), and the page keeps it true: also when a call closed it. *The listener's page draws it where it draws a seat's microphone; its own words for a reciter whose microphone is closed are that page's.*
- **A screen reader** hears what a press does («أغلق الميكروفون», «افتح الميكروفون») with how it is as its state («ميكروفونك مفتوح»), and never the movement.

#### The room of a break (S5)

Built 27 December 2026 with M5's list of requests, which a moderator will have as the same rows. In a break the reciter goes to it by its place in the foot, and it goes with the break: while he recites there is only the page.

- **The places of a break** (`FootPlaces`, the board's `.nav3`) have a row of their own over the foot's button: «المصحف», «الغرفة» with how many are on the stage, and «الأسئلة» with how many were asked. Where large text does not leave the three their whole words beside one another, they take two rows: no word of theirs is ever broken. They change by a press and not by a swipe, since a swipe on the page turns the page (the map's point 51). The way back from the room is the page; from the page it asks, as ever (S7). **A place he leaves is as he left it when he comes back,** the page of the Mushaf he was at above all: the play stands in the room too, and he recites on from the page he stopped at. **A request that waits is a dot in the accent on «الغرفة»,** also while he is on the page, and «٣ طلبات انضمام» to a screen reader. While he recites nothing is said of raised hands: they are answered in a break.
- **The stage:** «على المنصة», «٤ من ٩», and everyone in circles, five in a row (three from 150%), himself first, each with the mark of their microphone. Whoever is heard has the ring, which lives with the voice as on the listener's page.
- **The requests:** «طلبات الانضمام» and how many, a row each (`RequestRow`), the longest waiting first: the name they chose, how long they have waited, «ارفض» and «اقبل». Every request is a row: the board shows the first and "and two others", to leave room for the chat, which is not built and of which nothing is said here. On a full stage «المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.» stands over them and nobody can be accepted; declining goes on. With none: «لا طلبات انضمام الآن».
- **Whoever is accepted sits with their microphone closed** until their phone allows it, and it opens by itself then, as at each of his later pauses ([When it opens](#when-it-opens)).
- **A press on a person** opens what he may do about them, each with what comes of it: «اكتم الميكروفون» (while it is open), «أنزِل عن المنصة», «أخرِج من البث». Removing cannot be undone, so it is asked once more in the same sheet. His own circle is no button.
- **A request taken back as he answers it,** and a person who left the stage as he acts, are nothing to be told of: it is so already. What did not come through is said with its cause.
- **The play closes everyone's microphone but his,** and the line under it says so once someone else is on the stage: «التشغيل يكمل التلاوة ، ويفتح ميكروفونك ، ويغلق ميكروفونات غيرك». The voice server takes their leave before the live is said to recite ([realtime.md](../realtime.md), "Who may speak in the live's room").
- **He hears whoever speaks in his break,** by the live's own sound. *Not measured:* his own voice coming back through a phone that plays the others aloud beside his open microphone.

#### The questions of a break (S6, S6b)

Built 27 December 2026. What the listeners asked about ayahs, in both states of the live, is the reciter's to look at in a break. **He is told how many asked, about which ayah and under which subject, and never who:** the service sends his phone counts alone ([live-rules.md](../live-rules.md)).

- **«أسئلة الآيات»,** the most asked first; of two asked as often, the earlier in the Mushaf. A row an ayah (`AskedRow`): its number, where it is, how many asked under each subject, how many in all, and a check once it was shown to the listeners. The chips over the list look at one subject alone, «الكل» and each subject somebody asked under, with its count; the list is then by that subject's count. A new break begins with all of them.
- **A press on an ayah shows it to the listeners** and opens its page at it (S6b), also one that was shown already. Over the foot a card says which («معروضة للمستمعين ، البقرة ١٥٣») and what was asked of it, with «القائمة», the way back, and «التالية: ١٥١», the first of the list that has not been shown yet; after the last there is none. The line under the page says only «اضغط آية أخرى لتعرضها.» while the card stands. An ayah he presses on the page himself has no card.
- **Its page opens beside the one he recites from,** which is not turned: play closes it, and his own is before him at the line where he stopped. It opens at its ayah, with as much of it in sight as there is room for. He may turn it and show another ayah there, and nothing moves for that.
- **Back** goes from the card to the list, from the list to the page he recites from, and there it asks, as ever (S7).
- **Where there is little room,** from 150% of the text size and on a phone on its side, the card says only which ayah, and the places and the foot's line give it theirs, so that something of the page is left: «القائمة» is the way back to them. On its side the card is one row, or two where its buttons do not fit beside its words.
- **None yet:** «لا أسئلة بعد». One that did not come through leaves him at the list and is said with its cause.
- **The end (S7)** says «الأسئلة» with «٣٤ على ٣ آيات», where there were any.
- *Not drawn:* the questions' chip in the bar of S3 while he recites. Their number stands on their place in the break, and while he recites nothing of them is his to do.

#### Never unheard without knowing it

In his first live the owner was on air for 85 seconds with nobody hearing him: the phone's leave for the network was missing, the page said so in a line of its foot, and he pressed ayahs fourteen times without seeing it.

- **What waits for him takes the foot's whole place,** at once and in the accent's tint: the microphone crossed out in a circle of the accent, «لا يسمعك أحد», why, the one thing that mends it, and «أوقف للاستراحة» beside it. **The page over it is faded and a press on it moves nothing.** It is felt once in the hand, and said over anything a screen reader was saying.
- **What mends by itself is a line in the foot** for five seconds («جارٍ وصل الصوت ، ولا يُسمع صوتك بعد.», «انقطع الاتصال ، فلا يسمعك أحد. نعيد المحاولة.»): on the owner's phone a joining took under one ([what it is made of](../../research/voice-server.md#the-first-real-live-27-december-2026)). Longer than that it takes the foot's place too.
- **The moment he is heard is said:** «يسمعك المستمعون الآن.», or while nobody listens «صوتك يصل إلى البث الآن.», for four seconds, with one short vibration, each time he had not been heard while reciting: as the live begins, after a break, when his connection is back.
- **In a break** nobody waits for his voice: that its sound is not there is a line over the foot, with its button.

  | What is so | Why, under «لا يسمعك أحد» | What he can do |
  |---|---|---|
  | the sound has been joining for five seconds | «لم يُوصل الصوت بعد.» | «أعد المحاولة» |
  | the voice server has not let him speak for five seconds | «لم يُفتح لك الصوت بعد.» | «أعد المحاولة» |
  | his connection, or the sound's, has been gone for five seconds | «انقطع الاتصال ، ونعيد المحاولة.» | |
  | it failed, and trying by itself has not mended it in five seconds | the cause's own line | «أعد المحاولة» |
  | the phone does not allow the microphone | «الهاتف لا يسمح بالميكروفون.» | «اسمح», or «افتح الإعدادات» |
  | something else closed the microphone (a call) | «أغلق شيء آخر ميكروفونك.» | «افتح الميكروفون» |
  | the phone may not reach the devices of its network | «صوت البث يمر بجهاز على هذه الشبكة ، ويحتاج هاتفك إذنك ليصل إليه.» | «اسمح», or «افتح الإعدادات» |
  | his sound was taken by another phone of his, which entered the live after this one | «لا يُسمع صوتك من هذا الهاتف»: «بثك مفتوح من هاتف آخر لك ، والصوت منه.» | «أكمل من هذا الهاتف» |
  | another sound began, or the room was closed | «توقّف صوت البث على هذا الهاتف.» | «أعد المحاولة» |

#### The page that never moves

On the first live the owner held, 27 December 2026, "the quran pages where crumbled", all of them, and "fixed it self after moving and some time"; and again in the first seconds of the next two. The letters were the right ones. **The foot changed the page's height:** the line that nobody heard him, and its button, took 118 dp of the 529 the page had on his phone (384 by 832 dp), and the page was fitted to what was left, with letters of 50 pixels where the reader has 70 and wide gaps between the words. It lasted as long as the line: 85 seconds in the first live, while his phone had not been given leave to reach the voice server on his Wi-Fi, and in the first seconds of every live after, while the sound was joined.

- **The page takes nothing from the foot, and the foot nothing from the page** (above). On the emulator with his phone's display, recorded from «ابدأ البث» to the open microphone: before, the page's frame ended at row 1629, and at 1763 four seconds later; now it ends at the same row in every frame.
- **Three more faults were found on the way,** in what the reader and this page share, and mended for both:
  - The frame of pages 1 and 2 was still drawn at its old size while the new one was made, and its bands ran over the words. Now the words stand on bare paper until their own frame is there.
  - A page could be laid out in Digital Khatt before the phone had said which font it has. Now a page is drawn only once that is known, and its paper waits until then ([reader.md](reader.md), "The page's letters").
  - After some thirty pages in one sitting the first pages' fonts had left the phone's cache, and a page turned back to was drawn in the phone's own font: letters of no verse. Found by reading, not seen by anyone.

**Checked by**

- `ReciterPageCheckTest`, in the page check ([quran.md](../../testing/quran.md#the-page-check)): twelve pages on four screens, at each text size, by every rule of the reader's page, their letters never smaller than the reader's; and a whole live walked through in one composition, 29 moments of it with every state of the foot, in which no word moves by a pixel at 100, 130 and 200%. The whole Mushaf on two screens with every version.
- `ReciteViewModelTest`, over the stand-in and its real rules, a sound the test answers for and a small Mushaf, with a second phone that listens: the check and beginning, by each of the nine causes and with no answer, and the place it begins with; the place by one press, by quick ones and by one that fails, while the live changes around it; his microphone closed and opened in both states, through a cut, and as the listener is shown it; every reason he is not heard, which of them take the page at once and which when they last, and the moments that are felt; the ayah shown and the break as a listener is sent them; the page he goes on from after a break, by what he turned to and showed in it; a cut shorter and longer than ten seconds; the page closed and opened again; the end; a role taken; an owner.
- `ReciteScreenTest`, which lays the page out over the Mushaf's page 22 and reads it: the check with each leave given, asked and refused; each state's words, what each press asks, every reason above with its act, his microphone as a screen reader hears it and at one place in both states, what is not drawn, and the controls at 320 dp at the largest text.
- `MicrophoneLineTest` (`core:designsystem`), read from its picture in both themes: filled from its base by how loud the voice is, empty in silence and when it is closed or waits, whole and still with reduced motion; a voice that moves composes nothing.
- `ReciterBarTest` (`core:designsystem`): the bar at a hundred widths, as tall and its count as wide whoever comes and goes, and nobody in words wherever they fit; a count that changes lit for a beat, and not with reduced motion. `VoiceBarTest`: the check's bar, read from its picture.
- `ReciteRoomTest`, over the stand-in's real rules with other people's own phones: a request with its name and wait, accepted, declined, taken back as he answers, and one that did not arrive; the full stage and the seat that empties; muting, taking down and removing, and a person who leaves meanwhile; play closing every microphone but his; the way back; and who speaks, by the room's own names.
- `ReciteQuestionsTest`, over the same: the order and the counts by subject, with nobody who asked in anything the page holds; one subject alone; an ayah shown, ticked, and the next; one shown again; one he presses himself; one that did not arrive; what was asked while he recited; the page a question opens beside his own, and what the play and Back do with it.
- `ReciteBreakScreenTest`, over the same page as `ReciteScreenTest`: the way between the places and that each is as he left it, the room, the questions, and the card, with the ayah and every control in sight at 320 dp and on a phone on its side at three sizes of text.
- `LiveReciterJourneyTest`, in the real shell over the app's own Quran, the stand-in and a voice a test answers for: an owner sets a live for now, allows the microphone, begins at the ayah the check named, says where he is, closes his microphone and opens it, shows an ayah, pauses, speaks there, goes on, accepts a hand in the next break and hears it closed at play, shows the ayah somebody asked about in the one after, which is on another page, and is on her own at the play, loses his microphone and opens it, and ends it, while a second person listens; a «قارئ» begins the live he had set, and returns to it after the app was closed; a build with no voice offers none of it.
- `LivePortionTest` (`:core:domain`): what a hizb, a juz, a surah and a range are in the Mushaf.
- Pictures on Android of every state in light and dark at 100, 130 and 200%; the frames the board draws also at 320 dp, on a phone on its side and on a tablet.
- A scripted drive for a developer's build, `tooling/flows/live-recite.yaml`: run whole on the emulator with the owner's phone's display, 27 December 2026, with a voice server and Android 17's own two questions; and whole again on Android 13 with the check's level, nobody in words and the silence noticed. *Not seen there:* the microphone filling with a voice, since the emulator's own sends silence; and the two vibrations.
