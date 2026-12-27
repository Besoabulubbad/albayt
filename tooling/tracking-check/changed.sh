#!/bin/bash
# The conditions of docs/testing/verse-tracking.md, made of a clean recording: changed.sh IN.wav OUT_FOLDER
# Each changes the sound and not its times, but for the two speeds, whose name says by how much to divide the times.
# Lost packets are 20 ms cut to silence: harsher than a voice server's client, which fills them.
set -euo pipefail
in=$1; out=$2; name=$(basename "$in" .wav); mkdir -p "$out"
make() { local to="$out/$name.$1.wav"; shift; ffmpeg -v error -y -i "$in" "$@" -ac 1 -ar 16000 -c:a pcm_s16le "$to"; }
make speed-0.8 -af atempo=0.8
make speed-1.25 -af atempo=1.25
make speed-1.5 -af atempo=1.5
for db in 20 10 5; do
  make "noise-$db" -filter_complex "[0:a]loudnorm=I=-20,aresample=16000[a];anoisesrc=color=pink:sample_rate=16000:amplitude=1,loudnorm=I=$((-20 - db)),aresample=16000[n];[a][n]amix=inputs=2:duration=first:normalize=0"
done
make echo -af "aecho=0.8:0.7:60|130|250|410:0.45|0.35|0.25|0.15"
make far -af "highpass=f=250,lowpass=f=3400,aecho=0.7:0.6:25|45|80:0.4|0.3|0.2,volume=0.25"
make clipped -af "volume=12dB,alimiter=limit=1:level=false,asoftclip=type=hard"
make bluetooth -ar 8000 -af "lowpass=f=3400"
for loss in 0 1 5; do
  ffmpeg -v error -y -i "$in" -ac 1 -ar 48000 -c:a libopus -b:a 32k -application voip -f ogg - |
    ffmpeg -v error -y -i - -ac 1 -ar 16000 -c:a pcm_s16le "$out/$name.opus-$loss.wav"
  [ "$loss" = 0 ] || python3 -I - "$out/$name.opus-$loss.wav" "$loss" <<'PY'
import array, random, sys, wave
path, loss = sys.argv[1], float(sys.argv[2]) / 100
random.seed(loss)
with wave.open(path) as w: data = array.array("h", w.readframes(w.getnframes()))
for i in range(0, len(data), 320):
    if random.random() < loss: data[i:i + 320] = array.array("h", [0] * len(data[i:i + 320]))
with wave.open(path, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(16000); w.writeframes(data.tobytes())
PY
done
