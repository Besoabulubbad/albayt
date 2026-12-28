#!/bin/bash
# Moves a tried candidate on (ADR 0041, ADR 0043; docs/guides/release.md).
#
#   tooling/release/promote.sh v0.1.2 --early   to the earlier place: offered to whoever chose «النسخ المبكرة»
#   tooling/release/promote.sh v0.1.2           the newest version for everyone
#
# A version with the live of one house goes to the earlier place and no further (ADR 0059): its small file says
# `earlyOnly`. While that place holds one, no version without the live passes its number: the phones that have the
# live would be offered it, and lose the live with it.
set -euo pipefail

tag="${1:?usage: promote.sh v0.1.2 [--early]}"
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "'$tag' is not a version tag" >&2; exit 2; }
repo=Besoabulubbad/albayt
# The function that tells phones a version was published (ADR 0049; project quran-community-380a5).
announce=https://us-central1-quran-community-380a5.cloudfunctions.net/announceUpdate
here="$(cd "$(dirname "$0")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

# The number Android compares, as a small file states it.
code() { sed -n 's/.*"versionCode": *\([0-9][0-9]*\).*/\1/p' "$1" | head -1; }

# Whether a small file says that its version holds the live of one house.
early_only() { grep -q '"earlyOnly": *true' "$1"; }

# Reads both small files, the version's own and the one the earlier place holds now, and stops before anything is
# changed if the version may not go where it is asked to: $1 is `early` or `everyone`.
new=0 now=0
may_move() {
    gh release download "$tag" --repo "$repo" --pattern latest.json --dir "$work/new"
    new="$(code "$work/new/latest.json")"
    [[ -n "$new" ]] || { echo "The small file of $tag names no version" >&2; exit 1; }
    local held=false
    if gh release download early --repo "$repo" --pattern latest.json --dir "$work/now" > /dev/null 2>&1; then
        now="$(code "$work/now/latest.json")"
        if early_only "$work/now/latest.json"; then held=true; fi
    fi
    if early_only "$work/new/latest.json"; then
        [[ "$1" == early ]] || { echo "$tag holds the live of one house: it is for the earlier place alone (ADR 0059)" >&2; exit 1; }
    elif $held && (( new > ${now:-0} )); then
        echo "The earlier place holds a version with the live, and $tag has none and a higher number: its phones would" >&2
        echo "lose the live. Publish one with the live above $tag first (docs/guides/release.md)." >&2
        exit 1
    fi
}

# The earlier place is the standing release `early`. It holds one file: the small file of the newest tried version,
# which names that version's own app file. It only ever moves forward.
to_early() {
    if ! gh release view early --repo "$repo" > /dev/null 2>&1; then
        gh release create early --repo "$repo" --prerelease --title "النسخ المبكرة" \
            --notes-file "$here/early-page.md" > /dev/null
    fi

    if (( new > ${now:-0} )); then
        gh release upload early "$work/new/latest.json" --repo "$repo" --clobber
        echo "The earlier place now offers $tag."
    else
        echo "The earlier place already offers a version at least as new as $tag."
    fi
}

# Tells the phones that listen (ADR 0049). The function reads the published files itself and sends what they say;
# it is given the number only so that it waits for the fixed addresses to show it. A failure here never undoes the
# promotion: every phone still finds the version at its own check.
tell_phones() {
    local code
    code="$(gh release download "$tag" --repo "$repo" --pattern latest.json --output - 2>/dev/null | sed -E 's/.*"versionCode":([0-9]+).*/\1/')"
    if curl -fsS --max-time 200 -X POST -H 'content-type: application/json' \
        -d "{\"data\":{\"expect\":${code:-0}}}" "$announce" > /dev/null; then
        echo "The phones that listen were told."
    else
        echo "The phones could not be told now; each finds the version at its own check." >&2
    fi
}

if [[ "${2:-}" == "--early" ]]; then
    may_move early
    to_early
    tell_phones
    exit 0
fi
[[ -z "${2:-}" ]] || { echo "usage: promote.sh v0.1.2 [--early]" >&2; exit 2; }

may_move everyone
gh release edit "$tag" --repo "$repo" --prerelease=false --latest
gh release view "$tag" --repo "$repo" --json tagName,isPrerelease,url
# Whoever chose early versions is never behind everyone.
to_early
# GitHub's own answer to "which is the newest". The fixed links follow it within about a minute and a half.
gh api "repos/$repo/releases/latest" --jq '"The newest version is now \(.tag_name)."'
tell_phones
