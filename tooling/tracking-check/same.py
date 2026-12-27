"""Is another copy the recitation our own ayah times were made for, and do its times agree with ours?

  same.py OURS.json TRUTH_FOLDER      OURS is firebase/functions/src/timings/ali-jaber.json (ADR 0025)

No sound is read: two copies of one recitation, cut or joined differently, have ayahs that begin the same distance
apart. For each surah: how much later ours begin (the middle of its ayahs), and how far the ayahs lie from that,
half of them and nine in ten, in milliseconds. A surah whose ayahs do not agree is another recording, or its times are
wrong in one of the two; it is named and left out of the scores.
"""
import json, os, statistics, sys

ours, truth = json.load(open(sys.argv[1])), sys.argv[2]
if "surahs" in ours: ours = ours["surahs"]
left_out, spread = [], []
print("surah", "ayahs", "ours later by", "half within", "nine in ten within", sep="\t")
for name in sorted(f for f in os.listdir(truth) if f.endswith(".tsv")):
    rows = [tuple(map(int, line.split("\t"))) for line in open(os.path.join(truth, name))]
    starts = {a: f for _, a, f, _ in rows if a > 0}
    mine = {i + 1: a[0] for i, a in enumerate(ours[str(int(name[:3]))]["ayahs"])}
    both = [a for a in starts if a in mine and a > 1] or [1]
    shift = statistics.median(mine[a] - starts[a] for a in both)
    off = sorted(abs(mine[a] - starts[a] - shift) for a in both)
    half, most = off[len(off) // 2], off[min(len(off) - 1, len(off) * 9 // 10)]
    spread += off
    ok = most <= 1500 and len(starts) == len(mine)
    if not ok: left_out.append(int(name[:3]))
    print(int(name[:3]), len(both), round(shift), round(half), round(most), "" if ok else "DOES NOT AGREE", sep="\t")
spread.sort()
print("all\t%d\t\t%d\t%d" % (len(spread), spread[len(spread) // 2], spread[len(spread) * 9 // 10]))
print("left out:", left_out)
