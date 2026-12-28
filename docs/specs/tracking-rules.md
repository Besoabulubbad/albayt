# The tracking's rules

What a listener is shown of the place in the Quran during a recitation, and why: the rules as `:core:tracking` builds them, in the form a person can read. They turn what a listening engine reports, the mode, the range and what a person does into the ayah and the word on the wheel, and into what its head says. They have no sound, no engine, no screen, no network and no clock of their own.

**Where this comes from.** The brief, 7.3, 7.7, 7.10 and 7.11; the board's L3h, M1, M3, M3b, M4, S2 and S3b with their captions; [ADR 0036](../adr/0036-design-v10-final.md) ("tracking by hand is built first"); [testing/verse-tracking.md](../testing/verse-tracking.md), whose layer 2 is this page's test plan; [the live's rules](live-rules.md), whose words (an ayah, a portion, a moment) these rules speak. Where those are silent the code takes a reading, and every one of them is marked **decided** here and gathered in [the last part](#decided-where-the-documents-were-silent). Each is engineering's, built so that the rules are whole, and the owner's to change. None of them is his.

**Not here.** The engine itself (Tilawa, where it listens, its file, its upgrade): the first trial's, and version 17 of [the map of stage 5](stage-5-map.md). Any screen. Who may act: the live's rules. Whether the engine's words are our words: layer 1 of the testing page.

**The one promise.** Listeners never see a guessed verse. The place they are shown is only ever a place the engine locked on and these rules took, or an ayah a person set. Everything else on this page follows from it.

## How the rules are asked

One function: the tracking of a live, an event and the Quran's own counts give either the tracking as it is next with what must be told to whom, or a refusal that says why (`TrackingState.decide(event, quran)`). Beginning it is another (`startTracking`).

- **An event** is a report of the engine, the engine saying it began to listen, a person's act, the live going into تلاوة or out of it, or time passing.
- **Every event carries the service's moment.** The rules have no clock, and the passing of time is an event like any other, as in the live's rules. A moment earlier than the tracking's own is read as its own: time never goes back.
- **The Quran's counts are handed in** (`QuranShape`): how many ayahs a surah has, how many words an ayah has, and where each hizb begins and ends. The rules hold none of the Quran's data and no verse is typed anywhere in them. From the counts they know whether a place exists, which ayah comes next, what a portion holds and how many words lie between two places.
- **A refused event changes nothing.** The answer carries only what the time of the event had already brought.
- **What is told** goes to everyone in the live (what the wheel shows), to those who run it (what only they are offered), or to the engine (where to resume from). It is worked out from the change itself, so nothing is told twice.

## What a listener is shown

A place, and what the wheel's head says of it (`ListenerSees`). The type has no field for a candidate or for anything the engine only heard.

**The place** is an ayah, and the word in it when a lock gave one. A person sets an ayah and no word: by hand there is no word (**decided**, as the map's point 47 proposed). Until a lock is taken or a person sets one there is no place at all (a reciter sets the first as he begins: the ayah his check named to him, [live-rules.md](live-rules.md), "The place, the questions and the nudge"); what the wheel draws then is the screen's.

**The head** (7.11's `trackState`):

| The head | The board's words | When |
|---|---|---|
| Finding | «يستمع ليجد الموضع» | The engine is listened to and has said nothing sure yet: at the start, after a break, when the mode comes back from يدوي, when the engine begins again, and when it reports that it is acquiring; also when it reports that it is lost before it has named any place since it last began |
| Following | «يتبع القارئ» | The last thing that happened is a lock the rules took, or a person's act |
| Unsure | «نتأكد من الموضع» | The engine said something the rules did not take: an ambiguous report, or a lock that was not proven, was outside the range, or was not in the Quran. The place is where it was last sure |
| Stopped | «التتبّع متوقف ، آخر آية» | The engine reports that it lost the place it had named, or has said nothing for too long |
| By hand | Not drawn (the map's point 47) | The mode is يدوي. What the head says then is the screen's |

In a break the wheel is not drawn; the place is held where the recitation left it (the live's rules).

## The mode and the range

**Three modes** (M3):

| Mode | What it does |
|---|---|
| مقفل | The engine is followed only inside the range. A live starts in it once the automatic mode is switched on |
| مفتوح | The engine is followed anywhere in the Quran |
| يدوي | A person moves the place. The engine changes nothing: its reports are refused, and nothing of them is kept |

**The automatic mode is switched on by its numbers.** A live whose tracking was begun with no numbers is in يدوي and stays so: مقفل and مفتوح are refused ("not switched on"), and nothing an engine says changes anything (**decided**; this is the switch that version 17 says "stays off"). See [the numbers](#the-numbers).

**The range** (M4) is a hizb, a juz, a surah, from ayah to ayah, or open: the live's own portion as the live's rules name it (`Portion`), or one a moderator chose. Which ayahs it holds comes from the Quran's counts; a juz is two hizbs. A range that names nothing in the Quran, or runs backwards, is refused. With the range open, مقفل follows anywhere.

**M4's switch,** «نبّهني إذا سُمعت آية من خارجه», is part of the range's choice and starts on (the brief: "do not move; tell the moderator in one line").

## What the engine says

The engine reports one of four states, with the places it names: surah, ayah, word and a confidence, as numbers.

| It reports | The place | The head | Those who run the live |
|---|---|---|---|
| Acquiring | Does not move | Finding | |
| Locked | Moves only if the lock is taken, below | Following if taken; Unsure if not | The line about the range, below |
| Ambiguous | Does not move | Unsure | Are offered the places it named |
| Lost | Does not move | Stopped; Finding while it has named no place since it last began | Are offered «ضعها يدويًا» while the head is Stopped |

**An engine that has just begun has nothing to lose.** After a person puts the ayah it begins again, in the middle of what he recites, and may call itself lost before it has found him. Seen on 28 December 2026 in the app: the listeners read for a third of a second, right after his press, that the tracking had stopped. To name a place is to lock on one, or to offer one among several, that is in the Quran.

### A lock, and when it is taken

A lock is the one event that can move the place. The place it names is the one the engine is surest of (**decided**). It is taken when all of this holds:

1. **It is a word of the Quran.** The ayah exists and the word is one of its words, by the counts. A place that is not is never shown and never offered.
2. **In مقفل, it is inside the range.** A lock outside the range never moves the wheel.
3. **It is proven,** by its confidence as this says, or by the words it follows ("A run of words", below). A lock that follows on from the shown place, a few words ahead or a word or two behind, needs only its own confidence. Anything else is a jump, and a jump needs more: a higher confidence, and as many locks in a row that agree on it as the numbers say, each on a later word than the one before. The first place of a live is a jump (**decided**): there is nothing for it to follow on from.

**A new ayah may ask for more than the next word** (27 December 2026, from [the first trial](../research/verse-tracking.md)). The first sound after an ayah's end is often taken by the engine for the next ayah's first word, however sure it says it is, also when the reciter stopped to talk, went back or went elsewhere. So the numbers can ask for more than one lock in a row before the wheel leaves the shown ayah for one that follows on. **A word said again is no second lock** (28 December 2026): the engine often reports the same word twice, a guess too, and it is the second *word* that a guess does not live to. This is in the app's own rules, and no build of the app uses them yet, so nothing changes on any phone. While it waits, the wheel stays and the head says nothing of it: an ayah that is beginning is no doubt. Such a waiting lock is no half of a jump, which needs a jump's confidence in each of its locks. The numbers ask for one lock unless they are given two: **whether they are is ADR [0060](../adr/0060-the-recitation-followed-by-tilawa-on-the-mac.md)'s.**

After a person put the place, every word of that ayah follows on from it, and so does the start of the next: the engine resumes from where the person said.

A lock that is not taken changes only the head, to Unsure. A jump that is half proven is remembered until the next report; any report that does not agree with it breaks the row.

### A run of words

*28 December 2026. In the app's own rules, and **off**: it did not pass its second round ([what came of it](../research/verse-tracking.md#a-run-of-words)). The numbers ask for it or leave it out, and only `server/follow.sh --run` asks.*

How sure the engine is of a word says **how well the sound fitted**, and not how likely the place is ([what the engine's confidence is](../research/verse-tracking.md#a-run-of-words)). A voice that is fast, or that speaks rather than recites, fits badly also where every word is named rightly. By the rule above such a voice is hardly followed at all. But that the engine names one word after another, and that they read on in the Quran's own order, is evidence too, and of another kind. So it is a rule of its own beside the one above, and **no confidence is raised or made up for it**: what those who run the live are shown stays what the engine said.

**A run** is the words the engine locks on one after another that read on.

| The next lock is | The run |
|---|---|
| A later word, within the words that follow on, also in the next ayah | Goes on, and has one word more. Words or an ayah left out on the way count for nothing |
| The same word again | Is as it was: the same word is the same evidence, however often it is said. If it was heard badly the first time and well now, it counts now |
| A word or a few back, within the words behind that follow on | Is as it was. The engine says such a word between two others, and a reciter says it again |
| A word the engine is less sure of than the run's least | Goes on through it, without counting it. Ordinary talk sounds like this to the engine: words that follow one another and do not fit |
| Anywhere else | Is over, and another begins with this word |
| No word: "acquiring", "ambiguous", "lost", or a place that is not in the Quran | Is as it was. The engine says that it is lost in the middle of an ayah it is following well |

A person's act, a break, a new beginning of the engine and a change of the mode or the range end it, as they end everything else that was half proven.

**A lock is proven by its run** when it is the run's furthest word, is itself no less sure than the run's least, and:

1. **enough of the run's words are of its own ayah,** or all of that ayah's when it is shorter, and never fewer than two. The words before it do not count for this: that he recited the last ayah well does not say that he went on to the next, and the first sound after an ayah's end is so often taken for the next one's first word;
2. **it came to words that are read the same elsewhere from words that are not.** Many places of the Quran share several words in a row, and while he says those the engine may be in the wrong one of the two. The verse data says for each word how many words in a row, up to and with it, are read the same at another place. The run's words that come right after one another up to the lock, with none left out and none heard badly, must be more than that. A refrain of الرحمن said a second time is the case: the engine names a word or none of the ayah after it, and then the next refrain;
3. **and, where it does not follow on from the shown place, the whole run is longer than what is read the same,** by as many words as the numbers say.

- **An ayah of one word** is never proven by its run, as it is never proven by two sure words.
- **What reads the same** is worked out once from the Mushaf's words, by their letters without marks, hamzas and alefs. Two that differ only by those count as the same, so a run can only be asked for more by it, never for less.
- **The range still holds.** A run that leads outside it moves nothing.

### An ayah heard from outside the range

In مقفل, when a lock is outside the range:

- The wheel stays, and listeners are told it is not sure.
- Those who run the live are told once, in one line: «سمعنا آية من خارج النطاق», the ayah, and the ayah the wheel stayed on. They are offered «اذهب إليها».
- **Once** means once for each time it is heard (**decided**): the locks on its next words tell nobody again; another ayah outside the range is another line.
- The offer goes when a lock inside the range is taken (the recitation is back), when a person puts the place anywhere, when the mode or the range changes, when the engine begins again, or when the break begins.
- **With the switch off** nothing is kept and nobody who runs the live is told. Listeners are still told the wheel is not sure (**decided**): the switch is about the line, and the wheel does not claim to follow what it is not following.
- A lock on the very ayah the wheel is on, which a person put outside the range, tells nobody: it is not news (**decided**).

### Two places that both fit

An ambiguous report names the places the engine cannot tell apart.

- **Listeners are shown neither.** The wheel holds the last sure ayah and says «نتأكد من الموضع».
- **Those who run the live are offered them** (M3b's «موضعان محتملان»), each marked inside or outside the range, the ones inside first.
- **The one inside the range is marked as taken** («اخترنا التي في النطاق») when it is the only one inside. It is the rules' choice for the moderator's eye; the wheel moves to it when the engine locks on it, "at the next word" (**decided**; see [point 1 below](#decided-where-the-documents-were-silent) for the other reading).
- A person may choose either («اختر»). That is a person's act, below.
- The offer goes with the next report that is not ambiguous.

### The engine goes quiet

When the engine should be listening and nothing has come from it for as long as the numbers say, the head says Stopped and those who run the live are offered «ضعها يدويًا» (**decided**; layers 4 and 5 of the testing page say "listeners see the wheel holding"). Its next report ends it. A person's act gives it the same time again. In يدوي and in a break nothing is expected of it.

### Twice, late, out of order

- **A report carries two numbers.** The count of resumes the engine had been told when it heard this, and its own count of reports since that resume, from 0 with none left out.
- **A report from before the last resume is dropped.** A person's correction came after it, and it can never undo the correction, however late it arrives.
- **Reports are taken in the engine's own order, each once.** One that arrives before an earlier one waits for it. The numbers say how many may wait; when more arrive, the missing one is given up, and those that waited are taken in order. One whose number is passed (taken already, or given up) is dropped.
- **So any order of arrival gives what the same reports give in order,** as long as none is later than the reports that may wait. At every moment, what was taken is exactly what the reports up to there give in order.
- **With no report allowed to wait,** each is taken as it arrives and a late one is dropped. The result is then that of the reports that were not late, in order.
- A report that waited is taken when the one before it arrives, so the place can move at that moment. It is still a lock that moves it.

## What a person does

A person's act always wins: the place is where the person said, with no word, the head says Following, and the engine is told where to resume from. It is not held to the range, in any mode (**decided**): a moderator follows a reciter who went past his portion.

| Act | From the design | What it does |
|---|---|---|
| The next ayah | «التالية» (M1) | The ayah after the one the person saw, into the next surah at a surah's end |
| The previous ayah | «السابقة» (M1) | The ayah before the one the person saw |
| Go to an ayah | «اذهب إلى: اكتب سورة وآية», and the wheel dragged in يدوي (M3) | That ayah |
| «أنا هنا» | The reciter's tap on an ayah of his page (S3b) | That ayah |
| Choose a candidate | «اختر» (M3b) | That ayah, when it is one of those offered |
| Go to the ayah heard | «اذهب إليها» (M3b) | That ayah, when it is the one offered |
| Put it by hand | «ضعها يدويًا» (M3b) | That ayah |
| Set the mode | M3's three segments | Below |
| Set the range | M4's «احفظ» | The range and the switch, at once. The place stays where it is, also when the new range does not hold it |

- **The next and the previous ayah name the ayah the person saw** (**decided**). If a lock moved the wheel there first, the press asks for what is so already, and the wheel is not pushed one ayah too far.
- **Every press has a mark its phone made.** A press whose mark was taken is refused as "already so", however late it arrives again.
- **Asking for what is so already changes nothing:** the same ayah put again while the engine has said nothing since, the mode that is on, the range that is set.
- **In a break the place is held:** an act that puts the place is refused ("not reciting"), as the live's rules refuse it. The mode and the range can be changed in a break.
- **After a correction outside the range, مقفل is still مقفل** (**decided**): what the engine hears there next is outside the range still, and moves nothing. The moderator has مفتوح one tap away, and the range.

**Changing the mode:**

- **To يدوي:** the ayah stays and its word goes; whatever the engine had only heard is forgotten.
- **From يدوي:** the engine is told the ayah to resume from, and the head says Finding until it speaks.
- **Between مقفل and مفتوح:** the place stays and the engine goes on; a jump half proven, and an ayah heard outside the range, are forgotten.

### A person's word holds until the engine has agreed once

*Built 28 December 2026: request 2 of [the plan](../research/verse-tracking.md#in-five-requests).*

Until then a person's act won, and the next jump the engine proved took the place away again. A reciter who said «أنا هنا» because the engine took him to a like ayah would have seen the wheel go back there four words later. So:

**From a person's act the place is held: no jump takes it, however sure, until the engine has agreed with the person once.** It has agreed when a lock is taken that goes on from the ayah the person named:

1. **A word of that ayah,** or the start of the next, by the ordinary rules of what follows on.
2. **Or an ayah he can have read on to since then.** An engine that has just begun again may need some ayahs before it is sure, and he does not wait for it. A jump forward, proven as every jump is, agrees when the words between the named ayah and the lock are no more than a person reads in the time since the act. Without this the wheel would stay behind for good while he recites on.

From then on the engine is followed as always, and a jump needs what a jump needs.

| While the place is held, the engine locks | The wheel | The head | Those who run the live |
|---|---|---|---|
| On what goes on from the ayah | Goes there, and is held no more | Following | |
| Elsewhere inside the range, not yet proven | Stays | Unsure | |
| Elsewhere inside the range, proven as a jump is | Stays | Unsure | Are offered the ayah heard, once, as one from outside the range is |
| Outside the range | Stays | Unsure | The line about the range, as always |

- **The offer** is the ayah heard, with «اذهب إليها». To take it is a person's act, and is held in its turn. It goes when the engine agrees, when a person puts the place, when the range or the mode changes, and when the break begins. Until request 3 brings it to a moderator's phone, it stands in the Mac's window.
- **The first place of a live is not held.** His page names the ayah where his portion begins as he presses «ابدأ البث» ([live-rules.md](live-rules.md), "The place, the questions and the nudge"). It is where he means to begin and no correction of anything, so a proven jump may leave it. The same holds for a place the program finds in a live it came into late.
- **Only a person's next act ends it otherwise.** Time does not: a wheel that is held while he recites elsewhere says that it is not sure, and never that it follows.
- **In مفتوح it is the same,** and in يدوي the engine moves nothing anyway.

*To be shown before it is kept:* over the trial's recordings, with a person's act put in at drawn moments, how long the engine takes to agree, how often it never does, and that no jump takes a held place. The words read in a second are set from the same recordings.

## The recitation and the break

The tracking is told when the live goes into تلاوة and out of it (the service raises it from the live's own state).

- **It begins with the live,** in تلاوة, with no place.
- **In a break** the engine is not listened to: its reports are refused, nothing of them is kept, and it is never "quiet". The place is held.
- **When the recitation returns** the engine is told where to resume from, what it heard before counts for nothing, and the head says Finding until it speaks (**decided**).

## The engine, as these rules see it

The engine is a later piece. Here it is an interface of events, and this is all of it:

- **It sends** a report (its state, the places it names, and the two numbers above), and a word that it began to listen, or began again after it stopped, with a mark so that the word arrives once.
- **It is told** where to resume from: a count, and the ayah (none, before there is a place). From then it says that count in every report and counts its reports from 0 again. It is told while it is listened to: at the start, after every person's act that puts the place, when the recitation returns, when the mode comes back from يدوي, and when it says it began again. In يدوي and in a break it is told nothing, and is told on the way back.
- Whether it can truly be moved to an ayah is the first trial's to find out. If it cannot, it only repeats the count, and the rules judge what it says next as they judge anything.

## What those who run the live are shown

Beside what every listener is shown (`RunnerSees`): the mode, the range with its ayahs, the switch, whether the automatic modes can be chosen, the candidates while the head is Unsure, the ayah heard outside the range while the mode is مقفل, whether the place is lost, and the confidence of the lock being followed (what M3's «ثقة عالية» is read from; where "high" begins is the trial's).

## Who may

**Not these rules'.** The live's rules say who runs a live and when the place may be moved: its reciter and its moderators, while reciting ([live-rules.md](live-rules.md), "The place, the questions and the nudge"). An act reaches the tracking only after the live said yes, and the tracking then judges the act itself. These rules keep no record of who acted, so there is nothing of it to send to anyone.

The live's rules have a request for moving the place and none yet for the mode or the range. That is for the piece that joins the two (see [what is left](#left-for-the-pieces-that-follow)).

## What is refused

| Reason | When |
|---|---|
| By hand | A report or a start of the engine, in يدوي or with the automatic mode not switched on |
| Not switched on | مقفل or مفتوح asked for, with no numbers |
| Not reciting | A report, a start, or an act that puts the place, in a break |
| Before the resume | A report the engine heard before it was last told where to resume from |
| No such resume | A report that names a resume the engine was never told of |
| Heard or passed | A report whose number was taken, is waiting, or was given up waiting for |
| No such place | An ayah that is not in the Quran; no ayah before the first or after the last; a range that names nothing in it |
| Not offered | A candidate that was not offered; an ayah that was not the one heard outside the range |
| Already so | A press or a start arriving twice; asking for what is |

## The numbers

Each is a field of one value (`TrackingNumbers`), as in the live's rules. **None of them has a value in the code, and none is measured.** "The thresholds are set from the replays, not guessed", and the replays are the first trial's, which has [its result](../research/verse-tracking.md) and waits for ADR 0060. Whoever switches the automatic mode on hands them in from that trial's result; the tests hand in their own, which are the tests' and nothing else's. No value in this repository is to be read as a proposal for the app.

| Number | What it is |
|---|---|
| Words ahead that follow on | A lock this many words ahead of the shown place, or fewer, follows on. More is a jump |
| Words behind that follow on | The same, behind: a word said again |
| Confidence to follow on | The least confidence at which a lock that follows on is taken |
| Confidence of a jump | The least confidence at which a lock that is a jump counts |
| Locks of a jump | How many locks in a row, each on a later word, must agree on a jump |
| Locks of a new ayah | How many locks in a row, each on a later word, must agree before the wheel leaves the shown ayah for one that follows on from it. One, unless it is given: the next ayah is then taken as the next word is |
| Confidence of a new ayah | The least confidence of each of those locks |
| A run: the least confidence | A word the engine is less sure of than this counts for nothing in a run. More than none: at none the sound does not fit at all |
| A run: words of the ayah | How many words of its own an ayah needs in the run; all of a shorter one; never fewer than two |
| A run: more than elsewhere | Where the lock does not follow on: how many words longer the run must be than what is read the same at another place. More than the words of the ayah |
| Words read on in a second | How far he can have come since a person's act, for a jump that agrees with it. Three is where the replays begin |
| Quiet after | With no word from the engine for this long, the tracking is stopped |
| Reports that may wait | How many reports may wait for one that was sent before them |

The numbers refuse to be made unless a jump needs more than the next word: a higher confidence, or more than one lock. The three of a run are given together or not at all; without them only sure words move the wheel. They refuse to be made unless a place elsewhere needs a longer run than the next ayah.

**Their shape is these rules' proposal too** (**decided**): that near is counted in words, and that a jump is proven by confidence and by locks that agree. The trial keeps it or changes it. What the trial cannot change without a decision is what the shape protects: a far jump needs more evidence than the next word.

## How it is tested

Layer 2 of [testing/verse-tracking.md](../testing/verse-tracking.md), which names the test for each of its lines. In short:

- **Each rule on its own:** 76 named cases over a small Quran made of counts, 24 of them the run's, and what reads the same over words made up for the test.
- **The promises, after every event of every sequence of a small case:** 512,000 sequences of three events (forty kinds of event, from eight starts: each mode, cold and with a place, in the recitation and in a break, and with a run's numbers).
- **The same promises through generated sequences:** 300 sequences of 200 events, each over a generated Quran with generated numbers, half of them with a run's, with time, breaks, late and repeated reports and repeated presses in them. The test counts each run for itself, from everything the engine was heard to say, and holds the rules to its own count.
- **Order:** every row of four reports of eight kinds, in every one of its 24 orders of arrival, with repeats, gives exactly what it gives in order (294,912 arrivals); and through 300 shuffled streams, at every moment what was taken is what the reports up to there give in order.
- **The Quran's own counts,** read from the bundled verse data on Android: all 6,236 ayahs and the sixty hizbs. Every word of the Quran is shown when it is locked on, and a word past an ayah's end never is; the next ayah walks the whole Quran and the previous one walks it back; locked to each hizb in turn, the wheel never leaves it. What reads the same at another place is worked out for every word a second time, in another way, and the two agree.
- The common tests run on the JVM, on Node and on Android.

## Decided where the documents were silent

Each is built and tested as written, and is the owner's to change. They are also listed in [design-requests.md](../design-requests.md), "Decided, not asked".

1. **Of two candidates, the one inside the range is marked for the moderator, and the wheel waits for the lock.** The testing page says both that an ambiguous report never moves the place and that "the one inside the range is taken"; the brief says "hold the last sure ayah, candidates go to the moderator" and "take the one inside the range"; M3b says «اخترنا التي في النطاق ، وتتضح عند الكلمة التالية». This reading keeps "listeners never see a guess" whole. **The other reading,** for the owner: in مقفل the wheel moves at once to the candidate inside the range. It follows sooner by a word or two, and it shows a wrong ayah whenever the reciter truly went outside his range. The replays can put a number on each.
2. **A person sets an ayah and no word,** and a word is only ever from a lock (the map's point 47, as proposed there).
3. **يدوي has its own value for the head.** Its words are the screen's (point 47).
4. **A person's act is not held to the range,** in any mode, and after it مقفل is still مقفل.
5. **«التالية» and «السابقة» name the ayah the person saw,** and every press has a mark.
6. **A lock that is not taken says «نتأكد من الموضع»,** also with M4's switch off: the switch withholds the moderator's line and nothing else.
7. **"Once" is once for each time an ayah is heard** from outside the range, and when the offer of it goes.
8. **A lock on the ayah a person put the wheel on, outside the range, tells nobody.**
9. **The first place of a live is a jump.**
10. **The shape of a jump's evidence,** and that near is counted in words.
11. **No numbers, no automatic mode.**
12. **An engine that says nothing is stopped,** after a time that is one of the numbers.
13. **The engine's reports carry the resume they were heard under and their own count,** wait for one that is missing, and are dropped when their resume or their number is passed. This is what "twice, late or out of order give the same result as in order" is built as.
14. **In a break the engine is not listened to,** and on the return the head says «يستمع ليجد الموضع» until it speaks.
15. **After a person's act the head says «يتبع القارئ»:** the place is where a person said.
16. **A lock is the place the engine is surest of;** a confidence that is not a number names nothing.
17. **Going to يدوي takes the word away,** and coming back tells the engine the ayah.
18. **The range can be changed in a break, and the place stays** when a new range does not hold it.
19. **M4's switch starts on.**
20. **A word is counted as the app draws it:** the Mushaf's words, without the mark at an ayah's end. That the engine's word numbers are these is layer 1's proof, not this page's.
21. **The module is built for the JVM and for Node beside the phones, and names `:core:live`** for an ayah, a portion and a moment ([modules.md](../architecture/modules.md)). Where the rules will be believed follows where the engine listens, which is the trial's; neither door is closed.
22. **Words that read on prove a place though none of them is sure,** as a rule beside the one of sure words and not in its place; no confidence is raised for it (28 December 2026). Whether the numbers ask for it goes to the owner with ADR 0060, with what it shows and what it gets wrong beside each other.
23. **"Lost" in the middle does not end a run,** nor does any other report that names no place. The head still says it.
24. **What reads the same elsewhere counts the whole Quran,** also when the live is held to a range that has only one of the two places. It asks for more there than it must.
25. **A person's word holds until the engine has agreed once** (28 December 2026): what counts as agreeing, that the first place of a live is not held, and that time alone never ends it.
26. **"Lost" before the engine has named a place is "finding"** (28 December 2026): a person who puts the ayah must not read that the tracking stopped.

## Left for the pieces that follow

**For the engine (trial 1, then version 17):**

- Every number, from the replays. Until then there is no automatic mode.
- The seam over the listening library, where the trial puts it: it turns the library's events into these reports, with the two numbers, and takes "resume from". Whether the library can be moved to an ayah.
- Layer 1: that the engine's word 3 of an ayah is our word 3. These rules trust the counts they are handed.
- S2's rows (the file, «جرّب: اقرأ أي آية»): what the engine says before a live begins is not the tracking of a live.
- The Quran's counts where the rules are believed. On a phone they are read from the verse data; in a function they are a table made from it.

**For the piece that joins the tracking to the live:**

- The live's rules need a way to take a place the tracking locked on (today only a person's request moves the live's place), and a request for the tracking's mode and range, so that one place says who may. `:core:live` was not changed here.
- What a phone is sent of a live must gain the word and the head beside the ayah.
- The live's rules raising "into تلاوة" and "out of it" to the tracking, and time.

**For the screens:**

- The wheel's head in each of the five states, and what it says in يدوي; the wheel with no place yet (the map's point 47).
- M1's chip, M3, M3b's three cards and M4 over `RunnerSees`; the reciter's «أنا هنا» (S3b); «ثقة عالية» from the confidence.
- The binding of the Quran's counts from `:core:quran`, which today only the test has.
