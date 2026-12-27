# The recitation followed by itself: the first trial

27 December 2026. What was found of the engine that would listen to a reciter and say where he is, before anything of it enters the app. The measure is [testing/verse-tracking.md](../testing/verse-tracking.md); the tools are in `tooling/tracking-check`.

**What went wrong first, and was undone.** The trial began by replaying علي جابر's recitation from `download.quranicaudio.com`, the files the app plays: seven surahs (1, 55, 56, 77, 78, 109 and 112). Quran Foundation's terms were read only after that, for the second set of recordings, and they forbid evaluating a model on their content. Everything was stopped, and the recordings, the engine's reports of them and every score were deleted. Nothing below comes from them. The owner's word on it, the same day: علي جابر's recordings were open for any use before the Foundation had them. That is his statement; it was not checked here, and it was not needed: the trial takes the recitation from another source, whose terms allow it.

## 1. May we use it?

**Yes, by its authors' licence, and with one setting it sends nothing.** Nothing needs an account, money, or terms to accept. One of the sets its models were trained on may carry terms its authors did not see: "Not settled", below.

**What was read.** Tilawa, `github.com/yazinsai/tilawa`, at the tag `v3.0.0` (24 December 2026), and the package `@tilawa/core` 3.0.0 as npm gives it. The testing page read 2.5.1. Version 3 has new models and is the one to try: 2.x says that its alphabet, its models' output and a rule of its engine were "informed by" another project's description (Quran Lab, whose own licence binds what is made from it), and 3.0.0 says all three are removed.

| | Its licence | Where it says so |
|---|---|---|
| The code | MIT | `LICENSE`; `package.json` |
| Both models of version 6 | MIT: "The MIT licence covers the `@tilawa/core` 3.x TypeScript/native SDK code and both Tilawa v6 ONNX models" | `NOTICE.md` |
| The reference text | The Tanzil Uthmani text, CC-BY-3.0, copied verbatim with its source named. It is the text our own data is checked against | `NOTICE.md`; the file's own `copyright` |
| How each word is said | Made with `quran-transcript` 0.6.4, MIT | The same |
| ONNX Runtime, which runs the models | MIT | Its `package.json` |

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

**What it can send, read in the code.** Three things and no other, all to `tilawa.dev`:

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

So nothing of ours has reached its authors. The models were taken from the project's release on GitHub, not from their site.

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

All of it: the engine's own reports, handed to `:core:tracking`, held to the range that is recited, with the reciter naming his first ayah as he does in a live. "Wrong" is any ayah on the wheel other than the one being recited, but for the one just over, for no more than five seconds, while the wheel follows; and a wheel that says it is not sure, on an ayah that was right when it came to it, is "held". The two columns are the rule as it stood (one lock is enough for the next ayah) and as it is proposed (two locks, each of 0.6).

| Measure | Bar | One lock | **Two locks** |
|---|---|---|---|
| **Set A:** علي جابر, the whole Quran, 24.6 hours | | | |
| Wrong ayah, in an hour | 10 s | 0.5 s | **0.1 s** (1.6 s in all) |
| Longest at once | 5 s | 6.1 s | **0.8 s** |
| False jumps | none | 4 | **none** |
| An ayah's mark after it begins: half; nine in ten | 2 s | 0.5; 0.7 s | **1.5; 2.1 s** |
| A word's mark after it begins: half; nine in ten | | 0.5; 0.7 s | **0.5; 0.8 s** |
| Following (right, or just behind) | 95% | 99.6% | **98.9%** |
| Ayahs never shown, of 6,242 recited | | 24 | **110** |
| **Set B:** six other reciters, ten surahs each, 7.5 hours | | | |
| Wrong ayah, in an hour: the best and the worst of the six | 10 s | 0 to 46.2 s | **0 to 4.3 s** |
| Longest at once | 5 s | 21.4 s | **2.8 s** |
| False jumps | none | 29 | **none** |
| An ayah's mark: nine in ten | 2 s | 0.7 s | **1.9 to 3.3 s** |
| Following: the least and the most | 95% | 96.7 to 99.7% | **91.6 to 99.3%** |
| **Set D:** 18 hard cases, 59 minutes | | | |
| Wrong ayah, in an hour | 10 s | 520 s | **10.7 s** |
| Longest at once | 5 s | 175 s | **4.5 s** |
| False jumps | none | 17 | **none** |

- **What it misses, with two locks:** an ayah's mark is later than the bar allows (2.1 s for set A, up to 3.3 s for one reciter of set B), and four of the six reciters of set B are followed for less than 95% of the time (91.6 to 93.9%). When it does not follow, it holds and says so. A bar is not loosened without an ADR: these two are open.
- **Which ayahs are passed over:** 89 of the 110 have four words or fewer. The second word that proves an ayah is then often the next ayah's.
- **The reciters of set B,** chosen because none of the sets the engine's authors name has them, by their codes at mp3quran.net: `moeedh-harthi`, `zaki-daghistani`, `shirzad-taher`, `rami-duais`, `jamaan-osaimi` and `ahmad-hawashi`; surahs 1, 12, 36, 55, 67, 77, 87, 97, 109 and 112. The numbers were chosen on set A and set D alone, before these were heard.
- **Alone, with no first ayah named and no range,** over the whole Quran: the same 0.1 s an hour wrong, no false jump, and the first place within 15.2 s for nine surahs in ten. The bar is 8 s. In a live the reciter names his first ayah, so nobody waits for it.
- **Changed sound** (الرحمن, الملك and المرسلات; two locks): no wrong ayah at all in any of these: noise at 20, 10 and 5 dB under the voice, echo, a phone held far, clipping, a Bluetooth headset's narrow sound, speeds of 0.8, 1.25 and 1.5, and Opus at 32 kbit/s with none, 1% and 5% of its packets lost. Echo costs the most: 13 ayahs of 158 not shown, in place of 3.

**The hard cases, with two locks**

| Case | What the wheel does |
|---|---|
| **He stops to explain for three minutes, with pieces of ayahs in his talk, and goes on** (the owner's case; twice, once among الرحمن's refrains) | Holds the ayah he stopped at throughout, and follows again when he goes on. No wrong ayah. With one lock it stepped one ayah ahead and stood there for 175 s |
| Half a minute of talk; a minute of silence | The same: no wrong ayah |
| An ayah said again three times; back three ayahs; an ayah left out; begins in the middle | Follows. No wrong ayah |
| A jump inside the range, ahead or back | Follows, with 0.4 s wrong at most |
| A jump from one refrain to another of the same words (الرحمن, المرسلات) | Up to 4.1 s wrong: the words are the same, and only what comes after tells them apart |
| Leaves for another surah and stays there, held to his range | Holds, with 4.5 s wrong as he leaves; a moderator is told |
| Quotes an ayah from elsewhere, held to his range | Holds until he is back. No wrong ayah |
| A second voice under him, a quarter as loud, and half as loud | Loses him: holds for 56% and 88% of the time. No wrong ayah |

**What this does not show**

- **The talk is a made voice** (the Mac's own Arabic voice, saying ordinary sentences), and the pieces of ayahs in it are recited. A person quotes in a speaking voice; that is recording 11 of part 6.
- **Every recording here was made well,** and علي جابر's may be among those the engine learnt from. Our reciters on their own phones are what a live hears, and nothing here stands for them.
- **The times are mp3quran.net's own,** measured on its files; it does not say how. Against the times we checked ourselves (ADR 0025), 103 of the 114 surahs agree, half of a surah's ayahs within about 0.13 s; there 0.8 s in 15.5 hours was wrong. The other eleven (2 to 6, 9, 12, 15 to 17, 35) are another cut or another recording, so ours cannot vouch for theirs; there it was 0.8 s in 9.1 hours. The engine, which knows neither, comes to the ayahs half a second after those times in both groups (0.5 and 0.6 s in the middle surah, with one lock). By loudness alone 4,490 of set A's 6,239 ayah ends lie on a pause; for four of set B's six reciters that check says little, since they or their rooms leave no quiet between ayahs.
- **Lost packets were cut to silence,** which is harsher than a voice server's client. The sound was not sent through our voice server.

## 4. What the numbers must be

**`TrackingNumbers(followsAhead = 8, followsBack = 3, followsConfidence = 0.5, jumpConfidence = 0.8, jumpLocks = 2, quietAfter = 15 s, lateWithin = 0, newAyahLocks = 2, newAyahConfidence = 0.6)`.** The last two are new, and their value in the code is still one lock: nothing changes until the ADR says so.

- **What was found.** At the first sound after an ayah's end the engine often says that it is locked on the next ayah's first word, and says it with a confidence of up to 0.99, also when that sound is talk, or an earlier ayah, or another surah. At the second word a guess has fallen away (0.45, then 0.00) and the truth has not.
- **No confidence alone mends it.** With one lock and 0.5 the wheel is wrong for 520 s an hour of set D. At 0.9 that is still 179 s, and clean recitation is no longer followed (563 ayahs not shown in 38 surahs).
- **Two locks do,** from 0.6 up. At 0.5 one false jump is left; at 0.8 three times as many ayahs are passed over. Three locks are slower (nine in ten within 3.4 s) and no safer.
- **What it costs is about a second** at each ayah, and the shortest ayahs. A word inside an ayah is marked as soon as before.
- **How far the other numbers matter:** following 8 or 12 words ahead, and 3 or 8 back, hardly changes the marks. The engine was never silent for longer than 9.3 s in 11.5 hours of recitation, so 15 s without a word means that it stopped.
- **Tuned on 18 cases built from one voice.** Set B, which it had not heard, holds it. Set C is owed.

## 5. Where it should listen

**On the Mac, beside the voice server.**

| | On the Mac | On the reciter's phone |
|---|---|---|
| Measured | At a live's own pace: 8% of one core and 170 MB, 0.33 s at its slowest for a tenth of a second of sound, on this Mac with the voice server running and other work beside it. Memory after 104 minutes of البقرة: 270 MB, not growing | Nothing. Its authors call the phone libraries experimental |
| What it hears | The voice server's sound: Opus with up to 5% lost made no difference above | The microphone itself |
| What the app gains | Nothing | About 42 MB of models and a library that runs them |
| If it fails | The voice goes on; the wheel holds; a person moves it | It shares the reciter's phone with his voice and his page |
| An iPhone, a phone, a desk | One and the same | Three libraries |

- **Not measured:** the whole path. Nothing here joined a room of the voice server and heard it from there; the sound was compressed and cut by script. A lost Mac takes the voice too, so this adds no new way to fail.
- **The iPhone and the phones stay possible later:** the rules do not know where the engine listens.

## 6. What only our own reciters can show

Set C and the deliberate mistakes of set D, for one person and one evening: about an hour in fourteen recordings. It is written to be sent as it is. A second and a third person, with another phone and another pace, come after the first has been scored.

- **Why these.** Our reciters' voices, rooms and phones are what a live will hear, and no recording made in a studio has them. The mistakes are recitation as it happens in a live; made by the reciter himself, nothing has to be cut out of anyone's recording.
- **Recording 11 is the owner's own case** (27 December 2026): a reciter who stops to explain for minutes, with pieces of ayahs inside his speech, and goes on. While he talks the wheel must stay where he stopped.
- **What is true in each is known by its order.** The time each ayah begins is then marked by a tool and corrected by ear.
- **Where they are kept:** on the owner's Mac, outside the repository, under a name that is not the reciter's. They are not uploaded. A recording is deleted when its reciter asks.

> السلام عليكم. نجرّب في «البيت» أن يتبع التطبيق القارئ بنفسه أثناء البث ، ونحتاج صوتك لنعرف أين يخطئ التطبيق. التلاوة كلها نحو ساعة ، في جلسة أو جلستين.
>
> **ما يحدث لصوتك.** يبقى على جهاز صاحب البيت وحده ، ولا يُنشر ولا يُرفع إلى أي مكان ، ولا يُستعمل إلا في هذه التجربة ، ويُحذف متى طلبت. إن وافقت فاكتب لنا: «أوافق أن تُجرَّب تلاوتي على هذا الشرط.»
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
