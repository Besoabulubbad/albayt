#!/bin/bash
# Draws the main page's moving pictures into docs/face, on a Mac. Each is two phones side by side.
#
#   QPC_WOFF_DIR=<the printed page's fonts> SURAH_NAMES_WOFF=<the font of the surahs' names> tooling/face/film.sh [picture]...
#
#   live                  the live's own two pages, moved by the app's own code as a live moves them (feature/live, TwoPhones.kt)
#   find, listen, moon    the whole app, opened as a phone opens it and taken through a script (app/shared, film/Films.kt)
#
# With no name it draws all four. Each is drawn frame by frame in the light and the dark look, on the stage of
# core/testing (film/Stage.kt). Whoever asked their device for less movement is given one moment of it, still.
# FILM_AT=2400,9600 draws those moments alone and packs nothing: to look at while a picture is made, in $FILMS.
#
# In README.md the still's dark look is asked for as "prefers-color-scheme:dark", with no space. GitHub's own script turns
# every source on that says it with one, for whoever set GitHub itself to dark, and they would be given the still.
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${QPC_WOFF_DIR:?the folder of the page fonts, which are not kept in the repository}"
command -v img2webp cwebp > /dev/null || { echo "the WebP tools are not installed: brew install webp" >&2; exit 1; }
[ $# -gt 0 ] || set -- live find listen moon
work="${FILMS:-$(mktemp -d)}"
[ -n "${FILMS:-}" ] || trap 'rm -rf "$work"' EXIT
export FILMS="$work" FILM="${*}"
case " $* " in *" live "*) ./gradlew -q :feature:live:testAndroidHostTest --tests '*TwoPhones*' --rerun ;; esac
case " $* " in *" find "* | *" listen "* | *" moon "*)
    : "${SURAH_NAMES_WOFF:?the font of the surahs names, which is not kept in the repository}"
    # First each phone by itself, then the two beside each other.
    ./gradlew -q :app:shared:testAndroidHostTest --tests '*FilmsOfTheApp*' --rerun
    ./gradlew -q :app:shared:testAndroidHostTest --tests '*FilmStage*' --rerun ;;
esac
[ -z "${FILM_AT:-}" ] || { echo "The moments are in $work"; exit 0; }
pack() { # <the picture> <the look> <what its files' names end with>
    # Each line of frames.txt is a frame and how long it stands: "-d 48 0012.png".
    (cd "$work/$1/$2/stage" && xargs img2webp -loop 0 -lossy -q 58 -m 4 -o "$work/$1$3.webp" < frames.txt > /dev/null)
    cwebp -quiet -q 90 -alpha_q 100 "$work/$1/$2/stage/still.png" -o "$work/$1-still$3.webp"
}
for picture in "$@"; do
    pack "$picture" light "" &
    pack "$picture" dark -dark &
    for one in $(jobs -p); do wait "$one"; done
    cp "$work/$picture.webp" "$work/$picture-dark.webp" "$work/$picture-still.webp" "$work/$picture-still-dark.webp" docs/face/
    ls -l "docs/face/$picture"*.webp
done
