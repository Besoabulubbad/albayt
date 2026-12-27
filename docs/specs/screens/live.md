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
| The round button, `RoundAct` (`.hb`, `.hb.on`, `.hb.mic`, `.hbk`) | L3a, L3g, L4c | A circle of 48 in three looks (plain, raised, microphone open), with a check or a count at its corner. Its state is said in words |
| The bottom row, `LiveBottomRow` (`.bb`) | L and M frames | The round button and the wide one; from 150% the wide one stands over the other |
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

### The listener's page (L3a, with L3c, L3d, L3h, L5, L6, L6a, L6b, L6d)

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
  | removed (L6d) | «أخرجك المشرف من هذا البث», «لا يمكنك دخوله حتى ينتهي. قواعد البيت في حسابي.», «حسنًا», which is the way back |
  | refused for another reason | «لا يمكن دخول هذا البث الآن», «لم يقبل البث هذا الدخول. جرّب مرة أخرى من ذِكر.», «حسنًا» |

- **The stage's strip** names the reciter first, with up to four others and «+n». While he recites, on a phone that is connected, his line is «يقرأ الآن» with the ring and the bars, and the others are drawn muted. In a break the line is «في الاستراحة», with the reciter away «منقطع الآن», and nobody has the ring: who speaks in a break is the voice's to say. A press opens everyone.
- **Everyone in the live (L3c)** is a sheet: «في البث», «٩ من ٩ ، ١٬٤٢٠ يستمعون», «أثناء التلاوة يُسمع القارئ وحده.» while he recites, and the stage as a grid with each microphone's mark. A listener only looks: nobody is pressed. The reciter is named «قارئ»; nobody else has a role under their name, since the seam sends none with a seat.
- **The wheel shows only a place the service sent,** which a person set (the rules have no other: a place found by listening joins with `:core:tracking`). Its verses are read from the verse data on the phone and drawn in their pages' own fonts, Digital Khatt until those are on the phone, as every verse outside its page is (ADR 0036); the setting for lists of verses (ADR 0050) does not reach it. The recited ayah is drawn whole in `text` with no word marked (the map's point 47).
  - **No place yet, or an address the Quran does not have (L3h):** the head says «نتأكد من الموضع» in grey, and the band says «يظهر الموضع هنا حين يُحدَّد.» No verse is drawn. «يستمع ليجد الموضع» is not said: nothing listens in this version.
  - **The head is shaped on the tracking's five values** ([tracking-rules.md](../tracking-rules.md), "What a listener is shown"; `PlaceHead`, by the same names): finding («يستمع ليجد الموضع»), following («يتبع القارئ»), unsure («نتأكد من الموضع»), stopped («التتبّع متوقف ، آخر آية»), each over the last sure ayah or over none, and by hand, which the board does not draw: «يتبع القارئ» over a place a person set, «نتأكد من الموضع» while nobody has. All five are drawn, pictured and read by the page's test. **A phone is sent an ayah and no head today, so the page takes "by hand" always.** *Waits for the map's point 48b:* the head and the word joining what a phone is sent of a live, and with the word the three states of a word in the band. Nothing here binds the page to `:core:tracking`, and nothing is to be invented before that piece.
  - **Verses the phone could not read:** the head says «متوقف» and the band says the cause's own line. The live goes on.
  - **Moved by the person (L3d):** the wheel rolls under the finger and is thrown as any list is ([below](#how-the-wheel-rolls)); a press on an ayah beside the band rolls it in; a screen reader is offered «الآية التالية» and «الآية السابقة» on the band. The head then says «تتصفّح», the band has its outline, the reciter's ayah keeps «القارئ هنا» while it is one of the ayahs the wheel draws, and «عُد مع القارئ ، الآية ١٥٢» returns. It returns by itself after twenty seconds without a touch (the rules' number; a wheel that still moves in the person's hand is being touched), when a break begins, and when the phone loses its connection. It crosses from one surah to the next, and stops at the Quran's two ends.
- **A break** has no wheel: one ayah, the service's (the one the reciter chose, or the last place). Beside its chip: «آخر آية تُليت» when it is the last place this phone was shown while he recited, «اختارها القارئ» when it is another, and nothing when the phone entered during the break and cannot tell. A break that shows none says «لا آية معروضة في هذه الاستراحة.»
  - **The chat's place.** Off: «المحادثة مغلقة الآن», «يفتحها القارئ حين يشاء.» (L4d). On: «فتح القارئ المحادثة», then «قراءة المحادثة والكتابة فيها تأتيان في إصدار قادم.», until the chat is built (version 13).
- **Two lines are said for a moment over the foot,** three seconds each: «عدت إلى البث» when the connection returns, «عاد القارئ» when he does.
- **The sound** has one line at the page's foot: [The sound of a live](#the-sound-of-a-live), below.
- **Not drawn, each for the piece that builds it:** the bottom row (the hand and «اسأل عن الآية», version 12); the chat (version 13); of L5, «أسئلتي في هذا البث», «البث القادم» with «ذكّرني» and the kept chat's «ادخل»; L6d's sheet over ذِكر and its card's line (the schedule's card has no word for a removed person: the page says it instead); W2d (the card's «استمع»), W2e (the live's dock) and L7 (the notification with the live's title and its two buttons), which are the next piece.
- **Sizes.** Under 480 of height (Z3) the stage folds into the bar's second line («أحمد ، يقرأ الآن»), which opens everyone, and the wheel holds the recited ayah and the next, with no line of help. In the 560 column on a wide screen (Z6). From 150% the pill is under the title, the strip's others under its speaker, the wheel's head in two lines and the far ayah gone (Z7). Where the bars leave the wheel less than 240, the middle scrolls: everything is reached at 320 dp at the largest text.
- **A screen reader hears** the title as a heading; the strip as one button («القارئ: أحمد ، يقرأ الآن ، ٩ على المنصة ، اضغط لترى من في البث»); each ayah as one thing, by where it is and then its own words with their marks («البقرة ١٤٣ ، …»), never a font's codes; the band's two moves by name; an ayah beside the band as a button; the reciter's ayah with «القارئ هنا» before it; each person of the sheet by name, role and microphone; and the lines over the foot by themselves when they come.
- **Reduced motion:** the pill's dot does not pulse, the sheet comes without sliding, and the wheel is on the next ayah without rolling there. A finger still moves it and throws it, as every list on the phone; let go between two ayahs, it is on the nearer at once.
- **The screen stays lit while there is a recitation to follow** and the page is in front (the map's point 50; the owner, after the first real live, whose listener's phone dimmed while he read): also while the phone is trying to return to the live. In a break, once the live has ended, once the phone has stopped trying, and whenever the page is not in front, it dims as the phone is set to. The phone's own button turns it off all the same, and the sound goes on. It is the reader's and the reciter's own way of doing it (`ScreenAwake`).
- **What is read keeps its place.** The band and the words in it stand where they stood whatever the sound's line says, when the connection drops and returns, and while a line stands over the page: while the live is recited the sound's line stands in the place of the wheel's line of help, in one room for both that is always as tall as the tallest of them at that text size.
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
- **An ayah taller than the band** scrolls inside it first, and may be left anywhere in it; the finger then goes on to the next.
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
  - **The microphone** is not a listener's to be asked for: it is the reciter's page's.
- **A call, and another app's sound,** are what the voice library makes of them, as in the trials; nothing was added. *Not watched on a phone yet.*
- **`LiveSound`** is the one thing a live's pages ask of whatever plays a live: joining, leaving, this phone's microphone, and a state that says whether the phone may speak and whether its microphone is open. `VoiceLiveSound` answers it over the seam's `Voice` and `VoiceDoor`; `NoLiveSound` in a build with no voice. One for the app.

**Checked by**

- `VoiceLiveSoundTest`: each state and what brings it; a pass refused, failed, not taken once and twice; leaving while the pass is on its way and while the room is joined; one live after another; each way the voice server lets a phone go; the microphone; the turn among the sounds; a fault nothing caught.
- `LiveTurnTest` (`:core:domain`): the live, the recitation and the radio started over each other in every order, over the app's own two players.
- `LiveViewModelTest`: when the page joins, leaves and joins again; the sheet for the phone's network. `LiveScreenTest`: every line above with its button, also at 320 dp at the largest text.
- `LiveSoundJourneyTest`, in the real shell over the stand-in and a voice a test answers for: heard from ذِكر's card, the radio stopped, the app off the screen and back, Back; a failure mended; another sound started in a live and the live brought back; the live's end.
- Pictures of every line and of the sheet.
- On the Android emulator with the voice server of a Mac: [the trial's page](../../research/voice-server.md#a-live-heard-in-the-app-27-december-2026).

### The reciter's page (S2, S3, S3b, S4, S7)

Built 27 December 2026 (stage 5, the first whole slice of version 14 of [its map](../stage-5-map.md)), in `:feature:live`, over the seam's `Lives`, the rules' `Begin`, `StartBreak`, `Resume`, `End`, `MovePlace` and `ShowAyah` ([live-rules.md](../live-rules.md)) and the live's sound (above). What was decided where the documents are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **Who sees it.** Whoever may recite (a «قارئ», an owner) in their own live, **in a build that has a sound for a live**: no published build has one. In a build without it nothing of beginning is offered anywhere, and a page restored from the app's history says «لا صوت للبث في هذه النسخة».
- **The ways in** are on ذِكر ([dhikr.md](dhikr.md), "«بث جديد»"): «ابدأ» on his line once his live is about to begin; «التالي: فحص الصوت» after setting one for «الآن»; and «عُد إلى بثك» while his live runs, on his line and on its card.
- **The check (S2), «فحص قبل البث».** Under the title: the live's title, and what it recites («الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢»).
  - **«الميكروفون».** Not asked for yet: «يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.» (X2's words) and «اسمح», which opens the phone's question. Refused: «لا نستطيع فتح الميكروفون» and «افتح الإعدادات». Allowed: «مسموح به ، ويُفتح حين تبدأ.» and a check. **No level is drawn:** the voice gives none before a live, and a bar that does not follow a voice would say what is not so.
  - **«سماعة»:** «صوتك من ميكروفون الهاتف أو سماعة بسلك. سماعة البلوتوث صوتها كصوت المكالمة ، فلا نأخذ منها.» (ADR 0058).
  - **Not drawn:** «تتبّع الآية» and «جرّب» (the place is set by hand), «المشرفون» (nobody attends a live before it begins, and the seam says nothing of who will), and the line about the tracking's accuracy.
  - **«ابدأ البث»** is off until the microphone is allowed, with «لا يبدأ البث دون الميكروفون.» under it; then «يبدأ بالتلاوة. المحادثة مغلقة حتى تفتحها أنت.» On its way it says «جارٍ بدء البث». Failed, or with no answer in the rules' ten seconds, a line over it says so with the cause, and the same press tries again: one that had arrived is a way in. While the machine that carries the sound is not on (`VoiceNotThere`, [realtime.md](../realtime.md)): «تعذّر بدء البث ، الجهاز الذي يحمل صوت البث لا يعمل الآن. جرّب حين يعود.»
  - **Back** leaves the check at once. A live set for «الآن» then stands on his line, ready, until he begins it, takes it off, or an hour passes (the rules).
- **Reciting (S3).** The bar: the pill, the clock, how many listen, and the ⋯. The Mushaf page whole, as the reader draws it, under its own line; one line of words and the page bar; and the foot.
  - **The clock is the live's:** the time since it began, its breaks among it (the map's point 51). It does not go back when he returns.
  - **The page is laid out once, at one size, for the whole live** (mended 27 December 2026; [below](#the-page-that-never-moves)). It is as wide as the reader's page on the same phone, so its letters are the reader's, and its height comes from its width alone. It stands at the top of its room. What the room does not hold is scrolled to: on a phone of the owner's size all fifteen lines and the live's one line are in sight, and the page bar is just under them.
  - **The page** opens at the first page of what is recited, or at the place already set. A swipe turns it, and it turns by itself when the place moves to another page. It does not move his own place of reading. The recited ayah stands on its band; no word is marked in it.
  - **A press on an ayah (S3b)** opens its two acts: «أنا هنا» moves the place for everyone, «اعرضها» keeps the ayah for the next break («البقرة ١٥٣ تُعرض للمستمعين في الاستراحة القادمة.»). Over the page bar: «موضعك عند المستمعين: البقرة ١٥٢», or while nobody has set a place «اضغط آية ثم «أنا هنا» ليرى المستمعون موضعك.»
  - **The foot** has the one round button, «أوقف للاستراحة», and «الميكروفونات مغلقة أثناء التلاوة»; in the room of «يتبعك تلقائيًا», which is the tracking's, how his microphone is.
- **His microphone is open exactly while he recites and the voice server lets him speak.** The page opens it when both are so, and closes it in a break, at the end, and when he is no longer the reciter. One that something else closed (a call) is not opened behind his back.
  - **In a break it is closed, and the page says so.** The rules keep the reciter heard in a break (S5: "his microphone stays open"), because he speaks there with the room. The room is not built, so an open microphone in this form would send what he says at home to whoever listens. It comes back with S5.
- **Whenever he is not heard the foot says so at once,** in a line a screen reader says over anything else. While his sound is being joined, which mends by itself in seconds, the line takes the place of the foot's last line and the foot is no taller. Every other line comes over the page's lower edge, with its button; the page under it stays where it is:

  | What is so | The line | What he can do |
  |---|---|---|
  | the sound is being joined | «جارٍ وصل الصوت ، ولا يُسمع صوتك بعد.» | |
  | the voice server has not let him speak yet | «لم يُفتح لك الصوت بعد ، فلا يسمعك أحد.» | «أعد المحاولة» |
  | his connection, or the sound's, dropped and returns by itself | «انقطع الاتصال ، فلا يسمعك أحد. نعيد المحاولة.» | |
  | the phone does not allow the microphone | «لا يسمعك أحد. الهاتف لا يسمح بالميكروفون.» | «اسمح», or «افتح الإعدادات» |
  | something else closed the microphone | «أُغلق ميكروفونك ، فلا يسمعك أحد.» | «افتح الميكروفون» |
  | the phone may not reach the devices of its network | «لا يسمعك أحد. صوت البث يمر بجهاز على شبكة Wi-Fi هذه ، ويحتاج هاتفك إذنك ليصل إليه.» | «اسمح» |
  | his sound was taken by another phone of his, which entered the live after this one | «بثك مفتوح من هاتف آخر لك ، والصوت منه.» | «أكمل من هذا الهاتف» |
  | another sound began, or the room was closed | «توقّف صوت البث على هذا الهاتف ، فلا يسمعك أحد.» | «أعد المحاولة» |
  | it failed | «لا يسمعك أحد ، » and the cause's own line | «أعد المحاولة» |

- **It mends itself where it can.** A sound that failed, or that gives him no leave to speak, is asked for again by itself, three times and two seconds apart: his leave comes with his pass alone, so once it was taken while he was away only a new pass brings it back, and for about two seconds after the taking the voice server refuses that one too. A sound that failed is joined again when his connection returns and when the page comes back on screen, and so is a microphone whose leave was given in the phone's settings.
- **The break (S4), in its first form:** the pill, the shown ayah in an outline, «البقرة ١٥٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.» (or that none is shown), a press on an ayah that shows it at once, and the yellow play with «أكمل التلاوة». The three places (المصحف, الغرفة, الأسئلة) are not drawn: two of them are not built.
- **The end (S7)** opens from the ⋯, and from Back, which on air always asks and never ends or leaves by accident. «أنهِ البث؟», what is recited, «المدة», «المستمعون», «تراجع» and «أنهِ البث». The switch that keeps the chat and the row of questions are not drawn, and no chat is kept. After it: «انتهى البث» and how long it lasted.
- **His connection lost and back.** Within the rules' ten seconds nothing changed, and the page says «عدت إلى البث». Later the live is in a break: «عدت إلى البث ، وهو في استراحة. اضغط التشغيل لتكمل.» While it is gone the pill is grey and the button is off; the ⋯ then asks «تخرج من بثك؟» («لا اتصال الآن لننهيه. ينتظرك البث قليلًا ، ثم ينتهي وحده.»). A phone that stopped trying says «تعذّر الاتصال» with «أعد المحاولة» and «اخرج».
- **The page closed, or the app, is a reciter whose connection dropped** (the rules, proposed 17): the live waits for him, or ends by itself. «عُد إلى بثك» is the way back.
- **Everything else is said plainly:** a role taken while he recites («لم يعد لك دور يتلو في هذا البث»), another person's live, no role, no account, a live that ended while he was away and how.
- **What he presses is asked of the service, and the page shows its answer,** never the press. One that failed is said in a line with its cause.
- **The screen stays lit** while he is on air and the page is in front (the map's point 50, for the reciter).
- **Sizes.** The page is scrolled wherever it is taller than its room (a small phone, a phone on its side, large text), and never made smaller for it. From 150% the foot's words stand under its button. The bar over the page keeps the room of its longest words and of a count of four digits, so that a change of state moves nothing. In the 560 column on a wide screen.
- **Counted:** nothing: whoever holds a role is never counted, and the page has no `screen_name` (tracking plan, rule 6).
- **Not drawn, each for the piece that builds it:** the chat's chip and S3d; the questions' chip, S6 and S6b; the nudge (S3c); the room (S5); the word marked in the recited ayah (the map's point 47); S2's level, tracking and moderators.

#### The page that never moves

On the first live the owner held, 27 December 2026, "the quran pages where crumbled", all of them, and "fixed it self after moving and some time"; and again in the first seconds of the next two. The letters were the right ones. **The foot changed the page's height:** the line that nobody heard him, and its button, took 118 dp of the 529 the page had on his phone (384 by 832 dp), and the page was fitted to what was left, with letters of 50 pixels where the reader has 70 and wide gaps between the words. It lasted as long as the line: 85 seconds in the first live, while his phone had not been given leave to reach the voice server on his Wi-Fi, and three to four in every live after, while the sound was joined.

- **The page takes nothing from the foot, and the foot nothing from the page** (above). On the emulator with his phone's display, recorded from «ابدأ البث» to the open microphone: before, the page's frame ended at row 1629, and at 1763 four seconds later; now it ends at the same row in every frame.
- **Three more faults were found on the way,** in what the reader and this page share, and mended for both:
  - The frame of pages 1 and 2 was still drawn at its old size while the new one was made, and its bands ran over the words. Now the words stand on bare paper until their own frame is there.
  - A page could be laid out in Digital Khatt before the phone had said which font it has. Now a page is drawn only once that is known, and its paper waits until then ([reader.md](reader.md), "The page's letters").
  - After some thirty pages in one sitting the first pages' fonts had left the phone's cache, and a page turned back to was drawn in the phone's own font: letters of no verse. Found by reading, not seen by anyone.

**Checked by**

- `ReciterPageCheckTest`, in the page check ([quran.md](../../testing/quran.md#the-page-check)): twelve pages on four screens, at each text size, by every rule of the reader's page, their letters never smaller than the reader's; and a whole live walked through in one composition, 29 moments of it with every state of the foot, in which no word moves by a pixel at 100, 130 and 200%. The whole Mushaf on two screens with every version.
- `ReciteViewModelTest`, over the stand-in and its real rules, a sound the test answers for and a small Mushaf, with a second phone that listens: the check and beginning, by each of the nine causes and with no answer; every reason he is not heard; the place, the ayah shown and the break as a listener is sent them; a cut shorter and longer than ten seconds; the page closed and opened again; the end; a role taken; an owner.
- `ReciteScreenTest`, which lays the page out over the Mushaf's page 22 and reads it: each state's words, what each press asks, every line above with its act, what is not drawn, and the controls at 320 dp at the largest text.
- `LiveReciterJourneyTest`, in the real shell over the app's own Quran, the stand-in and a voice a test answers for: an owner sets a live for now, allows the microphone, begins, says where he is, shows an ayah, pauses, goes on, loses his microphone and opens it, and ends it, while a second person listens; a «قارئ» begins the live he had set, and returns to it after the app was closed; a build with no voice offers none of it.
- `LivePortionTest` (`:core:domain`): what a hizb, a juz, a surah and a range are in the Mushaf.
- Pictures on Android of every state in light and dark at 100, 130 and 200%; the frames the board draws also at 320 dp, on a phone on its side and on a tablet.
- A scripted drive for a developer's build, `tooling/flows/live-recite.yaml`: run whole on the emulator, 27 December 2026.
