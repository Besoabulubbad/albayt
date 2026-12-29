#!/usr/bin/env python3
"""Reads the words of the app's page in the store (docs/store) and fails where the store would refuse them, or where
they break the project's own rules of copy (docs/guides/google-play.md, "The page"). `build.sh` runs it before every
file it makes.

    python3 -I tooling/store/words.py
"""
import os
import re
import sys

# Google's limits, in characters: a vowel mark is one of them.
LIMITS = {"title": 30, "short": 80, "full": 4000, "new": 500}
# What the store refuses in a name, and what this project says nowhere: a rank, a price, a call to download.
NEVER = {
    "ar": ("مجان", "الأفضل", "أفضل", "الأول ", "حمّل الآن", "نزّل الآن"),
    "en": ("free", "best", "#1", "top ", "download now", "install now", "million"),
}

# What each picture shows, for whoever hears the page instead of seeing it: a line for each, and a line's most.
PICTURES = ("listen", "search", "root", "page-night", "shelf", "radio", "index", "moon", "page")
SPOKEN = 140

problems = []
for language in ("ar", "en"):
    path = os.path.join("docs/store", language, "pictures.txt")
    lines = [line.split(": ", 1) for line in open(path, encoding="utf-8").read().splitlines()]
    if tuple(line[0] for line in lines) != PICTURES:
        problems.append(f"{path}: not the pictures there are, in their order: {', '.join(PICTURES)}")
    problems += [f"{path}: {name} is {len(words)} of {SPOKEN}" for name, words in lines if len(words) > SPOKEN]
    for part, limit in LIMITS.items():
        path = os.path.join("docs/store", language, part + ".txt")
        words = open(path, encoding="utf-8").read().rstrip("\n")
        said = f"{path}: {len(words)} of {limit}"
        print(said)
        if not words or len(words) > limit:
            problems.append(said)
        if part != "full" and "\n" in words:
            problems.append(f"{path}: more than one line")
        problems += [f"{path}: «{mark}»" for mark in "!·" if mark in words]
        problems += [f"{path}: «{word}»" for word in NEVER[language] if word in words.lower()]
        if " ،" in words:
            problems.append(f"{path}: a line may begin with «،»: the space before it is one that does not break, U+00A0")
        plain = re.sub(r"https://\S+", "", words)
        if language == "ar" and re.search(r"[0-9]", plain):
            problems.append(f"{path}: a digit that is not Arabic-Indic")
        # Emoji and other drawings; the bullet and the letters' own marks are none.
        problems += [f"{path}: a drawing, U+{ord(one):04X}" for one in plain if ord(one) > 0x2BFF and ord(one) < 0xFB00]
for problem in problems:
    print("NOT FOR THE STORE:", problem, file=sys.stderr)
sys.exit(1 if problems else 0)
