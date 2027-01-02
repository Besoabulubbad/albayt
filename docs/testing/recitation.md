# Testing the reciters' times and files

What must never happen: an ayah lit while another is heard; an ayah whose first or last word is cut when it is heard alone; a surah that is missing or is another recitation's. This page says how each is proven for a reciter of [ADR 0076](../adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md). علي جابر's own times and files are checked by `tooling/recitation-check` ([quran.md](quran.md)).

## Before a recitation is chosen

`tooling/reciter-times/times.py look` reads the times alone and says where an ayah is heard twice, left out or out of its order, and where more than six seconds lie between two. A recording made in prayer shows itself here.

## Before its table is taken

| What | How | محمد أيوب, 2 January 2027 | محمود خليل الحصري, 2 January 2027 | سعد الغامدي, 2 January 2027 |
|---|---|---|---|---|
| The 114 files are whole | Every frame of each is read: one rate from its start to its end, nothing between two frames, no table of its own | 114 of 114, at 96 kbps and 22,050 Hz | 114 of 114, at 128 kbps; 021 is at 48,000 Hz, the others at 44,100. 021 and 031 begin with a table of their own ("Info"), which the player passes over | 114 of 114, at 96 kbps and 22,050 Hz |
| Every ayah is there, once, in order | The table's ayahs against our own text's | 6,236 of 6,236 | 6,236 of 6,236. He says 37:151 twice in a row: one in the table, as long as both | 6,236 of 6,236. He says ten twice in a row (16:109, 21:50, 23:102, 36:26, 37:143, 39:39, 40:71, 43:77, 85:15, 90:13): each is one in the table, as long as both |
| No ayah begins or ends in a voice | Each bound is put in the silence that is nearest to where the given times say it is. Then the table is read back beside the sound by another script (`held.py`): at each of its 12,472 bounds the 50 ms around it are not louder than a quarter of the ayah's own voice | 0 in a voice. The times as they were given had 180 of 6,234 in one | 0 in a voice, but for the one between 37:151 and 152, which he joins: no silence is there, and the given time is kept (`held.py` counts it as joined). The given times had 134 in one | 0 in a voice where a quieter place is near. His voice rings on: at 835 places only an echo lies between two ayahs, and they are divided at its quietest. At 245 he joins them, and the given time is kept. Of the others, the given times had 182 in a voice, 3 of them by more than 300 ms |
| No word is cut | The same script: the first word of each ayah, by the given word times, does not begin more than 350 ms before the ayah, and its last does not end more than 600 ms after it | 0 | 0 | 1, looked at: 5:10. His voice stops, 300 ms are silent and the next ayah begins, all before the given end of its last word. The table has the silence, and the given time is 650 ms late |
| The player goes where it is sent | Media3's own reader of the files, asked for four places in each, and the place in the file it answers with against the place the file's one rate gives | The files have one rate and no table of their own | 49 ms off at the most, in 031; within 6 ms in the 112 without a table | The files have one rate and no table of their own |

## With every change

- `ReciterTablesTest` reads each table in the app: every ayah once and in order, none beginning before the last one ended, none under a second, and the last one ending inside its file by the file's size.
- `RecitersTest`, `RecitationDownloaderTest`: the change of reciter while one plays, is paused or has ended; the other place when one does not answer; a file of another size refused; each reciter's surahs their own.

## Before every version

`python3 -I tooling/reciter-times/times.py check muhammad-ayyub/r1 recitation-muhammad-ayyub-r1 MUHAMMAD_AYYUB`, and the same for `mahmoud-husary/r1 recitation-mahmoud-husary-r1 MAHMOUD_HUSARY` and `saad-ghamdi/r1 recitation-saad-ghamdi-r1 SAAD_GHAMDI`, asks mp3quran.net and our own copy for the size of all 114 files and holds them to the app's.

Then by hand, on the emulator: a surah heard and its ayahs followed by eye; the reciter changed while it plays; mp3quran.net out of reach, and the sound going on from our copy; a surah downloaded and heard with no connection.

**Done on 2 January 2027, on an emulator** whose names were answered by a small server of ours, so that one host at a time could be taken away:

- علي جابر changed for محمد أيوب in the middle of البقرة ٥: the sound went on from the start of that ayah (62,563 ms, and the table says 62,540) in under a second.
- mp3quran.net out of reach before النساء ٣ was asked for: tried for three seconds, then our copy, and the ayah was heard about five seconds after the press.
- mp3quran.net taken away in the middle: nothing was heard of it, since the phone holds about two minutes ahead.
- Both out of reach: «لا اتصال الآن.» after the quiet tries, the ayah still lit, and play went on from it when they were back.
- الفاتحة and البقرة downloaded from our copy: byte for byte the originals. In airplane mode البقرة ٤ was heard from the phone at once.
- A surah of علي جابر asked for while one of محمد أيوب was coming: both came, each in its own place.

**The whole Quran, going round, the same day:** «استمع» on الناس ٥ with nothing chosen: after the last ayah الفاتحة was heard from its beginning within two seconds, and the page turned from 604 to 1.

**محمود خليل الحصري, the same day:** changed to in the middle of البقرة ٤, the sound went on from the start of that ayah. الصافات ١٥٠ and on, followed by the clock: ١٥١ stood lit through both sayings (1,706,450 to 1,724,706 ms), then ١٥٢; «السابقة» went to ١٥١'s first saying and from there to ١٥٠, and «التالية» back. His station was 1.6 s behind the true time.

**سعد الغامدي, the same day:** البقرة ٤ heard and lit. البلد ١٢ and on, a picture about every 0.7 seconds: ١٣ stood lit in five of them, through both sayings, and then ١٤. His station was half a second behind the true time.

## The reciter's station

[ADR 0077](../adr/0077-a-station-for-each-reciter.md). `ReciterTablesTest` holds the station's table to the reciter's times, surah by surah: on air from the file's beginning to its last ayah's end. `MoreStationsTest` plays two stations over a made-up engine: another is joined where the air is, with its own file, and it is one listening; a place that does not open leaves it to the other; one that opens from neither is said to need a connection when the phone has none. `StationSoundTest` holds the time to the host's own `Date`, asked for once, of the file's own address, and never for a surah on the phone.

On 2 January 2027, on an emulator with the sound off: changed while it was heard, the radio was on محمد أيوب's سورة الأعراف at the second its table gives, 1.4 to 1.7 seconds behind the phone's clock in three looks, the bar being 2. The Mushaf opened from it lit the ayah on air. The station was kept when the app was closed and opened. In airplane mode the radio said that it needs a connection, and it was heard again with the next press once there was one.

## Not known

- Nobody has listened to a whole recitation against the page. What is measured is where the voice stops, and that the given times name the ayah between two stops.
- Where a reciter joins two ayahs, how near the given time is to the place where one becomes the other. At the places that have a silence, it lay in it or within 300 ms of it at all but three.
- Whether the sound begins as soon on a real phone's own network as it does here.
