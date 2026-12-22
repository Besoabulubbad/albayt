# 0035 — The voice at other speeds: our own stretching (WSOLA) in place of Media3's Sonic

- **Status:** accepted
- **Date:** 2026-12-22
- **Deciders:** Mohammad Abu Lubad (owner: "for playing speed I think there's problem with voice. It's small but you feel it"), Claude
- **Tags:** audio, android, ios
- **Builds on:** [0024](0024-recitation-playback-media3.md)

## Context and problem statement

The recitation plays at 0.75, 1.25 and 1.5 times its speed, at the same pitch. Media3 does this with Sonic, which was made for speech: it cuts out, or repeats, one period of the voice (2.5 to 15 ms) again and again. At 1.25 times, one period in five goes. On a long مدّ with the echo of a mosque, those many small joins make the voice tremble.

It was measured by running Media3's own Sonic on الفاتحة by علي جابر, and on a sung vowel made at each speed directly, which gives an ideal to compare with. Sonic added up to 7 dB of flutter (12 to 60 Hz) over the ideal.

## Options considered

1. **Keep Sonic.** The speed could move to the phone's own `AudioTrack` (`setEnableAudioOutputPlaybackParameters`), but Android's stretching is Sonic too, and Media3 calls it more device-dependent.
2. **A native library** (Signalsmith Stretch, SoundTouch, Rubber Band). Good quality, but a first native build for every processor type, and SoundTouch (LGPL) and Rubber Band (GPL) carry licence duties.
3. **WSOLA in common Kotlin,** as a Media3 audio processor: overlapping pieces, each taken from where the sound goes on most like the piece before it.

## Decision outcome

**Chosen: option 3.** `VoiceStretcher` (`core:audio`, common) lays down 50 ms pieces, each chosen within 13 ms of where the speed puts it. `SpeedAudioProcessor` gives it to Media3 through the player's `AudioProcessorChain`; at the normal speed it is not active and the sound is untouched. iOS has its own good method: `AVAudioTimePitchAlgorithmSpectral`.

| الفاتحة, error against the original (dB, lower is better) | Sonic: median / worst tenth | Ours: median / worst tenth |
|---|---|---|
| 0.75 | -24.3 / -12.8 | -27.7 / -17.9 |
| 1.25 | -23.8 / -12.6 | -27.8 / -18.6 |
| 1.5 | -18.8 / -8.6 | -23.7 / -14.7 |

### Consequences

- **Good:** less trembling at every speed, most of all in the worst moments.
- **Good:** the sound is in time with the ayahs to within 25 ms at every moment.
- **Bad:** about 300 lines of our own sound code to keep.
- **Neutral:** it takes more of the processor than Sonic: 72 to 120 times faster than real time on the development Mac. Nothing at the normal speed.

### Confirmation

- **`VoiceStretcherTest`:** the length for any input, a held note that stays clean (below -40 dB of other sound), taps heard on time, the same result however the sound arrives, silence, no clipping, separate channels.
- **`SpeedAudioProcessorTest`:** configured, fed, drained and changed as Media3 does it.

## Links

- [Media3 audio processors](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor), [DefaultRenderersFactory](https://developer.android.com/reference/androidx/media3/exoplayer/DefaultRenderersFactory)
