# Testing automatic verse tracking

In a live, the app listens to the reciter and shows every listener the ayah and the word being recited (brief 7.3, 7.10). The listening is done by the Tilawa library, once for each live; our code decides what listeners see. This page says how we know it can be trusted, and when the automatic mode may be switched on.

It applies to the tracking module, the reciter's and moderator's tracking screens, and every upgrade of Tilawa or its model. It adds to [the testing strategy](README.md).

## The promise we test

1. **Listeners never see a guess.** When the place is unsure, the wheel holds the last sure ayah and says so.
2. **A wrong ayah is the worst failure.** Holding is acceptable; showing another ayah is not.
3. **The sound never depends on tracking.** If tracking fails, the live goes on and tracking is moved by hand.
4. **The reciter's voice goes nowhere but the live itself.** No sound, report or usage count is sent to the library's authors or to anyone else. Listeners receive only the result: surah, ayah, word and state.

## What we know before testing

From Tilawa's own documents (version 2.5.1):

- It reports a state (`acquiring`, `locked`, `ambiguous`, `lost`) and candidate places with a confidence, as numbers: surah, ayah, word. It returns no text.
- Its words are those of the Tanzil Uthmani text, Hafs only.
- It was measured on an emulator and a simulator, **not on phones.**
- **Not evaluated by its authors:** fast recitation (حدر), children's voices. Noise, echo and distance lower its accuracy.
- A short ayah that repeats (a refrain, or opening letters shared by several surahs) cannot be placed from its own words.
- It sends usage counts unless told not to, and downloads its model (about 33 MB) from its authors' site on first use.

So nothing here is assumed. Each point below is measured by us.

## Where it listens

Tracking runs once for each live, and never on listeners' devices: they would each need the model, spend their battery, and could disagree about the place. Two places remain, and the stage-5 trial chooses between them with numbers:

| | On the reciter's device | On the server |
|---|---|---|
| The sound it hears | Straight from the microphone, the cleanest | After the voice server's compression and any lost packets |
| The build it runs | The phone libraries, marked experimental and not yet measured on phones | The library's first and most tested form |
| Cost | The reciter's phone also sends voice and draws the page; about 38 MB more in everyone's app | One small process for the one live; nothing added to the app |
| Reciter on a phone, an iPhone or a desktop | Three different integrations | One |
| Upgrades and measurement | With an app release, on many kinds of phones | In one place, on the same build the replays use |

Our rules and every layer below are the same in both cases; only layer 4 differs.

## The layers

| # | Layer | What it proves | Where | When |
|---|---|---|---|---|
| 1 | Word alignment proof | Tilawa's word 3 of an ayah is our word 3, for all 6,236 ayahs | Host test over Tilawa's reference file and our verse data | Every Tilawa or Quran-data change |
| 2 | Tracking rules | What listeners see follows the promise under every sequence of engine events | Unit and property tests of our rules, no audio | Every PR |
| 3 | Replays | Accuracy on real recitation, scored against known truth | Recorded audio pushed through the real engine, scored by `tooling/tracking-check` | Every Tilawa change, every rules change, before release |
| 4 | Where it runs | It gives the same result as the replay, in real time, for a whole live | On the server: recordings sent through the voice server. On the phone: timed runs on real devices | Every Tilawa change; before release |
| 5 | End to end | The mark on a listener's screen matches the sound they hear | Two devices and the server, with a known recording as the reciter | Every change to the live's sync; before release |
| 6 | Rehearsals | It holds in a real live with a real reciter | Test lives, counting corrections by hand | Before the automatic mode is switched on; before release |

### 1. Word alignment proof

Tilawa answers in word numbers, and we draw the word from our own text. One word split differently shifts every mark after it.

- Compare, ayah by ayah, the count and the letters of the words in Tilawa's reference with ours.
- Every difference is either fixed in a mapping table that the test reads, or fails the build.
- The reference is pinned by its checksum. A new reference fails the test until the proof is run again.
- The basmala, the opening letters (حروف مقطعة) and the ayahs of sajda are named cases in the test.

### 2. Tracking rules

Our rules turn engine events, the mode (مقفل, مفتوح, يدوي), the range and the moderator's actions into what listeners see. They are pure code with no clock, no audio and no network, so they can be tested exhaustively.

Rules that must hold for every sequence of inputs (property tests with generated sequences, plus named cases):

- The shown place changes only on a `locked` event, or by a person's action.
- In `acquiring`, `ambiguous` and `lost` the shown place does not move.
- In مقفل, a lock outside the range never moves the wheel. It produces one line for the moderator, once.
- In يدوي, engine events change nothing.
- The shown word always exists in the shown ayah.
- A far jump needs more evidence than the next word: the thresholds are set from the replays, not guessed.
- Words that read on are proof only as many as the numbers ask, each of them locked on, each a later word than the one before, and enough of them of the ayah itself; where words are read the same at another place, only when he came to them from words that are not; and a place elsewhere only when they are more than read the same by as many as the numbers ask.
- Two candidates that both fit: the one inside the range is taken, the other is offered to the moderator only.
- Events that arrive twice, late or out of order give the same result as events in order.
- A moderator's or reciter's correction («أنا هنا», «السابقة», «التالية») always wins, and the engine resumes from it.

**Built** (27 December 2026): the rules are `:core:tracking`, written out in [tracking-rules.md](../specs/tracking-rules.md), with the engine as an interface of events and no engine behind it yet. Each line above is held twice: by a property of `TrackingPromisesTest`, checked after every event of every sequence, and by named cases of `TrackingRulesTest` and, for a run of words, `RunRulesTest`. The sequences are every sequence of three events a small case can produce (512,000, from eight starts) and 300 generated sequences of 200 events over generated Qurans with generated numbers. `RealQuranTrackingTest` holds the same over the Quran's own counts, read from the verse data. They run on the JVM, on Node and on Android.

| The line | The property, after every event | Named cases |
|---|---|---|
| The place changes only on a lock, or by a person's act | `checkThePlace`, `checkALockMovedIt` | "a lock inside the range is shown with its word and the head follows" |
| In `acquiring`, `ambiguous` and `lost` it does not move | The same two | "acquiring ambiguous and lost each say so and never move the place"; "an engine that began and named no place yet is finding it and has not lost it" |
| In مقفل a lock outside the range never moves the wheel; one line, once | `checkALockMovedIt` (the wheel never leaves the range), `checkWhoIsTold` (the line, once, to those who run the live only) | "in locked a lock outside the range never moves the wheel and tells those who run it once"; over the real Quran, "locked to each hizb in turn the wheel never leaves it" |
| In يدوي, engine events change nothing | `checkByHand` | "by hand the engine changes nothing and the word goes"; "with no numbers nothing an engine says ever changes anything" |
| The shown word exists in the shown ayah | `checkWhatIsShown` | "a place that is not in the Quran is never shown"; over the real Quran, "every word of the Quran is shown when it is locked on and a word past an ayah's end never is" |
| A far jump needs more evidence than the next word | `checkTheEvidence` | "the next words are taken at the lower bar and a jump is not"; "a jump is taken when enough locks in a row agree on it"; "the numbers refuse a jump that needs no more than the next word" |
| A run of words is proof by its count alone | `checkTheRun`: the run is counted a second time by the test, from every lock since the engine last began, a place that no sure words prove is taken only when that count allows it, and one that it proves is never held back | `RunRulesTest`, 24 of them, among them "the next ayah comes when enough of its own words are named though none is sure", "ordinary talk goes on from word to word and proves nothing", "a refrain said again is not taken for the next one" and "where two places read alike the wheel waits until they no longer do"; over the real Quran, "what reads the same elsewhere is what another count of it gives", "the whole Quran said unsurely is followed ayah by ayah but for those of one word" and "an engine in the wrong one of two places that read alike moves nothing for as long as they do" |
| Two candidates: the one inside the range is taken, the other offered to the moderator only | `checkWhatRunnersSee`; and what a listener is sent has no field for a candidate | "of two candidates the one inside the range is marked taken and listeners are shown neither" |
| Twice, late or out of order give the same result as in order | "reports that arrive twice late or out of order give what they give in order"; "at every moment what was taken is what the reports up to there give in order"; `checkWhatArrivesAgain`; and every event of every sequence is sent a second time | "a report that arrives before an earlier one waits for it and both are taken in order"; "a press that arrives twice is one press" |
| A correction always wins, and the engine resumes from it | `checkThePlace` (the place is where the act put it), `checkWhatArrivesAgain` (what was heard before it is refused), `checkWhoIsTold` (the engine is told) | "a correction wins in every mode is not held to the range and tells the engine where to resume"; "what the engine heard before a correction counts for nothing" |

Three of the lines are built more exactly than they are written, each a reading of engineering's that the owner may change ([tracking-rules.md](../specs/tracking-rules.md), "Decided where the documents were silent"):

- **"Taken"** is marked as the rules' choice for those who run the live. Listeners are shown it when the engine locks on it, since an ambiguous report never moves the place. The other reading, in which the wheel moves at once, is written there for the owner.
- **"In order"** is the engine's own order: its reports are numbered, one that arrives before an earlier one waits for it, and one that is later than the numbers allow is dropped, as is one from before a person's correction. A report that waited is taken when the missing one arrives, so the place can move at that moment; it is still a lock that moves it.
- **"The thresholds are set from the replays"**: the code holds no value for any of them. Without them there is no automatic mode.

### 3. Replays

The engine gives the same events for the same audio, so accuracy can be measured without a microphone and repeated exactly. Audio is pushed at 16 kHz, the engine's events are saved, and our rules and the scoring run on the saved events.

**The recordings**

| Set | What | Truth | Why |
|---|---|---|---|
| A | The whole Quran by علي جابر, 114 surahs, **from mp3quran.net and not from the files the app plays** (see below) | The times of its ayahs and its words that mp3quran.net gives for those same files, compared with our own checked times (ADR 0025) | Every ayah is heard at least once, including every repeated and similar ayah |
| B | Reciters the engine's authors do not name, a fixed sample of surahs each, from a source whose terms allow it. Not quran.com's reciters | Published ayah times, spot-checked by ear | Other voices, without flattering the engine |
| C | Our own reciters, a hizb each, recorded on their own phones | Marked by tool, corrected by ear | The voices and microphones the live will really have |
| D | Hard cases built by cutting and joining sets A to C | Known by construction | The mistakes that matter: see below |

- **No recording is touched before its terms, and where the recording itself came from, are read and written down.** Quran Foundation's are out. Its [developer terms](https://api-docs.quran.foundation/legal/developer-terms/) (last updated 20 November 2026; read 27 December 2026), section 3.1, forbid a developer to "use Quran Foundation Content or User Data to build advertising profiles or biometric identifiers, or to train, fine-tune, evaluate, or otherwise develop machine-learning or artificial-intelligence models. Quran Foundation does not grant consent or exceptions for these uses." A recording taken straight from its hosts is its content "whether or not they are obtained through the APIs": `download.quranicaudio.com`, which is where our `recitation` function sends the app, `quranicaudio.com`, `verses.quran.com`, `verses.quran.foundation` and `audio.qurancdn.com`. So set A as this page first had it cannot be done, and set B is not quran.com's reciters.
- **mp3quran.net allows it** ([its policy](https://www.mp3quran.net/eng/privacy), read the same day): "All rights are available to everyone, and we allow any visitor or developer to copy any material or use any link on the websites." It does not say where its recording of علي جابر came from.
- Set C needs each reciter's consent. The recordings stay on the owner's machine, outside the repository, and are never uploaded.
- Set A may be in the engine's training data. It tests our rules and the whole Quran's coverage, not the engine's fairness; set B does that.

**The hard cases (set D)**

- An ayah repeated; going back three ayahs; an ayah skipped.
- A jump to another surah, inside and outside the range.
- An ayah quoted from elsewhere during an explanation, then a return.
- **A reciter who stops to explain for minutes, quoting pieces of ayahs inside ordinary speech, and then goes on** (the owner, 27 December 2026). While he talks and quotes, the wheel holds the ayah he stopped at: any other ayah on it is a wrong ayah, however short, and counts as a false jump. It is scored by itself, not only as part of a recording: the talk is part of the ayah before it, and the first ayah after it is timed as a return. **It is tried in twelve talks and not in one** (28 December 2026): what the engine makes of the first words of a talk differs with every talk, and one that went well hid a fault ([the result](../research/verse-tracking.md#3-how-well-it-follows)).
- Similar ayahs (المتشابهات) taken from our related-verses data; refrains (الرحمن, المرسلات); الكافرون; the opening letters.
- The basmala, الاستعاذة, التكبير, the closing words said after a recitation, a long silence, ordinary speech in Arabic, a cough, two voices at once.
- The start of a live in the middle of a page.

**The conditions**

Each set is also run changed: speed from 0.8 to 1.5 of the original, noise at three levels, room echo, a phone microphone held far, a Bluetooth headset, loud input that clips, and the voice server's compression with 1% and 5% of packets lost.

**What is measured**

Reported per surah, per reciter and per condition, and saved as a scoreboard file so two versions can be compared line by line.

| Measure | Meaning |
|---|---|
| Wrong-ayah time | Seconds per hour in which listeners were shown an ayah other than the one being recited |
| Longest wrong stretch | The longest single time a wrong ayah stayed on screen |
| False jumps | Times the wheel moved to a place the reciter was not at |
| Time to the first place | From the first recited word to the first correct ayah shown |
| Recovery | From a real jump to the correct ayah shown again |
| Following time | Share of the recitation in which the wheel was following, not holding |
| Ayah delay | From an ayah's true start to the wheel moving to it |
| Word delay | From a word's true time to its mark (where word times exist) |

**How a moment is marked** (27 December 2026, with the scorer, `:tooling:tracking-check`). What is on the wheel is one of five things, each tenth of a second:

- **right:** the ayah being recited, or the next one in the second before it begins;
- **late:** the ayah that was just over, while the wheel still says it follows, for five seconds at most;
- **held:** an ayah that was right when the wheel came to it, while the wheel says it is not sure;
- **nothing:** no place yet;
- **wrong:** anything else. An ayah that was wrong when the wheel came to it stays wrong whatever the head says, and an ayah that is over is wrong after five seconds of being said to be followed.

A pause, a talk or a silence belongs to the ayah before it. A false jump is the wheel coming to a wrong ayah. "Following" is right and late together.

**The bars**

The first full run sets the numbers; until then these are the starting bars for clean recordings (sets A and C, unchanged audio, mode مقفل). A bar is never loosened without an ADR.

| Measure | Bar |
|---|---|
| Longest wrong stretch | Under 5 seconds, everywhere in the Quran |
| Wrong-ayah time | Under 10 seconds per hour |
| False jumps | None inside the range |
| Time to the first place | 9 in 10 starts within 8 seconds |
| Recovery | 9 in 10 real jumps within 10 seconds |
| Following time | At least 95% |
| Ayah delay | 9 in 10 within 2 seconds |

Under the changed conditions the wrong-ayah bars stay the same: the engine may hold more, never guess more.

### 4. Where it runs

**If on the server**

- **Same result:** recordings sent through the voice server as a reciter would send them give results within the bars of layer 3.
- **A long live:** 90 minutes with memory steady, and the processing time for each second of sound written down.
- **Failure:** if the listening process stops, the live goes on, listeners see the wheel holding, and it starts again by itself.

**Built, for a trial on the Mac** (28 December 2026: [the program that hears the reciter](../specs/realtime.md#the-program-that-hears-the-reciter); [its numbers](../research/verse-tracking.md#the-first-request-as-built)). Its tests:

| What must hold | Held by |
|---|---|
| Nothing of a voice is written, and nothing leaves the Mac | `server/test/lock.test.ts`. Under the very lock the program runs under, a program that tries eleven ways to write a file, to reach another program and to read the voice server's key is refused by macOS each time. The same program without the lock succeeds each time, so the trying works |
| It hears nobody when the lock is not in force | The same file: the ear says so and ends before it loads the engine |
| The part that hears him can hand on words and numbers alone | `server/test/ear.test.ts` |
| Who the reciter is his pass alone says, and nobody can say it of themselves | `tooling/voice-trial/voice.test.ts`, against the real voice server: through LiveKit's own client, once in the room and while joining. A pass that would allow it, made for the test, lets both through, so the trying works. `firebase/functions/emulator/pass.test.ts`: the service gives that word to a live's reciter alone |
| Only the reciter is ever heard; in a break nobody is | `tooling/voice-trial/follow.test.ts`, over a real room. In the engine's place stands one that names each pitch as an ayah, so another's voice would show itself in the window. Also where the program began after the live, and where the room was made again in the middle of a break and a person of the stage is back before him |
| He is heard from the first moment, also when the ear goes in while he is still opening his microphone | The same file: every live in it begins so. Until 28 December 2026 the ear asked for his sound before its own connection stood; of nine such joins six were late and two of those never heard him. After it was mended, ten lives of ten were heard |
| Nobody in the room sees or counts it, and by its pass nothing can be sent | The same file |
| Killed, frozen or too slow, the voice goes on, and it comes back to the present ayah | The same file, at a listener's ear |
| It keeps no abandoned room open, and has none closed on a reciter who comes late | The same file |
| Its counts are off, and Microsoft's under them | The same file: the stand-in refuses to start otherwise. The lock holds it whatever the settings say |
| It does not slow the voice | `tooling/voice-trial/follow-load.ts`, by hand: one live with fifty listeners, in turns with it and without |

**The same with the wheels of the phones following it** (request 2): `tooling/voice-trial/wheel.test.ts`, and the two drives with the app ([live.md](live.md), layers 4 and 5). What came of them: [realtime.md](../specs/realtime.md#what-was-seen).

**A known number: after a person's press the engine needs seconds to be sure again.** The ayah he pressed stands meanwhile, and the head says that the place is being found.

| 28 December 2026, a recording of 83 ayahs with twelve presses at drawn moments | Until the head says again that it follows |
|---|---|
| Pressed on the ayah being recited (4) | 3.4 to 6.9 seconds |
| Pressed one or two ayahs beside it, which a person does by mistake (8) | 5.3 to 24.2 seconds |
| All twelve | Half within 8.5 seconds |
| In the app, with another recording: pressed on the next ayah while the last was still recited (1) | 15.2 seconds |

- **Why:** the engine cannot be told an ayah. It begins anew at a press, and has to hear enough of him to know where he is; and the wheel leaves the ayah a person put only for what goes on from it ([tracking-rules.md](../specs/tracking-rules.md#a-persons-word-holds-until-the-engine-has-agreed-once)). With a voice it hardly knows it is longer; how much is not measured.
- **What could shorten it,** none of it tried: letting the session that ran go on beside the new one, since it still knows where he is when he only put the wheel right; not beginning anew where the ayah he pressed is the one the engine is on, or the next; and an engine that can be told where to begin.

**If on the reciter's phone**

- **Same result:** a fixed set of recordings gives the same events on the phone as in the replay.
- **Real time:** processing one second of sound takes well under one second while the phone also sends voice and draws the page. Starting bar: under half a second, 95 times in 100, on the mid-range phone.
- **A long live:** 90 minutes without the phone throttling from heat, with memory steady, and the battery cost per hour written down.
- **Start-up:** the first download (progress, resume, a broken file, no space) and the time to be ready, cold and warm.
- **Interruptions:** a phone call, a headset joined or removed, the screen off, the app in the background, the microphone taken by another app.
- **Devices:** the owner's phone, one mid-range Android phone, one iPhone. Emulator numbers do not count.

### 5. End to end

A known recording plays as the reciter. A listener device logs when each ayah and word mark appears and when its sound is heard.

- The mark is never ahead of the sound by more than a third of a second, and is within 2 seconds behind it, 9 times in 10.
- A listener who joins late sees the current place at once.
- After a lost connection the wheel shows the current place, never an old one.
- If the reciter's app stops, listeners see the wheel holding, and a moderator can move it by hand.

### 6. Rehearsals

- Every correction a person makes in a test live («السابقة», «التالية», «أنا هنا», a switch to يدوي) is counted. Each one is a failure someone noticed.
- Only places and states are logged, never sound.
- A rehearsal's worst moments become cases in set D.

## When the automatic mode may be switched on

All of these, written in the stage's PR:

- Layers 1 and 2 pass.
- Layer 3 meets its bars on sets A and C, and its wrong-ayah bars under every condition.
- Layer 4 passes where tracking runs: on the server, or on all three devices.
- Layer 5 passes.
- Five rehearsal lives in a row need at most two corrections per hour.

Until then the live ships with tracking by hand, and the reason is written in `docs/research/`.

## Privacy and safety checks

- The library is created with its usage reporting off, and ONNX Runtime under it with its own; a test holds both settings. The system's lock refuses every connection but the voice server's, which a test tries from outside. A watch inside Node is not enough: it does not see what native code sends ([the correction](../research/verse-tracking.md#1-may-we-use-it)).
- Its report feature (which sends a sound clip) is never called; a test reads that nothing names it.
- The model and the reference are verified by checksum after download.
- A test stops the tracking mid-live and checks that the voice goes on.

## When Tilawa or its model changes

- The version, the model and the reference are pinned by number and checksum.
- An upgrade runs layers 1, 3 and 4 again and is merged with the two scoreboards side by side.
- A worse wrong-ayah measure blocks the upgrade.
