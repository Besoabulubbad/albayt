#!/usr/bin/env python3
"""Writes the page from which the store's phone pictures are drawn: one line of words over one whole screen of the app
(docs/guides/google-play.md, "The pictures"). `pictures.sh` runs it.

    python3 -I tooling/store/cards.py <the folder of the phone's photographs> <page.html>

Google's rules for them, as read on 29 December 2026: the words take less than a fifth of a picture, and say nothing of
rank, price or prizes, nor ask for anything; the app itself comes first. No phone is drawn around a screen. A page of the
Mushaf is always whole. Only the strip of the phone's clock is cut off the top.
"""
import os
import sys

# The photograph, what is written over it in Arabic and in English, in the order in which the store shows them.
CARDS = [
    ("listen", "صفحة المصحف كما طُبعت ،<br>والآية تُضاء حين تُتلى", "The page as it was printed,<br>each ayah lit as it is recited"),
    ("search", "كلمة تكتبها ،<br>وكل آية هي فيها", "Type a word, and see<br>every ayah that holds it"),
    ("root", "والبحث بجذر الكلمة", "Or search by its root"),
    ("page-night", "والمصحف في الليل", "The Mushaf at night"),
    ("shelf", "علاماتك وملاحظاتك<br>ومجموعاتك", "Your marks, your notes<br>and your collections"),
    ("radio", "إذاعة القرآن ،<br>يسمع فيها الجميع اللحظة نفسها", "A Quran radio, where everyone<br>hears the same moment"),
    ("index", "بالسورة وبالجزء ،<br>أو بمرجعياتك", "By surah, by juz,<br>or by what you kept"),
    ("moon", "وقمر الليلة ، يحسبه هاتفك", "And tonight’s moon,<br>worked out on your phone"),
]

PAGE = """<!doctype html>
<meta charset="utf-8">
<style>
@font-face {{ font-family: Plex; font-weight: 500; src: url({type}/ibm_plex_sans_arabic_medium.ttf); }}
* {{ box-sizing: border-box; margin: 0; }}
.panel {{ width: 540px; height: 960px; background: #F2F2F0; color: #0B0B0C; font: 500 29px/1.42 Plex;
    display: flex; flex-direction: column; align-items: center; -webkit-font-smoothing: antialiased; overflow: hidden; }}
.panel[hidden] {{ display: none; }}
.panel p {{ height: 148px; padding-top: 10px; display: flex; align-items: center; text-align: center; }}
.panel .screen {{ width: 412px; height: 774px; border-radius: 26px; overflow: hidden; position: relative; }}
.panel .screen::after {{ content: ""; position: absolute; inset: 0; border: 1px solid #B9B5AA; border-radius: inherit; }}
.panel .screen img {{ display: block; width: 100%; margin-top: -49px; }}
</style>
{cards}
"""

if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    shots = os.path.abspath(sys.argv[1])
    fonts = os.path.abspath("core/designsystem/src/commonMain/composeResources/font")
    cards = "\n".join(
        f'<section class="panel" id="{lang}-{number}-{name}" dir="{way}" lang="{lang}"><p><span>{words}</span></p>'
        f'<div class="screen"><img src="{shots}/{name}.png"></div></section>'
        for number, (name, arabic, english) in enumerate(CARDS, 1)
        for lang, way, words in (("ar", "rtl", arabic), ("en", "ltr", english)))
    with open(sys.argv[2], "w", encoding="utf-8") as page:
        page.write(PAGE.format(type=fonts, cards=cards))
