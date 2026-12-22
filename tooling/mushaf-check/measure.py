"""Measures every full line of the Mushaf in its page fonts, to check that an edition's fonts match its line layout.

A page font carries the printed width of each word, so on the right layout all full lines are about equally wide. On the
wrong layout they are not: QPC V4 (1441H) on the 1421H lines runs from 12.9 to 22.2 ems.

Usage: python measure.py <quran.db> <fonts folder> [v2|v4]
The fonts are downloaded into the folder once. Never commit them (ADR 0013). Needs `pip install fonttools`.
"""
import os
import sqlite3
import statistics
import sys
import urllib.request

from fontTools.ttLib import TTFont

BASE = "https://verses.quran.foundation/fonts/quran/hafs"
EDITIONS = {"v2": ("v2/woff", "woff"), "v4": ("v4/colrv1/ttf", "ttf")}
LINES = "select line, first_word, last_word from line where page = ? and kind = 'ayah' and centered = 0"
GLYPHS = "select glyph from word where id between ? and ? order by id"


def font(folder, edition, page):
    path, extension = EDITIONS[edition]
    name = f"p{page}.{extension}"
    file = os.path.join(folder, edition, name)
    if not os.path.exists(file):
        os.makedirs(os.path.dirname(file), exist_ok=True)
        urllib.request.urlretrieve(f"{BASE}/{path}/{name}", file)
    return TTFont(file, lazy=True)


def main(database, folder, edition="v2"):
    db = sqlite3.connect(database)
    lines, missing = [], 0
    for page in range(1, 605):
        f = font(folder, edition, page)
        glyphs, widths, em = f.getBestCmap(), f["hmtx"].metrics, f["head"].unitsPerEm
        for line, first, last in db.execute(LINES, (page,)):
            names = [glyphs.get(ord(c)) for (word,) in db.execute(GLYPHS, (first, last)) for c in word]
            missing += names.count(None)
            lines.append((sum(widths[n][0] for n in names if n) / em, page, line))
    lines.sort()
    ems = [width for width, _, _ in lines]
    print(f"{edition}: {len(lines)} full lines, {missing} missing glyphs")
    print(f"ems: narrowest {ems[0]:.2f}, median {statistics.median(ems):.2f}, widest {ems[-1]:.2f}")
    print("narrowest (page, line):", [(p, n, round(w, 2)) for w, p, n in lines[:5]])
    print("widest (page, line):", [(p, n, round(w, 2)) for w, p, n in lines[-5:]])


if __name__ == "__main__":
    main(*sys.argv[1:])
