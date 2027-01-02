"""A reciter's table: where each ayah begins and ends in the files of a whole recitation at mp3quran.net (ADR 0076).

  python3 -I times.py look <recitation> <folder>       the times of every surah, and where an ayah is said again, left
                                                       out or out of order: what to read before choosing a recitation
  python3 -I times.py fetch <recitation> <folder>      the 114 files, whole, beside their times
  python3 -I times.py measure <folder>                 the form of each file, and how loud every 10 ms of it is (ffmpeg)
  python3 -I times.py make <folder> <quran.db> <table.bin>
                                                       the table, and the files' sizes for RecitationFiles

  python3 -I times.py check <recitation> <our release> <code in RecitationFiles.kt>
                                                       asks both places for the size of all 114, against the app's own:
                                                       before every version

<recitation> is as its address has it: muhammad-ayyub/r1. The folder is outside the repository, and no sound ever
comes into it. Where an ayah begins and ends is measured in the sound: the given times only say where to look.

Terms (https://www.mp3quran.net/eng/privacy, read 2 January 2027): "All rights are available to everyone, and we
allow any visitor or developer to copy any material or use any link on the websites."
"""
import array, audioop, json, os, re, sqlite3, subprocess, sys, warnings
from collections import Counter
from concurrent.futures import ThreadPoolExecutor

warnings.filterwarnings("ignore")
TIMES = "https://api.mp3quran.net/v4/recitations/%s/surahs/%d/ayah-timings"
SOUND = "https://cdn.mp3quran.net/audio/%s/%03d.mp3"
OURS = "https://github.com/Besoabulubbad/albayt/releases/download/%s/%03d.mp3"
SIZES = "core/audio/src/commonMain/kotlin/app/albayt/core/audio/download/RecitationFiles.kt"
SURAHS = range(1, 115)
RATE, STEP = 16000, 10
RATES_1 = [0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320]
RATES_2 = [0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160]
QUIET = 0.12  # under this part of the two ayahs' own voice, nobody is heard
NEAR = 700  # ms on each side of a given bound in which the silence is looked for
BEFORE, AFTER = 250, 150  # ms of the silence kept before an ayah's first sound and after its last
ECHO, CLOSE = 0.28, 250  # where no silence is: an echo is under this part of the voice, this near to a given bound


def each(work, hands):
    with ThreadPoolExecutor(hands) as all_hands:
        return list(all_hands.map(work, SURAHS))


def get(address, path):
    if os.path.exists(path):
        return
    part = path + ".part"
    subprocess.run(["curl", "-sSL", "--fail", "--retry", "4", "-m", "900", "-A", "Mozilla/5.0", "-o", part, address], check=True)
    os.rename(part, path)


def rows(folder, s):
    """The ayahs as they are heard, and what is before the first of them (0), which is not an ayah."""
    return json.load(open("%s/%03d.ayah.json" % (folder, s)))["data"]["ayahs"]


def look(recitation, folder):
    os.makedirs(folder, exist_ok=True)
    each(lambda s: get(TIMES % (recitation, s), "%s/%03d.ayah.json" % (folder, s)), 6)
    odd = 0
    for s in SURAHS:
        r = [x for x in rows(folder, s) if x[0] > 0]
        steps = [(a[0], b[0]) for a, b in zip(r, r[1:]) if b[0] != a[0] + 1]
        far = [(a[0], b[1] - a[2]) for a, b in zip(r, r[1:]) if b[1] - a[2] > 6000]
        odd += len(steps)
        if steps or far:
            print(s, "not one after the other:", steps, "a gap of more than 6 s after:", far)
    print("places out of order:", odd)


def fetch(recitation, folder):
    look(recitation, folder)
    each(lambda s: get(SOUND % (recitation, s), "%s/%03d.mp3" % (folder, s)), 6)


def form(sound):
    """The kinds of a file's frames and how many bytes are none: it must be of one rate, with no table of its own."""
    at = 0
    if sound[:3] == b"ID3":
        at = 10 + ((sound[6] & 127) << 21 | (sound[7] & 127) << 14 | (sound[8] & 127) << 7 | (sound[9] & 127))
    table = any(mark in sound[at : at + 300] for mark in (b"Xing", b"Info", b"VBRI"))
    kinds, other = Counter(), 0
    while at + 4 <= len(sound):
        a, b = sound[at + 1], sound[at + 2]
        if sound[at] == 255 and a >> 5 == 7 and a >> 1 & 3 == 1 and 0 < b >> 4 < 15 and b >> 2 & 3 < 3:
            one = a >> 3 & 3 == 3
            kbps = (RATES_1 if one else RATES_2)[b >> 4]
            hertz = [44100, 48000, 32000][b >> 2 & 3] // (1 if one else 2)
            at += (144000 if one else 72000) * kbps // hertz + (b >> 1 & 1)
            kinds[kbps, hertz] += 1
        elif sound[at : at + 3] == b"TAG":
            break
        else:
            at, other = at + 1, other + 1
    return kinds, other, table


def measure(folder):
    def one(s):
        path = "%s/%03d" % (folder, s)
        kinds, other, table = form(open(path + ".mp3", "rb").read())
        if not os.path.exists(path + ".u16"):
            decoder = subprocess.Popen(
                ["ffmpeg", "-loglevel", "error", "-threads", "1", "-i", path + ".mp3", "-ac", "1", "-ar", str(RATE), "-f", "s16le", "-"],
                stdout=subprocess.PIPE,
            )
            step, loud = RATE * STEP // 1000 * 2, array.array("H")
            for piece in iter(lambda: decoder.stdout.read(step * 1000), b""):
                loud.extend(min(65535, audioop.rms(piece[i : i + step], 2)) for i in range(0, len(piece) - step + 1, step))
            if decoder.wait():
                sys.exit("%d does not play to its end" % s)
            loud.tofile(open(path + ".u16", "wb"))
        return s, kinds, other, table

    found = each(one, 3)
    print("rates:", dict(Counter(kind for _, kinds, _, _ in found for kind in kinds)))
    for s, kinds, other, table in found:
        if len(kinds) != 1 or other or table:
            print(s, "is not of one rate from its start to its end", dict(kinds), other, table)


def number(value):
    """In sevens of bits, the lowest first."""
    if value < 0:
        sys.exit("a number under nothing")
    out = bytearray()
    while value > 127:
        out.append(value & 127 | 128)
        value >>= 7
    return bytes(out + bytes([value]))


def voice(loud, start, end):
    heard = sorted(loud[start // STEP : max(start // STEP + 1, end // STEP)])
    return max(1, heard[int(len(heard) * 0.7)])


def silence(loud, low, high, under, gap):
    """Where nobody is heard from low to high, 30 ms at a time: the longest such stretch, each ms that it lies away
    from the given gap counted twice against it, so that a pause inside an ayah is not taken for the one after it."""
    stretches, start, last = [], None, min(high // STEP, len(loud) - 2)
    for t in range(max(1, low // STEP), last + 1):
        quiet = sum(loud[t - 1 : t + 2]) / 3 <= under
        if quiet and start is None:
            start = t
        if start is not None and (not quiet or t == last):
            stretches.append((start * STEP, t * STEP))
            start = None
    worth = lambda x: x[1] - x[0] - 2 * max(0, x[0] - gap[1], gap[0] - x[1])
    return max((x for x in stretches if x[1] - x[0] >= 60), key=worth, default=None)


def echo(loud, low, high, under, gap):
    """Where only an echo is heard, for a voice that rings on into the next ayah: the quietest 50 ms from low to high,
    each ms that it lies away from the given gap counted against it. None where the two ayahs are joined."""
    best = None
    for t in range(max(2, low // STEP), min(high // STEP, len(loud) - 3) + 1):
        heard = sum(loud[t - 2 : t + 3]) / 5
        away = max(0, t * STEP - gap[1], gap[0] - t * STEP)
        if heard <= under and (best is None or heard + under * away / CLOSE < best[0]):
            best = heard + under * away / CLOSE, t * STEP
    return best and best[1]


def make(folder, database, target):
    """`ABR1`, then for each surah how many ayahs are heard in it, and for each of them its number, where it begins
    after the last one's beginning, and how long it is, in ms. An ayah said twice in a row is one, from the beginning
    of the first saying to the end of the last: it is lit for both, and a recitation stops after both."""
    ours = {}
    for s, a in sqlite3.connect(database).execute("SELECT DISTINCT surah, ayah FROM word ORDER BY surah, ayah"):
        ours.setdefault(s, []).append(a)
    out, moved, rings, joined, sizes, shortest, again = bytearray(b"ABR1"), [], [], [], [], [], []
    for s in SURAHS:
        loud = array.array("H")
        loud.frombytes(open("%s/%03d.u16" % (folder, s), "rb").read())
        length = len(loud) * STEP
        sizes.append(os.path.getsize("%s/%03d.mp3" % (folder, s)))
        given = rows(folder, s)
        if sorted({r[0] for r in given if r[0] > 0}) != ours[s]:
            sys.exit("the ayahs of %d are not ours" % s)
        starts, ends = [r[1] for r in given], [r[2] for r in given]
        for i, (a, b) in enumerate(zip(given, given[1:])):
            under = QUIET * min(voice(loud, a[1], a[2]), voice(loud, b[1], b[2]))
            # Never past the middle of either ayah: a short one's own pauses are not the silence after it.
            low = max(a[2] - NEAR, (a[1] + a[2]) // 2)
            high = min(b[1] + NEAR, (b[1] + b[2]) // 2)
            still = silence(loud, low, high, under, (a[2], b[1]))
            if still is None:
                place = echo(loud, max(low, a[2] - CLOSE), min(high, b[1] + CLOSE), under / QUIET * ECHO, (a[2], b[1]))
                if place is None:
                    joined.append((s, a[0]))
                else:
                    rings.append((s, a[0]))
                    ends[i] = starts[i + 1] = place
                continue
            wide = still[1] - still[0]
            ends[i] = still[0] + min(AFTER, wide // 2)
            starts[i + 1] = still[1] - min(BEFORE, wide // 2)
            moved.append((max(0, still[0] - b[1], a[2] - still[1]), (s, a[0])))
        ends[-1] = min(length, ends[-1] + AFTER)
        heard = []
        for r, start, end in zip(given, starts, ends):
            if r[0] == 0:
                continue
            if heard and heard[-1][0] == r[0]:
                again.append((s, r[0]))
                heard[-1] = (r[0], heard[-1][1], end)
            else:
                heard.append((r[0], start, end))
        if [r[0] for r in heard] != ours[s]:
            sys.exit("an ayah of %d is said again after another: the app does not follow that yet" % s)
        out += number(len(heard))
        last = 0
        for r, start, end in heard:
            if start < last or end <= start or end > length:
                sys.exit("%d:%d is not in its place: %d to %d" % (s, r, start, end))
            shortest.append((end - start, s, r))
            out += number(r) + number(start - last) + number(end - start)
            last = start
    open(target, "wb").write(out)
    print(len(out), "bytes;", len(shortest), "ayahs heard, the shortest", sorted(shortest)[:5])
    print("said twice in a row, and one in the table:", len(again), again)
    print("bounds the given times had in a voice:", sum(m > 0 for m, _ in moved), "by more than 300 ms:", [at for m, at in moved if m > 300])
    print("an echo and no silence between them, divided at its quietest:", len(rings))
    print("joined with no silence, the given times kept:", len(joined), joined[:40])
    for i in range(0, 114, 8):
        print("        " + ", ".join(format(n, "_") for n in sizes[i : i + 8]) + ",")


def check(recitation, release, code):
    """From the repository's root. The sizes are asked for, and nothing is downloaded."""
    block = re.search(r"val %s = intArrayOf\((.*?)\)" % code, open(SIZES).read(), re.S).group(1)
    sizes = [int(n.replace("_", "")) for n in re.findall(r"[\d_]+", block)]
    wrong = []
    for name, address in (("mp3quran.net", SOUND % (recitation, 1)), ("our copy", OURS % (release, 1))):
        def size(s):
            asked = address.replace("001.mp3", "%03d.mp3" % s)
            said = subprocess.run(["curl", "-sSIL", "--retry", "3", "-m", "60", asked], capture_output=True, text=True).stdout
            found = re.findall(r"(?im)^content-length: *(\d+)", said)
            return int(found[-1]) if found and re.findall(r"(?m)^HTTP/\S+ (\d+)", said)[-1] == "200" else None
        found = each(size, 8)
        wrong += [(name, s, n, sizes[s - 1]) for s, n in zip(SURAHS, found) if n != sizes[s - 1]]
        print(name, sum(n == size for n, size in zip(found, sizes)), "of", len(sizes))
    sys.exit("not the app's: %s" % wrong if wrong or len(sizes) != 114 else 0)


if __name__ == "__main__":
    {"look": look, "fetch": fetch, "measure": measure, "make": make, "check": check}[sys.argv[1]](*sys.argv[2:])
