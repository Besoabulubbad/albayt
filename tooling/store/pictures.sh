#!/bin/bash
# Draws the store's phone pictures from the app's photographs, on a Mac: 1080 by 1920, in Arabic and in English.
#
#   tooling/store/pictures.sh <the folder shots.py filled> <where they go>
#
# The pictures of phones that fold and of a tablet are the photographs themselves: Google asks for no words on them.
set -euo pipefail
cd "$(dirname "$0")/../.."
from=${1:?the folder that shots.py filled} to=${2:?where the pictures go}
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
swiftc -O -o "$work/shot" tooling/face/shot.swift
python3 -I tooling/store/cards.py "$from/phone" "$work/page.html"
mkdir -p "$to/ar" "$to/en"
for card in $(sed -n 's/.*<section class="panel" id="\([^"]*\)".*/\1/p' "$work/page.html"); do
    (
        SHOT_WIDTH=540 "$work/shot" "$work/page.html" "#$card" "$work/$card.png" > /dev/null
        # The store takes no picture that can be seen through.
        ffmpeg -v error -y -i "$work/$card.png" -pix_fmt rgb24 "$to/${card%%-*}/${card#*-}.png"
    ) &
done
for one in $(jobs -p); do wait "$one"; done
for size in unfolded wide folded tablet; do
    [ -d "$from/$size" ] || continue
    mkdir -p "$to/$size"
    for one in "$from/$size"/*.png; do
        ffmpeg -v error -y -i "$one" -pix_fmt rgb24 "$to/$size/$(basename "$one")" &
    done
done
wait
find "$to" -name '*.png' | sort
