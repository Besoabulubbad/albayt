"""Do the times fit the sound? pauses.py WAV TRUTH.tsv: how many ayahs end on a pause, by loudness alone (no model).

As tooling/recitation-check does it: a tenth of a second is quiet under a twentieth of the loud part's level, and an
ayah's end counts when a quiet tenth lies within 400 ms of it. Prints: surah, ayah ends, those on a pause, and the
sound's length against the last ayah's end.
"""
import array, math, sys, wave

wav, truth = sys.argv[1:3]
with wave.open(wav) as w: rate, data = w.getframerate(), array.array("h", w.readframes(w.getnframes()))
size = rate // 10
level = [math.sqrt(sum(x * x for x in data[i:i + size:4]) / (size / 4)) for i in range(0, len(data) - size, size)]
quiet = sorted(level)[int(len(level) * 0.98)] * 0.05
ends = [tuple(map(int, line.split("\t"))) for line in open(truth)]
on = sum(any(q < quiet for q in level[max(0, e[3] // 100 - 4):e[3] // 100 + 5]) for e in ends[:-1])
print(ends[0][0], len(ends) - 1, on, "%.1f" % (len(data) / rate - ends[-1][3] / 1000), sep="\t")
