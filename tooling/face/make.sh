#!/bin/bash
# Draws the pictures of the repository's main page (README.md) into docs/face, on a Mac.
#   tooling/face/make.sh
# The page they are drawn from is face.html. Its screens are the app's own: those of ذِكر, the live and the moon are the
# pictures the tests keep, so they are never behind; those of قُرآن are photographs of the app over the real text and
# the printed page's fonts, in docs/screenshots (the tests' own pages of the Mushaf repeat one sample ayah, and must
# never stand on a public page). At each version: the numbers and the date of the panel `path`, from STATUS.md.
set -euo pipefail
cd "$(dirname "$0")/../.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
command -v cwebp > /dev/null || { echo "cwebp is not installed: brew install webp" >&2; exit 1; }
swiftc -O -o "$work/shot" tooling/face/shot.swift
draw() { # panel, name, and "dark" for its dark form
    "$work/shot" tooling/face/face.html "#$1" ${3:+"$3"} "$work/$2.png"
    cwebp -quiet -q 90 -alpha_q 100 "$work/$2.png" -o "docs/face/$2.webp"
}
for panel in hero quran dhikr moon proof people path; do draw "$panel" "$panel"; done
for panel in people path; do draw "$panel" "$panel-dark" dark; done
ls -la docs/face | awk 'NR > 3 { print $5, $9 }'
