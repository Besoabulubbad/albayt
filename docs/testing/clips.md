# Testing a clip of ayahs

A clip leaves the app and is seen where nobody can mend it. So what must never happen is: a word of the Quran missing, cut or out of its place; a word lit that is not the one heard; an ayah cut in the middle of a voice; a film that stands still or ends early. This page says how each is proven ([the page](../specs/screens/clip.md), [ADR 0074](../adr/0074-a-clip-is-made-on-the-phone-from-mp3qurans-recitation.md)).

## What the tests prove

| What | Over | Where |
|---|---|---|
| Every word of every ayah has its time, in its order, and no time is of another word | all 6,236 ayahs, 77,432 words, against the app's own Quran | `ClipTableTest`, with every check |
| The ayahs of a surah do not run into each other, no word is outside its ayah, and no ayah alone is longer than a clip may be (the longest is 134.8 s) | the whole table | `ClipTimesTest`, with every check |
| A clip has every word once, in its order, inside its room, none on another, no mark at the head of a line of ours, and nothing else written there | all 6,236 ayahs, each in three shapes, set in the open, inside the arch and as its page has it, in the page's fonts and in the fallback: 112,248 settings | `WholeQuranInClips`, with `-PpageCheck=true`; eleven hard runs of ayahs (`ClipSettingTest`) with every check |
| Only the clip's part of a file is asked for, only from the file the times are of, with nothing about the person in the request; a part cut short, damaged or without room is not kept | planted answers | `ClipSoundsTest` |
| Whose turn it is to be heard; that nothing of a clip stays in the app once its page is left, and that one that was sent stays for the app it was sent to | | `ClipsTest` |
| The page in all its states | | `ClipViewModelTest`, `ClipScreenTest`, the pictures of `feature/clip` |

The pictures themselves are looked at: `ClipLookTest` writes clips of chosen ayahs, in every design and shape, to the folder `ALBAYT_CLIPS` names.

## The film, which only a phone can make

The phone's coders are not in a test on a computer. So on an emulator, before a version that changes the making, films are made, taken to the computer and measured. What was found on 2 January 2027 (Android 17, arm64):

- **Form:** 1080 × 1920, 1080 × 1080 or 1920 × 1080, H.264 at 30 pictures a second, AAC at 44.1 kHz. الفاتحة ١ is 8.6 s and 1.3 MB, البقرة ١٥٢–١٥٣ is 19.9 s and 3.7 MB, البقرة ٢٨٢ (the longest ayah) is 136.8 s and 25 to 35 MB, made in about half a minute.
- **The sound is the recitation's,** compared with the source in five places along the longest film: the same distance in all five, so it does not drift.
- **The coder's own silence is measured and given back.** Android's AAC coder puts 2,048 samples of silence before the sound, 46 ms, and the decoder takes 12 away. The pictures wait for the sound by what is left. A word is lit 0 to 45 ms after it begins to be heard; a picture lasts 33.
- **The colours** are within one step of what was drawn.
- **Left and come back to.** With the app left midway, a second window of it opened and closed, and the film gone on with, its pictures stood still while its sound went on, and the graphics reported no fault. Two things came of it: every new picture is read back and compared, which fails such a film; and after a pause the drawing begins anew, which mends it. البقرة ٢٨٢ made through that interruption has 184 changes of picture, as the one made without it.

To do it again: make a clip, take it with `adb`, then `ffprobe` for its form; its sound against the same part of the source for the distance; and the changes of picture (`ffmpeg -vf "select='gt(scene,0)'"`) against an uninterrupted film of the same ayahs.

## Not yet seen

- A real phone: other makers' coders, and the time a film takes on them.
- A phone before Android 10.
- The film inside the apps people send it to, which make it anew.
