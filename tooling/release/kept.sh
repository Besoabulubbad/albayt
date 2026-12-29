#!/bin/bash
# Proves on an emulator that updating keeps what a person saved (docs/guides/release.md, "Before a version is
# offered"): the published older version is installed fresh, a person's things are made in it as a person makes
# them (an ayah marked, a note written, a city chosen), the candidate is installed over it, and the things are
# looked for again.
#
#   tooling/release/kept.sh v0.13.0 v0.14.0     from the published 0.13.0 to the candidate 0.14.0
#   tooling/release/kept.sh albayt-0.22.0.apks  to the store's version, as the store would serve it to this emulator
#                                               (tooling/store/trial.sh makes the file; it needs BUNDLETOOL)
#   tooling/release/kept.sh ~/Downloads/x.apk   to a file on this Mac: what the store gives back, signed by it
#
# A tag is the file GitHub holds, signed as people get it: nothing is built here. Without the first tag it starts from
# the version that is the newest for everyone.
set -euo pipefail

repo=Besoabulubbad/albayt
if [[ $# -eq 1 ]]; then
    new="$1"
    old="$(gh api "repos/$repo/releases/latest" --jq .tag_name)"
else
    old="${1:?usage: kept.sh [v0.13.0] v0.14.0}"
    new="${2:?usage: kept.sh [v0.13.0] v0.14.0}"
fi

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${ANDROID_SERIAL:-$("$adb" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }')}"
# It removes the app and everything it kept: an emulator only, never a person's phone.
[[ "$serial" == emulator-* ]] || { echo "This runs on an emulator only (found: '${serial:-nothing}')" >&2; exit 2; }
export ANDROID_SERIAL="$serial"

here="$(cd "$(dirname "$0")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
gh release download "$old" --repo "$repo" --pattern albayt.apk --dir "$work/old"
case "$new" in
    *.apks) served="$new" new="v$(basename "$new" .apks | sed 's/^albayt-//')"; : "${BUNDLETOOL:?the path of bundletool.jar}" ;;
    *.apk)
        served="" && mkdir -p "$work/new" && cp "$new" "$work/new/albayt.apk"
        tools="$(ls -d "${ANDROID_HOME:-$HOME/Library/Android/sdk}"/build-tools/*/ | sort -V | tail -1)"
        new="v$("${tools}aapt2" dump badging "$work/new/albayt.apk" | sed -n "s/^package: .* versionName='\([^']*\)'.*/\1/p")" ;;
    *) served="" && gh release download "$new" --repo "$repo" --pattern albayt.apk --dir "$work/new" ;;
esac

installed() { "$adb" shell dumpsys package app.albayt | sed -n 's/^ *versionName=//p' | head -1; }

"$adb" uninstall app.albayt > /dev/null 2>&1 || true
"$adb" install "$work/old/albayt.apk" > /dev/null
echo "On $(installed): marking an ayah, writing a note, choosing a city."
for flow in mark notes city; do "$here/../flows/run.sh" "$flow" > "$work/$flow.log" 2>&1 || { cat "$work/$flow.log"; exit 1; }; done

# Over it, as an update is: the same signer, the data left in place. A different signer is refused here by Android.
if [[ -n "$served" ]]; then
    java -jar "$BUNDLETOOL" install-apks --apks="$served" --adb="$adb" --device-id="$serial" > "$work/install.log" 2>&1 ||
        { cat "$work/install.log"; exit 1; }
else
    "$adb" install -r "$work/new/albayt.apk" > /dev/null
fi
[[ "v$(installed)" == "$new" ]] || { echo "The emulator is on '$(installed)', not on $new" >&2; exit 1; }
"$here/../flows/run.sh" kept > "$work/kept.log" 2>&1 || { cat "$work/kept.log"; echo "KEPT DATA WAS LOST from $old to $new" >&2; exit 1; }
echo "From $old to $new: the marked ayah, the note and the city are kept."
