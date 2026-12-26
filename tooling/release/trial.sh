#!/bin/bash
# Tries a candidate on a running emulator before it is offered to anyone (ADR 0041; docs/guides/release.md).
#
#   tooling/release/trial.sh v0.1.1            install a build one patch older that asks the candidate's small file,
#                                              update it as a person does (update-flow.yaml), and fail unless the
#                                              emulator ends on the candidate, and unless the candidate then says
#                                              that an update is done and opens on a tap (notice.sh)
#   tooling/release/trial.sh v0.1.1 --early    the same, with the candidate in the earlier place only (ADR 0043):
#                                              nothing is offered until «النسخ المبكرة» is turned on
#   tooling/release/trial.sh v0.1.1 --by-hand  install the older build and stop: the update is done by hand
#   tooling/release/trial.sh v0.1.1 --ended    after an update done by hand: fail unless it ended on the candidate
#
# It needs the signing key on this machine (ALBAYT_KEYSTORE and its three companions in the environment), and
# Maestro for the update itself. A required update locks the app, so it is tried by hand.
set -euo pipefail

usage="usage: trial.sh v0.1.1 [--early | --by-hand | --ended]"
tag="${1:?$usage}"
mode="${2:-}"
version="${tag#v}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "'$tag' is not a version tag" >&2; exit 2; }
case "$mode" in
    "" | --early | --by-hand | --ended) ;;
    *) echo "$usage" >&2; exit 2 ;;
esac

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${ANDROID_SERIAL:-$("$adb" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }')}"
# The trial removes the app and everything it kept: an emulator only, never a person's phone.
[[ "$serial" == emulator-* ]] || { echo "The trial runs on an emulator only (found: '${serial:-nothing}')" >&2; exit 2; }
export ANDROID_SERIAL="$serial"

installed() { "$adb" shell dumpsys package app.albayt | sed -n 's/^ *versionName=//p' | head -1; }

ended() {
    local now
    now="$(installed)"
    [[ "$now" == "$version" ]] || { echo "The emulator is on '${now:-no version}', not on $version" >&2; exit 1; }
    echo "The emulator updated itself to $version."
}

if [[ "$mode" == "--ended" ]]; then
    ended
    exit 0
fi

: "${ALBAYT_KEYSTORE:?Name the signing key: ALBAYT_KEYSTORE, ALBAYT_KEYSTORE_PASSWORD, ALBAYT_KEY_ALIAS, ALBAYT_KEY_PASSWORD}"

# One patch below the candidate, so the app on the emulator is older than it and is offered it.
IFS=. read -r major minor patch <<< "$version"
if (( patch > 0 )); then older="$major.$minor.$((patch - 1))"
elif (( minor > 0 )); then older="$major.$((minor - 1)).999"
elif (( major > 0 )); then older="$((major - 1)).999.999"
else echo "Nothing is older than $version" >&2; exit 2
fi

here="$(cd "$(dirname "$0")" && pwd)"
root="$(cd "$here/../.." && pwd)"
feed="https://github.com/Besoabulubbad/albayt/releases/download/$tag/latest.json"
if [[ "$mode" == "--early" ]]; then
    # The place everyone asks stays the published one, which must not offer the candidate yet; the candidate is
    # what the earlier place offers.
    place="-Palbayt.updateFeedEarly=$feed"
else
    place="-Palbayt.updateFeed=$feed"
fi
echo "Building $older, which asks $feed"
(cd "$root" && ./gradlew :app:android:assembleDirectRelease -Palbayt.version="$older" "$place" --console=plain -q)
apk="$(ls "$root"/app/android/build/outputs/apk/direct/release/*.apk | head -1)"

"$adb" uninstall app.albayt > /dev/null 2>&1 || true
"$adb" install "$apk" > /dev/null
"$adb" shell am start -n app.albayt/.MainActivity > /dev/null
echo "The emulator runs $(installed)."

if [[ "$mode" == "--by-hand" ]]; then
    echo "Update it from the app, then: tooling/release/trial.sh $tag --ended"
    exit 0
fi

maestro="$(command -v maestro || echo "$HOME/.maestro/bin/maestro")"
[[ -x "$maestro" ]] || { echo "Maestro is not installed (https://maestro.mobile.dev): use --by-hand" >&2; exit 1; }
early=false
[[ "$mode" == "--early" ]] && early=true
"$maestro" --device "$serial" test -e EARLY="$early" "$here/update-flow.yaml"

# Android replaces the app after its last question; give it a moment.
for _ in $(seq 1 24); do
    [[ "$(installed)" == "$version" ]] && break
    sleep 5
done
ended
# Android 17 opens the app again by itself after the update above, so nothing was said. What the candidate says on a
# phone that leaves it closed, and whether a tap on that opens it, is tried apart (notice.sh).
"$here/notice.sh" "$tag"
