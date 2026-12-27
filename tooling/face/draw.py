"""Puts the ayahs into face.html, for the pictures of the main page and of the documents (make.sh calls it).

An ayah is asked for by its place alone, <ayah ref="38:29"/>, and comes from the app's built verse data, whole, in the
letters of the printed page's own font. No verse is typed here or in face.html. It fails on an ayah that is not there
and on a font that is missing.

  draw.py PAGE_FONTS OUT.html
"""
import os, re, sqlite3, sys

here = os.path.dirname(os.path.abspath(__file__))
root = os.path.dirname(os.path.dirname(here))
fonts, out = os.path.abspath(sys.argv[1]), sys.argv[2]
data = os.path.join(root, "core/quran/build/generated/quran/composeResources/files/quran.db")
if not os.path.exists(data):
    sys.exit("the verse data is not built: run any test of :core:quran first")
db = sqlite3.connect("file:%s?mode=ro" % data, uri=True)
pages = set()


def ayah(match):
    surah, span = match.group(1).split(":")
    first, _, last = span.partition("-")
    words = []
    for number in range(int(first), int(last or first) + 1):
        rows = db.execute("select page, is_end, glyph from word where surah=? and ayah=? order by position", (int(surah), number)).fetchall()
        # The last word of an ayah in the data is its own mark, with its number: without it the ayah is not whole.
        if not rows or not rows[-1][1]:
            sys.exit("no whole ayah at %s:%d" % (surah, number))
        for page, _, glyph in rows:
            pages.add(page)
            words.append('<span style="font-family:p%d">%s</span>' % (page, glyph))
    # Between two words a line may break and nothing is drawn: the gap is the page's own (face.html).
    return '<div class="ayah">%s</div>' % "<wbr>".join(words)


page = re.sub(r'<ayah ref="([\d:-]+)"/>', ayah, open(os.path.join(here, "face.html"), encoding="utf8").read())
faces = []
for number in sorted(pages):
    font = os.path.join(fonts, "p%d.woff" % number)
    if not os.path.exists(font):
        sys.exit("the printed page's font is missing: " + font)
    faces.append("@font-face { font-family: p%d; src: url(file://%s); }" % (number, font))
places = {"PAGES": "\n".join(faces), "TYPE": "file://" + os.path.join(root, "core/designsystem/src/commonMain/composeResources/font"), "FACE": "file://" + os.path.join(root, "docs/face")}
for name, value in places.items():
    page = page.replace("@@%s@@" % name, value)
open(out, "w", encoding="utf8").write(page)
