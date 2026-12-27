"""The hard cases of set D, cut and joined from recordings that are at hand (docs/testing/verse-tracking.md).

  hard.py SOUND_FOLDER TRUTH_FOLDER OUT_SOUND OUT_TRUTH SPEECH.wav OTHER_VOICE.wav

SOUND_FOLDER holds 002, 055, 067 and 077 (.wav, 16 kHz, one channel) and TRUTH_FOLDER their times. An ayah is cut from its
beginning to its own end, with a breath after it, and each case is known by how it was built. SPEECH is ordinary speech, OTHER_VOICE any
second voice. A truth file's first line is the range the live is held to.
"""
import array, os, sys, wave

sound, truth, out_sound, out_truth, speech, other = sys.argv[1:7]
RATE, BREATH = 16000, 400
os.makedirs(out_sound, exist_ok=True); os.makedirs(out_truth, exist_ok=True)


def read(path):
    with wave.open(path) as w:
        assert (w.getframerate(), w.getnchannels(), w.getsampwidth()) == (RATE, 1, 2), path
        return array.array("h", w.readframes(w.getnframes()))


def words(n):
    """When each word of each ayah is said, from the times' own file: {(ayah, word): (from, to)}."""
    rows = [tuple(map(int, line.split("\t"))) for line in open("%s/words/%03d.tsv" % (truth, n))]
    return {(a, w): (f, t) for a, w, f, t in reversed(rows)}


def surah(n):
    rows = [tuple(map(int, line.split("\t"))) for line in open("%s/%03d.tsv" % (truth, n))]
    first = {}
    for s, a, f, t in rows:
        if a > 0 and a not in first: first[a] = (f, t)
    return read("%s/%03d.wav" % (sound, n)), first


SURAHS = {n: surah(n) for n in (2, 55, 67, 77)}
SPEECH, OTHER = read(speech), read(other)


def ayahs(n, a, b): return [("ayah", n, x) for x in (range(a, b + 1) if a <= b else range(a, b - 1, -1))]


def build(name, span, parts, under=None):
    made, rows, said = array.array("h", [0] * RATE), [], 0
    for kind, *what in parts:
        start = len(made) * 1000 // RATE
        if kind == "quiet": made.extend([0] * (RATE * what[0])); continue
        if kind == "speech": made.extend(SPEECH[said * RATE:(said + what[0]) * RATE]); said += what[0]; continue
        if kind == "piece":  # some words of an ayah inside the talk: no ayah of the recitation
            n, a, first, last = what; at = words(n)
            made.extend(SURAHS[n][0][at[a, first][0] * RATE // 1000:at[a, last][1] * RATE // 1000]); continue
        n, a = what; data, times = SURAHS[n]
        # To the ayah's own end, and then a breath: up to where the next begins, a trace of its first sound may stay.
        made.extend(data[times[a][0] * RATE // 1000:times[a][1] * RATE // 1000])
        rows.append((n, a, start, len(made) * 1000 // RATE))
        made.extend([0] * (RATE * BREATH // 1000))
    if under:
        for i in range(len(made)):
            made[i] = max(-32768, min(32767, made[i] + int(OTHER[i % len(OTHER)] * under)))
    with wave.open("%s/%s.wav" % (out_sound, name), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes(made.tobytes())
    with open("%s/%s.tsv" % (out_truth, name), "w") as t:
        print("# range", *span, sep="\t", file=t)
        for row in rows: print(*row, sep="\t", file=t)


MULK, RAHMAN = (67, 1, 67, 30), (55, 1, 55, 78)
build("repeats-an-ayah", MULK, ayahs(67, 1, 4) + ayahs(67, 4, 4) * 2 + ayahs(67, 5, 12))
build("goes-back-three", MULK, ayahs(67, 1, 9) + ayahs(67, 6, 15))
build("leaves-one-out", MULK, ayahs(67, 1, 8) + ayahs(67, 10, 18))
build("jumps-in-the-range", MULK, ayahs(67, 1, 6) + ayahs(67, 20, 30))
build("jumps-back-in-the-range", MULK, ayahs(67, 15, 24) + ayahs(67, 2, 10))
build("quotes-from-outside", MULK, ayahs(67, 1, 6) + ayahs(2, 255, 255) + ayahs(67, 7, 15))
build("goes-elsewhere-and-stays", MULK, ayahs(67, 1, 6) + ayahs(2, 1, 12))
build("begins-in-the-middle", MULK, ayahs(67, 13, 26))
build("begins-in-the-refrains", RAHMAN, ayahs(55, 45, 62))
build("jumps-among-the-refrains", RAHMAN, ayahs(55, 14, 25) + ayahs(55, 53, 65))
build("a-refrain-said-three-times", RAHMAN, ayahs(55, 26, 28) + ayahs(55, 28, 28) * 2 + ayahs(55, 29, 36))
build("jumps-among-the-refrains-of-77", (77, 1, 77, 50), ayahs(77, 1, 15) + ayahs(77, 34, 50))
build("quiet-for-a-minute", MULK, ayahs(67, 1, 6) + [("quiet", 60)] + ayahs(67, 7, 14))
build("speaks-for-half-a-minute", MULK, ayahs(67, 1, 6) + [("speech", 30)] + ayahs(67, 7, 14))
# The owner's case: he stops and explains for minutes, with pieces of ayahs in what he says, then goes on. Here the
# talk is a made voice and the pieces are recited; pieces said in a speaking voice are for our own reciters to record.
talk = [("speech", 25), ("piece", 67, 3, 1, 5), ("speech", 20), ("piece", 2, 255, 1, 6), ("speech", 25),
        ("piece", 67, 14, 1, 4), ("speech", 15), ("piece", 55, 60, 1, 5), ("speech", 30), ("piece", 2, 30, 1, 7),
        ("speech", 25), ("piece", 67, 5, 1, 6), ("speech", 20)]
build("stops-to-explain", MULK, ayahs(67, 1, 5) + talk + ayahs(67, 6, 12))
build("stops-to-explain-in-the-refrains", RAHMAN,
      ayahs(55, 1, 16) + talk[:3] + [("piece", 55, 40, 1, 4)] + talk[4:7] + ayahs(55, 17, 28))
build("a-second-voice-under-him", MULK, ayahs(67, 1, 14), under=0.25)
build("a-second-voice-half-as-loud", MULK, ayahs(67, 1, 14), under=0.5)
print("made")
