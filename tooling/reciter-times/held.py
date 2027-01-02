"""Holds a reciter's table to the sound by another reading than the one that made it (docs/testing/recitation.md).

  python3 -I held.py <table.bin> <folder> [<surah>:<ayah> ...]
                                               the folder `times.py` fetched and measured, with the word times beside
                                               (NNN.word.json, from api.mp3quran.net/.../word-timings)

An ayah named after the folder is one the reciter joins to the next with no silence between them: heard, and known.
It says how many bounds stand in a voice, and how many ayahs are without the start of their first word or the end of
their last. Both must be 0.
"""
import array, json, sys

STEP = 10  # ms of each loudness
LOUD = 0.25  # of the ayah's own voice
EARLY, LATE = 350, 600  # ms by which a given word time may lie outside its ayah


def main(table, folder, *joined):
    data, at = open(table, "rb").read(), 4

    def number():
        nonlocal at
        value = shift = 0
        while True:
            byte = data[at]
            at, value, shift = at + 1, value | (byte & 127) << shift, shift + 7
            if byte < 128:
                return value

    in_voice, cut, bounds = [], [], 0
    for surah in range(1, 115):
        loud = array.array("H")
        loud.frombytes(open("%s/%03d.u16" % (folder, surah), "rb").read())
        words = json.load(open("%s/%03d.word.json" % (folder, surah)))["data"]["words"]
        start = 0
        for _ in range(number()):
            ayah, start, length = number(), start + number(), number()
            end = start + length
            heard = sorted(loud[start // STEP : end // STEP])
            voice = heard[int(len(heard) * 0.7)]
            for bound, pair in ((start, ayah - 1), (end, ayah)):
                near = loud[max(0, bound // STEP - 2) : bound // STEP + 3]
                bounds += 1
                if "%d:%d" % (surah, pair) not in joined and near and sum(near) / len(near) > LOUD * voice:
                    in_voice.append((surah, ayah))
            mine = [w for w in words if w[0] == ayah]
            if mine and (mine[0][2] < start - EARLY or mine[-1][3] > end + LATE):
                cut.append((surah, ayah))
    assert at == len(data), "the table goes on"
    print(bounds, "bounds; in a voice:", len(in_voice), in_voice[:20], "; words cut:", len(cut), cut[:20])
    sys.exit(1 if in_voice or cut else 0)


if __name__ == "__main__":
    main(*sys.argv[1:])
