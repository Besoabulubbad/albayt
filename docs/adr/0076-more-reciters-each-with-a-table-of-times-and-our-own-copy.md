# 0076. More reciters: each with a table of times in the app, heard from mp3quran.net and downloaded from our own copy

- **Status:** accepted
- **Date:** 2027-01-02
- **Deciders:** the owner (which reciters, one with each update, played online from a service and downloaded from files of our own); engineering for the rest
- **Extends:** [ADR 0007](0007-recitation-audio-quran-foundation.md) and [ADR 0034](0034-recitation-downloads.md), which hold for علي جابر as they were

## Context

The app has one reciter, علي جابر, whose files and times come from Quran Foundation through our `recitation` function. The owner named ten more, and asked that we depend less on any one provider. Quran Foundation has two of the ten, and its terms do not let its files be kept anywhere but on the phone of whoever asked. mp3quran.net has eight, and its terms let anyone copy them ("All rights are available to everyone, and we allow any visitor or developer to copy any material or use any link on the websites", read 2 January 2027).

Each ayah is lit as it is recited, so a reciter needs the time at which every ayah begins and ends, and the times must be of the very file that is heard.

## Decision

**A reciter is added from mp3quran.net, one with each version.** The first is محمد أيوب, the second محمود خليل الحصري, the third سعد الغامدي. علي جابر's recitation stays as it is, with Quran Foundation, and is what is heard until the person chooses.

**The times are a table in the app** (`core/audio`, `files/<reciter>.bin`, 37 KB for محمد أيوب), made by `tooling/reciter-times`. Where an ayah begins and ends is measured in the sound: the times mp3quran.net gives say only where to look for the silence. Nothing is asked of a server of ours to hear such a reciter.

**A surah is heard from mp3quran.net,** which answers soonest. **It is downloaded from our own copy,** the same files byte for byte, kept as a release of this repository on GitHub that is not a version of the app and is never the latest one.

**Each place stands in for the other.** With a connection there, a surah that does not come from one is asked of the other, from the start of the ayah where the sound stopped, before anything is said to the person.

**A file of another size is not taken for the one the table was made from** when it is downloaded. Before each version `times.py check` asks both places for the size of all 114.

**The choice is one for the whole app,** kept on the phone: «القارئ» in «إعدادات القراءة» and in «التنزيلات», and since 0.45.1 in the player bar and in an ayah's «المزيد». Each reciter has a folder, a queue and a size of their own; what is downloaded of one is never touched by choosing another. The radio does not follow the choice: each reciter has a station, which is chosen apart ([ADR 0077](0077-a-station-for-each-reciter.md), which replaced "the radio is علي جابر's station" the same day). A clip is made with علي جابر's voice ([ADR 0074](0074-a-clip-is-made-on-the-phone-from-mp3qurans-recitation.md)).

## Consequences

- The next reciter is a name, a table, 114 sizes, two addresses, and a release with the files. No other code.
- A recording is read from its times before it is chosen: a recording made in prayer says ayahs again and out of order, and is not what a person who follows the page expects. Of محمد أيوب's two, the first has each ayah once and in order, and is the one taken.
- **An ayah said twice in a row is one in the table** (since 0.46.1, for محمود خليل الحصري), from the beginning of its first saying to the end of its last. The player takes each ayah to be heard once, and needs to know nothing of it. A recitation that goes back over more than one ayah is not supported yet: `times.py make` refuses it, and a test refuses such a table.
- **Not every voice stops between two ayahs** (since 0.47.1, for سعد الغامدي). Where only an echo lies between them, they are divided at its quietest place. Where the reciter joins them, the given time is kept, and an ayah heard alone may begin or end with a little of its neighbour. Both are counted for each reciter in [testing/recitation.md](../testing/recitation.md).
- If mp3quran.net puts another file in the place of one, the ayahs would be lit at the wrong time while it is heard from there. `times.py check` finds it by its size; the table is then made again, or the address is changed to our copy.
- mp3quran.net and GitHub see the connection's address and which surah was asked for. The privacy pages say so.
- The app's own licence does not cover the sound. No sound is in the repository's tree.
- The choice is not counted until the tracking plan names it.

## Alternatives considered

- **Quran Foundation for all.** Rejected: it has two of the ten, and its files cannot be copied, so nothing of ours could stand in for it.
- **Playing from our own copy first.** Rejected for now: GitHub answers in about half a second where mp3quran.net answers in under a tenth.
- **A storage service for the files** (Cloudflare R2 was looked at). It answers sooner and costs little, and it is another account to keep. It is the next step if GitHub turns out not to be good enough.
- **The owner's Google Drive.** It keeps the originals safe. It is not made to serve an app's files.
- **The times from mp3quran.net as they are.** Rejected: of محمد أيوب's 6,234 bounds, 432 lie more than 60 ms outside the silence between two ayahs.
