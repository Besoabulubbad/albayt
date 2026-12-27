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

## 3 to 5. How well it follows, by what numbers, and where

Running on 27 December 2026, on recordings from mp3quran.net. Nothing is said here until it is whole.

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
