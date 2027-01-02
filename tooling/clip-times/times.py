"""The table of times a clip is made with (docs/specs/screens/clip.md, "The sound"): core/clip's files/times.bin.

  python3 -I times.py fetch <folder>              the times mp3quran.net gives of Ali Jaber's recitation, and each
                                                  file's form, from its first bytes
  python3 -I times.py measure <folder> [<n> <of>] how loud every 10 ms of each surah is; needs ffmpeg. A surah's file
                                                  is deleted as soon as it is measured: no sound is kept
  python3 -I times.py make <folder> <quran.db> <times.bin>

Where an ayah begins and ends in the sound is measured, not taken from the times: of 6,236 ayahs one in ten would be
cut in the middle of a voice by the times alone. `make` fails where the words are not ours, word by word.

Terms (https://www.mp3quran.net/eng/privacy, read 27 December 2026): "All rights are available to everyone, and we
allow any visitor or developer to copy any material or use any link on the websites."
"""
import array, audioop, json, os, sqlite3, subprocess, sys, time, urllib.request, warnings

warnings.filterwarnings("ignore")
API = "https://api.mp3quran.net/v4/recitations/ali-jaber/r1/surahs/%d%s"
HEADERS = {"User-Agent": "Mozilla/5.0"}
SURAHS = range(1, 115)
RATE = 16000
STEP = 10  # ms
# Where they write one word and the Mushaf has two, or the other way, and the one word they leave out.
SPLIT = {(15, 7): 1}  # their word 1 is our 1 and 2
JOINED = {(37, 130): 4}  # their word 4 is the end of our 3
LEFT_OUT = {(74, 25): 3}  # it begins where the word before it ends
JOIN = 0.25  # louder than this part of the ayah's own voice, the reciter did not stop there


def get(address, extra=None):
    for attempt in range(5):
        try:
            return urllib.request.urlopen(urllib.request.Request(address, headers=dict(HEADERS, **(extra or {}))), timeout=120)
        except Exception as error:
            last = error
            time.sleep(3 + attempt * 5)
    raise last


def fetch(folder):
    for s in SURAHS:
        path = os.path.join(folder, "%03d.json" % s)
        if os.path.exists(path):
            continue
        kept = {k: json.load(get(API % (s, t)))["data"] for k, t in (("about", ""), ("ayahs", "/ayah-timings"), ("words", "/word-timings"))}
        kept["file"] = form(kept["about"]["files"]["original"]["url"])
        json.dump(kept, open(path, "w"), ensure_ascii=False)
        print(s, kept["file"], flush=True)


def form(url):
    """The length of the file and of its tag, and its rate. Every one is of a constant rate."""
    if url.split("/")[2] != "server11.mp3quran.net":
        sys.exit("another host: " + url)
    with get(url, {"Range": "bytes=0-9"}) as answer:
        head, total = answer.read(), int(answer.headers["Content-Range"].split("/")[1])
    tag = 0
    if head[:3] == b"ID3":
        tag = 10 + ((head[6] & 127) << 21 | (head[7] & 127) << 14 | (head[8] & 127) << 7 | (head[9] & 127))
    with get(url, {"Range": "bytes=%d-%d" % (tag, tag + 1023)}) as answer:
        frame = answer.read()
    if frame[0] != 0xFF or frame[1] >> 1 != 0x7D:
        sys.exit("not an MPEG-1 layer 3 frame: " + url)
    if b"Xing" in frame or b"VBRI" in frame:
        sys.exit("not of a constant rate: " + url)
    kbps = [0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320][frame[2] >> 4]
    return {"bytes": total, "tag": tag, "kbps": kbps}


def measure(folder, part=0, parts=1):
    step = RATE * STEP // 1000 * 2
    for s in reversed(SURAHS):
        out = os.path.join(folder, "%03d.u16" % s)
        if s % parts != part or os.path.exists(out):
            continue
        sound = os.path.join(folder, "sound%d.mp3" % part)
        with get(json.load(open(os.path.join(folder, "%03d.json" % s)))["about"]["files"]["original"]["url"]) as answer, open(sound, "wb") as kept:
            for piece in iter(lambda: answer.read(1 << 20), b""):
                kept.write(piece)
        decoder = subprocess.Popen(["ffmpeg", "-loglevel", "error", "-i", sound, "-ac", "1", "-ar", str(RATE), "-f", "s16le", "-"], stdout=subprocess.PIPE)
        loud = array.array("H")
        for piece in iter(lambda: decoder.stdout.read(step * 1000), b""):
            loud.extend(min(65535, audioop.rms(piece[i : i + step], 2)) for i in range(0, len(piece) - step + 1, step))
        decoder.wait()
        os.remove(sound)
        loud.tofile(open(out, "wb"))
        print(s, len(loud) * STEP, flush=True)


def quietest(loud, low, high, want):
    """The middle of the quietest 60 ms from low to high and how loud it is; of places as quiet, the nearest to want."""
    low = max(0, low) // STEP
    places = [(sum(loud[t : t + 6]) / 6, t * STEP + 30) for t in range(low, max(low + 1, high // STEP - 5)) if t + 6 <= len(loud)]
    least = min(places)[0]
    return min((p for p in places if p[0] <= least * 1.3 + 2), key=lambda p: abs(p[1] - want))


def voice(loud, start, end):
    heard = sorted(loud[start // STEP : max(start // STEP + 1, end // STEP)])
    return max(1, heard[int(len(heard) * 0.7)])


def ours(database):
    words = {}
    for s, a in sqlite3.connect(database).execute("SELECT surah, ayah FROM word WHERE is_end = 0 ORDER BY id"):
        words[s, a] = words.get((s, a), 0) + 1
    return words


def words_of(s, a, theirs, count):
    """Each time a word is begun, in order: its place among our words, and when. A word said again is there again."""
    said = []
    for _, place, start, end, _ in theirs:
        if (s, a) in SPLIT:
            one = SPLIT[s, a]
            if place == one:
                said += [(place, start), (place + 1, (start + end) // 2)]
                continue
            place += 1 if place > one else 0
        if JOINED.get((s, a)) == place:
            continue
        if LEFT_OUT.get((s, a)) == place - 1:
            said.append((place - 1, before))
        said.append((place, start))
        before = end
    if sorted({p for p, _ in said}) != list(range(1, count + 1)):
        sys.exit("the words of %d:%d are not ours" % (s, a))
    if [t for _, t in said] != sorted(t for _, t in said):
        sys.exit("the words of %d:%d are out of order" % (s, a))
    return said


def number(value):
    if value < 0:
        sys.exit("a number under nothing")
    out = bytearray()
    while value > 127:
        out.append(value & 127 | 128)
        value >>= 7
    out.append(value)
    return bytes(out)


def make(folder, database, target):
    """`ABT1`, then for each surah its file's bytes, tag, kbps and how many ayahs are heard in it: an ayah said
    again, whole, is there again (12:41, 35:15 to 17, 56:22 and 90:15). For each of them its number, where it begins
    after the last one's beginning, how long it is, 1 if the sound goes on before it and 2 if it goes on after it, and
    its words as they are said: how many, and for each its place and how long after the one before it begins. Every
    number is in sevens of bits, the lowest first."""
    counts, out, before, after = ours(database), bytearray(b"ABT1"), 0, 0
    for s in SURAHS:
        kept = json.load(open(os.path.join(folder, "%03d.json" % s)))
        loud = array.array("H")
        loud.frombytes(open(os.path.join(folder, "%03d.u16" % s), "rb").read())
        rows, last = kept["ayahs"]["ayahs"], 0
        about = kept["file"]
        ayahs = [i for i, row in enumerate(rows) if row[0] > 0]
        if sorted({rows[i][0] for i in ayahs}) != [a for (x, a) in counts if x == s]:
            sys.exit("the ayahs of %d are not ours" % s)
        for value in (about["bytes"], about["tag"], about["kbps"], len(ayahs)):
            out += number(value)
        for i in ayahs:
            a, start, end = rows[i]
            stopped = rows[i - 1][2] if i else 0
            goes_on = rows[i + 1][1] if i + 1 < len(rows) else len(loud) * STEP
            own = voice(loud, start, end)
            apart = start - stopped > 60
            first = quietest(loud, max(start - 500, stopped) if apart else start - 200, min(start + 120, (start + end) // 2), start - 250)
            apart = goes_on - end > 60
            finish = quietest(loud, max(end - 200, (start + end) // 2), min(end + 900, goes_on if apart else end + 200, len(loud) * STEP), end + 500)
            said = words_of(s, a, [w for w in kept["words"]["words"] if w[0] == a and start <= w[2] < end], counts[s, a])
            joins = (1 if first[0] > JOIN * own else 0) | (2 if finish[0] > JOIN * own else 0)
            before += joins & 1
            after += joins >> 1
            out += number(a) + number(first[1] - last) + number(finish[1] - first[1]) + number(joins) + number(len(said))
            last, at = first[1], first[1]
            for place, begins in said:
                begins = max(begins, at)
                out += number(place) + number(begins - at)
                at = begins
    open(target, "wb").write(out)
    print(len(out), "bytes; joined to the ayah before", before, "to the ayah after", after)


if __name__ == "__main__":
    what, rest = sys.argv[1], sys.argv[2:]
    if what == "fetch":
        fetch(*rest)
    elif what == "measure":
        measure(rest[0], *map(int, rest[1:]))
    elif what == "make":
        make(*rest)
