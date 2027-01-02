"""Holds a reciter's table to the sound by another reading than the one that made it (docs/testing/recitation.md).

  python3 -I held.py <table.bin> <folder>
                                               the folder `times.py` fetched and measured, with the word times beside
                                               (NNN.word.json, from api.mp3quran.net/.../word-timings)

It says how many bounds stand in a voice though a quieter place is near, and how many ayahs are without the start of
their first word or the end of their last. Both must be 0. Where no quieter place is near, the reciter joins the two
ayahs: that is heard, is no fault of the table, and is counted apart.
"""
import array, json, sys

STEP = 10  # ms of each loudness
LOUD = 0.25  # of the ayah's own voice
NEAR = 200  # ms on each side of a bound in which a quieter place is looked for
EARLY, LATE = 350, 600  # ms by which a given word time may lie outside its ayah


def main(table, folder):
    data, at = open(table, "rb").read(), 4

    def number():
        nonlocal at
        value = shift = 0
        while True:
            byte = data[at]
            at, value, shift = at + 1, value | (byte & 127) << shift, shift + 7
            if byte < 128:
                return value

    in_voice, cut, joined, bounds = [], [], [], 0
    for surah in range(1, 115):
        loud = array.array("H")
        loud.frombytes(open("%s/%03d.u16" % (folder, surah), "rb").read())
        words = json.load(open("%s/%03d.word.json" % (folder, surah)))["data"]["words"]
        start, ayahs = 0, []
        for _ in range(number()):
            ayah, start, length = number(), start + number(), number()
            heard = sorted(loud[start // STEP : (start + length) // STEP])
            ayahs.append((ayah, start, start + length, heard[int(len(heard) * 0.7)]))

        def around(t):
            near = loud[max(0, t - 2) : t + 3]
            return sum(near) / len(near) if near else 0

        for i, (ayah, start, end, voice) in enumerate(ayahs):
            for bound, other in ((start, i - 1), (end, i + 1)):
                bounds += 1
                at_it = bound // STEP
                if around(at_it) <= LOUD * voice:
                    continue
                under = LOUD * min(voice, ayahs[other][3] if 0 <= other < len(ayahs) else voice)
                under = min(under, 0.8 * around(at_it))
                quieter = any(around(t) <= under for t in range(max(0, at_it - NEAR // STEP), at_it + NEAR // STEP + 1))
                (in_voice if quieter else joined).append((surah, ayah))
            mine = [w for w in words if w[0] == ayah]
            if mine and (mine[0][2] < start - EARLY or mine[-1][3] > end + LATE):
                cut.append((surah, ayah))
    assert at == len(data), "the table goes on"
    print(bounds, "bounds; in a voice:", len(in_voice), in_voice[:20], "; words cut:", len(cut), cut[:20], "; joined:", len(joined), joined[:20])
    sys.exit(1 if in_voice or cut else 0)


if __name__ == "__main__":
    main(*sys.argv[1:])
