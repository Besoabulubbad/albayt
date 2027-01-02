# 0074. A clip is made on the phone, in the app's own pictures, over mp3quran.net's recitation

- **Status:** accepted
- **Date:** 2027-01-02
- **Deciders:** the owner (a verse may leave as a video, and whose sound it has: [ADR 0067](0067-round-6-study-wallpapers-and-clips.md)); engineering for the rest

## Context

The last of round 6 (V1 to V6) lets a person make a short video of ayahs: the verse in its printed letters, a recitation, and each word lit as it is said. Three things had to be settled: where the sound and the time of each word come from, how a phone makes the film, and how we know that what is lit is what is heard.

The recitation the app plays is Quran Foundation's. Its terms let it be heard in the app and not handed on, and its times are of ayahs.

## Decision

**The sound is علي جابر's at mp3quran.net,** whose terms let anyone copy it ("All rights are available to everyone, and we allow any visitor or developer to copy any material or use any link on the websites", read 27 December 2026). It also gives the time of each word.

**The times are a table in the app** (`core/clip`, `files/times.bin`, 281 KB), made by `tooling/clip-times`. For every ayah it holds where it begins and ends in its surah's file, and when each word is said, a word said again included. Where an ayah begins and ends is measured in the sound and not taken from the times: by the times alone one ayah in ten would be cut in the middle of a voice.

**The phone asks for the clip's own part of the file and no more,** when the person says so, and only from the file the table is of: one of another length is refused. What came stays in the app's cache, 40 MB at most, and the phone may clear it.

**The film is made on the phone by the phone's own coders** (`MediaCodec`, `MediaMuxer`): H.264 at 30 pictures a second and AAC, in an mp4. No library is added, no server is asked, and nothing of a clip leaves the phone but by the person's own press.

**One drawing makes the page's picture and the film's** (`ClipStage`, `core:designsystem`), so what is seen before is what is made.

**Every new picture is read back from the phone's graphics and compared with what was drawn.** One that is not the same fails the film, which says so. A film whose words had stopped would be worse than none, and a phone was seen to do that in silence ([testing/clips.md](../testing/clips.md)).

**A clip is handed over by an address for that one file** (`FileProvider`, its own authority), readable by the app that is chosen. «احفظ في هاتفك» puts it in the phone's videos, which needs no permission since Android 10; before it, the button is not there.

**A clip is a sound like the others** (`Sound.Clip`): it takes its turn with the recitation, the radio and a live ([ADR 0058](0058-the-live-beside-the-apps-other-sounds-and-off-the-screen.md)).

## Consequences

- The app talks to one more server. The privacy pages say so: it sees the connection's address and which part of which surah was asked for.
- If mp3quran.net changes a surah's file, clips of that surah stop with a word and do not go wrong. The table is then made again and goes with a version.
- `androidx.core`'s `FileProvider` is used for the first time.
- Android alone makes clips. On the iPhone «شارك» goes on giving text, until its side is built with the rest of the iPhone's.
- Nothing about clips is counted until the tracking plan names it.

## Alternatives considered

- **The recitation the app already has.** Rejected: its terms do not allow it to be handed on.
- **Making the film on a server.** Rejected: it would know who makes a clip of what, cost money, and need a connection.
- **Media3's Transformer.** It makes a film from media and effects. Ours has no film to begin from, only pictures drawn by the app, and two coders and a muxer do that without a new library.
- **Trusting the graphics,** as such code usually does. Rejected after the film that stood still.
