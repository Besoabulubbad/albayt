"""Measures every full line of the Mushaf in its page fonts, to check that the fonts match the line layout.

A page font carries the printed width of each word, so on the print's own lines a page's full lines are equally wide.
Another print's font, or a word on the wrong line, is not: QPC V4 (1441H) on the 1421H lines ran from 12.9 to 22.2 ems.

Usage: python measure.py <quran.db> <fonts folder>
The database is core/quran/build/generated/quran/composeResources/files/quran.db. The fonts are downloaded into the
folder once (about 51 MB). Never commit them (ADR 0013). Needs `pip install fonttools`.
"""
import os
import sqlite3
import statistics
import sys
import urllib.request

from fontTools.ttLib import TTFont

FONTS = "https://verses.quran.foundation/fonts/quran/hafs/v1/woff"
LINES = "select line, first_word, last_word from line where page = ? and kind = 'ayah' and centered = 0"
GLYPHS = "select glyph from word where id between ? and ? order by id"


def font(folder, page):
    name = f"p{page}.woff"
    file = os.path.join(folder, name)
    if not os.path.exists(file):
        os.makedirs(folder, exist_ok=True)
        urllib.request.urlretrieve(f"{FONTS}/{name}", file)
    return TTFont(file, lazy=True)


def main(database, folder):
    db = sqlite3.connect(database)
    lines, widest, missing = [], [], 0
    for page in range(1, 605):
        f = font(folder, page)
        glyphs, widths, em = f.getBestCmap(), f["hmtx"].metrics, f["head"].unitsPerEm
        on_page = []
        for line, first, last in db.execute(LINES, (page,)):
            names = [glyphs.get(ord(c)) for (word,) in db.execute(GLYPHS, (first, last)) for c in word]
            missing += names.count(None)
            on_page.append((sum(widths[n][0] for n in names if n) / em, line))
        if on_page:
            median = statistics.median(width for width, _ in on_page)
            lines += [(width / median, page, line) for width, line in on_page]
            widest.append((max(width for width, _ in on_page), page))
    lines.sort()
    widest.sort()
    even = sum(abs(share - 1) <= 0.01 for share, _, _ in lines)
    print(f"{len(lines)} full lines, {missing} missing glyphs, {100 * even / len(lines):.1f} % within 1 % of their page")
    print("narrowest against their page:", [(p, n, round(s, 3)) for s, p, n in lines[:5]])
    print("widest against their page:", [(p, n, round(s, 3)) for s, p, n in lines[-5:]])
    print(f"widest line of a page, in ems: median {statistics.median(w for w, _ in widest):.2f}, "
          f"95 % under {widest[len(widest) * 95 // 100][0]:.2f}, largest {widest[-1][0]:.2f} (page {widest[-1][1]})")


if __name__ == "__main__":
    main(*sys.argv[1:])
