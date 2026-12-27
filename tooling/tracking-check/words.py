"""Layer 1 of docs/testing/verse-tracking.md: is the engine's word 3 of an ayah our word 3, for all 6,236 ayahs?

  words.py QURAN_DB REFERENCE [--table FILE]

QURAN_DB is the app's built verse data (core/quran/build/generated/quran/composeResources/files/quran.db) and
REFERENCE the engine's packed text (ref-v6-45.json of @tilawa/core). Read only; it prints places and counts, never a
word of the Quran. With --table it writes the ayahs whose words are numbered differently and how each maps. It fails
(exit 1) when the reference is not the one that was proven, or when a difference is not in what it found then.
"""
import argparse, hashlib, json, sqlite3, sys, unicodedata
from difflib import SequenceMatcher

# The reference this was last proven against (@tilawa/core 3.0.0). Another needs the proof run again.
PROVEN = "09d628ac59dde4dd5f2c6cb159a3019f1ac95761c012d2eea347991aadc8ee08"
# The ayahs it cuts into another number of words, as they were found then.
KNOWN = [(37, 130)]


def letters(word):
    """The word's letters alone: no vowels, no marks of recitation, no stretching, one form for each letter."""
    bare = "".join(c for c in unicodedata.normalize("NFD", word) if unicodedata.category(c) in ("Lo", "Lm"))
    bare = "".join(c for c in bare if c not in "ـۥۦ")
    return bare.translate({0x671: 0x627, 0x6cc: 0x64a, 0x649: 0x64a, 0x6a9: 0x643, 0x6be: 0x647, 0x6d2: 0x64a})


def ours(path):
    ayahs = {}
    with sqlite3.connect(f"file:{path}?mode=ro", uri=True) as db:
        for surah, ayah, text in db.execute(
                "SELECT surah, ayah, text FROM word WHERE is_end = 0 ORDER BY surah, ayah, position"):
            ayahs.setdefault((surah, ayah), []).append(text)
    return ayahs


def theirs(path):
    raw = open(path, "rb").read()
    asset = json.loads(raw)
    words = [entry[0] for entry in asset["dict"]]
    return {(s, a): [words[i] for i in ids] for s, a, ids, *_ in asset["packedAyahs"]}, hashlib.sha256(raw).hexdigest()


def spans(mine, other):
    """How the other's words map onto ours where they are cut differently: runs of letters that begin and end together."""
    out, i, j = [], 0, 0
    while i < len(mine) or j < len(other):
        a, b, i2, j2 = "", "", i, j
        while True:
            if len(a) <= len(b) and i2 < len(mine): a += letters(mine[i2]); i2 += 1
            elif j2 < len(other): b += letters(other[j2]); j2 += 1
            elif i2 < len(mine): a += letters(mine[i2]); i2 += 1
            else: return None
            if a == b and a: break
        out.append(((i + 1, i2), (j + 1, j2))); i, j = i2, j2
    return out


def main():
    p = argparse.ArgumentParser(); p.add_argument("db"); p.add_argument("reference"); p.add_argument("--table")
    a = p.parse_args(); mine = ours(a.db); other, sha = theirs(a.reference)
    print(f"reference sha256 {sha}{' (the proven one)' if sha == PROVEN else ' NOT THE PROVEN ONE'}")
    print(f"ayahs: ours {len(mine)}, theirs {len(other)}; the same ayahs: {mine.keys() == other.keys()}")
    print(f"words: ours {sum(map(len, mine.values()))}, theirs {sum(map(len, other.values()))}")
    counts = [k for k in mine if len(mine[k]) != len(other.get(k, []))]
    print(f"ayahs with another number of words: {len(counts)}")
    table, unmapped = {}, []
    for k in counts:
        s = spans(mine[k], other.get(k, []))
        if s is None: unmapped.append(k); continue
        table["%d:%d" % k] = [(o, t) for o, t in s if o != t or o[0] != o[1]]
        print("  %d:%d ours %d, theirs %d; from our word %d" % (*k, len(mine[k]), len(other[k]), next(o[0] for o, t in s if o != t)))
    same = [k for k in mine if k not in counts]
    spelt = {}
    for k in same:
        for n, (m, t) in enumerate(zip(mine[k], other[k]), 1):
            if letters(m) != letters(t): spelt["%d:%d:%d" % (*k, n)] = SequenceMatcher(None, letters(m), letters(t)).ratio()
    print(f"ayahs with the same number of words: {len(same)}; words there whose letters differ: {len(spelt)}")
    for k, r in sorted(spelt.items(), key=lambda e: e[1])[:60]: print(f"  {k} alike by {r:.2f}")
    print(f"ayahs whose words cannot be mapped by their letters: {len(unmapped)} {['%d:%d' % k for k in unmapped][:20]}")
    if a.table: json.dump({"reference": sha, "ayahs": table}, open(a.table, "w"), indent=1)
    proven = sha == PROVEN and mine.keys() == other.keys() and counts == KNOWN and not unmapped and not spelt
    print("PROVEN" if proven else "NOT PROVEN: read the lines above")
    sys.exit(0 if proven else 1)


main()
