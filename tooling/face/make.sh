#!/bin/bash
# Draws the pictures of the repository's main page and of its documents into docs/face, on a Mac.
#
#   QPC_WOFF_DIR=<the printed page's fonts> tooling/face/make.sh
#
# They are drawn from face.html, each for a light and a dark page. An ayah comes from the app's own data by its place
# (draw.py) and is never typed. page-001.png and page-002.png are the first two pages of the Mushaf as the app draws
# them, photographed whole; they are kept, and are not drawn here. So are the app's own screens in app/: photographed in
# the running app, each in its light and its dark look, with only the strip of the phone's clock cut off the top. The
# four sizes are drawn true to each other (320, 411, 690 and 800 dp of width). The pictures that move (live, find, listen
# and moon) are film.sh's.
set -euo pipefail
cd "$(dirname "$0")/../.."
fonts="${QPC_WOFF_DIR:?the folder of the page fonts, which are not kept in the repository}"
command -v cwebp > /dev/null || { echo "cwebp is not installed: brew install webp" >&2; exit 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
swiftc -O -o "$work/shot" tooling/face/shot.swift
python3 -I tooling/face/draw.py "$fonts" "$work/page.html"
panels="$(sed -n 's/.*<section class="panel[^"]*" id="\([^"]*\)".*/\1/p' tooling/face/face.html)"
for panel in $panels; do
    "$work/shot" "$work/page.html" "#$panel" "$work/$panel.png" > /dev/null
    cwebp -quiet -q 90 -alpha_q 100 "$work/$panel.png" -o "docs/face/$panel.webp"
    # The Mushaf is one picture on every page: its paper is its own.
    [[ "$panel" == open ]] && continue
    "$work/shot" "$work/page.html" "#$panel" dark "$work/$panel-dark.png" > /dev/null
    cwebp -quiet -q 90 -alpha_q 100 "$work/$panel-dark.png" -o "docs/face/$panel-dark.webp"
done
ls docs/face
