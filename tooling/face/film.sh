#!/bin/bash
# Draws the main page's one moving picture into docs/face, on a Mac: a live on two phones side by side.
#
#   QPC_WOFF_DIR=<the printed page's fonts> tooling/face/film.sh
#
# The app's own two pages are laid out and moved by the app's own code (feature/live, TwoPhones.kt), frame by frame,
# in the light and the dark look. Whoever asked their device for less movement is given one moment of it, still.
#
# In README.md the still's dark look is asked for as "prefers-color-scheme:dark", with no space. GitHub's own script turns
# every source on that says it with one, for whoever set GitHub itself to dark, and they would be given the still.
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${QPC_WOFF_DIR:?the folder of the page fonts, which are not kept in the repository}"
command -v img2webp cwebp > /dev/null || { echo "the WebP tools are not installed: brew install webp" >&2; exit 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
TWO_PHONES="$work" ./gradlew -q :feature:live:testAndroidHostTest --tests '*TwoPhones*' --rerun
pack() { # <the look> <what its files' names end with>
    # Each line of frames.txt is a frame and how long it stands: "-d 48 0012.png".
    (cd "$work/$1" && xargs img2webp -loop 0 -lossy -q 58 -m 4 -o "$work/live$2.webp" < frames.txt > /dev/null)
    cwebp -quiet -q 90 -alpha_q 100 "$work/$1/still.png" -o "$work/live-still$2.webp"
}
pack light "" &
light=$!
pack dark -dark
wait "$light"
cp "$work"/live*.webp docs/face/
ls -l docs/face/live*.webp
