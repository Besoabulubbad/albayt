# The recitation followed by itself: the first trial

27 December 2026. What was found of the engine that would listen to a reciter and say where he is, before anything of it enters the app. The measure is [testing/verse-tracking.md](../testing/verse-tracking.md); the tools are in `tooling/tracking-check`.

**What went wrong first, and was undone.** The trial began by replaying علي جابر's recitation from `download.quranicaudio.com`, the files the app plays: seven surahs (1, 55, 56, 77, 78, 109 and 112). Quran Foundation's terms were read only after that, for the second set of recordings, and they forbid evaluating a model on their content. Everything was stopped, and the recordings, the engine's reports of them and every score were deleted. Nothing below comes from them. The trial takes the recitation from another source, whose terms allow it.

## 1. May we use it?

**Yes, by its authors' licence. It sends nothing with two settings and a lock, and not with the one setting this page first named** (the correction below). Nothing needs an account, money, or terms to accept. One of the sets its models were trained on may carry terms its authors did not see: "Not settled", below.

**What was read.** Tilawa, `github.com/yazinsai/tilawa`, at the tag `v3.0.0` (24 December 2026), and the package `@tilawa/core` 3.0.0 as npm gives it. The testing page read 2.5.1. Version 3 has new models and is the one to try: 2.x says that its alphabet, its models' output and a rule of its engine were "informed by" another project's description (Quran Lab, whose own licence binds what is made from it), and 3.0.0 says all three are removed.

| | Its licence | Where it says so |
|---|---|---|
| The code | MIT | `LICENSE`; `package.json` |
| Both models of version 6 | MIT: "The MIT licence covers the `@tilawa/core` 3.x TypeScript/native SDK code and both Tilawa v6 ONNX models" | `NOTICE.md` |
| The reference text | The Tanzil Uthmani text, CC-BY-3.0, copied verbatim with its source named. It is the text our own data is checked against | `NOTICE.md`; the file's own `copyright` |
| How each word is said | Made with `quran-transcript` 0.6.4, MIT | The same |
| ONNX Runtime, which runs the models | MIT; it reports its use to Microsoft unless told not to (below) | Its `package.json`; its privacy page |

**What the models were made from,** by their authors' word: seven public sets of recordings, and recordings of their own users who consented. The authors say that they used "no non-commercial datasets". Each set's own page was read:

| Set | Its label | What its page says |
|---|---|---|
| `MBZUAI/ArVoice` | CC-BY-4.0 | The same |
| `tarteel-ai/tlog` | CC-BY-4.0 | Its page opens only with an account; not read |
| `obadx/muaalem-annotated-v3` | MIT | Nothing more |
| `fawazahmed0/quran-audio` | CC0 | Nothing more |
| `zaibihassan/Quranic-Recitation-Data` | Apache-2.0 | The same; it does not say where its recordings came from |
| `Salama1429/tarteel-ai-everyayah-Quran` | MIT | CC-BY-4.0 |
| `rabah2026/Quran-Ayah-Corpus` | Apache-2.0 | **CC BY-NC-SA 4.0**, non-commercial and share-alike; its recordings are from alquran.cloud and everyayah.com |

The last one disagrees with itself, and with what the authors say.

**What Tilawa can send, read in its code.** Three things and no other, all to `tilawa.dev`:

1. **The models' download,** when it is not handed the files. We hand it the files.
2. **Usage counts, on unless turned off:** that a session began and ended, how long it was, errors, the app's name, and a random number for the install. Not sound, words or places. `telemetry: false`, or `TILAWA_TELEMETRY=0`, turns it off before anything is made.
3. **A report with sound,** for a mistake a person wants to show them. It is a separate part (`@tilawa/core/report`) that nothing else in the package calls, and it refuses to send without a consent written into it.

**What it was seen to do.** It ran on this Mac with the network denied to it by the system, over a minute of sound made by a script (a buzzing tone with pauses, which is nobody's recording). Every attempt to look up a name or open a connection was written down by a watch inside Node.

| | Attempts |
|---|---|
| Left as it comes | Two posts of the counts to `tilawa.dev`, at the start and at the end of the session. (The control: the watch sees an attempt when there is one) |
| `telemetry: false` | None |

- **The first time this was done, the sound was two of علي جابر's surahs from Quran Foundation's files,** which was not allowed (above). It was done again with the made sound, and the table is the second run's.
- In the first run the system's own log of refused connections was read too: two with the counts on, none with them off. In the second run that log showed nothing in either case, so it proves nothing there; the watch inside Node is what the table rests on.
- The replays of question 3 all run with the network denied and the counts off.

**A correction, 28 December 2026.** Until today this page said that with `telemetry: false` nothing is sent. That is true of Tilawa. **It was wrong for ONNX Runtime 1.31.1,** the library that runs its models.

- **What it does.** Its official builds hold Microsoft's own usage reporting, on by default on a Mac ([its privacy page](https://github.com/microsoft/onnxruntime/blob/v1.31.1/docs/Privacy.md)). It makes a number for the Mac, and records of each start and of how many runs there were. It was found when a stricter lock refused it a file.
- **Why it was missed.** The watch above sees what Node does, and this is native code under it. The system's log, which might have shown it, said nothing in either case, and was rightly not believed.
- **What left this Mac in the trial: nothing.** The record of every command that ran the engine was read again, and each ran with the network denied by the system.
- **What was left on it:** a folder of ONNX Runtime's in the owner's Library, made by the trial's first run, with that number and 256 records waiting to be sent. A copy was read: the Mac's model, the system's version, counts and times. No sound, no word of the Quran and no file's path. Whether it is deleted is the owner's.
- **What holds now.** `ORT_DISABLE_TELEMETRY=1`, by which it makes neither the number nor a record, set by the program (part 7) and by `replay.mjs`; and a lock of the system's that refuses every file and every connection but the voice server's. The settings are a courtesy. The lock is the promise.

So nothing of ours has reached its authors or Microsoft. The models were taken from the project's release on GitHub, not from their site.

**The files, by SHA-256** (the two models as the package's own registry has them):

| File | Bytes | SHA-256 |
|---|---|---|
| `tilawa-v6-lite-int8`, version 2 | 25,730,001 | `fa3afec750979740f4477cee9837f9fbe07290eea239e11743baddb06f19d8a0` |
| `tilawa-v6-verifier-int8`, version 2 | 13,692,713 | `292b3eb01361e3d6c43b4ab07f68770026708e74abd0f9b0a91fc95057299a2a` |
| `ref-v6-45.json` | 2,274,422 | `09d628ac59dde4dd5f2c6cb159a3019f1ac95761c012d2eea347991aadc8ee08` |

**Not settled, and not ours to settle by reading**

- That the models were trained on what the notice lists, and on nothing else, is their authors' word.
- Whether whoever published those sets of recordings had the reciters' leave is not known. A set's licence is given by who published it.
- Version 3.0.0 was three days old when it was tried.

**Open, for the ADR that takes the engine in**

- **One set the models were trained on says it is not for commercial use.** `rabah2026/Quran-Ayah-Corpus` is labelled Apache-2.0 and says on its own page that it is CC BY-NC-SA 4.0. What that means for a model trained on it, and for the MIT licence the model is given under, is not settled by its page or by the authors. The app is not commercial and has no plan to be; share-alike is the harder word of the two. The owner knows of it before the engine is taken in. The authors can be asked.

## 2. Are its words our words?

**Yes, in 6,235 ayahs of 6,236, word for word; and the one that differs is mapped.** `tooling/tracking-check/words.py`, over the built verse data and the reference above.

| | |
|---|---|
| Ayahs, ours and theirs | 6,236 and 6,236, the same ones |
| Words, ours and theirs | 77,432 and 77,433 |
| Ayahs cut into another number of words | One: 37:130, where our third word is their third and fourth |
| Words in the other ayahs whose letters differ | None |
| Ayahs whose words could not be mapped | None |

- **The table is one line:** in 37:130 their word 4 is our word 3. Everywhere else word N is word N, the basmala, the opening letters and the ayahs of sajda with the rest.
- **Our words** are the ones the app draws: the Mushaf's, without the mark at an ayah's end.
- **What was compared is the letters.** Vowels, marks of recitation, and the hamza a letter carries were left out: they cannot shift a word's number.
- **The comparison was seen to fail:** two words of an ayah exchanged, a word taken out, and one letter changed were each planted in a copy of the reference, and each was found at its place.
- **It must be run again** for another reference or another version of our verse data. It refuses a reference it has not proven. It is run by hand today; as a test of every change it comes with the engine.

## 3. How well it follows

**It follows a recitation nearly without a fault. What it does badly is know that the reciter has stopped reciting,** and that is mended by our rules and not by the engine ("What the numbers must be", below).

All of it: the engine's own reports, handed to `:core:tracking`, held to the range that is recited, with the reciter naming his first ayah as he does in a live. "Wrong" is any ayah on the wheel other than the one being recited, but for the one just over, for no more than five seconds, while the wheel follows; and a wheel that says it is not sure, on an ayah that was right when it came to it, is "held". The two columns are the rule as it stood (one lock is enough for the next ayah) and as it is proposed (two words for the next ayah, each of 0.6, and four for a jump).

*Corrected on 28 December 2026.* The numbers of the second column were first given with two locks for a jump, by a rule that took the same word said twice for two locks. With the rule mended, two locks for a jump give the same figures as then for sets A and D. Four are a little slower and safer, and are what the column holds now ("The owner's own case, again", below).

| Measure | Bar | One lock | **Two words, and four for a jump** |
|---|---|---|---|
| **Set A:** علي جابر, the whole Quran, 24.6 hours | | | |
| Wrong ayah, in an hour | 10 s | 0.5 s | **0.1 s** (1.6 s in all) |
| Longest at once | 5 s | 6.1 s | **0.8 s** |
| False jumps | none | 4 | **none** |
| An ayah's mark after it begins: half; nine in ten | 2 s | 0.5; 0.7 s | **1.5; 2.1 s** |
| A word's mark after it begins: half; nine in ten | | 0.5; 0.7 s | **0.5; 0.8 s** |
| Following (right, or just behind) | 95% | 99.6% | **98.6%** |
| Ayahs never shown, of 6,242 recited | | 24 | **138** |
| **Set B:** six other reciters, ten surahs each, 7.5 hours | | | |
| Wrong ayah, in an hour: the best and the worst of the six | 10 s | 0 to 46.2 s | **0 to 4.3 s** |
| Longest at once | 5 s | 21.4 s | **2.8 s** |
| False jumps | none | 29 | **none** |
| An ayah's mark: nine in ten | 2 s | 0.7 s | **1.8 to 3.3 s** |
| Following: the least and the most | 95% | 96.7 to 99.7% | **90.5 to 99.3%** |
| **Set D:** 18 hard cases, 59 minutes | | | |
| Wrong ayah, in an hour | 10 s | 520 s | **10.7 s** |
| Longest at once | 5 s | 175 s | **4.5 s** |
| False jumps | none | 17 | **none** |

- **What it misses:** an ayah's mark is later than the bar allows (2.1 s for set A, up to 3.3 s for one reciter of set B), and four of the six reciters of set B are followed for less than 95% of the time (90.5 to 93.6%). When it does not follow, it holds and says so. A bar is not loosened without an ADR: these two are open.
- **Which ayahs are passed over:** 105 of the 138 have four words or fewer. The second word that proves an ayah is then often the next ayah's.
- **The reciters of set B,** chosen because none of the sets the engine's authors name has them, by their codes at mp3quran.net: `moeedh-harthi`, `zaki-daghistani`, `shirzad-taher`, `rami-duais`, `jamaan-osaimi` and `ahmad-hawashi`; surahs 1, 12, 36, 55, 67, 77, 87, 97, 109 and 112. The numbers were chosen on set A and set D alone, before these were heard. *Corrected on 28 December 2026:* alquran.cloud, from which one of the sets the engine's authors name takes recordings, lists three of the six (`moeedh-harthi`, `jamaan-osaimi`, `ahmad-hawashi`). Whether that set holds them is not known.
- **Alone, with no first ayah named and no range,** over the whole Quran: the same 0.1 s an hour wrong, no false jump, and the first place within 18.9 s for nine surahs in ten. The bar is 8 s. In a live the reciter names his first ayah, so nobody waits for it.
- **Changed sound** (الرحمن, الملك and المرسلات): no wrong ayah at all in any of these: noise at 20, 10 and 5 dB under the voice, echo, a phone held far, clipping, a Bluetooth headset's narrow sound, speeds of 0.8, 1.25 and 1.5, and Opus at 32 kbit/s with none, 1% and 5% of its packets lost. Echo costs the most: 19 ayahs of 158 not shown, in place of 3.

**The hard cases**

| Case | What the wheel does |
|---|---|
| **He stops to explain for three minutes, with pieces of ayahs in his talk, and goes on** (the owner's case; twice, once among الرحمن's refrains) | Holds the ayah he stopped at throughout, and follows again when he goes on. No wrong ayah, in any of twelve talks. Until 28 December it was wrong in most of them: see below |
| Half a minute of talk; a minute of silence | The same: no wrong ayah |
| An ayah said again three times; back three ayahs; an ayah left out; begins in the middle | Follows. No wrong ayah |
| A jump inside the range, ahead or back | Follows, with 0.4 s wrong at most |
| A jump from one refrain to another of the same words (الرحمن, المرسلات) | Up to 4.1 s wrong: the words are the same, and only what comes after tells them apart |
| Leaves for another surah and stays there, held to his range | Holds, with 4.5 s wrong as he leaves; a moderator is told |
| Quotes an ayah from elsewhere, held to his range | Holds until he is back. No wrong ayah |
| A second voice under him, a quarter as loud, and half as loud | Loses him: holds for 66% and 88% of the time. No wrong ayah |

**The owner's own case, again** (28 December 2026). This page said "no wrong ayah" of a reciter who stops to explain. It had tried one talk. With the same quotes inside twelve other talks of the same made voice, and the numbers as they were, the wheel was wrong in ten of them, for up to 204 s at once. Two causes, and what mends each:

| | The same quotes in twelve talks: false jumps | Wrong at most |
|---|---|---|
| As it was | 13 | 204 s |
| **A word said again is no second word.** As he begins to talk the engine says the next ayah's first word, and seconds later the same word again. The rule took the two for two proofs, where this page and ADR 0060 say two *words*. It was a fault of `:core:tracking`, and it is mended there | 5 | 176 s |
| **And a jump needs four words, not two.** A quote *recited* from inside his own portion is, by its sound, a reciter who went back: after two sure words the wheel went with it | **none** | **0 s** |

- **What it costs:** the first, nothing at all over the whole Quran. The second, 28 short ayahs of 6,242, and a real jump is seen one to two seconds later.
- **What stays open:** a quote of more than four words, recited well, from inside the portion. No number can tell it from going back; a person's hand does.
- **Held to his portion.** With no portion named, any ayah he quotes from elsewhere moves the wheel, as it should. So the portion is typed into the trial's window.
- **It is still one made voice, and recited quotes.** Recording 11 of part 6 is what will tell.

**What this does not show**

- **The talk is a made voice** in all twelve talks (the Mac's own Arabic voice, saying ordinary sentences), and the pieces of ayahs in it are recited. A person quotes in a speaking voice; that is recording 11 of part 6.
- **Every recording here was made well,** and علي جابر's may be among those the engine learnt from. Our reciters on their own phones are what a live hears, and nothing here stands for them.
- **The times are mp3quran.net's own,** measured on its files; it does not say how. Against the times we checked ourselves (ADR 0025), 103 of the 114 surahs agree, half of a surah's ayahs within about 0.13 s; there 0.8 s in 15.5 hours was wrong. The other eleven (2 to 6, 9, 12, 15 to 17, 35) are another cut or another recording, so ours cannot vouch for theirs; there it was 0.8 s in 9.1 hours. The engine, which knows neither, comes to the ayahs half a second after those times in both groups (0.5 and 0.6 s in the middle surah, with one lock). By loudness alone 4,490 of set A's 6,239 ayah ends lie on a pause; for four of set B's six reciters that check says little, since they or their rooms leave no quiet between ayahs.
- **Lost packets were cut to silence,** which is harsher than a voice server's client. The sound was not sent through our voice server.

## 4. What the numbers must be

**`TrackingNumbers(followsAhead = 8, followsBack = 3, followsConfidence = 0.5, jumpConfidence = 0.8, jumpLocks = 4, quietAfter = 15 s, lateWithin = 0, newAyahLocks = 2, newAyahConfidence = 0.6)`.** Each lock is a later word than the one before (28 December 2026). In the code a new ayah still needs one, and no number has a value: nothing changes until the ADR says so. Only the trial's program on the Mac is given these (`:server:rules`).

- **What was found.** At the first sound after an ayah's end the engine often says that it is locked on the next ayah's first word, and says it with a confidence of up to 0.99, also when that sound is talk, or an earlier ayah, or another surah. At the second word a guess has fallen away (0.45, then 0.00) and the truth has not.
- **No confidence alone mends it.** With one lock and 0.5 the wheel is wrong for 520 s an hour of set D. At 0.9 that is still 179 s, and clean recitation is no longer followed (563 ayahs not shown in 38 surahs).
- **Two words do,** from 0.6 up. At 0.5 one false jump is left; at 0.8 three times as many ayahs are passed over. Three are slower (nine in ten within 3.4 s) and no safer.
- **A jump needs four,** by the twelve talks above: with three, one quote of the twelve still moved the wheel.
- **What it costs is about a second** at each ayah, and the shortest ayahs. A word inside an ayah is marked as soon as before.
- **How far the other numbers matter:** following 8 or 12 words ahead, and 3 or 8 back, hardly changes the marks. The engine was never silent for longer than 9.3 s in 11.5 hours of recitation, so 15 s without a word means that it stopped.
- **Tuned on 18 cases built from one voice, and since then on twelve talks around the same quotes.** Set B, on which nothing was tuned, holds it. Set C is owed.

### A run of words

*28 December 2026. The rule is in [tracking-rules.md](../specs/tracking-rules.md#a-run-of-words). It did not pass its two rounds, so it is off: `server/follow.sh --run` switches it on by name, and nothing else does.*

**What is wrong with the numbers above.** On 28 December the engine heard a teacher who recites quickly, in a speaking voice, and stops to explain. No wrong ayah was shown, and only 27 of the 67 in his longer passages. The engine had named nearly all of them rightly. It was unsure of each word, and the rule takes only sure ones.

**What the engine's confidence is.** Read in its code (`dist/engine/tracker.js` of 3.0.0, `localEvent`): while it follows, it is how far the last sounds are from the text at that place, turned round, so that 1 is a perfect fit and 0 is as bad a fit as it bears. It is not how likely the place is. A quick or a speaking voice is far from the text the model expects, in the right place as in a wrong one. At about 0 the sounds do not fit at all, and the engine may still go forward word by word through ordinary talk. A first place, or one after it was lost, comes from a search of the whole Quran, and is said only when no other place fits nearly as well.

**So what can prove a place besides a sure word** is that word after word is named and that they read on. The rule counts them, asks that the ayah has enough of its own, and asks for more than is read the same at another place where the wheel would jump. It stands beside the rule of sure words.

**On 21 recordings of الملك,** which the rule was thought out on and which therefore prove nothing (the seven reciters of sets A and B, each begun at three moments): 8 of 633 ayahs were never shown by the numbers above, and none with a run beside them, with no wrong ayah in either.

**How its numbers will be chosen** (written before any of the recordings below was heard with it, so that the choice is not made to fit them):

- *Three choices are tried,* beside the numbers above as they are. Words of the ayah, and more than elsewhere: **2 and 4, 3 and 4, 3 and 5.** The least confidence is 0.05 in all three, and nothing else is changed.
- *On what they were not made with:* set A, the whole Quran; set B, the six other reciters; set D, the hard cases; and the twelve talks. Held to the range with the first ayah named; and set A also alone, with neither.

1. **First, nothing wrong that is not wrong today.** In each of these by itself: no false jump; no wrong stretch longer than the longest of today's numbers; and no more wrong time in all than theirs. A choice that fails in one of them is out.
2. **Among those left, the most ayahs shown,** over all of them together.
3. **Then the shortest time within which nine in ten ayahs are marked.**

All four are reported side by side, each set by itself, also where a set gains nothing. If none of the three passes the first, that is what is written here, and the rule stays off.

**What came of it: none of the three passes.** Written the same day, with sets D, the talks and most of set B heard, and nothing of set A looked at. The figures are of all of set B.

| The first round | Shown | Wrong in all | Longest | False jumps | Nine in ten marked within; of those today's numbers show |
|---|---|---|---|---|---|
| *Set D,* 18 cases: today's numbers | 281 of 318 | 10.5 s | 4.5 s | 0 | 2.2 s |
| 2 and 4 | 298 | 54.8 s | 42.7 s | 1 | 2.4 s; 2.2 s |
| 3 and 4; 3 and 5 | 298 | 10.5 s | 4.5 s | 0 | 2.9 s; 2.2 s |
| *The talks,* 48 recordings: today's numbers | 808 of 840 | 0 | 0 | 0 | 1.9 s |
| 2 and 4 | 816 | 800 s | 112.5 s | 16 | 1.8 s; 1.8 s |
| 3 and 4; 3 and 5 | 808 | 0 | 0 | 0 | 1.9 s; 1.9 s |
| *Set B,* 60 recordings: today's numbers | 2,245 of 2,397 | 10.0 s | 2.8 s | 0 | 2.6 s |
| 2 and 4 | 2,373 | 18.7 s | 7.5 s | 1 | 2.3 s; 2.3 s |
| 3 and 4; 3 and 5 | 2,372 | 17.7 s | 6.5 s | 1 | 2.5 s; 2.4 s |

- **Not everything came as soon as before.** While set B was still being heard it was reported that no ayah today's numbers show came later beside a run of 3 and 4 or 3 and 5. That is true of set D and the talks, and not of set B: 33 of the 2,245 came later, half of them by 1 s, the most by 3.5 s, and 114 came sooner. All 33 come right after an ayah that today's numbers never showed: now that one is shown, and the next has to prove itself after it. One ayah of the 2,245 was lost, by the false jump below.

- **2 and 4 is out on the hard cases.** When he ends an ayah and quotes or talks, the engine names the next ayah's first two words, faintly, and he does not go on to them: 1 false jump in the 18 cases and 16 in the 48 recordings of the talks, up to 112 s wrong. A third word it did not name in any of them. So an ayah needs three words of its own.
- **3 and 4, and 3 and 5, are out on one ayah of set B.** Everywhere else they are wrong exactly where today's numbers are. In الرحمن a reciter said the refrain of 55:21 a second time. The engine named one word of 55:22, left out three, and named the refrain of 55:23: the same words. By the rule 55:23 follows on and had three words of its own, so the wheel went there, for 6.5 s.
- **The fault is the rule's.** It asked for more than reads the same at another place only where the wheel would jump. But that the engine left words out just before a refrain is what a refrain said again looks like, and the words before the gap say nothing of which refrain it is.

**What is changed in the rule.** The words that come one right after another up to the lock, none left out and none heard badly, must be more than are read the same at another place; for the next ayah as for a place elsewhere. Where nothing reads the same it asks for nothing new.

**How that is proven** (written before any of it was heard with the changed rule). Sets B and D and the talks are used up: the change was made on them. It is held to the same three points, on what it has not seen:

- *Set A,* the whole Quran, but for الملك, of which nothing has been looked at;
- *Set E,* six reciters nobody has heard here, the ten surahs of set B each (one is missing at mp3quran.net, الفاتحة of `abdullah-qarafi`, so 59 recordings). They were drawn by lot from the 63 recitations at mp3quran.net that are whole, timed, and by a reciter whom neither everyayah.com nor alquran.cloud lists: `sayed-hashemi`, `peshawa-kurdi`, `abdullah-qarafi`, `muhammad-zubaidi`, `raad-kurdi` and `saleh-habdan`.
- *Two choices:* 3 and 4, and 3 and 5, each with the least confidence of 0.05. Sets B and D and the talks are reported beside them, and a new wrong ayah there also puts a choice out.

*The surahs of refrains and of verses with the same words* (الشعراء, القمر, الرحمن, المرسلات, الكافرون) have a line of their own in the result, and each wrong ayah is named with how long it stood. The times are given over all ayahs, and apart over those that today's numbers show as well.

A wrong ayah counts for more than any gain in how many are shown. If neither passes, the rule stays off, today's numbers stay as they are, and it is not mended a second time on what these show.

**What came of it: neither passes, and the rule stays off.** Scored on 28 December 2026 at 13:53: 298 recordings, and the 113 of set A a second time alone. "Held" is held to its portion with the first ayah named, which is what a live does; "alone" is told nothing, which no live is.

| The second round | Shown | Wrong in all | Longest | False jumps | Nine in ten marked within; of those today's numbers show |
|---|---|---|---|---|---|
| *Set A, held,* 113 recordings: today's numbers | 6,074 of 6,212 | 1.6 s | 0.8 s | 0 | 2.1 s |
| 3 and 4; 3 and 5 | 6,193 | 1.6 s | 0.8 s | 0 | 2.1 s; 2.1 s |
| *Set A, alone,* the same: today's numbers | 5,920 of 6,212 | 1.6 s | 0.8 s | 0 | 2.2 s |
| 3 and 4 (3 and 5) | 6,087 (6,080) | **2.9 s** | **1.3 s** | 0 | 2.2 s; 2.1 s |
| *Set E, held,* 59 recordings: today's numbers | 2,286 of 2,406 | 44.2 s | 11.9 s | 3 | 2.8 s |
| 3 and 4 (3 and 5) | 2,375 (2,374) | 35.8 s | 11.9 s | **1** | 2.7 s; 2.5 s |
| *Of A held and E, the surahs of refrains and same words,* 23: today's numbers | 1,176 of 1,240 | 26.9 s | 11.9 s | 2 | 2.4 s |
| 3 and 4; 3 and 5 | 1,215 | 25.2 s | 11.9 s | 1 | 2.5 s; 2.4 s |
| *The same surahs of A alone,* 5: today's numbers | 403 of 416 | 0 | 0 | 0 | 2.1 s |
| 3 and 4; 3 and 5 | 406 | 0 | 0 | 0 | 2.1 s; 2.1 s |
| *Beside them, used up:* set D, held: today's numbers | 281 of 318 | 10.5 s | 4.5 s | 0 | 2.2 s |
| 3 and 4; 3 and 5 | 297 | 10.5 s | 4.5 s | 0 | 3.0 s; 2.2 s |
| The talks, held: today's numbers | 808 of 840 | 0 | 0 | 0 | 1.9 s |
| 3 and 4; 3 and 5 | 808 | 0 | 0 | 0 | 1.9 s; 1.9 s |
| Set B, held: today's numbers | 2,245 of 2,397 | 10.0 s | 2.8 s | 0 | 2.6 s |
| 3 and 4; 3 and 5 | 2,370 | 10.0 s | 2.8 s | 0 | 2.5 s; 2.4 s |

- **It is out on two ayahs.** *Told nothing* it said 90:3 for 1.3 s while 90:4 was recited, which today's numbers do not. *In set E* it has one false jump, 55:45 for 11.9 s while 55:42 was recited by `saleh-habdan`: today's numbers make the same one, and two more. The first point asks for none.
- **Held to its portion it adds no wrong ayah anywhere,** in 298 recordings; it takes away two false jumps (12:11 for 6.7 s, 77:9 for 1.7 s) and shows 12,043 of 12,173 ayahs where today's numbers show 11,694. That is a finding and no pass: what a live does was not a point of its own when the conditions were written.
- **The refrain is not mended by either.** Ten reciters of sets B and E have 55:63 shown for 0.6 to 3.9 s when 55:64 has begun, an ayah of one word. No run proves an ayah of one word.
- **3 and 5 shows a few ayahs fewer than 3 and 4** in two sets (7 in A alone, 1 in E) and is wrong for exactly as long.
- **What it means for a quick voice:** with today's numbers the wheel stands still where the engine is unsure, and a person moves it. So whichever rule is on, the record of a live is read by both ([realtime.md](../specs/realtime.md#the-record-of-a-live)): what a hand put is the truth there.

## 5. Where it should listen

**On the Mac, beside the voice server.**

| | On the Mac | On the reciter's phone |
|---|---|---|
| Measured | At a live's own pace: 8% of one core and 170 MB, 0.33 s at its slowest for a tenth of a second of sound, on this Mac with the voice server running and other work beside it. Memory after 104 minutes of البقرة: 270 MB, not growing | Nothing. Its authors call the phone libraries experimental |
| What it hears | The voice server's sound: Opus with up to 5% lost made no difference above | The microphone itself |
| What the app gains | Nothing | About 42 MB of models and a library that runs them |
| If it fails | The voice goes on; the wheel holds; a person moves it | It shares the reciter's phone with his voice and his page |
| An iPhone, a phone, a desk | One and the same | Three libraries |

- **Not measured here:** the whole path. Nothing in this trial joined a room of the voice server and heard it from there; the sound was compressed and cut by script. It was measured later: [what was seen](../specs/realtime.md#what-was-seen). A lost Mac takes the voice too, so this adds no new way to fail.
- **The iPhone and the phones stay possible later:** the rules do not know where the engine listens.

## 6. What only our own reciters can show

Set C and the deliberate mistakes of set D, for one person and one evening: about an hour in fourteen recordings. It is written to be sent as it is. A second and a third person, with another phone and another pace, come after the first has been scored.

- **Why these.** Our reciters' voices, rooms and phones are what a live will hear, and no recording made in a studio has them. The mistakes are recitation as it happens in a live; made by the reciter himself, nothing has to be cut out of anyone's recording.
- **Recording 11 is the owner's own case** (27 December 2026): a reciter who stops to explain for minutes, with pieces of ayahs inside his speech, and goes on. While he talks the wheel must stay where he stopped.
- **What is true in each is known by its order.** The time each ayah begins is then marked by a tool and corrected by ear.
- **Where they are kept:** on the owner's Mac, outside the repository, under a name that is not the reciter's. They are not uploaded. A recording is deleted when its reciter asks.

> السلام عليكم. نجرّب في «البيت» أن يتبع التطبيق القارئ بنفسه أثناء البث ، ونحتاج صوتك لنعرف أين يخطئ التطبيق. التلاوة كلها نحو ساعة ، في جلسة أو جلستين.
>
> **ما يحدث لصوتك.** يبقى على جهاز واحد عندنا ، ولا يُنشر ولا يُرفع إلى أي مكان ، ولا يُستعمل إلا في هذه التجربة ، ويُحذف متى طلبت. إن وافقت فاكتب لنا: «أوافق أن تُجرَّب تلاوتي على هذا الشرط.»
>
> **كيف تسجّل**
>
> - بهاتفك ، وبتطبيق التسجيل الذي فيه. ضعه أمامك على طاولة أو حامل ، على بعد شبرين من فمك ، كما ستضعه في البث. واختر غرفة هادئة.
> - اختر أعلى جودة في التطبيق. في iPhone: الإعدادات ، ثم المذكرات الصوتية ، ثم جودة الصوت ، ثم «بلا فقدان».
> - سجّل كل رقم في ملف وحده. قل رقمه ، واسكت ثانيتين ، ثم اقرأ.
> - إن أخطأت فأعد الآية وأكمل ، ولا تُعد التسجيل. ولا تقصّ شيئًا.
> - أرسل الملفات كما هي بـ AirDrop أو بالكابل ، أو في WhatsApp على أنها «مستند» ، لا رسالة صوتية.
>
> **قراءتك المعتادة**
>
> 1. سورة الملك كاملة.
> 2. البقرة من الآية ٢٨٢ إلى آخر السورة.
> 3. سورة الرحمن كاملة.
> 4. أول ثلاث آيات من كل سورة من هذه ، واسكت قليلًا بين كل سورتين: غافر ، فصلت ، الشورى ، الزخرف ، الدخان ، الجاثية ، الأحقاف ، العنكبوت ، الروم ، لقمان ، السجدة.
> 5. من سورة الضحى إلى سورة الناس.
>
> **للتجربة وحدها ، ومن سورة الملك.** اترك منها ما لا تحب أن تقرأه على هذا الوجه.
>
> 6. ابدأ من الآية ١٣ إلى ٢٢ ، بلا بسملة.
> 7. من ١ إلى ١٠ ، وأعد الآية ٣ ثلاث مرات. وإذا أتممت الآية ٨ فارجع إلى ٥ ، ثم أكمل إلى ١٠.
> 8. من ١ إلى ٥ ، ثم اقرأ آية الكرسي كأنك تستشهد بها ، ثم أكمل من ٦ إلى ١٠.
> 9. من ١٢ إلى ٢٠ ، واترك الآية ١٦.
> 10. من ١ إلى ٥ ، ثم اسكت نصف دقيقة ، ثم تكلم نصف دقيقة كلامًا عاديًا ، كأن تصف غرفتك ، ثم أكمل من ٦ إلى ١٠.
> 11. من ١ إلى ٥ ، ثم توقف واشرح معناها ثلاث دقائق أو أربعًا كما تحدّث الناس ، واذكر في كلامك أجزاء من آيات ، منها ومن سور أخرى ، ثم أكمل من ٦ إلى ١٠.
> 12. من ٢٣ إلى ٣٠ ، ومعك أحد يتكلم على بعد مترين منك.
> 13. السورة كاملة حدرًا ، ثم من ١ إلى ١٠ وأنت على بعد ثلاثة أمتار من الهاتف.
> 14. إن كنت ستقرأ في البث بسماعة ، فاقرأ بها من ١ إلى ١٠.
>
> واكتب لنا مع الملفات اسم هاتفك ، وأي تسجيل خالف ما هنا.

## 7. From the trial to a live

*A plan, 28 December 2026. Its first two requests are built ([the first](#the-first-request-as-built)), and are on in the owner's own lives since that day. Nothing is switched on in another live until the owner has answered ADR 0060's two questions.*

A program on the Mac hears the reciter in the live's own room. Our rules judge there what it heard, and the ayah reaches the phones inside that room. A person's word goes through the service, as today, and always wins.

### Where it listens

- **A third program in `server/`,** beside the voice server and the program of the orders. `start.sh` stops everything when one of those two ends; this one may end alone.
- **As whom:** with a pass the Mac signs itself, hidden, allowed to send neither sound nor data. Listeners are counted by the service and not by the room, so it is not counted. A test from outside, by a phone in the room, shows both.
- **Whose voice:** the reciter's microphone alone, from his play to his break. Who he is, his pass says. In a break it takes nothing.
- **Nothing is kept.** The sound is in memory while it is heard. The system denies the program every file, and every connection but the voice server's on this Mac; the counts are off, the engine's and those of the library under it. Its report, which holds sound, is never called, nor is what it says of a reciter's mistakes: the app corrects nobody.
- **Missing or dead,** the live goes on by hand, the head says «التتبّع متوقف ، آخر آية», those who run the live are told once, and the program tries again by itself. **More than three seconds behind** the sound (*a proposal*), it drops what waits and begins from the present.

### From what it hears to what is shown

- **`:core:tracking` runs on the Mac,** in Node, for which it is built already.
- **The ayah travels in the live's room, as a word on the reciter** (*changed on 28 December 2026: the plan had put it in the room's word, beside the state's number;* [why](../specs/realtime.md#where-the-ayah-travels-on-the-reciter-beside-the-rooms-word)). A change of the room's word took at most 8 ms to fifty phones on one Mac ([voice-server.md](voice-server.md), part 7), and whoever joins is handed the present one. **Not through the service,** where every change makes every phone ask: at 254 ayahs an hour, as in set A, fifty listeners would ask 12,700 times an hour more, and a day's free writings would be gone in one hour instead of three. By the word it would be 157,000. *Arithmetic, not a measure.*
- **The Mac tells the service each ayah besides,** which moves no phone: it is needed for the break, for whoever is in no room, and for where the next live begins.
- **A person's word always wins.** «أنا هنا» and a moderator's hand raise a count at the service. The phones and the Mac are given it, and drop any ayah with an older one.
- **For how long: until the engine has agreed once,** by following on from the ayah the person named. Until then it cannot jump away; if it hears elsewhere, the wheel holds and those who run the live are offered what was heard. *This changes the rules:* today two sure locks elsewhere could take the wheel back.
- **The engine cannot be moved to an ayah** (read in 3.0.0): "resume from here" is a new session, and our rules judge what comes.

### What the pages say

| | A listener (L3a, L3h) | The reciter (S3) | Who runs it (M1, M3, M3b) |
|---|---|---|---|
| Finding | «يستمع ليجد الموضع» | The same | The same |
| Following | «يتبع القارئ» | «يتبعك تلقائيًا» | «يتبع القارئ», «ثقة عالية» |
| Unsure | «نتأكد من الموضع» | The same; «أنا هنا» settles it | «موضعان محتملان», «سمعنا آية من خارج النطاق» |
| Stopped | «التتبّع متوقف ، آخر آية» | The same, and one line, once | «إن ضاع الموضع», «ضعها يدويًا» |
| By hand | As today | As today | «يدوي» |

**The check before a live:** there is no file on his phone, so S2b goes. «تتبّع الآية» says «جاهز» when the program is there. When it is not, S2c's «ابدأ بالتتبّع اليدوي», and the live can begin all the same. «جرّب: اقرأ أي آية» needs his voice on the Mac before the live, so a room of his own: later.

**The range (M4):** a live begins locked to the portion he announced. Outside it the wheel holds and those who run the live are asked. Open and by hand are one press away; alone in his live, «أنا هنا» is his way out.

### How it is proven before he tries it

1. **The trial's recordings,** never Quran Foundation's, are played as the reciter into a real room over the real functions. A simulated phone writes what it is shown and when, and `tooling/tracking-check` scores it. A difference from the replays is the path's.
2. **The hard cases the same way:** the three-minute talk, an ayah said three times, a jump, a correction in the middle of an ayah; and somebody of the stage reciting in the break, of whom nothing may be heard.
3. **The program killed, frozen and starved** in the middle of an ayah: the voice goes on and no phone shows a wrong ayah. Then ninety minutes, with memory and processor written down.
4. **His own voice in his house,** by request 1 below. Only places and times are written.

**What it costs the Mac:** the engine takes 8% of one core and 170 to 270 MB; the voice server took 75% of one core and 318 MB with nine voices and fifty listeners. They do not fall together, since the engine rests in a break. *Not measured:* both in one live.

### Decided on the way (engineering's, 28 December 2026)

- **The ayah in the room, and not through the service:** agreed in principle for the room's word, and decided with request 2 as a word on the reciter. The room's word is then written by one program alone and stays one number, which the apps of today read ([realtime.md](../specs/realtime.md#the-wheel-that-follows-him)).
- **A person's word holds until the engine has agreed once.** It is the rule a reciter would expect. It changes `:core:tracking` with request 2; what counts as agreeing is [on the rules' page](../specs/tracking-rules.md#a-persons-word-holds-until-the-engine-has-agreed-once).
- **"Resume from here" is a new session of the engine,** since it cannot be moved to an ayah.
- **Who the reciter is, his pass says.** The first build took for him the first who held the leave to speak, in a room it had seen from its beginning, so that nothing had to be deployed. A room that is made again in the middle of a break has no such first: a person of the stage can be back before him. So `voicePass` says it, in one word, and the program goes by nothing else. Pressing Enter in a live that was open before went with the guess.

### The first request, as built

*28 December 2026, on the owner's Mac, with recordings, made tones and a made voice. No phone, no reciter of ours and no real project was in it.* What the program does and how it is started: [realtime.md](../specs/realtime.md#the-program-that-hears-the-reciter). Its tests: [testing/verse-tracking.md](../testing/verse-tracking.md#4-where-it-runs).

**Heard through a room, against the same sound given to the engine.** Seven recordings, none of them Quran Foundation's, were each played as the reciter into a live's room of the real voice server: three surahs by three reciters, and four of the hard cases of set D. The window was held to the portion; no first ayah was named. (This was before the fault below was mended, which changes how the ear goes in and nothing of what it hears after.)

| | Through the room | Straight into the engine |
|---|---|---|
| Wrong ayah, seconds in an hour (longest) | 1.0 (0.6 s) | 0.7 (0.4 s) |
| An ayah's mark, half of them; nine in ten | 1.7; 2.9 s | 1.5; 2.5 s |
| A word's mark, half; nine in ten | 0.9; 1.2 s | 0.5; 0.9 s |
| Following; holding the last ayah | 84.3%; 10.8% | 89.4%; 7.4% |
| False jumps | none | none |
| Ayahs never shown | 44 of 237 | 31 of 237 |

- **The way costs 0.2 to 0.4 seconds.** The ear was never behind the sound.
- **The sound itself is not worse for it.** What the room delivered was caught and given to the engine as a file: it was followed as well as the recording was.
- **What differs is the moment of beginning.** The same sound, begun at nine moments within five seconds, was followed for 63 to 83% of the time, and 14 to 27 of 86 ayahs were never shown. One of the nine had a false jump, an ayah too far for four seconds. So one run of a recording says little of a single recording, here and in the tables above; the sums say more.
- **The owner's own case,** a reciter who stops to explain, came through the room with no wrong ayah.

**What a run writes on the disk: nothing.** Looked at in two ways, on a live of a minute in a terminal and on forty minutes of recitation:

| | The ear, which holds the voice | `follow.ts`, which does not |
|---|---|---|
| Bytes written to files, by the kernel's own count (`proc_pid_rusage`) | 0, in both | 0 in the terminal. In the forty minutes, the `--times` file and the window's text, which was sent to a file |
| Open for writing | Pipes and connections; no file | The terminal, pipes and connections |
| Files changed on the disk in that minute | None of the program's | None of the program's; the voice server's own log grew |

- *The count was tried on a program that writes 3 MB, and saw it.* Apple's own tracer of file writes (`fs_usage`) asks for the Mac's password and was not used.
- *Setting it up does write:* the engine and the voice client, in `ear/` of the voice server's folder, and npm's own cache.

**A fault met on the way.** The ear asked for his sound while its connection to the room was still being made. On a busy Mac the sound then came three to fourteen seconds late in most joins, and in a few not at all, while the window said that the ear hears him. It now asks when the connection stands. Of ten lives after that, nine were heard at once and one three seconds late.

**Not measured yet:** what the voice loses when both run in one live. The measure is written (`tooling/voice-trial/follow-load.ts`) and not run. Nor a real phone and a real reciter; nor ninety minutes. The program beside the real functions was tried with the second request ([what was seen](../specs/realtime.md#what-was-seen)).

### In five requests

1. **The Mac hears him and says the ayah in its own window.** The smallest thing the owner can try: he begins a live as he does today and recites. The app does not change and nothing is deployed, since while he recites nobody but him may be heard in the room. It does not know the ayah set by hand.
2. **The wheel follows him** on the listeners' phones: by the ayah, locked to his portion, with the heads above and a person's word over it. Behind a switch on the Mac. Deploys `house`, `tick`, `account`, `voicePass` and `voiceProgram`. Its pages are written: [the ayah's way](../specs/realtime.md#the-wheel-that-follows-him) and [the rule](../specs/tracking-rules.md#a-persons-word-holds-until-the-engine-has-agreed-once).
3. **Those who run it:** the modes, M3b, the range. On the moderators' own request, with M3 by hand.
4. **The word** lit in the ayah, and «جرّب» in the check.
5. **The switch:** the bars, five rehearsals, the public privacy page, and ADR 0060 as the owner answers it.

**Two lives at the same time** (the owner asked, 28 December 2026) are heard before step 5, and not by the first request, which hears one:

- **One ear for each live.** `follow.ts` keeps a live for each room, each with its own rules, its own portion and its own ear, a process under the same lock with a pass for that room alone. One that dies or falls behind takes nothing from the other.
- **What a second costs the Mac,** *by the first one's figures and not measured:* 3 to 8% of one core for the engine, and 321 to 413 MB of memory for the ear, since each loads the models for itself. So memory decides how many, and not the processor.
- **The load measure has a second line for it:** two lives together with two ears, beside the voices and the listeners. That two lives go on side by side in the voice server and the service has a test of its own, which is not this program's.

### What it changes in ADR 0060

- **How the ayah travels** is added: as words on the reciter in the live's room, so that what ADR 0059 lets the room's word hold does not change.
- **"Nothing is added to the app"** becomes: no model and no library, but the reading of those words.
- **A person's word holds until the engine has agreed once.**
- Its two questions stay the owner's. The path adds next to nothing to the 1.5 s of the second.
